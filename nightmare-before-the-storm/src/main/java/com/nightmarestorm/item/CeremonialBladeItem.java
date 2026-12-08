package com.nightmarestorm.item;

import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Ashgrave ceremonial blade. Strong against the Otherworld; using it performs a rite that
 * burns a hex off its wielder at the cost of the blade's edge.
 */
public class CeremonialBladeItem extends RelicWeaponItem {
    public CeremonialBladeItem(Properties props) { super(ModTiers.CEREMONIAL, props, 0.6f); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.hasEffect(ModEffects.HEXED) && !player.hasEffect(ModEffects.DISTORTED)) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel sl) {
            player.removeEffect(ModEffects.HEXED);
            player.removeEffect(ModEffects.DISTORTED);
            sl.sendParticles(ModParticles.RUNE.get(), player.getX(), player.getY() + 1, player.getZ(), 16, 0.6, 0.6, 0.6, 0.02);
            sl.playSound(null, player.blockPosition(), ModSounds.RELIC_PULSE.get(), SoundSource.PLAYERS, 1f, 1.4f);
            stack.hurtAndBreak(25, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            player.getCooldowns().addCooldown(this, 20 * 30);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
