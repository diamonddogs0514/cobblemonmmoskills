package jp.foxhound.cobblemonmmoskills.clientui;

import dev.architectury.networking.NetworkManager;
import jp.foxhound.cobblemonmmoskills.network.LoadoutNetwork;

/** Client-only setup for the custom loadout screen. Call from each loader's client entrypoint. */
public final class LoadoutClient {
    private LoadoutClient() {
    }

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, LoadoutNetwork.OpenLoadout.TYPE, LoadoutNetwork.OpenLoadout.CODEC,
            (payload, context) -> context.queue(() -> LoadoutScreen.show(payload)));
    }
}
