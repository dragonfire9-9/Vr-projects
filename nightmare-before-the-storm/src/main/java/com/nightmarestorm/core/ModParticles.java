package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The custom particle library. Client behaviour lives in client.particle. */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, NightmareStorm.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ETHEREAL_MOTE = reg("ethereal_mote");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPIRIT_DUST = reg("spirit_dust");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIST = reg("mist");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRIMSON_ENERGY = reg("crimson_energy");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CORRUPTED_SMOKE = reg("corrupted_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER = reg("ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DISTORTED_LIGHT = reg("distorted_light");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GHOST_TRAIL = reg("ghost_trail");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RESIDUE = reg("residue");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PORTAL_WARP = reg("portal_warp");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = reg("spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DEBRIS = reg("debris");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FOOTPRINT = reg("footprint");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RUNE = reg("rune");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ENERGY_BURST = reg("energy_burst");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STORM_STREAK = reg("storm_streak");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_MIST = reg("blood_mist");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ASH = reg("ash");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> reg(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }

    private ModParticles() {}
}
