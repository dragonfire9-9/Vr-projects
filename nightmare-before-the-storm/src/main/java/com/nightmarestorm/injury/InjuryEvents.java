package com.nightmarestorm.injury;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.block.RitualCandleBlock;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.PlayerNightmareData;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.PlayerSyncPayload;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.story.CampaignData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Event wiring for the injury system. */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class InjuryEvents {

    /** The camera is not the player's during a cinematic, so nothing may hurt them while it plays. */
    @SubscribeEvent
    public static void onIncoming(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && ModAttachments.of(sp).cinematicTicks > 0
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        InjuryInflictor inflictor = direct instanceof InjuryInflictor d ? d : attacker instanceof InjuryInflictor a ? a : null;
        if (inflictor != null) {
            Injuries.apply(victim, inflictor.injuryFor(victim, event.getNewDamage()), event.getNewDamage());
        }
        if (victim instanceof ServerPlayer sp && event.getNewDamage() >= 3f) {
            ModNetwork.fx(sp, ScreenFxPayload.FLASH_RED, Math.min(1f, event.getNewDamage() / 12f), 10);
            ModAttachments.of(sp).addDread(event.getNewDamage() * 1.5f);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity e = event.getEntity();
        float mult = 1f;
        if (e.hasEffect(ModEffects.BLEEDING)) mult *= 0.5f;
        if (e.hasEffect(ModEffects.HEXED)) mult *= 0.6f;
        event.setAmount(event.getAmount() * mult);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.hasEffect(ModEffects.SEALED) && !(event.getItemStack().getItem() instanceof com.nightmarestorm.item.MedicalItem)) {
            event.setCanceled(true);
            if (!player.level().isClientSide) player.displayClientMessage(Component.translatable("injury.nightmarestorm.sealed").withStyle(ChatFormatting.GOLD), true);
        } else if (event.getHand() == InteractionHand.OFF_HAND && ModAttachments.of(player).isSevered(Limb.LEFT_ARM)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (Injuries.sprintBlocked(player) && player.isSprinting()) player.setSprinting(false);
        if (!(player instanceof ServerPlayer sp)) return;
        PlayerNightmareData data = ModAttachments.of(sp);
        Injuries.tickLimbs(sp, data);
        if (data.cinematicTicks > 0) data.cinematicTicks--;
        // Warmth of a ritual candle slowly clears distortion and terror.
        if (sp.tickCount % 40 == 0 && (sp.hasEffect(ModEffects.DISTORTED) || sp.hasEffect(ModEffects.TERROR))
                && RitualCandleBlock.isWarded(sp.level(), sp.blockPosition())) {
            sp.removeEffect(ModEffects.DISTORTED);
            sp.removeEffect(ModEffects.TERROR);
        }
        if (data.dirty || sp.tickCount % 100 == 0) sync(sp);
    }

    public static void sync(ServerPlayer sp) {
        PlayerNightmareData data = ModAttachments.of(sp);
        data.dirty = false;
        CompoundTag tag = data.syncTag();
        tag.put("campaign", CampaignData.get(sp.server.overworld()).clientView(sp));
        ModNetwork.send(sp, new PlayerSyncPayload(tag));
    }

    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer sp) sync(sp); }
    @SubscribeEvent public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer sp) sync(sp); }
    @SubscribeEvent public static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer sp) sync(sp); }

    private InjuryEvents() {}
}
