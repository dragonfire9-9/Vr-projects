package com.nightmarestorm.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Standard tooltip for every mod item: a functional description (grey), and — with Shift held —
 * an italic lore passage. Keys: item.nightmarestorm.NAME.desc / .lore
 */
public final class Lore {
    public static void append(ItemStack stack, List<Component> tooltip, TooltipFlag flag) {
        String base = stack.getItem().getDescriptionId();
        tooltip.add(Component.translatable(base + ".desc").withStyle(ChatFormatting.GRAY));
        if (com.nightmarestorm.core.ClientBridge.get().shiftDown()) {
            tooltip.add(Component.translatable(base + ".lore").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("tooltip.nightmarestorm.shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private Lore() {}
}
