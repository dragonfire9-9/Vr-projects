package com.nightmarestorm.client.cine;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.fx.ScreenEffects;
import com.nightmarestorm.client.gui.Dialogue;
import com.nightmarestorm.client.gui.TitleOverlay;
import com.nightmarestorm.network.CinematicPayload;
import com.nightmarestorm.story.CinematicScript;
import com.nightmarestorm.story.Cinematics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Plays a {@link CinematicScript} locally: drives the camera (see the camera mixin), runs cues,
 * and reports letterbox/fade amounts for the overlay. Pressing nothing skips it — cinematics are short
 * and the server keeps the player safe while one plays.
 */
public final class CinematicPlayer {
    private static CinematicScript script;
    private static Vec3 anchor = Vec3.ZERO;
    private static float yaw;
    private static int tick;
    private static int cue;

    public static void start(CinematicPayload p) {
        CinematicScript s = Cinematics.get(p.script());
        if (s == null) {
            NightmareStorm.LOG.warn("Unknown cinematic {}", p.script());
            return;
        }
        script = s;
        anchor = new Vec3(p.x(), p.y(), p.z());
        yaw = p.yaw();
        tick = 0;
        cue = 0;
        Dialogue.clear();
    }

    public static boolean active() { return script != null; }

    public static void stop() { script = null; }

    public static void tick() {
        if (script == null) return;
        while (cue < script.cues.size() && script.cues.get(cue).tick() <= tick) run(script.cues.get(cue++));
        if (++tick > script.duration) script = null;
    }

    private static void run(CinematicScript.Cue c) {
        Minecraft mc = Minecraft.getInstance();
        switch (c.type()) {
            case SAY -> Dialogue.say(c.a(), c.b(), c.d());
            case FX -> ScreenEffects.add(Integer.parseInt(c.a()), c.f(), c.d());
            case TITLE -> TitleOverlay.show(c.a(), c.d());
            case LIGHT -> com.nightmarestorm.client.light.LightDirector.cue(c.a(), c.f(), c.d() > 0 ? c.d() : script.duration - c.tick() + 10);
            case SOUND -> {
                ResourceLocation id = c.a().contains(":") ? ResourceLocation.parse(c.a()) : NightmareStorm.id(c.a());
                SoundEvent ev = BuiltInRegistries.SOUND_EVENT.get(id);
                if (ev != null && mc.player != null) {
                    Vec3 cam = cameraPos(0);
                    mc.getSoundManager().play(new SimpleSoundInstance(ev, SoundSource.AMBIENT, c.f(), Float.parseFloat(c.b()),
                            mc.player.getRandom(), cam.x, cam.y, cam.z));
                }
            }
        }
    }

    private static CinematicScript.Key key(float partial) {
        return script.sample(Math.min(tick + partial, script.duration));
    }

    public static Vec3 cameraPos(float partial) {
        if (script == null) return Vec3.ZERO;
        return CinematicScript.toWorld(anchor, yaw, key(partial).pos());
    }

    /** {yaw, pitch, roll} in degrees, looking from the camera towards the key's look-at point. */
    public static float[] cameraRot(float partial) {
        CinematicScript.Key k = key(partial);
        Vec3 from = CinematicScript.toWorld(anchor, yaw, k.pos());
        Vec3 to = CinematicScript.toWorld(anchor, yaw, k.look());
        Vec3 d = to.subtract(from);
        float ry = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float rp = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        return new float[]{ry, rp, k.roll()};
    }

    public static float fov(float partial) { return key(partial).fov(); }

    /** 0..1 black-bar amount. */
    public static float letterbox(float partial) {
        if (script == null || !script.letterbox) return 0;
        float t = tick + partial;
        return Mth.clamp(Math.min(t / 15f, (script.duration - t) / 15f), 0, 1);
    }

    /** 0..1 fade-to-black amount at the start and end. */
    public static float fade(float partial) {
        if (script == null) return 0;
        float t = tick + partial;
        float in = script.fadeIn > 0 ? 1 - Mth.clamp(t / script.fadeIn, 0, 1) : 0;
        float out = script.fadeOut > 0 ? 1 - Mth.clamp((script.duration - t) / script.fadeOut, 0, 1) : 0;
        return Math.max(in, out);
    }

    private CinematicPlayer() {}
}
