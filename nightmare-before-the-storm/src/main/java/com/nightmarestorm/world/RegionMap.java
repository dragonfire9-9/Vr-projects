package com.nightmarestorm.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The Otherworld's fixed geography. The Otherworld is *the same place* for every visitor — the
 * campaign depends on it — so terrain and regions come from fixed-seed noise, not the world seed.
 *
 * <pre>
 *   Arrival (0,0) ── Forgotten Forest ── Drowned Village (560,0) ── Hollow Cathedral (1000,0)
 *        Mirror Manor (0,-150)                       Crimson Expanse ── Observatory (1420,180) ── Eye of the Storm (2000,0)
 * </pre>
 */
public final class RegionMap {
    public static final int SEA_LEVEL = 62;
    public static final BlockPos ARRIVAL = new BlockPos(0, 0, 0);
    public static final BlockPos MIRROR_MANOR = new BlockPos(0, 0, -150);
    public static final BlockPos DROWNED_VILLAGE = new BlockPos(560, 0, 0);
    public static final BlockPos CATHEDRAL = new BlockPos(1000, 0, 0);
    public static final BlockPos OBSERVATORY = new BlockPos(1420, 0, 180);
    public static final BlockPos EYE = new BlockPos(2000, 0, 0);
    public static final int EYE_RADIUS = 280;
    /** Inside this distance of the Eye without the Storm Sigil, the storm wall repels players. */
    public static final int STORM_WALL = 300;

    /** Landmarks with flattened platforms: x, z, radius, platform height. */
    private static final int[][] FLATS = {
            {0, 0, 28, 70},            // arrival clearing
            {0, -150, 64, 72},         // Mirror Manor grounds
            {560, 0, 90, 60},          // Drowned Village (just under sea level: flooded streets)
            {1000, 0, 110, 84},        // Hollow Cathedral plateau
            {1420, 180, 40, 92},       // Observatory hill
            {2000, 0, 120, 96},        // Eye of the Storm arena
    };

    private static final SimplexNoise WARP = new SimplexNoise(RandomSource.create(0x5707A9L));
    private static final SimplexNoise HILLS = new SimplexNoise(RandomSource.create(0xA5E6EL));
    private static final SimplexNoise RIDGE = new SimplexNoise(RandomSource.create(0xC41850L));
    private static final SimplexNoise DETAIL = new SimplexNoise(RandomSource.create(0xD37A11L));

    private static final ThreadLocal<long[]> CACHE_KEY = ThreadLocal.withInitial(() -> new long[]{Long.MIN_VALUE});
    private static final ThreadLocal<double[]> CACHE_VAL = ThreadLocal.withInitial(() -> new double[1]);

    /** Distance along the journey, warped so borders meander. */
    public static double journey(double x, double z) {
        return x + WARP.getValue(x / 260.0, z / 260.0) * 70.0 + WARP.getValue(z / 90.0, x / 90.0) * 12.0;
    }

    private static double dist(double x, double z, BlockPos p) {
        double dx = x - p.getX(), dz = z - p.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static double cathedralWeight(double x, double z) {
        return 1.0 - smooth(170, 250, dist(x, z, CATHEDRAL) + WARP.getValue(x / 80.0, z / 80.0) * 20);
    }

    public static double eyeWeight(double x, double z) {
        return 1.0 - smooth(EYE_RADIUS - 50, EYE_RADIUS + 20, dist(x, z, EYE) + WARP.getValue(x / 70.0, z / 70.0) * 18);
    }

    public static Region regionAt(double x, double z) {
        if (eyeWeight(x, z) > 0.5) return Region.EYE;
        if (cathedralWeight(x, z) > 0.5) return Region.CATHEDRAL;
        double j = journey(x, z);
        if (j < 330) return Region.FOREST;
        if (j < 820) return Region.DROWNED;
        return Region.CRIMSON;
    }

    /** Surface height of the Otherworld at a column. Cached per thread for density evaluation. */
    public static double heightAt(int x, int z) {
        long key = ((long) x << 32) ^ (z & 0xffffffffL);
        long[] k = CACHE_KEY.get();
        double[] v = CACHE_VAL.get();
        if (k[0] == key) return v[0];
        double h = computeHeight(x, z);
        k[0] = key;
        v[0] = h;
        return h;
    }

    private static double computeHeight(double x, double z) {
        double j = journey(x, z);
        double wDrowned = smooth(290, 370, j) * (1 - smooth(780, 880, j));
        double wCrimson = smooth(780, 880, j);
        double wForest = 1 - smooth(290, 370, j);
        double base = wForest * 71 + wDrowned * 58 + wCrimson * 77;
        double hills = HILLS.getValue(x / 140.0, z / 140.0) * 0.7 + HILLS.getValue(x / 47.0, z / 47.0) * 0.3;
        double amp = wForest * 9 + wDrowned * 7 + wCrimson * 15;
        double h = base + hills * amp;
        if (wCrimson > 0) {
            double ridge = 1 - Math.abs(RIDGE.getValue(x / 95.0, z / 95.0));
            h += wCrimson * Math.pow(ridge, 3) * 26;
        }
        double wc = cathedralWeight(x, z);
        h = Mth.lerp(wc, h, 84 + hills * 3);
        double we = eyeWeight(x, z);
        // The Eye sits on a raised plateau ringed by a moat-like crater.
        double eyeDist = dist(x, z, EYE);
        double crater = smooth(EYE_RADIUS - 110, EYE_RADIUS - 60, eyeDist) * -18;
        h = Mth.lerp(we, h, 96 + crater);
        for (int[] f : FLATS) {
            double d = Math.sqrt((x - f[0]) * (x - f[0]) + (z - f[1]) * (z - f[1]));
            double w = 1 - smooth(f[2] * 0.75, f[2], d);
            if (w > 0) h = Mth.lerp(w, h, f[3]);
        }
        return h;
    }

    /** Solid where positive. Small 3D detail adds overhangs in the Crimson Expanse. */
    public static double density(int x, int y, int z) {
        double h = heightAt(x, z);
        double d = (h - y) / 9.0;
        if (Math.abs(d) < 1.6) {
            double j = journey(x, z);
            double crimson = smooth(780, 880, j) * (1 - eyeWeight(x, z)) * (1 - cathedralWeight(x, z));
            d += DETAIL.getValue(x / 22.0, y / 14.0, z / 22.0) * (0.12 + crimson * 0.45);
        }
        if (y < 4) d += (4 - y);
        return Mth.clamp(d, -1.5, 1.5);
    }

    /** Integer platform height of a landmark (where structures place their floor). */
    public static int landmarkY(BlockPos landmark) {
        for (int[] f : FLATS) if (f[0] == landmark.getX() && f[1] == landmark.getZ()) return f[3];
        return (int) Math.round(computeHeight(landmark.getX(), landmark.getZ()));
    }

    public static BlockPos landmark(BlockPos xz) {
        return new BlockPos(xz.getX(), landmarkY(xz), xz.getZ());
    }

    public static double smooth(double edge0, double edge1, double x) {
        double t = Mth.clamp((x - edge0) / (edge1 - edge0), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private RegionMap() {}
}
