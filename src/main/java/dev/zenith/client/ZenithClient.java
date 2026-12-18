package dev.zenith.client;

import dev.zenith.client.config.ConfigManager;
import dev.zenith.client.event.EventBus;
import dev.zenith.client.event.events.KeyPressEvent;
import dev.zenith.client.event.events.Render2DEvent;
import dev.zenith.client.event.events.TickEvent;
import dev.zenith.client.gui.click.ClickGui;
import dev.zenith.client.gui.hud.HudManager;
import dev.zenith.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZenithClient implements ClientModInitializer {
    public static final String MOD_ID = "zenith";
    public static final String NAME = "Zenith";
    public static final String VERSION = "0.1.0";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    public static final EventBus EVENT_BUS = new EventBus();

    public static ModuleManager MODULES;
    public static ConfigManager CONFIG;
    public static ClickGui CLICK_GUI;
    public static HudManager HUD;

    @Override
    public void onInitializeClient() {
        LOG.info("[{}] starting v{}", NAME, VERSION);

        MODULES = new ModuleManager();
        MODULES.registerDefaults();

        CLICK_GUI = new ClickGui();
        HUD = new HudManager();

        CONFIG = new ConfigManager();
        CONFIG.load();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> EVENT_BUS.post(new TickEvent(TickEvent.Phase.END)));
        ClientTickEvents.START_CLIENT_TICK.register(mc -> EVENT_BUS.post(new TickEvent(TickEvent.Phase.START)));

        HudRenderCallback.EVENT.register((ctx, tick) -> {
            float td = tick.getTickDelta(false);
            Render2DEvent e = new Render2DEvent(ctx, td);
            EVENT_BUS.post(e);
            HUD.render(ctx);
        });

        EVENT_BUS.subscribe(KeyPressEvent.class, e -> MODULES.onKey(e.key));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { CONFIG.save(); } catch (Throwable t) { LOG.warn("save on shutdown failed", t); }
        }));

        LOG.info("[{}] ready. {} modules registered.", NAME, MODULES.getAll().size());
    }
}
