package com.nightmarestorm.client.voice;

import com.mojang.blaze3d.platform.InputConstants;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.network.VoiceFramePayload;
import com.nightmarestorm.network.VoicePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proximity voice chat, client side: owns the capture thread, one {@link VoiceSpeaker} per player heard,
 * the push-to-talk key and the "who is talking" HUD. Everything is off until the player turns
 * {@code proximityVoice} on in the mod's config screen.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID, value = Dist.CLIENT)
public final class ProximityVoice {
    public static final KeyMapping PUSH_TO_TALK = new KeyMapping("key.nightmarestorm.push_to_talk",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.nightmarestorm");

    private static final Map<Integer, VoiceSpeaker> SPEAKERS = new ConcurrentHashMap<>();
    private static VoiceCapture capture;
    private static Thread captureThread;

    public static void receive(VoicePayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientConfig.PROXIMITY_VOICE.get() || mc.level == null || mc.player == null || p.speaker() == mc.player.getId()) return;
        long now = System.currentTimeMillis();
        VoiceSpeaker s = SPEAKERS.compute(p.speaker(), (k, old) -> old == null || old.ended ? new VoiceSpeaker(k) : old);
        s.push(p.seq(), AdpcmCodec.decode(p.data(), VoiceCapture.BLOCK), now);
        // (Re)start playback once enough is buffered: first time, after the stream ran dry, or if the engine dropped it.
        boolean idle = s.sound == null || s.streamDone
                || now - s.playedAt > 1000 && !mc.getSoundManager().isActive(s.sound);
        if (idle && s.queue.size() >= VoiceSpeaker.PREBUFFER) {
            s.streamDone = false;
            s.playedAt = now;
            s.sound = new VoiceSoundInstance(s);
            mc.getSoundManager().play(s.sound);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        boolean inWorld = mc.level != null && mc.player != null && mc.getConnection() != null
                && mc.getConnection().hasChannel(VoiceFramePayload.TYPE);
        boolean wanted = inWorld && ClientConfig.PROXIMITY_VOICE.get();
        if (wanted && capture == null) {
            capture = new VoiceCapture();
            captureThread = new Thread(capture, "Nightmare voice capture");
            captureThread.setDaemon(true);
            captureThread.start();
        }
        if (capture != null) {
            capture.pushToTalk = ClientConfig.PUSH_TO_TALK.get();
            capture.keyHeld = wanted && mc.screen == null && PUSH_TO_TALK.isDown();
            capture.thresholdDb = ClientConfig.VOICE_THRESHOLD.get();
            capture.gain = ClientConfig.MIC_GAIN.get();
            capture.wanted = wanted;
        }
        SPEAKERS.values().removeIf(s -> s.ended && s.queue.isEmpty());
        if (mc.level != null && mc.player != null) {
            Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
            for (VoiceSpeaker s : SPEAKERS.values()) {
                Entity who = mc.level.getEntity(s.entityId);
                if (who == null) continue;
                if ((mc.player.tickCount + s.entityId) % 4 == 0) s.clarityTarget = lineOfSight(mc, ear, who.getEyePosition());
                s.clarity = Mth.lerp(0.35f, s.clarity, s.clarityTarget);
            }
        }
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut e) {
        if (capture != null) capture.wanted = false;
        SPEAKERS.values().forEach(s -> s.ended = true);
        SPEAKERS.clear();
    }

    /** Top-right: your own microphone state, then everyone you can currently hear, with a level meter. */
    public static void hud(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (capture != null && capture.wanted) {
            if (capture.failed) rows.add(new Row(Component.translatable("voice.nightmarestorm.no_mic"), 0, 0xFF8A8A8A, false));
            else if (capture.transmitting) rows.add(new Row(Component.translatable("voice.nightmarestorm.you"), capture.level, 0xFFE0473A, true));
        }
        for (VoiceSpeaker s : SPEAKERS.values()) {
            if (!s.speaking(now) || mc.level == null) continue;
            Entity who = mc.level.getEntity(s.entityId);
            if (who == null) continue;
            int color = s.clarity > 0.7f ? 0xFFE8DCC0 : 0xFF9A9282;   // greyed when they're behind walls
            rows.add(new Row(who.getName(), s.level, color, true));
        }
        int y = 6;
        for (Row r : rows) {
            int w = mc.font.width(r.name) + (r.meter ? 22 : 8);
            int x = g.guiWidth() - w - 6;
            g.fill(x - 3, y - 2, x + w + 1, y + 10, 0x90000000);
            if (r.meter) {
                drawMic(g, x, y, r.color);
                for (int i = 0; i < 3; i++) {
                    boolean lit = r.level > (i + 0.5f) / 4f;
                    int h = 3 + i * 2;
                    g.fill(x + 7 + i * 3, y + 8 - h, x + 9 + i * 3, y + 8, lit ? r.color : 0x50FFFFFF);
                }
                g.drawString(mc.font, r.name, x + 19, y, r.color, false);
            } else {
                g.drawString(mc.font, r.name, x + 4, y, r.color, false);
            }
            y += 13;
        }
    }

    /** 1 with a clear path, 0.35 through one wall, 0 through two or more. */
    static float lineOfSight(Minecraft mc, Vec3 from, Vec3 to) {
        Vec3 at = from;
        for (int walls = 0; walls < 2; walls++) {
            var hit = mc.level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() == HitResult.Type.MISS) return walls == 0 ? 1f : 0.35f;
            Vec3 dir = to.subtract(at).normalize();
            at = hit.getLocation().add(dir.scale(1.05));
            if (at.distanceToSqr(to) < 1) return walls == 0 ? 1f : 0.35f;
        }
        return 0f;
    }

    private static void drawMic(GuiGraphics g, int x, int y, int c) {
        g.fill(x + 1, y, x + 4, y + 5, c);
        g.fill(x, y + 3, x + 1, y + 6, c);
        g.fill(x + 4, y + 3, x + 5, y + 6, c);
        g.fill(x + 1, y + 6, x + 4, y + 7, c);
        g.fill(x + 2, y + 7, x + 3, y + 9, c);
    }

    private record Row(Component name, float level, int color, boolean meter) {}

    private ProximityVoice() {}
}
