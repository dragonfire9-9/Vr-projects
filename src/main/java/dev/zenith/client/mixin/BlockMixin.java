package dev.zenith.client.mixin;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.module.modules.visual.XRay;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true, require = 0)
    private static void zenith$shouldDrawSide(BlockState state, BlockState otherState,
                                              net.minecraft.util.math.Direction side,
                                              CallbackInfoReturnable<Boolean> cir) {
        XRay xr = ZenithClient.MODULES == null ? null : ZenithClient.MODULES.get(XRay.class);
        if (xr == null || !xr.isEnabled()) return;
        // Only the configured ore blocks render; everything else goes invisible.
        if (xr.shouldShow(state.getBlock())) {
            cir.setReturnValue(!xr.shouldShow(otherState.getBlock()));
        } else {
            cir.setReturnValue(false);
        }
    }
}
