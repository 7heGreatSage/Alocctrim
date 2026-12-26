package dev.alloctrim.mixin.collision;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces temporary {@link BlockPos} stream/iterator allocations during inside-block
 * checks with a single thread-local {@link BlockPos.MutableBlockPos} and primitive bounds math.
 */
@Mixin(Entity.class)
public abstract class EntityCollisionMixin {
    @Shadow public abstract AABB getBoundingBox();
    @Shadow public abstract Level level();
    @Shadow public abstract boolean isRemoved();

    @Inject(method = "checkInsideBlocks", at = @At("HEAD"), cancellable = true)
    private void alloctrim$fastEmptyInsideCheck(CallbackInfo ci) {
        if (this.isRemoved()) {
            ci.cancel();
            return;
        }
        AABB box = this.getBoundingBox();
        if (box.getXsize() <= 0.0 || box.getYsize() <= 0.0 || box.getZsize() <= 0.0) {
            Metrics.COLLISION_FAST_PATHS.increment();
            ci.cancel();
            return;
        }
        if (this.alloctrim$allIntersectingBlocksAreAir(box)) {
            Metrics.COLLISION_FAST_PATHS.increment();
            Metrics.ALLOCATIONS_AVOIDED.increment();
            ci.cancel();
        }
    }

    @Unique
    private boolean alloctrim$allIntersectingBlocksAreAir(AABB box) {
        Level lvl = this.level();
        int minX = Mth.floor(box.minX + 1.0E-7);
        int minY = Mth.floor(box.minY + 1.0E-7);
        int minZ = Mth.floor(box.minZ + 1.0E-7);
        int maxX = Mth.floor(box.maxX - 1.0E-7);
        int maxY = Mth.floor(box.maxY - 1.0E-7);
        int maxZ = Mth.floor(box.maxZ - 1.0E-7);

        // Guard against huge boxes (e.g., giant custom entities): fall back to vanilla path.
        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > 64L || volume <= 0L) {
            return false;
        }

        BlockPos.MutableBlockPos cursor = AllocScratch.get().posA;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    if (!lvl.getBlockState(cursor).isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
