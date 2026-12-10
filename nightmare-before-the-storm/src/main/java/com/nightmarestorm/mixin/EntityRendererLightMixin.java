package com.nightmarestorm.mixin;

import com.nightmarestorm.client.light.DynamicLights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Creatures and players walking near a carried light are lit by it. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererLightMixin<T extends Entity> {
    @Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
    private void nightmarestorm$dynamic(T entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        int dyn = DynamicLights.lightAt(pos);
        if (dyn > cir.getReturnValueI()) cir.setReturnValue(dyn);
    }
}
