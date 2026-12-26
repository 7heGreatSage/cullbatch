package dev.cullbatch;

import dev.cullbatch.batching.ImmediateModeBatcher;
import dev.cullbatch.culling.OcclusionCuller;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CullBatchClient implements ClientModInitializer {
    public static final String MOD_ID = "cullbatch";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static KeyBinding toggleCullingKey;
    private static KeyBinding toggleBatcherKey;
    private static int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        CullBatchConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "general"));
        toggleCullingKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cullbatch.toggle_culling",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F7,
                category
        ));
        toggleBatcherKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cullbatch.toggle_batcher",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleCullingKey.wasPressed()) {
                CullBatchConfig cfg = CullBatchConfig.get();
                cfg.occlusionCullingEnabled = !cfg.occlusionCullingEnabled;
                CullBatchConfig.save();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("CullBatch occlusion culling: " + (cfg.occlusionCullingEnabled ? "ON" : "OFF")),
                            true
                    );
                }
            }
            while (toggleBatcherKey.wasPressed()) {
                CullBatchConfig cfg = CullBatchConfig.get();
                cfg.batcherEnabled = !cfg.batcherEnabled;
                CullBatchConfig.save();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("CullBatch immediate batcher: " + (cfg.batcherEnabled ? "ON" : "OFF")),
                            true
                    );
                }
            }

            if (CullBatchConfig.get().logStatsPeriodic && (++tickCounter % 100 == 0)) {
                LOGGER.info(
                        "Frame stats | Entities culled: {}/{} | BlockEntities culled: {}/{} | Draw calls deferred: {}",
                        OcclusionCuller.getEntitiesCulled(),
                        OcclusionCuller.getEntitiesChecked(),
                        OcclusionCuller.getBlockEntitiesCulled(),
                        OcclusionCuller.getBlockEntitiesChecked(),
                        ImmediateModeBatcher.getDeferredDrawCount()
                );
            }
        });

        LOGGER.info("CullBatch initialized for Minecraft 1.21.11 (occlusion culling + immediate-mode batcher)");
    }
}
