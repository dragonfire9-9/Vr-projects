package com.nightmarestorm.ai;

import com.nightmarestorm.block.RitualCandleBlock;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.entity.creature.NightmareMonster;
import com.nightmarestorm.item.AncientLanternItem;
import com.nightmarestorm.item.CorruptedRelicItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * The creature state machine. Every Otherworld creature runs one of these from
 * {@code customServerAiStep}. It decides between dormancy, wandering, investigating noises,
 * observing and stalking the player, hunting, attacking, retreating from light, searching for a
 * lost target and vanishing. Creature-specific behaviour plugs in through the hooks on
 * {@link NightmareMonster}.
 * <p>
 * Performance: perception runs every 5 ticks (staggered by entity id), ward scans every 40.
 */
public final class HorrorBrain {
    private final NightmareMonster mob;
    private final BehaviorProfile p;
    private BrainState state = BrainState.WANDERING;
    private int stateTicks;
    private Player target;
    // memory
    private UUID rememberedPlayer;
    private long lastSeenTime = -100000;
    private Vec3 lastKnownPos;
    private BlockPos investigatePos;
    private BlockPos home;
    private int attackCooldown;
    private boolean wardedCache;
    private int watchedTicks;

    public HorrorBrain(NightmareMonster mob, BehaviorProfile profile) {
        this.mob = mob;
        this.p = profile;
    }

    public BrainState state() { return state; }

    private int flinchTicks;

    /** A sudden flash (lightning, a flare): creatures that fear light break off and back away for a while. */
    public void flinch(int ticks) {
        if (!p.fearsLight || mob.isChaser() || state == BrainState.VANISHING) return;
        flinchTicks = Math.max(flinchTicks, ticks);
        if (state != BrainState.RETREATING) setState(BrainState.RETREATING);
    }
    public Player target() { return target; }
    public BehaviorProfile profile() { return p; }

    public void setState(BrainState next) {
        if (next == state) return;
        BrainState prev = state;
        state = next;
        stateTicks = 0;
        mob.getNavigation().stop();
        mob.onBrainStateChanged(prev, next);
    }

    /** External nudge (e.g. a howl, a boss summon): go hunt this player now. */
    public void alertTo(Player player) {
        target = player;
        remember(player);
        setState(BrainState.HUNTING);
    }

    public void investigate(BlockPos pos) {
        if (state.alert()) return;
        investigatePos = pos;
        setState(BrainState.INVESTIGATING);
    }

    public void tick() {
        ServerLevel level = (ServerLevel) mob.level();
        if (home == null) home = mob.blockPosition();
        stateTicks++;
        if (attackCooldown > 0) attackCooldown--;
        if (flinchTicks > 0) flinchTicks--;
        boolean perceive = (mob.tickCount + mob.getId()) % 5 == 0;
        if ((mob.tickCount + mob.getId()) % 40 == 0) wardedCache = RitualCandleBlock.isWarded(level, mob.blockPosition());

        // Wards repel lesser creatures absolutely.
        if (wardedCache && state != BrainState.RETREATING && state != BrainState.VANISHING && !mob.ignoresWards() && !mob.isChaser()) {
            setState(BrainState.RETREATING);
        }
        if (target != null && (!target.isAlive() || target.isSpectator() || target.isCreative() || target.hasEffect(ModEffects.WARDED)
                || target.level() != level || ModAttachments.of(target).cinematicTicks > 0)) {
            target = null;
            if (state == BrainState.HUNTING || state == BrainState.ATTACKING || state == BrainState.STALKING) setState(BrainState.SEARCHING);
        }

        if (perceive && target == null && state != BrainState.VANISHING && state != BrainState.RETREATING) {
            Player seen = findVisiblePlayer(level);
            if (seen != null) onSpotted(seen);
            else if (state == BrainState.WANDERING || state == BrainState.DORMANT || state == BrainState.SEARCHING) {
                NoiseEvents.loudestNear(level, mob.blockPosition(), (float) p.hearing).ifPresent(n -> investigate(n.pos()));
            }
        }
        if (perceive && target != null && canSee(target)) {
            lastSeenTime = level.getGameTime();
            lastKnownPos = target.position();
        }

        switch (state) {
            case DORMANT -> tickDormant();
            case WANDERING -> tickWandering();
            case OBSERVING -> tickObserving();
            case INVESTIGATING -> tickInvestigating();
            case STALKING -> tickStalking();
            case HUNTING -> tickHunting(level);
            case ATTACKING -> tickAttacking();
            case RETREATING -> tickRetreating();
            case SEARCHING -> tickSearching();
            case VANISHING -> {
                if (stateTicks == 1) mob.beginVanish(target);
                if (stateTicks > mob.vanishDuration()) {
                    mob.finishVanish(target);
                    setState(target != null ? BrainState.STALKING : BrainState.DORMANT);
                }
            }
        }
    }

    // ---------------------------------------------------------------- perception

    private Player findVisiblePlayer(ServerLevel level) {
        Player best = null;
        double bestD = Double.MAX_VALUE;
        for (Player pl : level.players()) {
            if (pl.isSpectator() || pl.isCreative() || pl.hasEffect(ModEffects.WARDED) || ModAttachments.of(pl).cinematicTicks > 0) continue;
            double d = pl.distanceToSqr(mob);
            if (d < bestD && canSee(pl)) { best = pl; bestD = d; }
        }
        return best;
    }

    /** Effective sight: darkness and sneaking hide you; a lantern or the Signet gives you away. */
    public double detectionRange(Player pl) {
        double range = p.sightRange;
        boolean lantern = AncientLanternItem.isCarrying(pl) || com.nightmarestorm.core.LightSources.handLight(pl) >= 10;
        int light = pl.level().getBrightness(LightLayer.BLOCK, pl.blockPosition());
        if (!lantern && light < 5) range *= 0.6;
        if (pl.isShiftKeyDown()) range *= 0.55;
        if (lantern) range *= 1.25;
        if (CorruptedRelicItem.active(pl)) range *= 2;
        if (pl.hasEffect(ModEffects.HEXED)) range *= 1.3;
        return range;
    }

    public boolean canSee(Player pl) {
        double range = detectionRange(pl);
        double d2 = pl.distanceToSqr(mob);
        if (d2 > range * range) return false;
        if (d2 > 9) {
            Vec3 look = mob.getViewVector(1f);
            Vec3 to = pl.getEyePosition().subtract(mob.getEyePosition()).normalize();
            double angle = Math.toDegrees(Math.acos(Mth.clamp(look.dot(to), -1, 1)));
            if (angle > p.fovDegrees / 2 && !(rememberedPlayer != null && rememberedPlayer.equals(pl.getUUID()))) return false;
        }
        return mob.hasLineOfSight(pl);
    }

    /** True if {@code pl} is looking roughly at this creature. */
    public boolean isWatchedBy(Player pl) {
        Vec3 look = pl.getViewVector(1f).normalize();
        Vec3 to = mob.getEyePosition().subtract(pl.getEyePosition());
        double dist = to.length();
        if (dist > 48) return false;
        double dot = look.dot(to.normalize());
        return dot > 1 - Math.min(0.12, 2.0 / (dist + 1)) * 0.9 && pl.hasLineOfSight(mob);
    }

    private void remember(Player pl) {
        rememberedPlayer = pl.getUUID();
        lastSeenTime = pl.level().getGameTime();
        lastKnownPos = pl.position();
    }

    private boolean recentlyMet(Player pl) {
        return pl.getUUID().equals(rememberedPlayer) && pl.level().getGameTime() - lastSeenTime < p.memoryTicks;
    }

    private void onSpotted(Player pl) {
        target = pl;
        boolean met = recentlyMet(pl);
        remember(pl);
        mob.onSpotted(pl);
        if (met && p.aggression > 0.4f) setState(BrainState.HUNTING);
        else setState(BrainState.OBSERVING);
    }

    private boolean threatenedByLight() {
        if (!p.fearsLight || mob.isChaser()) return false;
        if (mob.level().getBrightness(LightLayer.BLOCK, mob.blockPosition()) >= 12) return true;
        if (flinchTicks > 0) return true;
        for (Player pl : mob.level().players()) {
            if (pl.isSpectator()) continue;
            double r = AncientLanternItem.isRaised(pl) ? 9 : com.nightmarestorm.core.LightSources.fearRadius(com.nightmarestorm.core.LightSources.handLight(pl));
            if (r > 0 && pl.distanceToSqr(mob) < r * r) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- states

    private void tickDormant() {
        if (stateTicks > 200 + mob.getRandom().nextInt(400)) setState(BrainState.WANDERING);
    }

    private void tickWandering() {
        if (mob.getNavigation().isDone() && mob.getRandom().nextInt(60) == 0) {
            Vec3 dest = randomNear(10, 5);
            if (dest != null && home != null && dest.distanceToSqr(Vec3.atCenterOf(home)) > (double) p.territory * p.territory) dest = Vec3.atCenterOf(home);
            if (dest != null) mob.getNavigation().moveTo(dest.x, dest.y, dest.z, p.walkSpeed);
        }
        if (p.canBeDormant && stateTicks > 600 && mob.getRandom().nextInt(200) == 0) setState(BrainState.DORMANT);
    }

    private void tickObserving() {
        if (target == null) { setState(BrainState.SEARCHING); return; }
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(target, 10f, 10f);
        if (p.vanishWhenWatched && isWatchedBy(target)) {
            if (++watchedTicks > 25) { watchedTicks = 0; setState(BrainState.VANISHING); return; }
        }
        if (threatenedByLight()) { setState(BrainState.RETREATING); return; }
        if (stateTicks > p.observeTicks) {
            float roll = mob.getRandom().nextFloat();
            float boost = target.getHealth() < target.getMaxHealth() * 0.4f ? 0.25f : 0;
            setState(roll < p.aggression + boost ? BrainState.HUNTING : BrainState.STALKING);
        }
    }

    private void tickInvestigating() {
        if (investigatePos == null) { setState(BrainState.WANDERING); return; }
        if (stateTicks == 1 || mob.getNavigation().isDone() && stateTicks % 20 == 0) {
            mob.getNavigation().moveTo(investigatePos.getX() + 0.5, investigatePos.getY(), investigatePos.getZ() + 0.5, p.walkSpeed * 1.1);
        }
        if (mob.blockPosition().closerThan(investigatePos, 2.5) || stateTicks > 300) {
            investigatePos = null;
            setState(BrainState.SEARCHING);
        }
    }

    private void tickStalking() {
        if (target == null) { setState(BrainState.SEARCHING); return; }
        if (threatenedByLight()) { setState(BrainState.RETREATING); return; }
        double d = mob.distanceTo(target);
        boolean watched = isWatchedBy(target);
        mob.getLookControl().setLookAt(target, 30f, 30f);
        if (p.vanishWhenWatched && watched) {
            if (++watchedTicks > 30) { watchedTicks = 0; setState(BrainState.VANISHING); return; }
            mob.getNavigation().stop(); // freeze when looked at
        } else if (watched && mob.freezesWhenWatched()) {
            mob.getNavigation().stop();
        } else if (d > p.stalkDistance + 4 || mob.getNavigation().isDone() && d > p.stalkDistance) {
            Vec3 behind = target.position().subtract(target.getLookAngle().scale(p.stalkDistance));
            mob.getNavigation().moveTo(behind.x, behind.y, behind.z, p.stalkSpeed);
        } else if (d < p.stalkDistance - 4) {
            Vec3 away = mob.position().add(mob.position().subtract(target.position()).normalize().scale(4));
            mob.getNavigation().moveTo(away.x, away.y, away.z, p.stalkSpeed);
        }
        if (!watched) watchedTicks = Math.max(0, watchedTicks - 1);
        if (stateTicks % 100 == 0) mob.onStalkPulse(target);
        boolean opportunity = target.getHealth() < target.getMaxHealth() * 0.35f || mob.level().getGameTime() % 400 == 0;
        if (stateTicks > p.stalkTicks || (opportunity && mob.getRandom().nextFloat() < p.aggression)) setState(BrainState.HUNTING);
    }

    private void tickHunting(ServerLevel level) {
        if (target == null) { setState(BrainState.SEARCHING); return; }
        if (threatenedByLight()) { setState(BrainState.RETREATING); return; }
        if (level.getGameTime() - lastSeenTime > 100) {
            setState(BrainState.SEARCHING);
            return;
        }
        mob.getLookControl().setLookAt(target, 30f, 30f);
        double reach = p.attackReach + target.getBbWidth() / 2;
        if (mob.distanceToSqr(target) <= reach * reach && attackCooldown <= 0 && mob.hasLineOfSight(target)) {
            if (mob.startAttack(target)) {
                attackCooldown = p.attackCooldown;
                setState(BrainState.ATTACKING);
                return;
            }
        }
        if (stateTicks % 8 == 0 || mob.getNavigation().isDone()) mob.getNavigation().moveTo(target, p.huntSpeed);
        mob.huntTick(target);
    }

    private void tickAttacking() {
        if (target != null) mob.getLookControl().setLookAt(target, 30f, 30f);
        mob.getNavigation().stop();
        if (mob.attackTick(target, stateTicks)) setState(target != null ? BrainState.HUNTING : BrainState.SEARCHING);
    }

    private void tickRetreating() {
        Player from = target != null ? target : mob.level().getNearestPlayer(mob, 16);
        if (stateTicks == 1 || mob.getNavigation().isDone()) {
            Vec3 dest = from != null ? DefaultRandomPos.getPosAway(mob, 16, 7, from.position()) : randomNear(12, 4);
            if (dest != null) mob.getNavigation().moveTo(dest.x, dest.y, dest.z, p.huntSpeed * 1.1);
        }
        if (stateTicks > 80 && !wardedCache && !threatenedByLight()) setState(target != null ? BrainState.STALKING : BrainState.WANDERING);
        if (stateTicks > 400) setState(BrainState.WANDERING);
    }

    private void tickSearching() {
        if (stateTicks == 1 && lastKnownPos != null) mob.getNavigation().moveTo(lastKnownPos.x, lastKnownPos.y, lastKnownPos.z, p.walkSpeed * 1.1);
        if (mob.getNavigation().isDone() && stateTicks % 40 == 0) {
            mob.getLookControl().setLookAt(mob.getX() + mob.getRandom().nextGaussian() * 6, mob.getEyeY(), mob.getZ() + mob.getRandom().nextGaussian() * 6);
            Vec3 dest = randomNear(6, 3);
            if (dest != null && mob.getRandom().nextBoolean()) mob.getNavigation().moveTo(dest.x, dest.y, dest.z, p.walkSpeed);
        }
        if (stateTicks > 240) setState(BrainState.WANDERING);
    }

    private Vec3 randomNear(int h, int v) {
        return p.flies ? DefaultRandomPos.getPos(mob, h, v) : LandRandomPos.getPos(mob, h, v);
    }

    public Optional<Vec3> lastKnown() { return Optional.ofNullable(lastKnownPos); }
}
