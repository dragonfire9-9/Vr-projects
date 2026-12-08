package com.nightmarestorm.client.lobby;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.ui.GlitchButton;
import com.nightmarestorm.client.ui.ScreenCapture;
import com.nightmarestorm.client.ui.TearTransitionScreen;
import com.nightmarestorm.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Wires the lobby client into the game: the title and pause screens, world entry/exit, and the heartbeat. */
@EventBusSubscriber(modid = NightmareStorm.MODID, value = Dist.CLIENT)
public final class LobbyEvents {
    private static final ScreenCapture TITLE_CAPTURE = new ScreenCapture("title");

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) { LobbySession.tick(); }

    @SubscribeEvent
    public static void loggingIn(ClientPlayerNetworkEvent.LoggingIn e) { LobbySession.onWorldJoined(); }

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        // Also fired by the disconnect() that precedes loading a world, with no player yet: not a real exit.
        if (e.getPlayer() != null) LobbySession.onWorldLeft();
    }

    /** Fires on the integrated server's thread when someone arrives in the host's world. */
    @SubscribeEvent
    public static void playerJoined(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) LobbySession.vetLogin(sp);
    }

    @SubscribeEvent
    public static void screenInit(ScreenEvent.Init.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getScreen() instanceof TitleScreen title && ClientConfig.GLITCH_BUTTON.get()) {
            // Bottom-left, just above the version line.
            e.addListener(new GlitchButton(0, title.height - 24, () -> {
                TITLE_CAPTURE.capture();
                mc.setScreen(new TearTransitionScreen(TITLE_CAPTURE, new LobbyScreen(title)));
            }));
        } else if (e.getScreen() instanceof PauseScreen pause && pause.showsPauseMenu()
                && (mc.getSingleplayerServer() != null || LobbySession.current() != null)) {
            Component label = Component.translatable(LobbySession.current() != null ? "lobby.nightmarestorm.pause.lobby" : "lobby.nightmarestorm.pause.open");
            e.addListener(Button.builder(label, b -> mc.setScreen(LobbyScreen.hostingCurrentWorld(pause)))
                    .bounds(4, pause.height - 24, 98, 20).build());
        }
    }

    private LobbyEvents() {}
}
