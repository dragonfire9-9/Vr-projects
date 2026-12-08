package com.nightmarestorm.entity.boss;

import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.entity.AnimatedEntity;
import com.nightmarestorm.entity.Supernatural;
import com.nightmarestorm.injury.InjuryInflictor;
import com.nightmarestorm.injury.InjuryProfile;
import com.nightmarestorm.network.BossInfoPayload;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.story.StoryEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Shared machinery for the three bosses: styled boss bar, phases with invulnerable transitions,
 * wards (damage gates that the player must solve), an arena leash, player-count health scaling
 * and the story hook on death. Each boss implements {@link #tickBoss()} as its encounter script.
 */
public abstract class NightmareBoss extends Monster implements Supernatural, InjuryInflictor, AnimatedEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(NightmareBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(NightmareBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHIELD = SynchedEntityData.defineId(NightmareBoss.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(NightmareBoss.class, EntityDataSerializers.INT);

    protected final ServerBossEvent bossBar;
    protected BlockPos arenaCenter;
    protected int arenaRadius = 24;
    protected int transitionTicks;
    protected int bossTicks;
    protected int emptyArenaTicks;
    protected InjuryProfile currentInjury = InjuryProfile.NONE;
    private int actionSeq;
    private boolean scaled;
    private int lastSentPhase = -1;
    private boolean lastSentShield;
    private boolean finalBlowAllowed = true;

    protected NightmareBoss(EntityType<? extends Monster> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        bossBar = new ServerBossEvent(Component.translatable("entity.nightmarestorm." + bossId()).withStyle(ChatFormatting.BOLD), color, BossEvent.BossBarOverlay.NOTCHED_10);
        bossBar.setDarkenScreen(true);
        bossBar.setCreateWorldFog(true);
        setPersistenceRequired();
        xpReward = 300;
    }

    /** Short id used for translation keys and the client boss-bar style. */
    protected abstract String bossId();

    /** 0 = Widow, 1 = Hollow King, 2 = Stormbringer. */
    public abstract int bossIndex();

    /** Health fractions at which phases begin (descending), e.g. {0.6, 0.25}. */
    protected abstract float[] phaseThresholds();

    protected abstract void tickBoss();

    protected void onPhaseChange(int newPhase) {}

    /** While warded the boss takes only a sliver of damage — the player must solve its mechanic. */
    protected boolean isWarded() { return false; }

    protected float wardedDamageFactor() { return 0.08f; }

    protected void onWardedHit(Player attacker) {}

    // ---------------------------------------------------------------- data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_PHASE, 0);
        b.define(DATA_ACTION, 0);
        b.define(DATA_SHIELD, false);
        b.define(DATA_FORM, 0);
    }

    public int phase() { return entityData.get(DATA_PHASE); }
    public boolean shielded() { return entityData.get(DATA_SHIELD); }
    public int form() { return entityData.get(DATA_FORM); }
    protected void setForm(int f) { entityData.set(DATA_FORM, f); }
    @Override public int actionData() { return entityData.get(DATA_ACTION); }

    public void playAction(int action) {
        actionSeq = (actionSeq + 1) & 0xFFFFFF;
        entityData.set(DATA_ACTION, (actionSeq << 8) | (action & 0xFF));
    }

    /** True only for bosses the campaign spawned; bosses from eggs or commands never move the story. */
    private boolean campaignBoss;

    public boolean isCampaignBoss() { return campaignBoss; }
    public void markCampaignBoss() { campaignBoss = true; }

    public void setArena(BlockPos center, int radius) {
        arenaCenter = center;
        arenaRadius = radius;
    }

    public BlockPos arenaCenter() { return arenaCenter != null ? arenaCenter : blockPosition(); }

    protected void setFinalBlowAllowed(boolean allowed) { finalBlowAllowed = allowed; }

    // ---------------------------------------------------------------- ticking

    @Override
    protected void registerGoals() {}

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        bossTicks++;
        if (!scaled) scaleHealth(level);
        updateBossBar(level);
        // Phase changes.
        float frac = getHealth() / getMaxHealth();
        float[] th = phaseThresholds();
        int target = 0;
        for (float t : th) if (frac <= t) target++;
        if (target > phase()) {
            entityData.set(DATA_PHASE, target);
            transitionTicks = 50;
            onPhaseChange(target);
        }
        // Wards.
        entityData.set(DATA_SHIELD, isWarded());
        // Arena leash and empty-arena reset.
        if (arenaCenter != null) {
            if (distanceToSqr(Vec3.atCenterOf(arenaCenter)) > (arenaRadius + 6.0) * (arenaRadius + 6.0)) {
                teleportTo(arenaCenter.getX() + 0.5, arenaCenter.getY(), arenaCenter.getZ() + 0.5);
            }
            if (playersInArena().isEmpty()) {
                if (++emptyArenaTicks > 20 * 40) {
                    StoryEvents.onBossAbandoned(this);
                    discard();
                    return;
                }
            } else emptyArenaTicks = 0;
        }
        if (transitionTicks > 0) {
            transitionTicks--;
            getNavigation().stop();
            return;
        }
        tickBoss();
        syncStyle(level);
    }

    private void scaleHealth(ServerLevel level) {
        scaled = true;
        double mult = ServerConfig.BOSS_HEALTH.get();
        int players = Math.max(1, playersInArena().size());
        if (ServerConfig.SCALE_BOSSES_WITH_PLAYERS.get()) mult *= 1 + 0.4 * (players - 1);
        if (mult != 1.0) {
            var inst = getAttribute(Attributes.MAX_HEALTH);
            if (inst != null) {
                inst.addOrUpdateTransientModifier(new AttributeModifier(com.nightmarestorm.NightmareStorm.id("boss_scaling"), mult - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                setHealth(getMaxHealth());
            }
        }
    }

    private void updateBossBar(ServerLevel level) {
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 != 0) return;
        // Players who died (a new object replaced them) or left this dimension are dropped from the bar,
        // so they are added afresh — with a fresh client-side bar — when they come back.
        for (ServerPlayer p : java.util.List.copyOf(bossBar.getPlayers())) {
            if (p.isRemoved() || p.level() != level) bossBar.removePlayer(p);
        }
        double r = arenaRadius + 24;
        for (ServerPlayer p : level.players()) {
            boolean near = p.distanceToSqr(Vec3.atCenterOf(arenaCenter())) < r * r;
            if (near && !bossBar.getPlayers().contains(p)) {
                bossBar.addPlayer(p);
                ModNetwork.send(p, new BossInfoPayload(bossBar.getId(), bossIndex(), phase(), shielded()));
            } else if (!near && bossBar.getPlayers().contains(p)) bossBar.removePlayer(p);
        }
    }

    private void syncStyle(ServerLevel level) {
        if (phase() != lastSentPhase || shielded() != lastSentShield) {
            lastSentPhase = phase();
            lastSentShield = shielded();
            for (ServerPlayer p : bossBar.getPlayers()) ModNetwork.send(p, new BossInfoPayload(bossBar.getId(), bossIndex(), phase(), shielded()));
        }
    }

    public List<Player> playersInArena() {
        BlockPos c = arenaCenter();
        AABB box = new AABB(c).inflate(arenaRadius + 2, 24, arenaRadius + 2);
        return level().getEntitiesOfClass(Player.class, box, p -> p.isAlive() && !p.isSpectator());
    }

    protected Player nearestTarget() {
        Player best = null;
        double bd = Double.MAX_VALUE;
        for (Player p : playersInArena()) {
            if (p.isCreative()) continue;
            double d = p.distanceToSqr(this);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    // ---------------------------------------------------------------- combat helpers

    /** Damages every player in a radius around {@code at}, applying {@code injury}. */
    protected int areaHit(Vec3 at, double radius, float damage, InjuryProfile injury) {
        currentInjury = injury;
        int hit = 0;
        for (Player p : level().getEntitiesOfClass(Player.class, new AABB(at, at).inflate(radius))) {
            if (p.position().distanceTo(at) <= radius && p.hurt(damageSources().mobAttack(this), scaleDamage(damage))) hit++;
        }
        return hit;
    }

    /** Melee in a frontal arc. */
    protected boolean arcHit(Player target, double reach, double arc, float damage, InjuryProfile injury) {
        if (target == null) return false;
        Vec3 to = target.position().subtract(position());
        double angle = Math.toDegrees(Math.atan2(-to.x, to.z)) - getYRot();
        angle = ((angle % 360) + 540) % 360 - 180;
        if (to.horizontalDistance() > reach + target.getBbWidth() || Math.abs(angle) > arc / 2) return false;
        currentInjury = injury;
        return target.hurt(damageSources().mobAttack(this), scaleDamage(damage));
    }

    /** Finds blocks matching {@code test} around the arena (used for candelabra, braziers, spires). */
    protected List<BlockPos> scanArena(java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> test, int dy) {
        List<BlockPos> out = new java.util.ArrayList<>();
        BlockPos c = arenaCenter();
        int r = arenaRadius + 2;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -dy, -r), c.offset(r, dy, r))) {
            if (test.test(level().getBlockState(p))) out.add(p.immutable());
        }
        return out;
    }

    protected void faceTarget(Player target) {
        if (target == null) return;
        getLookControl().setLookAt(target, 30f, 30f);
        Vec3 d = target.position().subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    protected void say(String key, int duration) {
        for (Player p : playersInArena()) if (p instanceof ServerPlayer sp) ModNetwork.say(sp, bossId(), key, duration);
    }

    protected void fxAll(int effect, float intensity, int duration) {
        for (Player p : playersInArena()) if (p instanceof ServerPlayer sp) ModNetwork.fx(sp, effect, intensity, duration);
    }

    protected float scaleDamage(float d) { return (float) (d * ServerConfig.CREATURE_DAMAGE.get()); }

    protected void ring(ParticleOptions particle, Vec3 c, double radius, int count) {
        ServerLevel sl = (ServerLevel) level();
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            sl.sendParticles(particle, c.x + Math.cos(a) * radius, c.y + 0.1, c.z + Math.sin(a) * radius, 1, 0, 0.02, 0, 0);
        }
    }

    @Override
    public InjuryProfile injuryFor(LivingEntity victim, float damage) { return currentInjury; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (transitionTicks > 0) return false;
        if (!finalBlowAllowed) return false;
        if (isWarded()) {
            amount *= wardedDamageFactor();
            if (source.getEntity() instanceof Player p) onWardedHit(p);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            bossBar.removeAllPlayers();
            StoryEvents.onBossDefeated(this);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bossBar.removeAllPlayers();
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canChangeDimensions(Level from, Level to) { return false; }
    @Override protected boolean canRide(net.minecraft.world.entity.Entity e) { return false; }
    @Override public boolean causeFallDamage(float a, float b, DamageSource s) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (arenaCenter != null) tag.putLong("arena", arenaCenter.asLong());
        tag.putInt("arenaRadius", arenaRadius);
        tag.putBoolean("campaignBoss", campaignBoss);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("arena")) arenaCenter = BlockPos.of(tag.getLong("arena"));
        if (tag.contains("arenaRadius")) arenaRadius = tag.getInt("arenaRadius");
        campaignBoss = tag.getBoolean("campaignBoss");
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }
}
