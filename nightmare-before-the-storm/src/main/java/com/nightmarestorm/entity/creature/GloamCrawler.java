package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Gloam Crawler: an asymmetrical thing of too many joints that scuttles along walls in the dark.
 * It hates light — a raised lantern sends it fleeing — but in darkness it is fast and relentless.
 */
public class GloamCrawler extends NightmareMonster {
    public static final int ACT_BITE = 1, ACT_POUNCE = 2, ACT_RECOIL = 3;
    public static final String[] ACTIONS = {"", "bite", "pounce", "recoil"};
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(GloamCrawler.class, EntityDataSerializers.BOOLEAN);

    public GloamCrawler(EntityType<? extends Monster> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CLIMBING, false);
    }

    @Override protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }
    @Override public boolean onClimbable() { return entityData.get(CLIMBING); }
    public boolean isClimbing() { return entityData.get(CLIMBING); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) entityData.set(CLIMBING, horizontalCollision);
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(18).hearing(1.6).fov(140).aggression(0.9f).fearsLight().reach(1.8).speeds(0.8, 0.9, 1.35).territory(40).observe(20).cooldown(20);
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(
                new AttackSpec(ACT_BITE, 6, 14, 1.0f, 1.8, 100, InjuryProfile.builder().bleed(0.5f, 200).build(), 3),
                new AttackSpec(ACT_POUNCE, 10, 24, 1.3f, 4.5, 60, InjuryProfile.builder().bleed(0.3f, 160).fracture(0.1f, 200).build(), 1));
    }

    @Override
    protected void onAttackStart(AttackSpec attack, Player target) {
        if (attack.action() == ACT_POUNCE) {
            Vec3 dir = target.position().subtract(position()).normalize();
            setDeltaMovement(dir.x * 0.9, 0.35, dir.z * 0.9);
            level().playSound(null, blockPosition(), ModSounds.CRAWLER_SCREECH.get(), SoundSource.HOSTILE, 1f, 1.2f);
        }
    }

    @Override
    public void huntTick(Player target) {
        // Slowed and reluctant in light.
        boolean lit = level().getBrightness(LightLayer.BLOCK, blockPosition()) >= 9;
        getNavigation().setSpeedModifier(lit ? 0.7 : brain.profile().huntSpeed);
    }

    @Override
    public void onBrainStateChanged(com.nightmarestorm.ai.BrainState from, com.nightmarestorm.ai.BrainState to) {
        if (to == com.nightmarestorm.ai.BrainState.RETREATING) {
            playAction(ACT_RECOIL);
            level().playSound(null, blockPosition(), ModSounds.CRAWLER_SCREECH.get(), SoundSource.HOSTILE, 1f, 0.8f);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.CRAWLER_CLICK.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.CRAWLER_SCREECH.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CREATURE_DEATH.get(); }
    @Override public int getAmbientSoundInterval() { return 160; }
}
