package com.nightmarestorm.entity.projectile;

import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModDamageTypes;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.entity.creature.Shade;
import com.nightmarestorm.entity.creature.StormWraith;
import com.nightmarestorm.entity.creature.Watcher;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A bolt of bottled light from the Lumen Repeater. Burns spectral things, staggers Watchers. */
public class LumenBolt extends ThrowableProjectile {
    public LumenBolt(EntityType<? extends LumenBolt> type, Level level) { super(type, level); }

    public LumenBolt(Level level, LivingEntity owner) {
        super(ModEntities.LUMEN_BOLT.get(), owner, level);
        setOwner(owner);
    }

    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {}
    @Override protected double getDefaultGravity() { return 0.004; }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 100) discard();
        if (level().isClientSide) level().addParticle(ModParticles.DISTORTED_LIGHT.get(), getX(), getY(), getZ(), 0, 0, 0);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel sl) || !(hit.getEntity() instanceof LivingEntity target) || target == getOwner()) return;
        float dmg = (target instanceof Shade || target instanceof StormWraith) ? 12f : 6f;
        var src = ModDamageTypes.source(sl, ModDamageTypes.SPECTRAL, getOwner() != null ? getOwner() : this);
        target.hurt(src, dmg);
        if (target instanceof Watcher) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ModParticles.ENERGY_BURST.get(), getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.08);
            BlockPos p = blockPosition();
            if (sl.getBlockState(p).isAir()) sl.setBlock(p, ModBlocks.LIGHT_ANCHOR.get().defaultBlockState(), 3);
            discard();
        }
    }
}
