package com.nightmarestorm.entity.creature;

import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.AnimatedEntity;
import com.nightmarestorm.entity.Supernatural;
import com.nightmarestorm.events.MimicDirector;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.story.Friend;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * A Mimic wears someone the victim trusts: another player in the party, or (with nobody else around)
 * one of the friends. It never wears the victim, and the person it wears is fixed when it appears.
 *
 * <p>Its life runs SPAWN → OBSERVATION → IMITATION → LURING → PURSUIT → CONSUMPTION → DESPAWN. It always
 * dissolves {@link ServerConfig#MIMIC_LIFETIME} seconds after it appeared: the clock is the game time it
 * was born at, which nothing (a new target, being hurt, a reload) can reset, and it is never saved with the
 * chunk. It also leaves at once if the person it wears or its victim is no longer there.
 *
 * <p>The disguise is drawn on each client from the skin that client already shows for that player; the
 * server sends nothing about the account but its UUID, which every client in the game already knows.
 * Voice imitation only happens for players who opted in, and then only as a synthetic voice from two numbers.
 */
public class Mimic extends Monster implements Supernatural, AnimatedEntity {
    public enum Stage { SPAWN, OBSERVATION, IMITATION, LURING, PURSUIT, CONSUMPTION, DESPAWN;
        static final Stage[] VALUES = values();
        public boolean revealed() { return this == PURSUIT || this == CONSUMPTION; }
    }

    /** How a Mimic goes about it. Durations are ticks; {@code pursueAt} is the fraction of its life when it gives up luring and hunts. */
    public enum Personality {
        SHY(120, 80, 9, 14, 1.15f, 1.25f, 2f, 95),
        BOLD(60, 60, 4, 8, 1.3f, 1.0f, 0.8f, 70),
        PATIENT(160, 140, 7, 12, 1.2f, 0.6f, 0.85f, 110),
        CRUEL(50, 60, 6, 10, 1.45f, 1.0f, 0.55f, 60);

        public final int observe, imitate, callEvery;
        public final double lureMin, lureMax;
        public final float speed, tells, pursueAt;
        static final Personality[] VALUES = values();

        Personality(int observe, int imitate, double lureMin, double lureMax, float speed, float tells, float pursueAt, int callEvery) {
            this.observe = observe; this.imitate = imitate; this.lureMin = lureMin; this.lureMax = lureMax;
            this.speed = speed; this.tells = tells; this.pursueAt = pursueAt; this.callEvery = callEvery;
        }
    }

    public static final int ACT_BECKON = 1, ACT_REVEAL = 2, ACT_ENVELOP = 3;
    public static final int SPAWN_TICKS = 20, DESPAWN_TICKS = 24, CONSUME_TICKS = 50;

    private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_DISGUISE = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_FRIEND = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PERSONALITY = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TELLS = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STAGE_START = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);

    /** Client only: the latest one-shot action and the tick it began, for the renderer's poses. */
    public int clientAction, clientActionStart = -1000;
    private int seenActionData;

    private long bornAt = -1;
    private UUID victimId;
    private int stageTicks, nextCall, stareTicks, breakFree, actionSeq;

    public Mimic(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STAGE, Stage.SPAWN.ordinal());
        b.define(DATA_ACTION, 0);
        b.define(DATA_DISGUISE, Optional.empty());
        b.define(DATA_FRIEND, -1);
        b.define(DATA_PERSONALITY, 0);
        b.define(DATA_TELLS, 100);
        b.define(DATA_STAGE_START, 0);
    }

    // ------------------------------------------------------------------ identity

    public Stage stage() { return Stage.VALUES[Math.floorMod(entityData.get(DATA_STAGE), Stage.VALUES.length)]; }
    /** Client tick count when the current stage began, for fades. */
    public int stageStart() { return entityData.get(DATA_STAGE_START); }
    public Personality personality() { return Personality.VALUES[Math.floorMod(entityData.get(DATA_PERSONALITY), Personality.VALUES.length)]; }
    public void setPersonality(Personality p) { entityData.set(DATA_PERSONALITY, p.ordinal()); }
    /** 0–200: how often the disguise slips (100 = normal). */
    public int tells() { return entityData.get(DATA_TELLS); }
    public Optional<UUID> disguisePlayer() { return entityData.get(DATA_DISGUISE); }
    public Optional<Friend> disguiseFriend() {
        int f = entityData.get(DATA_FRIEND);
        return f < 0 || f >= Friend.values().length ? Optional.empty() : Optional.of(Friend.values()[f]);
    }
    public boolean disguised() { return disguisePlayer().isPresent() || disguiseFriend().isPresent(); }
    public UUID victimId() { return victimId; }
    public long bornAt() { return bornAt; }

    /** Wears another player. Refused if it would be the victim, or once a disguise has been chosen. */
    public boolean setDisguise(UUID player) {
        if (player == null || player.equals(victimId) || disguised()) return false;
        entityData.set(DATA_DISGUISE, Optional.of(player));
        return true;
    }

    /** Wears one of the friends (used when the victim has no one else nearby). Refused once a disguise is chosen. */
    public boolean setDisguise(Friend friend) {
        if (friend == null || disguised()) return false;
        entityData.set(DATA_FRIEND, friend.ordinal());
        return true;
    }

    /**
     * Who it is after. Changing the victim (a pass-off between players, say) never touches the clock, and is
     * refused if the new victim is the one being imitated.
     */
    public boolean setVictim(UUID victim) {
        if (victim == null || disguisePlayer().map(victim::equals).orElse(false)) return false;
        victimId = victim;
        return true;
    }

    public int lifetimeTicks() { return ServerConfig.MIMIC_LIFETIME.get() * 20; }

    @Override public int actionData() { return entityData.get(DATA_ACTION); }

    private void playAction(int a) {
        actionSeq = (actionSeq + 1) & 0xFFFFFF;
        entityData.set(DATA_ACTION, (actionSeq << 8) | a);
    }

    private void setStage(Stage s) {
        if (stage() == s) return;
        entityData.set(DATA_STAGE, s.ordinal());
        entityData.set(DATA_STAGE_START, tickCount);
        stageTicks = 0;
    }

    // ------------------------------------------------------------------ the clock

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (actionData() != seenActionData) {
                seenActionData = actionData();
                clientAction = seenActionData & 0xFF;
                clientActionStart = tickCount;
            }
            if (stage() == Stage.DESPAWN && random.nextInt(2) == 0) {
                level().addParticle(ModParticles.GHOST_TRAIL.get(), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.03, 0);
            }
            return;
        }
        long now = level().getGameTime();
        if (bornAt < 0) {
            bornAt = now;
            if (victimId == null) MimicDirector.adopt(this);   // summoned by hand: pick the nearest player
            if (isRemoved()) return;
            float diff = switch (level().getDifficulty()) { case EASY -> 1.3f; case HARD -> 0.75f; default -> 1f; };
            entityData.set(DATA_TELLS, Math.round(100 * diff * personality().tells * ServerConfig.MIMIC_TELLS.get().floatValue()));
        }
        long age = now - bornAt;
        int life = lifetimeTicks();
        // A hard stop no matter what state it is in: it is gone shortly after its time.
        if (age >= life + DESPAWN_TICKS + 20) { discard(); return; }
        if (stage() != Stage.DESPAWN) {
            if (age >= life) { despawn(); }
            else if (!stillValid()) { despawn(); }
        }
        stageTicks++;
        if (stage() == Stage.DESPAWN) {
            getNavigation().stop();
            if (stageTicks >= DESPAWN_TICKS) discard();
        }
    }

    /** Leaves (dissolving) now. Safe to call more than once. */
    public void despawn() {
        if (stage() == Stage.DESPAWN || level().isClientSide) return;
        setStage(Stage.DESPAWN);
        getNavigation().stop();
        setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        level().playSound(null, blockPosition(), ModSounds.WATCHER_VANISH.get(), SoundSource.HOSTILE, 0.7f, 1.3f);
        ((ServerLevel) level()).sendParticles(ModParticles.GHOST_TRAIL.get(), getX(), getY() + 1, getZ(), 24, 0.3, 0.8, 0.3, 0.02);
    }

    private ServerPlayer victim() {
        return victimId == null ? null : level().getServer().getPlayerList().getPlayer(victimId);
    }

    private ServerPlayer imitated() {
        return disguisePlayer().map(id -> level().getServer().getPlayerList().getPlayer(id)).orElse(null);
    }

    /** It only makes sense while its victim and the person it wears are both still here. */
    private boolean stillValid() {
        ServerPlayer v = victim();
        if (v == null || !v.isAlive() || v.level() != level() || v.isSpectator()) return false;
        if (ModAttachments.of(v).cinematicTicks > 0) return false;
        if (disguisePlayer().isPresent()) {
            ServerPlayer d = imitated();
            if (d == null || !d.isAlive() || d.level() != level() || d.isSpectator() || d == v) return false;
        } else if (disguiseFriend().isEmpty()) {
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ behaviour

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Stage s = stage();
        ServerPlayer v = victim();
        if (s == Stage.DESPAWN || v == null) return;
        Personality p = personality();
        long age = level().getGameTime() - bornAt;
        double dist = distanceTo(v);
        switch (s) {
            case SPAWN -> {
                getNavigation().stop();
                getLookControl().setLookAt(v, 30, 30);
                if (stageTicks >= SPAWN_TICKS) setStage(Stage.OBSERVATION);
            }
            case OBSERVATION -> {
                getNavigation().stop();
                copyImitated(false);
                getLookControl().setLookAt(v, 20, 20);
                if (stageTicks >= p.observe || (stageTicks > 20 && sees(v))) setStage(Stage.IMITATION);
            }
            case IMITATION -> {
                copyImitated(true);
                if (stageTicks >= p.imitate) { setStage(Stage.LURING); nextCall = 10; }
            }
            case LURING -> lure(v, p, age, dist);
            case PURSUIT -> {
                setShiftKeyDown(false);
                double speed = p.speed * difficultySpeed();
                getNavigation().moveTo(v, speed);
                getLookControl().setLookAt(v, 60, 60);
                boolean time = age < lifetimeTicks() - CONSUME_TICKS - 5;
                if (time && dist < 1.8 && hasLineOfSight(v)) {
                    setStage(Stage.CONSUMPTION);
                    beginConsume(v);
                }
            }
            case CONSUMPTION -> consume(v);
            default -> {}
        }
    }

    private float difficultySpeed() {
        return switch (level().getDifficulty()) { case EASY -> 0.92f; case HARD -> 1.12f; default -> 1f; };
    }

    /** Is the victim looking straight at it, with nothing in between? */
    private boolean sees(Player v) {
        Vec3 to = getEyePosition().subtract(v.getEyePosition()).normalize();
        return to.dot(v.getViewVector(1f)) > 0.94 && v.hasLineOfSight(this);
    }

    /** Copies what the imitated player is doing: crouching, sprinting, swinging, roughly how they move. */
    private void copyImitated(boolean move) {
        ServerPlayer d = imitated();
        if (d != null) {
            setShiftKeyDown(d.isShiftKeyDown());
            setSprinting(d.isSprinting());
            // The item, never its contents, and in the wrong hand: a mirror's mistake.
            ItemStack held = d.getMainHandItem();
            ItemStack shown = held.isEmpty() ? ItemStack.EMPTY : new ItemStack(held.getItem());
            if (!ItemStack.isSameItem(getOffhandItem(), shown)) setItemSlot(EquipmentSlot.OFFHAND, shown);
            if (d.swinging && !swinging) swing(InteractionHand.OFF_HAND);
            if (move) {
                Vec3 m = d.getDeltaMovement();
                if (m.horizontalDistanceSqr() > 0.002) {
                    getMoveControl().setWantedPosition(getX() + m.x * 10, getY(), getZ() + m.z * 10, d.isSprinting() ? 1.2 : 0.9);
                } else {
                    getNavigation().stop();
                }
                setYHeadRot(d.getYHeadRot());
                setXRot(d.getXRot());
            }
        } else if (move) {
            // A friend's idle: drift about where the victim can see it.
            ServerPlayer v = victim();
            if (v != null && getNavigation().isDone() && random.nextInt(30) == 0) {
                Vec3 around = v.position().add((random.nextDouble() - 0.5) * 24, 0, (random.nextDouble() - 0.5) * 24);
                if (around.distanceTo(v.position()) > 10) getNavigation().moveTo(around.x, around.y, around.z, 0.7);
            }
        }
    }

    /** Draws the victim away: keeps its distance, beckons and calls, walks off into the dark. */
    private void lure(ServerPlayer v, Personality p, long age, double dist) {
        copyImitated(false);
        getLookControl().setLookAt(v, 30, 30);
        if (dist < Math.max(2.5, p.lureMin - 4)) { reveal(); return; }
        if (age > lifetimeTicks() * p.pursueAt) { reveal(); return; }
        if (p == Personality.SHY) {
            stareTicks = dist < 8 && sees(v) ? stareTicks + 1 : Math.max(0, stareTicks - 2);
            if (stareTicks > 40) { despawn(); return; }   // seen through: it will not be caught out
        }
        if (dist < p.lureMin) {
            Vec3 away = position().subtract(v.position()).multiply(1, 0, 1).normalize();
            Vec3 best = null;
            int bestLight = 99;
            for (int i = 0; i < 6; i++) {
                double turn = (random.nextDouble() - 0.5) * 1.6;
                Vec3 dir = away.yRot((float) turn);
                Vec3 at = position().add(dir.scale(6 + random.nextInt(4)));
                int light = level().getMaxLocalRawBrightness(BlockPos.containing(at));
                if (light < bestLight) { bestLight = light; best = at; }
            }
            if (best != null) getNavigation().moveTo(best.x, best.y, best.z, 1.0);
        } else if (dist > p.lureMax) {
            Vec3 toward = v.position().subtract(position()).normalize();
            Vec3 at = position().add(toward.scale(dist - p.lureMax + 2));
            getNavigation().moveTo(at.x, at.y, at.z, 0.9);
        } else if (getNavigation().isDone()) {
            getNavigation().stop();
        }
        if (--nextCall <= 0) {
            nextCall = p.callEvery + random.nextInt(30);
            playAction(ACT_BECKON);
            MimicDirector.call(this, v);
        }
    }

    private void reveal() {
        setStage(Stage.PURSUIT);
        playAction(ACT_REVEAL);
        setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        level().playSound(null, blockPosition(), ModSounds.MIMIC_REVEAL.get(), SoundSource.HOSTILE, 1.2f, 1f);
        ServerPlayer v = victim();
        if (v != null) {
            ModAttachments.of(v).addDread(20);
            ModNetwork.fx(v, ScreenFxPayload.VIGNETTE, 0.9f, 40);
        }
    }

    // ------------------------------------------------------------------ consumption (never shown: the screen goes dark)

    private void beginConsume(ServerPlayer v) {
        breakFree = 0;
        playAction(ACT_ENVELOP);
        getNavigation().stop();
        level().playSound(null, blockPosition(), ModSounds.MIMIC_CONSUME.get(), SoundSource.HOSTILE, 1.2f, 1f);
        ModNetwork.fx(v, ScreenFxPayload.FADE_BLACK, 1f, CONSUME_TICKS + 20);
        ModAttachments.of(v).addDread(40);
    }

    private void consume(ServerPlayer v) {
        // Held where they stand.
        v.setDeltaMovement(0, Math.min(0, v.getDeltaMovement().y), 0);
        v.hurtMarked = true;
        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 6, false, false));
        getLookControl().setLookAt(v, 90, 90);
        if (distanceTo(v) > 3.5) { setStage(Stage.PURSUIT); return; }   // pulled apart
        if (stageTicks >= CONSUME_TICKS) {
            float amount = switch (level().getDifficulty()) {
                case HARD -> Float.MAX_VALUE;              // costs a life
                case NORMAL -> v.getMaxHealth() * 0.8f;
                default -> v.getMaxHealth() * 0.45f;
            };
            v.hurt(damageSources().mobAttack(this), amount);
            despawn();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (!hurt || level().isClientSide || !(source.getEntity() instanceof Player)) return hurt;
        switch (stage()) {
            case CONSUMPTION -> { if (++breakFree >= 2) { level().playSound(null, blockPosition(), ModSounds.MIMIC_REVEAL.get(), SoundSource.HOSTILE, 1f, 1.4f); despawn(); } }
            case SPAWN, OBSERVATION, IMITATION, LURING -> {
                Personality p = personality();
                if (p == Personality.SHY || p == Personality.PATIENT) despawn();
                else reveal();
            }
            default -> {}
        }
        return true;
    }

    // ------------------------------------------------------------------ small mistakes

    /** Its footsteps are not quite anyone's. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (stage().revealed()) super.playStepSound(pos, state);
        else playSound(ModSounds.MIMIC_STEP.get(), 0.22f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return stage().revealed() ? ModSounds.MIMIC_REVEAL.get() : null; }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CREATURE_DEATH.get(); }


    // ------------------------------------------------------------------ persistence: never


    /** A Mimic is a moment, not a resident: it is never written into the world. */
    @Override public boolean shouldBeSaved() { return false; }
    /** Its own clock decides when it goes, not vanilla's distance rules. */
    @Override public boolean removeWhenFarAway(double distSqr) { return false; }
    @Override public boolean requiresCustomPersistence() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("bornAt", bornAt);
        if (victimId != null) tag.putUUID("victim", victimId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("bornAt")) bornAt = tag.getLong("bornAt");
        if (tag.hasUUID("victim")) victimId = tag.getUUID("victim");
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor l, net.minecraft.world.entity.MobSpawnType t) {
        return l.getDifficulty() != Difficulty.PEACEFUL;
    }
}
