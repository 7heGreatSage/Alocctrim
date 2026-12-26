package dev.alloctrim.mixin.physics;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a fast primitive distance-squared rejection before entity push math
 * inside crowded mob farms and cramming loops.
 */
@Mixin(Entity.class)
public abstract class EntityPushMixin {
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void alloctrim$fastRejectPush(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self == other || self.isPassengerOfSameVehicle(other)) {
            ci.cancel();
            return;
        }
        double dx = other.getX() - self.getX();
        double dz = other.getZ() - self.getZ();
        double horizSq = dx * dx + dz * dz;
        double maxSpan = (self.getBbWidth() + other.getBbWidth()) * 0.5 + 0.05;
        if (horizSq > maxSpan * maxSpan) {
            Metrics.PHYSICS_FAST_PATHS.increment();
            Metrics.ALLOCATIONS_AVOIDED.increment();
            ci.cancel();
            return;
        }
        // Reject vertical misses cheaply without touching AABB allocations.
        double dy = other.getY() - self.getY();
        if (dy > self.getBbHeight() || -dy > other.getBbHeight()) {
            Metrics.PHYSICS_FAST_PATHS.increment();
            ci.cancel();
        }
    }

    @SuppressWarnings("unused")
    private static double alloctrim$primitiveDistSq(Entity a, Entity b) {
        return AllocScratch.distSq(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
    }
}
