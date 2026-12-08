package com.nightmarestorm.item;

import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * "Ashgrave's Regret" — Edmund's sword, corrupted by the Storm. Heals its wielder for a share of
 * the damage it deals, but each strike risks a hex. It smokes while held.
 */
public class CursedSwordItem extends RelicWeaponItem {
    public CursedSwordItem(Properties props) { super(ModTiers.CORRUPTED, props, 0.25f); }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player p && !p.level().isClientSide) {
            p.heal(1.5f);
            if (p.getRandom().nextFloat() < 0.2f) p.addEffect(new MobEffectInstance(ModEffects.HEXED, 20 * 12, 0));
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (selected && level instanceof ServerLevel sl && entity.tickCount % 6 == 0) {
            sl.sendParticles(ModParticles.CORRUPTED_SMOKE.get(), entity.getX(), entity.getY() + 0.9, entity.getZ(), 1, 0.3, 0.2, 0.3, 0.0);
        }
    }
}
