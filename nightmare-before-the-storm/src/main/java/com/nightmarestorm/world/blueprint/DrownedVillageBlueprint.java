package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The Drowned Village: stilt houses around a chapel island, linked by rotting boardwalks that
 * break in places. Its people still walk the boards — hollow, and listening.
 * Origin y = 60 (two blocks under the Otherworld's sea level), so the streets are flooded.
 */
public final class DrownedVillageBlueprint implements Blueprint {
    public static final int DECK = 3; // walkway height (local), just above water

    @Override public int[] bounds() { return new int[]{-62, -14, -62, 62, 26, 62}; }

    @Override
    public void build(BuildContext c) {
        BlockState water = Blocks.WATER.defaultBlockState();
        // Flood the basin: water to sea level over a silt bed.
        for (int x = -60; x <= 60; x++)
            for (int z = -60; z <= 60; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 60) continue;
                c.set(x, -1, z, ModBlocks.SILT.get().defaultBlockState());
                c.fill(x, 0, z, x, 1, z, water);
                c.air(x, 2, z, x, 14, z);
            }
        // Chapel island.
        for (int x = -10; x <= 10; x++)
            for (int z = -10; z <= 10; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 10) continue;
                c.fill(x, -1, z, x, DECK - 1, z, ModBlocks.SILT.get().defaultBlockState());
                c.set(x, DECK - 1, z, d < 8 ? ModBlocks.PALE_SOIL.get().defaultBlockState() : ModBlocks.SILT.get().defaultBlockState());
            }
        chapel(c);
        // Houses in a loose ring, each with a boardwalk back to the island.
        int houses = 9;
        for (int i = 0; i < houses; i++) {
            double a = Math.PI * 2 * i / houses + c.random.nextDouble() * 0.3;
            int dist = 30 + c.random.nextInt(18);
            int hx = (int) Math.round(Math.cos(a) * dist), hz = (int) Math.round(Math.sin(a) * dist);
            boardwalk(c, (int) Math.round(Math.cos(a) * 10), (int) Math.round(Math.sin(a) * 10), hx, hz);
            SmallBlueprints.DrownedHouse.house(c, hx, DECK - 1, hz, i);
        }
        // Debris floating in the water: barrels, lily pads of dead leaves.
        for (int i = 0; i < 30; i++) {
            int x = -55 + c.random.nextInt(111), z = -55 + c.random.nextInt(111);
            if (Math.sqrt(x * x + z * z) < 12) continue;
            if (c.get(x, 2, z).isAir() && c.get(x, 1, z).is(Blocks.WATER)) {
                c.set(x, 2, z, c.chance(0.3f) ? Blocks.BARREL.defaultBlockState() : Blocks.LILY_PAD.defaultBlockState());
            }
        }
        for (int i = 0; i < 6; i++) {
            int x = -50 + c.random.nextInt(100), z = -50 + c.random.nextInt(100);
            if (Math.sqrt(x * x + z * z) > 14) c.entity(x, DECK, z, "hollow_villager");
        }
        c.entity(20, DECK + 2, -20, "shade");
    }

    private void chapel(BuildContext c) {
        BlockState stone = ModBlocks.CATHEDRAL_STONE.get().defaultBlockState();
        c.fill(-4, DECK - 1, -6, 4, DECK - 1, 6, ModBlocks.DROWNED_PLANKS.get().defaultBlockState());
        c.walls(-4, DECK, -6, 4, DECK + 6, 6, stone);
        c.air(-1, DECK, 6, 1, DECK + 3, 6);
        for (int z = -4; z <= 4; z += 4) {
            c.set(-4, DECK + 3, z, ModBlocks.VIOLET_STAINED_GLASS.get().defaultBlockState());
            c.set(4, DECK + 3, z, ModBlocks.VIOLET_STAINED_GLASS.get().defaultBlockState());
        }
        for (int k = 0; k <= 4; k++) {
            c.fill(-5 + k, DECK + 7 + k, -7, -5 + k, DECK + 7 + k, 7, ModBlocks.ASHGRAVE_SLATE.get().defaultBlockState());
            c.fill(5 - k, DECK + 7 + k, -7, 5 - k, DECK + 7 + k, 7, ModBlocks.ASHGRAVE_SLATE.get().defaultBlockState());
        }
        c.fill(0, DECK + 7, -6, 0, DECK + 16, -6, ModBlocks.DEADWOOD_LOG.get().defaultBlockState());
        c.set(0, DECK + 15, -5, Blocks.BELL.defaultBlockState());
        // Altar and pews.
        c.fill(-2, DECK, -5, 2, DECK, -5, stone);
        c.set(0, DECK + 1, -5, ModBlocks.RITUAL_CANDLE.get().defaultBlockState());
        for (int z = -2; z <= 3; z += 2) {
            c.stairs(-2, DECK, z, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
            c.stairs(2, DECK, z, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
        }
        c.chestWith(3, DECK, -5, Direction.WEST, List.of(ModItems.document("village_registry"), ModItems.tape("theo_tape_2"),
                new ItemStack(ModItems.BANDAGE.get(), 2), new ItemStack(ModItems.HOLY_WATER.get())));
        c.set(0, DECK, 8, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
        c.set(-3, DECK + 5, -5, Blocks.COBWEB.defaultBlockState());
    }

    private void boardwalk(BuildContext c, int x1, int z1, int x2, int z2) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
        for (int s = 0; s <= steps; s++) {
            int x = x1 + Math.round((float) (x2 - x1) * s / steps), z = z1 + Math.round((float) (z2 - z1) * s / steps);
            if (c.chance(0.07f)) continue; // a broken plank
            for (int w = -1; w <= 1; w++) {
                boolean alongX = Math.abs(x2 - x1) > Math.abs(z2 - z1);
                int px = alongX ? x : x + w, pz = alongX ? z + w : z;
                c.set(px, DECK - 1, pz, ModBlocks.DROWNED_PLANKS.get().defaultBlockState());
                if (s % 5 == 0 && w != 0) c.fill(px, -1, pz, px, DECK - 2, pz, ModBlocks.DEADWOOD_LOG.get().defaultBlockState());
                if (s % 10 == 5 && w == 1) c.set(px, DECK, pz, Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
        }
    }
}
