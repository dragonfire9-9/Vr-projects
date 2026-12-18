package dev.zenith.client.module;

import dev.zenith.client.module.modules.combat.AutoCrystal;
import dev.zenith.client.module.modules.combat.AutoMace;
import dev.zenith.client.module.modules.combat.Triggerbot;
import dev.zenith.client.module.modules.misc.ClickGuiToggle;
import dev.zenith.client.module.modules.misc.HudToggle;
import dev.zenith.client.module.modules.movement.Sprint;
import dev.zenith.client.module.modules.player.NoFall;
import dev.zenith.client.module.modules.visual.Fullbright;
import dev.zenith.client.module.modules.visual.XRay;
import dev.zenith.client.module.modules.anticheat.ServerCompat;

import java.util.*;
import java.util.stream.Collectors;

public final class ModuleManager {
    private final Map<Class<? extends Module>, Module> modules = new LinkedHashMap<>();

    public void registerDefaults() {
        register(new AutoCrystal());
        register(new AutoMace());
        register(new Triggerbot());
        register(new XRay());
        register(new Fullbright());
        register(new Sprint());
        register(new NoFall());
        register(new ServerCompat());
        register(new ClickGuiToggle());
        register(new HudToggle());
    }

    public void register(Module m) { modules.put(m.getClass(), m); }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> cls) { return (T) modules.get(cls); }
    public Module getByName(String n) {
        for (Module m : modules.values()) if (m.getName().equalsIgnoreCase(n)) return m;
        return null;
    }
    public Collection<Module> getAll() { return modules.values(); }

    public List<Module> byCategory(Category c) {
        return modules.values().stream().filter(m -> m.getCategory() == c).collect(Collectors.toList());
    }

    public List<Module> enabled() {
        return modules.values().stream().filter(Module::isEnabled).collect(Collectors.toList());
    }

    public void onKey(int key) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN) return;
        for (Module m : modules.values()) {
            if (m.keyBind.get() == key) m.toggle();
        }
    }
}
