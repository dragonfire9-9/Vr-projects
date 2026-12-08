package com.nightmarestorm.mixin;

import com.nightmarestorm.client.cine.CinematicPlayer;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the camera along the active cinematic's path, detached from the player. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch, float roll);

    @Inject(method = "setup", at = @At("TAIL"))
    private void nightmarestorm$cinematic(BlockGetter level, Entity entity, boolean detachedIn, boolean mirrored, float partial, CallbackInfo ci) {
        if (!CinematicPlayer.active()) return;
        detached = true;
        setPosition(CinematicPlayer.cameraPos(partial));
        float[] r = CinematicPlayer.cameraRot(partial);
        setRotation(r[0], r[1], r[2]);
    }
}
