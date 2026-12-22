package jp.foxhound.cobblemonmmoskills.gametest;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The few loader-specific calls the shared game tests need. Each loader has its own copy with the same methods. */
final class GameTestPlatform {
    private GameTestPlatform() {
    }

    static void onEndServerTick(Consumer<MinecraftServer> listener) {
        ServerTickEvents.END_SERVER_TICK.register(listener::accept);
    }

    /** Makes the connection count as a client that has the mods. */
    static void configureConnection(Connection connection) {
        // Fabric sends mod packets to any connection.
    }
}
