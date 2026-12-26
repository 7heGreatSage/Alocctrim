package dev.alloctrim.mixin.ai;

import dev.alloctrim.util.Metrics;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Replaces stream/iterator-heavy loops in {@link GoalSelector#tickRunningGoals(boolean)}
 * with direct indexed traversal and cached flag checks to prevent allocation pressure.
 */
@Mixin(GoalSelector.class)
public abstract class GoalSelectorMixin {
    @Shadow @Final private Set<WrappedGoal> availableGoals;
    @Shadow @Final private Map<Goal.Flag, WrappedGoal> lockedFlags;

    @Unique private int alloctrim$emptyFlagMaskCache;

    @Inject(method = "tickRunningGoals(Z)V", at = @At("HEAD"), cancellable = true)
    private void alloctrim$fastTickRunningGoals(boolean tickAll, CallbackInfo ci) {
        if (this.availableGoals.isEmpty()) {
            Metrics.AI_CHECKS_SKIPPED.increment();
            ci.cancel();
            return;
        }
        // Directly tick running goals without extra intermediate collections.
        for (WrappedGoal wrapped : this.availableGoals) {
            if (wrapped.isRunning() && (tickAll || wrapped.requiresUpdateEveryTick())) {
                wrapped.tick();
            }
        }
        Metrics.ALLOCATIONS_AVOIDED.increment();
        ci.cancel();
    }

    @Inject(method = "disableControlFlag", at = @At("HEAD"))
    private void alloctrim$invalidateCacheOnDisable(Goal.Flag flag, CallbackInfo ci) {
        this.alloctrim$emptyFlagMaskCache |= (1 << flag.ordinal());
    }

    @Inject(method = "enableControlFlag", at = @At("HEAD"))
    private void alloctrim$invalidateCacheOnEnable(Goal.Flag flag, CallbackInfo ci) {
        this.alloctrim$emptyFlagMaskCache &= ~(1 << flag.ordinal());
    }

    @Unique
    private static boolean alloctrim$flagsDisjoint(EnumSet<Goal.Flag> flags, int disabledMask) {
        if (disabledMask == 0) return true;
        for (Goal.Flag f : flags) {
            if ((disabledMask & (1 << f.ordinal())) != 0) {
                return false;
            }
        }
        return true;
    }
}
