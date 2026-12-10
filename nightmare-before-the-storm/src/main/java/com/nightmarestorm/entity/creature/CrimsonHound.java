package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.ai.BrainState;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
 * Crimson Hounds hunt the Expanse in packs. They circle before they strike, testing you;
 * the first to see you howls and the pack converges.
 */
public class CrimsonHound extends NightmareMonster {
    public static final int ACT_BITE = 1, ACT_MAUL = 2, ACT_HOWL = 3;
    public static final String[] ACTIONS = {"", "bite", "maul", "howl"};
    private float orbitDir = 1;

    public CrimsonHound(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(30).hearing(1.5).fov(200).aggression(1f).stalk(9, 90).reach(2.0).speeds(0.9, 1.0, 1.45).observe(10).cooldown(18).neverDormant();
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(
                new AttackSpec(ACT_BITE, 5, 12, 1.0f, 2.0, 100, InjuryProfile.builder().bleed(0.55f, 200).build(), 3),
                new AttackSpec(ACT_MAUL, 9, 22, 1.5f, 2.2, 90, InjuryProfile.builder().bleed(0.7f, 260).fracture(0.2f, 240).sever(0.06f).build(), 1));
    }

    @Override
    public void onSpotted(Player player) {
        playAction(ACT_HOWL);
        level().playSound(null, blockPosition(), ModSounds.HOUND_BARK.get(), SoundSource.HOSTILE, 2f, 0.8f);
        for (CrimsonHound h : level().getEntitiesOfClass(CrimsonHound.class, getBoundingBox().inflate(32), h -> h != this)) {
            if (!h.brain().state().alert()) h.brain().alertTo(player);
        }
        orbitDir = random.nextBoolean() ? 1 : -1;
    }

    @Override
    public void onBrainStateChanged(BrainState from, BrainState to) {
        if (to == BrainState.STALKING) orbitDir = random.nextBoolean() ? 1 : -1;
    }

    @Override
    public void huntTick(Player target) {
        // Pack tactics: while another hound is attacking, circle instead of crowding in.
        long attacking = level().getEntitiesOfClass(CrimsonHound.class, getBoundingBox().inflate(6), h -> h != this && h.brain().state() == BrainState.ATTACKING).size();
        if (attacking > 0 && distanceTo(target) < 6) {
            Vec3 rel = position().subtract(target.position()).normalize();
            Vec3 tangent = new Vec3(-rel.z * orbitDir, 0, rel.x * orbitDir);
            Vec3 dest = target.position().add(rel.scale(4.5)).add(tangent.scale(3));
            getNavigation().moveTo(dest.x, dest.y, dest.z, 1.3);
        }
        if (tickCount % 60 == 0) level().playSound(null, blockPosition(), ModSounds.HOUND_GROWL.get(), SoundSource.HOSTILE, 0.9f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.HOUND_GROWL.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.HOUND_BARK.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CREATURE_DEATH.get(); }
}
