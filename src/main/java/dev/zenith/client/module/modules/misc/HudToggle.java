package dev.zenith.client.module.modules.misc;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;

public final class HudToggle extends Module {
    public HudToggle() {
        super("HUD", "Master toggle for the HUD overlay", Category.MISC);
        setEnabled(true);
    }
}
