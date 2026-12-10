package com.nightmarestorm.block;

import com.nightmarestorm.core.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Conductor of storm-glass. In the Stormbringer's first phase the boss is only vulnerable after
 * its own lightning is lured into a spire, which charges it; charged spires discharge into the boss.
 */
public class StormSpireBlock extends Block {
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

    public StormSpireBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(CHARGED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(CHARGED); }

    public static void charge(ServerLevel level, BlockPos pos, boolean charged) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof StormSpireBlock) {
            level.setBlock(pos, s.setValue(CHARGED, charged), 3);
            if (!charged) return;
            level.scheduleTick(pos, s.getBlock(), 20 * 12);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGED)) level.setBlock(pos, state.setValue(CHARGED, false), 3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(CHARGED)) {
            for (int i = 0; i < 2; i++) level.addParticle(ModParticles.SPARK.get(), pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.05, 0);
        } else if (r.nextInt(20) == 0) {
            level.addParticle(ModParticles.STORM_STREAK.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0.05, 0);
        }
    }
}
