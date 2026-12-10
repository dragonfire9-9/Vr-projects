package com.nightmarestorm.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.nightmarestorm.client.ui.ScreenCapture;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

/**
 * The last thing the campaign shows. "CAMPAIGN COMPLETED" surfaces out of the black and the screen
 * begins to crack under it: fractures spread outward from a point of impact in fits, each with a
 * warped crack and a jolt, while the words lose their grip on themselves. Then the frame is
 * captured and breaks: every shard is a piece of that exact image, thrown, spun and dropped into the
 * dark. A last toll sounds in the darkness and the game returns to the title screen.
 *
 * <p>Any key or click hurries it along: during the cracks it breaks the glass at once; once broken
 * it goes straight to the dark. It never blocks, never waits on the server, and frees its texture.
 */
public class CompletionScreen extends Screen {
    private static final float APPEAR = 1.2f, SHATTER = 6.0f, FALL_END = 9.2f, TOLL = 9.8f, END = 13.0f;
    /** The moments each new run of cracks spreads, and how far out it gets (in rings). */
    private static final float[] CRACK_AT = {1.9f, 2.8f, 3.5f, 4.1f, 4.6f, 5.0f, 5.35f, 5.65f};
    private static final float[] CRACK_TO = {1.2f, 2.1f, 2.9f, 3.6f, 4.3f, 5.0f, 5.6f, 6.2f};
    private static final int RINGS = 6, SPOKES = 15;

    private final ScreenCapture capture = new ScreenCapture("completion");
    private final RandomSource rng = RandomSource.create();
    private final long start = Util.getMillis();
    private float skipOffset;
    private int crackEvent;
    private boolean shattered, tolled, left;
    private float shake;

    // fracture geometry, in GUI units: ring k, spoke j
    private float cx, cy;
    private float[][] px, py;
    private boolean[][] ringCrack;
    private float[] shardDelay, shardSpin, shardVx, shardVy;

    public CompletionScreen() {
        super(Component.translatable("completion.nightmarestorm.title"));
    }

    private float age() { return (Util.getMillis() - start) / 1000f + skipOffset; }
    private boolean calm() { return ClientConfig.REDUCE_FLASHING.get(); }

    @Override
    protected void init() {
        minecraft.getMusicManager().stopPlaying();
        if (px != null) return;                               // keep the same fracture across resizes
        RandomSource r = RandomSource.create(Util.getNanos());
        cx = width / 2f + (r.nextFloat() - 0.5f) * width * 0.18f;
        cy = height / 2f - 14 + (r.nextFloat() - 0.5f) * 30;
        float reach = Mth.sqrt(width * width + height * height) * 0.75f;
        px = new float[RINGS + 1][SPOKES];
        py = new float[RINGS + 1][SPOKES];
        ringCrack = new boolean[RINGS + 1][SPOKES];
        float[] angle = new float[SPOKES];
        for (int j = 0; j < SPOKES; j++) angle[j] = (j + (r.nextFloat() - 0.5f) * 0.7f) * Mth.TWO_PI / SPOKES;
        for (int k = 0; k <= RINGS; k++) {
            for (int j = 0; j < SPOKES; j++) {
                float base = k == 0 ? 0 : reach * (float) Math.pow(k / (float) RINGS, 1.35f);
                float rad = base * (k == 0 ? 0 : 0.82f + r.nextFloat() * 0.36f);
                float a = angle[j] + (k == 0 ? 0 : (r.nextFloat() - 0.5f) * 0.12f);
                px[k][j] = cx + Mth.cos(a) * rad;
                py[k][j] = cy + Mth.sin(a) * rad;
                ringCrack[k][j] = k > 0 && r.nextFloat() < (k == 1 ? 0.9f : 0.55f);
            }
        }
        int cells = RINGS * SPOKES;
        shardDelay = new float[cells];
        shardSpin = new float[cells];
        shardVx = new float[cells];
        shardVy = new float[cells];
        for (int k = 0; k < RINGS; k++) for (int j = 0; j < SPOKES; j++) {
            int i = k * SPOKES + j;
            float mx = centroidX(k, j) - cx, my = centroidY(k, j) - cy;
            float len = Math.max(1, Mth.sqrt(mx * mx + my * my));
            float speed = 40 + r.nextFloat() * 90 + (RINGS - k) * 12;
            shardVx[i] = mx / len * speed;
            shardVy[i] = my / len * speed - 40 - r.nextFloat() * 50;
            shardSpin[i] = (r.nextFloat() - 0.5f) * 5f;
            shardDelay[i] = k * 0.06f + r.nextFloat() * 0.12f;
        }
    }

    private float centroidX(int k, int j) {
        int j1 = (j + 1) % SPOKES;
        return (px[k][j] + px[k][j1] + px[k + 1][j] + px[k + 1][j1]) / 4f;
    }

    private float centroidY(int k, int j) {
        int j1 = (j + 1) % SPOKES;
        return (py[k][j] + py[k][j1] + py[k + 1][j] + py[k + 1][j1]) / 4f;
    }

    private void play(SoundEvent s, float pitch, float vol) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, vol));
    }

    @Override
    public void tick() {
        float t = age();
        while (crackEvent < CRACK_AT.length && t >= CRACK_AT[crackEvent]) {
            // each crack is pitched down and smeared a little further than the last
            play(ModSounds.UI_GLASS_CRACK.get(), 0.95f - crackEvent * 0.06f + rng.nextFloat() * 0.08f, 0.7f + crackEvent * 0.04f);
            if (crackEvent % 3 == 1) play(ModSounds.UI_GLITCH.get(), 0.5f + rng.nextFloat() * 0.1f, 0.35f);
            shake = calm() ? 0 : 3f + crackEvent * 0.6f;
            crackEvent++;
        }
        if (!shattered && t >= SHATTER) {
            // the last frame drawn (the words and the cracks) becomes the glass that breaks
            capture.capture();
            shattered = true;
            play(ModSounds.UI_GLASS_SHATTER.get(), 0.8f, 1f);
            play(ModSounds.UI_GLASS_SHATTER.get(), 0.55f, 0.7f);
            shake = calm() ? 0 : 7f;
        }
        if (!tolled && t >= TOLL) {
            tolled = true;
            play(ModSounds.UI_FINAL_TOLL.get(), 0.85f, 1f);
        }
        shake *= 0.75f;
        if (t >= END) leave();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        float t = age();
        g.fill(0, 0, width, height, 0xFF000000);
        if (px == null) return;
        g.pose().pushPose();
        if (shake > 0.05f) g.pose().translate((rng.nextFloat() - 0.5f) * shake, (rng.nextFloat() - 0.5f) * shake, 0);
        if (!shattered) {
            renderTitle(g, t);
            g.flush();
            renderCracks(g, t);
        } else if (capture.ready()) {
            renderShards(g, t - SHATTER);
        }
        g.pose().popPose();
        // darkness closes in after the fall
        float dark = Mth.clamp((t - (FALL_END - 0.8f)) / 0.8f, 0, 1);
        if (shattered && dark > 0) g.fill(0, 0, width, height, (int) (dark * 255) << 24);
    }

    /** The words: they fade up steadily, then shiver, split and slip as the glass gives. */
    private void renderTitle(GuiGraphics g, float t) {
        float in = Mth.clamp(t / APPEAR, 0, 1);
        float stress = Mth.clamp((t - CRACK_AT[0]) / (SHATTER - CRACK_AT[0]), 0, 1);
        int a = (int) (in * in * 255);
        if (a < 4) return;
        String text = title.getString();
        float scale = Math.max(2, Math.min(4, width / (float) (font.width(text) + 40)));
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f - 22, 0);
        g.pose().scale(scale, scale, 1);
        int w = font.width(text);
        float split = calm() ? stress : stress * (1 + rng.nextFloat());
        if (split > 0.05f) {
            g.drawString(font, text, Math.round(-w / 2f - split * 1.6f), 0, (a * 6 / 10) << 24 | 0xC01010, false);
            g.drawString(font, text, Math.round(-w / 2f + split * 1.6f), 0, (a * 4 / 10) << 24 | 0x10A0C0, false);
        }
        float jx = !calm() && stress > 0 && rng.nextFloat() < stress * 0.4f ? (rng.nextFloat() - 0.5f) * 3 * stress : 0;
        g.pose().translate(jx, 0, 0);
        g.drawString(font, text, -w / 2, 0, a << 24 | 0xE8E0D0, false);
        g.pose().popPose();
        Component sub = Component.translatable("completion.nightmarestorm.subtitle");
        float subIn = Mth.clamp((t - APPEAR) / 1f, 0, 1);
        if (subIn > 0.02f) g.drawCenteredString(font, sub, width / 2, (int) (height / 2f - 22 + 9 * scale + 10), (int) (subIn * (1 - stress * 0.5f) * 200) << 24 | 0x9A8E80);
    }

    /** How far out the fractures have run: they jump with each crack and creep a little between. */
    private float spread(float t) {
        float reached = 0;
        for (int i = 0; i < CRACK_AT.length; i++) {
            if (t < CRACK_AT[i]) break;
            float prev = i == 0 ? 0 : CRACK_TO[i - 1];
            float k = Mth.clamp((t - CRACK_AT[i]) / 0.18f, 0, 1);
            reached = prev + (CRACK_TO[i] - prev) * (1 - (1 - k) * (1 - k));
        }
        return reached;
    }

    private void renderCracks(GuiGraphics g, float t) {
        float s = spread(t);
        if (s <= 0) return;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // spokes run outward ring by ring; a partly reached segment is drawn partway
        for (int j = 0; j < SPOKES; j++) {
            for (int k = 0; k < RINGS; k++) {
                float f = Mth.clamp(s - k, 0, 1);
                if (f <= 0) break;
                float x0 = px[k][j], y0 = py[k][j];
                float x1 = x0 + (px[k + 1][j] - x0) * f, y1 = y0 + (py[k + 1][j] - y0) * f;
                crack(b, m, x0, y0, x1, y1, k == 0 ? 1.2f : 0.9f);
            }
        }
        // ring cracks join neighbouring spokes once the spread has passed them
        for (int k = 1; k <= RINGS; k++) {
            if (s < k + 0.35f) break;
            float f = Mth.clamp((s - k - 0.35f) / 0.6f, 0, 1);
            for (int j = 0; j < SPOKES; j++) {
                if (!ringCrack[k][j]) continue;
                int j1 = (j + 1) % SPOKES;
                crack(b, m, px[k][j], py[k][j], px[k][j] + (px[k][j1] - px[k][j]) * f, py[k][j] + (py[k][j1] - py[k][j]) * f, 0.7f);
            }
        }
        // the point of impact is crushed white
        float r = 3 + Math.min(s, 2) * 2;
        quadC(b, m, cx - r, cy - r, cx + r, cy - r, cx + r, cy + r, cx - r, cy + r, 0.95f, 0.95f, 1f, 0.35f);
        MeshData mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    /** A fracture line: a bright edge with a dark shadow beside it, so it reads on black and on text. */
    private void crack(BufferBuilder b, Matrix4f m, float x0, float y0, float x1, float y1, float w) {
        float dx = x1 - x0, dy = y1 - y0, len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        float nx = -dy / len, ny = dx / len;
        float sx = nx * (w + 0.8f), sy = ny * (w + 0.8f);
        quadC(b, m, x0 + sx, y0 + sy + 0.6f, x1 + sx, y1 + sy + 0.6f, x1 + sx * 0.2f, y1 + sy * 0.2f + 0.6f, x0 + sx * 0.2f, y0 + sy * 0.2f + 0.6f, 0, 0, 0, 0.6f);
        float hx = nx * w * 0.5f, hy = ny * w * 0.5f;
        quadC(b, m, x0 - hx, y0 - hy, x1 - hx, y1 - hy, x1 + hx, y1 + hy, x0 + hx, y0 + hy, 0.88f, 0.92f, 1f, 0.85f);
    }

    /** The captured frame, cut along the fractures; each piece flies, turns, shrinks into the dark and falls. */
    private void renderShards(GuiGraphics g, float dt) {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, capture.id());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int k = 0; k < RINGS; k++) for (int j = 0; j < SPOKES; j++) {
            int i = k * SPOKES + j;
            float a = Math.max(0, dt - shardDelay[i]);
            float life = FALL_END - SHATTER;
            float fade = 1 - Mth.clamp((a - life * 0.45f) / (life * 0.5f), 0, 1);
            if (fade <= 0) continue;
            float ox = centroidX(k, j), oy = centroidY(k, j);
            float mx = ox + shardVx[i] * a, my = oy + shardVy[i] * a + 260 * a * a;
            float rot = shardSpin[i] * a, cos = Mth.cos(rot), sin = Mth.sin(rot);
            float scale = 1 / (1 + a * 0.35f);
            float shade = 0.95f - a * 0.12f;
            int j1 = (j + 1) % SPOKES;
            float[] xs = {px[k][j], px[k][j1], px[k + 1][j1], px[k + 1][j]};
            float[] ys = {py[k][j], py[k][j1], py[k + 1][j1], py[k + 1][j]};
            float[] wx = new float[4], wy = new float[4];
            for (int v = 0; v < 4; v++) {
                float lx = (xs[v] - ox) * scale, ly = (ys[v] - oy) * scale;
                wx[v] = mx + lx * cos - ly * sin;
                wy[v] = my + lx * sin + ly * cos;
            }
            tri(b, m, wx, wy, xs, ys, 0, 1, 2, shade, fade);
            if (k > 0) tri(b, m, wx, wy, xs, ys, 0, 2, 3, shade, fade);   // the centre cell is a triangle
        }
        MeshData mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
    }

    private void tri(BufferBuilder b, Matrix4f m, float[] wx, float[] wy, float[] u, float[] v, int p, int q, int r, float shade, float alpha) {
        for (int n : new int[]{p, q, r}) {
            b.addVertex(m, wx[n], wy[n], 0).setUv(Mth.clamp(u[n] / width, 0, 1), Mth.clamp(v[n] / height, 0, 1)).setColor(shade, shade, shade * 1.04f, alpha);
        }
    }

    private static void quadC(BufferBuilder b, Matrix4f m, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3,
                              float r, float g, float bl, float a) {
        b.addVertex(m, x0, y0, 0).setColor(r, g, bl, a);
        b.addVertex(m, x3, y3, 0).setColor(r, g, bl, a);
        b.addVertex(m, x2, y2, 0).setColor(r, g, bl, a);
        b.addVertex(m, x1, y1, 0).setColor(r, g, bl, a);
    }

    // ---------------------------------------------------------------- skipping and leaving

    private void hurry() {
        float t = age();
        if (t < SHATTER - 0.1f) {
            // run the remaining cracks together, then break
            float target = SHATTER - 0.35f;
            if (t < target) skipOffset += target - t;
        } else if (t < FALL_END) {
            skipOffset += FALL_END - t;
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) { hurry(); return true; }

    @Override
    public boolean mouseClicked(double x, double y, int button) { hurry(); return true; }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }

    private void leave() {
        if (left) return;
        left = true;
        capture.release();
        boolean local = minecraft.isLocalServer();
        if (minecraft.level != null) {
            minecraft.level.disconnect();
            if (local) minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
            else minecraft.disconnect();
        }
        minecraft.setScreen(new TitleScreen());
    }

    @Override
    public void removed() {
        capture.release();
    }
}
