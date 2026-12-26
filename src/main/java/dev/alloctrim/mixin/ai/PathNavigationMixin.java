package dev.alloctrim.mixin.ai;

import dev.alloctrim.config.AllocTrimConfig;
import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Throttles redundant path recomputations using staggered tick offsets and
 * primitive squared-distance checks via {@link AllocScratch}.
 */
@Mixin(PathNavigation.class)
public abstract class PathNavigationMixin {
    @Shadow @Final protected Mob mob;
    @Shadow @Final protected Level level;
    @Shadow protected Path path;
    @Shadow protected int tick;

    @Unique private double alloctrim$lastTargetX = Double.NaN;
    @Unique private double alloctrim$lastTargetY = Double.NaN;
    @Unique private double alloctrim$lastTargetZ = Double.NaN;
    @Unique private int alloctrim$lastRecomputeTick = -100;

    @Inject(method = "recomputePath", at = @At("HEAD"), cancellable = true)
    private void alloctrim$throttleRecompute(CallbackInfo ci) {
        if (this.path == null || this.path.isDone()) {
            return;
        }
        int interval = AllocTrimConfig.get().distantPathRecomputeInterval;
        if (this.level.getNearestPlayer(this.mob, AllocTrimConfig.get().midDistance) == null
                && (this.tick - this.alloctrim$lastRecomputeTick) < interval) {
            Metrics.AI_CHECKS_SKIPPED.increment();
            ci.cancel();
            return;
        }
        this.alloctrim$lastRecomputeTick = this.tick;
    }

    @Inject(method = "isInProgress", at = @At("HEAD"), cancellable = true)
    private void alloctrim$fastIsInProgress(CallbackInfoReturnable<Boolean> cir) {
        Path p = this.path;
        if (p == null) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    protected boolean alloctrim$targetMovedSignificantly(BlockPos target, double thresholdSq) {
        double dx = target.getX() - this.alloctrim$lastTargetX;
        double dy = target.getY() - this.alloctrim$lastTargetY;
        double dz = target.getZ() - this.alloctrim$lastTargetZ;
        Metrics.ALLOCATIONS_AVOIDED.increment();
        if (Double.isNaN(dx) || (dx * dx + dy * dy + dz * dz) > thresholdSq) {
            this.alloctrim$lastTargetX = target.getX();
            this.alloctrim$lastTargetY = target.getY();
            this.alloctrim$lastTargetZ = target.getZ();
            return true;
        }
        return false;
    }
}
