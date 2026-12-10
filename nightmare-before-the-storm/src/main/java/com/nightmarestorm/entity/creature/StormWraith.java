package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Storm Wraiths: shreds of the Storm given shape. Fast, flying, crackling with static. */
public class StormWraith extends NightmareMonster {
    public static final int ACT_SHOCK = 1, ACT_DIVE = 2;
    public static final String[] ACTIONS = {"", "shock", "dive"};

    public StormWraith(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 25, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.7).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(36).hearing(1.0).fov(260).aggression(1f).reach(2.2).speeds(1.0, 1.1, 1.5).observe(5).cooldown(22).neverDormant().flies();
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(
                new AttackSpec(ACT_SHOCK, 6, 14, 1.0f, 2.2, 120, InjuryProfile.builder().stat(60).build(), 2),
                new AttackSpec(ACT_DIVE, 12, 24, 1.3f, 6.0, 60, InjuryProfile.builder().stat(40).distort(0.2f, 80).build(), 1));
    }

    @Override
    protected void onAttackStart(AttackSpec attack, Player target) {
        level().playSound(null, blockPosition(), ModSounds.WRAITH_HOWL.get(), SoundSource.HOSTILE, 1f, 1.3f);
        if (attack.action() == ACT_DIVE) {
            Vec3 d = target.getEyePosition().subtract(position()).normalize();
            setDeltaMovement(d.scale(1.1));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && random.nextInt(2) == 0) level().addParticle(ModParticles.SPARK.get(), getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) serverLevel().sendParticles(ModParticles.ENERGY_BURST.get(), getX(), getY() + 0.8, getZ(), 12, 0.4, 0.4, 0.4, 0.2);
    }

    @Override public boolean ignoresWards() { return true; }
    @Override protected float mundaneDamageMultiplier() { return 0.6f; }
    @Override protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}
    @Override protected SoundEvent getAmbientSound() { return ModSounds.WRAITH_HOWL.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.STORM_CRACK.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.STORM_CRACK.get(); }
    @Override protected float getSoundVolume() { return 0.6f; }
}
