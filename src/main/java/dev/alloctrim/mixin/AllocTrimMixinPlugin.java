package dev.alloctrim.mixin;

import dev.alloctrim.config.AllocTrimConfig;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Conditional mixin plugin allowing each optimization subsystem to be toggled
 * cleanly in {@code config/alloctrim.json}.
 */
public final class AllocTrimMixinPlugin implements IMixinConfigPlugin {
    private AllocTrimConfig config;

    @Override
    public void onLoad(String mixinPackage) {
        this.config = AllocTrimConfig.get();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (config == null) {
            return true;
        }
        if (mixinClassName.contains(".mixin.ai.")) {
            return config.enableAiOptimizations;
        }
        if (mixinClassName.contains(".mixin.collision.")) {
            return config.enableCollisionOptimizations;
        }
        if (mixinClassName.contains(".mixin.redstone.")) {
            return config.enableRedstoneOptimizations;
        }
        if (mixinClassName.contains(".mixin.physics.")) {
            return config.enablePhysicsOptimizations;
        }
        if (mixinClassName.contains(".mixin.tick.")) {
            return config.enableDistantTickCulling;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
