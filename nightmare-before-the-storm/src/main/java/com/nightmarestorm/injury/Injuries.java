package com.nightmarestorm.injury;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.core.PlayerNightmareData;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Applies injury profiles, spectral severance and their gameplay consequences. */
public final class Injuries {
    public static final int SEVER_DURATION = 20 * 150;
    private static final ResourceLocation ARM_DAMAGE = NightmareStorm.id("severed_arm_damage");
    private static final ResourceLocation ARM_SPEED = NightmareStorm.id("severed_arm_speed");
    private static final ResourceLocation LEG_SPEED = NightmareStorm.id("severed_leg_speed");
    private static final ResourceLocation LEG_JUMP = NightmareStorm.id("severed_leg_jump");

    public static void apply(LivingEntity victim, InjuryProfile p, float damage) {
        if (!ServerConfig.INJURIES.get() || p == InjuryProfile.NONE || victim.level().isClientSide) return;
        RandomSource r = victim.getRandom();
        boolean any = false;
        if (r.nextFloat() < p.bleedChance()) {
            int amp = victim.hasEffect(ModEffects.BLEEDING) ? Math.min(2, victim.getEffect(ModEffects.BLEEDING).getAmplifier() + 1) : 0;
            any |= add(victim, ModEffects.BLEEDING, p.bleedTicks(), amp);
        }
        if (r.nextFloat() < p.fractureChance()) {
            any |= add(victim, ModEffects.FRACTURED, p.fractureTicks(), 0);
            victim.level().playSound(null, victim.blockPosition(), ModSounds.INJURY_FRACTURE.get(), SoundSource.PLAYERS, 0.9f, 0.9f);
            if (victim instanceof ServerPlayer sp) ModNetwork.fx(sp, ScreenFxPayload.SHAKE, 0.8f, 12);
        }
        if (r.nextFloat() < p.distortChance()) {
            any |= add(victim, ModEffects.DISTORTED, p.distortTicks(), 0);
            if (victim instanceof ServerPlayer sp) ModNetwork.fx(sp, ScreenFxPayload.DISTORT, 1f, 40);
        }
        if (r.nextFloat() < p.hexChance()) {
            int ticks = p.hexTicks();
            if (victim instanceof Player pl && com.nightmarestorm.item.TalismanItem.carries(pl)) ticks /= 2;
            any |= add(victim, ModEffects.HEXED, ticks, 0);
        }
        if (p.sealTicks() > 0) any |= add(victim, ModEffects.SEALED, p.sealTicks(), 0);
        if (p.staticTicks() > 0) any |= add(victim, ModEffects.STATIC, p.staticTicks(), 0);
        if (p.terrorTicks() > 0) any |= add(victim, ModEffects.TERROR, p.terrorTicks(), 0);
        if (victim instanceof ServerPlayer sp && ServerConfig.SPECTRAL_SEVERANCE.get() && r.nextFloat() < p.severChance()) {
            sever(sp, Limb.VALUES[r.nextInt(Limb.VALUES.length)]);
            any = true;
        }
        if (any && victim instanceof ServerPlayer sp && damage >= 4f) ModNetwork.fx(sp, ScreenFxPayload.BLUR_HURT, Math.min(1f, damage / 10f), 20);
    }

    private static boolean add(LivingEntity e, Holder<MobEffect> effect, int ticks, int amp) {
        return e.addEffect(new MobEffectInstance(effect, ticks, amp, false, true, true));
    }

    /** Spectral Severance: the limb drifts loose as a translucent echo. Non-graphic, recoverable. */
    public static void sever(ServerPlayer player, Limb limb) {
        PlayerNightmareData data = ModAttachments.of(player);
        if (data.isSevered(limb)) return;
        data.sever(limb, SEVER_DURATION);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), ModSounds.INJURY_SEVER.get(), SoundSource.PLAYERS, 1f, 1f);
        level.sendParticles(ModParticles.GHOST_TRAIL.get(), player.getX(), player.getY() + 1.2, player.getZ(), 14, 0.3, 0.4, 0.3, 0.02);
        ModNetwork.fx(player, ScreenFxPayload.CHROMATIC, 1f, 30);
        player.displayClientMessage(Component.translatable("injury.nightmarestorm.severed." + limb.name().toLowerCase())
                .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC), true);
    }

    public static void restore(ServerPlayer player, Limb limb) {
        ModAttachments.of(player).restore(limb);
        player.level().playSound(null, player.blockPosition(), ModSounds.INJURY_HEAL.get(), SoundSource.PLAYERS, 1f, 1.1f);
    }

    /** Called every tick for each server player: counts down limbs and keeps penalties in sync. */
    public static void tickLimbs(ServerPlayer player, PlayerNightmareData data) {
        for (Limb limb : Limb.VALUES) {
            int i = limb.ordinal();
            if (data.limbTimers[i] > 0 && --data.limbTimers[i] == 0) {
                data.dirty = true;
                player.level().playSound(null, player.blockPosition(), ModSounds.INJURY_HEAL.get(), SoundSource.PLAYERS, 0.7f, 1.2f);
            }
        }
        if (player.tickCount % 10 != 0) return;
        modifier(player, Attributes.ATTACK_DAMAGE, ARM_DAMAGE, data.isSevered(Limb.RIGHT_ARM), -0.5);
        modifier(player, Attributes.ATTACK_SPEED, ARM_SPEED, data.isSevered(Limb.RIGHT_ARM), -0.3);
        modifier(player, Attributes.MOVEMENT_SPEED, LEG_SPEED, data.isSevered(Limb.LEGS), -0.3);
        modifier(player, Attributes.JUMP_STRENGTH, LEG_JUMP, data.isSevered(Limb.LEGS), -0.35);
    }

    private static void modifier(Player player, Holder<Attribute> attr, ResourceLocation id, boolean active, double amount) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst == null) return;
        if (active) inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else inst.removeModifier(id);
    }

    /** True if the player may not sprint (fracture or spectral legs). */
    public static boolean sprintBlocked(Player player) {
        return player.hasEffect(ModEffects.FRACTURED) || ModAttachments.of(player).isSevered(Limb.LEGS);
    }

    private Injuries() {}
}
