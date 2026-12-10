#!/usr/bin/env python3
"""LUMINA - procedural particle textures.

Replaces the pixel-art particles with smooth, high-resolution, anti-aliased
sprites: billowing smoke, flame wisps, glowing sparks, refractive bubbles,
soft splashes and fiery explosion fronts. Everything is generated from noise.

usage: gen_particles.py <assets/minecraft/textures/particle output dir>
"""
import os, sys
import numpy as np
from PIL import Image

OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(7)


def grid(n):
    y, x = np.mgrid[0:n, 0:n].astype(np.float64)
    return (x + 0.5) / n * 2 - 1, (y + 0.5) / n * 2 - 1

def value_noise(n, cells, seed):
    r = np.random.default_rng(seed)
    g = r.random((cells + 1, cells + 1))
    g[-1, :] = g[0, :]; g[:, -1] = g[:, 0]
    xs = np.linspace(0, cells, n, endpoint=False)
    i = xs.astype(int); f = xs - i; f = f * f * (3 - 2 * f)
    a = g[np.ix_(i, i)]; b = g[np.ix_(i, i + 1)]; c = g[np.ix_(i + 1, i)]; d = g[np.ix_(i + 1, i + 1)]
    fy = f[:, None]; fx = f[None, :]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy

def fbm(n, seed, octaves=4, base=3):
    v = np.zeros((n, n)); amp = 0.5; tot = 0
    for o in range(octaves):
        v += value_noise(n, base * 2 ** o, seed + o * 31) * amp
        tot += amp; amp *= 0.5
    return v / tot

def save(name, rgb, a):
    rgb = np.clip(rgb, 0, 1); a = np.clip(a, 0, 1)
    img = np.dstack([rgb[..., 0], rgb[..., 1], rgb[..., 2], a]) if rgb.ndim == 3 else np.dstack([rgb, rgb, rgb, a])
    Image.fromarray((img * 255 + 0.5).astype(np.uint8), "RGBA").save(os.path.join(OUT, name + ".png"))

def col(c, shape):
    return np.ones(shape + (3,)) * np.array(c)

def smoke_puff(n, radius, seed, density=1.0, softness=0.55):
    x, y = grid(n)
    nz = fbm(n, seed, 5, 2)
    warp = (nz - 0.5) * 0.55
    r = np.sqrt(x * x + y * y) + warp
    body = np.clip(1 - (r / radius), 0, 1)
    body = body ** (1 / max(softness, 0.05))
    a = body * (0.55 + 0.45 * fbm(n, seed + 99, 4, 3)) * density
    shade = 0.78 + 0.22 * (1 - (y + 1) / 2) + (nz - 0.5) * 0.15  # lit from above
    return shade, a


N = 32
# generic_0..7: soft smoke that shrinks over its lifetime (index 0 = birth)
for i in range(8):
    s, a = smoke_puff(N, 0.95 - i * 0.1, 10 + i, 0.9)
    save(f"generic_{i}", s, a)

# big_smoke_0..11: campfire columns, billowing then thinning out
for i in range(12):
    k = i / 11
    s, a = smoke_puff(64, 0.75 + k * 0.2, 40 + i, 0.85 * (1 - k * 0.55), 0.45 + k * 0.3)
    save(f"big_smoke_{i}", s * (0.9 - k * 0.15), a)

def flame(n, seed, hue):
    x, y = grid(n)
    nz = fbm(n, seed, 4, 3)
    yy = (y + 1) / 2                      # 0 top .. 1 bottom
    width = 0.15 + 0.55 * yy ** 0.8
    xs = x + (nz - 0.5) * 0.5 * (1 - yy)
    shape = np.clip(1 - np.abs(xs) / width, 0, 1) * np.clip((yy - 0.05) * 1.6, 0, 1) * np.clip((1.02 - yy) * 6, 0, 1)
    shape = shape ** 0.8 * (0.75 + 0.5 * nz)
    core = np.clip(shape * 1.6 - 0.5, 0, 1)
    if hue == "soul":
        c = col([0.1, 0.55, 1.0], (n, n)) * (1 - core[..., None]) + col([0.75, 1.0, 1.0], (n, n)) * core[..., None]
    else:
        c = col([1.0, 0.35, 0.05], (n, n)) * (1 - core[..., None]) + col([1.0, 0.92, 0.55], (n, n)) * core[..., None]
    return c, np.clip(shape * 1.4, 0, 1)

save("flame", *flame(32, 200, "fire"))
save("small_flame", *flame(32, 201, "fire"))
save("soul_fire_flame", *flame(32, 202, "soul"))

def glow_dot(n, core_r, halo, color, seed=0, streak=False):
    x, y = grid(n)
    r = np.sqrt(x * x + y * y)
    a = np.exp(-(r / core_r) ** 2) + np.exp(-r * halo) * 0.5
    if streak:
        a += np.exp(-np.abs(y) * 22) * np.exp(-np.abs(x) * 2.2) * 0.7 + np.exp(-np.abs(x) * 22) * np.exp(-np.abs(y) * 2.2) * 0.7
    a = np.clip(a, 0, 1) * np.clip(1.15 - r, 0, 1)
    c = col(color, (n, n)) * (1 - a[..., None] * 0.4) + a[..., None] * 0.4
    return c, a

save("lava", *glow_dot(32, 0.35, 5, [1.0, 0.45, 0.08]))
save("glow", *glow_dot(32, 0.25, 4, [0.6, 1.0, 0.85]))
save("flash", *glow_dot(64, 0.5, 3, [1.0, 1.0, 1.0]))
for i in range(8):
    save(f"spark_{i}", *glow_dot(32, 0.22 - i * 0.02, 6 + i, [1.0, 1.0, 1.0], streak=(i < 4)))
    save(f"glitter_{i}", *glow_dot(32, 0.18 - i * 0.015, 7, [1.0, 1.0, 1.0], streak=True))

# Magic potion swirls (tinted in game)
for i in range(8):
    x, y = grid(32)
    r = np.sqrt(x * x + y * y)
    ang = np.arctan2(y, x)
    swirl = 0.5 + 0.5 * np.sin(ang * 2 + r * 9 - i * 0.8)
    a = np.exp(-((r - 0.45 + i * 0.03) / 0.22) ** 2) * (0.4 + 0.6 * swirl) + np.exp(-(r / 0.18) ** 2) * 0.8
    a *= (1 - i / 10)
    save(f"effect_{i}", np.ones((32, 32)), a)
    save(f"spell_{i}", np.ones((32, 32)), a)

# Bubbles: refractive rim with a specular highlight
x, y = grid(32)
r = np.sqrt(x * x + y * y)
rim = np.exp(-((r - 0.78) / 0.09) ** 2)
hl = np.exp(-(((x + 0.32) ** 2 + (y + 0.35) ** 2) / 0.03))
save("bubble", col([0.75, 0.9, 1.0], (32, 32)) + hl[..., None] * 0.5, np.clip(rim * 0.9 + hl + (r < 0.78) * 0.12, 0, 1))
for i in range(5):
    k = i / 4
    ring = np.exp(-((r - 0.6 - k * 0.35) / (0.05 + k * 0.03)) ** 2) * (1 - k)
    dots = (fbm(32, 300 + i, 2, 6) > 0.6) * ring * 1.5
    save(f"bubble_pop_{i}", col([0.8, 0.95, 1.0], (32, 32)), np.clip(ring + dots, 0, 1))

# Splash droplets
for i in range(4):
    a = np.zeros((32, 32))
    for _ in range(6 + i * 2):
        cx, cy, s = rng.uniform(-0.7, 0.7), rng.uniform(-0.7, 0.7), rng.uniform(0.06, 0.18)
        a += np.exp(-(((x - cx) ** 2 + (y - cy) ** 2) / (s * s)))
    save(f"splash_{i}", col([0.85, 0.95, 1.0], (32, 32)), np.clip(a, 0, 1) * (1 - i * 0.15))

# Drips
x, y = grid(32)
drop = np.exp(-((x / 0.22) ** 2 + ((y - 0.15) / 0.35) ** 2))
save("drip_hang", np.ones((32, 32)), np.clip(drop * 1.3, 0, 1))
save("drip_fall", np.ones((32, 32)), np.clip(np.exp(-((x / 0.2) ** 2 + (y / 0.5) ** 2)) * 1.3, 0, 1))
save("drip_land", np.ones((32, 32)), np.clip(np.exp(-((x / 0.7) ** 2 + ((y - 0.6) / 0.12) ** 2)) * 1.2, 0, 1))

# Combat hits: sharp energetic starbursts
def starburst(color, seed):
    x, y = grid(32)
    r = np.sqrt(x * x + y * y); ang = np.arctan2(y, x)
    spikes = np.abs(np.sin(ang * 4 + seed)) ** 12 + np.abs(np.sin(ang * 3 + seed * 2)) ** 20 * 0.6
    a = np.clip(spikes * np.exp(-r * 2.5) * 1.4 + np.exp(-(r / 0.2) ** 2), 0, 1)
    return col(color, (32, 32)) * 0.6 + a[..., None] * 0.4, a
save("critical_hit", *starburst([1.0, 0.95, 0.8], 0.3))
save("enchanted_hit", *starburst([0.85, 0.7, 1.0], 0.9))

# Sweep attack: a smooth crescent arc that fades as it travels
for i in range(8):
    x, y = grid(64)
    r = np.sqrt(x * x + (y + 0.4) ** 2)
    ang = np.arctan2(y + 0.4, x)
    arc = np.exp(-((r - 0.85) / 0.1) ** 2) * np.clip(np.sin(ang), 0, 1) ** 1.5
    lead = np.clip((ang - (0.4 + i * 0.25)) * 2.0, 0, 1)
    a = arc * (1 - lead * 0.8) * (1 - i / 9)
    save(f"sweep_{i}", np.ones((64, 64)) * 0.95, np.clip(a * 1.5, 0, 1))

# Explosion: expanding fire ball that cools into smoke
for i in range(16):
    k = i / 15
    x, y = grid(64)
    nz = fbm(64, 500 + i, 5, 3)
    r = np.sqrt(x * x + y * y) + (nz - 0.5) * 0.5
    a = np.clip(1 - r / (0.45 + k * 0.5), 0, 1) ** 0.6 * (1 - k * 0.6)
    heat = np.clip((1 - k * 1.3) * (1.2 - r) * 1.4, 0, 1)
    fire = np.array([1.0, 0.55, 0.12]) * (1 - heat[..., None]) + np.array([1.0, 0.95, 0.7]) * heat[..., None]
    smoke = np.array([0.35, 0.33, 0.32]) * (0.7 + 0.6 * nz)[..., None]
    mixf = np.clip(k * 1.4 - 0.2 + (1 - nz) * 0.3, 0, 1)[..., None]
    save(f"explosion_{i}", fire * (1 - mixf) + smoke * mixf, a)

print("particles written:", len(os.listdir(OUT)))
