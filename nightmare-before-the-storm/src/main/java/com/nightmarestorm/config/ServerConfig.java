package com.nightmarestorm.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Gameplay settings, synced from the server. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue BOSS_HEALTH;
    public static final ModConfigSpec.DoubleValue CREATURE_DAMAGE;
    public static final ModConfigSpec.BooleanValue INJURIES;
    public static final ModConfigSpec.BooleanValue SPECTRAL_SEVERANCE;
    public static final ModConfigSpec.DoubleValue HORROR_EVENT_RATE;
    public static final ModConfigSpec.BooleanValue AUTO_START_CAMPAIGN;
    public static final ModConfigSpec.IntValue MANSION_DISTANCE;
    public static final ModConfigSpec.BooleanValue SCALE_BOSSES_WITH_PLAYERS;
    public static final ModConfigSpec.BooleanValue MIMICS;
    public static final ModConfigSpec.IntValue MIMIC_LIFETIME;
    public static final ModConfigSpec.DoubleValue MIMIC_RATE;
    public static final ModConfigSpec.DoubleValue MIMIC_TELLS;
    public static final ModConfigSpec.BooleanValue MIMIC_VOICES;
    public static final ModConfigSpec.BooleanValue VOICE_CHAT;
    public static final ModConfigSpec.DoubleValue VOICE_MAX_RANGE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("difficulty");
        BOSS_HEALTH = b.defineInRange("bossHealthMultiplier", 1.0, 0.25, 5.0);
        CREATURE_DAMAGE = b.defineInRange("creatureDamageMultiplier", 1.0, 0.25, 5.0);
        SCALE_BOSSES_WITH_PLAYERS = b.comment("Adds 40% boss health per extra player in the arena.").define("scaleBossesWithPlayers", true);
        b.pop();
        b.push("injuries");
        INJURIES = b.define("enabled", true);
        SPECTRAL_SEVERANCE = b.comment("Stylised, non-graphic 'spectral limb' effect from heavy supernatural attacks.").define("spectralSeverance", true);
        b.pop();
        b.push("campaign");
        AUTO_START_CAMPAIGN = b.comment("Build Ashgrave Manor and start the prologue when the first player joins.").define("autoStart", true);
        MANSION_DISTANCE = b.comment("Distance in blocks from world spawn to Ashgrave Manor.").defineInRange("mansionDistance", 72, 32, 512);
        HORROR_EVENT_RATE = b.comment("Multiplier on scripted-scare frequency.").defineInRange("horrorEventRate", 1.0, 0.0, 3.0);
        b.pop();
        b.push("mimics");
        MIMICS = b.comment("Mimics: Otherworld things that wear a teammate's (or a friend's) appearance to lure a straggler away.").define("enabled", true);
        MIMIC_LIFETIME = b.comment("Seconds a Mimic exists before it dissolves, counted from the moment it appears; nothing resets it.")
                .defineInRange("lifetimeSeconds", 30, 10, 120);
        MIMIC_RATE = b.comment("Multiplier on how often Mimics appear. 0 disables natural appearances.").defineInRange("appearanceRate", 1.0, 0.0, 3.0);
        MIMIC_TELLS = b.comment("How noticeable a Mimic's small mistakes are (missing shadow, wrong hand, wrong footsteps, flickers).")
                .defineInRange("tellStrength", 1.0, 0.25, 2.0);
        MIMIC_VOICES = b.comment("Server-wide switch for synthetic voice imitation. Even when on, a player is only ever imitated",
                "if they have opted in on their own client; their real voice is never recorded or sent.").define("syntheticVoices", true);
        b.pop();
        b.push("voice");
        VOICE_CHAT = b.comment("Relay proximity voice chat between players. The server only forwards it; nothing is recorded or kept.").define("proximityVoice", true);
        VOICE_MAX_RANGE = b.comment("Farthest distance in blocks a voice is sent. Each listener fades it out within their own range.")
                .defineInRange("maxRange", 48.0, 8.0, 96.0);
        b.pop();
        SPEC = b.build();
    }

    private ServerConfig() {}
}
