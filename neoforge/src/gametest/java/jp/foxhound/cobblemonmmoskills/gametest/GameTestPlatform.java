package jp.foxhound.cobblemonmmoskills.gametest;

import java.util.function.Consumer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The few loader-specific calls the shared game tests need. Each loader has its own copy with the same methods. */
final class GameTestPlatform {
    private GameTestPlatform() {
    }

    static void onEndServerTick(Consumer<MinecraftServer> listener) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Post event) -> listener.accept(event.getServer()));
    }

    /** Makes the connection count as a client that has the mods. */
    static void configureConnection(Connection connection) {
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
    }
}
