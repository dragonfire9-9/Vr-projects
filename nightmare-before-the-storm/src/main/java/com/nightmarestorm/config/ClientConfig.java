package com.nightmarestorm.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Visual, audio and accessibility settings. Everything expensive can be turned down. */
public final class ClientConfig {
    public enum Quality { LOW, MEDIUM, HIGH, ULTRA }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Quality> QUALITY;
    public static final ModConfigSpec.DoubleValue PARTICLE_DENSITY;
    public static final ModConfigSpec.IntValue PARTICLE_BUDGET;
    public static final ModConfigSpec.BooleanValue POST_EFFECTS;
    public static final ModConfigSpec.BooleanValue BLOOM;
    public static final ModConfigSpec.BooleanValue CHROMATIC;
    public static final ModConfigSpec.BooleanValue FILM_GRAIN;
    public static final ModConfigSpec.DoubleValue FOG_DENSITY;
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    public static final ModConfigSpec.BooleanValue HEAD_BOB;
    public static final ModConfigSpec.BooleanValue REDUCE_FLASHING;
    public static final ModConfigSpec.BooleanValue SUBTITLES;
    public static final ModConfigSpec.DoubleValue SUBTITLE_SCALE;
    public static final ModConfigSpec.DoubleValue TEXT_SPEED;
    public static final ModConfigSpec.BooleanValue LETTERBOX;
    public static final ModConfigSpec.BooleanValue CUSTOM_TITLE_SCREEN;
    public static final ModConfigSpec.BooleanValue CUSTOM_SKY;
    public static final ModConfigSpec.BooleanValue DISABLE_CONTROL_INVERSION;
    public static final ModConfigSpec.DoubleValue MUSIC_VOLUME;
    public static final ModConfigSpec.DoubleValue AMBIENCE_VOLUME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("graphics");
        QUALITY = b.comment("Preset for atmospheric effects. LOW is safe for integrated graphics.").defineEnum("quality", Quality.HIGH);
        PARTICLE_DENSITY = b.comment("Multiplier for ambient particles.").defineInRange("particleDensity", 1.0, 0.0, 2.0);
        PARTICLE_BUDGET = b.comment("Hard cap on live custom particles.").defineInRange("particleBudget", 900, 50, 4000);
        POST_EFFECTS = b.comment("Screen-space post processing (distortion, grading, vignette).").define("postEffects", true);
        BLOOM = b.comment("Bloom-like glow pass (part of post processing).").define("bloom", true);
        CHROMATIC = b.comment("Chromatic aberration during supernatural events.").define("chromaticAberration", true);
        FILM_GRAIN = b.define("filmGrain", true);
        FOG_DENSITY = b.comment("Multiplier on the Otherworld's fog distance (lower = thicker).").defineInRange("fogDistance", 1.0, 0.4, 2.5);
        CUSTOM_SKY = b.define("customSky", true);
        b.pop();
        b.push("camera");
        CAMERA_SHAKE = b.defineInRange("cameraShake", 1.0, 0.0, 1.5);
        HEAD_BOB = b.comment("Breathing / walking camera motion.").define("headBob", true);
        LETTERBOX = b.define("cinematicLetterbox", true);
        b.pop();
        b.push("accessibility");
        REDUCE_FLASHING = b.comment("Softens lightning and strobing effects.").define("reduceFlashing", false);
        SUBTITLES = b.define("subtitles", true);
        SUBTITLE_SCALE = b.defineInRange("subtitleScale", 1.0, 0.75, 2.0);
        TEXT_SPEED = b.comment("Characters per tick for dialogue typewriter.").defineInRange("textSpeed", 1.4, 0.3, 10.0);
        DISABLE_CONTROL_INVERSION = b.comment("Disables the Stormbringer's control-inversion effect.").define("disableControlInversion", false);
        b.pop();
        b.push("audio");
        MUSIC_VOLUME = b.defineInRange("musicVolume", 0.8, 0.0, 1.0);
        AMBIENCE_VOLUME = b.defineInRange("ambienceVolume", 1.0, 0.0, 1.0);
        b.pop();
        b.push("interface");
        CUSTOM_TITLE_SCREEN = b.define("customTitleScreen", true);
        b.pop();
        SPEC = b.build();
    }

    public static float particleScale() {
        float q = switch (QUALITY.get()) { case LOW -> 0.35f; case MEDIUM -> 0.65f; case HIGH -> 1f; case ULTRA -> 1.4f; };
        return q * PARTICLE_DENSITY.get().floatValue();
    }

    private ClientConfig() {}
}
