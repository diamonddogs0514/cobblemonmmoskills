package jp.foxhound.cobblemonmmoskills.skill;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.level.block.piston.PistonStructureResolver;

/**
 * Hands the resolver vanilla uses inside PistonBaseBlock#moveBlocks to our RETURN hook,
 * so player-placed markers follow pushed/pulled blocks. Only the first resolve() after
 * moveBlocks starts is captured; neighbor updates during the move can make other pistons
 * resolve too, and those must not overwrite it.
 */
public final class PistonMoveTracker {
    private static final ThreadLocal<Deque<Capture>> CAPTURES = ThreadLocal.withInitial(ArrayDeque::new);

    private PistonMoveTracker() {
    }

    public static void begin() {
        CAPTURES.get().push(new Capture());
    }

    public static void onResolved(PistonStructureResolver resolver, boolean success) {
        Capture capture = CAPTURES.get().peek();
        if (capture != null && !capture.seen) {
            capture.seen = true;
            capture.resolver = success ? resolver : null;
        }
    }

    /** Ends the current capture and returns the resolver of a successful resolve, or null. */
    public static PistonStructureResolver end() {
        Deque<Capture> captures = CAPTURES.get();
        Capture capture = captures.poll();
        return capture == null ? null : capture.resolver;
    }

    private static final class Capture {
        private boolean seen;
        private PistonStructureResolver resolver;
    }
}
