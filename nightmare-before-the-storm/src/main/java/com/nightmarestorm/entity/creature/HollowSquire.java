package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * An oath-bound knight of the Hollow Court, summoned by the King. Heavy, slow, shielded from the
 * front against projectiles. Its overhead blow can crack bone.
 */
public class HollowSquire extends NightmareMonster {
    public static final int ACT_OVERHEAD = 1, ACT_THRUST = 2, ACT_BLOCK = 3;
    public static final String[] ACTIONS = {"", "overhead", "thrust", "block"};

    public HollowSquire(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(28).hearing(1.2).fov(160).aggression(1f).reach(2.6).speeds(0.7, 0.8, 1.0).observe(5).cooldown(26).neverDormant();
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(
                new AttackSpec(ACT_OVERHEAD, 16, 30, 1.2f, 2.8, 90, InjuryProfile.builder().fracture(0.35f, 300).build(), 2),
                new AttackSpec(ACT_THRUST, 8, 16, 0.8f, 3.4, 40, InjuryProfile.builder().bleed(0.3f, 160).build(), 2));
    }

    @Override
    protected void onAttackStart(AttackSpec attack, Player target) {
        level().playSound(null, blockPosition(), ModSounds.SQUIRE_CLANK.get(), SoundSource.HOSTILE, 1f, 0.9f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE) && source.getSourcePosition() != null) {
            Vec3 to = source.getSourcePosition().subtract(position()).normalize();
            if (getLookAngle().dot(to) > 0.4) {
                if (!level().isClientSide) {
                    playAction(ACT_BLOCK);
                    level().playSound(null, blockPosition(), ModSounds.SQUIRE_CLANK.get(), SoundSource.HOSTILE, 1.2f, 1.4f);
                }
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override public boolean ignoresWards() { return true; }
    @Override protected SoundEvent getAmbientSound() { return ModSounds.SQUIRE_CLANK.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.SQUIRE_CLANK.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CREATURE_DEATH.get(); }
    @Override protected float getSoundVolume() { return 0.6f; }
}
