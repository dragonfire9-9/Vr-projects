package com.nightmarestorm.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * The title screen, captured as a sheet of paper, glitches and then tears down a jagged line.
 * Each half curls back on a cylinder (its printed back shows faintly), throws a shadow, and
 * slides away while fibres and scraps spill from the tear and a red light leaks through. The
 * next screen is already live underneath. Any key or click skips to it.
 */
public class TearTransitionScreen extends Screen {
    private static final float GLITCH = 0.6f, TEAR = 3.0f, END = 3.3f;
    private static final int ROWS = 28, COLS = 22;

    private final ScreenCapture capture;
    private final Screen next;
    private final long start = Util.getMillis();
    private final RandomSource rng = RandomSource.create();
    private final float[] tearX = new float[ROWS + 1];
    private final List<Scrap> scraps = new ArrayList<>();
    private boolean tore, rustled, done;
    private long lastFrame = start;
    private final boolean calm = ClientConfig.REDUCE_FLASHING.get();

    private static final class Scrap {
        float x, y, vx, vy, rot, spin, size, life;
        boolean fibre;
    }

    public TearTransitionScreen(ScreenCapture capture, Screen next) {
        super(Component.empty());
        this.capture = capture;
        this.next = next;
    }

    @Override
    protected void init() {
        next.init(minecraft, width, height);
        // A ragged line down the middle: a slow wander plus sharp teeth.
        float x = width * (0.46f + rng.nextFloat() * 0.08f);
        for (int j = 0; j <= ROWS; j++) {
            x += (rng.nextFloat() - 0.5f) * width * 0.03f;
            x = Mth.clamp(x, width * 0.38f, width * 0.62f);
            tearX[j] = x + (j % 2 == 0 ? 1 : -1) * rng.nextFloat() * 4f;
        }
        play(ModSounds.UI_GLITCH.get(), 1f, 1f);
    }

    private void play(SoundEvent s, float pitch, float vol) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, vol));
    }

    private float tearAt(float y) {
        float f = Mth.clamp(y / height * ROWS, 0, ROWS);
        int j = Math.min(ROWS - 1, (int) f);
        return Mth.lerp(f - j, tearX[j], tearX[j + 1]);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        long now = Util.getMillis();
        float t = (now - start) / 1000f;
        float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (t >= END) { finish(); return; }

        // The new screen lives underneath from the start.
        next.render(g, -1, -1, partial);
        if (!capture.ready()) { finish(); return; }
        // The paper lies on top of everything the screen below drew, whatever depth it used.
        g.flush();
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

        if (t < GLITCH) { renderGlitch(g, t / GLITCH); return; }

        if (!tore) {
            tore = true;
            play(ModSounds.UI_PAPER_TEAR.get(), 0.95f + rng.nextFloat() * 0.1f, 1f);
            for (int i = 0; i < 70; i++) spawnScrap(rng.nextFloat() * height, i % 3 == 0);
        }
        float p = Mth.clamp((t - GLITCH) / (TEAR - GLITCH), 0, 1);
        if (!rustled && p > 0.45f) { rustled = true; play(ModSounds.UI_PAPER_RUSTLE.get(), 1f, 0.8f); }
        float e = ease(p);

        renderLeak(g, e, t);
        RenderSystem.disableCull();            // the left half is mirrored, and curled paper shows its back
        drawHalf(g, true, e, t);
        drawHalf(g, false, e, t);
        tickScraps(g, dt, e);
        RenderSystem.enableCull();
    }

    private static void fillHGradient(GuiGraphics g, int x0, int y0, int x1, int y1, int left, int right) {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        b.addVertex(m, x0, y0, 0).setColor(left);
        b.addVertex(m, x0, y1, 0).setColor(left);
        b.addVertex(m, x1, y1, 0).setColor(right);
        b.addVertex(m, x1, y0, 0).setColor(right);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static float ease(float p) { return p < 0.5f ? 4 * p * p * p : 1 - (float) Math.pow(-2 * p + 2, 3) / 2; }

    /** Phase one: the captured frame shudders, splits into bands and floods with static. */
    private void renderGlitch(GuiGraphics g, float k) {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, capture.id());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int bands = 18;
        float intensity = calm ? 0.25f : k * k;
        for (int i = 0; i < bands; i++) {
            float y0 = height * i / (float) bands, y1 = height * (i + 1) / (float) bands;
            float shift = rng.nextFloat() < 0.35f * intensity + 0.05f ? (rng.nextFloat() - 0.5f) * 40 * intensity : 0;
            float v0 = y0 / height, v1 = y1 / height;
            quad(b, m, shift, y0, width + shift, y1, 0, v0, 1, v1, 1, 1, 1, 1);
            if (intensity > 0.2f && rng.nextFloat() < 0.4f) {   // chromatic ghosts
                float s2 = 3 + 6 * intensity;
                quad(b, m, shift - s2, y0, width + shift - s2, y1, 0, v0, 1, v1, 1, 0.1f, 0.1f, 0.35f);
                quad(b, m, shift + s2, y0, width + shift + s2, y1, 0, v0, 1, v1, 0.1f, 0.9f, 1f, 0.25f);
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        int specks = (int) (300 * k);
        for (int i = 0; i < specks; i++) {
            int x = rng.nextInt(width), y = rng.nextInt(height), v = rng.nextInt(255);
            g.fill(x, y, x + 1 + rng.nextInt(3), y + 1, (0xB0 << 24) | (v << 16) | (v << 8) | v);
        }
        if (!calm && rng.nextFloat() < 0.15f * k) g.fill(0, 0, width, height, 0x30FFFFFF);
    }

    /** Red light bleeding through the widening gap. */
    private void renderLeak(GuiGraphics g, float e, float t) {
        float flick = calm ? 1f : 0.8f + 0.2f * Mth.sin(t * 37f) * Mth.sin(t * 11f);
        int a = (int) (Mth.clamp(1 - e * 1.2f, 0, 1) * 150 * flick);
        if (a <= 0) return;
        int half = (int) (8 + e * width * 0.5f);
        for (int y = 0; y < height; y += 2) {
            int cx = (int) tearAt(y + 1);
            // a hot core along the tear and a wide falloff to either side
            g.fill(cx - 2, y, cx + 2, y + 2, (Math.min(255, a * 2) << 24) | 0xC02818);
            fillHGradient(g, cx - half, y, cx, y + 2, 0, a << 24 | 0x7A1010);
            fillHGradient(g, cx, y, cx + half, y + 2, a << 24 | 0x7A1010, 0);
        }
    }

    /**
     * One half of the sheet as a grid. s is the distance from the tear; the strip nearest the tear
     * rolls onto a cylinder whose line advances outward, so the edge lifts, curls and lies back.
     */
    private void drawHalf(GuiGraphics g, boolean left, float e, float t) {
        float dir = left ? -1 : 1;
        float slide = e * width * 0.62f * dir;
        float drop = e * e * height * 0.08f;
        float tilt = e * 0.12f * dir;
        float radius = 10 + 40 * e;
        float maxS = width * 0.62f;
        float roll = e * maxS * 0.9f;
        float cx = width / 2f, cy = height / 2f;

        Matrix4f m = g.pose().last().pose();
        float[][] px = new float[ROWS + 1][COLS + 1], py = new float[ROWS + 1][COLS + 1], th = new float[ROWS + 1][COLS + 1];
        float[][] u = new float[ROWS + 1][COLS + 1], v = new float[ROWS + 1][COLS + 1];
        for (int j = 0; j <= ROWS; j++) {
            float y = height * j / (float) ROWS;
            float tx = tearX[j];
            float extent = left ? tx : width - tx;
            float wob = calm ? 0 : Mth.sin(t * 9 + j * 0.7f) * 1.5f * e;
            for (int i = 0; i <= COLS; i++) {
                float s = extent * i / COLS;               // 0 at the tear, extent at the outer edge
                float x = tx + s * dir;
                u[j][i] = x / width; v[j][i] = y / height;
                float d = roll - s;              // how far past the curl line (at s = roll) this point has rolled
                float xs, z, ang = 0;
                if (d <= 0) { xs = s; z = 0; }
                else {
                    ang = d / radius;
                    if (ang <= Mth.PI) { xs = roll - radius * Mth.sin(ang); z = radius * (1 - Mth.cos(ang)); }
                    else { xs = roll + (d - Mth.PI * radius); z = 2 * radius; }
                }
                float wx = tx + xs * dir + slide;
                float wy = y + drop + wob;
                // tilt about the piece's outer-middle, then a gentle perspective from z
                float ox = wx - cx, oy = wy - cy;
                float rx = ox * Mth.cos(tilt) - oy * Mth.sin(tilt), ry = ox * Mth.sin(tilt) + oy * Mth.cos(tilt);
                float persp = 700f / (700f - z * 2.2f);
                px[j][i] = cx + rx * persp;
                py[j][i] = cy + ry * persp;
                th[j][i] = ang;
            }
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Shadow on whatever is underneath, offset more where the paper is lifted.
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder sb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float off = 5 + 14 * e;
        for (int j = 0; j < ROWS; j++) for (int i = 0; i < COLS; i++) {
            float sa = 0.45f;
            sb.addVertex(m, px[j][i] + off, py[j][i] + off, 0).setColor(0, 0, 0, sa);
            sb.addVertex(m, px[j + 1][i] + off, py[j + 1][i] + off, 0).setColor(0, 0, 0, sa);
            sb.addVertex(m, px[j + 1][i + 1] + off, py[j + 1][i + 1] + off, 0).setColor(0, 0, 0, sa);
            sb.addVertex(m, px[j][i + 1] + off, py[j][i + 1] + off, 0).setColor(0, 0, 0, sa);
        }
        BufferUploader.drawWithShader(sb.buildOrThrow());

        // The paper, flat parts first (outer edge → tear), so the curl draws over what it rolls onto.
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, capture.id());
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = COLS - 1; i >= 0; i--) for (int j = 0; j < ROWS; j++) {
            float a = (th[j][i] + th[j][i + 1] + th[j + 1][i] + th[j + 1][i + 1]) / 4;
            float r, gg, bb;
            if (a > Mth.HALF_PI) {                     // the back of the sheet: ink showing through dirty paper
                float l = 0.55f + 0.25f * Mth.sin(Math.min(a, Mth.PI));
                r = l * 0.92f; gg = l * 0.86f; bb = l * 0.76f;
            } else {
                float l = 1f - 0.55f * Mth.sin(a);     // darker as it turns away from the light
                r = gg = bb = l;
            }
            vert(b, m, px[j][i], py[j][i], u[j][i], v[j][i], r, gg, bb);
            vert(b, m, px[j + 1][i], py[j + 1][i], u[j + 1][i], v[j + 1][i], r, gg, bb);
            vert(b, m, px[j + 1][i + 1], py[j + 1][i + 1], u[j + 1][i + 1], v[j + 1][i + 1], r, gg, bb);
            vert(b, m, px[j][i + 1], py[j][i + 1], u[j][i + 1], v[j][i + 1], r, gg, bb);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        // Torn fibres along the edge: a pale ragged lip.
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder fb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int j = 0; j < ROWS; j++) {
            float w0 = 1.5f + ((j * 7919) % 5) * 0.6f, w1 = 1.5f + (((j + 1) * 7919) % 5) * 0.6f;
            float ex0 = px[j][1] - px[j][0], ey0 = py[j][1] - py[j][0];
            float ex1 = px[j + 1][1] - px[j + 1][0], ey1 = py[j + 1][1] - py[j + 1][0];
            float n0 = Mth.sqrt(ex0 * ex0 + ey0 * ey0) + 1e-3f, n1 = Mth.sqrt(ex1 * ex1 + ey1 * ey1) + 1e-3f;
            float c = th[j][0] > Mth.HALF_PI ? 0.78f : 0.93f;
            fb.addVertex(m, px[j][0], py[j][0], 0).setColor(c, c * 0.96f, c * 0.88f, 0.95f);
            fb.addVertex(m, px[j + 1][0], py[j + 1][0], 0).setColor(c, c * 0.96f, c * 0.88f, 0.95f);
            fb.addVertex(m, px[j + 1][0] + ex1 / n1 * w1, py[j + 1][0] + ey1 / n1 * w1, 0).setColor(c, c * 0.96f, c * 0.88f, 0.5f);
            fb.addVertex(m, px[j][0] + ex0 / n0 * w0, py[j][0] + ey0 / n0 * w0, 0).setColor(c, c * 0.96f, c * 0.88f, 0.5f);
        }
        BufferUploader.drawWithShader(fb.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private void spawnScrap(float y, boolean fibre) {
        Scrap s = new Scrap();
        s.x = tearAt(y); s.y = y;
        s.vx = (rng.nextFloat() - 0.5f) * 160; s.vy = -40 - rng.nextFloat() * 80;
        s.rot = rng.nextFloat() * Mth.TWO_PI; s.spin = (rng.nextFloat() - 0.5f) * 12;
        s.size = fibre ? 1 + rng.nextFloat() : 2 + rng.nextFloat() * 4;
        s.life = 1.2f + rng.nextFloat() * 1.2f;
        s.fibre = fibre;
        scraps.add(s);
    }

    private void tickScraps(GuiGraphics g, float dt, float e) {
        if (e < 0.6f && rng.nextFloat() < 0.6f) spawnScrap(rng.nextFloat() * height, rng.nextBoolean());
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean any = false;
        for (var it = scraps.iterator(); it.hasNext(); ) {
            Scrap s = it.next();
            s.life -= dt;
            if (s.life <= 0 || s.y > height + 10) { it.remove(); continue; }
            s.vy += 260 * dt; s.vx *= 1 - dt * 1.5f;
            s.x += s.vx * dt; s.y += s.vy * dt; s.rot += s.spin * dt;
            float a = Mth.clamp(s.life, 0, 1);
            float c = Mth.cos(s.rot) * s.size, sn = Mth.sin(s.rot) * s.size;
            float flip = Math.abs(Mth.cos(s.rot * 1.7f));     // tumbling: edge-on now and then
            float r = s.fibre ? 0.9f : 0.82f * (0.6f + 0.4f * flip), gg = r * 0.95f, bb = r * 0.85f;
            b.addVertex(m, s.x - c, s.y - sn * flip, 0).setColor(r, gg, bb, a);
            b.addVertex(m, s.x + sn, s.y - c * flip, 0).setColor(r, gg, bb, a);
            b.addVertex(m, s.x + c, s.y + sn * flip, 0).setColor(r, gg, bb, a);
            b.addVertex(m, s.x - sn, s.y + c * flip, 0).setColor(r, gg, bb, a);
            any = true;
        }
        if (any) BufferUploader.drawWithShader(b.buildOrThrow());
        else b.build();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder b, Matrix4f m, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float r, float g, float bl, float a) {
        b.addVertex(m, x0, y0, 0).setUv(u0, v0).setColor(r, g, bl, a);
        b.addVertex(m, x0, y1, 0).setUv(u0, v1).setColor(r, g, bl, a);
        b.addVertex(m, x1, y1, 0).setUv(u1, v1).setColor(r, g, bl, a);
        b.addVertex(m, x1, y0, 0).setUv(u1, v0).setColor(r, g, bl, a);
    }

    private static void vert(BufferBuilder b, Matrix4f m, float x, float y, float u, float v, float r, float g, float bl) {
        b.addVertex(m, x, y, 0).setUv(u, v).setColor(r, g, bl, 1f);
    }

    private void finish() {
        if (done) return;
        done = true;
        capture.release();
        minecraft.setScreen(next);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) { finish(); return true; }
    @Override public boolean mouseClicked(double x, double y, int button) { finish(); return true; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {}
}
