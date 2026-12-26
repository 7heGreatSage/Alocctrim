package dev.alloctrim.mixin.physics;

import dev.alloctrim.util.AllocScratch;
import dev.alloctrim.util.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces temporary {@link BlockPos} allocations in {@link LivingEntity} friction
 * and ground-state lookups with {@link AllocScratch}'s reusable {@link BlockPos.MutableBlockPos}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPhysicsMixin extends Entity {
    protected LivingEntityPhysicsMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Redirect(
            method = "travel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;getBlockPosBelowThatAffectsMyMovement()Lnet/minecraft/core/BlockPos;"
            ),
            require = 0
    )
    private BlockPos alloctrim$mutableBlockPosBelow(LivingEntity self) {
        Metrics.ALLOCATIONS_AVOIDED.increment();
        Metrics.PHYSICS_FAST_PATHS.increment();
        BlockPos.MutableBlockPos pos = AllocScratch.get().posA;
        pos.set(
                Mth.floor(self.getX()),
                Mth.floor(self.getY() - 0.500001),
                Mth.floor(self.getZ())
        );
        return pos;
    }
}
