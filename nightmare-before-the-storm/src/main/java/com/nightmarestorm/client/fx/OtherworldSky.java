package com.nightmarestorm.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.world.RegionMap;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The Otherworld sky: no sun, no moon, no stars — a low, bruised gradient with the Storm's glow
 * on the eastern horizon (always towards the Eye), growing as the player travels, and sheet
 * lightning in the clouds.
 */
public class OtherworldSky extends DimensionSpecialEffects {
    public OtherworldSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        float[] f = Atmosphere.fogColor();
        return new Vec3(f[0], f[1], f[2]);
    }

    @Override public boolean isFoggyAt(int x, int z) { return false; }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partial, com.mojang.blaze3d.vertex.PoseStack pose, double x, double y, double z, Matrix4f mv, Matrix4f proj) {
        return true; // no vanilla clouds
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f modelView, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        if (!ClientConfig.CUSTOM_SKY.get()) return false;
        Vec3 cam = camera.getPosition();
        float[] top = Atmosphere.skyTop();
        float[] fog = Atmosphere.fogColor();
        // Storm glow strength: grows with progress towards the Eye.
        double toEye = Math.hypot(RegionMap.EYE.getX() - cam.x, RegionMap.EYE.getZ() - cam.z);
        float glow = Mth.clamp(1f - (float) (toEye / 2200.0), 0.1f, 1f);
        float flash = ScreenEffects.flash(com.nightmarestorm.network.ScreenFxPayload.LIGHTNING, partial);
        float sheet = (level.getGameTime() % 173 < 3) && glow > 0.5f ? 0.15f : 0f;
        float eyeAngle = (float) Math.atan2(RegionMap.EYE.getZ() - cam.z, RegionMap.EYE.getX() - cam.x);

        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = new Matrix4f(modelView);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int seg = 32;
        float r = 100f;
        // Bands from the horizon (fog colour) up to the zenith (top colour), with the storm glow added by azimuth.
        float[] heights = {-0.3f, 0f, 0.15f, 0.4f, 1f};
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            for (int k = 0; k < heights.length - 1; k++) {
                float h0 = heights[k], h1 = heights[k + 1];
                quad(b, m, r, a0, a1, h0, h1, top, fog, glow, eyeAngle, flash + sheet);
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void quad(BufferBuilder b, Matrix4f m, float r, float a0, float a1, float h0, float h1, float[] top, float[] fog, float glow, float eyeAngle, float flash) {
        float[][] v = {{a0, h0}, {a1, h0}, {a1, h1}, {a0, h0}, {a1, h1}, {a0, h1}};
        for (float[] p : v) {
            float a = p[0], h = p[1];
            float t = Mth.clamp((h + 0.1f) / 1.1f, 0, 1);
            float cr = Mth.lerp(t, fog[0], top[0]), cg = Mth.lerp(t, fog[1], top[1]), cb = Mth.lerp(t, fog[2], top[2]);
            // Glow: concentrated near the horizon towards the Eye.
            float facing = Mth.cos(a - eyeAngle);
            float g = Math.max(0, facing) * Math.max(0, 1 - Math.abs(h - 0.05f) * 3f) * glow;
            cr += g * 0.25f; cg += g * 0.32f; cb += g * 0.45f;
            cr += flash; cg += flash; cb += flash * 1.2f;
            float horiz = Mth.sqrt(Math.max(0, 1 - h * h));
            b.addVertex(m, Mth.cos(a) * r * horiz, h * r, Mth.sin(a) * r * horiz)
                    .setColor(Math.min(1, cr), Math.min(1, cg), Math.min(1, cb), 1f);
        }
    }
}
