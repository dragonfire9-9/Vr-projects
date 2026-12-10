package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.injury.NightmareEffect;
import com.nightmarestorm.injury.NightmareEffect.Kind;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Injury and supernatural status effects. */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, NightmareStorm.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = EFFECTS.register("bleeding",
            () -> new NightmareEffect(Kind.BLEEDING, MobEffectCategory.HARMFUL, 0x7A0E14));
    public static final DeferredHolder<MobEffect, MobEffect> FRACTURED = EFFECTS.register("fractured",
            () -> new NightmareEffect(Kind.FRACTURED, MobEffectCategory.HARMFUL, 0xBFB8A8)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, NightmareStorm.id("effect.fractured.speed"), -0.22, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, NightmareStorm.id("effect.fractured.jump"), -0.25, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> DISTORTED = EFFECTS.register("distorted",
            () -> new NightmareEffect(Kind.DISTORTED, MobEffectCategory.HARMFUL, 0x6B4C9A));
    public static final DeferredHolder<MobEffect, MobEffect> HEXED = EFFECTS.register("hexed",
            () -> new NightmareEffect(Kind.HEXED, MobEffectCategory.HARMFUL, 0x3C5A2A)
                    .addAttributeModifier(Attributes.MAX_HEALTH, NightmareStorm.id("effect.hexed.health"), -4.0, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> SEALED = EFFECTS.register("sealed",
            () -> new NightmareEffect(Kind.SEALED, MobEffectCategory.HARMFUL, 0xC9A23A));
    public static final DeferredHolder<MobEffect, MobEffect> STATIC = EFFECTS.register("static",
            () -> new NightmareEffect(Kind.STATIC, MobEffectCategory.HARMFUL, 0x8FB8DE)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, NightmareStorm.id("effect.static.jump"), -1.0, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> TERROR = EFFECTS.register("terror",
            () -> new NightmareEffect(Kind.TERROR, MobEffectCategory.HARMFUL, 0x1E1E2A)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, NightmareStorm.id("effect.terror.attack"), -0.2, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, NightmareStorm.id("effect.terror.mine"), -0.3, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> WARDED = EFFECTS.register("warded",
            () -> new NightmareEffect(Kind.WARDED, MobEffectCategory.BENEFICIAL, 0xE8D9A0));

    private ModEffects() {}
}
