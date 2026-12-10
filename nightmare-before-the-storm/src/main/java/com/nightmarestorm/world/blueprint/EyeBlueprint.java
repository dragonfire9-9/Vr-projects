package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.block.GateKey;
import com.nightmarestorm.block.SealedGateBlock;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Eye of the Storm: a circular arena of storm basalt and storm glass, ringed by conductor spires. */
public final class EyeBlueprint implements Blueprint {
    public static final int ARENA_RADIUS = 40;
    public static final int SPIRE_RADIUS = 28;
    public static final int SPIRE_HEIGHT = 6;
    public static final BlockPos GATE = new BlockPos(-46, 1, 0);
    public static final int[][] SPIRES = new int[6][];
    static {
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + Math.PI / 6;
            SPIRES[i] = new int[]{(int) Math.round(Math.cos(a) * SPIRE_RADIUS), (int) Math.round(Math.sin(a) * SPIRE_RADIUS)};
        }
    }

    @Override public int[] bounds() { return new int[]{-62, -8, -56, 56, 30, 56}; }

    @Override
    public void build(BuildContext c) {
        BlockState basalt = ModBlocks.STORM_BASALT.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState glass = ModBlocks.STORM_GLASS.get().defaultBlockState();
        c.air(-55, 1, -55, 55, 28, 55);
        // Arena floor: basalt with a storm-glass spiral of three arms.
        for (int x = -50; x <= 50; x++)
            for (int z = -50; z <= 50; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 50) continue;
                c.fill(x, -6, z, x, -1, z, basalt);
                BlockState top = basalt;
                double ang = Math.atan2(z, x);
                double spiral = (ang * 3 + d * 0.18) % (Math.PI * 2);
                if (spiral < 0) spiral += Math.PI * 2;
                if (d <= ARENA_RADIUS && spiral < 0.35 && d > 4) top = glass;
                if (d > ARENA_RADIUS + 1) top = c.chance(0.4f) ? ModBlocks.ASHEN_DIRT.get().defaultBlockState() : basalt;
                c.set(x, 0, z, top);
            }
        // The Heart: an altar of runes at the centre.
        c.disc(0, 0, 0, 4.5, 3.6, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState());
        c.disc(0, 0, 0, 2.2, 0, glass);
        // Conductor spires.
        for (int[] s : SPIRES) {
            c.fill(s[0], 1, s[1], s[0], SPIRE_HEIGHT - 1, s[1], basalt);
            c.set(s[0], SPIRE_HEIGHT, s[1], ModBlocks.STORM_SPIRE.get().defaultBlockState());
            for (Direction d : Direction.Plane.HORIZONTAL) c.stairs(s[0] + d.getStepX(), 1, s[1] + d.getStepZ(), Blocks.POLISHED_BLACKSTONE_STAIRS, d.getOpposite(), false);
        }
        // Ring wall with a single sealed archway facing west (toward the journey).
        for (int y = 1; y <= 7; y++) c.disc(0, y, 0, 47.6, 45.8, y > 5 && c.chance(0.4f) ? Blocks.AIR.defaultBlockState() : basalt);
        c.air(-48, 1, -3, -45, 6, 3);
        BlockState gate = ModBlocks.SEALED_GATE.get().defaultBlockState().setValue(SealedGateBlock.KEY, GateKey.STORM);
        c.fill(-46, 1, -2, -46, 5, 2, gate);
        c.fill(-47, 6, -3, -45, 7, 3, ModBlocks.CARVED_CATHEDRAL_STONE.get().defaultBlockState());
        // Broken outer colonnade.
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            int x = (int) Math.round(Math.cos(a) * 52), z = (int) Math.round(Math.sin(a) * 52);
            int h = 3 + c.random.nextInt(14);
            c.fill(x, 1, z, x, h, z, basalt);
            if (c.chance(0.5f)) c.set(x, h + 1, z, glass);
        }
        // Approach: vigil lantern and supplies by the gate.
        c.set(-54, 1, 4, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
        c.chestWith(-54, 1, -4, Direction.EAST, List.of(new ItemStack(ModItems.BANDAGE.get(), 4), new ItemStack(ModItems.SPLINT.get(), 2),
                new ItemStack(ModItems.LAUDANUM.get(), 2), new ItemStack(ModItems.HOLY_WATER.get(), 2), new ItemStack(ModItems.LUMEN_BOLT.get(), 24),
                ModItems.document("mara_last_note")));
    }
}
