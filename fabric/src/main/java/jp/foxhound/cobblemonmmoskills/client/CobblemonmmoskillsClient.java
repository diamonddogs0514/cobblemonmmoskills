package jp.foxhound.cobblemonmmoskills.client;

import jp.foxhound.cobblemonmmoskills.clientui.LeaderboardScreen;
import jp.foxhound.cobblemonmmoskills.clientui.LotteryScreen;
import jp.foxhound.cobblemonmmoskills.clientui.PokedexScreen;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CobblemonmmoskillsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        PokedexScreen.setSender(ClientPlayNetworking::send);
        ClientPlayNetworking.registerGlobalReceiver(SkillTreeNetwork.ShowTree.TYPE, (payload, context) ->
            context.client().execute(() -> PokedexScreen.show(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SkillTreeNetwork.ShowRanking.TYPE, (payload, context) ->
            context.client().execute(() -> LeaderboardScreen.show(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SkillTreeNetwork.DrawResult.TYPE, (payload, context) ->
            context.client().execute(() -> LotteryScreen.reveal(payload)));
    }
}
