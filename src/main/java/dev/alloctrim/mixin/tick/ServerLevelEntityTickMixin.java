package dev.alloctrim.mixin.tick;

import dev.alloctrim.config.AllocTrimConfig;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Strips unnecessary entity ticks for distant mobs using primitive nearest-player
 * squared-distance checks (zero {@code Vec3} allocation) and configurable tick tiers.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelEntityTickMixin {
    @Shadow @Final List<ServerPlayer> players;

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void alloctrim$cullDistantEntityTick(Entity entity, CallbackInfo ci) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        AllocTrimConfig cfg = AllocTrimConfig.get();
        if (alloctrim$isExempt(mob, cfg)) {
            return;
        }

        double minDistSq = alloctrim$nearestPlayerDistSq(mob);
        if (minDistSq <= cfg.nearDistSq()) {
            // Near tier: full vanilla tick every tick.
            return;
        }

        int interval;
        if (minDistSq <= cfg.midDistSq()) {
            interval = cfg.midTickInterval;
        } else if (minDistSq <= cfg.farDistSq()) {
            interval = cfg.farTickInterval;
        } else {
            interval = cfg.veryFarTickInterval;
        }

        if (interval > 1 && ((mob.tickCount + mob.getId()) % interval) != 0) {
            // Keep tickCount advancing so age/despawn timers remain accurate.
            mob.tickCount++;
            Metrics.DISTANT_TICKS_CULLED.increment();
            ci.cancel();
        }
    }

    @Unique
    private double alloctrim$nearestPlayerDistSq(Entity entity) {
        double ex = entity.getX();
        double ey = entity.getY();
        double ez = entity.getZ();
        double best = Double.MAX_VALUE;
        List<ServerPlayer> list = this.players;
        for (int i = 0, n = list.size(); i < n; i++) {
            ServerPlayer p = list.get(i);
            if (p.isSpectator()) continue;
            double dx = p.getX() - ex;
            double dy = p.getY() - ey;
            double dz = p.getZ() - ez;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < best) {
                best = dSq;
            }
        }
        return best;
    }

    @Unique
    private static boolean alloctrim$isExempt(Mob mob, AllocTrimConfig cfg) {
        if (mob.isVehicle() || mob.isPassenger()) {
            return true;
        }
        if (cfg.exemptBosses && (mob instanceof EnderDragon || mob instanceof WitherBoss)) {
            return true;
        }
        if (cfg.exemptNamedEntities && mob.hasCustomName()) {
            return true;
        }
        if (cfg.exemptTamedEntities && mob instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        if (cfg.exemptLeashedEntities && mob.isLeashed()) {
            return true;
        }
        if (cfg.exemptProjectiles && (Entity) mob instanceof Projectile) {
            return true;
        }
        if (cfg.exemptRaiders && mob instanceof Raider) {
            return true;
        }
        if (cfg.exemptVillagers && mob instanceof Villager) {
            return true;
        }
        if (mob.getTarget() != null && mob.getTarget() instanceof ServerPlayer) {
            return true;
        }
        if (!cfg.exemptEntityIds.isEmpty()) {
            String key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
            if (cfg.exemptEntityIds.contains(key)) {
                return true;
            }
        }
        return false;
    }
}
