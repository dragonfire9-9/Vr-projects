package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.block.GateKey;
import com.nightmarestorm.block.PortraitBlock;
import com.nightmarestorm.block.RuneBlock;
import com.nightmarestorm.block.SealedGateBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/**
 * The Hollow Cathedral: a ruined Gothic nave 85 blocks long, the Hollow King's court.
 * The nave is the boss arena; four Oath Braziers sustain his ward; the rose window behind the
 * throne is where Iris finishes the King's portrait.
 */
public final class CathedralBlueprint implements Blueprint {
    public static final BlockPos THRONE = new BlockPos(34, 3, 0);
    public static final BlockPos NAVE_CENTER = new BlockPos(-2, 1, 0);
    public static final BlockPos ENTRANCE = new BlockPos(-50, 1, 0);
    public static final BlockPos ROSE_WINDOW = new BlockPos(41, 20, 0);
    /** (y, z) of the light blocks behind the rose window, on the nave side. */
    public static final int[][] WINDOW_LIGHTS = {{20, 0}, {14, -5}, {14, 5}, {26, -5}, {26, 5}, {20, -8}, {20, 8}};
    public static final int[][] BRAZIERS = {{-22, -5}, {-22, 5}, {12, -5}, {12, 5}};
    public static final int NAVE_MIN_X = -42, NAVE_MAX_X = 39, NAVE_HALF_Z = 11;

    @Override public int[] bounds() { return new int[]{-60, -6, -22, 48, 66, 22}; }

    private BlockState stone() { return ModBlocks.CATHEDRAL_STONE.get().defaultBlockState(); }
    private BlockState bricks() { return ModBlocks.CATHEDRAL_BRICKS.get().defaultBlockState(); }
    private BlockState pillar() { return ModBlocks.CATHEDRAL_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y); }

    @Override
    public void build(BuildContext c) {
        c.air(-58, 1, -21, 47, 64, 21);
        c.fill(-58, -5, -21, 47, 0, 21, stone());
        // Nave floor: worn brick with a central runner of carved stone.
        for (int x = -44; x <= 40; x++)
            for (int z = -12; z <= 12; z++)
                c.set(x, 0, z, (Math.abs(z) <= 1 && x % 3 == 0) ? ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState() : (c.chance(0.15f) ? stone() : bricks()));
        // Outer walls and buttresses.
        c.walls(-44, 1, -13, 41, 30, 13, bricks());
        for (int x = -40; x <= 38; x += 6) {
            for (int z : new int[]{-15, -14, 14, 15}) c.fill(x, 1, z, x, 22 - Math.abs(z) + 13, z, stone());
        }
        // Pillar arcades separating the aisles.
        for (int x = -38; x <= 34; x += 6) {
            for (int z : new int[]{-7, 7}) {
                c.fill(x, 1, z, x, 26, z, pillar());
                // pointed arch between pillars
                for (int dx = 1; dx < 6; dx++) {
                    int h = 22 + (int) Math.round(3 * Math.sin(Math.PI * dx / 6.0));
                    c.fill(x + dx, h, z, x + dx, 26, z, bricks());
                }
            }
        }
        // Lancet windows of stained glass, some shattered.
        for (int x = -38; x <= 36; x += 6) {
            for (int z : new int[]{-13, 13}) {
                for (int y = 6; y <= 22; y++) {
                    int width = y > 19 ? 0 : 1;
                    for (int dx = -width; dx <= width; dx++) {
                        BlockState g = c.chance(0.22f) ? Blocks.AIR.defaultBlockState()
                                : ((x / 6 + y / 4) % 2 == 0 ? ModBlocks.CRIMSON_STAINED_GLASS.get().defaultBlockState() : ModBlocks.VIOLET_STAINED_GLASS.get().defaultBlockState());
                        c.set(x + 3 + dx, y, z, g);
                    }
                }
            }
        }
        // Vaulted roof (with holes torn by the storm).
        for (int k = 0; k <= 13; k++) {
            int y = 31 + k;
            int z = 13 - k;
            c.fill(-44, y, z, 41, y, z, bricks());
            c.fill(-44, y, -z, 41, y, -z, bricks());
        }
        c.decay(-40, 31, -13, 38, 44, 13, 0.06f, Blocks.AIR.defaultBlockState());
        c.air(-8, 30, -6, 4, 44, 6);
        c.air(16, 32, -4, 22, 44, 3);
        c.fill(-44, 31, -13, -44, 44, 13, bricks());
        c.fill(41, 31, -13, 41, 44, 13, bricks());
        // Rose window in the apse wall — Iris's window.
        for (int y = 10; y <= 30; y++)
            for (int z = -10; z <= 10; z++) {
                double d = Math.sqrt((y - 20) * (y - 20) + z * z);
                if (d > 9.5) continue;
                int ring = (int) d;
                BlockState g = ring % 3 == 0 ? ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState()
                        : (ring % 3 == 1 ? ModBlocks.VIOLET_STAINED_GLASS.get().defaultBlockState() : ModBlocks.CRIMSON_STAINED_GLASS.get().defaultBlockState());
                if ((Math.abs(z) + Math.abs(y - 20)) % 5 == 0 && d > 2) g = ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState();
                c.set(41, y, z, g);
            }
        // Hidden lights just inside the glass, so the window reads from the nave through the gloom.
        for (int[] l : WINDOW_LIGHTS)
            c.set(40, l[0], l[1], net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 11));
        // Throne dais.
        for (int s = 0; s < 3; s++) c.fill(28 + s * 2, 1 + s, -6 + s, 40, 1 + s, 6 - s, ModBlocks.CATHEDRAL_BRICKS.get().defaultBlockState());
        c.fill(36, 4, -2, 38, 4, 2, ModBlocks.CATHEDRAL_STONE.get().defaultBlockState());
        c.stairs(37, 4, 0, ModBlocks.CATHEDRAL_BRICK_STAIRS.get(), Direction.WEST, false);
        c.fill(38, 4, -1, 38, 9, 1, ModBlocks.CATHEDRAL_PILLAR.get().defaultBlockState());
        c.fill(37, 5, -2, 37, 7, -2, pillar());
        c.fill(37, 5, 2, 37, 7, 2, pillar());
        c.set(38, 10, 0, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState().setValue(RuneBlock.AWAKENED, true));
        c.set(39, 6, 0, ModBlocks.PORTRAIT.get().defaultBlockState().setValue(PortraitBlock.FACING, Direction.WEST).setValue(PortraitBlock.SUBJECT, PortraitBlock.Subject.KING));
        // Oath braziers.
        for (int[] b : BRAZIERS) {
            c.fill(b[0], 1, b[1], b[0], 1, b[1], stone());
            c.set(b[0], 2, b[1], ModBlocks.OATH_BRAZIER.get().defaultBlockState());
        }
        // Rows of broken pews in the western half (cover from the King's ash waves).
        for (int x = -38; x <= -28; x += 2)
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(z) <= 1 || c.chance(0.3f)) continue;
                c.stairs(x, 1, z, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.WEST, false);
            }
        // Suspended debris inside the nave.
        for (int i = 0; i < 24; i++) {
            int x = -36 + c.random.nextInt(70), y = 12 + c.random.nextInt(14), z = -10 + c.random.nextInt(21);
            c.set(x, y, z, c.chance(0.5f) ? bricks() : stone());
        }
        // Facade: towers, entrance and sealed doors.
        for (int tz : new int[]{-13, 13}) {
            c.fill(-50, 1, tz - 3, -44, 48, tz + 3, bricks());
            c.air(-49, 1, tz - 2, -45, 46, tz + 2);
            for (int k = 0; k < 12; k++) {
                int r = Math.max(0, 3 - k / 3);
                c.fill(-47 - r, 49 + k, tz - r, -47 + r, 49 + k, tz + r, ModBlocks.ASHGRAVE_SLATE.get().defaultBlockState());
            }
            c.set(-47, 44, tz, Blocks.BELL.defaultBlockState());
            for (int y = 8; y < 44; y += 9) c.set(-50, y, tz, ModBlocks.VIOLET_STAINED_GLASS.get().defaultBlockState());
        }
        c.air(-44, 1, -4, -44, 12, 4);
        BlockState gate = ModBlocks.SEALED_GATE.get().defaultBlockState().setValue(SealedGateBlock.KEY, GateKey.WIDOW);
        c.fill(-44, 1, -3, -44, 9, 3, gate);
        for (int y = 10; y <= 14; y++) c.fill(-44, y, -(14 - y) / 2, -44, y, (14 - y) / 2, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState());
        // Approach stair and courtyard of fallen columns.
        for (int x = -58; x <= -45; x++) c.fill(x, 0, -5, x, 0, 5, bricks());
        for (int i = 0; i < 6; i++) {
            int x = -56 + i * 2, z = c.chance(0.5f) ? -8 : 8;
            c.fill(x, 1, z, x, 1 + c.random.nextInt(6), z, pillar());
        }
        c.set(-54, 1, 6, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
        c.chestWith(-54, 1, -6, Direction.EAST, List.of(new ItemStack(ModItems.SPLINT.get(), 2), new ItemStack(ModItems.BANDAGE.get(), 3),
                new ItemStack(ModItems.HOLY_WATER.get(), 2), ModItems.document("aurel_decree")));
        // Side chapels with lore.
        c.chestWith(-30, 1, 11, Direction.NORTH, List.of(ModItems.document("cathedral_confession"), new ItemStack(ModItems.LUMEN_BOLT.get(), 12)));
        c.chestWith(20, 1, -11, Direction.SOUTH, List.of(ModItems.document("iris_sketchbook"), new ItemStack(ModItems.SPIRIT_THREAD.get())));
        c.set(-30, 1, 10, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, true));
        for (int x = -40; x <= 36; x += 12) {
            c.set(x, 1, 11, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, true));
            c.set(x, 1, -11, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, true));
        }
        c.entity(-20, 1, 9, "hollow_villager");
        c.entity(-10, 1, -9, "hollow_villager");
    }
}
