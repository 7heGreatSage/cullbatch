package dev.cullbatch.batching;

import dev.cullbatch.CullBatchConfig;
import net.minecraft.client.render.RenderLayer;

import java.util.Locale;

/**
 * Classifies immediate-mode RenderLayers into batchable categories
 * (text, HUD quads, hitboxes/lines, particles, holograms/labels).
 */
public enum BatchLayerKey {
    TEXT,
    HUD,
    HITBOX_LINE,
    PARTICLE,
    HOLOGRAM,
    UNBATCHED;

    public static BatchLayerKey classify(RenderLayer layer) {
        if (layer == null) return UNBATCHED;
        CullBatchConfig cfg = CullBatchConfig.get();
        String name = layer.toString().toLowerCase(Locale.ROOT);

        if (cfg.batchText && (name.contains("text") || name.contains("font"))) {
            return TEXT;
        }
        if (cfg.batchHitboxes && (name.contains("lines") || name.contains("line_strip") || name.contains("debug"))) {
            return HITBOX_LINE;
        }
        if (cfg.batchParticles && name.contains("particle")) {
            return PARTICLE;
        }
        if (cfg.batchHolograms && (name.contains("see_through") || name.contains("label") || name.contains("hologram"))) {
            return HOLOGRAM;
        }
        if (cfg.batchHud && (name.contains("gui") || name.contains("hud"))) {
            return HUD;
        }
        return UNBATCHED;
    }

    public boolean isBatchable() {
        return this != UNBATCHED;
    }
}
