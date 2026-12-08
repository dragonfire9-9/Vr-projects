package com.nightmarestorm.injury;

import com.nightmarestorm.core.ModDamageTypes;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shared implementation for the mod's status effects. Behaviour that needs a per-tick hook lives
 * here; attribute penalties are declared in ModEffects; event-driven rules live in InjuryEvents.
 */
public class NightmareEffect extends MobEffect {
    public enum Kind { BLEEDING, FRACTURED, DISTORTED, HEXED, SEALED, STATIC, TERROR, WARDED }

    private final Kind kind;

    public NightmareEffect(Kind kind, MobEffectCategory category, int color) {
        super(category, color);
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return switch (kind) {
            case BLEEDING -> true; // interval logic handled in applyEffectTick (depends on sprinting)
            case HEXED, TERROR -> duration % 40 == 0;
            default -> false;
        };
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) return true;
        switch (kind) {
            case BLEEDING -> {
                // Exertion opens the wound: sprinting bleeds twice as fast.
                int interval = Math.max(10, 50 - amplifier * 12);
                if (entity.isSprinting()) interval /= 2;
                if (entity.tickCount % interval == 0) {
                    entity.hurt(ModDamageTypes.source(level, ModDamageTypes.BLEEDING), 1.0f);
                    level.sendParticles(ModParticles.BLOOD_MIST.get(), entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                            3, 0.2, 0.3, 0.2, 0.01);
                    if (entity.getRandom().nextInt(3) == 0)
                        level.playSound(null, entity.blockPosition(), ModSounds.INJURY_BLEED.get(), SoundSource.PLAYERS, 0.4f, 0.9f + entity.getRandom().nextFloat() * 0.2f);
                }
            }
            case HEXED -> level.sendParticles(ModParticles.CORRUPTED_SMOKE.get(), entity.getX(), entity.getY() + 0.2, entity.getZ(), 2, 0.3, 0.1, 0.3, 0.0);
            case TERROR -> {
                if (entity.getRandom().nextInt(3) == 0)
                    level.playSound(null, entity.blockPosition(), ModSounds.AMB_HEARTBEAT.get(), SoundSource.PLAYERS, 0.5f, 1.2f);
            }
            default -> {}
        }
        return true;
    }

    /** Convenience: does this entity currently suffer {@code kind}? */
    public static boolean has(LivingEntity e, Kind kind) {
        return switch (kind) {
            case BLEEDING -> e.hasEffect(ModEffects.BLEEDING);
            case FRACTURED -> e.hasEffect(ModEffects.FRACTURED);
            case DISTORTED -> e.hasEffect(ModEffects.DISTORTED);
            case HEXED -> e.hasEffect(ModEffects.HEXED);
            case SEALED -> e.hasEffect(ModEffects.SEALED);
            case STATIC -> e.hasEffect(ModEffects.STATIC);
            case TERROR -> e.hasEffect(ModEffects.TERROR);
            case WARDED -> e.hasEffect(ModEffects.WARDED);
        };
    }
}
