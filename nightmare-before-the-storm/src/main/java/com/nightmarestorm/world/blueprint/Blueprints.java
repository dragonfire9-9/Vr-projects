package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.world.RegionMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashMap;
import java.util.Map;

/** Registry of code blueprints by id (referenced from structure JSON and story code). */
public final class Blueprints {
    private static final Map<String, Blueprint> BY_ID = new HashMap<>();
    private static final Map<String, BlockPos> LANDMARKS = new HashMap<>();

    public static final Blueprint ASHGRAVE_MANOR = reg("ashgrave_manor", new ManorBlueprint(false), null);
    public static final Blueprint MIRROR_MANOR = reg("mirror_manor", new ManorBlueprint(true), RegionMap.MIRROR_MANOR);
    public static final Blueprint ARRIVAL = reg("arrival", new SmallBlueprints.Arrival(), RegionMap.ARRIVAL);
    public static final Blueprint FOREST_CAMP = reg("forest_camp", new SmallBlueprints.Camp(), null);
    public static final Blueprint FOREST_RUIN = reg("forest_ruin", new SmallBlueprints.Ruin(), null);
    public static final Blueprint DROWNED_VILLAGE = reg("drowned_village", new DrownedVillageBlueprint(), RegionMap.DROWNED_VILLAGE);
    public static final Blueprint DROWNED_HOUSE = reg("drowned_house", new SmallBlueprints.DrownedHouse(), null);
    public static final Blueprint HOLLOW_CATHEDRAL = reg("hollow_cathedral", new CathedralBlueprint(), RegionMap.CATHEDRAL);
    public static final Blueprint OBSERVATORY = reg("observatory", new SmallBlueprints.Observatory(), RegionMap.OBSERVATORY);
    public static final Blueprint CRIMSON_OBELISK = reg("crimson_obelisk", new SmallBlueprints.Obelisk(), null);
    public static final Blueprint EYE_OF_THE_STORM = reg("eye_of_the_storm", new EyeBlueprint(), RegionMap.EYE);

    private static Blueprint reg(String id, Blueprint bp, BlockPos landmark) {
        BY_ID.put(id, bp);
        if (landmark != null) LANDMARKS.put(id, landmark);
        return bp;
    }

    public static Blueprint get(String id) { return BY_ID.get(id); }
    public static BlockPos landmarkFor(String id) { return LANDMARKS.getOrDefault(id, BlockPos.ZERO); }

    public static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, NightmareStorm.id("chests/" + path));
    }

    private Blueprints() {}
}
