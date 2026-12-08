package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * A Shade: what is left of someone the Storm took. Drifts, weeps, and steals warmth.
 * Steel barely touches it; light and blessed weapons do.
 */
public class Shade extends NightmareMonster {
    public static final int ACT_TOUCH = 1, ACT_WAIL = 2;
    public static final String[] ACTIONS = {"", "touch", "wail"};

    public Shade(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FLYING_SPEED, 0.45).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(20).hearing(1.2).fov(220).aggression(0.7f).fearsLight().reach(2.0).speeds(0.7, 0.8, 1.2).observe(40).cooldown(30).flies();
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(
                new AttackSpec(ACT_TOUCH, 6, 16, 1.0f, 2.0, 120, InjuryProfile.builder().distort(0.6f, 160).hex(0.3f, 400).build(), 3),
                new AttackSpec(ACT_WAIL, 16, 30, 0.0f, 8.0, 360, InjuryProfile.builder().terror(120).distort(0.5f, 120).build(), 1));
    }

    @Override
    protected void onAttackStart(AttackSpec attack, Player target) {
        if (attack.action() == ACT_WAIL) level().playSound(null, blockPosition(), ModSounds.SHADE_WAIL.get(), SoundSource.HOSTILE, 1.3f, 1f);
    }

    @Override
    protected void performHit(AttackSpec a, Player target) {
        if (a.action() == ACT_WAIL) {
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(8))) {
                p.addEffect(new MobEffectInstance(ModEffects.TERROR, 120));
                com.nightmarestorm.injury.Injuries.apply(p, a.injury(), 0);
            }
            return;
        }
        super.performHit(a, target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && random.nextInt(3) == 0) {
            level().addParticle(ModParticles.GHOST_TRAIL.get(), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.01, 0);
        }
    }

    @Override protected float mundaneDamageMultiplier() { return 0.35f; }
    @Override protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}
    @Override protected SoundEvent getAmbientSound() { return ModSounds.SHADE_WAIL.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.SHADE_WAIL.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CREATURE_DEATH.get(); }
    @Override protected float getSoundVolume() { return 0.5f; }
    @Override public int getAmbientSoundInterval() { return 300; }
}
