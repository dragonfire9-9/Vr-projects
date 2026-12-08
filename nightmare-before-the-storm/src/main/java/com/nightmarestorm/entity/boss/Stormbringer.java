package com.nightmarestorm.entity.boss;

import com.nightmarestorm.block.StormSpireBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModDamageTypes;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.creature.StormWraith;
import com.nightmarestorm.entity.projectile.BossProjectile;
import com.nightmarestorm.injury.InjuryProfile;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.story.StoryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * THE STORMBRINGER — the thing at the Eye that has been looking for a Witness.
 * <ul>
 *   <li>Shielded by the storm itself. It calls lightning down on you; lure a strike onto one of the
 *       six storm spires and the spire charges, arcing into it and breaking the shield.</li>
 *   <li>Phase 2 (70%): gale fronts, mimicry of your friends' voices, storm wraiths.</li>
 *   <li>Phase 3 (40%): fractures through space, turns your senses against you (control inversion,
 *       disabled by the accessibility option), and shifts between forms.</li>
 *   <li>At 10% Mara steps in. The final blow is not yours.</li>
 * </ul>
 */
public class Stormbringer extends NightmareBoss {
    public static final String[] ACTIONS = {"bolt", "call_lightning", "gale", "mimic", "summon", "fracture", "invert", "shift", "stagger", "finale"};
    public static final int BOLT = 0, CALL = 1, GALE = 2, MIMIC = 3, SUMMON = 4, FRACTURE = 5, INVERT = 6, SHIFT = 7, STAGGER = 8, FINALE = 9;
    private static final double SPIRE_LURE = 4.5;

    private int attack = -1;
    private int attackT;
    private int cooldown = 60;
    private final List<BlockPos> spires = new ArrayList<>();
    private final List<Vec3> strikes = new ArrayList<>();
    private int strikeT;
    private Vec3 hover;
    private int finaleT = -1;
    private int mimicIndex;
    private int hintCooldown;

    public Stormbringer(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
        arenaRadius = 40;
        setNoGravity(true);
        moveControl = new net.minecraft.world.entity.ai.control.FlyingMoveControl(this, 10, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 900)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.FOLLOW_RANGE, 80)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override protected String bossId() { return "stormbringer"; }
    @Override public int bossIndex() { return 2; }
    @Override protected float[] phaseThresholds() { return new float[]{0.7f, 0.4f}; }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        var nav = new net.minecraft.world.entity.ai.navigation.FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    private List<BlockPos> spires() {
        if (spires.isEmpty() && tickCount % 40 == 0) {
            spires.addAll(scanArena(s -> s.is(ModBlocks.STORM_SPIRE.get()), 12));
        }
        return spires;
    }

    private List<BlockPos> chargedSpires() {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : spires()) {
            var s = level().getBlockState(p);
            if (s.is(ModBlocks.STORM_SPIRE.get()) && s.getValue(StormSpireBlock.CHARGED)) out.add(p);
        }
        return out;
    }

    @Override protected boolean isWarded() { return finaleT < 0 && chargedSpires().isEmpty(); }
    @Override protected float wardedDamageFactor() { return 0.04f; }

    @Override
    protected void onWardedHit(Player attacker) {
        if (hintCooldown <= 0) {
            hintCooldown = 20 * 25;
            say("boss.nightmarestorm.stormbringer.hint_spire", 100);
        }
    }

    @Override
    protected void onPhaseChange(int phase) {
        attack = -1;
        playAction(STAGGER);
        level().playSound(null, blockPosition(), ModSounds.STORM_ROAR.get(), SoundSource.HOSTILE, 4f, phase == 1 ? 0.9f : 0.7f);
        fxAll(ScreenFxPayload.LIGHTNING, 1f, 10);
        fxAll(ScreenFxPayload.SHAKE, 0.9f, 50);
        say(phase == 1 ? "boss.nightmarestorm.stormbringer.phase2" : "boss.nightmarestorm.stormbringer.phase3", 100);
        if (phase == 2) setForm(1);
    }

    // ------------------------------------------------------------ main loop

    @Override
    protected void tickBoss() {
        ServerLevel sl = (ServerLevel) level();
        if (hintCooldown > 0) hintCooldown--;
        if (tickCount % 3 == 0) sl.sendParticles(ModParticles.STORM_STREAK.get(), getX(), getY() + 1.5, getZ(), 3, 1.2, 1.5, 1.2, 0.05);
        tickStrikes(sl);
        tickSpireArcs(sl);

        // Finale: at 10% the fight stops being the player's to win.
        if (finaleT < 0 && getHealth() <= getMaxHealth() * 0.1f) beginFinale();
        if (finaleT >= 0) { tickFinale(sl); return; }

        Player target = nearestTarget();
        if (target == null) { hoverAt(Vec3.atCenterOf(arenaCenter()).add(0, 12, 0)); return; }

        if (attack >= 0) {
            attackT++;
            faceTarget(target);
            runAttack(sl, target);
            hoverAround(target);
            return;
        }
        if (cooldown > 0) cooldown--;
        hoverAround(target);
        faceTarget(target);
        if (cooldown > 0) return;

        int r = random.nextInt(12);
        int ph = phase();
        if (r < 4) begin(CALL);
        else if (r < 7) begin(BOLT);
        else if (ph >= 1 && r == 7) begin(GALE);
        else if (ph >= 1 && r == 8) begin(random.nextBoolean() ? MIMIC : SUMMON);
        else if (ph >= 2 && r == 9) begin(FRACTURE);
        else if (ph >= 2 && r == 10) begin(INVERT);
        else if (ph >= 2 && r == 11) begin(SHIFT);
        else begin(BOLT);
    }

    private void hoverAround(Player target) {
        if (hover == null || tickCount % 60 == 0 || position().distanceToSqr(hover) < 4) {
            double a = random.nextDouble() * Math.PI * 2;
            double dist = 8 + random.nextDouble() * 8;
            Vec3 c = target.position();
            hover = new Vec3(c.x + Math.cos(a) * dist, c.y + 7 + random.nextDouble() * 4, c.z + Math.sin(a) * dist);
            Vec3 center = Vec3.atCenterOf(arenaCenter());
            if (hover.subtract(center).horizontalDistance() > arenaRadius - 4) hover = center.add(0, 10, 0);
        }
        hoverAt(hover);
    }

    private void hoverAt(Vec3 p) {
        Vec3 d = p.subtract(position());
        double len = d.length();
        if (len > 0.3) setDeltaMovement(getDeltaMovement().scale(0.8).add(d.normalize().scale(Math.min(0.12, len * 0.05))));
        else setDeltaMovement(getDeltaMovement().scale(0.8));
        hasImpulse = true;
    }

    private void begin(int a) { attack = a; attackT = 0; playAction(a); }
    private void end(int cd) { attack = -1; cooldown = cd - phase() * 8; }

    private void runAttack(ServerLevel sl, Player target) {
        switch (attack) {
            case BOLT -> {
                if (attackT == 12 || (phase() >= 1 && attackT == 22) || (phase() >= 2 && attackT == 32)) {
                    Vec3 eye = getEyePosition();
                    BossProjectile b = new BossProjectile(level(), this, BossProjectile.STORM_BOLT, 8, InjuryProfile.builder().stat(60).build());
                    b.setPos(eye.x, eye.y, eye.z);
                    Vec3 d = target.getEyePosition().subtract(eye).normalize();
                    b.shoot(d.x, d.y, d.z, 1.4f, 3f);
                    sl.addFreshEntity(b);
                    playSound(ModSounds.STORM_CRACK.get(), 1.4f, 1.5f);
                }
                if (attackT >= 40) end(30);
            }
            case CALL -> {
                if (attackT == 1) {
                    // Marks where lightning will fall — under every player in the arena, 2 s from now.
                    strikes.clear();
                    for (Player p : playersInArena()) strikes.add(p.position());
                    strikeT = 0;
                    level().playSound(null, blockPosition(), ModSounds.AMB_THUNDER.get(), SoundSource.HOSTILE, 3f, 1.3f);
                }
                if (attackT >= 50) end(30);
            }
            case GALE -> {
                if (attackT == 15) {
                    level().playSound(null, blockPosition(), ModSounds.AMB_WIND_GUST.get(), SoundSource.HOSTILE, 3f, 0.7f);
                    fxAll(ScreenFxPayload.BLUR_HURT, 0.5f, 30);
                }
                if (attackT >= 15 && attackT <= 45) {
                    for (Player p : playersInArena()) {
                        Vec3 away = p.position().subtract(position()).multiply(1, 0, 1).normalize();
                        p.push(away.x * 0.09, 0.0, away.z * 0.09);
                        p.hurtMarked = true;
                        if (attackT % 4 == 0) sl.sendParticles(ModParticles.STORM_STREAK.get(), p.getX(), p.getY() + 1, p.getZ(), 4, 1, 0.5, 1, 0.3);
                    }
                }
                if (attackT >= 50) end(30);
            }
            case MIMIC -> {
                if (attackT == 5) {
                    String[] lines = {"theo", "iris", "mara"};
                    String who = lines[mimicIndex++ % lines.length];
                    for (Player p : playersInArena()) if (p instanceof ServerPlayer sp) com.nightmarestorm.network.ModNetwork.say(sp, who, "boss.nightmarestorm.stormbringer.mimic_" + who, 80);
                    for (Player p : playersInArena()) p.addEffect(new MobEffectInstance(ModEffects.DISTORTED, 100, 0));
                    fxAll(ScreenFxPayload.DISTORT, 0.6f, 80);
                }
                if (attackT >= 40) end(20);
            }
            case SUMMON -> {
                if (attackT == 20) {
                    int have = sl.getEntitiesOfClass(StormWraith.class, getBoundingBox().inflate(arenaRadius)).size();
                    for (int i = have; i < 3; i++) {
                        StormWraith w = ModEntities.STORM_WRAITH.get().create(sl);
                        if (w == null) continue;
                        w.moveTo(getX() + random.nextGaussian() * 3, getY(), getZ() + random.nextGaussian() * 3, random.nextFloat() * 360, 0);
                        w.finalizeSpawn(sl, sl.getCurrentDifficultyAt(w.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                        sl.addFreshEntity(w);
                        sl.sendParticles(ModParticles.SPARK.get(), w.getX(), w.getY() + 1, w.getZ(), 20, 0.4, 0.6, 0.4, 0.1);
                    }
                    level().playSound(null, blockPosition(), ModSounds.WRAITH_HOWL.get(), SoundSource.HOSTILE, 2.5f, 0.8f);
                }
                if (attackT >= 36) end(30);
            }
            case FRACTURE -> {
                if (attackT % 10 == 5 && attackT <= 35) {
                    Vec3 from = position();
                    double a = random.nextDouble() * Math.PI * 2;
                    Vec3 to = target.position().add(Math.cos(a) * 6, 4 + random.nextDouble() * 3, Math.sin(a) * 6);
                    sl.sendParticles(ModParticles.DISTORTED_LIGHT.get(), from.x, from.y + 1.5, from.z, 30, 0.5, 1, 0.5, 0.1);
                    teleportTo(to.x, to.y, to.z);
                    sl.sendParticles(ModParticles.PORTAL_WARP.get(), to.x, to.y + 1.5, to.z, 30, 0.5, 1, 0.5, 0.1);
                    playSound(ModSounds.EVT_DISTORT.get(), 1.5f, 1.2f);
                    if (attackT == 35) {
                        // Ends the sequence with a discharge.
                        areaHit(target.position(), 2.5, 10, InjuryProfile.builder().stat(80).build());
                        sl.sendParticles(ModParticles.ENERGY_BURST.get(), target.getX(), target.getY() + 1, target.getZ(), 30, 1, 1, 1, 0.1);
                    }
                }
                if (attackT >= 45) end(30);
            }
            case INVERT -> {
                if (attackT == 10) {
                    say("boss.nightmarestorm.stormbringer.invert", 60);
                    // The client ignores inversion when the accessibility option disables it.
                    fxAll(ScreenFxPayload.INVERT_CONTROLS, 1f, 100);
                    fxAll(ScreenFxPayload.CHROMATIC, 0.7f, 100);
                }
                if (attackT >= 30) end(40);
            }
            case SHIFT -> {
                if (attackT == 15) {
                    setForm((form() + 1) % 3);
                    fxAll(ScreenFxPayload.FLASH_WHITE, 0.4f, 8);
                    level().playSound(null, blockPosition(), ModSounds.STORM_ROAR.get(), SoundSource.HOSTILE, 3f, 1.2f);
                }
                if (attackT >= 30) end(20);
            }
            default -> end(20);
        }
    }

    // ------------------------------------------------------------ lightning and spires

    private void tickStrikes(ServerLevel sl) {
        if (strikes.isEmpty()) return;
        strikeT++;
        for (Vec3 s : strikes) if (strikeT % 3 == 0) ring(ModParticles.SPARK.get(), s, 2.2, 16);
        if (strikeT < 40) return;
        for (Vec3 s : strikes) {
            LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
                bolt.moveTo(s.x, s.y, s.z);
                bolt.setVisualOnly(true);
                sl.addFreshEntity(bolt);
            }
            sl.sendParticles(ModParticles.ENERGY_BURST.get(), s.x, s.y + 0.2, s.z, 30, 1, 0.2, 1, 0.1);
            for (Player p : sl.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(s, s).inflate(2.2, 3, 2.2))) {
                currentInjury = InjuryProfile.builder().stat(100).build();
                p.hurt(ModDamageTypes.source(sl, ModDamageTypes.STORM, this), scaleDamage(12));
            }
            // A strike lured near a spire charges it.
            for (BlockPos sp : spires()) {
                if (Vec3.atCenterOf(sp).subtract(s).horizontalDistance() < SPIRE_LURE) {
                    StormSpireBlock.charge(sl, sp, true);
                    say("boss.nightmarestorm.stormbringer.spire_charged", 60);
                }
            }
        }
        fxAll(ScreenFxPayload.LIGHTNING, 0.8f, 6);
        strikes.clear();
    }

    private void tickSpireArcs(ServerLevel sl) {
        if (tickCount % 40 != 0) return;
        for (BlockPos sp : chargedSpires()) {
            Vec3 a = Vec3.atCenterOf(sp);
            Vec3 b = position().add(0, getBbHeight() / 2, 0);
            Vec3 d = b.subtract(a);
            for (double t = 0; t < 1; t += 0.04) {
                Vec3 p = a.add(d.scale(t)).add(random.nextGaussian() * 0.2, random.nextGaussian() * 0.2, random.nextGaussian() * 0.2);
                sl.sendParticles(ModParticles.SPARK.get(), p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            playSound(ModSounds.STORM_CRACK.get(), 1f, 1.8f);
            super.hurt(ModDamageTypes.source(sl, ModDamageTypes.STORM), 6f);
        }
    }

    // ------------------------------------------------------------ finale

    private void beginFinale() {
        finaleT = 0;
        attack = -1;
        strikes.clear();
        setFinalBlowAllowed(false);
        playAction(FINALE);
        StoryEvents.onStormFinale(this);
    }

    private void tickFinale(ServerLevel sl) {
        finaleT++;
        hoverAt(Vec3.atCenterOf(arenaCenter()).add(0, 6, 0));
        if (finaleT % 5 == 0) sl.sendParticles(ModParticles.STORM_STREAK.get(), getX(), getY() + 2, getZ(), 12, 2, 2, 2, 0.2);
        if (finaleT == 20 * 14) {
            fxAll(ScreenFxPayload.FLASH_WHITE, 1f, 40);
            setFinalBlowAllowed(true);
            kill();
        }
    }

    public boolean inFinale() { return finaleT >= 0; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (finaleT >= 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(source, amount);
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.AMB_STORM.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.STORM_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.BOSS_DEATH.get(); }
    @Override public boolean isFlapping() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("finale", finaleT);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        finaleT = tag.contains("finale") ? tag.getInt("finale") : -1;
        if (finaleT >= 0) setFinalBlowAllowed(false);
    }
}
