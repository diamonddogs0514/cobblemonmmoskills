package jp.foxhound.cobblemonmmoskills;

import jp.foxhound.cobblemonmmoskills.item.SkillBookItem;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

/** The skill book item and the skill screens' packets. */
final class FabricRegistration {
    private FabricRegistration() {
    }

    static void init() {
        Item book = Registry.register(BuiltInRegistries.ITEM, SkillBookItem.ID, new SkillBookItem());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(book));

        PayloadTypeRegistry.playS2C().register(SkillTreeNetwork.ShowTree.TYPE, SkillTreeNetwork.ShowTree.CODEC);
        PayloadTypeRegistry.playS2C().register(SkillTreeNetwork.ShowRanking.TYPE, SkillTreeNetwork.ShowRanking.CODEC);
        PayloadTypeRegistry.playS2C().register(SkillTreeNetwork.DrawResult.TYPE, SkillTreeNetwork.DrawResult.CODEC);
        PayloadTypeRegistry.playC2S().register(SkillTreeNetwork.Click.TYPE, SkillTreeNetwork.Click.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SkillTreeNetwork.Click.TYPE, (payload, context) ->
            context.server().execute(() -> SkillTreeNetwork.handle(context.player(), payload)));
        SkillTreeNetwork.setPlatform(new SkillTreeNetwork.Platform() {
            @Override
            public boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
                return ServerPlayNetworking.canSend(player, type);
            }

            @Override
            public void send(ServerPlayer player, CustomPacketPayload payload) {
                ServerPlayNetworking.send(player, payload);
            }
        });
    }
}
