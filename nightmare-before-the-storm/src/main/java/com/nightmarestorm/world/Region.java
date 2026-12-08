package com.nightmarestorm.world;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** The five regions of the Otherworld, in journey order. */
public enum Region {
    FOREST("forgotten_forest"), DROWNED("drowned_village"), CATHEDRAL("hollow_cathedral"), CRIMSON("crimson_expanse"), EYE("eye_of_the_storm");

    public final String id;
    public final ResourceKey<Biome> biome;

    Region(String id) {
        this.id = id;
        this.biome = ResourceKey.create(Registries.BIOME, NightmareStorm.id(id));
    }

    public static Region fromBiome(ResourceKey<Biome> key) {
        for (Region r : values()) if (r.biome.equals(key)) return r;
        return null;
    }
}
