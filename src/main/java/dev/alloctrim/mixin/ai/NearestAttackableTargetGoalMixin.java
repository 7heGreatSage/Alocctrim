package dev.alloctrim.mixin.ai;

import dev.alloctrim.config.AllocTrimConfig;
import dev.alloctrim.util.Metrics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Staggers expensive entity target box scans across ticks per entity ID hash
 * so hundreds of mobs do not scan AABBs on the exact same tick.
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalMixin<T extends LivingEntity> extends TargetGoal {
    protected NearestAttackableTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void alloctrim$staggerTargetScan(CallbackInfoReturnable<Boolean> cir) {
        int interval = AllocTrimConfig.get().targetScanInterval;
        if (interval > 1) {
            // Deterministic stagger using entity ID so scans spread evenly across ticks.
            if (((this.mob.tickCount + this.mob.getId()) % interval) != 0) {
                Metrics.AI_CHECKS_SKIPPED.increment();
                cir.setReturnValue(false);
            }
        }
    }
}
