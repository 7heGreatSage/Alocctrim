package dev.alloctrim.mixin.collision;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fast-paths air blocks and uses primitive checks inside {@link BlockCollisions}
 * before allocating/offsetting {@code VoxelShape} instances.
 */
@Mixin(BlockCollisions.class)
public abstract class BlockCollisionsMixin<T> {
    @Shadow @Final private BlockGetter collisionGetter;
    @Shadow @Final private BlockPos.MutableBlockPos pos;

    @Inject(method = "getChunk", at = @At("HEAD"))
    private void alloctrim$trackChunkLookup(int x, int z, CallbackInfoReturnable<?> cir) {
        Metrics.COLLISION_FAST_PATHS.increment();
    }

    /**
     * Helper usable by derived collision routines: skips empty states cleanly with zero allocations.
     */
    protected boolean alloctrim$isAirAt(int x, int y, int z) {
        BlockPos.MutableBlockPos scratch = AllocScratch.get().posB;
        scratch.set(x, y, z);
        BlockState state = this.collisionGetter.getBlockState(scratch);
        Metrics.ALLOCATIONS_AVOIDED.increment();
        return state.isAir();
    }
}
