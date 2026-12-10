package com.nightmarestorm.events;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.entity.creature.NightmareMonster;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Creatures that fear light recoil from a lightning flash near them (the client draws the same flash). */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class LightReactions {
    public static final double FLASH_RADIUS = 28;

    @SubscribeEvent
    public static void lightning(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof LightningBolt bolt)) return;
        for (NightmareMonster m : e.getLevel().getEntitiesOfClass(NightmareMonster.class, new AABB(bolt.blockPosition()).inflate(FLASH_RADIUS))) {
            m.brain().flinch(100);
        }
    }

    private LightReactions() {}
}
