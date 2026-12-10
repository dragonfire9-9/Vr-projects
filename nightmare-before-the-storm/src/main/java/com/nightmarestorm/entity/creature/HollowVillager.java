package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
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

import java.util.List;

/**
 * A villager of Aurel's kingdom, hollowed by the King's pact. Half blind, they hunt by sound:
 * a creaking board or a sprint carries far. When one sees you, it wails, and the others come.
 */
public class HollowVillager extends NightmareMonster {
    public static final int ACT_CLAW = 1, ACT_GRAB = 2, ACT_WAIL = 3, ACT_TWITCH = 4;
    public static final String[] ACTIONS = {"", "claw", "grab", "wail", "twitch"};

    public HollowVillager(EntityType<? extends Monster> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 2);
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(12).hearing(2.0).fov(100).aggression(0.85f).reach(2.2).speeds(0.6, 0.6, 1.05).observe(25).cooldown(24);
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(
                new AttackSpec(ACT_CLAW, 8, 18, 1.0f, 2.2, 110, InjuryProfile.builder().bleed(0.35f, 140).build(), 3),
                new AttackSpec(ACT_GRAB, 12, 26, 0.7f, 2.0, 80, InjuryProfile.builder().terror(80).fracture(0.15f, 200).build(), 1));
    }

    @Override
    public void onSpotted(Player player) {
        playAction(ACT_WAIL);
        level().playSound(null, blockPosition(), ModSounds.HOLLOW_GROAN.get(), SoundSource.HOSTILE, 1.4f, 0.7f);
        for (HollowVillager other : level().getEntitiesOfClass(HollowVillager.class, getBoundingBox().inflate(20), h -> h != this)) {
            other.brain().investigate(player.blockPosition());
        }
    }

    @Override
    public void huntTick(Player target) {
        if (tickCount % 90 == 0 && random.nextBoolean()) playAction(ACT_TWITCH);
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.HOLLOW_GROAN.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.HOLLOW_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.HOLLOW_DEATH.get(); }
    @Override public int getAmbientSoundInterval() { return 240; }
}
