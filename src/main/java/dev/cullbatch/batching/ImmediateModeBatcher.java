package dev.cullbatch.batching;

import dev.cullbatch.CullBatchConfig;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Coalesces repeated immediate-mode draw(RenderLayer) flushes into deferred
 * single-pass GPU submissions per frame phase for text, HUD elements,
 * hitboxes/lines, particles, and hologram/label layers.
 */
public final class ImmediateModeBatcher {
    private static final Set<RenderLayer> PENDING_LAYERS = new LinkedHashSet<>();

    private static boolean batchingActive = false;
    private static boolean flushingNow = false;
    private static VertexConsumerProvider.Immediate activeProvider = null;

    private static int deferredDrawCount = 0;
    private static int flushedBatchCount = 0;

    private ImmediateModeBatcher() {}

    public static void beginPhase(VertexConsumerProvider.Immediate provider) {
        if (!CullBatchConfig.get().batcherEnabled || provider == null) {
            batchingActive = false;
            return;
        }
        activeProvider = provider;
        batchingActive = true;
        deferredDrawCount = 0;
        flushedBatchCount = 0;
    }

    public static boolean isBatchingActive() {
        return batchingActive && !flushingNow && CullBatchConfig.get().batcherEnabled;
    }

    /**
     * Called from VertexConsumerProviderImmediateMixin when draw(RenderLayer) is invoked.
     * Returns true if the flush was deferred into the active batch.
     */
    public static boolean tryDeferFlush(VertexConsumerProvider.Immediate provider, RenderLayer layer) {
        if (!isBatchingActive() || provider != activeProvider) {
            return false;
        }
        BatchLayerKey key = BatchLayerKey.classify(layer);
        if (!key.isBatchable()) {
            return false;
        }

        PENDING_LAYERS.add(layer);
        deferredDrawCount++;

        // Prevent unbounded memory growth on heavy modded frames
        if (PENDING_LAYERS.size() >= CullBatchConfig.get().maxBufferedLayers) {
            flushAll();
        }
        return true;
    }

    public static void flushAll() {
        if (flushingNow || activeProvider == null || PENDING_LAYERS.isEmpty()) {
            return;
        }
        flushingNow = true;
        try {
            for (RenderLayer layer : PENDING_LAYERS) {
                activeProvider.draw(layer);
                flushedBatchCount++;
            }
            PENDING_LAYERS.clear();
        } finally {
            flushingNow = false;
        }
    }

    public static void endPhase() {
        flushAll();
        batchingActive = false;
        activeProvider = null;
    }

    public static int getDeferredDrawCount() {
        return deferredDrawCount;
    }

    public static int getFlushedBatchCount() {
        return flushedBatchCount;
    }
}
