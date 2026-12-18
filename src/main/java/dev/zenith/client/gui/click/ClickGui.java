package dev.zenith.client.gui.click;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClickGui extends Screen {
    private final Map<Category, Panel> panels = new LinkedHashMap<>();
    private String search = "";
    private boolean open;

    public ClickGui() {
        super(Text.literal("Zenith"));
        int x = 20;
        for (Category c : Category.values()) {
            if (c == Category.SETTINGS) continue;
            panels.put(c, new Panel(c, x, 40, 180));
            x += 200;
        }
    }

    public boolean isOpen() { return open; }
    public void open() {
        MinecraftClient.getInstance().setScreen(this);
        open = true;
    }

    @Override public void close() { open = false; super.close(); }
    @Override public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xB0000000);
        ctx.drawTextWithShadow(textRenderer, "Zenith §7v" + ZenithClient.VERSION, 20, 16, Theme.TEXT);
        ctx.drawTextWithShadow(textRenderer, "§7search: §f" + (search.isEmpty() ? "_" : search), 20, 26, Theme.TEXT_DIM);
        for (Panel p : panels.values()) p.render(ctx, mouseX, mouseY, textRenderer, search);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        for (Panel p : panels.values()) if (p.mouseClicked(mx, my, button, search)) return true;
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        for (Panel p : panels.values()) p.mouseDragged(mx, my, b, dx, dy);
        return super.mouseDragged(mx, my, b, dx, dy);
    }
    @Override public boolean mouseReleased(double mx, double my, int b) {
        for (Panel p : panels.values()) p.mouseReleased(mx, my, b);
        return super.mouseReleased(mx, my, b);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256 /*ESC*/) { close(); return true; }
        if (key == 259 /*BACKSPACE*/ && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1); return true;
        }
        return super.keyPressed(key, scan, mods);
    }
    @Override public boolean charTyped(char ch, int mods) {
        if (Character.isLetterOrDigit(ch) || ch == ' ') { search += ch; return true; }
        return super.charTyped(ch, mods);
    }

    static List<Module> filter(Category c, String q) {
        List<Module> mods = new ArrayList<>(ZenithClient.MODULES.byCategory(c));
        if (q == null || q.isEmpty()) return mods;
        List<Module> out = new ArrayList<>();
        for (Module m : mods) if (m.getName().toLowerCase().contains(q.toLowerCase())) out.add(m);
        return out;
    }
}
