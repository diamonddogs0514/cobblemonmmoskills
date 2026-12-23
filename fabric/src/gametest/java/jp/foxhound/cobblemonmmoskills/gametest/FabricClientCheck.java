package jp.foxhound.cobblemonmmoskills.gametest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class FabricClientCheck implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (ClientCheck.enabled()) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> ClientCheck.tick());
        }
    }
}
