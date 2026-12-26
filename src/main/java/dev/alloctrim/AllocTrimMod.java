package dev.alloctrim;

import com.mojang.brigadier.CommandDispatcher;
import dev.alloctrim.config.AllocTrimConfig;
import dev.alloctrim.util.Metrics;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AllocTrimMod implements ModInitializer {
    public static final String MOD_ID = "alloctrim";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        AllocTrimConfig config = AllocTrimConfig.get();
        LOGGER.info(
                "[AllocTrim] Initialized for Minecraft 1.21.11 | AI={} Collision={} Redstone={} Physics={} DistantTick={}",
                config.enableAiOptimizations,
                config.enableCollisionOptimizations,
                config.enableRedstoneOptimizations,
                config.enablePhysicsOptimizations,
                config.enableDistantTickCulling
        );

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                registerCommands(dispatcher)
        );
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("alloctrim")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("stats")
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal(Metrics.formatSummary()),
                                    false
                            );
                            return 1;
                        }))
                .then(Commands.literal("reset")
                        .executes(ctx -> {
                            Metrics.reset();
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("[AllocTrim] Counters reset."),
                                    false
                            );
                            return 1;
                        }))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            AllocTrimConfig.reload();
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("[AllocTrim] Config reloaded (runtime thresholds updated; mixin toggles apply on restart)."),
                                    false
                            );
                            return 1;
                        }))
        );
    }
}
