package dev.alloctrim.mixin.ai;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Replaces temporary {@code Vec3} subtraction in look-angle computation with
 * primitive {@code double} deltas and {@link Mth#atan2}.
 */
@Mixin(LookControl.class)
public abstract class LookControlMixin {
    @Shadow @Final protected Mob mob;
    @Shadow protected double wantedX;
    @Shadow protected double wantedY;
    @Shadow protected double wantedZ;

    @Inject(method = "getXRotD", at = @At("HEAD"), cancellable = true)
    private void alloctrim$primitiveGetXRotD(CallbackInfoReturnable<Optional<Float>> cir) {
        double dx = this.wantedX - this.mob.getX();
        double dy = this.wantedY - this.mob.getEyeY();
        double dz = this.wantedZ - this.mob.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        Metrics.ALLOCATIONS_AVOIDED.increment();
        if (Math.abs(dy) <= 1.0E-5 && Math.abs(horiz) <= 1.0E-5) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        cir.setReturnValue(Optional.of((float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)))));
    }

    @Inject(method = "getYRotD", at = @At("HEAD"), cancellable = true)
    private void alloctrim$primitiveGetYRotD(CallbackInfoReturnable<Optional<Float>> cir) {
        double dx = this.wantedX - this.mob.getX();
        double dz = this.wantedZ - this.mob.getZ();
        Metrics.ALLOCATIONS_AVOIDED.increment();
        if (AllocScratch.horizDistSq(this.wantedX, this.wantedZ, this.mob.getX(), this.mob.getZ()) <= 1.0E-10) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        cir.setReturnValue(Optional.of((float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F));
    }
}
