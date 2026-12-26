package dev.alloctrim.mixin.collision;

import dev.alloctrim.util.Metrics;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits empty-shape and zero-delta collision queries with primitive
 * comparisons before descending into {@link VoxelShape} coordinate lists.
 */
@Mixin(Shapes.class)
public abstract class ShapesMixin {
    @Inject(
            method = "collide(Lnet/minecraft/core/Direction$Axis;Lnet/minecraft/world/phys/AABB;Ljava/lang/Iterable;D)D",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void alloctrim$fastZeroDeltaCollide(
            Direction.Axis axis,
            AABB collisionBox,
            Iterable<VoxelShape> possibleHits,
            double desiredOffset,
            CallbackInfoReturnable<Double> cir
    ) {
        if (Math.abs(desiredOffset) < 1.0E-7) {
            Metrics.COLLISION_FAST_PATHS.increment();
            cir.setReturnValue(0.0);
        }
    }
}
