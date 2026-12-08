package com.nightmarestorm.events;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModTags;
import com.nightmarestorm.item.AncientLanternItem;
import com.nightmarestorm.item.RelicWeaponItem;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Relic weapons bite harder into Otherworld flesh; the Ancient Lantern carries real light. */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class WeaponEvents {
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof Player p) || e.getSource().getDirectEntity() != p) return;
        if (p.getMainHandItem().getItem() instanceof RelicWeaponItem relic && e.getEntity().getType().is(ModTags.OTHERWORLDLY)) {
            e.setAmount(e.getAmount() * (1f + relic.bonusVsOtherworld()));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post e) {
        if (!e.getEntity().level().isClientSide) AncientLanternItem.tickLight(e.getEntity());
    }

    private WeaponEvents() {}
}
