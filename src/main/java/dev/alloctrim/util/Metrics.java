package dev.alloctrim.util;

import java.util.concurrent.atomic.LongAdder;

/**
 * Lock-free counters tracking avoided allocations and culled ticks.
 */
public final class Metrics {
    public static final LongAdder ALLOCATIONS_AVOIDED = new LongAdder();
    public static final LongAdder COLLISION_FAST_PATHS = new LongAdder();
    public static final LongAdder AI_CHECKS_SKIPPED = new LongAdder();
    public static final LongAdder REDSTONE_DEDUPS = new LongAdder();
    public static final LongAdder DISTANT_TICKS_CULLED = new LongAdder();
    public static final LongAdder PHYSICS_FAST_PATHS = new LongAdder();

    private Metrics() {}

    public static void reset() {
        ALLOCATIONS_AVOIDED.reset();
        COLLISION_FAST_PATHS.reset();
        AI_CHECKS_SKIPPED.reset();
        REDSTONE_DEDUPS.reset();
        DISTANT_TICKS_CULLED.reset();
        PHYSICS_FAST_PATHS.reset();
    }

    public static String formatSummary() {
        return String.format(
                "[AllocTrim Stats] allocs_avoided=%d | collision_fast=%d | ai_skipped=%d | redstone_dedup=%d | physics_fast=%d | distant_ticks_culled=%d",
                ALLOCATIONS_AVOIDED.sum(),
                COLLISION_FAST_PATHS.sum(),
                AI_CHECKS_SKIPPED.sum(),
                REDSTONE_DEDUPS.sum(),
                PHYSICS_FAST_PATHS.sum(),
                DISTANT_TICKS_CULLED.sum()
        );
    }
}
