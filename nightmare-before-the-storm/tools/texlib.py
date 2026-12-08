"""Procedural pixel-art helpers shared by the asset generators. Everything is deterministic (seeded)."""
import os
import numpy as np
from PIL import Image


def hexc(h, a=1.0):
    h = h.lstrip('#')
    return np.array([int(h[0:2], 16) / 255, int(h[2:4], 16) / 255, int(h[4:6], 16) / 255, a])


def canvas(w, h, color=None):
    a = np.zeros((h, w, 4))
    if color is not None:
        a[:, :] = hexc(color) if isinstance(color, str) else color
    return a


def value_noise(w, h, cell, seed, octaves=3):
    """Tileable value noise in [0,1]."""
    out = np.zeros((h, w))
    amp, total = 1.0, 0.0
    r = np.random.default_rng(seed)
    for o in range(octaves):
        cw = max(1, w // cell)
        ch = max(1, h // cell)
        grid = r.random((ch, cw))
        ys = np.arange(h) * ch / h
        xs = np.arange(w) * cw / w
        y0 = np.floor(ys).astype(int); x0 = np.floor(xs).astype(int)
        fy = ys - y0; fx = xs - x0
        fy = fy * fy * (3 - 2 * fy); fx = fx * fx * (3 - 2 * fx)
        y1 = (y0 + 1) % ch; x1 = (x0 + 1) % cw
        a = grid[y0][:, x0]; b = grid[y0][:, x1]; c = grid[y1][:, x0]; d = grid[y1][:, x1]
        top = a + (b - a) * fx[None, :]
        bot = c + (d - c) * fx[None, :]
        out += amp * (top + (bot - top) * fy[:, None])
        total += amp
        amp *= 0.5
        cell = max(1, cell // 2)
    return out / total


def ramp(field, colors):
    """Maps a [0,1] field through a list of hex colours."""
    cols = np.array([hexc(c) for c in colors])
    n = len(cols) - 1
    f = np.clip(field, 0, 1) * n
    i = np.clip(np.floor(f).astype(int), 0, n - 1)
    t = (f - i)[..., None]
    return cols[i] * (1 - t) + cols[i + 1] * t


def shade(img, amount):
    out = img.copy()
    out[..., :3] = np.clip(out[..., :3] * amount, 0, 1)
    return out


def blend(dst, src, mask=None):
    a = src[..., 3:4] if mask is None else (src[..., 3:4] * mask[..., None])
    out = dst.copy()
    out[..., :3] = dst[..., :3] * (1 - a) + src[..., :3] * a
    out[..., 3:4] = np.maximum(dst[..., 3:4], a)
    return out


def px(img, x, y, color, alpha=1.0):
    h, w = img.shape[:2]
    if 0 <= x < w and 0 <= y < h:
        c = hexc(color) if isinstance(color, str) else np.asarray(color, dtype=float)
        a = c[3] * alpha
        img[y, x, :3] = img[y, x, :3] * (1 - a) + c[:3] * a
        img[y, x, 3] = max(img[y, x, 3], a)


def rect(img, x0, y0, x1, y1, color, alpha=1.0):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(img, x, y, color, alpha)


def line(img, x0, y0, x1, y1, color, alpha=1.0):
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(n + 1):
        t = i / n
        px(img, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), color, alpha)


def outline(img, color='#120c10'):
    """Adds a 1px dark outline around opaque pixels (item sprites)."""
    a = img[..., 3] > 0.5
    h, w = a.shape
    out = img.copy()
    for y in range(h):
        for x in range(w):
            if a[y, x]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                xx, yy = x + dx, y + dy
                if 0 <= xx < w and 0 <= yy < h and a[yy, xx]:
                    out[y, x] = hexc(color)
                    break
    return out


def light_edges(img, strength=0.18):
    """Top-left highlight and bottom-right shadow on sprite interiors."""
    a = img[..., 3] > 0.5
    h, w = a.shape
    out = img.copy()
    for y in range(h):
        for x in range(w):
            if not a[y, x]:
                continue
            if y == 0 or not a[y - 1, x] or x == 0 or not a[y, x - 1]:
                out[y, x, :3] = np.clip(out[y, x, :3] + strength, 0, 1)
            elif y == h - 1 or not a[y + 1, x] or x == w - 1 or not a[y, x + 1]:
                out[y, x, :3] = np.clip(out[y, x, :3] - strength, 0, 1)
    return out


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    arr = (np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)
    Image.fromarray(arr, 'RGBA').save(path)


def tile_planks(w, h, colors, seed, plank_h=4, gap='#1a120c', knots=True):
    r = np.random.default_rng(seed)
    grain = value_noise(w, h, 8, seed, 3)
    streak = value_noise(w, h, 2, seed + 1, 1)
    img = np.zeros((h, w, 4))
    for row in range(0, h, plank_h):
        off = r.integers(0, w)
        tone = r.uniform(-0.12, 0.12)
        for y in range(row, min(h, row + plank_h)):
            f = np.clip(0.35 + 0.5 * grain[y] * 0.6 + 0.3 * np.roll(streak[y], off) * 0.5 + tone, 0, 1)
            img[y] = ramp(f, colors)
        img[row] = blend(img[row][None], np.tile(hexc(gap, 0.85), (1, w, 1)))[0]
        seam = (off + w // 2) % w
        for y in range(row + 1, min(h, row + plank_h)):
            img[y, seam, :3] *= 0.55
        if knots and r.random() < 0.4:
            kx, ky = r.integers(1, w - 1), row + 1 + r.integers(0, max(1, plank_h - 2))
            if ky < h:
                img[ky, kx, :3] *= 0.5
    return img


def tile_bricks(w, h, colors, mortar, seed, bw=8, bh=4, jitter=0.12):
    r = np.random.default_rng(seed)
    n = value_noise(w, h, 4, seed, 3)
    img = ramp(n * 0.6 + 0.2, colors)
    mort = hexc(mortar)
    for row in range(0, h, bh):
        off = (bw // 2) if (row // bh) % 2 else 0
        for bx in range(-bw, w + bw, bw):
            t = r.uniform(-jitter, jitter)
            x0 = bx + off
            for y in range(row, min(h, row + bh)):
                for x in range(max(0, x0), min(w, x0 + bw)):
                    img[y, x, :3] = np.clip(img[y, x, :3] * (1 + t), 0, 1)
            if 0 <= x0 < w:
                img[row:row + bh, x0] = mort
        img[row, :] = mort
    return img


def cracks(img, seed, n=2, color='#0c0a0c', length=8):
    r = np.random.default_rng(seed)
    h, w = img.shape[:2]
    for _ in range(n):
        x, y = r.integers(0, w), r.integers(0, h)
        for _ in range(length):
            px(img, x % w, y % h, color, 0.8)
            x += r.integers(-1, 2)
            y += r.integers(0, 2)
    return img


def speckle(img, seed, color, density=0.05, alpha=1.0):
    r = np.random.default_rng(seed)
    h, w = img.shape[:2]
    m = r.random((h, w)) < density
    c = hexc(color)
    img[m, :3] = img[m, :3] * (1 - alpha) + c[:3] * alpha
    return img
