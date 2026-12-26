package dev.cullbatch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CullBatchConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("cullbatch.json");

    // Hook 1: Ray-traced / Hierarchical Occlusion Culling
    public boolean occlusionCullingEnabled = true;
    public boolean cullEntities = true;
    public boolean cullItemFrames = true;
    public boolean cullBlockEntities = true;
    public double minCullDistance = 3.0;
    public double maxRayDistance = 96.0;
    public double sampleMargin = 0.05;
    public int maxRaySteps = 128;

    // Hook 2: Immediate-Mode Batcher
    public boolean batcherEnabled = true;
    public boolean batchText = true;
    public boolean batchHud = true;
    public boolean batchHitboxes = true;
    public boolean batchParticles = true;
    public boolean batchHolograms = true;
    public int maxBufferedLayers = 32;

    // Telemetry
    public boolean logStatsPeriodic = false;

    private static CullBatchConfig instance = new CullBatchConfig();

    public static CullBatchConfig get() {
        return instance;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            instance = new CullBatchConfig();
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            CullBatchConfig loaded = GSON.fromJson(reader, CullBatchConfig.class);
            if (loaded != null) {
                instance = loaded;
            }
        } catch (IOException e) {
            CullBatchClient.LOGGER.warn("Failed to read CullBatch config, using defaults", e);
            instance = new CullBatchConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            CullBatchClient.LOGGER.warn("Failed to save CullBatch config", e);
        }
    }
}
