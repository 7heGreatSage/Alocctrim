package dev.alloctrim.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Thread-local reusable mutable containers and primitive math utilities.
 * Eliminates short-lived {@link BlockPos}, {@code Vec3}, and {@code AABB} allocations
 * inside hot server tick loops (AI, collisions, redstone propagation, physics).
 */
public final class AllocScratch {
    /** Cached copy of {@link Direction#values()} to avoid array cloning on every call. */
    public static final Direction[] DIRECTIONS = Direction.values();

    /** Cached horizontal directions (N, S, W, E). */
    public static final Direction[] HORIZONTAL_DIRECTIONS = new Direction[] {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private static final ThreadLocal<ScratchState> STATE = ThreadLocal.withInitial(ScratchState::new);

    private AllocScratch() {}

    public static ScratchState get() {
        return STATE.get();
    }

    /**
     * Squared Euclidean distance in primitive doubles (zero Vec3 allocation).
     */
    public static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Horizontal squared distance in primitive doubles (zero Vec3 allocation).
     */
    public static double horizDistSq(double x1, double z1, double x2, double z2) {
        double dx = x1 - x2;
        double dz = z1 - z2;
        return dx * dx + dz * dz;
    }

    /**
     * Primitive AABB overlap test without allocating {@code net.minecraft.world.phys.AABB}.
     */
    public static boolean aabbIntersects(
            double aMinX, double aMinY, double aMinZ, double aMaxX, double aMaxY, double aMaxZ,
            double bMinX, double bMinY, double bMinZ, double bMaxX, double bMaxY, double bMaxZ
    ) {
        return aMinX < bMaxX && aMaxX > bMinX
                && aMinY < bMaxY && aMaxY > bMinY
                && aMinZ < bMaxZ && aMaxZ > bMinZ;
    }

    /**
     * Packed long-coordinate open-addressing hash set for zero-allocation visited tracking
     * (used in redstone wire cascades and neighbor deduplication).
     */
    public static final class LongHashSet {
        private long[] keys;
        private boolean[] occupied;
        private int size;
        private int mask;

        public LongHashSet(int initialCapacity) {
            int cap = 16;
            while (cap < initialCapacity) {
                cap <<= 1;
            }
            this.keys = new long[cap];
            this.occupied = new boolean[cap];
            this.mask = cap - 1;
        }

        public void clear() {
            if (size == 0) return;
            java.util.Arrays.fill(occupied, false);
            size = 0;
        }

        public boolean add(long key) {
            if (size * 2 >= keys.length) {
                rehash(keys.length << 1);
            }
            int idx = mix(key) & mask;
            while (occupied[idx]) {
                if (keys[idx] == key) {
                    return false;
                }
                idx = (idx + 1) & mask;
            }
            keys[idx] = key;
            occupied[idx] = true;
            size++;
            return true;
        }

        public boolean contains(long key) {
            int idx = mix(key) & mask;
            while (occupied[idx]) {
                if (keys[idx] == key) {
                    return true;
                }
                idx = (idx + 1) & mask;
            }
            return false;
        }

        public int size() {
            return size;
        }

        private void rehash(int newCapacity) {
            long[] oldKeys = keys;
            boolean[] oldOcc = occupied;
            keys = new long[newCapacity];
            occupied = new boolean[newCapacity];
            mask = newCapacity - 1;
            size = 0;
            for (int i = 0; i < oldKeys.length; i++) {
                if (oldOcc[i]) {
                    add(oldKeys[i]);
                }
            }
        }

        private static int mix(long x) {
            x ^= (x >>> 33);
            x *= 0xff51afd7ed558ccdL;
            x ^= (x >>> 33);
            x *= 0xc4ceb9fe1a85ec53L;
            x ^= (x >>> 33);
            return (int) x;
        }
    }

    /**
     * Reusable primitive double triple (avoids allocating {@code Vec3}).
     */
    public static final class MutableVec3 {
        public double x;
        public double y;
        public double z;

        public MutableVec3 set(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        public double lengthSq() {
            return x * x + y * y + z * z;
        }
    }

    /**
     * Reusable primitive double box (avoids allocating {@code AABB}).
     */
    public static final class MutableAABB {
        public double minX, minY, minZ;
        public double maxX, maxY, maxZ;

        public MutableAABB set(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            return this;
        }
    }

    /**
     * Per-thread scratchpad holding pre-allocated mutable objects for hot loops.
     */
    public static final class ScratchState {
        public final BlockPos.MutableBlockPos posA = new BlockPos.MutableBlockPos();
        public final BlockPos.MutableBlockPos posB = new BlockPos.MutableBlockPos();
        public final BlockPos.MutableBlockPos posC = new BlockPos.MutableBlockPos();
        public final MutableVec3 vecA = new MutableVec3();
        public final MutableVec3 vecB = new MutableVec3();
        public final MutableAABB boxA = new MutableAABB();
        public final LongHashSet redstoneVisited = new LongHashSet(128);
        public final LongHashSet neighborDedup = new LongHashSet(64);
    }
}
