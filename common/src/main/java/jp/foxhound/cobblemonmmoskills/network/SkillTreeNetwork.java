package jp.foxhound.cobblemonmmoskills.network;

import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.config.SkillConfig;
import jp.foxhound.cobblemonmmoskills.gui.PerkView;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.PrestigeText;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillProgress;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import jp.foxhound.cobblemonmmoskills.state.SkillPersistentState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The packets of the skill screens (tree, lottery, leaderboard). The server sends everything the screen shows; the client only sends back what was
 * clicked, and the server checks it and answers with the new state.
 */
public final class SkillTreeNetwork {
    /** The loader's own networking. Registered by each loader, so that no extra library mod is needed. */
    public interface Platform {
        boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type);

        void send(ServerPlayer player, CustomPacketPayload payload);
    }

    private static Platform platform;
    /** The skill each player looked at last, so the screen opens there again. */
    private static final java.util.Map<java.util.UUID, SkillType> LAST_SKILL = new java.util.concurrent.ConcurrentHashMap<>();

    /** Draws whose animation is still running, by player. */
    private static final java.util.Map<java.util.UUID, SkillPerk> UNSEEN_DRAWS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int SHOWN_RANKS = 9;

    private SkillTreeNetwork() {
    }

    public static void setPlatform(Platform loader) {
        platform = loader;
    }

    /** One perk as the client draws it. The icon is an item id. */
    public record Perk(String id, boolean passive, boolean base, boolean unlocked, boolean equipped, ResourceLocation icon,
                       Component name, List<Component> details) {
        static Perk of(PerkView view) {
            return new Perk(view.perk().name(), view.passive(), view.perk().isBase(), view.unlocked(), view.equipped(),
                BuiltInRegistries.ITEM.getKey(view.icon()), Component.literal(view.perk().displayName()), view.details());
        }

        void write(RegistryFriendlyByteBuf buf) {
            buf.writeUtf(id);
            buf.writeBoolean(passive);
            buf.writeBoolean(base);
            buf.writeBoolean(unlocked);
            buf.writeBoolean(equipped);
            buf.writeResourceLocation(icon);
            ComponentSerialization.STREAM_CODEC.encode(buf, name);
            writeLines(buf, details);
        }

        static Perk read(RegistryFriendlyByteBuf buf) {
            return new Perk(buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
                buf.readResourceLocation(), ComponentSerialization.STREAM_CODEC.decode(buf), readLines(buf));
        }
    }

    /** One skill in the list. {@code xpNeeded} is 0 at the highest level. */
    public record Skill(String id, ResourceLocation icon, Component name, int level, int xp, int xpNeeded, int stars, int tickets,
                        boolean canPrestige, boolean glows, List<Component> details) {
        static Skill of(PlayerSkillProfile profile, SkillType type) {
            SkillProgress progress = profile.getProgress(type);
            int stars = profile.getPrestige(type);
            return new Skill(type.name(), PerkCatalog.skillIconId(type),
                PrestigeText.withBadge(Messages.skill(type), stars), progress.level(), (int) progress.xpIntoLevel(),
                SkillProgress.xpRequiredForNextLevel(progress.level()), stars, profile.getTickets(type), profile.canPrestige(type),
                PrestigeText.glows(stars), PrestigeText.skillLines(profile, type));
        }

        void write(RegistryFriendlyByteBuf buf) {
            buf.writeUtf(id);
            buf.writeResourceLocation(icon);
            ComponentSerialization.STREAM_CODEC.encode(buf, name);
            buf.writeVarInt(level);
            buf.writeVarInt(xp);
            buf.writeVarInt(xpNeeded);
            buf.writeVarInt(stars);
            buf.writeVarInt(tickets);
            buf.writeBoolean(canPrestige);
            buf.writeBoolean(glows);
            writeLines(buf, details);
        }

        static Skill read(RegistryFriendlyByteBuf buf) {
            return new Skill(buf.readUtf(), buf.readResourceLocation(), ComponentSerialization.STREAM_CODEC.decode(buf),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), readLines(buf));
        }
    }

    /** Which screen to show the state on. */
    public enum View {
        TREE,
        LOTTERY,
        REFRESH
    }

    /**
     * Server to client: every skill, and the perks of the selected one. {@link View#REFRESH} only updates a screen that
     * is still open, so an answer that arrives late does not reopen a screen the player has just closed.
     */
    public record ShowTree(View view, String selected, int passiveSlots, List<Component> prestigeInfo, List<Skill> skills,
                           List<Perk> perks, boolean levelUpTitle) implements CustomPacketPayload {
        public static final Type<ShowTree> TYPE = new Type<>(id("show_tree"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShowTree> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeEnum(payload.view);
                buf.writeUtf(payload.selected);
                buf.writeVarInt(payload.passiveSlots);
                writeLines(buf, payload.prestigeInfo);
                buf.writeVarInt(payload.skills.size());
                payload.skills.forEach(skill -> skill.write(buf));
                buf.writeVarInt(payload.perks.size());
                payload.perks.forEach(perk -> perk.write(buf));
                buf.writeBoolean(payload.levelUpTitle);
            },
            buf -> {
                View view = buf.readEnum(View.class);
                String selected = buf.readUtf();
                int passiveSlots = buf.readVarInt();
                List<Component> prestigeInfo = readLines(buf);
                List<Skill> skills = new ArrayList<>();
                for (int i = buf.readVarInt(); i > 0; i--) {
                    skills.add(Skill.read(buf));
                }
                List<Perk> perks = new ArrayList<>();
                for (int i = buf.readVarInt(); i > 0; i--) {
                    perks.add(Perk.read(buf));
                }
                return new ShowTree(view, selected, passiveSlots, prestigeInfo, skills, perks, buf.readBoolean());
            }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server to client: the perk the player just drew. */
    public record DrawResult(String perk) implements CustomPacketPayload {
        public static final Type<DrawResult> TYPE = new Type<>(id("draw_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DrawResult> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.perk), buf -> new DrawResult(buf.readUtf()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** One leaderboard row. Level and stars are totals on the overall and total-star tabs. */
    public record Rank(int rank, java.util.UUID player, String name, boolean self, int stars, int level, List<Component> details) {
    }

    /** Server to client: a leaderboard tab: the best players, then the viewer if they are further down.
     * {@code skills} are the skills that have a tab on this server. */
    public record ShowRanking(int tab, List<SkillType> skills, List<Rank> rows) implements CustomPacketPayload {
        public static final Type<ShowRanking> TYPE = new Type<>(id("show_ranking"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShowRanking> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.tab);
                buf.writeVarInt(payload.skills.size());
                payload.skills.forEach(buf::writeEnum);
                buf.writeVarInt(payload.rows.size());
                for (Rank row : payload.rows) {
                    buf.writeVarInt(row.rank);
                    buf.writeUUID(row.player);
                    buf.writeUtf(row.name);
                    buf.writeBoolean(row.self);
                    buf.writeVarInt(row.stars);
                    buf.writeVarInt(row.level);
                    writeLines(buf, row.details);
                }
            },
            buf -> {
                int tab = buf.readVarInt();
                List<SkillType> skills = new ArrayList<>();
                for (int i = buf.readVarInt(); i > 0; i--) {
                    skills.add(buf.readEnum(SkillType.class));
                }
                List<Rank> rows = new ArrayList<>();
                for (int i = buf.readVarInt(); i > 0; i--) {
                    rows.add(new Rank(buf.readVarInt(), buf.readUUID(), buf.readUtf(), buf.readBoolean(), buf.readVarInt(),
                        buf.readVarInt(), readLines(buf)));
                }
                return new ShowRanking(tab, skills, rows);
            }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public enum Action {
        /** Show another skill. */
        SELECT,
        /** Equip or unequip {@code perk}. */
        TOGGLE,
        /** Equip {@code perk} in place of {@code other}. */
        SWAP,
        ACTIVATE,
        /** The player confirmed the prestige. */
        PRESTIGE,
        /** Use one lottery ticket. */
        DRAW,
        /** The draw animation ended (or the screen closed), so announce the result. */
        DRAW_SEEN,
        /** Show the leaderboard tab whose number is in {@code other}. */
        RANKING,
        /** Open the tree. */
        OPEN,
        /** Turn the big level-up title on or off: {@code other} is "true" or "false". */
        LEVEL_UP_TITLE
    }

    /** Client to server: what the player clicked. Unused fields are empty. */
    public record Click(String action, String skill, String perk, String other) implements CustomPacketPayload {
        public static final Type<Click> TYPE = new Type<>(id("tree_click"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Click> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.action, 32);
                buf.writeUtf(payload.skill, 64);
                buf.writeUtf(payload.perk, 64);
                buf.writeUtf(payload.other, 64);
            },
            buf -> new Click(buf.readUtf(32), buf.readUtf(64), buf.readUtf(64), buf.readUtf(64))
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Forgets what players were doing, for a new server. */
    public static void clear() {
        LAST_SKILL.clear();
        UNSEEN_DRAWS.clear();
    }

    /** Opens the tree at the skill the player looked at last; false when the client cannot show it. */
    public static boolean open(ServerPlayer player) {
        return open(player, LAST_SKILL.getOrDefault(player.getUUID(), SkillType.values()[0]));
    }

    public static boolean open(ServerPlayer player, SkillType skillType) {
        return show(player, skillType, View.TREE);
    }

    public static boolean openLottery(ServerPlayer player, SkillType skillType) {
        return show(player, skillType, View.LOTTERY);
    }

    /** Shows the skill, or the first enabled one when the server has turned it off. */
    private static boolean show(ServerPlayer player, SkillType skillType, View view) {
        List<SkillType> enabled = SkillConfig.enabledSkills();
        if (enabled.isEmpty()) {
            player.sendSystemMessage(Messages.of("skill.all_disabled"));
            return true;
        }
        return send(player, snapshot(player, enabled.contains(skillType) ? skillType : enabled.get(0), view));
    }

    public static boolean openRanking(ServerPlayer player, int tab) {
        return send(player, ranking(player, tab));
    }

    private static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        if (platform == null || !platform.canReceive(player, payload.type())) {
            return false;
        }
        platform.send(player, payload);
        return true;
    }

    public static ShowTree snapshot(ServerPlayer player, SkillType skillType, View view) {
        LAST_SKILL.put(player.getUUID(), skillType);
        SkillManager manager = SkillManager.getInstance();
        PlayerSkillProfile profile = manager.getProfile(player);
        List<Skill> skills = new ArrayList<>();
        for (SkillType type : SkillConfig.enabledSkills()) {
            skills.add(Skill.of(profile, type));
        }
        List<Perk> perks = new ArrayList<>();
        PerkView.passives(player, skillType).forEach(perk -> perks.add(Perk.of(perk)));
        PerkView.actives(player, skillType).forEach(perk -> perks.add(Perk.of(perk)));
        Component blocker = PrestigeText.blocker(profile, skillType);
        List<Component> prestigeInfo = blocker == null ? PrestigeText.details(profile, skillType) : List.of(blocker);
        return new ShowTree(view, skillType.name(), manager.passiveSlots(player, skillType), prestigeInfo, skills, perks,
            profile.showsLevelUpTitle());
    }

    /** Handles a click on the server thread. Anything the client sends may be wrong, so everything is checked. */
    public static void handle(ServerPlayer player, Click click) {
        Action action = parse(Action.class, click.action());
        SkillType skillType = parse(SkillType.class, click.skill());
        if (action == null || skillType == null) {
            return;
        }
        if (!SkillConfig.isEnabled(skillType) && action != Action.DRAW_SEEN && action != Action.RANKING && action != Action.OPEN
            && action != Action.LEVEL_UP_TITLE) {
            refresh(player, skillType); // turned off while the screen was open
            return;
        }
        SkillPerk perk = parsePerk(skillType, click.perk());
        switch (action) {
            case SELECT -> refresh(player, skillType);
            case TOGGLE -> {
                if (perk != null) {
                    PerkView.toggle(player, perk);
                    refresh(player, skillType);
                }
            }
            case SWAP -> {
                SkillManager manager = SkillManager.getInstance();
                if (perk instanceof PassiveType passive && parsePerk(skillType, click.other()) instanceof PassiveType old
                    && manager.isUnlocked(player, passive) && !manager.isPassiveEquipped(player, passive)
                    && manager.isPassiveEquipped(player, old)) {
                    manager.unequipPassive(player, old);
                    manager.selectPassiveAbility(player, passive);
                }
                refresh(player, skillType);
            }
            case ACTIVATE -> SkillManager.getInstance().activateSelectedAbility(player, skillType);
            case PRESTIGE -> SkillManager.getInstance().prestige(player, skillType);
            case DRAW -> draw(player, skillType);
            case DRAW_SEEN -> announceDraw(player);
            case RANKING -> openRanking(player, parseTab(click.other()));
            case OPEN -> open(player, skillType);
            case LEVEL_UP_TITLE -> {
                if (click.other().equals("true") || click.other().equals("false")) {
                    SkillManager.getInstance().setLevelUpTitle(player, click.other().equals("true"));
                }
                refresh(player, skillType);
            }
        }
    }

    private static void refresh(ServerPlayer player, SkillType skillType) {
        show(player, skillType, View.REFRESH);
    }

    /** Draws at once and tells the client, which reveals it with an animation. The announcement waits for that. */
    private static void draw(ServerPlayer player, SkillType skillType) {
        announceDraw(player);
        SkillPerk drawn = SkillManager.getInstance().drawLottery(player, skillType);
        if (drawn != null) {
            UNSEEN_DRAWS.put(player.getUUID(), drawn);
            send(player, new DrawResult(drawn.name()));
        }
        refresh(player, skillType);
    }

    private static void announceDraw(ServerPlayer player) {
        SkillPerk drawn = UNSEEN_DRAWS.remove(player.getUUID());
        if (drawn != null) {
            SkillManager.getInstance().announceLotteryWin(player, drawn);
        }
    }

    private static int parseTab(String text) {
        try {
            return Math.clamp(Integer.parseInt(text), 0, Leaderboard.TAB_COUNT - 1);
        } catch (NumberFormatException exception) {
            return Leaderboard.OVERALL_TAB;
        }
    }

    public static ShowRanking ranking(ServerPlayer player, int requestedTab) {
        SkillType requested = Leaderboard.skillForTab(requestedTab);
        int tab = requested == null || SkillConfig.isEnabled(requested) ? requestedTab : Leaderboard.OVERALL_TAB;
        List<java.util.Map.Entry<java.util.UUID, PlayerSkillProfile>> ranked = new ArrayList<>(SkillPersistentState.get(player.server).entries());
        ranked.sort(java.util.Map.Entry.comparingByValue(Leaderboard.bestFirst(tab)));
        List<Rank> rows = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            java.util.UUID id = ranked.get(i).getKey();
            boolean self = id.equals(player.getUUID());
            if (i < SHOWN_RANKS || self) {
                PlayerSkillProfile profile = ranked.get(i).getValue();
                SkillType skillType = Leaderboard.skillForTab(tab);
                rows.add(new Rank(i + 1, id, Leaderboard.playerName(player.server, id), self,
                    Leaderboard.stars(profile, skillType), Leaderboard.level(profile, skillType), Leaderboard.entryLore(profile, tab)));
            }
        }
        return new ShowRanking(tab, SkillConfig.enabledSkills(), rows);
    }

    private static SkillPerk parsePerk(SkillType skillType, String name) {
        SkillPerk perk = parse(PassiveType.class, name);
        if (perk == null) {
            perk = parse(AbilityType.class, name);
        }
        return perk != null && perk.skillType() == skillType ? perk : null;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static void writeLines(RegistryFriendlyByteBuf buf, List<Component> lines) {
        buf.writeVarInt(lines.size());
        lines.forEach(line -> ComponentSerialization.STREAM_CODEC.encode(buf, line));
    }

    private static List<Component> readLines(RegistryFriendlyByteBuf buf) {
        List<Component> lines = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            lines.add(ComponentSerialization.STREAM_CODEC.decode(buf));
        }
        return lines;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("cobblemonmmoskills", path);
    }
}
