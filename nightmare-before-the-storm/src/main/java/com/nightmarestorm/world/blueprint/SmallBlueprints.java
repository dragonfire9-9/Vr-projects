package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.block.RuneBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** Smaller set pieces: the arrival scar, camps, ruins, stilt houses, the observatory and obelisks. */
public final class SmallBlueprints {

    /** Where the rift deposits travellers: a scorched ring of broken frame stones. */
    public static final class Arrival implements Blueprint {
        @Override public int[] bounds() { return new int[]{-14, -4, -14, 14, 10, 14}; }

        @Override
        public void build(BuildContext c) {
            c.air(-13, 1, -13, 13, 9, 13);
            for (int x = -13; x <= 13; x++)
                for (int z = -13; z <= 13; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d > 13) continue;
                    c.fill(x, -3, z, x, 0, z, ModBlocks.ASHEN_DIRT.get().defaultBlockState());
                    if (d > 8 && c.chance(0.6f)) c.set(x, 0, z, ModBlocks.PALE_SOIL.get().defaultBlockState());
                }
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10;
                int x = (int) Math.round(Math.cos(a) * 6), z = (int) Math.round(Math.sin(a) * 6);
                int h = 1 + c.random.nextInt(3);
                c.fill(x, 1, z, x, h, z, ModBlocks.RIFT_FRAME.get().defaultBlockState().setValue(RuneBlock.AWAKENED, i % 3 == 0));
            }
            c.set(0, 0, 0, ModBlocks.RIFT_FRAME.get().defaultBlockState().setValue(RuneBlock.AWAKENED, true));
            c.set(4, 1, 9, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
            c.set(-9, 1, 3, ModBlocks.GLOOMCAP.get().defaultBlockState());
            c.set(-8, 1, -5, ModBlocks.GLOOMCAP.get().defaultBlockState());
        }
    }

    /** An abandoned camp. Someone left in a hurry — or didn't leave. */
    public static final class Camp implements Blueprint {
        @Override public int[] bounds() { return new int[]{-8, -3, -8, 8, 6, 8}; }

        @Override
        public void build(BuildContext c) {
            c.air(-7, 1, -7, 7, 5, 7);
            c.fill(-6, 0, -6, 6, 0, 6, ModBlocks.ASHEN_DIRT.get().defaultBlockState());
            // A-frame tent of stained canvas.
            BlockState canvas = c.chance(0.5f) ? Blocks.BROWN_WOOL.defaultBlockState() : Blocks.GRAY_WOOL.defaultBlockState();
            for (int z = -4; z <= -1; z++) {
                c.set(-2, 1, z, canvas);
                c.set(2, 1, z, canvas);
                c.set(-1, 2, z, canvas);
                c.set(1, 2, z, canvas);
                c.set(0, 3, z, canvas);
            }
            c.set(0, 1, -4, canvas);
            c.set(0, 2, -4, canvas);
            c.set(-1, 1, -3, Blocks.GRAY_CARPET.defaultBlockState());
            // Cold campfire with log seats.
            c.set(0, 1, 2, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            c.set(-2, 1, 2, ModBlocks.DEADWOOD_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            c.set(2, 1, 3, ModBlocks.DEADWOOD_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            c.chest(1, 1, -2, Direction.SOUTH, Blueprints.loot("forest_camp"));
            if (c.chance(0.5f)) c.set(-3, 1, 1, Blocks.LANTERN.defaultBlockState());
            if (c.chance(0.4f)) c.set(3, 1, -1, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, false));
            if (c.chance(0.3f)) c.entity(5, 1, 5, "watcher");
        }
    }

    /** A collapsed wayside chapel. */
    public static final class Ruin implements Blueprint {
        @Override public int[] bounds() { return new int[]{-8, -3, -9, 8, 12, 9}; }

        @Override
        public void build(BuildContext c) {
            BlockState stone = ModBlocks.CATHEDRAL_STONE.get().defaultBlockState();
            c.fill(-5, 0, -7, 5, 0, 7, ModBlocks.CATHEDRAL_BRICKS.get().defaultBlockState());
            c.air(-5, 1, -7, 5, 10, 7);
            for (int x = -5; x <= 5; x++)
                for (int z = -7; z <= 7; z++) {
                    boolean edge = Math.abs(x) == 5 || Math.abs(z) == 7;
                    if (!edge) continue;
                    int h = 1 + c.random.nextInt(8);
                    for (int y = 1; y <= h; y++) c.set(x, y, z, c.chance(0.25f) ? ModBlocks.CATHEDRAL_BRICKS.get().defaultBlockState() : stone);
                }
            c.air(-1, 1, 7, 1, 4, 7);
            c.set(0, 1, -6, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState().setValue(RuneBlock.AWAKENED, c.chance(0.5f)));
            c.set(0, 2, -6, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, c.chance(0.5f)));
            if (c.chance(0.6f)) c.chest(3, 1, -5, Direction.WEST, Blueprints.loot("ruin"));
            for (int i = 0; i < 4; i++) c.set(-4 + c.random.nextInt(9), 1, -6 + c.random.nextInt(13), ModBlocks.WRAITHGRASS.get().defaultBlockState());
        }
    }

    /** A stilt house of the Drowned Village. */
    public static final class DrownedHouse implements Blueprint {
        @Override public int[] bounds() { return new int[]{-6, -14, -6, 6, 12, 6}; }

        @Override
        public void build(BuildContext c) {
            house(c, 0, 1, 0, c.random.nextInt(9));
        }

        public static void house(BuildContext c, int cx, int floorY, int cz, int variant) {
            BlockState planks = ModBlocks.DROWNED_PLANKS.get().defaultBlockState();
            BlockState log = ModBlocks.DEADWOOD_LOG.get().defaultBlockState();
            // Stilts.
            for (int[] s : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) c.foundation(cx + s[0], floorY - 1, cz + s[1], log);
            c.fill(cx - 3, floorY, cz - 3, cx + 3, floorY, cz + 3, planks);
            c.walls(cx - 3, floorY + 1, cz - 3, cx + 3, floorY + 4, cz + 3, planks);
            for (int[] s : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) c.fill(cx + s[0], floorY + 1, cz + s[1], cx + s[0], floorY + 4, cz + s[1], log);
            c.air(cx, floorY + 1, cz + 3, cx, floorY + 2, cz + 3);
            c.set(cx - 3, floorY + 2, cz, Blocks.AIR.defaultBlockState());
            c.set(cx + 3, floorY + 2, cz, ModBlocks.GRIMY_GLASS.get().defaultBlockState());
            // Sagging roof.
            for (int k = 0; k <= 3; k++) c.fill(cx - 4 + k, floorY + 5 + k, cz - 4, cx + 4 - k, floorY + 5 + k, cz + 4, k == 3 ? log : ModBlocks.ASHGRAVE_SLATE.get().defaultBlockState());
            c.air(cx - 2, floorY + 5, cz - 3, cx + 2, floorY + 7, cz + 3);
            c.fill(cx - 3, floorY + 5, cz - 3, cx + 3, floorY + 5, cz + 3, planks);
            c.decay(cx - 4, floorY + 5, cz - 4, cx + 4, floorY + 8, cz + 4, 0.15f, Blocks.AIR.defaultBlockState());
            // Belongings.
            c.barrel(cx - 2, floorY + 1, cz - 2, Blueprints.loot("drowned_house"));
            switch (variant % 4) {
                case 0 -> c.bed(cx + 1, floorY + 1, cz - 2, Blocks.BLUE_BED, Direction.NORTH);
                case 1 -> c.set(cx + 2, floorY + 1, cz - 2, Blocks.CAULDRON.defaultBlockState());
                case 2 -> c.set(cx + 2, floorY + 1, cz - 2, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, false));
                default -> c.set(cx + 2, floorY + 1, cz - 2, Blocks.LOOM.defaultBlockState());
            }
            c.set(cx, floorY + 4, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            c.set(cx - 2, floorY + 3, cz + 2, Blocks.COBWEB.defaultBlockState());
        }
    }

    /** A lightning-struck observatory on a crimson hill. The Fragment of Wrath waits at the top. */
    public static final class Observatory implements Blueprint {
        @Override public int[] bounds() { return new int[]{-12, -4, -12, 12, 34, 12}; }

        @Override
        public void build(BuildContext c) {
            BlockState brick = ModBlocks.ASHGRAVE_BRICKS.get().defaultBlockState();
            c.air(-11, 1, -11, 11, 32, 11);
            c.fill(-10, -3, -10, 10, 0, 10, ModBlocks.CRIMSON_ROCK.get().defaultBlockState());
            c.cylinder(0, 1, 0, 22, 6.4, 5.4, brick);
            for (int fy : new int[]{0, 8, 16}) c.disc(0, fy, 0, 5.4, 0, ModBlocks.ASHGRAVE_FLOORBOARDS.get().defaultBlockState());
            c.air(-1, 1, 6, 1, 3, 6);
            // Ladders up the inner wall.
            for (int y = 1; y <= 17; y++) c.set(0, y, -5, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            c.air(0, 8, -5, 0, 8, -5);
            c.set(0, 8, -5, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            c.set(0, 16, -5, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            // Shattered dome.
            for (int y = 0; y <= 6; y++) {
                double r = Math.sqrt(Math.max(0, 6.4 * 6.4 - y * y));
                c.disc(0, 23 + y, 0, r, Math.max(0, r - 1.1), c.chance(0.5f) ? ModBlocks.GRIMY_GLASS.get().defaultBlockState() : ModBlocks.ASHGRAVE_SLATE.get().defaultBlockState());
            }
            c.decay(-7, 23, -7, 7, 30, 7, 0.35f, Blocks.AIR.defaultBlockState());
            // Telescope pointing at the storm.
            for (int i = 0; i < 7; i++) c.set(i / 2, 18 + i, 0, Blocks.IRON_BARS.defaultBlockState());
            c.set(4, 25, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
            // Scorch marks.
            c.decay(-6, 1, -6, 6, 22, 6, 0.04f, ModBlocks.CRIMSON_CRUST.get().defaultBlockState());
            c.chestWith(2, 17, 2, Direction.WEST, List.of(new ItemStack(ModItems.FRAGMENT_OF_WRATH.get()), ModItems.tape("theo_tape_3"),
                    ModItems.document("observatory_log"), new ItemStack(ModItems.LUMEN_BOLT.get(), 16)));
            c.chest(-2, 9, 2, Direction.EAST, Blueprints.loot("ruin"));
            c.set(0, 1, 9, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
        }
    }

    /** A crimson obelisk carved with the Storm's sigils. */
    public static final class Obelisk implements Blueprint {
        @Override public int[] bounds() { return new int[]{-4, -3, -4, 4, 20, 4}; }

        @Override
        public void build(BuildContext c) {
            int h = 10 + c.random.nextInt(8);
            for (int y = 0; y < h; y++) {
                int r = y < 2 ? 2 : (y < h - 3 ? 1 : 0);
                BlockState s = (y % 4 == 3) ? ModBlocks.VEINED_CRIMSON_ROCK.get().defaultBlockState() : ModBlocks.CRIMSON_ROCK.get().defaultBlockState();
                c.fill(-r, y, -r, r, y, r, s);
            }
            c.set(0, h / 2, 2, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState().setValue(RuneBlock.AWAKENED, true));
            for (int i = 0; i < 4; i++) {
                Direction d = Direction.from2DDataValue(i);
                c.set(d.getStepX() * 3, 1, d.getStepZ() * 3, ModBlocks.EMBER_BLOOM.get().defaultBlockState());
            }
        }
    }

    private SmallBlueprints() {}
}
