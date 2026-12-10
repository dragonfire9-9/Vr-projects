package com.nightmarestorm.item;

import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ancient Lantern: real carried light (via invisible light anchors) that sways with the
 * player's movement, gutters near the supernatural, and — when raised — drives back creatures
 * that fear light (crawlers, shades).
 */
public class AncientLanternItem extends LoreItem {
    public AncientLanternItem(Properties props) { super(props); }

    @Override public int getUseDuration(ItemStack stack, LivingEntity e) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BLOCK; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (!level.isClientSide) level.playSound(null, player.blockPosition(), ModSounds.LANTERN_SWING.get(), SoundSource.PLAYERS, 0.7f, 1.2f);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    /** Is this player holding a lantern aloft? Creatures that fear light check this. */
    public static boolean isRaised(Player p) {
        return p.isUsingItem() && p.getUseItem().getItem() instanceof AncientLanternItem;
    }

    public static boolean isCarrying(Player p) {
        return p.getMainHandItem().getItem() instanceof AncientLanternItem || p.getOffhandItem().getItem() instanceof AncientLanternItem;
    }

    /** Server tick: keep a light anchor at head height while the lantern is held. */
    public static void tickLight(Player p) {
        if (!(p.level() instanceof ServerLevel level) || !isCarrying(p) || p.tickCount % 4 != 0) return;
        BlockPos head = BlockPos.containing(p.getX(), p.getEyeY(), p.getZ());
        for (BlockPos pos : new BlockPos[]{head, head.below(), head.above()}) {
            BlockState s = level.getBlockState(pos);
            if (s.is(ModBlocks.LIGHT_ANCHOR.get())) return;
            if (s.isAir()) {
                level.setBlock(pos, ModBlocks.LIGHT_ANCHOR.get().defaultBlockState(), 3);
                return;
            }
        }
    }
}
