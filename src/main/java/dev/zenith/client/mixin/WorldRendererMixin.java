package dev.zenith.client.mixin;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.module.modules.visual.Fullbright;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "getLightmapCoordinates(Lnet/minecraft/world/BlockRenderView;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void zenith$fullbright(CallbackInfoReturnable<Integer> cir) {
        Fullbright fb = ZenithClient.MODULES == null ? null : ZenithClient.MODULES.get(Fullbright.class);
        if (fb != null && fb.isEnabled()) cir.setReturnValue(15728880);
    }
}
