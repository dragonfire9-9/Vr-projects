package com.nightmarestorm.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

import java.util.function.Function;

/** Camera-facing, full-bright, pulsing sprite for energy projectiles. */
public class OrbRenderer<T extends Entity> extends EntityRenderer<T> {
    private final Function<T, ResourceLocation> texture;
    private final float size;

    public OrbRenderer(EntityRendererProvider.Context ctx, Function<T, ResourceLocation> texture, float size) {
        super(ctx);
        this.texture = texture;
        this.size = size;
    }

    @Override
    public void render(T e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, e.getBbHeight() / 2, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees((e.tickCount + partial) * 12f));
        float s = size * (1f + 0.15f * (float) Math.sin((e.tickCount + partial) * 0.6f));
        pose.scale(s, s, s);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(e)));
        Matrix4f m = pose.last().pose();
        vertex(vc, pose, m, -0.5f, -0.5f, 0, 1);
        vertex(vc, pose, m, 0.5f, -0.5f, 1, 1);
        vertex(vc, pose, m, 0.5f, 0.5f, 1, 0);
        vertex(vc, pose, m, -0.5f, 0.5f, 0, 0);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack pose, Matrix4f m, float x, float y, float u, float v) {
        vc.addVertex(m, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose.last(), 0, 1, 0);
    }

    @Override public ResourceLocation getTextureLocation(T e) { return texture.apply(e); }
}
