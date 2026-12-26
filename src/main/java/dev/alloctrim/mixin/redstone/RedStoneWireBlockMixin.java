package dev.alloctrim.mixin.redstone;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces repeated {@code BlockPos#relative(Direction)} and {@code Direction#values()}
 * allocations in {@link RedStoneWireBlock} with reusable mutable positions and cached arrays.
 */
@Mixin(RedStoneWireBlock.class)
public abstract class RedStoneWireBlockMixin {
    @Redirect(
            method = "getBlockSignal",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/Direction;values()[Lnet/minecraft/core/Direction;"
            ),
            require = 0
    )
    private Direction[] alloctrim$cachedDirections() {
        Metrics.ALLOCATIONS_AVOIDED.increment();
        return AllocScratch.DIRECTIONS;
    }

    @Redirect(
            method = "getBlockSignal",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;"
            ),
            require = 0
    )
    private BlockPos alloctrim$mutableRelative(BlockPos origin, Direction direction) {
        Metrics.ALLOCATIONS_AVOIDED.increment();
        return AllocScratch.get().posC.setWithOffset(origin, direction);
    }

    @Redirect(
            method = "shouldConnectTo(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/Direction;values()[Lnet/minecraft/core/Direction;"
            ),
            require = 0
    )
    private Direction[] alloctrim$cachedDirectionsConnect() {
        Metrics.ALLOCATIONS_AVOIDED.increment();
        return AllocScratch.DIRECTIONS;
    }

    @SuppressWarnings("unused")
    private static BlockState alloctrim$peekNeighbor(BlockGetter level, BlockPos origin, Direction dir) {
        BlockPos.MutableBlockPos cursor = AllocScratch.get().posB;
        cursor.setWithOffset(origin, dir);
        return level.getBlockState(cursor);
    }
}
