package com.nightmarestorm.item;

import com.nightmarestorm.core.ModDataComponents;
import com.nightmarestorm.story.Cinematics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A Sealed Memory: shattering it plays a flashback cinematic. Consumed on use. */
public class MemoryItem extends LoreItem {
    public MemoryItem(Properties props) { super(props, true); }

    public static String id(ItemStack stack) {
        String id = stack.get(ModDataComponents.MEMORY.get());
        return id == null ? "memory_first_guests" : id;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("memory.nightmarestorm." + id(stack) + ".title");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            Cinematics.play(sp, id(stack), sp.position(), sp.getYRot());
            if (!sp.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
