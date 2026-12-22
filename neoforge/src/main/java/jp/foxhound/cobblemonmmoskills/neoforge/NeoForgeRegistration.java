package jp.foxhound.cobblemonmmoskills.neoforge;

import jp.foxhound.cobblemonmmoskills.clientui.LeaderboardScreen;
import jp.foxhound.cobblemonmmoskills.clientui.LotteryScreen;
import jp.foxhound.cobblemonmmoskills.clientui.PokedexScreen;
import jp.foxhound.cobblemonmmoskills.item.SkillBookItem;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** The skill book item and the skill screens' packets. */
final class NeoForgeRegistration {
    private NeoForgeRegistration() {
    }

    static void init(IEventBus modBus, boolean client) {
        modBus.addListener((RegisterEvent event) ->
            event.register(Registries.ITEM, SkillBookItem.ID, SkillBookItem::new));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(BuiltInRegistries.ITEM.get(SkillBookItem.ID));
            }
        });
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
            // The client classes are only touched when a packet arrives, which never happens on a dedicated server.
            .playToClient(SkillTreeNetwork.ShowTree.TYPE, SkillTreeNetwork.ShowTree.CODEC, (payload, context) -> PokedexScreen.show(payload))
            .playToClient(SkillTreeNetwork.ShowRanking.TYPE, SkillTreeNetwork.ShowRanking.CODEC, (payload, context) -> LeaderboardScreen.show(payload))
            .playToClient(SkillTreeNetwork.DrawResult.TYPE, SkillTreeNetwork.DrawResult.CODEC, (payload, context) -> LotteryScreen.reveal(payload))
            .playToServer(SkillTreeNetwork.Click.TYPE, SkillTreeNetwork.Click.CODEC, (payload, context) ->
                SkillTreeNetwork.handle((ServerPlayer) context.player(), payload)));
        SkillTreeNetwork.setPlatform(new SkillTreeNetwork.Platform() {
            @Override
            public boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
                return player.connection.hasChannel(type);
            }

            @Override
            public void send(ServerPlayer player, CustomPacketPayload payload) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
        if (client) {
            ClientSetup.init();
        }
    }

    /** Separate class, so a dedicated server never loads it. */
    private static final class ClientSetup {
        static void init() {
            PokedexScreen.setSender(PacketDistributor::sendToServer);
        }
    }
}
