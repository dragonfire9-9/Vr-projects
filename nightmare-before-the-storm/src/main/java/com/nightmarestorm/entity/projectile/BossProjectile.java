package com.nightmarestorm.entity.projectile;

import com.nightmarestorm.core.ModDamageTypes;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryInflictor;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Shared boss projectile with visual variants:
 * 0 = storm bolt (Stormbringer), 1 = ash orb (Hollow King), 2 = flung debris (Widow), 3 = veil thread (Widow).
 */
public class BossProjectile extends ThrowableProjectile implements InjuryInflictor {
    public static final int STORM_BOLT = 0, ASH_ORB = 1, DEBRIS = 2, VEIL = 3;
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BossProjectile.class, EntityDataSerializers.INT);
    private float damage = 6f;
    private InjuryProfile injury = InjuryProfile.NONE;

    public BossProjectile(EntityType<? extends BossProjectile> type, Level level) { super(type, level); }

    public BossProjectile(Level level, LivingEntity owner, int variant, float damage, InjuryProfile injury) {
        super(ModEntities.BOSS_PROJECTILE.get(), owner, level);
        setOwner(owner);
        entityData.set(VARIANT, variant);
        this.damage = damage;
        this.injury = injury;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(VARIANT, 0); }
    public int variant() { return entityData.get(VARIANT); }
    @Override protected double getDefaultGravity() { return variant() == DEBRIS ? 0.04 : 0.0; }
    @Override public InjuryProfile injuryFor(LivingEntity victim, float dmg) { return injury; }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 200) discard();
        if (level().isClientSide) {
            ParticleOptions p = switch (variant()) {
                case STORM_BOLT -> ModParticles.SPARK.get();
                case ASH_ORB -> ModParticles.ASH.get();
                case VEIL -> ModParticles.GHOST_TRAIL.get();
                default -> ModParticles.DEBRIS.get();
            };
            level().addParticle(p, getX(), getY() + 0.2, getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (hit.getEntity() == getOwner() || hit.getEntity() instanceof BossProjectile) return;
        if (level() instanceof ServerLevel sl && hit.getEntity() instanceof LivingEntity target) {
            var type = variant() == STORM_BOLT ? ModDamageTypes.STORM : ModDamageTypes.SPECTRAL;
            var holder = sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(type);
            DamageSource src = new DamageSource(holder, this, getOwner() != null ? getOwner() : this);
            target.hurt(src, damage);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(variant() == STORM_BOLT ? ModParticles.ENERGY_BURST.get() : ModParticles.DEBRIS.get(), getX(), getY(), getZ(), 8, 0.3, 0.3, 0.3, 0.1);
            sl.playSound(null, blockPosition(), variant() == STORM_BOLT ? ModSounds.STORM_CRACK.get() : ModSounds.HAMMER_SLAM.get(), SoundSource.HOSTILE, 0.8f, 1.3f);
            discard();
        }
    }
}
