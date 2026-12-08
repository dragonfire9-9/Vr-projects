package com.nightmarestorm.ai;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;

/**
 * Short-lived "noises" that creatures can hear: creaking floors, sprinting, combat, gunfire.
 * Kept per dimension in a small ring; creatures query the loudest recent noise in range.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class NoiseEvents {
    public record Noise(BlockPos pos, int radius, long time, UUID source) {}

    private static final Map<ResourceKey<Level>, Deque<Noise>> NOISES = new HashMap<>();
    private static final int LIFETIME = 120, MAX = 64;

    public static void emit(Level level, BlockPos pos, int radius, Entity source) {
        if (level.isClientSide) return;
        Deque<Noise> q = NOISES.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
        q.addLast(new Noise(pos.immutable(), radius, level.getGameTime(), source == null ? null : source.getUUID()));
        while (q.size() > MAX) q.pollFirst();
    }

    /** Most recent audible noise for a listener at {@code at} with the given hearing multiplier. */
    public static Optional<Noise> loudestNear(Level level, BlockPos at, float hearing) {
        Deque<Noise> q = NOISES.get(level.dimension());
        if (q == null) return Optional.empty();
        long now = level.getGameTime();
        Noise best = null;
        double bestScore = 0;
        for (Iterator<Noise> it = q.descendingIterator(); it.hasNext(); ) {
            Noise n = it.next();
            if (now - n.time > LIFETIME) break;
            double d = Math.sqrt(n.pos.distSqr(at));
            double r = n.radius * hearing;
            if (d > r) continue;
            double score = (1 - d / r) * (1 - (now - n.time) / (double) LIFETIME);
            if (score > bestScore) { bestScore = score; best = n; }
        }
        return Optional.ofNullable(best);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || p.tickCount % 20 != 0) return;
        if (p.isSprinting()) emit(p.level(), p.blockPosition(), 12, p);
        else if (!p.isShiftKeyDown() && p.getDeltaMovement().horizontalDistanceSqr() > 0.004) emit(p.level(), p.blockPosition(), 5, p);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post e) {
        emit(e.getEntity().level(), e.getEntity().blockPosition(), 16, e.getSource().getEntity());
    }

    private NoiseEvents() {}
}
