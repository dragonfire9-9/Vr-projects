package dev.zenith.client.module.modules.misc;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiToggle extends Module {
    public ClickGuiToggle() {
        super("ClickGUI", "Open the click GUI", Category.MISC);
        keyBind.set(GLFW.GLFW_KEY_RIGHT_SHIFT);
        setDrawn(false);
    }
    @Override protected void onEnable() {
        super.onEnable();
        ZenithClient.CLICK_GUI.open();
        setEnabled(false);
    }
}
