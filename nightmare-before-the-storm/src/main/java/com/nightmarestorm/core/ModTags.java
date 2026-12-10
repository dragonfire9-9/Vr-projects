package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public final class ModTags {
    public static final TagKey<EntityType<?>> OTHERWORLDLY = TagKey.create(Registries.ENTITY_TYPE, NightmareStorm.id("otherworldly"));
    public static final TagKey<Item> BLESSED_WEAPONS = TagKey.create(Registries.ITEM, NightmareStorm.id("blessed_weapons"));
    public static final TagKey<DamageType> BLESSED_DAMAGE = TagKey.create(Registries.DAMAGE_TYPE, NightmareStorm.id("blessed"));

    private ModTags() {}
}
