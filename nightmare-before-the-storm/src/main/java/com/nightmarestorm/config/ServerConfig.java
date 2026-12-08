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
        SPEC = b.build();
    }

    private ServerConfig() {}
}
