package com.nightmarestorm.entity.boss;

import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.AnimatedEntity;
import com.nightmarestorm.injury.InjuryInflictor;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A mirror-echo of the Widow. Identical to the eye, but it is not a spirit — the Spirit Box shows
 * nothing where it stands. It shatters in one blow, scattering glass at whoever broke it.
 * Deliberately NOT {@link com.nightmarestorm.entity.Supernatural}.
 */
public class WidowReflection extends Monster implements InjuryInflictor, AnimatedEntity {
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(WidowReflection.class, EntityDataSerializers.INT);
    private Widow owner;
    private int seq;
    private int attackT = -1;
    private int cooldown = 30;

    public WidowReflection(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    public void setOwnerWidow(Widow w) { owner = w; }
    public Widow owner() { return owner; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(DATA_ACTION, 0); }
    @Override public int actionData() { return entityData.get(DATA_ACTION); }
    private void playAction(int a) { seq = (seq + 1) & 0xFFFFFF; entityData.set(DATA_ACTION, (seq << 8) | a); }

    @Override protected void registerGoals() {}

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (owner == null || !owner.isAlive() || tickCount > 20 * 40) { shatter(false); return; }
        Player target = level().getNearestPlayer(this, 40);
        if (target == null || target.isCreative() || target.isSpectator()) return;
        getLookControl().setLookAt(target, 30, 30);
        if (attackT >= 0) {
            attackT++;
            if (attackT == 12 && distanceTo(target) < 3.6) {
                target.hurt(damageSources().mobAttack(this), 4f);
            }
            if (attackT >= 24) { attackT = -1; cooldown = 30; }
            return;
        }
        if (cooldown > 0) cooldown--;
        if (distanceTo(target) < 3.2 && cooldown <= 0) {
            attackT = 0;
            getNavigation().stop();
            playAction(Widow.SLASH);
        } else getNavigation().moveTo(target, 1.0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        shatter(true);
        return true;
    }

    /** Breaks the reflection; when broken by a player the shards cut. */
    public void shatter(boolean cut) {
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        sl.sendParticles(ModParticles.DISTORTED_LIGHT.get(), getX(), getY() + 1.4, getZ(), 40, 0.4, 1.0, 0.4, 0.15);
        sl.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4f, 0.6f);
        if (cut) {
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(2.5))) {
                p.hurt(damageSources().magic(), 2f);
            }
            sl.playSound(null, blockPosition(), ModSounds.WIDOW_LAUGH.get(), SoundSource.HOSTILE, 1f, 1.4f);
        }
        discard();
    }

    @Override public InjuryProfile injuryFor(LivingEntity victim, float damage) { return InjuryProfile.builder().bleed(0.2f, 80).build(); }
    @Override public boolean removeWhenFarAway(double d) { return true; }
    @Override protected boolean shouldDropLoot() { return false; }
}
