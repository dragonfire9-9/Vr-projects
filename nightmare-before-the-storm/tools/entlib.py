"""Skeleton builder, UV packer, texture painter and animation-clip authoring for skeletal entities.

Coordinates follow vanilla entity models: y points down, y=24 is the ground, -z is the creature's front.
Each cube carries a material; the texture is painted from the same layout the UVs come from, so models
and textures can never drift apart.
"""
import json, math, os
import numpy as np
from texlib import *

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'nightmarestorm')


class Mat:
    def __init__(self, colors, noise=0.35, cell=4, seed=1, pattern=None, glow=False, alpha=1.0, gradient=0.18):
        self.colors, self.noise, self.cell, self.seed = colors, noise, cell, seed
        self.pattern, self.glow, self.alpha, self.gradient = pattern, glow, alpha, gradient


class Cube:
    def __init__(self, frm, size, mat, inflate=0.0, front=None, sides=None, top=None):
        self.frm = [float(v) for v in frm]
        self.size = [int(v) for v in size]
        self.mat, self.inflate = mat, inflate
        self.front, self.sides, self.top = front, sides, top   # optional painters: f(img, glow, x, y, w, h)
        self.u = self.v = 0


class Bone:
    def __init__(self, name, parent, pivot, rotation=(0, 0, 0)):
        self.name, self.parent, self.pivot, self.rotation = name, parent, list(pivot), list(rotation)
        self.cubes = []

    def cube(self, frm, size, mat, **kw):
        c = Cube(frm, size, mat, **kw)
        self.cubes.append(c)
        return c


class Skeleton:
    def __init__(self, ident, scale=1.0, shadow=0.5):
        self.id, self.scale, self.shadow = ident, scale, shadow
        self.bones = []

    def bone(self, name, parent, pivot, rotation=(0, 0, 0)):
        b = Bone(name, parent, pivot, rotation)
        self.bones.append(b)
        return b

    def all_cubes(self):
        return [c for b in self.bones for c in b.cubes]

    def pack(self):
        cubes = sorted(self.all_cubes(), key=lambda c: -(c.size[2] + c.size[1]))
        need = sum((2 * (c.size[0] + c.size[2])) * (c.size[2] + c.size[1]) for c in cubes)
        widest = max(2 * (c.size[0] + c.size[2]) for c in cubes)
        W = 64
        while W < widest or W * W < need * 1.6:
            W *= 2
        x = y = shelf = 0
        for c in cubes:
            cw, ch = 2 * (c.size[0] + c.size[2]), c.size[2] + c.size[1]
            if x + cw > W:
                x, y, shelf = 0, y + shelf, 0
            c.u, c.v = x, y
            x += cw
            shelf = max(shelf, ch)
        H = y + shelf
        H = ((H + 15) // 16) * 16
        self.W, self.H = W, max(H, 16)

    def write(self):
        self.pack()
        out = {'texture_size': [self.W, self.H], 'scale': self.scale, 'shadow': self.shadow, 'bones': []}
        for b in self.bones:
            bj = {'name': b.name, 'pivot': b.pivot}
            if b.parent:
                bj['parent'] = b.parent
            if any(b.rotation):
                bj['rotation'] = b.rotation
            bj['cubes'] = [dict({'from': c.frm, 'size': c.size, 'uv': [c.u, c.v]}, **({'inflate': c.inflate} if c.inflate else {})) for c in b.cubes]
            out['bones'].append(bj)
        p = os.path.join(ROOT, 'skeletons', self.id + '.json')
        os.makedirs(os.path.dirname(p), exist_ok=True)
        json.dump(out, open(p, 'w'), indent=1)

    def paint(self, tex_id=None, recolor=None):
        """Paints every cube's unwrap; returns (texture, glow) arrays and saves them."""
        img = canvas(self.W, self.H)
        glow = canvas(self.W, self.H)
        any_glow = False
        for i, c in enumerate(self.all_cubes()):
            w, h, d = c.size
            m = c.mat if recolor is None else recolor(c.mat)
            regions = {
                'top': (c.u + d, c.v, w, d), 'bottom': (c.u + d + w, c.v, w, d),
                'right': (c.u, c.v + d, d, h), 'front': (c.u + d, c.v + d, w, h),
                'left': (c.u + d + w, c.v + d, d, h), 'back': (c.u + 2 * d + w, c.v + d, w, h)}
            for name, (x, y, rw, rh) in regions.items():
                if rw <= 0 or rh <= 0:
                    continue
                fill_region(img, x, y, rw, rh, m, m.seed * 31 + i * 7 + hash(name) % 97, name)
                if m.glow:
                    glow[y:y + rh, x:x + rw] = img[y:y + rh, x:x + rw]
                    any_glow = True
            if c.front:
                x, y, rw, rh = regions['front']
                if c.front(img, glow, x, y, rw, rh):
                    any_glow = True
            if c.sides:
                for nm in ('right', 'left', 'back'):
                    x, y, rw, rh = regions[nm]
                    c.sides(img, glow, x, y, rw, rh, nm)
            if c.top:
                x, y, rw, rh = regions['top']
                c.top(img, glow, x, y, rw, rh)
        tid = tex_id or self.id
        save(img, os.path.join(ROOT, 'textures', 'entity', tid + '.png'))
        gp = os.path.join(ROOT, 'textures', 'entity', tid + '_glow.png')
        if any_glow:
            save(glow, gp)
        elif os.path.exists(gp):
            os.remove(gp)
        return img, glow


def fill_region(img, x, y, w, h, m, seed, face):
    n = value_noise(max(w, 2), max(h, 2), max(1, m.cell), seed, 2)[:h, :w]
    f = 0.5 + (n - 0.5) * m.noise * 2
    if m.gradient and face not in ('top', 'bottom'):
        f = f - np.linspace(0, m.gradient, h)[:, None]
    if face == 'top':
        f = f + 0.08
    if face == 'bottom':
        f = f - 0.12
    region = ramp(np.clip(f, 0, 1), m.colors)
    if m.pattern == 'ribs' and face in ('front', 'back'):
        for yy in range(1, h, 3):
            region[yy, max(0, w // 4):w - w // 4, :3] *= 0.6
    elif m.pattern == 'cloth':
        for xx in range(0, w, 3):
            region[:, xx, :3] *= 0.82
    elif m.pattern == 'tatter':
        r = np.random.default_rng(seed)
        for xx in range(w):
            cut = int(r.integers(0, max(1, h // 3)))
            if cut:
                region[h - cut:, xx, 3] = 0
    elif m.pattern == 'plates':
        for yy in range(0, h, 4):
            region[yy, :, :3] *= 0.55
        region[:, 0, :3] *= 0.7
    elif m.pattern == 'scales':
        for yy in range(h):
            for xx in range(w):
                if (xx + (yy // 2) % 2) % 2 == 0 and yy % 2 == 0:
                    region[yy, xx, :3] *= 0.8
    elif m.pattern == 'veins':
        vn = value_noise(max(w, 2), max(h, 2), 2, seed + 5, 1)[:h, :w]
        mask = (vn > 0.46) & (vn < 0.54)
        region[mask, :3] = hexc('#ff5a30')[:3]
    region[..., 3] = region[..., 3] * m.alpha
    img[y:y + h, x:x + w] = region


# ---------------------------------------------------------------- face painters

def eyes(positions, color, glow=True, size=1, extra=None):
    """positions are (fx, fy) fractions of the face; returns a front painter."""
    def paint(img, gl, x, y, w, h):
        for fx, fy in positions:
            ex, ey = x + int(round(fx * (w - 1))), y + int(round(fy * (h - 1)))
            for dy in range(size):
                for dx in range(size):
                    px(img, ex + dx, ey + dy, color)
                    if glow:
                        px(gl, ex + dx, ey + dy, color)
        if extra:
            extra(img, gl, x, y, w, h)
        return glow
    return paint


def mouth(fy, color='#0a0606', width=0.5, teeth=None):
    def paint(img, gl, x, y, w, h):
        my = y + int(round(fy * (h - 1)))
        mw = max(1, int(w * width))
        mx = x + (w - mw) // 2
        for i in range(mw):
            px(img, mx + i, my, color)
            if teeth and i % 2 == 0:
                px(img, mx + i, my - 1, teeth)
    return paint


def chain(*painters):
    def paint(img, gl, x, y, w, h):
        g = False
        for p in painters:
            g = bool(p(img, gl, x, y, w, h)) or g
        return g
    return paint


def emblem(color, glow=False, shape='diamond'):
    def paint(img, gl, x, y, w, h):
        cx, cy = x + w // 2, y + h // 3
        pts = [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)] if shape == 'diamond' else [(0, 0), (0, 1), (0, -1), (1, 1), (-1, 1)]
        for dx, dy in pts:
            px(img, cx + dx, cy + dy, color)
            if glow:
                px(gl, cx + dx, cy + dy, color)
        return glow
    return paint


# ---------------------------------------------------------------- animation authoring

class Anim:
    """Collects clips for one entity, written as {clip: {length, loop, bones}}."""
    def __init__(self, ident):
        self.id = ident
        self.clips = {}

    def clip(self, name, length, loop=False):
        c = {'length': length, 'loop': loop, 'bones': {}}
        self.clips[name] = c
        return ClipB(c)

    def write(self):
        p = os.path.join(ROOT, 'animations', self.id + '.json')
        os.makedirs(os.path.dirname(p), exist_ok=True)
        json.dump(self.clips, open(p, 'w'), separators=(',', ':'))


def r1(v):
    return [round(float(a), 2) for a in v]


class ClipB:
    def __init__(self, c):
        self.c = c

    def keys(self, bone, channel, frames):
        """frames: [(t, [x,y,z])...]"""
        self.c['bones'].setdefault(bone, {})[channel] = [[round(t, 2), r1(v)] for t, v in frames]
        return self

    def rot(self, bone, frames):
        return self.keys(bone, 'rotation', frames)

    def pos(self, bone, frames):
        return self.keys(bone, 'position', frames)

    def scale(self, bone, frames):
        return self.keys(bone, 'scale', frames)

    def wave(self, bone, amp, phase=0.0, offset=(0, 0, 0), freq=1, channel='rotation', samples=8):
        """Looping sinusoid: value = offset + amp * sin(2pi*(freq*t/len + phase))."""
        L = self.c['length']
        fr = []
        for i in range(samples + 1):
            t = L * i / samples
            s = math.sin(2 * math.pi * (freq * i / samples + phase))
            fr.append((t, [offset[k] + amp[k] * s for k in range(3)]))
        return self.keys(bone, channel, fr)


def hold_curve(L, peaks):
    """peaks: [(t, value_vec)], always starts and ends at 0 for one-shot actions."""
    fr = [(0, [0, 0, 0])] + [(t, v) for t, v in peaks]
    if peaks[-1][0] < L:
        fr.append((L, [0, 0, 0]))
    return fr


# Standard locomotion for bipeds. `s` scales swing amplitude; `hunch` leans the body.
def biped_basics(a, legs=('leg_left', 'leg_right'), arms=('arm_left', 'arm_right'), s=1.0, hunch=0.0, body='body', head='head',
                 walk_len=24, arm_swing=0.6, idle_sway=1.0):
    ll, lr = legs
    al, ar = arms
    c = a.clip('idle', 80, True)
    c.wave(body, [1.5 * idle_sway, 0, 1.0 * idle_sway], 0, (hunch, 0, 0), samples=8)
    c.wave(head, [2 * idle_sway, 3 * idle_sway, 0], 0.25)
    if al:
        c.wave(al, [2, 0, -2], 0.1, (0, 0, -3))
        c.wave(ar, [2, 0, 2], 0.6, (0, 0, 3))
    for name, length, amp, lean in (('walk', walk_len, 32, 4), ('run', int(walk_len * 0.6), 52, 12), ('stalk', int(walk_len * 1.6), 22, 14)):
        c = a.clip(name, length, True)
        c.wave(ll, [amp * s, 0, 0], 0)
        c.wave(lr, [amp * s, 0, 0], 0.5)
        if al:
            c.wave(al, [amp * s * arm_swing, 0, 0], 0.5, (-8 if name == 'stalk' else 0, 0, -3))
            c.wave(ar, [amp * s * arm_swing, 0, 0], 0, (-8 if name == 'stalk' else 0, 0, 3))
        c.wave(body, [2, 3, 0], 0.25, (hunch + lean, 0, 0), freq=2)
        c.wave(body, [0, 0.6, 0], 0, (0, 0, 0), freq=2, channel='position')
        if name == 'stalk':
            c.wave(head, [0, 8, 0], 0.1, (-6, 0, 0))
    c = a.clip('combat_idle', 30, True)
    c.wave(body, [2, 0, 0], 0, (hunch + 10, 0, 0))
    if al:
        c.wave(al, [3, 0, 0], 0.2, (-25, 0, -10))
        c.wave(ar, [3, 0, 0], 0.7, (-25, 0, 10))
    c.wave(ll, [0, 0, 0], 0, (-10, 0, -4)); c.wave(lr, [0, 0, 0], 0, (10, 0, 4))
    c = a.clip('observe', 60, True)
    c.rot(head, [(0, [0, 0, 0]), (15, [0, 0, 28]), (40, [0, 0, 32]), (60, [0, 0, 0])])
    c.wave(body, [1, 0, 0], 0, (hunch, 0, 0))
    c = a.clip('death', 24)
    c.rot('root', [(0, [0, 0, 0]), (6, [-12, 0, 6]), (16, [-88, 0, 10]), (24, [-90, 0, 10])])
    c.pos('root', [(0, [0, 0, 0]), (16, [0, -1, 0]), (24, [0, -1.5, 0])])
    if al:
        c.rot(al, [(0, [0, 0, 0]), (10, [-60, 0, -30]), (24, [-160, 0, -40])])
        c.rot(ar, [(0, [0, 0, 0]), (10, [-50, 0, 30]), (24, [-150, 0, 35])])
    c.rot(head, [(0, [0, 0, 0]), (24, [20, 0, 30])])


def quad_basics(a, legs, body='body', head='head', tail=None, walk_len=16):
    """legs: [(front_left, front_right, back_left, back_right)] bone names."""
    fl, fr, bl, br = legs
    c = a.clip('idle', 60, True)
    c.wave(body, [1, 0, 0], 0)
    c.wave(head, [3, 4, 0], 0.3)
    if tail:
        c.wave(tail, [5, 10, 0], 0, (-15, 0, 0))
    for name, length, amp in (('walk', walk_len, 30), ('run', int(walk_len * 0.55), 50), ('stalk', int(walk_len * 1.5), 18)):
        c = a.clip(name, length, True)
        c.wave(fl, [amp, 0, 0], 0); c.wave(br, [amp, 0, 0], 0.05)
        c.wave(fr, [amp, 0, 0], 0.5); c.wave(bl, [amp, 0, 0], 0.55)
        c.wave(body, [3 if name == 'run' else 1.5, 0, 0], 0, (6 if name == 'stalk' else 0, 0, 0), freq=2)
        c.wave(head, [4, 0, 0], 0.2, (12 if name == 'stalk' else 0, 0, 0), freq=2)
        if tail:
            c.wave(tail, [10, 12, 0], 0, (-20 if name != 'stalk' else 10, 0, 0), freq=2)
    c = a.clip('combat_idle', 24, True)
    c.wave(body, [2, 0, 0], 0, (8, 0, 0))
    c.wave(head, [4, 6, 0], 0, (14, 0, 0), freq=2)
    c = a.clip('death', 20)
    c.rot('root', [(0, [0, 0, 0]), (12, [0, 0, 80]), (20, [0, 0, 90])])
    c.pos('root', [(0, [0, 0, 0]), (20, [0, -2, 0])])
    for leg in legs:
        c.rot(leg, [(0, [0, 0, 0]), (20, [40, 0, 0])])
