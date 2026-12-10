package com.nightmarestorm.client;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.cine.CinematicPlayer;
import com.nightmarestorm.client.gui.GameOverScreen;
import com.nightmarestorm.client.gui.NightmareDeathScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Swaps in the campaign's death screen, and brings up GAME OVER once the party is out of lives. */
@EventBusSubscriber(modid = NightmareStorm.MODID, value = Dist.CLIENT)
public final class LifeEvents {
    @SubscribeEvent
    public static void opening(ScreenEvent.Opening e) {
        if (!(e.getNewScreen() instanceof DeathScreen ds) || ds instanceof NightmareDeathScreen) return;
        if (!ClientState.livesCount() && !ClientState.gameOver) return;
        Component cause = null;
        try { cause = ObfuscationReflectionHelper.getPrivateValue(DeathScreen.class, ds, "causeOfDeath"); }
        catch (RuntimeException ignored) {}
        e.setNewScreen(new NightmareDeathScreen(cause));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientState.gameOver && !GameOverScreen.dismissed && mc.screen == null && mc.player != null
                && mc.player.isAlive() && !CinematicPlayer.active()) {
            mc.setScreen(new GameOverScreen());
        }
    }

    private LifeEvents() {}
}
