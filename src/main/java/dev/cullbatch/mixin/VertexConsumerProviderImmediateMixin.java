package dev.cullbatch.mixin;

import dev.cullbatch.batching.ImmediateModeBatcher;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VertexConsumerProvider.Immediate.class)
public abstract class VertexConsumerProviderImmediateMixin {

    @Inject(method = "draw(Lnet/minecraft/client/render/RenderLayer;)V", at = @At("HEAD"), cancellable = true)
    private void cullbatch$deferCompatibleLayerFlush(RenderLayer layer, CallbackInfo ci) {
        VertexConsumerProvider.Immediate self = (VertexConsumerProvider.Immediate) (Object) this;
        if (ImmediateModeBatcher.tryDeferFlush(self, layer)) {
            ci.cancel();
        }
    }
}
