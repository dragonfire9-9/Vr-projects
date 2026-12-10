package com.nightmarestorm.item;

import com.nightmarestorm.core.ModItems;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.projectile.LumenBolt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A brass repeater that fires bolts of bottled gloomcap light. Bolts burn spectral creatures,
 * stagger Watchers and briefly light up where they land. Ammunition: Lumen Bolts.
 */
public class LumenRepeaterItem extends LoreItem {
    public LumenRepeaterItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack ammo = findAmmo(player);
        if (ammo.isEmpty() && !player.getAbilities().instabuild) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("item.nightmarestorm.lumen_repeater.empty").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            LumenBolt bolt = new LumenBolt(level, player);
            bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 3.2f, 0.4f);
            level.addFreshEntity(bolt);
            level.playSound(null, player.blockPosition(), ModSounds.REPEATER_FIRE.get(), SoundSource.PLAYERS, 0.9f, 0.9f + level.random.nextFloat() * 0.2f);
            if (!player.getAbilities().instabuild) ammo.shrink(1);
            stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, 12);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static ItemStack findAmmo(Player p) {
        if (p.getOffhandItem().is(ModItems.LUMEN_BOLT.get())) return p.getOffhandItem();
        for (ItemStack s : p.getInventory().items) if (s.is(ModItems.LUMEN_BOLT.get())) return s;
        return ItemStack.EMPTY;
    }
}
