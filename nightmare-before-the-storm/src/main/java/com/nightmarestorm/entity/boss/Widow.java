package com.nightmarestorm.entity.boss;

import com.nightmarestorm.block.CandelabraBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.projectile.BossProjectile;
import com.nightmarestorm.injury.InjuryProfile;
import com.nightmarestorm.network.ScreenFxPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * THE WIDOW — Eleanor Ashgrave, kept in the cathedral beneath the Mirror Manor.
 * <ul>
 *   <li>Phase 1: stalks the arena with long-reach slashes and lunges. She can only be truly hurt
 *       in candlelight — while she stands within reach of a lit candelabra. Her scream snuffs them.</li>
 *   <li>Phase 2 (60%): splits into mirror reflections. Only the real Widow shows on the Spirit Box.</li>
 *   <li>Phase 3 (25%): veil tethers that seal the hands, pouncing leaps and a collapsing ceiling.</li>
 * </ul>
 */
public class Widow extends NightmareBoss {
    public static final String[] ACTIONS = {"slash", "lunge", "scream", "split", "tether", "leap", "debris", "stagger"};
    public static final int SLASH = 0, LUNGE = 1, SCREAM = 2, SPLIT = 3, TETHER = 4, LEAP = 5, DEBRIS = 6, STAGGER = 7;
    private static final double CANDLE_REACH = 4.5;

    private int attack = -1;
    private int attackT;
    private int cooldown = 40;
    private int screamTimer = 20 * 22;
    private int splitTimer;
    private Vec3 leapTarget;
    private final List<BlockPos> candelabra = new ArrayList<>();
    private int hintCooldown;

    public Widow(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
        arenaRadius = 16;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override protected String bossId() { return "widow"; }
    @Override public int bossIndex() { return 0; }
    @Override protected float[] phaseThresholds() { return new float[]{0.6f, 0.25f}; }

    // ------------------------------------------------------------ candlelight ward

    private List<BlockPos> candelabra() {
        if (candelabra.isEmpty() || tickCount % 200 == 0) {
            candelabra.clear();
            candelabra.addAll(scanArena(s -> s.is(ModBlocks.CANDELABRA.get()), 3));
        }
        return candelabra;
    }

    private boolean inCandlelight() {
        for (BlockPos p : candelabra()) {
            var s = level().getBlockState(p);
            if (s.is(ModBlocks.CANDELABRA.get()) && s.getValue(CandelabraBlock.LIT) && p.getCenter().distanceToSqr(position()) < CANDLE_REACH * CANDLE_REACH) return true;
        }
        return false;
    }

    @Override protected boolean isWarded() { return !inCandlelight(); }

    @Override
    protected void onWardedHit(Player attacker) {
        if (hintCooldown <= 0) {
            hintCooldown = 20 * 20;
            say("boss.nightmarestorm.widow.hint_candle", 80);
        }
    }

    // ------------------------------------------------------------ script

    @Override
    protected void onPhaseChange(int phase) {
        attack = -1;
        playAction(STAGGER);
        level().playSound(null, blockPosition(), ModSounds.WIDOW_SCREAM.get(), SoundSource.HOSTILE, 2.5f, phase == 1 ? 1f : 0.8f);
        fxAll(ScreenFxPayload.DISTORT, 0.6f, 60);
        if (phase == 1) {
            say("boss.nightmarestorm.widow.phase2", 100);
            splitTimer = 0;
        } else {
            say("boss.nightmarestorm.widow.phase3", 100);
            fxAll(ScreenFxPayload.SHAKE, 0.8f, 40);
        }
    }

    @Override
    protected void tickBoss() {
        ServerLevel sl = (ServerLevel) level();
        if (hintCooldown > 0) hintCooldown--;
        Player target = nearestTarget();
        if (tickCount % 4 == 0) sl.sendParticles(ModParticles.GHOST_TRAIL.get(), getX(), getY() + 0.3, getZ(), 2, 0.4, 0.1, 0.4, 0.0);
        if (target == null) { getNavigation().stop(); return; }

        if (attack >= 0) {
            attackT++;
            faceTargetSoft(target);
            runAttack(sl, target);
            return;
        }
        if (cooldown > 0) cooldown--;

        // Scheduled mechanics.
        if (--screamTimer <= 0) { begin(SCREAM); screamTimer = 20 * (phase() >= 2 ? 16 : 22); return; }
        if (phase() == 1 && --splitTimer <= 0 && reflectionCount(sl) < 2) { begin(SPLIT); splitTimer = 20 * 18; return; }

        double dist = distanceTo(target);
        if (cooldown <= 0) {
            if (phase() >= 2 && dist > 7 && random.nextInt(3) == 0) { begin(LEAP); return; }
            if (phase() >= 2 && random.nextInt(4) == 0) { begin(TETHER); return; }
            if (phase() >= 2 && random.nextInt(5) == 0) { begin(DEBRIS); return; }
            if (dist < 4.5) { begin(SLASH); return; }
            if (dist < 9 && random.nextInt(3) == 0) { begin(LUNGE); return; }
        }
        faceTarget(target);
        getNavigation().moveTo(target, dist > 10 ? 1.25 : 1.0);
        if (tickCount % 80 == 0 && random.nextInt(3) == 0) level().playSound(null, blockPosition(), ModSounds.WIDOW_LAUGH.get(), SoundSource.HOSTILE, 1.5f, 0.9f + random.nextFloat() * 0.2f);
    }

    private void faceTargetSoft(Player target) {
        if (attackT < 8) faceTarget(target);
    }

    private void begin(int a) {
        attack = a;
        attackT = 0;
        getNavigation().stop();
        playAction(a);
    }

    private void end(int cd) {
        attack = -1;
        cooldown = cd;
    }

    private void runAttack(ServerLevel sl, Player target) {
        switch (attack) {
            case SLASH -> {
                // Two slashes: 12 and 24 ticks.
                if (attackT == 12 || attackT == 24) {
                    playSound(ModSounds.BLADE_SWING.get(), 1.2f, 0.6f);
                    arcHit(target, 4.2, 150, 8, InjuryProfile.builder().bleed(0.45f, 140).sever(phase() >= 2 ? 0.04f : 0.0f).build());
                }
                if (attackT >= 34) end(20);
            }
            case LUNGE -> {
                if (attackT == 14) {
                    Vec3 dir = target.position().subtract(position()).normalize();
                    setDeltaMovement(dir.x * 1.4, 0.25, dir.z * 1.4);
                    hasImpulse = true;
                }
                if (attackT >= 16 && attackT <= 22 && distanceTo(target) < 2.6) {
                    if (arcHit(target, 2.8, 120, 11, InjuryProfile.builder().bleed(0.6f, 200).fracture(0.2f, 300).build())) attackT = 22;
                }
                if (attackT >= 30) end(30);
            }
            case SCREAM -> {
                if (attackT == 1) say("boss.nightmarestorm.widow.scream_warn", 40);
                if (attackT == 30) {
                    level().playSound(null, blockPosition(), ModSounds.WIDOW_SCREAM.get(), SoundSource.HOSTILE, 3f, 1f);
                    fxAll(ScreenFxPayload.SHAKE, 0.7f, 30);
                    fxAll(ScreenFxPayload.CHROMATIC, 0.8f, 40);
                    int snuffed = 0;
                    for (BlockPos p : candelabra()) {
                        var s = level().getBlockState(p);
                        // Phase 1 snuffs half the candles; later phases snuff all of them.
                        if (s.is(ModBlocks.CANDELABRA.get()) && s.getValue(CandelabraBlock.LIT) && (phase() >= 1 || random.nextBoolean())) {
                            CandelabraBlock.setLit(level(), p, s, false);
                            sl.sendParticles(ModParticles.CORRUPTED_SMOKE.get(), p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.01);
                            snuffed++;
                        }
                    }
                    for (Player p : playersInArena()) {
                        if (p.distanceTo(this) < 10) p.addEffect(new MobEffectInstance(ModEffects.TERROR, 120, 0));
                    }
                    if (snuffed > 0) say("boss.nightmarestorm.widow.dark", 60);
                }
                if (attackT >= 50) end(30);
            }
            case SPLIT -> {
                if (attackT == 20) {
                    level().playSound(null, blockPosition(), ModSounds.WIDOW_LAUGH.get(), SoundSource.HOSTILE, 2f, 0.7f);
                    BlockPos c = arenaCenter();
                    for (int i = 0; i < 3; i++) {
                        double a = random.nextDouble() * Math.PI * 2;
                        double r = 5 + random.nextDouble() * 8;
                        WidowReflection ref = new WidowReflection(ModEntities.WIDOW_REFLECTION.get(), level());
                        ref.moveTo(c.getX() + 0.5 + Math.cos(a) * r, c.getY(), c.getZ() + 0.5 + Math.sin(a) * r, random.nextFloat() * 360, 0);
                        ref.setOwnerWidow(this);
                        sl.addFreshEntity(ref);
                        sl.sendParticles(ModParticles.DISTORTED_LIGHT.get(), ref.getX(), ref.getY() + 1.5, ref.getZ(), 30, 0.4, 1, 0.4, 0.05);
                    }
                    // She steps into a mirror herself: swap position with a random point.
                    double a = random.nextDouble() * Math.PI * 2;
                    teleportTo(c.getX() + 0.5 + Math.cos(a) * 9, c.getY(), c.getZ() + 0.5 + Math.sin(a) * 9);
                    fxAll(ScreenFxPayload.DISTORT, 0.5f, 40);
                }
                if (attackT >= 30) end(20);
            }
            case TETHER -> {
                if (attackT == 16) {
                    Vec3 eye = getEyePosition();
                    BossProjectile p = new BossProjectile(level(), this, BossProjectile.VEIL, 6, InjuryProfile.builder().seal(80).distort(0.5f, 100).build());
                    p.setPos(eye.x, eye.y - 0.4, eye.z);
                    Vec3 d = target.getEyePosition().subtract(eye).normalize();
                    p.shoot(d.x, d.y, d.z, 1.3f, 2f);
                    sl.addFreshEntity(p);
                    playSound(ModSounds.EVT_WHISPER_CLOSE.get(), 1.5f, 0.7f);
                }
                if (attackT >= 28) end(25);
            }
            case LEAP -> {
                if (attackT == 10) {
                    leapTarget = target.position();
                    Vec3 d = leapTarget.subtract(position());
                    double h = Math.sqrt(d.x * d.x + d.z * d.z);
                    setDeltaMovement(d.x / 14.0, 0.9, d.z / 14.0);
                    hasImpulse = true;
                    level().playSound(null, blockPosition(), ModSounds.WIDOW_SCREAM.get(), SoundSource.HOSTILE, 1.4f, 1.4f);
                    if (h > 30) leapTarget = null;
                }
                if (attackT > 14 && onGround() && leapTarget != null) {
                    sl.sendParticles(ModParticles.DEBRIS.get(), getX(), getY() + 0.2, getZ(), 40, 1.5, 0.2, 1.5, 0.2);
                    playSound(ModSounds.KING_SLAM.get(), 1.5f, 1.3f);
                    areaHit(position(), 3.5, 10, InjuryProfile.builder().fracture(0.5f, 400).build());
                    fxAll(ScreenFxPayload.SHAKE, 0.5f, 15);
                    leapTarget = null;
                    attackT = 40;
                }
                if (attackT >= 50) end(30);
            }
            case DEBRIS -> {
                if (attackT == 10) {
                    fxAll(ScreenFxPayload.SHAKE, 0.4f, 40);
                    level().playSound(null, blockPosition(), ModSounds.AMB_RUMBLE.get(), SoundSource.HOSTILE, 2f, 1f);
                }
                if (attackT >= 20 && attackT <= 50 && attackT % 5 == 0) {
                    for (Player p : playersInArena()) {
                        Vec3 at = p.position().add(random.nextGaussian() * 2, 9, random.nextGaussian() * 2);
                        sl.sendParticles(ModParticles.DEBRIS.get(), at.x, at.y, at.z, 4, 0.3, 0.1, 0.3, 0.0);
                        BossProjectile d = new BossProjectile(level(), this, BossProjectile.DEBRIS, 7, InjuryProfile.builder().fracture(0.25f, 300).build());
                        d.setPos(at.x, at.y, at.z);
                        d.setDeltaMovement(0, -0.4, 0);
                        sl.addFreshEntity(d);
                    }
                }
                if (attackT >= 60) end(30);
            }
            default -> end(20);
        }
    }

    private int reflectionCount(ServerLevel sl) {
        return sl.getEntitiesOfClass(WidowReflection.class, getBoundingBox().inflate(arenaRadius + 8), r -> r.owner() == this).size();
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(net.minecraft.sounds.SoundEvents.SPIDER_STEP, 0.3f, 0.6f);
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.WIDOW_LAUGH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.WIDOW_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.BOSS_DEATH.get(); }
    @Override public int getAmbientSoundInterval() { return 240; }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel sl) {
            sl.getEntitiesOfClass(WidowReflection.class, getBoundingBox().inflate(48)).forEach(r -> r.shatter(false));
        }
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("screamTimer", screamTimer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        screamTimer = tag.getInt("screamTimer");
        if (screamTimer <= 0) screamTimer = 20 * 22;
    }
}
