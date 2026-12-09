package com.nightmarestorm.mixin;

import com.nightmarestorm.client.light.LightDirector;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Grades every lightmap cell (block level x, sky level y) with the current light mood. */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @ModifyArg(method = "updateLightTexture",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"), index = 2)
    private int nightmarestorm$grade(int block, int sky, int abgr) {
        return LightDirector.grade(block, sky, abgr);
    }
}
