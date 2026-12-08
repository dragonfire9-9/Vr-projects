package com.nightmarestorm.world;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.story.CampaignData;
import com.nightmarestorm.story.CampaignDirector;
import com.nightmarestorm.world.blueprint.CathedralBlueprint;
import com.nightmarestorm.world.blueprint.ManorBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * The three boss arenas are dark, enclosed and full of spawnable floor, so the biome's natural
 * spawner fills them faster than a player can walk in: ten Hollow Squires waiting at the cathedral
 * door kill a player before the King has even risen. Natural spawns are refused inside the arenas;
 * the bosses summon their own adds, and creatures still roam everywhere else.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class ArenaSpawnGuard {
    private static final int RADIUS = 60;

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;
        if (e.getLevel().getLevel().dimension() != ModWorldgen.OTHERWORLD) return;
        if (inArena(CampaignData.mirrorManorWorld(ManorBlueprint.ARENA_CENTER), e.getX(), e.getZ())
                || inArena(CampaignData.cathedralWorld(CathedralBlueprint.NAVE_CENTER), e.getX(), e.getZ())
                || inArena(CampaignData.eyeWorld(CampaignDirector.EYE_CENTER_LOCAL), e.getX(), e.getZ())) {
            e.setSpawnCancelled(true);
        }
    }

    private static boolean inArena(BlockPos c, double x, double z) {
        double dx = x - c.getX(), dz = z - c.getZ();
        return dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    private ArenaSpawnGuard() {}
}
