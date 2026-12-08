package com.nightmarestorm.item;

import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.projectile.ThrownSpear;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A long spear of pale bone. Extra reach; hold and release to throw it through spectral flesh. */
public class WraithboneSpearItem extends RelicWeaponItem {
    public WraithboneSpearItem(Properties props) { super(ModTiers.WRAITHBONE, props, 0.4f); }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity e) { return 72000; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || getUseDuration(stack, entity) - timeLeft < 10) return;
        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
            ThrownSpear spear = new ThrownSpear(level, player, stack.copyWithCount(1));
            spear.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 2.4f, 0.8f);
            if (player.getAbilities().instabuild) spear.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(spear);
            level.playSound(null, spear, ModSounds.BLADE_SWING.get(), SoundSource.PLAYERS, 1f, 0.7f);
            if (!player.getAbilities().instabuild) player.getInventory().removeItem(stack);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
    }
}
