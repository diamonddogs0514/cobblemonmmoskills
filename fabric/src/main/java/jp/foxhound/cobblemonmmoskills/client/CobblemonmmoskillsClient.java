package jp.foxhound.cobblemonmmoskills.client;

import net.fabricmc.api.ClientModInitializer;

public class CobblemonmmoskillsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        jp.foxhound.cobblemonmmoskills.clientui.LoadoutClient.init();
    }
}
