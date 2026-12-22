package jp.foxhound.cobblemonmmoskills.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.gui.PerkView;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Prototype: the custom (client-side) loadout screen. The server sends every perk's look and state; the client sends
 * back which perk was clicked, and the server answers with the updated state.
 */
public final class LoadoutNetwork {
    private LoadoutNetwork() {
    }

    /** One perk as the client draws it. The icon is an item id. */
    public record Entry(String perk, boolean passive, boolean unlocked, boolean equipped, ResourceLocation icon,
                        Component name, List<Component> details) {
        static Entry of(PerkView view) {
            return new Entry(view.perk().name(), view.passive(), view.unlocked(), view.equipped(),
                BuiltInRegistries.ITEM.getKey(view.icon()), view.name(), view.details());
        }

        void write(RegistryFriendlyByteBuf buf) {
            buf.writeUtf(perk);
            buf.writeBoolean(passive);
            buf.writeBoolean(unlocked);
            buf.writeBoolean(equipped);
            buf.writeResourceLocation(icon);
            ComponentSerialization.STREAM_CODEC.encode(buf, name);
            buf.writeVarInt(details.size());
            for (Component line : details) {
                ComponentSerialization.STREAM_CODEC.encode(buf, line);
            }
        }

        static Entry read(RegistryFriendlyByteBuf buf) {
            String perk = buf.readUtf();
            boolean passive = buf.readBoolean();
            boolean unlocked = buf.readBoolean();
            boolean equipped = buf.readBoolean();
            ResourceLocation icon = buf.readResourceLocation();
            Component name = ComponentSerialization.STREAM_CODEC.decode(buf);
            int count = buf.readVarInt();
            List<Component> details = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                details.add(ComponentSerialization.STREAM_CODEC.decode(buf));
            }
            return new Entry(perk, passive, unlocked, equipped, icon, name, details);
        }
    }

    /** Server to client: open (or refresh) the loadout screen of a skill. */
    public record OpenLoadout(String skill, Component title, int level, int passiveSlots, int tickets, List<Entry> entries)
        implements CustomPacketPayload {
        public static final Type<OpenLoadout> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cobblemonmmoskills", "open_loadout"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenLoadout> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.skill);
                ComponentSerialization.STREAM_CODEC.encode(buf, payload.title);
                buf.writeVarInt(payload.level);
                buf.writeVarInt(payload.passiveSlots);
                buf.writeVarInt(payload.tickets);
                buf.writeVarInt(payload.entries.size());
                for (Entry entry : payload.entries) {
                    entry.write(buf);
                }
            },
            buf -> {
                String skill = buf.readUtf();
                Component title = ComponentSerialization.STREAM_CODEC.decode(buf);
                int level = buf.readVarInt();
                int slots = buf.readVarInt();
                int tickets = buf.readVarInt();
                int count = buf.readVarInt();
                List<Entry> entries = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    entries.add(Entry.read(buf));
                }
                return new OpenLoadout(skill, title, level, slots, tickets, entries);
            }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client to server: the player clicked a perk (equip or unequip it). */
    public record TogglePerk(String skill, String perk) implements CustomPacketPayload {
        public static final Type<TogglePerk> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cobblemonmmoskills", "toggle_perk"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TogglePerk> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.skill);
                buf.writeUtf(payload.perk);
            },
            buf -> new TogglePerk(buf.readUtf(), buf.readUtf())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Called once from common init, on both sides. */
    public static void init() {
        if (Platform.getEnvironment() == Env.SERVER) {
            // On the client, registering the receiver registers the type too.
            NetworkManager.registerS2CPayloadType(OpenLoadout.TYPE, OpenLoadout.CODEC);
        }
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, TogglePerk.TYPE, TogglePerk.CODEC, (payload, context) ->
            context.queue(() -> {
                if (context.getPlayer() instanceof ServerPlayer player) {
                    handleToggle(player, payload);
                }
            }));
    }

    /** Opens the custom screen; false when the player's client cannot show it (mod missing on the client). */
    public static boolean openCustomScreen(ServerPlayer player, SkillType skillType) {
        if (!NetworkManager.canPlayerReceive(player, OpenLoadout.TYPE)) {
            return false;
        }
        List<Entry> entries = new ArrayList<>();
        for (PerkView view : PerkView.passives(player, skillType)) {
            entries.add(Entry.of(view));
        }
        for (PerkView view : PerkView.actives(player, skillType)) {
            entries.add(Entry.of(view));
        }
        SkillManager manager = SkillManager.getInstance();
        NetworkManager.sendToPlayer(player, new OpenLoadout(
            skillType.name(),
            Messages.skill(skillType),
            manager.getProfile(player).getProgress(skillType).level(),
            manager.passiveSlots(player, skillType),
            manager.getProfile(player).getTickets(skillType),
            entries
        ));
        return true;
    }

    private static void handleToggle(ServerPlayer player, TogglePerk payload) {
        SkillType skillType = parse(SkillType.class, payload.skill());
        SkillPerk perk = parse(PassiveType.class, payload.perk());
        if (perk == null) {
            perk = parse(AbilityType.class, payload.perk());
        }
        if (skillType == null || perk == null || perk.skillType() != skillType) {
            return;
        }
        PerkView.toggle(player, perk);
        openCustomScreen(player, skillType);
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
