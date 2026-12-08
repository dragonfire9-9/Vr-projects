package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.entity.boss.HollowKing;
import com.nightmarestorm.entity.boss.Stormbringer;
import com.nightmarestorm.entity.boss.Widow;
import com.nightmarestorm.entity.boss.WidowReflection;
import com.nightmarestorm.entity.creature.CrimsonHound;
import com.nightmarestorm.entity.creature.GloamCrawler;
import com.nightmarestorm.entity.creature.HollowSquire;
import com.nightmarestorm.entity.creature.HollowVillager;
import com.nightmarestorm.entity.creature.Shade;
import com.nightmarestorm.entity.creature.StormWraith;
import com.nightmarestorm.entity.creature.Watcher;
import com.nightmarestorm.entity.npc.FriendEntity;
import com.nightmarestorm.entity.projectile.BossProjectile;
import com.nightmarestorm.entity.projectile.LumenBolt;
import com.nightmarestorm.entity.projectile.ThrownSpear;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Map;
import java.util.function.Supplier;

@EventBusSubscriber(modid = NightmareStorm.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, NightmareStorm.MODID);

    // Creatures
    public static final DeferredHolder<EntityType<?>, EntityType<Watcher>> WATCHER = mob("watcher", Watcher::new, 0.6f, 2.6f, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<HollowVillager>> HOLLOW_VILLAGER = mob("hollow_villager", HollowVillager::new, 0.6f, 1.95f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<GloamCrawler>> GLOAM_CRAWLER = mob("gloam_crawler", GloamCrawler::new, 1.2f, 0.6f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<Shade>> SHADE = mob("shade", Shade::new, 0.7f, 1.8f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonHound>> CRIMSON_HOUND = mob("crimson_hound", CrimsonHound::new, 1.0f, 1.0f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<HollowSquire>> HOLLOW_SQUIRE = mob("hollow_squire", HollowSquire::new, 0.7f, 2.1f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<StormWraith>> STORM_WRAITH = mob("storm_wraith", StormWraith::new, 0.8f, 1.6f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<com.nightmarestorm.entity.creature.Mimic>> MIMIC = ENTITIES.register("mimic",
            () -> EntityType.Builder.of(com.nightmarestorm.entity.creature.Mimic::new, MobCategory.MONSTER).sized(0.6f, 1.8f).eyeHeight(1.62f)
                    .clientTrackingRange(10).build("mimic"));

    // Bosses
    public static final DeferredHolder<EntityType<?>, EntityType<Widow>> WIDOW = boss("widow", Widow::new, 1.4f, 3.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<WidowReflection>> WIDOW_REFLECTION = mob("widow_reflection", WidowReflection::new, 1.4f, 3.2f, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<HollowKing>> HOLLOW_KING = boss("hollow_king", HollowKing::new, 1.4f, 3.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Stormbringer>> STORMBRINGER = boss("stormbringer", Stormbringer::new, 2.6f, 4.4f);

    // Friends
    public static final DeferredHolder<EntityType<?>, EntityType<FriendEntity>> FRIEND = ENTITIES.register("friend",
            () -> EntityType.Builder.<FriendEntity>of(FriendEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(16).build("friend"));

    // Projectiles
    public static final DeferredHolder<EntityType<?>, EntityType<BossProjectile>> BOSS_PROJECTILE = ENTITIES.register("boss_projectile",
            () -> EntityType.Builder.<BossProjectile>of(BossProjectile::new, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(2).build("boss_projectile"));
    public static final DeferredHolder<EntityType<?>, EntityType<LumenBolt>> LUMEN_BOLT = ENTITIES.register("lumen_bolt",
            () -> EntityType.Builder.<LumenBolt>of(LumenBolt::new, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(2).build("lumen_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownSpear>> THROWN_SPEAR = ENTITIES.register("thrown_spear",
            () -> EntityType.Builder.<ThrownSpear>of(ThrownSpear::new, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(20).build("thrown_spear"));

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> mob(String name, EntityType.EntityFactory<T> f, float w, float h, int range) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).clientTrackingRange(range).build(name));
    }

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> boss(String name, EntityType.EntityFactory<T> f, float w, float h) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).fireImmune().clientTrackingRange(12).build(name));
    }

    private static final Map<String, Supplier<? extends EntityType<?>>> STRUCTURE_KINDS = Map.of(
            "watcher", WATCHER, "hollow_villager", HOLLOW_VILLAGER, "gloam_crawler", GLOAM_CRAWLER, "shade", SHADE,
            "crimson_hound", CRIMSON_HOUND, "hollow_squire", HOLLOW_SQUIRE, "storm_wraith", STORM_WRAITH);

    /** Entity kinds blueprints may place. */
    public static EntityType<?> byStructureKind(String kind) {
        Supplier<? extends EntityType<?>> s = STRUCTURE_KINDS.get(kind);
        return s == null ? null : s.get();
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(WATCHER.get(), Watcher.createAttributes().build());
        e.put(HOLLOW_VILLAGER.get(), HollowVillager.createAttributes().build());
        e.put(GLOAM_CRAWLER.get(), GloamCrawler.createAttributes().build());
        e.put(SHADE.get(), Shade.createAttributes().build());
        e.put(CRIMSON_HOUND.get(), CrimsonHound.createAttributes().build());
        e.put(HOLLOW_SQUIRE.get(), HollowSquire.createAttributes().build());
        e.put(STORM_WRAITH.get(), StormWraith.createAttributes().build());
        e.put(MIMIC.get(), com.nightmarestorm.entity.creature.Mimic.createAttributes().build());
        e.put(WIDOW.get(), Widow.createAttributes().build());
        e.put(WIDOW_REFLECTION.get(), WidowReflection.createAttributes().build());
        e.put(HOLLOW_KING.get(), HollowKing.createAttributes().build());
        e.put(STORMBRINGER.get(), Stormbringer.createAttributes().build());
        e.put(FRIEND.get(), FriendEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void spawnPlacements(RegisterSpawnPlacementsEvent e) {
        var op = RegisterSpawnPlacementsEvent.Operation.REPLACE;
        e.register(WATCHER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, op);
        e.register(HOLLOW_VILLAGER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, op);
        e.register(GLOAM_CRAWLER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, op);
        e.register(CRIMSON_HOUND.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, op);
        e.register(HOLLOW_SQUIRE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, op);
        e.register(SHADE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules, op);
        e.register(STORM_WRAITH.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules, op);
    }

    private ModEntities() {}
}
