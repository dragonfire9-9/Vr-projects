package dev.zenith.client.gui.hud;

import net.minecraft.client.gui.DrawContext;

public abstract class HudElement {
    protected int x, y;
    protected int w, h;
    public final String name;
    public boolean enabled = true;

    protected HudElement(String name, int x, int y, int w, int h) {
        this.name = name; this.x = x; this.y = y; this.w = w; this.h = h;
    }
    public int getX() { return x; } public int getY() { return y; }
    public int getW() { return w; } public int getH() { return h; }
    public void setPosition(int x, int y) { this.x = x; this.y = y; }

    public abstract void render(DrawContext ctx);
}
