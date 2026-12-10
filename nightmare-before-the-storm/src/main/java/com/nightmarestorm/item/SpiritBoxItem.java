package com.nightmarestorm.item;

import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.Supernatural;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Theo's modified radio. Held: shows a live signal meter (client HUD) that rises with nearby
 * supernatural presence. Used: a static sweep that reveals every hidden presence within 24
 * blocks for a few seconds (makes Watchers and the Widow's reflections glow).
 */
public class SpiritBoxItem extends LoreItem {
    public SpiritBoxItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), ModSounds.SPIRIT_BOX.get(), SoundSource.PLAYERS, 1f, 1f);
            List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(24), e -> e instanceof Supernatural);
            for (LivingEntity e : found) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
            player.displayClientMessage(Component.translatable(found.isEmpty() ? "item.nightmarestorm.spirit_box.quiet" : "item.nightmarestorm.spirit_box.found", found.size())
                    .withStyle(found.isEmpty() ? ChatFormatting.GRAY : ChatFormatting.DARK_AQUA), true);
            player.getCooldowns().addCooldown(this, 20 * 15);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
