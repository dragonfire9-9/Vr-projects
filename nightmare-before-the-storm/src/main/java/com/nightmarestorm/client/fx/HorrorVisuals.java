package com.nightmarestorm.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.network.HorrorVisualPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Hallucinations that exist only on one player's screen: figures at the edge of sight that are gone
 * when looked at, footsteps that stop when you turn, a light far off in the fog, a friend who is no
 * longer alive standing between the trees.
 */
public final class HorrorVisuals {
    private static final ResourceLocation FIGURE = NightmareStorm.id("textures/misc/silhouette.png");
    private static final ResourceLocation LIGHT = NightmareStorm.id("textures/misc/distant_light.png");

    private static final class Vision {
        final int kind, friend;
        final Vec3 pos;
        final float yaw;
        int life;
        final int total;
        int watched;
        int fadeOut = -1;
        int steps;

        Vision(int kind, int friend, Vec3 pos, float yaw, int life) {
            this.kind = kind; this.friend = friend; this.pos = pos; this.yaw = yaw; this.life = life; this.total = life;
        }
    }

    private static final List<Vision> ACTIVE = new ArrayList<>();

    public static void add(HorrorVisualPayload p) {
        int kind = p.kind() & 15, friend = (p.kind() >> 4) - 1;
        Vision v = new Vision(kind, friend, new Vec3(p.x(), p.y(), p.z()), p.yaw(), p.duration());
        Minecraft mc = Minecraft.getInstance();
        if (kind == HorrorVisualPayload.WHISPER && mc.player != null) {
            Vec3 side = mc.player.getLookAngle().yRot((mc.player.getRandom().nextBoolean() ? 1 : -1) * Mth.HALF_PI).scale(1.2);
            Vec3 at = mc.player.getEyePosition().add(side);
            mc.getSoundManager().play(new SimpleSoundInstance(ModSounds.EVT_WHISPER_CLOSE.get(), SoundSource.AMBIENT, 0.8f, 0.9f, mc.player.getRandom(), at.x, at.y, at.z));
            return;
        }
        ACTIVE.add(v);
    }

    public static void clear() { ACTIVE.clear(); }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) { ACTIVE.clear(); return; }
        for (Iterator<Vision> it = ACTIVE.iterator(); it.hasNext(); ) {
            Vision v = it.next();
            if (--v.life <= 0) { it.remove(); continue; }
            if (v.fadeOut >= 0 && --v.fadeOut <= 0) { it.remove(); continue; }
            Vec3 to = v.pos.add(0, 1, 0).subtract(p.getEyePosition());
            double dot = to.normalize().dot(p.getLookAngle());
            switch (v.kind) {
                case HorrorVisualPayload.FOOTSTEPS_BEHIND -> {
                    // Steps keep coming from behind; they stop the moment the player turns.
                    if (dot > 0.3) { it.remove(); continue; }
                    if (v.life % 9 == 0) {
                        Vec3 at = p.position().subtract(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3.5 - v.steps * 0.15));
                        v.steps++;
                        mc.getSoundManager().play(new SimpleSoundInstance(ModSounds.AMB_FOOTSTEPS.get(), SoundSource.AMBIENT, 0.55f, 0.9f + p.getRandom().nextFloat() * 0.1f, p.getRandom(), at.x, at.y, at.z));
                    }
                }
                case HorrorVisualPayload.SILHOUETTE, HorrorVisualPayload.CORNER_FIGURE, HorrorVisualPayload.FALSE_FRIEND -> {
                    // Looked at directly for a moment (or approached): it is gone.
                    if (dot > 0.985 || to.length() < 6) v.watched++;
                    if (v.watched > (v.kind == HorrorVisualPayload.CORNER_FIGURE ? 2 : 8) && v.fadeOut < 0) {
                        v.fadeOut = 6;
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WATCHER_VANISH.get(), 1f, 0.15f));
                    }
                }
                default -> {}
            }
        }
    }

    public static void render(PoseStack pose, Camera camera, float partial) {
        if (ACTIVE.isEmpty()) return;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 cam = camera.getPosition();
        for (Vision v : ACTIVE) {
            boolean light = v.kind == HorrorVisualPayload.DISTANT_LIGHT;
            if (!light && v.kind != HorrorVisualPayload.SILHOUETTE && v.kind != HorrorVisualPayload.CORNER_FIGURE && v.kind != HorrorVisualPayload.FALSE_FRIEND) continue;
            float age = v.total - v.life + partial;
            float alpha = Mth.clamp(age / 10f, 0, 1) * Mth.clamp((v.life - partial) / 10f, 0, 1);
            if (v.fadeOut >= 0) alpha *= Mth.clamp((v.fadeOut - partial) / 6f, 0, 1);
            if (alpha <= 0.01f) continue;
            pose.pushPose();
            pose.translate(v.pos.x - cam.x, v.pos.y - cam.y, v.pos.z - cam.z);
            float w, h;
            int r = 10, g = 10, b = 12;
            if (light) {
                pose.mulPose(camera.rotation());
                w = h = 1.4f + Mth.sin(age * 0.2f) * 0.2f;
                r = 255; g = 220; b = 160;
            } else {
                // Figures turn to face the player on the Y axis only.
                pose.mulPose(Axis.YP.rotationDegrees(-camera.getYRot() + 180));
                w = 0.9f;
                h = v.kind == HorrorVisualPayload.CORNER_FIGURE ? 2.3f : 2.0f;
                if (v.kind == HorrorVisualPayload.FALSE_FRIEND && v.friend >= 0) {
                    int c = new int[]{0xD9A441, 0x8FB3D9, 0xC77FB8}[Math.min(2, v.friend)];
                    r = (c >> 16 & 255) / 4; g = (c >> 8 & 255) / 4; b = (c & 255) / 4;
                }
                pose.translate(0, h / 2, 0);
            }
            VertexConsumer vc = buffers.getBuffer(light ? RenderType.entityTranslucentEmissive(LIGHT) : RenderType.entityTranslucent(FIGURE));
            Matrix4f m = pose.last().pose();
            int a = (int) (alpha * (light ? 230 : 235));
            vertex(vc, pose, m, -w / 2, -h / 2, 0, 1, r, g, b, a, light);
            vertex(vc, pose, m, w / 2, -h / 2, 1, 1, r, g, b, a, light);
            vertex(vc, pose, m, w / 2, h / 2, 1, 0, r, g, b, a, light);
            vertex(vc, pose, m, -w / 2, h / 2, 0, 0, r, g, b, a, light);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void vertex(VertexConsumer vc, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int r, int g, int b, int a, boolean bright) {
        vc.addVertex(m, x, y, 0).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(bright ? 0xF000F0 : 0x200020).setNormal(pose.last(), 0, 1, 0);
    }

    private HorrorVisuals() {}
}
