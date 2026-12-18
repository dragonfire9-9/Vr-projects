package dev.zenith.client.mixin;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.event.events.Render3DEvent;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "renderWorld", at = @At("TAIL"))
    private void zenith$renderWorld(net.minecraft.client.render.RenderTickCounter tickCounter, CallbackInfo ci) {
        MatrixStack matrices = new MatrixStack();
        float tickDelta = tickCounter.getTickDelta(false);
        ZenithClient.EVENT_BUS.post(new Render3DEvent(matrices, tickDelta));
    }
}
