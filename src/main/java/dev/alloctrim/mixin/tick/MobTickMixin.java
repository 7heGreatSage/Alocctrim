package dev.alloctrim.mixin.tick;

import dev.alloctrim.config.AllocTrimConfig;
import dev.alloctrim.util.Metrics;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Secondary AI-step guard inside {@link Mob#serverAiStep()} to strip redundant
 * goal/target selector updates on mid-distance ticks when no player is nearby.
 */
@Mixin(Mob.class)
public abstract class MobTickMixin {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void alloctrim$throttleDistantAiStep(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (self.level().isClientSide() || self.getTarget() instanceof Player) {
            return;
        }
        AllocTrimConfig cfg = AllocTrimConfig.get();
        if (self.level().getNearestPlayer(self, cfg.nearDistance) != null) {
            return;
        }
        int interval = cfg.midTickInterval;
        if (interval > 1 && ((self.tickCount + self.getId()) % interval) != 0) {
            Metrics.AI_CHECKS_SKIPPED.increment();
            Metrics.DISTANT_TICKS_CULLED.increment();
            ci.cancel();
        }
    }
}
