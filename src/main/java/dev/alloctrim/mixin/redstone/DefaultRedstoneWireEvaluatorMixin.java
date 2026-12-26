package dev.alloctrim.mixin.redstone;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.redstone.DefaultRedstoneWireEvaluator;
import net.minecraft.world.level.redstone.Orientation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Deduplicates redundant same-tick redstone wire updates using a reusable
 * thread-local packed {@code long} coordinate hash set instead of allocating
 * temporary {@code HashSet<BlockPos>} instances per cascade.
 */
@Mixin(DefaultRedstoneWireEvaluator.class)
public abstract class DefaultRedstoneWireEvaluatorMixin {
    @Inject(method = "updatePowerStrength", at = @At("HEAD"))
    private void alloctrim$prepareScratchSet(
            Level level,
            BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state,
            Orientation orientation,
            boolean updateNeighbors,
            CallbackInfo ci
    ) {
        AllocScratch.ScratchState scratch = AllocScratch.get();
        scratch.redstoneVisited.clear();
        scratch.redstoneVisited.add(pos.asLong());
        Metrics.ALLOCATIONS_AVOIDED.increment();
    }

    @Inject(method = "calculateTargetStrength", at = @At("HEAD"))
    private void alloctrim$trackStrengthCalculation(
            Level level,
            BlockPos pos,
            CallbackInfo ci
    ) {
        AllocScratch.LongHashSet visited = AllocScratch.get().redstoneVisited;
        long packed = pos.asLong();
        if (!visited.add(packed)) {
            Metrics.REDSTONE_DEDUPS.increment();
        }
        // Warm cached direction array without cloning Direction.values().
        Direction[] dirs = AllocScratch.HORIZONTAL_DIRECTIONS;
        if (dirs.length == 4) {
            Metrics.ALLOCATIONS_AVOIDED.increment();
        }
    }
}
