package com.nightmarestorm.item;

import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.Injuries;
import com.nightmarestorm.injury.Limb;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Treatments for the injury system. Each cures one class of injury after a short, interruptible use. */
public class MedicalItem extends LoreItem {
    public enum Treatment { BANDAGE, SPLINT, LAUDANUM, HOLY_WATER, SPIRIT_THREAD }

    private final Treatment treatment;

    public MedicalItem(Properties props, Treatment treatment) {
        super(props, treatment == Treatment.SPIRIT_THREAD);
        this.treatment = treatment;
    }

    public Treatment treatment() { return treatment; }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return switch (treatment) {
            case BANDAGE -> 36;
            case SPLINT -> 60;
            case LAUDANUM, HOLY_WATER -> 28;
            case SPIRIT_THREAD -> 80;
        };
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return switch (treatment) {
            case LAUDANUM, HOLY_WATER -> UseAnim.DRINK;
            case BANDAGE, SPIRIT_THREAD -> UseAnim.BRUSH;
            case SPLINT -> UseAnim.BOW;
        };
    }

    private boolean needed(Player p) {
        return switch (treatment) {
            case BANDAGE -> p.hasEffect(ModEffects.BLEEDING) || p.getHealth() < p.getMaxHealth();
            case SPLINT -> p.hasEffect(ModEffects.FRACTURED);
            case LAUDANUM -> p.hasEffect(ModEffects.DISTORTED) || p.hasEffect(ModEffects.TERROR);
            case HOLY_WATER -> true;
            case SPIRIT_THREAD -> ModAttachments.of(p).anySevered();
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!needed(player)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("item.nightmarestorm.medical.unneeded").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), treatment == Treatment.LAUDANUM || treatment == Treatment.HOLY_WATER ? ModSounds.DRINK.get() : ModSounds.BANDAGE.get(),
                    SoundSource.PLAYERS, 0.8f, 1f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            switch (treatment) {
                case BANDAGE -> { player.removeEffect(ModEffects.BLEEDING); player.heal(2f); }
                case SPLINT -> player.removeEffect(ModEffects.FRACTURED);
                case LAUDANUM -> { player.removeEffect(ModEffects.DISTORTED); player.removeEffect(ModEffects.TERROR); player.heal(1f); }
                case HOLY_WATER -> {
                    player.removeEffect(ModEffects.HEXED);
                    player.addEffect(new MobEffectInstance(ModEffects.WARDED, 20 * 30, 0, false, true, true));
                }
                case SPIRIT_THREAD -> {
                    for (Limb l : Limb.VALUES) if (ModAttachments.of(player).isSevered(l)) { Injuries.restore(player, l); break; }
                }
            }
            level.playSound(null, player.blockPosition(), ModSounds.INJURY_HEAL.get(), SoundSource.PLAYERS, 0.6f, 1.1f);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.getCooldowns().addCooldown(this, 10);
        }
        return stack;
    }
}
