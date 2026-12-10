package com.nightmarestorm.entity.projectile;

import com.nightmarestorm.core.ModDamageTypes;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/** A thrown Wraithbone Spear. Deals spectral damage; can be picked up again. */
public class ThrownSpear extends AbstractArrow {
    private boolean dealtDamage;

    public ThrownSpear(EntityType<? extends ThrownSpear> type, Level level) { super(type, level); }

    public ThrownSpear(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.THROWN_SPEAR.get(), owner, level, stack, null);
    }

    @Override protected ItemStack getDefaultPickupItem() { return new ItemStack(ModItems.WRAITHBONE_SPEAR.get()); }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (dealtDamage || !(level() instanceof ServerLevel sl)) return;
        if (hit.getEntity() instanceof LivingEntity target && target != getOwner()) {
            dealtDamage = true;
            target.hurt(ModDamageTypes.source(sl, ModDamageTypes.SPECTRAL, getOwner() != null ? getOwner() : this), 9f);
            setDeltaMovement(getDeltaMovement().multiply(-0.01, -0.1, -0.01));
        }
    }

    @Override public ItemStack getWeaponItem() { return getPickupItemStackOrigin(); }
}
