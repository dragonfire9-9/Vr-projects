package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.ai.BrainState;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.injury.InjuryProfile;
import com.nightmarestorm.network.HorrorVisualPayload;
import com.nightmarestorm.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Watcher: a pale figure, too tall and too thin, standing between the trees. It watches.
 * Look at it long enough and it is gone — and then it is somewhere behind you. It rarely
 * attacks; when it does, it is because you were alone and hurt.
 */
public class Watcher extends NightmareMonster {
    public static final int ACT_LUNGE = 1, ACT_TILT = 2, ACT_VANISH = 3;
    public static final String[] ACTIONS = {"", "lunge", "head_tilt", "vanish"};

    public Watcher(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ARMOR, 2).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected BehaviorProfile createProfile() {
        return new BehaviorProfile().sight(42).hearing(1.4).fov(170).aggression(0.12f).vanishWhenWatched()
                .stalk(24, 900).reach(2.8).speeds(0.7, 0.95, 1.3).observe(90).cooldown(60);
    }

    @Override
    protected List<AttackSpec> attacks() {
        return List.of(new AttackSpec(ACT_LUNGE, 14, 32, 1.4f, 3.2, 140,
                InjuryProfile.builder().terror(240).distort(0.8f, 160).sever(0.12f).build(), 1));
    }

    @Override protected float mundaneDamageMultiplier() { return 0.5f; }
    @Override public boolean freezesWhenWatched() { return true; }
    @Override public int vanishDuration() { return 18; }

    @Override
    public void onSpotted(Player player) {
        playAction(ACT_TILT);
        if (player instanceof ServerPlayer sp) ModAttachments.of(sp).addDread(6);
    }

    @Override
    public void onStalkPulse(Player target) {
        if (target instanceof ServerPlayer sp && random.nextInt(3) == 0) {
            Vec3 behind = sp.position().subtract(sp.getLookAngle().scale(6));
            ModNetwork.send(sp, new HorrorVisualPayload(HorrorVisualPayload.FOOTSTEPS_BEHIND, behind.x, behind.y, behind.z, 0, 40));
            ModAttachments.of(sp).addDread(3);
        }
        if (random.nextInt(4) == 0) level().playSound(null, blockPosition(), ModSounds.WATCHER_BREATH.get(), SoundSource.HOSTILE, 0.6f, 0.8f);
    }

    @Override
    public void beginVanish(Player target) {
        playAction(ACT_VANISH);
        level().playSound(null, blockPosition(), ModSounds.WATCHER_VANISH.get(), SoundSource.HOSTILE, 1f, 1f);
    }

    @Override
    public void finishVanish(Player target) {
        serverLevel().sendParticles(ModParticles.GHOST_TRAIL.get(), getX(), getY() + 1.6, getZ(), 30, 0.3, 1.0, 0.3, 0.01);
        // Reappear out of sight: far behind the player, between the trees.
        if (target != null) {
            for (int i = 0; i < 12; i++) {
                double ang = Math.toRadians(target.getYRot() + 90 + (random.nextDouble() - 0.5) * 120);
                double dist = 20 + random.nextDouble() * 12;
                int x = (int) (target.getX() - Math.cos(ang) * dist), z = (int) (target.getZ() - Math.sin(ang) * dist);
                int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos pos = new BlockPos(x, y, z);
                if (level().getBlockState(pos.below()).isSolid() && level().noCollision(this, getBoundingBox().move(pos.getX() + 0.5 - getX(), y - getY(), pos.getZ() + 0.5 - getZ()))) {
                    teleportTo(x + 0.5, y, z + 0.5);
                    return;
                }
            }
        }
        discard(); // nowhere to stand: it simply isn't there any more
    }

    @Override
    protected void onAttackLanded(AttackSpec attack, Player target) {
        target.push(getLookAngle().x * 0.8, 0.3, getLookAngle().z * 0.8);
        if (target instanceof ServerPlayer sp) ModAttachments.of(sp).addDread(25);
    }

    @Override
    public void onBrainStateChanged(BrainState from, BrainState to) {
        if (from == BrainState.ATTACKING) brain.setState(BrainState.VANISHING);
    }

    @Override
    protected void onHurtBy(Player attacker) {
        if (random.nextFloat() < 0.5f) brain.setState(BrainState.VANISHING);
        else super.onHurtBy(attacker);
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.WATCHER_BREATH.get(); }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return ModSounds.WATCHER_VANISH.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CREATURE_DEATH.get(); }
    @Override public int getAmbientSoundInterval() { return 400; }
    @Override protected float getSoundVolume() { return 0.6f; }
}
