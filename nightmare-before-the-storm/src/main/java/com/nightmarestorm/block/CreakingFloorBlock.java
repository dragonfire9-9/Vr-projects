package com.nightmarestorm.block;

import com.nightmarestorm.ai.NoiseEvents;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Old floorboards that groan under weight. Creaks are "heard" by nearby creatures (see NoiseEvents). */
public class CreakingFloorBlock extends Block {
    public CreakingFloorBlock(Properties props) { super(props); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof Player player && !player.isShiftKeyDown()) {
            // Sprinting creaks almost always; walking sometimes; sneaking is silent.
            float chance = player.isSprinting() ? 0.22f : 0.05f;
            if (level.random.nextFloat() < chance) {
                level.playSound(null, pos, ModSounds.FLOOR_CREAK.get(), SoundSource.BLOCKS, 0.6f, 0.75f + level.random.nextFloat() * 0.4f);
                NoiseEvents.emit(level, pos.above(), player.isSprinting() ? 14 : 8, player);
            }
        }
        super.stepOn(level, pos, state, entity);
    }
}
