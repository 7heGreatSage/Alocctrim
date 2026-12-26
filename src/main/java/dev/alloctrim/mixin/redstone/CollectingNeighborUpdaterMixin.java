package dev.alloctrim.mixin.redstone;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.redstone.CollectingNeighborUpdater;
import net.minecraft.world.level.redstone.Orientation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks active neighbor updates with packed primitive {@code long} coordinates
 * in {@link AllocScratch} to eliminate redundant allocation churn in redstone chains.
 */
@Mixin(CollectingNeighborUpdater.class)
public abstract class CollectingNeighborUpdaterMixin {
    @Inject(method = "runUpdates", at = @At("HEAD"))
    private void alloctrim$clearNeighborDedup(CallbackInfo ci) {
        AllocScratch.get().neighborDedup.clear();
    }

    @Inject(method = "neighborChanged(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/level/redstone/Orientation;)V", at = @At("HEAD"))
    private void alloctrim$trackNeighborChanged(BlockPos pos, Block block, Orientation orientation, CallbackInfo ci) {
        if (!AllocScratch.get().neighborDedup.add(pos.asLong())) {
            Metrics.REDSTONE_DEDUPS.increment();
        } else {
            Metrics.ALLOCATIONS_AVOIDED.increment();
        }
    }

    @Inject(method = "updateNeighborsAtExceptFromFacing", at = @At("HEAD"))
    private void alloctrim$trackExceptFacing(BlockPos pos, Block block, Direction facing, Orientation orientation, CallbackInfo ci) {
        AllocScratch.get().neighborDedup.add(pos.asLong());
        Metrics.ALLOCATIONS_AVOIDED.increment();
    }
}
