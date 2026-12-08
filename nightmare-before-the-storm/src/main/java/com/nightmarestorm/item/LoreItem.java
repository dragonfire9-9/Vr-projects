package com.nightmarestorm.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Plain item with description + lore tooltip. Base for most mod items. */
public class LoreItem extends Item {
    private final boolean foil;

    public LoreItem(Properties props) { this(props, false); }

    public LoreItem(Properties props, boolean foil) {
        super(props);
        this.foil = foil;
    }

    @Override public boolean isFoil(ItemStack stack) { return foil || super.isFoil(stack); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.append(stack, tooltip, flag);
    }
}
