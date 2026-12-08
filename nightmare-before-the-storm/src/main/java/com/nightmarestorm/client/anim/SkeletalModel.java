package com.nightmarestorm.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.entity.AnimatedEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiFunction;

/**
 * Entity model backed by a JSON skeleton. Re-bakes itself after a resource reload. Animation is
 * driven by {@link Animator}: the renderer picks a base clip each frame, actions come from synced data,
 * and procedural head-look plus breathing are layered on top.
 */
public class SkeletalModel<T extends Mob> extends EntityModel<T> {
    public final String id;
    private final String[] actions;
    private final BiFunction<T, Float, String> baseSelector;
    private final Map<T, Animator> animators = new WeakHashMap<>();
    private ModelPart root;
    private Map<String, ModelPart> parts = Map.of();
    private int bakedGeneration = -1;
    private boolean warned;
    private float alpha = 1f;

    public SkeletalModel(String id, String[] actions, BiFunction<T, Float, String> baseSelector) {
        super(net.minecraft.client.renderer.RenderType::entityTranslucent);
        this.id = id;
        this.actions = actions;
        this.baseSelector = baseSelector;
    }

    public SkeletonDef def() { return AnimationLibrary.skeleton(id); }

    private void ensureBaked() {
        if (bakedGeneration == AnimationLibrary.generation() && root != null) return;
        bakedGeneration = AnimationLibrary.generation();
        SkeletonDef d = def();
        if (d == null) {
            if (!warned) NightmareStorm.LOG.error("Missing skeleton '{}', using a placeholder cube", id);
            warned = true;
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().addBox(-4, 8, -4, 8, 16, 8), PartPose.ZERO);
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot();
            parts = Map.of("body", root.getChild("body"));
            return;
        }
        SkeletonDef.Baked b = d.bake();
        root = b.root();
        parts = b.parts();
    }

    public Animator animator(T e) { return animators.computeIfAbsent(e, k -> new Animator()); }

    public void setAlpha(float a) { alpha = a; }

    public ModelPart part(String name) { return parts.get(name); }

    @Override
    public void setupAnim(T e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        ensureBaked();
        Map<String, AnimationClip> clips = AnimationLibrary.clips(id);
        Animator a = animator(e);
        if (e instanceof AnimatedEntity ae) a.syncAction(ae.actionData(), actions, clips, age);
        a.setBase(e.deathTime > 0 && clips.containsKey("death") ? "death" : baseSelector.apply(e, limbAmount), clips, age);
        a.apply(parts, clips, age);
        // Procedural layers.
        ModelPart head = parts.get("head");
        if (head != null) {
            head.yRot += Mth.clamp(headYaw, -70, 70) * Mth.DEG_TO_RAD * 0.8f;
            head.xRot += Mth.clamp(headPitch, -50, 50) * Mth.DEG_TO_RAD * 0.8f;
        }
        ModelPart chest = parts.containsKey("chest") ? parts.get("chest") : parts.get("body");
        if (chest != null) {
            float breath = 1f + Mth.sin(age * 0.09f + e.getId()) * 0.012f;
            chest.xScale *= breath;
            chest.zScale *= breath;
        }
        // Walk cycles are scaled by how fast the creature actually moves.
        ModelPart legL = parts.get("leg_left"), legR = parts.get("leg_right");
        if (legL != null && legR != null && !clips.containsKey("walk")) {
            legL.xRot += Mth.cos(limbSwing * 0.6662f) * 1.2f * limbAmount;
            legR.xRot += Mth.cos(limbSwing * 0.6662f + Mth.PI) * 1.2f * limbAmount;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        ensureBaked();
        int a = (int) (((color >>> 24) & 0xFF) * alpha);
        root.render(pose, buffer, light, overlay, (a << 24) | (color & 0xFFFFFF));
    }
}
