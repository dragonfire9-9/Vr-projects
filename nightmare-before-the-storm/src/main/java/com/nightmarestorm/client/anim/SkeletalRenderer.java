package com.nightmarestorm.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nightmarestorm.NightmareStorm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Renderer for every skeletal creature: textures at {@code textures/entity/<id>.png}, an optional
 * emissive overlay at {@code <id>_glow.png} (eyes, runes, storm cores) drawn full-bright,
 * and optional translucency for spectral beings.
 */
public class SkeletalRenderer<T extends Mob> extends MobRenderer<T, SkeletalModel<T>> {
    private final ResourceLocation texture;
    private final ResourceLocation glow;
    private final Function<T, Float> alpha;
    private Boolean hasGlow;

    public SkeletalRenderer(EntityRendererProvider.Context ctx, String id, String[] actions, BiFunction<T, Float, String> base, Function<T, Float> alpha) {
        super(ctx, new SkeletalModel<>(id, actions, base), 0.6f);
        this.texture = NightmareStorm.id("textures/entity/" + id + ".png");
        this.glow = NightmareStorm.id("textures/entity/" + id + "_glow.png");
        this.alpha = alpha;
        addLayer(new GlowLayer(this));
    }

    @Override public ResourceLocation getTextureLocation(T e) { return texture; }

    @Override
    public void render(T e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        SkeletonDef d = model.def();
        if (d != null) shadowRadius = d.shadow;
        model.setAlpha(alpha == null ? 1f : alpha.apply(e));
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(T e, PoseStack pose, float partial) {
        SkeletonDef d = model.def();
        if (d != null && d.scale != 1f) pose.scale(d.scale, d.scale, d.scale);
    }

    @Override
    protected RenderType getRenderType(T e, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    protected float getFlipDegrees(T e) {
        // Skeletal creatures play their own death clip when they have one.
        return AnimationLibrary.clips(model.id).containsKey("death") ? 0 : 90;
    }

    private boolean glowExists() {
        if (hasGlow == null) hasGlow = Minecraft.getInstance().getResourceManager().getResource(glow).isPresent();
        return hasGlow;
    }

    private final class GlowLayer extends RenderLayer<T, SkeletalModel<T>> {
        GlowLayer(RenderLayerParent<T, SkeletalModel<T>> parent) { super(parent); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float limbSwing, float limbAmount, float partial, float age, float headYaw, float headPitch) {
            if (!glowExists() || e.isInvisible()) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(glow));
            getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
    }
}
