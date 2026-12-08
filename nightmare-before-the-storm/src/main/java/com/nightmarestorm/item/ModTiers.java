package com.nightmarestorm.item;

import com.nightmarestorm.core.ModItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/** Material tiers for the Otherworld's weapons. */
public final class ModTiers {
    public static final SimpleTier CEREMONIAL = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 900, 7f, 2f, 18, () -> Ingredient.of(Items.GOLD_INGOT));
    public static final SimpleTier CORRUPTED = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1400, 8f, 3f, 10, () -> Ingredient.of(ModItems.FRAGMENT_OF_ASH.get()));
    public static final SimpleTier WRAITHBONE = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 700, 6f, 2f, 14, () -> Ingredient.of(Items.BONE_BLOCK));
    public static final SimpleTier RELIC = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 6f, 4f, 8, () -> Ingredient.of(Items.IRON_BLOCK));

    private ModTiers() {}
}
