package com.nightmarestorm.entity.boss;

import com.nightmarestorm.block.OathBrazierBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.creature.HollowSquire;
import com.nightmarestorm.entity.projectile.BossProjectile;
import com.nightmarestorm.injury.InjuryProfile;
import com.nightmarestorm.network.ScreenFxPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * THE HOLLOW KING — Aurel, who swore an oath to keep the Storm out and kept it long after he was gone.
 * <ul>
 *   <li>Warded by his oath: while any Oath Brazier in the nave burns, blades barely scratch him.
 *       Snuffing a brazier burns the hand that does it.</li>
 *   <li>Phase 1: greatsword combos, summoning squires, the bell that fills you with dread.</li>
 *   <li>Phase 2 (66%): ash waves you must jump, seal sigils that bind the hands, re-swearing the oath (relit braziers).</li>
 *   <li>Phase 3 (33%): beams of stained light from the rose window, falling masonry, a charging rush.</li>
 * </ul>
 */
public class HollowKing extends NightmareBoss {
    public static final String[] ACTIONS = {"combo", "overhead", "summon", "bell", "ash_wave", "sigil", "relight", "beam", "charge", "stagger"};
    public static final int COMBO = 0, OVERHEAD = 1, SUMMON = 2, BELL = 3, ASH_WAVE = 4, SIGIL = 5, RELIGHT = 6, BEAM = 7, CHARGE = 8, STAGGER = 9;

    private int attack = -1;
    private int attackT;
    private int cooldown = 40;
    private int relightTimer = 20 * 30;
    private int summonTimer = 20 * 15;
    private final List<BlockPos> braziers = new ArrayList<>();
    private final List<Vec3> sigils = new ArrayList<>();
    private Vec3 chargeDir;
    private Vec3 beamFrom, beamTo;
    private double waveRadius;
    private int hintCooldown;

    public HollowKing(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
        arenaRadius = 42;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override protected String bossId() { return "hollow_king"; }
    @Override public int bossIndex() { return 1; }
    @Override protected float[] phaseThresholds() { return new float[]{0.66f, 0.33f}; }

    private List<BlockPos> braziers() {
        if (braziers.isEmpty() || tickCount % 400 == 0) {
            braziers.clear();
            braziers.addAll(scanArena(s -> s.is(ModBlocks.OATH_BRAZIER.get()), 4));
        }
        return braziers;
    }

    private int litBraziers() {
        int n = 0;
        for (BlockPos p : braziers()) {
            var s = level().getBlockState(p);
            if (s.is(ModBlocks.OATH_BRAZIER.get()) && s.getValue(OathBrazierBlock.LIT)) n++;
        }
        return n;
    }

    @Override protected boolean isWarded() { return litBraziers() > 0; }
    @Override protected float wardedDamageFactor() { return 0.05f; }

    @Override
    protected void onWardedHit(Player attacker) {
        if (hintCooldown <= 0) {
            hintCooldown = 20 * 25;
            say("boss.nightmarestorm.hollow_king.hint_oath", 90);
            if (level() instanceof ServerLevel sl) {
                for (BlockPos p : braziers()) sl.sendParticles(ModParticles.RUNE.get(), p.getX() + 0.5, p.getY() + 1.5, p.getZ() + 0.5, 6, 0.2, 0.3, 0.2, 0.01);
            }
        }
    }

    @Override
    protected void onPhaseChange(int phase) {
        attack = -1;
        playAction(STAGGER);
        level().playSound(null, blockPosition(), ModSounds.KING_ROAR.get(), SoundSource.HOSTILE, 3f, phase == 1 ? 0.9f : 0.75f);
        fxAll(ScreenFxPayload.SHAKE, 0.8f, 40);
        if (phase == 1) {
            say("boss.nightmarestorm.hollow_king.phase2", 100);
            relightTimer = 20 * 6; // immediately re-swears his oath
        } else {
            say("boss.nightmarestorm.hollow_king.phase3", 100);
            fxAll(ScreenFxPayload.FLASH_WHITE, 0.5f, 10);
        }
    }

    @Override
    protected void tickBoss() {
        ServerLevel sl = (ServerLevel) level();
        if (hintCooldown > 0) hintCooldown--;
        Player target = nearestTarget();
        if (tickCount % 6 == 0) sl.sendParticles(ModParticles.ASH.get(), getX(), getY() + 2.5, getZ(), 2, 0.5, 0.5, 0.5, 0.01);
        tickSigils(sl);
        if (target == null) { getNavigation().stop(); return; }

        if (attack >= 0) {
            attackT++;
            runAttack(sl, target);
            return;
        }
        if (cooldown > 0) cooldown--;
        if (phase() >= 1 && --relightTimer <= 0) {
            relightTimer = 20 * (phase() >= 2 ? 40 : 30);
            if (litBraziers() < braziers().size()) { begin(RELIGHT); return; }
        }
        if (--summonTimer <= 0) {
            summonTimer = 20 * 25;
            if (squireCount(sl) < 3) { begin(SUMMON); return; }
        }
        double dist = distanceTo(target);
        if (cooldown <= 0) {
            int r = random.nextInt(10);
            if (phase() >= 2 && r < 2) { begin(BEAM); return; }
            if (phase() >= 2 && dist > 8 && r < 5) { begin(CHARGE); return; }
            if (phase() >= 1 && r == 5) { begin(ASH_WAVE); return; }
            if (phase() >= 1 && r == 6) { begin(SIGIL); return; }
            if (r == 7 && dist < 14) { begin(BELL); return; }
            if (dist < 5) { begin(random.nextInt(3) == 0 ? OVERHEAD : COMBO); return; }
        }
        faceTarget(target);
        getNavigation().moveTo(target, dist > 12 ? 1.3 : 1.0);
    }

    private void begin(int a) {
        attack = a;
        attackT = 0;
        getNavigation().stop();
        playAction(a);
    }

    private void end(int cd) { attack = -1; cooldown = cd; }

    private void runAttack(ServerLevel sl, Player target) {
        switch (attack) {
            case COMBO -> {
                if (attackT < 10) faceTarget(target);
                if (attackT == 14 || attackT == 26 || attackT == 40) {
                    playSound(ModSounds.BLADE_SWING.get(), 1.5f, 0.5f);
                    faceTarget(target);
                    arcHit(target, 5, 140, attackT == 40 ? 14 : 9, InjuryProfile.builder().bleed(0.35f, 160).sever(attackT == 40 ? 0.05f : 0f).build());
                }
                if (attackT >= 52) end(25);
            }
            case OVERHEAD -> {
                if (attackT < 16) faceTarget(target);
                if (attackT == 24) {
                    Vec3 at = position().add(getLookAngle().multiply(3, 0, 3));
                    sl.sendParticles(ModParticles.DEBRIS.get(), at.x, at.y + 0.2, at.z, 30, 1, 0.1, 1, 0.15);
                    playSound(ModSounds.KING_SLAM.get(), 2f, 0.8f);
                    fxAll(ScreenFxPayload.SHAKE, 0.5f, 12);
                    areaHit(at, 2.8, 18, InjuryProfile.builder().fracture(0.6f, 500).build());
                }
                if (attackT >= 40) end(30);
            }
            case SUMMON -> {
                if (attackT == 20) {
                    playSound(ModSounds.KING_ROAR.get(), 2f, 1.1f);
                    for (int i = 0; i < 2; i++) {
                        HollowSquire sq = ModEntities.HOLLOW_SQUIRE.get().create(sl);
                        if (sq == null) continue;
                        double a = random.nextDouble() * Math.PI * 2;
                        sq.moveTo(getX() + Math.cos(a) * 4, getY(), getZ() + Math.sin(a) * 4, random.nextFloat() * 360, 0);
                        sq.finalizeSpawn(sl, sl.getCurrentDifficultyAt(sq.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                        sl.addFreshEntity(sq);
                        sl.sendParticles(ModParticles.ASH.get(), sq.getX(), sq.getY() + 1, sq.getZ(), 30, 0.4, 1, 0.4, 0.02);
                    }
                }
                if (attackT >= 36) end(20);
            }
            case BELL -> {
                if (attackT == 18) {
                    level().playSound(null, blockPosition(), ModSounds.KING_BELL.get(), SoundSource.HOSTILE, 4f, 0.8f);
                    fxAll(ScreenFxPayload.SHAKE, 0.4f, 30);
                    fxAll(ScreenFxPayload.VIGNETTE, 0.8f, 100);
                    for (Player p : playersInArena()) {
                        p.addEffect(new MobEffectInstance(ModEffects.TERROR, 160, 0));
                        if (p.distanceTo(this) < 6) p.knockback(1.2, getX() - p.getX(), getZ() - p.getZ());
                    }
                    ring(ModParticles.ENERGY_BURST.get(), position(), 6, 40);
                }
                if (attackT >= 36) end(30);
            }
            case ASH_WAVE -> {
                if (attackT == 16) {
                    playSound(ModSounds.KING_SLAM.get(), 2.5f, 0.6f);
                    waveRadius = 1.5;
                }
                if (attackT > 16 && waveRadius < 22) {
                    waveRadius += 0.6;
                    ring(ModParticles.ASH.get(), position(), waveRadius, (int) (waveRadius * 5));
                    if (attackT % 2 == 0) ring(ModParticles.EMBER.get(), position(), waveRadius, (int) (waveRadius * 2));
                    for (Player p : playersInArena()) {
                        double d = p.position().subtract(position()).horizontalDistance();
                        // The wave hugs the floor: jumping over it avoids the hit.
                        if (Math.abs(d - waveRadius) < 0.7 && p.getY() - getY() < 0.9 && p.invulnerableTime <= 10) {
                            currentInjury = InjuryProfile.builder().hex(0.3f, 300).build();
                            p.hurt(damageSources().mobAttack(this), scaleDamage(9));
                        }
                    }
                }
                if (waveRadius >= 22 || attackT > 80) end(30);
            }
            case SIGIL -> {
                if (attackT == 10) {
                    sigils.clear();
                    for (Player p : playersInArena()) sigils.add(p.position());
                    playSound(ModSounds.EVT_DISTORT.get(), 1.5f, 0.6f);
                }
                if (attackT >= 30) end(20);
            }
            case RELIGHT -> {
                if (attackT == 24) {
                    level().playSound(null, blockPosition(), ModSounds.KING_BELL.get(), SoundSource.HOSTILE, 3f, 0.6f);
                    say("boss.nightmarestorm.hollow_king.oath", 80);
                    int relit = 0;
                    for (BlockPos p : braziers()) {
                        var s = level().getBlockState(p);
                        if (s.is(ModBlocks.OATH_BRAZIER.get()) && !s.getValue(OathBrazierBlock.LIT) && relit < (phase() >= 2 ? 1 : 2)) {
                            OathBrazierBlock.setLit(level(), p, true);
                            sl.sendParticles(ModParticles.RUNE.get(), p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 20, 0.3, 0.6, 0.3, 0.05);
                            relit++;
                        }
                    }
                }
                if (attackT >= 40) end(20);
            }
            case BEAM -> {
                if (attackT == 1) {
                    beamFrom = Vec3.atCenterOf(arenaCenter()).add(43, 19, 0);
                    beamTo = target.position();
                    say("boss.nightmarestorm.hollow_king.beam", 40);
                }
                if (beamFrom != null) {
                    if (attackT < 30) {
                        // Telegraph: a thin line of light tracking the target slowly.
                        beamTo = beamTo.lerp(target.position(), 0.08);
                        if (attackT % 3 == 0) line(sl, ModParticles.DISTORTED_LIGHT.get(), beamFrom, beamTo, 0.8);
                    } else if (attackT <= 45) {
                        line(sl, ModParticles.ENERGY_BURST.get(), beamFrom, beamTo, 0.6);
                        if (attackT == 30) { fxAll(ScreenFxPayload.FLASH_WHITE, 0.3f, 6); playSound(ModSounds.STORM_CRACK.get(), 2f, 0.5f); }
                        for (Player p : playersInArena()) {
                            if (distToSegment(p.position().add(0, 1, 0), beamFrom, beamTo.add(0, 0.5, 0)) < 1.4 && p.invulnerableTime <= 10) {
                                currentInjury = InjuryProfile.builder().distort(0.5f, 120).build();
                                p.hurt(damageSources().mobAttack(this), scaleDamage(10));
                                p.igniteForSeconds(3);
                            }
                        }
                    }
                }
                if (attackT >= 50) { beamFrom = null; end(30); }
            }
            case CHARGE -> {
                if (attackT < 20) {
                    faceTarget(target);
                    if (attackT % 4 == 0) sl.sendParticles(ModParticles.ASH.get(), getX(), getY() + 0.2, getZ(), 6, 0.5, 0.1, 0.5, 0.05);
                }
                if (attackT == 20) {
                    chargeDir = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                    playSound(ModSounds.KING_ROAR.get(), 2f, 1.2f);
                }
                if (attackT > 20 && attackT <= 42 && chargeDir != null) {
                    setDeltaMovement(chargeDir.x * 0.85, getDeltaMovement().y, chargeDir.z * 0.85);
                    hasImpulse = true;
                    for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.8))) {
                        if (p.invulnerableTime <= 10) {
                            currentInjury = InjuryProfile.builder().fracture(0.5f, 400).build();
                            if (p.hurt(damageSources().mobAttack(this), scaleDamage(14))) p.knockback(1.6, -chargeDir.x, -chargeDir.z);
                        }
                    }
                    if (horizontalCollision) {
                        playSound(ModSounds.KING_SLAM.get(), 2f, 0.7f);
                        fxAll(ScreenFxPayload.SHAKE, 0.6f, 20);
                        // Masonry rains down where he struck the wall.
                        for (int i = 0; i < 6; i++) {
                            BossProjectile d = new BossProjectile(level(), this, BossProjectile.DEBRIS, 6, InjuryProfile.builder().fracture(0.2f, 300).build());
                            d.setPos(getX() + random.nextGaussian() * 4, getY() + 10, getZ() + random.nextGaussian() * 4);
                            d.setDeltaMovement(0, -0.3, 0);
                            sl.addFreshEntity(d);
                        }
                        playAction(STAGGER);
                        attackT = 70; // stunned: punish window
                    }
                }
                if (attackT >= 42 && attackT < 70) end(30);
                if (attackT >= 110) end(10);
            }
            default -> end(20);
        }
    }

    private void tickSigils(ServerLevel sl) {
        if (sigils.isEmpty()) return;
        int age = attack == SIGIL ? attackT : 40;
        for (Vec3 s : sigils) {
            if (tickCount % 3 == 0) ring(ModParticles.RUNE.get(), s, 2.5, 14);
        }
        if (age >= 28 || attack != SIGIL) {
            for (Vec3 s : sigils) {
                sl.sendParticles(ModParticles.ENERGY_BURST.get(), s.x, s.y + 0.2, s.z, 20, 1.2, 0.1, 1.2, 0.02);
                for (Player p : level().getEntitiesOfClass(Player.class, new AABB(s, s).inflate(2.5, 2, 2.5))) {
                    p.addEffect(new MobEffectInstance(ModEffects.SEALED, 120, 0));
                    currentInjury = InjuryProfile.NONE;
                    p.hurt(damageSources().indirectMagic(this, this), scaleDamage(4));
                }
            }
            sigils.clear();
        }
    }

    private void line(ServerLevel sl, net.minecraft.core.particles.ParticleOptions p, Vec3 a, Vec3 b, double step) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        Vec3 u = d.normalize();
        for (double t = 0; t < len; t += step) sl.sendParticles(p, a.x + u.x * t, a.y + u.y * t, a.z + u.z * t, 1, 0, 0, 0, 0);
    }

    private static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Math.max(0, Math.min(1, p.subtract(a).dot(ab) / ab.lengthSqr()));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private int squireCount(ServerLevel sl) {
        return sl.getEntitiesOfClass(HollowSquire.class, getBoundingBox().inflate(arenaRadius)).size();
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.SQUIRE_CLANK.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.KING_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.BOSS_DEATH.get(); }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.SQUIRE_CLANK.get(), 0.6f, 0.6f);
    }
}
