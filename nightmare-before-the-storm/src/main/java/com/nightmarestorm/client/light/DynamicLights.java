package com.nightmarestorm.client.light;

import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.LightSources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Moving block light: lanterns and torches in anyone's hands, burning creatures, dropped light items and
 * Lumen bolts light the blocks and entities around them. The level's real light is untouched; when chunks
 * are meshed (and entities drawn) the brighter of the real and the dynamic block light is used, and only
 * the chunk sections a light actually moved through are re-meshed. Visual only: the server never sees it.
 */
public final class DynamicLights {
    private record Source(double x, double y, double z, int level) {}

    /** Read from chunk-meshing worker threads, so it's swapped whole, never mutated. */
    private static volatile Source[] active = new Source[0];
    private static Map<Integer, long[]> previous = new HashMap<>();
    private static int ticks;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { active = new Source[0]; previous = new HashMap<>(); return; }
        if (++ticks % ClientConfig.DYNAMIC_LIGHT_INTERVAL.get() != 0) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        List<Source> found = new ArrayList<>();
        Map<Integer, long[]> now = new HashMap<>();
        if (ClientConfig.DYNAMIC_LIGHTS.get()) {
            List<Entity> lit = new ArrayList<>();
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e.isRemoved() || e.isSpectator() || e.distanceToSqr(cam) > 64 * 64) continue;
                if (LightSources.entityLight(e) > 0) lit.add(e);
            }
            lit.sort(Comparator.comparingDouble(e -> e.distanceToSqr(cam)));
            int cap = switch (ClientConfig.QUALITY.get()) { case LOW -> 4; case MEDIUM -> 10; case HIGH -> 20; case ULTRA -> 40; };
            for (Entity e : lit.subList(0, Math.min(cap, lit.size()))) {
                int level = LightSources.entityLight(e);
                double y = e instanceof LivingEntity ? e.getY() + e.getBbHeight() * 0.7 : e.getY() + e.getBbHeight() * 0.5;
                found.add(new Source(e.getX(), y, e.getZ(), level));
                now.put(e.getId(), new long[]{BlockPos.containing(e.getX(), y, e.getZ()).asLong(), level});
            }
        }
        active = found.toArray(Source[]::new);
        // Re-mesh around every light that appeared, vanished, moved to another block or changed strength.
        for (var en : previous.entrySet()) {
            long[] n = now.get(en.getKey()), o = en.getValue();
            if (n == null || n[0] != o[0] || n[1] != o[1]) dirtyAround(mc, o);
        }
        for (var en : now.entrySet()) {
            long[] o = previous.get(en.getKey()), n = en.getValue();
            if (o == null || n[0] != o[0] || n[1] != o[1]) dirtyAround(mc, n);
        }
        previous = now;
    }

    private static void dirtyAround(Minecraft mc, long[] light) {
        BlockPos p = BlockPos.of(light[0]);
        int r = (int) light[1];
        for (int sx = (p.getX() - r) >> 4; sx <= (p.getX() + r) >> 4; sx++)
            for (int sy = (p.getY() - r) >> 4; sy <= (p.getY() + r) >> 4; sy++)
                for (int sz = (p.getZ() - r) >> 4; sz <= (p.getZ() + r) >> 4; sz++)
                    mc.levelRenderer.setSectionDirty(sx, sy, sz);
    }

    /** Dynamic block light at a block, 0 when nothing is near. Falls off one level per block, like real light. */
    public static int lightAt(BlockPos pos) {
        Source[] a = active;
        int best = 0;
        double cx = pos.getX() + 0.5, cy = pos.getY() + 0.5, cz = pos.getZ() + 0.5;
        for (Source s : a) {
            double dx = s.x - cx, dy = s.y - cy, dz = s.z - cz;
            int v = (int) Math.round(s.level - Math.sqrt(dx * dx + dy * dy + dz * dz));
            if (v > best) best = v;
        }
        return Math.min(15, best);
    }

    /** Raises the block-light half of a packed light value where a dynamic light is brighter. */
    public static int apply(int packed, BlockPos pos) {
        if (active.length == 0) return packed;
        int dyn = lightAt(pos);
        return dyn > LightTexture.block(packed) ? LightTexture.pack(dyn, LightTexture.sky(packed)) : packed;
    }

    private DynamicLights() {}
}
