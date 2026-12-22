package jp.foxhound.cobblemonmmoskills.skill;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/** Starts Minecraft's registries once, for tests that touch blocks and items. */
final class McBootstrap {
    private static boolean done;

    private McBootstrap() {
    }

    static synchronized void init() {
        if (!done) {
            SharedConstants.tryDetectVersion();
            Bootstrap.bootStrap();
            done = true;
        }
    }
}
