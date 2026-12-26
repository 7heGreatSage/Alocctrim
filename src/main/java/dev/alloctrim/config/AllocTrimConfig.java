package dev.alloctrim.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Runtime and mixin-load-time configuration for AllocTrim.
 * Stored at {@code config/alloctrim.json}.
 */
public final class AllocTrimConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("alloctrim/config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("alloctrim.json");

    private static volatile AllocTrimConfig instance;

    // Mixin module toggles (evaluated during mixin plugin startup)
    public boolean enableAiOptimizations = true;
    public boolean enableCollisionOptimizations = true;
    public boolean enableRedstoneOptimizations = true;
    public boolean enablePhysicsOptimizations = true;
    public boolean enableDistantTickCulling = true;

    // Distant entity tick distance tiers (blocks)
    public double nearDistance = 32.0;
    public double midDistance = 64.0;
    public double farDistance = 112.0;

    // Tick intervals (1 = every tick, 4 = once every 4 ticks)
    public int midTickInterval = 2;
    public int farTickInterval = 6;
    public int veryFarTickInterval = 16;

    // Entity AI throttling
    public int targetScanInterval = 10;
    public int distantPathRecomputeInterval = 8;

    // Entity tick exemptions
    public boolean exemptBosses = true;
    public boolean exemptNamedEntities = true;
    public boolean exemptTamedEntities = true;
    public boolean exemptLeashedEntities = true;
    public boolean exemptProjectiles = true;
    public boolean exemptRaiders = true;
    public boolean exemptVillagers = false;

    public Set<String> exemptEntityIds = new HashSet<>(Set.of(
            "minecraft:ender_dragon",
            "minecraft:wither",
            "minecraft:warden",
            "minecraft:iron_golem",
            "minecraft:shulker"
    ));

    // Computed squared distances (transient)
    private transient double nearDistSq;
    private transient double midDistSq;
    private transient double farDistSq;

    private void recomputeDerived() {
        this.nearDistSq = nearDistance * nearDistance;
        this.midDistSq = midDistance * midDistance;
        this.farDistSq = farDistance * farDistance;
        if (midTickInterval < 1) midTickInterval = 1;
        if (farTickInterval < 1) farTickInterval = 1;
        if (veryFarTickInterval < 1) veryFarTickInterval = 1;
        if (targetScanInterval < 1) targetScanInterval = 1;
        if (distantPathRecomputeInterval < 1) distantPathRecomputeInterval = 1;
    }

    public double nearDistSq() { return nearDistSq; }
    public double midDistSq() { return midDistSq; }
    public double farDistSq() { return farDistSq; }

    public static AllocTrimConfig get() {
        AllocTrimConfig local = instance;
        if (local == null) {
            synchronized (AllocTrimConfig.class) {
                local = instance;
                if (local == null) {
                    local = load();
                    instance = local;
                }
            }
        }
        return local;
    }

    public static synchronized void reload() {
        instance = load();
    }

    private static AllocTrimConfig load() {
        AllocTrimConfig cfg = new AllocTrimConfig();
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                AllocTrimConfig parsed = GSON.fromJson(reader, AllocTrimConfig.class);
                if (parsed != null) {
                    cfg = parsed;
                }
            } catch (Exception ex) {
                LOGGER.warn("[AllocTrim] Failed to read {}, falling back to defaults: {}", CONFIG_PATH, ex.getMessage());
            }
        } else {
            save(cfg);
        }
        cfg.recomputeDerived();
        return cfg;
    }

    private static void save(AllocTrimConfig cfg) {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(cfg, writer);
            }
        } catch (IOException ex) {
            LOGGER.warn("[AllocTrim] Failed to save {}: {}", CONFIG_PATH, ex.getMessage());
        }
    }
}
