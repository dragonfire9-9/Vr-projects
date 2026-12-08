package com.nightmarestorm.client.fx;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;

/**
 * Runs the atmosphere grade ({@code shaders/post/nightmare.json}) after the level renders.
 * If the shader fails to load (old GPU, driver quirks) it is disabled for the session and the game
 * falls back to the HUD-only vignette/flash effects.
 */
public final class PostEffects {
    private static PostChain chain;
    private static boolean failed;
    private static int w, h;

    public static void render(float partial) {
        if (failed || !Atmosphere.postActive()) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), NightmareStorm.id("shaders/post/nightmare.json"));
                w = h = -1;
            }
            int ww = mc.getWindow().getWidth(), wh = mc.getWindow().getHeight();
            if (ww != w || wh != h) {
                chain.resize(ww, wh);
                w = ww;
                h = wh;
            }
            float[] g = Atmosphere.grade(partial);
            float time = (mc.level == null ? 0 : mc.level.getGameTime() % 24000) / 20f + partial / 20f;
            for (PostPass pass : chain.passes) {
                var e = pass.getEffect();
                e.safeGetUniform("Time").set(time);
                e.safeGetUniform("Vignette").set(g[0]);
                e.safeGetUniform("Grain").set(g[1]);
                e.safeGetUniform("Chromatic").set(g[2]);
                e.safeGetUniform("Distort").set(g[3]);
                e.safeGetUniform("Desaturate").set(g[4]);
                e.safeGetUniform("Tint").set(g[5], g[6], g[7]);
                e.safeGetUniform("Bloom").set(g[8]);
                e.safeGetUniform("Blur").set(g[9]);
            }
            chain.process(partial);
            mc.getMainRenderTarget().bindWrite(false);
        } catch (Exception ex) {
            failed = true;
            NightmareStorm.LOG.error("Post-processing disabled: shader failed", ex);
            close();
        }
    }

    public static void close() {
        if (chain != null) chain.close();
        chain = null;
    }

    /** Reload after resource packs change. */
    public static void reset() {
        close();
        failed = false;
    }

    private PostEffects() {}
}
