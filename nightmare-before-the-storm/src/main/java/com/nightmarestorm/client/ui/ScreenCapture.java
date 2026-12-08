package com.nightmarestorm.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import com.nightmarestorm.NightmareStorm;

/**
 * Copies the last rendered frame into a texture so a screen can be torn, cracked or shattered
 * as an object. One texture per slot; capturing again replaces it.
 */
public final class ScreenCapture {
    private final ResourceLocation id;
    private DynamicTexture texture;
    private int width, height;

    public ScreenCapture(String slot) { this.id = NightmareStorm.id("dynamic/capture_" + slot); }

    /** Grabs the main framebuffer as it is now. Call on the render thread, outside a render pass. */
    public boolean capture() {
        Minecraft mc = Minecraft.getInstance();
        release();
        NativeImage img;
        try { img = Screenshot.takeScreenshot(mc.getMainRenderTarget()); }
        catch (RuntimeException e) { NightmareStorm.LOG.warn("Screen capture failed", e); return false; }
        width = img.getWidth();
        height = img.getHeight();
        // The framebuffer's alpha is whatever the last draws left behind; paper is opaque.
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) img.setPixelRGBA(x, y, img.getPixelRGBA(x, y) | 0xFF000000);
        texture = new DynamicTexture(img);
        mc.getTextureManager().register(id, texture);
        return true;
    }

    public boolean ready() { return texture != null; }
    public ResourceLocation id() { return id; }
    public int width() { return width; }
    public int height() { return height; }

    public void release() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(id);
            texture = null;
        }
    }
}
