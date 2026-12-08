package com.nightmarestorm.world;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.story.CampaignData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Ashgrave Manor is dark enough for vanilla monsters to spawn inside, and a zombie in the foyer
 * breaks the prologue. Natural and chunk-generation spawns of vanilla monsters are refused within the
 * manor grounds; the mod's own creatures, spawners, eggs and commands are unaffected. Natural spawns
 * already saved inside the grounds (from before the manor rose) are removed as their chunks load.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class ManorSpawnGuard {
    /** Covers the house, towers, lawn and fence line (the blueprint spans about ±28 x, -22..30 z). */
    private static final int RADIUS = 40;

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent e) {
        if (shouldRefuse(e.getEntity(), e.getSpawnType(), e.getLevel().getLevel(), e.getX(), e.getY(), e.getZ())) e.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!e.loadedFromDisk() || !(e.getEntity() instanceof Mob mob) || !(e.getLevel() instanceof ServerLevel level)) return;
        if (shouldRefuse(mob, mob.getSpawnType(), level, mob.getX(), mob.getY(), mob.getZ())) e.setCanceled(true);
    }

    private static boolean shouldRefuse(Mob mob, MobSpawnType type, ServerLevel level, double x, double y, double z) {
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION && type != MobSpawnType.PATROL) return false;
        if (mob.getType().getCategory() != MobCategory.MONSTER || mob.isPersistenceRequired()) return false;
        if (NightmareStorm.MODID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace())) return false;
        if (level.dimension() != Level.OVERWORLD) return false;
        BlockPos o = CampaignData.get(level).manorOrigin;
        return o != null && Math.abs(x - o.getX()) <= RADIUS && Math.abs(z - o.getZ()) <= RADIUS && Math.abs(y - o.getY()) <= 48;
    }

    private ManorSpawnGuard() {}
}
