package dev.zenith.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.Comparator;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;

public final class Targeting {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public static LivingEntity nearest(double range, boolean players, boolean mobs) {
        if (mc.player == null || mc.world == null) return null;
        Predicate<Entity> filter = e -> {
            if (!(e instanceof LivingEntity le)) return false;
            if (le == mc.player) return false;
            if (!le.isAlive()) return false;
            if (le.isInvisible()) return false;
            if (le.isSpectator()) return false;
            if (le instanceof PlayerEntity && !players) return false;
            if (le instanceof MobEntity && !mobs) return false;
            return mc.player.distanceTo(le) <= range;
        };
        return StreamSupport.stream(mc.world.getEntities().spliterator(), false)
                .filter(filter)
                .map(e -> (LivingEntity) e)
                .min(Comparator.comparingDouble(mc.player::distanceTo))
                .orElse(null);
    }

    private Targeting() {}
}
