package dev.zenith.client.gui.click;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Panel {
    public final Category category;
    public int x, y, w;
    private final int headerH = 18;
    private final int rowH = 14;
    private boolean collapsed;
    private boolean dragging;
    private double dragOX, dragOY;
    private final Set<String> expanded = new HashSet<>();
    private String bindingKeyFor; // name of module whose keybind is being set

    public Panel(Category c, int x, int y, int w) {
        this.category = c; this.x = x; this.y = y; this.w = w;
    }

    public void render(DrawContext ctx, int mx, int my, TextRenderer tr, String search) {
        List<Module> list = ClickGui.filter(category, search);

        // Header
        ctx.fill(x, y, x + w, y + headerH, Theme.PANEL_HDR);
        ctx.drawTextWithShadow(tr, category.display, x + 8, y + 5, Theme.TEXT);
        ctx.drawTextWithShadow(tr, collapsed ? "+" : "-", x + w - 12, y + 5, Theme.ACCENT_2);
        if (collapsed) return;

        int ry = y + headerH;
        for (Module m : list) {
            int color = m.isEnabled() ? Theme.ENABLED : Theme.DISABLED;
            boolean hover = inside(mx, my, x, ry, x + w, ry + rowH);
            if (hover) ctx.fill(x, ry, x + w, ry + rowH, Theme.HOVER);
            ctx.fill(x + 4, ry + 4, x + 10, ry + 10, color);
            ctx.drawTextWithShadow(tr, m.getName(), x + 16, ry + 3, Theme.TEXT);
            ctx.drawTextWithShadow(tr, expanded.contains(m.getName()) ? ">" : "·", x + w - 10, ry + 3, Theme.TEXT_DIM);
            ry += rowH;

            if (expanded.contains(m.getName())) {
                for (Setting<?> s : m.getSettings()) {
                    if (!s.isVisible()) continue;
                    ry = renderSetting(ctx, tr, s, ry, mx, my);
                }
            }
        }
    }

    private int renderSetting(DrawContext ctx, TextRenderer tr, Setting<?> s, int ry, int mx, int my) {
        if (s instanceof BoolSetting b) {
            ctx.fill(x + 10, ry, x + w, ry + rowH, 0x00000000);
            ctx.drawTextWithShadow(tr, s.getName(), x + 14, ry + 3, Theme.TEXT);
            int bx = x + w - 20;
            ctx.fill(bx, ry + 3, bx + 10, ry + 11, b.get() ? Theme.ACCENT : Theme.DISABLED);
            ry += rowH;
        } else if (s instanceof NumberSetting n) {
            ctx.drawTextWithShadow(tr, s.getName() + ": " + String.format("%.2f", n.get()), x + 14, ry + 3, Theme.TEXT);
            int bar = x + w - 60;
            ctx.fill(bar, ry + 6, bar + 50, ry + 8, Theme.DISABLED);
            double t = (n.get() - n.min) / Math.max(1e-6, (n.max - n.min));
            int fill = (int)(50 * Math.max(0, Math.min(1, t)));
            ctx.fill(bar, ry + 6, bar + fill, ry + 8, Theme.ACCENT);
            ry += rowH;
        } else if (s instanceof EnumSetting<?> e) {
            ctx.drawTextWithShadow(tr, s.getName() + ": §b" + e.get().name(), x + 14, ry + 3, Theme.TEXT);
            ry += rowH;
        } else if (s instanceof KeySetting k) {
            boolean waiting = s.getName().equals("Keybind") && bindingKeyFor != null;
            ctx.drawTextWithShadow(tr, "Bind: §b" + (waiting ? "[press key]" : k.display()), x + 14, ry + 3, Theme.TEXT);
            ry += rowH;
        } else if (s instanceof ColorSetting c) {
            ctx.drawTextWithShadow(tr, s.getName(), x + 14, ry + 3, Theme.TEXT);
            int sw = x + w - 20;
            ctx.fill(sw, ry + 3, sw + 10, ry + 11, c.argb());
            ry += rowH;
        } else {
            ctx.drawTextWithShadow(tr, s.getName(), x + 14, ry + 3, Theme.TEXT_DIM);
            ry += rowH;
        }
        return ry;
    }

    public boolean mouseClicked(double mx, double my, int button, String search) {
        if (inside(mx, my, x, y, x + w, y + headerH)) {
            if (button == 0) { dragging = true; dragOX = mx - x; dragOY = my - y; return true; }
            if (button == 1) { collapsed = !collapsed; return true; }
        }
        if (collapsed) return false;

        int ry = y + headerH;
        for (Module m : ClickGui.filter(category, search)) {
            if (inside(mx, my, x, ry, x + w, ry + rowH)) {
                if (button == 0) { m.toggle(); return true; }
                if (button == 1) {
                    if (expanded.contains(m.getName())) expanded.remove(m.getName());
                    else expanded.add(m.getName());
                    return true;
                }
            }
            ry += 14;
            if (expanded.contains(m.getName())) {
                for (dev.zenith.client.module.setting.Setting<?> s : m.getSettings()) {
                    if (!s.isVisible()) continue;
                    if (inside(mx, my, x + 10, ry, x + w, ry + 14)) {
                        handleSettingClick(s, m.getName(), button);
                        return true;
                    }
                    ry += 14;
                }
            }
        }
        return false;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void handleSettingClick(dev.zenith.client.module.setting.Setting<?> s, String modName, int button) {
        if (s instanceof BoolSetting b) b.set(!b.get());
        else if (s instanceof EnumSetting e) ((EnumSetting) e).cycle();
        else if (s instanceof NumberSetting n) {
            double step = n.step != 0 ? n.step : 0.1;
            if (button == 0) n.set(n.get() + step);
            else if (button == 1) n.set(n.get() - step);
        } else if (s instanceof KeySetting) {
            bindingKeyFor = modName;
        }
    }

    public void mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragging) { x = (int)(mx - dragOX); y = (int)(my - dragOY); }
    }
    public void mouseReleased(double mx, double my, int b) { dragging = false; }

    public String consumeBindingTarget() {
        String v = bindingKeyFor; bindingKeyFor = null; return v;
    }

    private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }
}
