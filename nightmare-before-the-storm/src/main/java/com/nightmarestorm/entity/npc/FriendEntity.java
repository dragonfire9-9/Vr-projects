package com.nightmarestorm.entity.npc;

import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.AnimatedEntity;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.story.CampaignData;
import com.nightmarestorm.story.Chapter;
import com.nightmarestorm.story.Friend;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Mara, Theo or Iris. They follow the player, react to danger, talk when spoken to, and can be
 * scripted by the campaign (walk somewhere, perform a gesture, fade away when taken).
 * They are story characters: they cannot be killed by ordinary means.
 */
public class FriendEntity extends PathfinderMob implements AnimatedEntity {
    public static final String[] ACTIONS = {"", "wave", "point", "flinch", "kneel", "reach", "look_back", "cower", "embrace"};
    public static final int WAVE = 1, POINT = 2, FLINCH = 3, KNEEL = 4, REACH = 5, LOOK_BACK = 6, COWER = 7, EMBRACE = 8;
    private static final EntityDataAccessor<Integer> DATA_FRIEND = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FADE = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.INT);

    private int seq;
    private BlockPos scriptTarget;
    private boolean waitHere;
    private int talkIndex;
    private int talkCooldown;
    private int fadeTicks = -1;
    private int fadeTotal = 1;
    private int idleChatter = 400;

    public FriendEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FRIEND, 0);
        b.define(DATA_ACTION, 0);
        b.define(DATA_FADE, 0);
    }

    public Friend friend() { return Friend.values()[Math.floorMod(entityData.get(DATA_FRIEND), 3)]; }
    public void setFriend(Friend f) {
        entityData.set(DATA_FRIEND, f.ordinal());
        setCustomName(Component.translatable("friend.nightmarestorm." + f.id));
        setCustomNameVisible(false);
    }
    @Override public int actionData() { return entityData.get(DATA_ACTION); }
    /** 0..20, how far this friend has faded out (taken). */
    public int fade() { return entityData.get(DATA_FADE); }

    public void playAction(int a) { seq = (seq + 1) & 0xFFFFFF; entityData.set(DATA_ACTION, (seq << 8) | a); }

    public void walkTo(BlockPos pos) { scriptTarget = pos; waitHere = false; }
    public void stay(boolean stay) { waitHere = stay; if (stay) getNavigation().stop(); }

    /** Begins the "taken" fade: the friend dims to nothing over {@code ticks}. */
    public void beginTaken(int ticks) {
        fadeTicks = Math.max(1, ticks);
        fadeTotal = fadeTicks;
        getNavigation().stop();
        waitHere = true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        if (talkCooldown > 0) talkCooldown--;
        if (tickCount % 40 == 0 && fadeTicks < 0) {
            CampaignData data = CampaignData.get(sl);
            java.util.UUID registered = data.friendEntity[friend().ordinal()];
            if (!data.alive(friend()) || (registered != null && !registered.equals(getUUID()))) { discard(); return; }
        }

        if (fadeTicks >= 0) {
            fadeTicks--;
            entityData.set(DATA_FADE, Math.min(20, 20 - 20 * Math.max(0, fadeTicks) / fadeTotal));
            if (tickCount % 2 == 0) sl.sendParticles(ModParticles.SPIRIT_DUST.get(), getX(), getY() + 1, getZ(), 3, 0.3, 0.6, 0.3, 0.02);
            if (fadeTicks <= 0) {
                sl.sendParticles(ModParticles.GHOST_TRAIL.get(), getX(), getY() + 1, getZ(), 40, 0.3, 0.8, 0.3, 0.05);
                discard();
            }
            return;
        }

        if (scriptTarget != null) {
            if (blockPosition().distSqr(scriptTarget) < 3) { scriptTarget = null; getNavigation().stop(); }
            else if (tickCount % 10 == 0) getNavigation().moveTo(scriptTarget.getX() + 0.5, scriptTarget.getY(), scriptTarget.getZ() + 0.5, 1.0);
            return;
        }
        if (waitHere) return;

        Player p = level().getNearestPlayer(this, 64);
        if (p == null || p.isSpectator()) return;
        double d = distanceTo(p);
        if (d > 28 && p.onGround()) {
            // Catch up — they would never leave you alone out here.
            Vec3 behind = p.position().subtract(p.getLookAngle().multiply(2.5, 0, 2.5));
            teleportTo(behind.x, p.getY(), behind.z);
        } else if (d > 4.5) {
            if (tickCount % 10 == 0) getNavigation().moveTo(p, d > 10 ? 1.25 : 1.0);
        } else getNavigation().stop();

        // Nervous behaviour near hostile things.
        if (tickCount % 20 == 0) {
            var threat = level().getNearestEntity(net.minecraft.world.entity.monster.Monster.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), this, getX(), getY(), getZ(), getBoundingBox().inflate(10));
            if (threat != null && random.nextInt(4) == 0) {
                playAction(random.nextBoolean() ? POINT : COWER);
                getLookControl().setLookAt(threat);
            }
        }
        if (--idleChatter <= 0) {
            idleChatter = 20 * (40 + random.nextInt(60));
            if (p instanceof ServerPlayer sp && d < 12) speak(sp, "idle." + random.nextInt(4));
        }
    }

    /** Sends a line from this friend to a player: {@code friend.nightmarestorm.<id>.<suffix>}. */
    public void speak(ServerPlayer sp, String suffix) {
        ModNetwork.say(sp, friend().id, "friend.nightmarestorm." + friend().id + "." + suffix, 80);
        level().playSound(null, blockPosition(), voice(), SoundSource.NEUTRAL, 0.6f, 0.95f + random.nextFloat() * 0.1f);
    }

    private net.minecraft.sounds.SoundEvent voice() {
        return switch (friend()) {
            case MARA -> ModSounds.VOICE_MARA.get();
            case THEO -> ModSounds.VOICE_THEO.get();
            case IRIS -> ModSounds.VOICE_IRIS.get();
        };
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp && talkCooldown <= 0) {
            talkCooldown = 30;
            Chapter c = CampaignData.get(sp.serverLevel()).chapter;
            speak(sp, "talk." + chapterGroup(c) + "." + (talkIndex++ % 3));
            getLookControl().setLookAt(player);
            if (random.nextInt(3) == 0) playAction(WAVE);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Dialogue banks are grouped by act. */
    public static String chapterGroup(Chapter c) {
        return switch (c) {
            case NOT_STARTED, PROLOGUE, RIFT_OPENED -> "manor";
            case FOREST, WIDOW_FIGHT -> "forest";
            case DROWNED, KING_FIGHT -> "drowned";
            default -> "storm";
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!level().isClientSide && amount > 0 && hurtTime == 0) {
            playAction(FLINCH);
            hurtTime = 10;
        }
        return false;
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean isPushable() { return fadeTicks < 0; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("friend", entityData.get(DATA_FRIEND));
        tag.putBoolean("wait", waitHere);
        tag.putInt("talk", talkIndex);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_FRIEND, tag.getInt("friend"));
        waitHere = tag.getBoolean("wait");
        talkIndex = tag.getInt("talk");
    }
}
