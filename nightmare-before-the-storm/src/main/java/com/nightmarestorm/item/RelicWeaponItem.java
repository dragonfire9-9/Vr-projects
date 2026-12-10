package com.nightmarestorm.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Base for the mod's melee weapons. {@link #bonusVsOtherworld()} is applied by WeaponEvents
 * against entities tagged {@code nightmarestorm:otherworldly}.
 */
public class RelicWeaponItem extends SwordItem {
    private final float bonusVsOtherworld;

    public RelicWeaponItem(Tier tier, Properties props, float bonusVsOtherworld) {
        super(tier, props);
        this.bonusVsOtherworld = bonusVsOtherworld;
    }

    public float bonusVsOtherworld() { return bonusVsOtherworld; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.append(stack, tooltip, flag);
    }
}
