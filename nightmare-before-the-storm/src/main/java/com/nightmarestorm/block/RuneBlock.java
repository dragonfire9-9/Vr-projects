package com.nightmarestorm.block;

import com.nightmarestorm.core.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Carved stone with sigils that "awaken" (glow and shed rune particles) when the story touches them. */
public class RuneBlock extends Block {
    public static final BooleanProperty AWAKENED = BooleanProperty.create("awakened");

    public RuneBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AWAKENED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AWAKENED); }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(AWAKENED) && r.nextInt(4) == 0) {
            level.addParticle(ModParticles.RUNE.get(), pos.getX() + r.nextDouble(), pos.getY() + 1.05, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
        }
    }
}
