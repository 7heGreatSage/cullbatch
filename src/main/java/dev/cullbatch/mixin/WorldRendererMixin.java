package dev.cullbatch.mixin;

import dev.cullbatch.batching.ImmediateModeBatcher;
import dev.cullbatch.culling.OcclusionCuller;
import net.minecraft.client.render.BufferBuilderStorage;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.world.ClientWorld;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    @Shadow
    private @Nullable ClientWorld world;

    @Shadow
    @Final
    private BufferBuilderStorage bufferBuilders;

    @Inject(method = "fillEntityRenderStates", at = @At("HEAD"))
    private void cullbatch$beginFrameCullingAndBatching(
            Camera camera,
            Frustum frustum,
            RenderTickCounter tickCounter,
            WorldRenderState renderStates,
            CallbackInfo ci
    ) {
        OcclusionCuller.beginFrame(camera, world);
        if (bufferBuilders != null) {
            ImmediateModeBatcher.beginPhase(bufferBuilders.getEntityVertexConsumers());
        }
    }

    @Inject(method = "fillBlockEntityRenderStates", at = @At("TAIL"))
    private void cullbatch$flushDeferredBatches(
            Camera camera,
            float tickProgress,
            WorldRenderState renderStates,
            CallbackInfo ci
    ) {
        ImmediateModeBatcher.endPhase();
    }
}
