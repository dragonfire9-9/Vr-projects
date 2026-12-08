package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.block.GateKey;
import com.nightmarestorm.block.PortraitBlock;
import com.nightmarestorm.block.PortraitBlock.Subject;
import com.nightmarestorm.block.RuneBlock;
import com.nightmarestorm.block.SealedGateBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;

import java.util.List;

/**
 * Ashgrave Manor — a three-storey Victorian house with corner towers and a mansard roof.
 * <p>
 * The same blueprint builds the overworld manor (prologue) and the <b>Mirror Manor</b> in the
 * Otherworld: the mirror is decayed, its portraits all show the Widow, its furniture floats, and
 * instead of the rift chamber its basement descends into the Widow's underground cathedral.
 * <p>
 * Local layout (origin = front-hall floor centre; +z is the front door, facing south):
 * <pre>
 *   z  -19..-1   kitchen | music room (basement stairs) | study
 *   z    1..3    back corridor
 *   z    5..19   dining  | ENTRANCE HALL (double height) | library
 *   z   21..26   porch
 * </pre>
 */
public final class ManorBlueprint implements Blueprint {
    // Story anchors (local coordinates).
    public static final BlockPos PORTAL_CENTER = new BlockPos(19, -5, -12);
    public static final BlockPos PORTAL_CHAMBER = new BlockPos(13, -6, -12);
    public static final BlockPos FRONT_DOOR = new BlockPos(0, 1, 21);
    public static final BlockPos HALL = new BlockPos(0, 1, 12);
    public static final BlockPos STUDY = new BlockPos(16, 1, -10);
    public static final BlockPos ARENA_CENTER = new BlockPos(0, -19, -50);
    public static final int ARENA_RADIUS = 16;
    public static final int[][] ARENA_CANDELABRA = new int[8][];
    static {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            ARENA_CANDELABRA[i] = new int[]{(int) Math.round(Math.cos(a) * 10), (int) Math.round(Math.sin(a) * 10)};
        }
    }

    private final boolean mirror;

    public ManorBlueprint(boolean mirror) { this.mirror = mirror; }

    @Override
    public int[] bounds() {
        return mirror ? new int[]{-28, -34, -70, 28, 38, 30} : new int[]{-28, -12, -24, 28, 38, 30};
    }

    // ---- palette ----
    private BlockState brick() { return ModBlocks.ASHGRAVE_BRICKS.get().defaultBlockState(); }
    private BlockState planks() { return ModBlocks.ASHGRAVE_PLANKS.get().defaultBlockState(); }
    private BlockState floor() { return ModBlocks.ASHGRAVE_FLOORBOARDS.get().defaultBlockState(); }
    private BlockState panel() { return ModBlocks.ASHGRAVE_PANEL.get().defaultBlockState(); }
    private BlockState wallpaper(BuildContext c) {
        float torn = mirror ? 0.45f : 0.12f;
        return c.chance(torn) ? ModBlocks.ASHGRAVE_WALLPAPER_TORN.get().defaultBlockState() : ModBlocks.ASHGRAVE_WALLPAPER.get().defaultBlockState();
    }
    private BlockState glass(BuildContext c) {
        if (mirror && c.chance(0.4f)) return Blocks.AIR.defaultBlockState();
        return ModBlocks.GRIMY_GLASS.get().defaultBlockState();
    }
    private BlockState slate() { return ModBlocks.ASHGRAVE_SLATE.get().defaultBlockState(); }
    private BlockState air() { return Blocks.AIR.defaultBlockState(); }

    @Override
    public void build(BuildContext c) {
        clearSite(c);
        shell(c);
        groundFloor(c);
        upperFloor(c);
        roofAndTowers(c);
        porch(c);
        basement(c);
        if (mirror) {
            widowCathedral(c);
            mirrorDressing(c);
        } else {
            riftChamber(c);
        }
    }

    private void clearSite(BuildContext c) {
        c.air(-27, 1, -22, 27, 36, 29);
        // Lawn / courtyard and foundation slab.
        if (mirror) {
            c.fill(-27, -1, -22, 27, 0, 29, ModBlocks.ASHEN_DIRT.get().defaultBlockState());
        } else {
            // A lawn nobody has tended in years: wet grass gone to patches of bare and rooted earth.
            c.fill(-27, -1, -22, 27, -1, 29, Blocks.DIRT.defaultBlockState());
            for (int x = -27; x <= 27; x++) for (int z = -22; z <= 29; z++) {
                float r = c.random();
                c.set(x, 0, z, (r < 0.62f ? Blocks.GRASS_BLOCK : r < 0.82f ? Blocks.COARSE_DIRT : r < 0.92f ? Blocks.PODZOL : Blocks.ROOTED_DIRT).defaultBlockState());
                boolean outsideHouse = x < -25 || x > 25 || z < -21 || z > 21;
                boolean clearPath = Math.abs(x) <= 7 && z >= 21;
                if (outsideHouse && !clearPath && r < 0.62f) {
                    float d = c.random();
                    if (d < 0.18f) c.set(x, 1, z, Blocks.SHORT_GRASS.defaultBlockState());
                    else if (d < 0.21f) c.set(x, 1, z, Blocks.DEAD_BUSH.defaultBlockState());
                    else if (d < 0.225f) c.set(x, 1, z, Blocks.FERN.defaultBlockState());
                }
            }
        }
        c.foundationArea(-25, -21, 25, 21, -2, brick());
        c.fill(-24, 0, -20, 24, 0, 20, floor());
        // Gravel drive up to the porch.
        c.fill(-2, 0, 26, 2, 0, 29, mirror ? ModBlocks.ASHEN_DIRT.get().defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
    }

    private void shell(BuildContext c) {
        // Ground storey (y1..6) and upper storey (y8..13) exterior walls with a string course at y7.
        c.walls(-24, 1, -20, 24, 13, 20, brick());
        c.walls(-24, 7, -20, 24, 7, 20, panel());
        c.walls(-24, 14, -20, 24, 14, 20, panel());
        // Corner quoins.
        for (int[] q : new int[][]{{-24, -20}, {24, -20}, {-24, 20}, {24, 20}}) c.fill(q[0], 1, q[1], q[0], 14, q[1], ModBlocks.CRACKED_MARBLE.get().defaultBlockState());
        // Tall arched windows, every 4 blocks, two per storey band.
        for (int x = -21; x <= 21; x += 4) {
            if (Math.abs(x) <= 2) continue;
            for (int z : new int[]{-20, 20}) {
                window(c, x, 2, z, true);
                window(c, x, 9, z, true);
            }
        }
        for (int z = -17; z <= 17; z += 4) {
            for (int x : new int[]{-24, 24}) {
                window(c, x, 2, z, false);
                window(c, x, 9, z, false);
            }
        }
        // Interior floors.
        c.fill(-23, 7, -19, 23, 7, 19, floor());
        c.fill(-23, 14, -19, 23, 14, 19, planks());
        // Open the hall to double height, leaving the gallery (2 wide) around it.
        c.air(-5, 7, 5, 5, 7, 19);
        c.air(-8, 7, 13, 8, 7, 19);
    }

    private void window(BuildContext c, int x, int y, int z, boolean alongX) {
        for (int dy = 0; dy < 4; dy++) {
            BlockState g = glass(c);
            c.set(x, y + dy, z, g);
        }
        // Lintel and sill.
        c.set(x, y + 4, z, ModBlocks.CRACKED_MARBLE.get().defaultBlockState());
        c.set(x, y - 1, z, ModBlocks.CRACKED_MARBLE.get().defaultBlockState());
    }

    // Room helper: wallpapered interior walls with panelled wainscot.
    private void partition(BuildContext c, int x1, int z1, int x2, int z2, int y0) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                for (int y = y0; y < y0 + 6; y++) c.set(x, y, z, y < y0 + 2 ? panel() : wallpaper(c));
    }

    private void doorway(BuildContext c, int x, int y, int z, int width, boolean alongX) {
        for (int w = 0; w < width; w++)
            for (int dy = 0; dy < 3; dy++) c.set(alongX ? x + w : x, y + dy, alongX ? z : z + w, air());
    }

    private void groundFloor(BuildContext c) {
        // Inner face of outer walls: wallpaper over wainscot.
        for (int y = 1; y <= 6; y++) {
            for (int x = -23; x <= 23; x++) {
                if (!c.get(x, y, -20).isAir()) c.set(x, y, -19, y < 3 ? panel() : wallpaper(c));
                if (!c.get(x, y, 20).isAir()) c.set(x, y, 19, y < 3 ? panel() : wallpaper(c));
            }
        }
        // Partitions.
        partition(c, -9, 5, -9, 19, 1);
        partition(c, 9, 5, 9, 19, 1);
        partition(c, -23, 4, 23, 4, 1);
        partition(c, -23, 0, 23, 0, 1);
        partition(c, -9, -19, -9, -1, 1);
        partition(c, 9, -19, 9, -1, 1);
        doorway(c, -9, 1, 11, 2, false);
        doorway(c, 9, 1, 11, 2, false);
        doorway(c, -1, 1, 4, 3, true);
        doorway(c, -17, 1, 4, 2, true);
        doorway(c, 16, 1, 4, 2, true);
        doorway(c, -17, 1, 0, 2, true);
        doorway(c, -1, 1, 0, 3, true);
        doorway(c, 16, 1, 0, 2, true);

        // Front doors (double, dark oak).
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        if (!mirror) {
            c.door(-1, 1, 20, Blocks.DARK_OAK_DOOR, Direction.NORTH);
            c.set(0, 1, 20, door.setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT).setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
            c.set(0, 2, 20, door.setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT).setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        } else {
            c.air(-1, 1, 20, 0, 3, 20); // the door is simply gone
        }
        c.fill(-1, 3, 20, 0, 3, 20, mirror ? air() : ModBlocks.GRIMY_GLASS.get().defaultBlockState());

        entranceHall(c);
        dining(c);
        library(c);
        kitchen(c);
        musicRoom(c);
        study(c);
    }

    private void entranceHall(BuildContext c) {
        // Checkerboard marble floor.
        for (int x = -8; x <= 8; x++)
            for (int z = 5; z <= 19; z++)
                c.set(x, 0, z, ((x + z) & 1) == 0 ? ModBlocks.CRACKED_MARBLE.get().defaultBlockState() : ModBlocks.ASHGRAVE_TILES.get().defaultBlockState());
        // Grand staircases rising along both side walls toward the gallery.
        for (int i = 0; i < 6; i++) {
            int z = 18 - i, y = 1 + i;
            for (int x : new int[]{-8, -7, 7, 8}) {
                c.stairs(x, y, z, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.NORTH, false);
                c.fill(x, 1, z, x, y - 1, z, planks());
            }
        }
        // Gallery floor at y7 along the sides (z5..12) and across the back.
        c.fill(-8, 7, 5, -6, 7, 12, floor());
        c.fill(6, 7, 5, 8, 7, 12, floor());
        c.fill(-8, 7, 5, 8, 7, 6, floor());
        // Balustrade.
        for (int z = 7; z <= 12; z++) {
            c.set(-5, 8, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            c.set(5, 8, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        for (int x = -5; x <= 5; x++) c.set(x, 8, 7, Blocks.DARK_OAK_FENCE.defaultBlockState());
        // Chandelier hanging from the hall ceiling.
        c.fill(0, 10, 12, 0, 13, 12, Blocks.CHAIN.defaultBlockState());
        for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            c.set(o[0], 10, 12 + o[1], Blocks.CHAIN.defaultBlockState());
            c.set(o[0], 9, 12 + o[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        c.set(0, 9, 12, mirror ? air() : Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // The Guests — the painting that changes — above the back of the hall.
        portrait(c, 0, 10, 5, Direction.SOUTH, Subject.GUESTS);
        portrait(c, -6, 3, 5, Direction.SOUTH, mirror ? Subject.WIDOW : Subject.EDMUND);
        portrait(c, 6, 3, 5, Direction.SOUTH, mirror ? Subject.WIDOW : Subject.WIDOW);
        // Candelabras flanking the door, grandfather clock under the stairs.
        c.set(-3, 1, 18, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, !mirror));
        c.set(3, 1, 18, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, !mirror));
        c.facing(-4, 1, 6, ModBlocks.GRANDFATHER_CLOCK.get(), Direction.SOUTH);
        // Rug.
        c.fill(-1, 1, 8, 1, 1, 18, Blocks.RED_CARPET.defaultBlockState());
    }

    private void dining(BuildContext c) {
        // Long table with chairs.
        for (int x = -20; x <= -12; x++) {
            c.set(x, 1, 11, Blocks.DARK_OAK_FENCE.defaultBlockState());
            c.set(x, 1, 12, Blocks.DARK_OAK_FENCE.defaultBlockState());
            c.slab(x, 2, 11, ModBlocks.ASHGRAVE_PLANK_SLAB.get(), false);
            c.slab(x, 2, 12, ModBlocks.ASHGRAVE_PLANK_SLAB.get(), false);
            if (x % 2 == 0) {
                c.stairs(x, 1, 10, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.NORTH, false);
                c.stairs(x, 1, 13, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
            }
        }
        // Four places still set — as if the guests are expected.
        for (int x : new int[]{-18, -16, -14}) c.set(x, 3, 11, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, !mirror));
        c.set(-12, 3, 12, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, false));
        c.set(-21, 1, 11, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, !mirror));
        portrait(c, -16, 3, 5, Direction.SOUTH, mirror ? Subject.WIDOW : Subject.LANDSCAPE);
        portrait(c, -16, 3, 18, Direction.NORTH, Subject.KING);
        c.chest(-22, 1, 6, Direction.EAST, Blueprints.loot("manor_common"));
    }

    private void library(BuildContext c) {
        for (int z = 6; z <= 18; z++) {
            if (z == 11 || z == 12) continue;
            c.fill(22, 1, z, 22, 6, z, ModBlocks.ASHGRAVE_BOOKSHELF.get().defaultBlockState());
        }
        for (int x = 12; x <= 20; x += 4) {
            c.fill(x, 1, 7, x, 4, 9, ModBlocks.ASHGRAVE_BOOKSHELF.get().defaultBlockState());
            c.fill(x, 1, 14, x, 4, 17, ModBlocks.ASHGRAVE_BOOKSHELF.get().defaultBlockState());
        }
        // Reading desk with a lectern.
        c.set(16, 1, 11, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST));
        c.stairs(17, 1, 11, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.EAST, false);
        c.chestWith(14, 1, 12, Direction.WEST, List.of(ModItems.document("library_ledger"), ModItems.document("ashgrave_history")));
        c.set(20, 1, 12, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, !mirror));
        // Cobwebs in corners.
        for (int[] w : new int[][]{{10, 6, 5}, {23, 6, 5}, {10, 6, 19}, {23, 6, 18}}) c.set(w[0], w[1], w[2], Blocks.COBWEB.defaultBlockState());
    }

    private void kitchen(BuildContext c) {
        c.fill(-23, 1, -19, -19, 1, -19, Blocks.SMOKER.defaultBlockState());
        c.fill(-18, 1, -19, -12, 1, -19, ModBlocks.ASHGRAVE_PLANKS.get().defaultBlockState());
        c.fill(-18, 2, -19, -12, 2, -19, Blocks.AIR.defaultBlockState());
        c.set(-15, 2, -19, Blocks.CAULDRON.defaultBlockState());
        c.barrel(-22, 1, -6, Blueprints.loot("manor_kitchen"));
        c.barrel(-22, 1, -7, Blueprints.loot("manor_kitchen"));
        c.set(-16, 1, -10, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.slab(-16, 2, -10, ModBlocks.ASHGRAVE_PLANK_SLAB.get(), false);
        c.set(-16, 3, -10, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, false));
    }

    private void musicRoom(BuildContext c) {
        // Basement stairwell (descends toward -z from the back wall area).
        c.air(-1, -1, -7, 1, 6, -5);
        for (int i = 0; i < 7; i++) {
            int z = -6 - i, y = -1 - i;
            c.air(-1, y, z, 1, y + 4, z);
            for (int x = -1; x <= 1; x++) c.stairs(x, y, z, ModBlocks.ASHGRAVE_BRICK_STAIRS.get(), Direction.SOUTH, false);
        }
        c.fill(-2, 1, -5, -2, 3, -12, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.fill(2, 1, -5, 2, 3, -12, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.fill(-2, 1, -13, 2, 1, -13, Blocks.DARK_OAK_FENCE.defaultBlockState());
        // Piano (approximated by black blocks and a slab lid) and the music box clock.
        c.fill(-7, 1, -17, -4, 1, -16, Blocks.BLACK_CONCRETE.defaultBlockState());
        c.fill(-7, 2, -17, -4, 2, -17, Blocks.BLACK_CONCRETE.defaultBlockState());
        c.facing(6, 1, -18, ModBlocks.GRANDFATHER_CLOCK.get(), Direction.SOUTH);
        c.set(5, 1, -3, Blocks.NOTE_BLOCK.defaultBlockState());
        portrait(c, 0, 3, -19, Direction.SOUTH, Subject.STORM);
    }

    private void study(BuildContext c) {
        // Edmund Ashgrave's study: the desk holds the basement key.
        c.fill(13, 1, -11, 18, 1, -11, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        c.stairs(16, 1, -12, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
        if (!mirror) {
            c.chestWith(15, 2, -11, Direction.SOUTH, List.of(new ItemStack(ModItems.ASHGRAVE_KEY.get()), ModItems.document("edmund_journal_1")));
        } else {
            c.chestWith(15, 2, -11, Direction.SOUTH, List.of(ModItems.document("edmund_journal_2"), new ItemStack(ModItems.BANDAGE.get(), 3)));
        }
        c.set(13, 2, -11, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, mirror));
        for (int x = 11; x <= 22; x++) c.fill(x, 1, -19, x, 4, -19, ModBlocks.ASHGRAVE_BOOKSHELF.get().defaultBlockState());
        portrait(c, 22, 3, -10, Direction.WEST, Subject.EDMUND);
        c.set(18, 1, -16, Blocks.SKELETON_SKULL.defaultBlockState());
        c.set(11, 1, -3, Blocks.FLOWER_POT.defaultBlockState());
    }

    private void upperFloor(BuildContext c) {
        int y0 = 8;
        partition(c, -14, -19, -14, 19, y0);
        partition(c, 14, -19, 14, 19, y0);
        partition(c, -23, 4, -14, 4, y0);
        partition(c, 14, 4, 23, 4, y0);
        partition(c, -23, 0, 23, 0, y0);
        partition(c, 14, -10, 23, -10, y0);
        // Re-open gallery to the upper corridor and doors to rooms.
        c.air(-13, y0, 1, 13, y0 + 5, 3);
        doorway(c, -1, y0, 0, 3, true);
        doorway(c, -14, y0, 10, 2, false);
        doorway(c, 14, y0, 10, 2, false);
        doorway(c, -14, y0, -6, 2, false);
        doorway(c, -19, y0, 0, 2, true);
        doorway(c, 18, y0, 0, 2, true);
        c.air(-13, y0, 4, -9, y0 + 5, 12);
        c.air(9, y0, 4, 13, y0 + 5, 12);
        // Master bedroom (Eleanor's) — west front.
        c.bed(-20, y0, 12, Blocks.RED_BED, Direction.WEST);
        c.bed(-20, y0, 13, Blocks.RED_BED, Direction.WEST);
        c.set(-16, y0, 6, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.slab(-16, y0 + 1, 6, ModBlocks.ASHGRAVE_PLANK_SLAB.get(), false);
        portrait(c, -22, y0 + 2, 9, Direction.EAST, Subject.WIDOW);
        c.chestWith(-22, y0, 16, Direction.EAST, List.of(ModItems.document(mirror ? "eleanor_letter_2" : "eleanor_letter"), new ItemStack(ModItems.LAUDANUM.get())));
        c.set(-15, y0, 18, ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, false));
        // Guest bedrooms — west back.
        for (int z : new int[]{-17, -13, -7, -3}) c.bed(-21, y0, z, Blocks.GRAY_BED, Direction.WEST);
        c.barrel(-16, y0, -18, Blueprints.loot("manor_common"));
        // Nursery — east front: a music box and a rocking chair.
        c.bed(20, y0, 15, Blocks.WHITE_BED, Direction.EAST);
        c.stairs(17, y0, 7, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
        c.set(21, y0, 7, Blocks.NOTE_BLOCK.defaultBlockState());
        portrait(c, 22, y0 + 2, 11, Direction.WEST, Subject.LANDSCAPE);
        // Storage room — east middle.
        c.barrel(20, y0, -3, Blueprints.loot("manor_common"));
        c.barrel(21, y0, -3, Blueprints.loot("manor_kitchen"));
        c.set(22, y0 + 4, -9, Blocks.COBWEB.defaultBlockState());
        // Hidden room — east back, walled off. A single torn-wallpaper panel betrays it.
        c.fill(15, y0, -10, 22, y0 + 5, -10, ModBlocks.ASHGRAVE_BOOKSHELF.get().defaultBlockState());
        c.set(18, y0, -10, ModBlocks.ASHGRAVE_WALLPAPER_TORN.get().defaultBlockState());
        c.set(18, y0 + 1, -10, ModBlocks.ASHGRAVE_WALLPAPER_TORN.get().defaultBlockState());
        portrait(c, 18, y0 + 2, -18, Direction.SOUTH, Subject.GUESTS);
        portrait(c, 15, y0 + 2, -15, Direction.EAST, Subject.GUESTS);
        portrait(c, 22, y0 + 2, -15, Direction.WEST, Subject.GUESTS);
        c.set(18, y0, -14, ModBlocks.RITUAL_CANDLE.get().defaultBlockState().setValue(BlockStateProperties.LIT, true));
        c.chestWith(16, y0, -18, Direction.SOUTH, mirror
                ? List.of(ModItems.memory("memory_iris_dream"), ModItems.document("guest_list_2"))
                : List.of(ModItems.memory("memory_first_guests"), ModItems.document("guest_list"), new ItemStack(ModItems.ASHGRAVE_SIGNET.get())));
        // Upper hall cobwebs and a dust-sheeted chair.
        c.set(-12, y0 + 5, 2, Blocks.COBWEB.defaultBlockState());
        c.set(12, y0 + 5, 2, Blocks.COBWEB.defaultBlockState());
    }

    private void roofAndTowers(BuildContext c) {
        // Mansard roof: steep slate slopes, then a flat leaded top.
        for (int k = 0; k <= 8; k++) {
            int y = 15 + k;
            int x1 = -25 + k, x2 = 25 - k, z1 = -21 + k, z2 = 21 - k;
            for (int x = x1; x <= x2; x++) {
                c.stairs(x, y, z1, Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, false);
                c.stairs(x, y, z2, Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH, false);
            }
            for (int z = z1 + 1; z < z2; z++) {
                c.stairs(x1, y, z, Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, false);
                c.stairs(x2, y, z, Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST, false);
            }
        }
        c.fill(-16, 23, -12, 16, 23, 12, slate());
        // Dormer windows on the front slope.
        for (int x = -16; x <= 16; x += 8) {
            c.fill(x - 1, 16, 18, x + 1, 19, 18, planks());
            c.set(x, 17, 19, glass(c));
            c.set(x, 17, 18, glass(c));
        }
        // Chimneys.
        for (int x : new int[]{-18, 18}) {
            c.fill(x, 15, -8, x + 1, 28, -7, brick());
            c.air(x, 27, -8, x, 28, -8);
        }
        // Corner towers with conical spires.
        for (int tx : new int[]{-24, 24}) {
            int tz = 20;
            c.cylinder(tx, 1, tz, 25, 4.2, 3.2, brick());
            c.cylinder(tx, 1, tz, 25, 3.2, 0, air());
            for (int fy : new int[]{0, 7, 14, 21}) c.disc(tx, fy, tz, 3.2, 0, floor());
            for (int y = 2; y < 25; y += 7) {
                c.set(tx + (tx < 0 ? -4 : 4), y + 1, tz, glass(c));
                c.set(tx, y + 1, tz + 4, glass(c));
            }
            for (int k = 0; k < 10; k++) c.disc(tx, 26 + k, tz, Math.max(0.6, 4.6 - k * 0.45), Math.max(0, 3.6 - k * 0.45), slate());
            c.set(tx, 36, tz, Blocks.LIGHTNING_ROD.defaultBlockState());
            // Openings from the corner rooms into the towers.
            doorway(c, tx < 0 ? -22 : 21, 1, 19, 2, true);
            doorway(c, tx < 0 ? -22 : 21, 8, 19, 2, true);
        }
    }

    private void porch(BuildContext c) {
        c.fill(-6, 0, 21, 6, 0, 25, ModBlocks.ASHGRAVE_TILES.get().defaultBlockState());
        for (int x : new int[]{-6, -2, 2, 6}) c.fill(x, 1, 25, x, 6, 25, ModBlocks.CRACKED_MARBLE.get().defaultBlockState());
        c.fill(-7, 7, 21, 7, 7, 26, slate());
        for (int x = -6; x <= 6; x++) c.stairs(x, 0, 26, ModBlocks.ASHGRAVE_BRICK_STAIRS.get(), Direction.NORTH, false);
        c.set(-4, 1, 22, mirror ? air() : Blocks.LANTERN.defaultBlockState());
        c.set(4, 1, 22, mirror ? air() : Blocks.LANTERN.defaultBlockState());
        // Iron fence along the lawn edge, broken in places.
        for (int x = -27; x <= 27; x++) {
            if (Math.abs(x) <= 3 || c.chance(0.15f)) continue;
            c.set(x, 1, 29, Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private void basement(BuildContext c) {
        int fy = -7;
        c.fill(-20, fy - 1, -21, 21, -1, -3, brick());
        c.air(-19, fy + 1, -20, 20, -2, -4);
        c.fill(-19, fy, -20, 20, fy, -4, ModBlocks.ASHGRAVE_TILES.get().defaultBlockState());
        // Central corridor and the stairwell landing.
        partition(c, -6, -20, -6, -4, fy + 1);
        partition(c, 5, -20, 5, -4, fy + 1);
        c.air(-1, fy + 1, -13, 1, -2, -4);
        doorway(c, -6, fy + 1, -13, 2, false);
        // Wine cellar (west).
        for (int z = -19; z <= -6; z += 2) c.fill(-19, fy + 1, z, -17, fy + 2, z, Blocks.BARREL.defaultBlockState());
        c.barrel(-10, fy + 1, -19, Blueprints.loot("manor_kitchen"));
        c.set(-12, fy + 1, -8, Blocks.SOUL_LANTERN.defaultBlockState());
        // Iron cage — someone kept something down here.
        c.fill(-14, fy + 1, -16, -10, fy + 4, -16, Blocks.IRON_BARS.defaultBlockState());
        c.fill(-14, fy + 1, -16, -14, fy + 4, -12, Blocks.IRON_BARS.defaultBlockState());
        c.set(-12, fy + 1, -14, Blocks.CHAIN.defaultBlockState());
        // Sealed gate to the east chamber.
        c.air(5, fy + 1, -13, 5, fy + 3, -12);
        BlockState gate = ModBlocks.SEALED_GATE.get().defaultBlockState().setValue(SealedGateBlock.KEY, GateKey.ASHGRAVE);
        c.fill(5, fy + 1, -13, 5, fy + 3, -12, gate);
        c.set(-1, fy + 1, -4, Blocks.SOUL_LANTERN.defaultBlockState());
        c.set(1, fy + 1, -4, Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private void riftChamber(BuildContext c) {
        int fy = -7;
        // Rune circle on the floor.
        c.disc(13, fy, -12, 5.5, 4.6, ModBlocks.RIFT_FRAME.get().defaultBlockState());
        c.set(13, fy, -12, ModBlocks.RIFT_FRAME.get().defaultBlockState());
        // Vertical portal frame against the east wall.
        BlockState frame = ModBlocks.RIFT_FRAME.get().defaultBlockState();
        c.fill(19, fy + 1, -15, 19, fy + 6, -15, frame);
        c.fill(19, fy + 1, -10, 19, fy + 6, -10, frame);
        c.fill(19, fy + 6, -15, 19, fy + 6, -10, frame);
        c.fill(19, fy, -15, 19, fy, -10, frame);
        c.air(19, fy + 1, -14, 19, fy + 5, -11);
        c.fill(20, fy + 1, -15, 20, fy + 6, -10, brick());
        for (int[] p : new int[][]{{9, -17}, {9, -7}, {17, -17}, {17, -7}}) c.set(p[0], fy + 1, p[1], ModBlocks.RITUAL_CANDLE.get().defaultBlockState());
        c.chestWith(7, fy + 1, -18, Direction.SOUTH, List.of(ModItems.document("rift_notes"), new ItemStack(ModItems.BANDAGE.get(), 2)));
        portrait(c, 7, fy + 3, -20, Direction.SOUTH, Subject.STORM);
    }

    /** Fills the portal opening — called by the story when the rift wakes. */
    public static void openRift(BuildContext c) {
        for (int y = -6; y <= -2; y++)
            for (int z = -14; z <= -11; z++) c.set(19, y, z, ModBlocks.RIFT_PORTAL.get().defaultBlockState());
    }

    private void widowCathedral(BuildContext c) {
        int fy = ARENA_CENTER.getY(), cz = ARENA_CENTER.getZ(), r = ARENA_RADIUS;
        // The chamber: a vaulted ellipse of cathedral stone.
        for (int y = fy - 1; y <= fy + 16; y++) {
            double t = (y - fy) / 16.0;
            double radius = r + 2 - Math.max(0, t - 0.55) * 14;
            c.disc(0, y, cz, radius + 1.2, Math.max(0, radius), ModBlocks.CATHEDRAL_BRICKS.get().defaultBlockState());
            if (y >= fy && y < fy + 16) c.disc(0, y, cz, Math.max(0, radius), 0, air());
        }
        c.disc(0, fy + 16, cz, 10, 0, ModBlocks.CATHEDRAL_STONE.get().defaultBlockState());
        // Floor: checkered marble with a ring of runes.
        for (int x = -r - 2; x <= r + 2; x++)
            for (int z = cz - r - 2; z <= cz + r + 2; z++) {
                double d = Math.sqrt(x * x + (z - cz) * (z - cz));
                if (d > r + 2) continue;
                c.set(x, fy - 1, z, ((x + z) & 1) == 0 ? ModBlocks.CRACKED_MARBLE.get().defaultBlockState() : ModBlocks.ASHGRAVE_TILES.get().defaultBlockState());
            }
        c.disc(0, fy - 1, cz, 6.5, 5.6, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState());
        c.air(-2, fy, cz + r - 1, 2, fy + 3, cz + r + 3);
        // Pillars.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            int px = (int) Math.round(Math.cos(a) * (r - 1)), pz = cz + (int) Math.round(Math.sin(a) * (r - 1));
            if (pz > cz + r - 4 && Math.abs(px) < 4) continue; // keep the entrance open
            c.fill(px, fy, pz, px, fy + 12, pz, ModBlocks.CATHEDRAL_PILLAR.get().defaultBlockState());
        }
        // Candelabras — the core mechanic of the Widow fight.
        for (int[] p : ARENA_CANDELABRA) c.set(p[0], fy, cz + p[1], ModBlocks.CANDELABRA.get().defaultBlockState().setValue(BlockStateProperties.LIT, false));
        // Dais and throne at the far end.
        c.fill(-4, fy, cz - r + 1, 4, fy, cz - r + 4, ModBlocks.CATHEDRAL_BRICKS.get().defaultBlockState());
        c.stairs(0, fy + 1, cz - r + 2, ModBlocks.CATHEDRAL_BRICK_STAIRS.get(), Direction.SOUTH, false);
        c.fill(-1, fy + 1, cz - r + 1, 1, fy + 4, cz - r + 1, ModBlocks.CATHEDRAL_PILLAR.get().defaultBlockState());
        portrait(c, 0, fy + 5, cz - r, Direction.SOUTH, Subject.WIDOW);
        // Broken pews near the walls.
        for (int x = -10; x <= 10; x += 4) {
            if (Math.abs(x) < 3) continue;
            c.stairs(x, fy, cz + 8, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
            c.stairs(x + 1, fy, cz + 8, ModBlocks.ASHGRAVE_PLANK_STAIRS.get(), Direction.SOUTH, false);
        }
        // A single place-setting on a small table: the Widow is expecting guests.
        c.set(8, fy, cz - 6, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.slab(8, fy + 1, cz - 6, ModBlocks.ASHGRAVE_PLANK_SLAB.get(), false);
        c.set(8, fy + 2, cz - 6, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, false));
        c.set(0, fy - 1, cz, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState().setValue(RuneBlock.AWAKENED, true));
        // Descent: a long stair from the basement's north wall down to the arena.
        for (int i = 0; i < 12; i++) {
            int z = -20 - i, y = -8 - i;
            c.fill(-3, y - 1, z, 3, y + 5, z, brick());
            c.air(-2, y + 1, z, 2, y + 4, z);
            for (int x = -2; x <= 2; x++) c.stairs(x, y, z, ModBlocks.ASHGRAVE_BRICK_STAIRS.get(), Direction.SOUTH, false);
            if (i % 4 == 2) c.set(-2, y + 3, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }
        c.air(-1, -6, -20, 1, -2, -20);
        // Chandelier ring of chains hanging from the vault.
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            int x = (int) Math.round(Math.cos(a) * 5), z = cz + (int) Math.round(Math.sin(a) * 5);
            c.fill(x, fy + 9, z, x, fy + 15, z, Blocks.CHAIN.defaultBlockState());
        }
    }

    private void mirrorDressing(BuildContext c) {
        // Decay: holes in floors and walls, ash drifts, cobwebs. Floating furniture in the hall.
        c.decay(-23, 8, -19, 23, 13, 19, 0.04f, air());
        c.decay(-24, 15, -21, 24, 23, 21, 0.10f, air());
        c.decay(-23, 1, -19, 23, 1, 19, 0.02f, Blocks.COBWEB.defaultBlockState());
        for (int i = 0; i < 9; i++) {
            int x = -6 + c.random.nextInt(13), z = 7 + c.random.nextInt(11), y = 3 + c.random.nextInt(7);
            BlockState s = c.pick(List.of(ModBlocks.ASHGRAVE_PLANK_STAIRS.get().defaultBlockState(), Blocks.DARK_OAK_FENCE.defaultBlockState(),
                    ModBlocks.ASHGRAVE_BOOKSHELF.get().defaultBlockState(), ModBlocks.CANDELABRA.get().defaultBlockState()));
            c.set(x, y, z, s);
        }
        // Dead trees grow through the dining room.
        c.fill(-18, 1, 15, -18, 13, 15, ModBlocks.DEADWOOD_LOG.get().defaultBlockState());
        c.air(-18, 7, 15, -18, 7, 15);
        c.set(-18, 7, 15, ModBlocks.DEADWOOD_LOG.get().defaultBlockState());
        // Vigil lantern on the lawn — the first checkpoint.
        c.set(4, 1, 28, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
        c.chestWith(-4, 1, 28, Direction.SOUTH, List.of(new ItemStack(ModItems.BANDAGE.get(), 4), new ItemStack(ModItems.RITUAL_CANDLE_ITEM.get(), 3),
                ModItems.document("mara_note"), new ItemStack(Items.BREAD, 6)));
    }

    private void portrait(BuildContext c, int x, int y, int z, Direction facing, Subject subject) {
        c.set(x, y, z, ModBlocks.PORTRAIT.get().defaultBlockState().setValue(PortraitBlock.FACING, facing).setValue(PortraitBlock.SUBJECT, subject));
    }
}
