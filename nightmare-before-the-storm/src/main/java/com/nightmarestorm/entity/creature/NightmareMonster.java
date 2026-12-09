package com.nightmarestorm.entity.creature;

import com.nightmarestorm.ai.BehaviorProfile;
import com.nightmarestorm.ai.BrainState;
import com.nightmarestorm.ai.HorrorBrain;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModTags;
import com.nightmarestorm.entity.AnimatedEntity;
import com.nightmarestorm.entity.Supernatural;
import com.nightmarestorm.injury.InjuryInflictor;
import com.nightmarestorm.injury.InjuryProfile;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Base for every Otherworld creature: a {@link HorrorBrain}, a weighted list of telegraphed
 * attacks, synced animation actions, and supernatural resistances.
 */
public abstract class NightmareMonster extends Monster implements Supernatural, InjuryInflictor, AnimatedEntity {
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(NightmareMonster.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(NightmareMonster.class, EntityDataSerializers.INT);

    /** A telegraphed attack: animation, hit frame, length, damage multiplier, reach and injuries. */
    public record AttackSpec(int action, int hitTick, int length, float damage, double reach, double arcDegrees, InjuryProfile injury, int weight) {}

    protected final HorrorBrain brain;
    private AttackSpec currentAttack;
    private int actionSeq;

    protected NightmareMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.brain = new HorrorBrain(this, createProfile());
        this.xpReward = 8;
    }

    protected abstract BehaviorProfile createProfile();

    /** Attacks this creature can choose from (weighted). */
    protected abstract List<AttackSpec> attacks();

    // ------------------------------------------------------------ sync

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STATE, BrainState.WANDERING.ordinal());
        b.define(DATA_ACTION, 0);
    }

    public BrainState syncedState() { return BrainState.VALUES[Math.floorMod(entityData.get(DATA_STATE), BrainState.VALUES.length)]; }

    @Override public int actionData() { return entityData.get(DATA_ACTION); }

    /** Triggers a one-shot animation on clients. */
    public void playAction(int action) {
        actionSeq = (actionSeq + 1) & 0xFFFFFF;
        entityData.set(DATA_ACTION, (actionSeq << 8) | (action & 0xFF));
    }

    public HorrorBrain brain() { return brain; }

    // ------------------------------------------------------------ AI

    @Override
    protected void registerGoals() {
        // Behaviour is driven by HorrorBrain; vanilla goals only handle swimming.
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        brain.tick();
        if (tickCount % 5 == 0) entityData.set(DATA_STATE, brain.state().ordinal());
    }

    public void onBrainStateChanged(BrainState from, BrainState to) {}
    public void onSpotted(Player player) {}
    /** Called every 100 ticks while stalking: whispers, footsteps, a branch snapping. */
    public void onStalkPulse(Player target) {}
    public void huntTick(Player target) {}
    public boolean ignoresWards() { return false; }

    private boolean chaser;
    /** Part of a scripted chase: it hunts through wards and light until the chase ends. Not saved. */
    public boolean isChaser() { return chaser; }
    public void setChaser(boolean on) { chaser = on; }
    public boolean freezesWhenWatched() { return false; }
    public int vanishDuration() { return 20; }
    public void beginVanish(Player target) {}
    public void finishVanish(Player target) {}

    /** Picks and begins an attack; return false to decline. */
    public boolean startAttack(Player target) {
        List<AttackSpec> options = attacks().stream().filter(a -> distanceTo(target) <= a.reach() + target.getBbWidth()).toList();
        if (options.isEmpty()) return false;
        int total = options.stream().mapToInt(AttackSpec::weight).sum();
        int roll = random.nextInt(Math.max(1, total));
        for (AttackSpec a : options) {
            roll -= a.weight();
            if (roll < 0) {
                currentAttack = a;
                playAction(a.action());
                onAttackStart(a, target);
                return true;
            }
        }
        return false;
    }

    protected void onAttackStart(AttackSpec attack, Player target) {}

    /** @return true when the attack has finished */
    public boolean attackTick(Player target, int t) {
        AttackSpec a = currentAttack;
        if (a == null) return true;
        if (t == a.hitTick() && target != null) performHit(a, target);
        return t >= a.length();
    }

    protected void performHit(AttackSpec a, Player target) {
        Vec3 to = target.position().subtract(position());
        double angle = Math.toDegrees(Math.atan2(-to.x, to.z)) - getYRot();
        angle = ((angle % 360) + 540) % 360 - 180;
        if (distanceTo(target) > a.reach() + target.getBbWidth() || Math.abs(angle) > a.arcDegrees() / 2) {
            onAttackMissed(a, target);
            return;
        }
        float dmg = (float) (getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * a.damage() * ServerConfig.CREATURE_DAMAGE.get());
        if (target.hurt(damageSources().mobAttack(this), dmg)) onAttackLanded(a, target);
    }

    protected void onAttackLanded(AttackSpec attack, Player target) {}
    protected void onAttackMissed(AttackSpec attack, Player target) {}

    @Override
    public InjuryProfile injuryFor(LivingEntity victim, float damage) {
        return currentAttack != null ? currentAttack.injury() : InjuryProfile.NONE;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        // Melee is handled by the attack system; vanilla doHurtTarget is used only as a fallback.
        return super.doHurtTarget(target);
    }

    // ------------------------------------------------------------ damage

    /** Multiplier on damage from ordinary sources; spectral beings shrug off steel. */
    protected float mundaneDamageMultiplier() { return 1f; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(ModTags.BLESSED_DAMAGE) && !(source.getEntity() instanceof Player p && p.getMainHandItem().is(ModTags.BLESSED_WEAPONS))) {
            amount *= mundaneDamageMultiplier();
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof Player p && brain.state() != BrainState.VANISHING) {
            onHurtBy(p);
        }
        return hurt;
    }

    protected void onHurtBy(Player attacker) {
        if (!brain.state().alert()) brain.alertTo(attacker);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) { return !isPersistenceRequired() && distSqr > 96 * 96; }

    @Override
    public boolean causeFallDamage(float distance, float mult, DamageSource source) {
        return super.causeFallDamage(distance - 4, mult, source);
    }

    protected ServerLevel serverLevel() { return (ServerLevel) level(); }
}
