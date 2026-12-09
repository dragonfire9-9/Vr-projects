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
    public static final ModConfigSpec.ConfigValue<String> LOBBY_SERVICE;
    public static final ModConfigSpec.BooleanValue GLITCH_BUTTON;
    public static final ModConfigSpec.BooleanValue PROXIMITY_VOICE;
    public static final ModConfigSpec.BooleanValue PUSH_TO_TALK;
    public static final ModConfigSpec.DoubleValue VOICE_VOLUME;
    public static final ModConfigSpec.DoubleValue VOICE_RANGE;
    public static final ModConfigSpec.DoubleValue VOICE_THRESHOLD, MIC_GAIN;
    public static final ModConfigSpec.BooleanValue LIGHT_GRADING;
    public static final ModConfigSpec.BooleanValue MIMIC_VOICE_OPT_IN;
    public static final ModConfigSpec.DoubleValue MIMIC_VOICE_PITCH;
    public static final ModConfigSpec.DoubleValue MIMIC_VOICE_TIMBRE;
    public static final ModConfigSpec.BooleanValue DYNAMIC_LIGHTS;
    public static final ModConfigSpec.IntValue DYNAMIC_LIGHT_INTERVAL;
    public static final ModConfigSpec.BooleanValue VIEW_MODEL_MOTION;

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
        GLITCH_BUTTON = b.comment("Shows the corrupted multiplayer entry in the title screen's bottom-left corner.").define("glitchMultiplayerButton", true);
        VIEW_MODEL_MOTION = b.comment("Breathing, walk and run sway on first-person hands and held items.").define("viewModelMotion", true);
        b.pop();
        b.push("multiplayer");
        LOBBY_SERVICE = b.comment("Address of the central lobby service (see docs/DESIGN.md, "Multiplayer lobby").").define("lobbyService", "http://127.0.0.1:25580");
        PROXIMITY_VOICE = b.comment("Proximity voice chat. Off by default. Your microphone is opened only while this is on (with push-to-talk,",
                "only while the key is held). Voice is streamed live through the game server and never recorded or kept.").define("proximityVoice", false);
        PUSH_TO_TALK = b.comment("If false, voice is sent whenever the microphone level passes the threshold.").define("pushToTalk", true);
        VOICE_VOLUME = b.defineInRange("voiceVolume", 1.0, 0.0, 2.0);
        VOICE_THRESHOLD = b.comment("Voice activation level in dBFS when push-to-talk is off.").defineInRange("voiceActivationThreshold", -42.0, -70.0, -10.0);
        MIC_GAIN = b.comment("Microphone gain applied before sending.").defineInRange("microphoneGain", 1.0, 0.0, 4.0);
        VOICE_RANGE = b.comment("Distance in blocks at which other players' voices fade out.").defineInRange("voiceRange", 32.0, 8.0, 64.0);
        b.pop();
        b.push("mimicry");
        MIMIC_VOICE_OPT_IN = b.comment("Allow Mimics to imitate you with a SYNTHETIC voice built from the two settings below.",
                "Your real voice is never recorded, stored, cloned or sent for this. Off by default.").define("allowSyntheticVoiceImitation", false);
        MIMIC_VOICE_PITCH = b.comment("Pitch of your synthetic imitation, 0 = low, 1 = high.").defineInRange("syntheticVoicePitch", 0.5, 0.0, 1.0);
        MIMIC_VOICE_TIMBRE = b.comment("Breathiness of your synthetic imitation, 0 = clear, 1 = breathy.").defineInRange("syntheticVoiceTimbre", 0.4, 0.0, 1.0);
        b.pop();
        b.push("lighting");
        DYNAMIC_LIGHTS = b.comment("Held lanterns, candles and torches light the world around you.").define("dynamicLights", true);
        LIGHT_GRADING = b.comment("Coloured, flickering and pulsing light per region, boss and scene, moonlight, and lightning that lights the world.")
                .define("lightGrading", true);
        DYNAMIC_LIGHT_INTERVAL = b.comment("Ticks between dynamic light updates. Higher is cheaper.").defineInRange("dynamicLightInterval", 2, 1, 10);
        b.pop();
        SPEC = b.build();
    }

    public static float particleScale() {
        float q = switch (QUALITY.get()) { case LOW -> 0.35f; case MEDIUM -> 0.65f; case HIGH -> 1f; case ULTRA -> 1.4f; };
        return q * PARTICLE_DENSITY.get().floatValue();
    }

    private ClientConfig() {}
}
