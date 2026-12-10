"""Particle sprites + definitions, projectile orbs, horror apparitions and the mod logo."""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from texlib import *

RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
ROOT = os.path.join(RES, 'assets', 'nightmarestorm')
NS = 'nightmarestorm'


def radial(size, inner, outer, falloff=2.0, core=0.0):
    img = canvas(size, size)
    c = (size - 1) / 2
    ci, co = hexc(inner), hexc(outer)
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / (size / 2)
            if d > 1:
                continue
            t = d ** 0.8
            col = ci * (1 - t) + co * t
            col[3] = max(0.0, 1 - d) ** (1 / falloff) if d > core else 1.0
            img[y, x] = col
    return img


# Particle look: (frames, painter(frame, n) -> 8x8 image). Particles are tinted in code, so most are near-white.
def soft_dot(f, n, size=8):
    return radial(size, '#ffffff', '#ffffff', 1.5 + f * 0.5)


def sparkle(f, n):
    img = canvas(8, 8)
    L = 3 - f % 3
    for i in range(-L, L + 1):
        a = 1 - abs(i) / (L + 1)
        px(img, 3 + i, 3, '#ffffff', a); px(img, 3, 3 + i, '#ffffff', a)
    px(img, 3, 3, '#ffffff')
    return img


def puff(f, n):
    img = canvas(8, 8)
    r = np.random.default_rng(f + 7)
    nz = value_noise(8, 8, 4, f + 3, 2)
    for y in range(8):
        for x in range(8):
            d = math.hypot(x - 3.5, y - 3.5) / 4
            a = max(0, 1 - d) * (0.5 + nz[y, x] * 0.7)
            if a > 0.05:
                img[y, x] = [1, 1, 1, min(1, a)]
    return img


def ring(f, n):
    img = canvas(8, 8)
    rad = 1 + f * 0.8
    for y in range(8):
        for x in range(8):
            d = abs(math.hypot(x - 3.5, y - 3.5) - rad)
            if d < 0.9:
                img[y, x] = [1, 1, 1, 1 - d]
    return img


def rune(f, n):
    glyphs = [["..x..", ".x.x.", "x...x", ".x.x.", "..x.."], ["x...x", ".x.x.", "..x..", "..x..", "..x.."],
              ["xxxxx", "..x..", ".x.x.", "x...x", "....."], ["x.x.x", "x.x.x", "xxxxx", "..x..", "..x.."]]
    img = canvas(8, 8)
    for y, row in enumerate(glyphs[f % 4]):
        for x, ch in enumerate(row):
            if ch == 'x':
                px(img, x + 1, y + 1, '#ffffff')
    return img


def shard(f, n):
    img = canvas(8, 8)
    pts = [[(2, 2), (5, 2), (4, 5)], [(1, 3), (6, 1), (5, 5), (2, 6)], [(3, 1), (6, 4), (2, 6)], [(2, 2), (6, 3), (3, 6)]][f % 4]
    from PIL import Image, ImageDraw
    im = Image.new('L', (8, 8), 0)
    ImageDraw.Draw(im).polygon(pts, fill=255)
    m = np.array(im) > 0
    img[m] = [1, 1, 1, 1]
    img[m, :3] *= 0.85
    return img


def streak(f, n):
    img = canvas(8, 8)
    for i in range(8):
        px(img, i, 3, '#ffffff', 0.25 + 0.75 * i / 7)
        if i > 4:
            px(img, i, 4, '#ffffff', 0.4)
    return img


def footprint(f, n):
    img = canvas(8, 8)
    for (x, y) in [(3, 1), (4, 1), (2, 2), (3, 2), (4, 2), (5, 2), (2, 3), (3, 3), (4, 3), (5, 3), (3, 4), (4, 4), (3, 6), (4, 6), (3, 5), (4, 5)]:
        px(img, x, y, '#ffffff')
    return img


def ember(f, n):
    return radial(8, '#ffffff', '#ffffff', 0.6 + f * 0.3, core=0.15)


PARTICLES = {
    'ethereal_mote': (3, soft_dot), 'spirit_dust': (3, sparkle), 'mist': (4, puff), 'crimson_energy': (3, ember),
    'corrupted_smoke': (4, puff), 'ember': (3, ember), 'distorted_light': (4, ring), 'ghost_trail': (3, soft_dot),
    'residue': (3, sparkle), 'portal_warp': (4, ring), 'spark': (3, sparkle), 'debris': (4, shard), 'footprint': (1, footprint),
    'rune': (4, rune), 'energy_burst': (4, ring), 'storm_streak': (2, streak), 'blood_mist': (4, puff), 'ash': (4, shard),
}


def particles():
    for name, (n, fn) in PARTICLES.items():
        texs = []
        for f in range(n):
            tn = f'{name}_{f}'
            save(fn(f, n), os.path.join(ROOT, 'textures', 'particle', tn + '.png'))
            texs.append(f'{NS}:{tn}')
        os.makedirs(os.path.join(ROOT, 'particles'), exist_ok=True)
        json.dump({'textures': texs}, open(os.path.join(ROOT, 'particles', name + '.json'), 'w'))


def orbs():
    for name, inner, outer in (('storm', '#ffffff', '#4aa0ff'), ('ash', '#ffd890', '#6a2a10'), ('debris', '#8a8070', '#2a2622'),
                               ('veil', '#f0e8ff', '#5a3a8a'), ('lumen', '#fffbe0', '#ffc040')):
        img = radial(32, inner, outer, 1.4, core=0.18)
        if name == 'storm':
            line(img, 10, 6, 16, 16, '#ffffff'); line(img, 16, 16, 13, 26, '#ffffff')
        if name == 'debris':
            img = canvas(32, 32)
            from PIL import Image, ImageDraw
            im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
            ImageDraw.Draw(im).polygon([(6, 10), (20, 4), (28, 14), (22, 28), (8, 24)], fill=(92, 86, 78, 255), outline=(30, 26, 24, 255))
            img = np.array(im) / 255.0
            img = cracks(img, 5, 3, '#1e1a18', 10)
        save(img, os.path.join(ROOT, 'textures', 'entity', f'orb_{name}.png'))


def apparitions():
    # A tall, too-thin figure: black, soft edged, with two pinprick eyes.
    W, H = 32, 96
    img = canvas(W, H)
    for y in range(H):
        for x in range(W):
            cx = 15.5
            if y < 18:
                w = 5.5 if y > 3 else 3 + y * 0.6
                d = abs(x - cx) - w
            elif y < 60:
                w = 6 + (y - 18) * 0.04
                arm = abs(x - cx) - (9 + (y - 18) * 0.05)
                d = min(abs(x - cx) - w, max(arm, -(abs(x - cx) - 7.5)) if y < 58 else 9)
            else:
                d = min(abs(x - (cx - 3)) - 1.7, abs(x - (cx + 3)) - 1.7)
            if d < 1.2:
                a = 1.0 if d < 0 else (1.2 - d) / 1.2
                img[y, x] = [0.02, 0.02, 0.03, a * (0.9 if y < 92 else 0.9 * (96 - y) / 4)]
    for ex in (13, 18):
        px(img, ex, 10, '#e8f0ff')
    save(img, os.path.join(ROOT, 'textures', 'misc', 'silhouette.png'))
    save(radial(32, '#fff6d8', '#ffb040', 1.2, core=0.1), os.path.join(ROOT, 'textures', 'misc', 'distant_light.png'))


def logo():
    W, H = 256, 128
    img = canvas(W, H)
    sky = value_noise(W, H, 32, 900, 4)
    for y in range(H):
        t = y / H
        img[y, :, :3] = np.array([0.05, 0.05, 0.09]) * (1 - t) + np.array([0.12, 0.08, 0.14]) * t
        img[y, :, 3] = 1
    img[..., :3] += (sky[..., None] - 0.5) * 0.08
    # The storm eye.
    for y in range(H):
        for x in range(W):
            d = math.hypot(x - 190, y - 40)
            if d < 38:
                v = 0.5 + 0.5 * math.sin(math.atan2(y - 40, x - 190) * 4 + d * 0.3)
                img[y, x, :3] += np.array([0.15, 0.25, 0.4]) * v * (1 - d / 38)
    line(img, 190, 40, 176, 80, '#e8f8ff'); line(img, 176, 80, 184, 96, '#e8f8ff')
    # Mansion silhouette on a hill with one lit window.
    from PIL import Image, ImageDraw
    im = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')
    d = ImageDraw.Draw(im)
    d.ellipse((-40, 100, 300, 200), fill=(8, 6, 10, 255))
    d.polygon([(40, 104), (40, 62), (60, 44), (80, 62), (80, 70), (120, 70), (120, 50), (134, 34), (148, 50), (148, 104)], fill=(6, 5, 8, 255))
    d.rectangle((88, 58, 92, 70), fill=(6, 5, 8, 255))
    d.rectangle((128, 56, 134, 64), fill=(230, 170, 70, 255))
    for x in range(48, 76, 9):
        d.rectangle((x, 76, x + 4, 84), fill=(20, 16, 22, 255))
    d.line((30, 104, 24, 70, 18, 60), fill=(6, 5, 8, 255), width=2)
    d.line((24, 80, 12, 72), fill=(6, 5, 8, 255), width=1)
    im.save(os.path.join(RES, 'nightmarestorm_logo.png'))
    # Also used as the resource-pack icon.
    im.resize((128, 64)).crop((32, 0, 96, 64)).save(os.path.join(RES, 'pack.png'))


if __name__ == '__main__':
    particles(); orbs(); apparitions(); logo()
    print('fx ok')
