package com.nightmarestorm.block;

import com.nightmarestorm.core.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Braziers that burn with the oaths of the Hollow King's court. While any lit brazier stands in his
 * arena, the King's Oath Ward absorbs damage. Players snuff them by breaking them (they are fragile).
 */
public class OathBrazierBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);

    public OathBrazierBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    /** Snuffing an oath brazier breaks the Hollow King's ward — but the oath burns whoever breaks it. */
    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!state.getValue(LIT)) return net.minecraft.world.InteractionResult.PASS;
        if (level instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.setBlock(pos, state.setValue(LIT, false), 3);
            sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 0.6f);
            sl.sendParticles(ModParticles.CORRUPTED_SMOKE.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.2, 0.3, 0.2, 0.02);
            player.hurt(com.nightmarestorm.core.ModDamageTypes.source(sl, com.nightmarestorm.core.ModDamageTypes.SPECTRAL), 3f);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void setLit(Level level, BlockPos pos, boolean lit) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof OathBrazierBlock && s.getValue(LIT) != lit) level.setBlock(pos, s.setValue(LIT, lit), 3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LIT)) return;
        level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.9, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.03, 0);
        if (r.nextInt(3) == 0) level.addParticle(ModParticles.ASH.get(), pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, 0.04, 0);
    }
}
