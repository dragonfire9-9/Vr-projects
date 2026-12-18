package dev.zenith.client.module;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.event.events.TickEvent;
import dev.zenith.client.module.setting.KeySetting;
import dev.zenith.client.module.setting.Setting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled;
    private boolean drawn = true;

    public final KeySetting keyBind = new KeySetting("Keybind", "Toggle key", GLFW.GLFW_KEY_UNKNOWN);
    private final List<Setting<?>> settings = new ArrayList<>();

    private final Consumer<TickEvent> tickHandler = this::onTickInternal;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
        addSetting(keyBind);
    }

    protected final <T extends Setting<?>> T addSetting(T s) { settings.add(s); return s; }
    public List<Setting<?>> getSettings() { return settings; }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public boolean isDrawn() { return drawn; }
    public void setDrawn(boolean d) { this.drawn = d; }

    public void toggle() { setEnabled(!enabled); }

    public final void setEnabled(boolean v) {
        if (enabled == v) return;
        enabled = v;
        try {
            if (enabled) onEnable(); else onDisable();
        } catch (Throwable t) {
            ZenithClient.LOG.error("Module {} failed to {}: ", name, (v ? "enable" : "disable"), t);
            enabled = false;
        }
    }

    protected void onEnable() {
        ZenithClient.EVENT_BUS.subscribe(TickEvent.class, tickHandler);
    }

    protected void onDisable() {
        ZenithClient.EVENT_BUS.unsubscribe(TickEvent.class, tickHandler);
    }

    private void onTickInternal(TickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.player == null || mc.world == null) return;
        try { onTick(); } catch (Throwable t) { ZenithClient.LOG.warn("tick threw in {}: ", name, t); }
    }

    protected void onTick() {}

    public String getInfo() { return null; }
}
