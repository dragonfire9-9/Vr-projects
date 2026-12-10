"""Generates block textures, block models, blockstates and block item models."""
import json, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(__file__))
from texlib import *

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'nightmarestorm')
TEX = os.path.join(ROOT, 'textures', 'block')
NS = 'nightmarestorm'


def wjson(rel, obj):
    p = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f:
        json.dump(obj, f, indent=2)


def tex(name, img):
    save(img, os.path.join(TEX, name + '.png'))


def b(name):
    return f'{NS}:block/{name}'

# ------------------------------------------------------------------ textures

def gen_textures():
    S = 16
    tex('ashgrave_planks', tile_planks(S, S, ['#2a1a12', '#3e281b', '#553826', '#6b4a33'], 11))
    fb = tile_planks(S, S, ['#1d130d', '#2e1f15', '#433021', '#55402d'], 12, plank_h=4)
    fb = speckle(fb, 13, '#0d0806', 0.04)
    tex('ashgrave_floorboards', fb)
    # Wainscot panel: raised panel with bevel.
    p = tile_planks(S, S, ['#24170f', '#352318', '#4a3121', '#5c3f2b'], 14, plank_h=16, knots=False)
    for i in range(16):
        px(p, i, 0, '#140c08'); px(p, i, 15, '#140c08'); px(p, 0, i, '#140c08'); px(p, 15, i, '#140c08')
    for i in range(3, 13):
        px(p, i, 3, '#6e5039', 0.6); px(p, 3, i, '#6e5039', 0.6); px(p, i, 12, '#120a06', 0.7); px(p, 12, i, '#120a06', 0.7)
    tex('ashgrave_panel', p)
    # Damask wallpaper.
    n = value_noise(S, S, 8, 15, 2)
    wp = ramp(n * 0.3 + 0.35, ['#3a0d12', '#4f1419', '#5e1a1f'])
    motif = ["....x...", "...xxx..", "..x.x.x.", ".xx.x.xx", "..x.x.x.", "...xxx..", "....x...", "........"]
    for oy in (0, 8):
        for ox in (0, 8):
            sx = 4 if oy == 8 else 0
            for y, row in enumerate(motif):
                for x, c in enumerate(row):
                    if c == 'x':
                        px(wp, (ox + x + sx) % 16, (oy + y) % 16, '#8a6a3a', 0.55)
    wp = speckle(wp, 16, '#1a0507', 0.05, 0.6)
    tex('ashgrave_wallpaper', wp)
    torn = wp.copy()
    under = tile_planks(S, S, ['#2a1a12', '#3e281b', '#553826'], 17)
    hole = value_noise(S, S, 8, 18, 2)
    m = hole > 0.55
    torn[m] = under[m]
    edge = (hole > 0.5) & (hole <= 0.55)
    torn[edge, :3] = hexc('#c9b48a')[:3]
    tex('ashgrave_wallpaper_torn', torn)
    # Bookshelf.
    bs = tile_planks(S, S, ['#2a1a12', '#3e281b', '#553826'], 19, plank_h=8)
    r = np.random.default_rng(20)
    books = ['#4a1418', '#1f3a2a', '#2a2a4a', '#5a4a2a', '#3a1a3a', '#20201c', '#6a5a4a']
    for shelf in (1, 9):
        x = 1
        while x < 15:
            bw = int(r.integers(1, 3)); bh = int(r.integers(4, 7))
            col = books[r.integers(0, len(books))]
            rect(bs, x, shelf + 6 - bh, min(14, x + bw - 1), shelf + 5, col)
            px(bs, x, shelf + 6 - bh, '#c9a86a', 0.5)
            x += bw + (1 if r.random() < 0.2 else 0)
    tex('ashgrave_bookshelf', bs)
    br = tile_bricks(S, S, ['#3c3836', '#4c4644', '#5c5452'], '#221e1e', 21)
    br = cracks(br, 22, 1); br = speckle(br, 23, '#2c3a28', 0.04, 0.5)
    tex('ashgrave_bricks', br)
    tl = canvas(S, S)
    n = value_noise(S, S, 4, 24, 2)
    for y in range(S):
        for x in range(S):
            dark = ((x // 8) + (y // 8)) % 2 == 0
            c = ramp(np.array([n[y, x] * 0.4 + 0.3]), ['#141214', '#222024', '#302c30'] if dark else ['#6a645e', '#7c766e', '#8e877e'])[0]
            tl[y, x] = c
    for i in range(S):
        px(tl, i, 0, '#0a080a', 0.6); px(tl, 0, i, '#0a080a', 0.6); px(tl, i, 8, '#0a080a', 0.6); px(tl, 8, i, '#0a080a', 0.6)
    tex('ashgrave_tiles', cracks(tl, 25, 1))
    mb = ramp(value_noise(S, S, 8, 26, 3) * 0.5 + 0.4, ['#b8b2aa', '#d0cac2', '#e4e0da'])
    vein = value_noise(S, S, 4, 27, 2)
    mb[(vein > 0.48) & (vein < 0.52), :3] = hexc('#7a746e')[:3]
    tex('cracked_marble', cracks(mb, 28, 1, '#8a847c', 6))
    sl = ramp(value_noise(S, S, 4, 29, 3), ['#26282c', '#33363b', '#41454b'])
    for y in (0, 5, 10):
        for x in range(S):
            px(sl, x, y, '#14161a', 0.7)
    tex('ashgrave_slate', sl)
    gl = canvas(S, S)
    for i in range(S):
        for e in (0, 15):
            px(gl, i, e, '#2a2620'); px(gl, e, i, '#2a2620')
    smear = value_noise(S, S, 8, 30, 3)
    for y in range(1, 15):
        for x in range(1, 15):
            gl[y, x] = np.array([0.55, 0.58, 0.5, 0.18 + 0.45 * max(0, smear[y, x] - 0.45)])
    # A faint, broken glint and a few grime specks — anything stronger tiles into a visible grid on a wall.
    for i, a in zip(range(3, 8), (0.10, 0.16, 0.0, 0.12, 0.07)):
        if a: px(gl, i, 13 - i, '#ffffff', a)
    for (x, y) in ((10, 4), (11, 9), (5, 10), (12, 12)):
        px(gl, x, y, '#2a2620', 0.25)
    tex('grimy_glass', gl)

    # Portrait frame and paintings.
    fr = ramp(value_noise(S, S, 4, 31, 2) * 0.5 + 0.25, ['#3a2810', '#6a4a1a', '#a07a30'])
    tex('portrait_frame', fr)
    gen_portraits()

    # Candles, metal, flames.
    tex('candelabra_metal', ramp(value_noise(S, S, 4, 32, 2), ['#2a2420', '#5a4a38', '#8a7450']))
    wax = ramp(value_noise(S, S, 4, 33, 2) * 0.4 + 0.4, ['#bfb39a', '#ddd3bc', '#efe8d8'])
    tex('candle_wax', wax)
    tex('ritual_wax', ramp(value_noise(S, S, 4, 34, 2) * 0.4 + 0.3, ['#120e10', '#221a1e', '#30262a']))
    fl = canvas(S, S)
    shape = ["................", "................", ".......x........", "......xxx.......", "......xxx.......", ".....xxxxx......",
             ".....xxyxx......", ".....xyyyx......", "....xxyzyxx.....", "....xyyzyyx.....", "....xyzzzyx.....", ".....xyzyx......",
             ".....xxyxx......", "......xxx.......", "................", "................"]
    for y, row in enumerate(shape):
        for x, c in enumerate(row):
            if c != '.':
                px(fl, x, y, {'x': '#e05a10', 'y': '#ffb030', 'z': '#fff6c0'}[c])
    tex('flame', fl)
    # Clock.
    ck = tile_planks(S, S, ['#1e120a', '#2e1c10', '#3e2816'], 35, plank_h=16, knots=False)
    tex('clock_side', ck)
    cf = ck.copy()
    for y in range(2, 9):
        for x in range(3, 13):
            if (x - 7.5) ** 2 + (y - 5.5) ** 2 <= 16:
                px(cf, x, y, '#d8ccaa')
    for a in range(12):
        ang = a / 12 * 6.283
        px(cf, round(7.5 + 3.3 * np.cos(ang)), round(5.5 + 3.3 * np.sin(ang)), '#2a2018')
    line(cf, 8, 5, 8, 3, '#100a06'); line(cf, 8, 5, 10, 6, '#100a06')
    rect(cf, 6, 10, 9, 14, '#0c0806')
    line(cf, 7, 10, 7, 12, '#8a7450'); rect(cf, 6, 12, 8, 13, '#b8963a')
    tex('clock_front', cf)
    tex('clock_top', ramp(value_noise(S, S, 4, 36, 2), ['#1a0f08', '#2a1a10']))

    # Rune stones.
    def runes(seed, color):
        g = canvas(S, S)
        r = np.random.default_rng(seed)
        glyphs = [[(0, 0), (0, 1), (0, 2), (1, 1)], [(0, 0), (1, 1), (2, 2), (0, 2), (2, 0)], [(1, 0), (0, 1), (2, 1), (1, 2)],
                  [(0, 0), (1, 0), (2, 0), (1, 1), (1, 2)], [(0, 2), (1, 1), (2, 0), (2, 1), (2, 2)]]
        for gy in (2, 7, 11):
            for gx in (2, 7, 11):
                if r.random() < 0.75:
                    for dx, dy in glyphs[r.integers(0, len(glyphs))]:
                        px(g, gx + dx, gy + dy, color)
        return g
    rf = ramp(value_noise(S, S, 4, 37, 3), ['#1a1420', '#2a2032', '#3a2e46'])
    tex('rift_frame', blend(rf, shade(runes(38, '#5a3a7a'), 1)))
    tex('rift_frame_runes', runes(38, '#d8a0ff'))
    cs = ramp(value_noise(S, S, 4, 39, 3) * 0.6 + 0.2, ['#5a5650', '#6e6a62', '#827d74'])
    # No crack: a single feature on a plain stone tiles into an obvious grid across a wall.
    tex('cathedral_stone', speckle(cs, 40, '#4e4a44', 0.05, 0.6))
    tex('cathedral_bricks', tile_bricks(S, S, ['#57534c', '#6a665e', '#7c7870'], '#34312c', 41, bw=8, bh=8))
    cc = ramp(value_noise(S, S, 4, 42, 2) * 0.5 + 0.25, ['#4a4640', '#5e5a52', '#6e6a62'])
    for i in range(S):
        px(cc, i, 0, '#2a2824'); px(cc, i, 15, '#2a2824'); px(cc, 0, i, '#2a2824'); px(cc, 15, i, '#2a2824')
    tex('carved_cathedral_stone', blend(cc, runes(43, '#3a3630')))
    tex('carved_cathedral_stone_runes', runes(43, '#ffd890'))
    pil = ramp(value_noise(S, S, 4, 44, 2) * 0.5 + 0.3, ['#5a5650', '#6e6a62', '#827d74'])
    for x in (2, 6, 9, 13):
        for y in range(S):
            px(pil, x, y, '#3a3732', 0.5)
    tex('cathedral_pillar', pil)
    pt = ramp(value_noise(S, S, 4, 45, 2), ['#5e5a52', '#726e66'])
    for y in range(S):
        for x in range(S):
            if abs(((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 - 6) < 0.7:
                px(pt, x, y, '#3a3732')
    tex('cathedral_pillar_top', pt)

    def stained(colors, lead, seed):
        g = canvas(S, S)
        r = np.random.default_rng(seed)
        cells = [(r.integers(0, 16), r.integers(0, 16), colors[i % len(colors)]) for i in range(7)]
        for y in range(S):
            for x in range(S):
                d = sorted(((min(abs(x - cx), 16 - abs(x - cx)) ** 2 + min(abs(y - cy), 16 - abs(y - cy)) ** 2, c) for cx, cy, c in cells))
                if d[1][0] - d[0][0] < 3:
                    g[y, x] = hexc(lead)
                else:
                    g[y, x] = hexc(d[0][1], 0.72)
        return g
    tex('crimson_stained_glass', stained(['#8a1020', '#b02030', '#601018', '#c8a040'], '#1a1214', 46))
    tex('violet_stained_glass', stained(['#4a2080', '#6a30a0', '#302060', '#a080d0'], '#14121a', 47))

    tex('pale_soil', speckle(ramp(value_noise(S, S, 4, 48, 3), ['#8e8a84', '#a29d96', '#b5b0a8']), 49, '#6a665e', 0.06))
    tex('ashen_dirt', speckle(ramp(value_noise(S, S, 4, 50, 3), ['#3a3634', '#4a4644', '#5a5452']), 51, '#c8c2b8', 0.04))
    lg = canvas(S, S)
    bark = value_noise(S, S, 2, 52, 2)
    for y in range(S):
        for x in range(S):
            lg[y, x] = ramp(np.array([0.3 + 0.4 * bark[(y // 3) % S, x] + 0.2 * (x % 4 == 0)]), ['#2a2622', '#45403a', '#5a544c', '#6e675e'])[0]
    tex('deadwood_log', cracks(lg, 53, 1, '#2e2a26', 4))
    lt = canvas(S, S)
    for y in range(S):
        for x in range(S):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            lt[y, x] = hexc('#45403a') if d > 6.8 else (hexc('#7a6f62') if int(d) % 2 == 0 else hexc('#857a6c'))
    tex('deadwood_log_top', lt)
    tex('deadwood_planks', tile_planks(S, S, ['#4a453e', '#5e5850', '#726b62', '#857d72'], 54))
    tex('drowned_planks', speckle(tile_planks(S, S, ['#1e2a26', '#2c3a34', '#3a4a42', '#4a5a50'], 55), 56, '#5a7a50', 0.08, 0.7))
    tex('silt', ramp(value_noise(S, S, 4, 57, 3), ['#3c3a30', '#4c4a3e', '#5e5a4c']))
    cr = ramp(value_noise(S, S, 4, 58, 3), ['#3a0a0e', '#521216', '#6a1a1c'])
    tex('crimson_rock', cracks(cr, 59, 2, '#1a0405'))
    cu = ramp(value_noise(S, S, 2, 60, 2), ['#5a1014', '#7a1a1c', '#9a2a24'])
    tex('crimson_crust', speckle(cu, 61, '#d04a30', 0.05))
    vr = cr.copy()
    vein = value_noise(S, S, 8, 62, 3)
    vr[(vein > 0.47) & (vein < 0.53), :3] = hexc('#ff6a30')[:3]
    vr[(vein > 0.49) & (vein < 0.51), :3] = hexc('#ffd080')[:3]
    tex('veined_crimson_rock', vr)
    sb = canvas(S, S)
    n = value_noise(S, S, 4, 63, 2)
    for y in range(S):
        for x in range(S):
            sb[y, x] = ramp(np.array([0.25 + 0.4 * n[y, x] + (0.15 if x % 5 == 0 else 0)]), ['#101218', '#1c2028', '#2a303a'])[0]
    tex('storm_basalt', sb)
    st = ramp(value_noise(S, S, 4, 64, 2), ['#12141a', '#20242c'])
    for y in range(S):
        for x in range(S):
            if abs(((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 - 4) < 0.6:
                px(st, x, y, '#3a4a6a')
    tex('storm_basalt_top', st)
    sg = canvas(S, S)
    n = value_noise(S, S, 4, 65, 3)
    for y in range(S):
        for x in range(S):
            sg[y, x] = np.array([0.45 + 0.3 * n[y, x], 0.65 + 0.25 * n[y, x], 0.95, 0.35 + 0.3 * n[y, x]])
    line(sg, 2, 3, 7, 8, '#e8f8ff', 0.8); line(sg, 7, 8, 5, 13, '#e8f8ff', 0.8)
    tex('storm_glass', sg)
    sp = ramp(value_noise(S, S, 4, 66, 2), ['#1a2a3a', '#2a3e54', '#3a5470'])
    for y in range(S):
        px(sp, 7, y, '#5a7a9a', 0.7); px(sp, 8, y, '#5a7a9a', 0.7)
    tex('storm_spire', sp)
    spc = sp.copy()
    for y in range(S):
        px(spc, 7, y, '#c8f0ff'); px(spc, 8, y, '#ffffff')
        if y % 4 == 0:
            line(spc, 8, y, 12, y + 2, '#a0e0ff')
    tex('storm_spire_charged', spc)

    def plant(name, stem, cap, seed, glow=None):
        g = canvas(S, S)
        r = np.random.default_rng(seed)
        return g, r
    gc = canvas(S, S)
    for (cx, h) in ((4, 6), (10, 9), (7, 4)):
        line(gc, cx, 15, cx, 15 - h, '#b8b0a0')
        rect(gc, cx - 2, 15 - h - 1, cx + 2, 15 - h, '#3a6a8a')
        px(gc, cx - 1, 15 - h - 2, '#5a9ac0'); px(gc, cx, 15 - h - 2, '#7ac8f0'); px(gc, cx + 1, 15 - h - 2, '#5a9ac0')
        px(gc, cx, 15 - h - 1, '#a0f0ff')
    tex('gloomcap', gc)
    wg = canvas(S, S)
    r = np.random.default_rng(67)
    for i in range(9):
        x = int(r.integers(1, 15)); hgt = int(r.integers(5, 13)); lean = r.choice([-1, 0, 1])
        for k in range(hgt):
            px(wg, x + (lean if k > hgt * 0.6 else 0), 15 - k, ['#8a948e', '#a8b2ac', '#c4cec8'][k * 3 // hgt])
    tex('wraithgrass', wg)
    eb = canvas(S, S)
    line(eb, 8, 15, 8, 7, '#3a1a14'); line(eb, 8, 11, 5, 9, '#3a1a14'); line(eb, 8, 10, 11, 8, '#3a1a14')
    for (cx, cy) in ((8, 5), (5, 8), (11, 7)):
        for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):
            px(eb, cx + dx, cy + dy, '#e04a20')
        px(eb, cx, cy, '#ffe080')
    tex('ember_bloom', eb)

    # Portal: animated swirl (16 frames).
    frames = []
    for f in range(16):
        fr = canvas(S, S)
        for y in range(S):
            for x in range(S):
                dx, dy = x - 7.5, y - 7.5
                a = np.arctan2(dy, dx); d = (dx * dx + dy * dy) ** 0.5
                v = 0.5 + 0.5 * np.sin(a * 3 + d * 0.9 - f * 0.39)
                fr[y, x] = np.array([0.35 + 0.4 * v, 0.1 + 0.15 * v, 0.55 + 0.4 * v, 0.6 + 0.3 * v])
        frames.append(fr)
    tex('rift_portal', np.concatenate(frames, axis=0))
    with open(os.path.join(TEX, 'rift_portal.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 2, 'interpolate': True}}, f)

    # Sealed gates: iron bars + coloured seal.
    for key, col in (('ashgrave', '#c8a040'), ('widow', '#c0c8e0'), ('storm', '#80c8ff')):
        g = canvas(S, S)
        for x in (1, 5, 10, 14):
            rect(g, x, 0, x + 1, 15, '#2a2a30')
            px(g, x, 0, '#4a4a54')
        rect(g, 0, 2, 15, 3, '#1e1e24'); rect(g, 0, 12, 15, 13, '#1e1e24')
        for y in range(5, 11):
            for x in range(5, 11):
                if (x - 7.5) ** 2 + (y - 7.5) ** 2 < 9:
                    px(g, x, y, col)
        px(g, 7, 7, '#100c10'); px(g, 8, 8, '#100c10'); px(g, 7, 8, '#100c10'); px(g, 8, 7, '#100c10')
        tex(f'sealed_gate_{key}', g)
    # Brazier / lantern.
    tex('brazier_metal', ramp(value_noise(S, S, 4, 68, 2), ['#18161a', '#2c2a30', '#45424a']))
    coals = ramp(value_noise(S, S, 2, 69, 2), ['#1a0a06', '#3a1408', '#2a0e06'])
    tex('brazier_coals', coals)
    hot = ramp(value_noise(S, S, 2, 70, 2), ['#802008', '#e06018', '#ffc050'])
    tex('brazier_embers', hot)
    vl = canvas(S, S)
    vl[:, :] = hexc('#e8f0ff', 0.85)
    for i in range(S):
        px(vl, i, 0, '#202428'); px(vl, i, 15, '#202428'); px(vl, 0, i, '#202428'); px(vl, 15, i, '#202428')
    tex('vigil_lantern_glass', vl)
    tex('vigil_lantern_metal', ramp(value_noise(S, S, 4, 71, 2), ['#1c2024', '#30363c', '#4a525a']))
    tex('light_anchor', canvas(S, S, hexc('#ffffff', 0.0)))


def gen_portraits():
    """Six subjects, four corruption stages each. Painted in a muted oil style, growing wrong."""
    S = 16
    bgs = {'guests': '#3a2a20', 'widow': '#1e1a24', 'king': '#2a2418', 'storm': '#141c28', 'edmund': '#2a1e18', 'landscape': '#2a3028'}
    for subject, bg in bgs.items():
        for stage in range(4):
            r = np.random.default_rng(hash((subject, stage)) & 0xFFFF)
            img = ramp(value_noise(S, S, 8, 80 + stage, 2) * 0.4 + 0.3, [bg, bg, '#5a4a3a'])
            def fig(x, top, skin='#c8a888', cloth='#2a1a14', eyes='#1a1010'):
                rect(img, x - 1, top, x + 1, top + 2, skin)
                rect(img, x - 2, top + 3, x + 2, 13, cloth)
                px(img, x - 1, top + 1, eyes); px(img, x + 1, top + 1, eyes)
            if subject == 'guests':
                fig(4, 4, cloth='#3a2a4a'); fig(8, 3, cloth='#2a3a2a'); fig(12, 4, cloth='#4a2a2a')
            elif subject == 'widow':
                rect(img, 6, 2, 10, 13, '#0c0a10'); rect(img, 7, 3, 9, 5, '#d8d0d8'); px(img, 7, 4, '#000000'); px(img, 9, 4, '#000000')
                for y in range(2, 14):
                    px(img, 5, y, '#2a2a3a', 0.5); px(img, 11, y, '#2a2a3a', 0.5)
            elif subject == 'king':
                rect(img, 6, 4, 10, 13, '#4a3a2a'); rect(img, 7, 4, 9, 6, '#a89880')
                for x in (6, 8, 10):
                    px(img, x, 2, '#c8a040'); px(img, x, 3, '#c8a040')
                rect(img, 6, 3, 10, 3, '#c8a040')
            elif subject == 'storm':
                for y in range(S):
                    for x in range(S):
                        d = ((x - 7.5) ** 2 + (y - 6) ** 2) ** 0.5
                        if d < 4:
                            px(img, x, y, '#a0c8ff', 0.4 * (1 - d / 4))
                line(img, 4, 1, 7, 6, '#e0f0ff'); line(img, 7, 6, 6, 10, '#e0f0ff')
            elif subject == 'edmund':
                fig(8, 3, skin='#d0b090', cloth='#1a1410')
                rect(img, 6, 2, 10, 2, '#3a3a3a')
            else:
                rect(img, 0, 10, 15, 15, '#2a3a24')
                rect(img, 6, 5, 10, 10, '#3a3634'); rect(img, 8, 3, 8, 5, '#3a3634')
                px(img, 7, 7, '#e0c060'); px(img, 9, 7, '#e0c060')
            # Corruption by stage: eyes bleed light, faces smear, figures turn to look out.
            if stage >= 1:
                for _ in range(stage * 3):
                    x, y = int(r.integers(1, 15)), int(r.integers(1, 15))
                    px(img, x, y, '#0a0608', 0.6)
            if stage >= 2:
                for y in range(S):
                    sh = int(r.integers(-1, 2)) if r.random() < 0.3 * stage else 0
                    img[y] = np.roll(img[y], sh, axis=0)
            if stage >= 3:
                for x in range(2, 14, 4):
                    px(img, x, 4, '#ff3030'); px(img, x + 1, 4, '#ff3030')
                img = cracks(img, 99, 3, '#000000', 10)
            save(img, os.path.join(TEX, f'portrait_{subject}_{stage}.png'))

# ------------------------------------------------------------------ models

CUBE_ALL = ['ashgrave_planks', 'ashgrave_floorboards', 'ashgrave_panel', 'ashgrave_wallpaper', 'ashgrave_wallpaper_torn',
            'ashgrave_bricks', 'ashgrave_tiles', 'cracked_marble', 'ashgrave_slate', 'pale_soil', 'ashen_dirt',
            'deadwood_planks', 'drowned_planks', 'silt', 'cathedral_stone', 'cathedral_bricks', 'crimson_rock',
            'crimson_crust', 'veined_crimson_rock']
RANDOM_ROTATION = {'cracked_marble', 'ashgrave_slate', 'pale_soil', 'ashen_dirt', 'silt', 'cathedral_stone', 'crimson_rock',
                   'crimson_crust', 'veined_crimson_rock'}
GLASS = ['grimy_glass', 'crimson_stained_glass', 'violet_stained_glass', 'storm_glass']
PILLARS = {'deadwood_log': ('deadwood_log', 'deadwood_log_top'), 'cathedral_pillar': ('cathedral_pillar', 'cathedral_pillar_top'),
           'storm_basalt': ('storm_basalt', 'storm_basalt_top')}
STAIRS = {'ashgrave_plank': 'ashgrave_planks', 'ashgrave_brick': 'ashgrave_bricks', 'cathedral_brick': 'cathedral_bricks'}
PLANTS = ['gloomcap', 'wraithgrass', 'ember_bloom']
ITEM_PARENT = {}


def emissive(elem):
    elem['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return elem


def full(texture, emis=False, cull=True):
    faces = {d: {'texture': texture, **({'cullface': d} if cull else {})} for d in ('north', 'south', 'east', 'west', 'up', 'down')}
    e = {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces}
    return emissive(e) if emis else e


def box(f, t, tex, faces=('north', 'south', 'east', 'west', 'up', 'down'), emis=False, uv=None):
    e = {'from': f, 'to': t, 'faces': {}}
    for d in faces:
        face = {'texture': tex}
        if uv:
            face['uv'] = uv
        e['faces'][d] = face
    return emissive(e) if emis else e


def flame_quads(cx, y, cz, size=4, h=5):
    s = size / 2
    return [
        emissive({'from': [cx - s, y, cz], 'to': [cx + s, y + h, cz], 'shade': False,
                  'faces': {'north': {'texture': '#flame', 'uv': [4, 2, 12, 14]}, 'south': {'texture': '#flame', 'uv': [4, 2, 12, 14]}}}),
        emissive({'from': [cx, y, cz - s], 'to': [cx, y + h, cz + s], 'shade': False,
                  'faces': {'east': {'texture': '#flame', 'uv': [4, 2, 12, 14]}, 'west': {'texture': '#flame', 'uv': [4, 2, 12, 14]}}}),
    ]


def model(name, obj):
    wjson(f'models/block/{name}.json', obj)


def state(name, obj):
    wjson(f'blockstates/{name}.json', obj)


def item_model(name, parent):
    wjson(f'models/item/{name}.json', {'parent': parent})


VANILLA = '/tmp/claude-0/s/096352927765/scratchpad/mcdata/assets/minecraft/blockstates/oak_stairs.json'
_STAIRS_TEMPLATE = None


def stairs_state(name, base):
    """Copies vanilla's stair blockstate mapping, retargeted to our models (cached copy kept for portability)."""
    global _STAIRS_TEMPLATE
    if _STAIRS_TEMPLATE is None:
        here = os.path.join(os.path.dirname(__file__), 'stairs_template.json')
        if os.path.exists(VANILLA):
            _STAIRS_TEMPLATE = open(VANILLA).read()
            open(here, 'w').write(_STAIRS_TEMPLATE)
        else:
            _STAIRS_TEMPLATE = open(here).read()
    state(name, json.loads(_STAIRS_TEMPLATE.replace('minecraft:block/oak_stairs', b(name))))


def gen_models():
    for n in CUBE_ALL:
        model(n, {'parent': 'minecraft:block/cube_all', 'textures': {'all': b(n)}})
        if n in RANDOM_ROTATION:
            # Natural stone and soil: random rotations (and upside-down flips for the sides) break up tiling.
            state(n, {'variants': {'': [{'model': b(n), **({'x': x} if x else {}), **({'y': y} if y else {})}
                                        for x in (0, 180) for y in (0, 90, 180, 270)]}})
        else:
            state(n, {'variants': {'': {'model': b(n)}}})
        item_model(n, b(n))
    for n in GLASS:
        model(n, {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': b(n)}})
        state(n, {'variants': {'': {'model': b(n)}}})
        item_model(n, b(n))
    model('ashgrave_bookshelf', {'parent': 'minecraft:block/cube_column', 'textures': {'side': b('ashgrave_bookshelf'), 'end': b('ashgrave_planks')}})
    state('ashgrave_bookshelf', {'variants': {'': {'model': b('ashgrave_bookshelf')}}})
    item_model('ashgrave_bookshelf', b('ashgrave_bookshelf'))
    for n, (side, end) in PILLARS.items():
        model(n, {'parent': 'minecraft:block/cube_column', 'textures': {'side': b(side), 'end': b(end)}})
        model(n + '_horizontal', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'side': b(side), 'end': b(end)}})
        state(n, {'variants': {'axis=y': {'model': b(n)}, 'axis=z': {'model': b(n + '_horizontal'), 'x': 90},
                               'axis=x': {'model': b(n + '_horizontal'), 'x': 90, 'y': 90}}})
        item_model(n, b(n))
    for prefix, base in STAIRS.items():
        t = {'bottom': b(base), 'top': b(base), 'side': b(base)}
        for suffix, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
            model(f'{prefix}_stairs{suffix}', {'parent': f'minecraft:block/{parent}', 'textures': t})
        stairs_state(prefix + '_stairs', base)
        item_model(prefix + '_stairs', b(prefix + '_stairs'))
        model(prefix + '_slab', {'parent': 'minecraft:block/slab', 'textures': t})
        model(prefix + '_slab_top', {'parent': 'minecraft:block/slab_top', 'textures': t})
        state(prefix + '_slab', {'variants': {'type=bottom': {'model': b(prefix + '_slab')}, 'type=top': {'model': b(prefix + '_slab_top')},
                                              'type=double': {'model': b(base)}}})
        item_model(prefix + '_slab', b(prefix + '_slab'))
    for n in PLANTS:
        model(n, {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': b(n)}})
        state(n, {'variants': {'': {'model': b(n)}}})
        wjson(f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': b(n)}})

    # Rune blocks: base cube + emissive overlay when awakened.
    for n in ('rift_frame', 'carved_cathedral_stone'):
        model(n, {'parent': 'minecraft:block/cube_all', 'textures': {'all': b(n)}})
        model(n + '_awakened', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                                'textures': {'particle': b(n), 'base': b(n), 'runes': b(n + '_runes')},
                                'elements': [full('#base'), full('#runes', emis=True)]})
        state(n, {'variants': {'awakened=false': {'model': b(n)}, 'awakened=true': {'model': b(n + '_awakened')}}})
        item_model(n, b(n))

    model('storm_spire', {'parent': 'minecraft:block/cube_column', 'textures': {'side': b('storm_spire'), 'end': b('storm_basalt_top')}})
    model('storm_spire_charged', {'parent': 'minecraft:block/block', 'textures': {'particle': b('storm_spire_charged'), 'side': b('storm_spire_charged'), 'end': b('storm_basalt_top')},
                                  'elements': [emissive({'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {
                                      **{d: {'texture': '#side', 'cullface': d} for d in ('north', 'south', 'east', 'west')},
                                      'up': {'texture': '#end', 'cullface': 'up'}, 'down': {'texture': '#end', 'cullface': 'down'}}})]})
    state('storm_spire', {'variants': {'charged=false': {'model': b('storm_spire')}, 'charged=true': {'model': b('storm_spire_charged')}}})
    item_model('storm_spire', b('storm_spire'))

    model('rift_portal', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent',
                          'textures': {'particle': b('rift_portal'), 'p': b('rift_portal')}, 'elements': [full('#p', emis=True)]})
    state('rift_portal', {'variants': {'': {'model': b('rift_portal')}}})

    for key in ('ashgrave', 'widow', 'storm'):
        model(f'sealed_gate_{key}', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                                     'textures': {'particle': b(f'sealed_gate_{key}'), 'g': b(f'sealed_gate_{key}')},
                                     'elements': [full('#g', cull=False)]})
    state('sealed_gate', {'variants': {f'key={k}': {'model': b(f'sealed_gate_{k}')} for k in ('ashgrave', 'widow', 'storm')}})
    item_model('sealed_gate', b('sealed_gate_ashgrave'))

    model('light_anchor', {'textures': {'particle': b('light_anchor')}, 'elements': []})
    state('light_anchor', {'variants': {'': {'model': b('light_anchor')}}})

    # Candelabra: base, stem, arms, three candles.
    def candelabra(lit):
        el = [box([5, 0, 5], [11, 1, 11], '#metal'), box([7, 1, 7], [9, 10, 9], '#metal'), box([3, 9, 7], [13, 10, 9], '#metal'),
              box([3, 10, 7], [5, 11, 9], '#metal'), box([11, 10, 7], [13, 11, 9], '#metal'), box([7, 10, 7], [9, 11, 9], '#metal'),
              box([3.5, 11, 7.5], [4.5, 14, 8.5], '#wax'), box([11.5, 11, 7.5], [12.5, 14, 8.5], '#wax'), box([7.5, 11, 7.5], [8.5, 15, 8.5], '#wax')]
        if lit:
            el += flame_quads(4, 14, 8, 2, 3) + flame_quads(12, 14, 8, 2, 3) + flame_quads(8, 15, 8, 2, 3)
        return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
                'textures': {'particle': b('candelabra_metal'), 'metal': b('candelabra_metal'), 'wax': b('candle_wax'), 'flame': b('flame')}, 'elements': el}
    model('candelabra', candelabra(False)); model('candelabra_lit', candelabra(True))
    state('candelabra', {'variants': {'lit=false': {'model': b('candelabra')}, 'lit=true': {'model': b('candelabra_lit')}}})
    item_model('candelabra', b('candelabra'))

    def candle(lit):
        el = [box([6, 0, 6], [10, 7, 10], '#wax'), box([7.5, 7, 7.5], [8.5, 8, 8.5], '#metal')]
        if lit:
            el += flame_quads(8, 7.5, 8, 3, 4)
        return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
                'textures': {'particle': b('ritual_wax'), 'wax': b('ritual_wax'), 'metal': b('candelabra_metal'), 'flame': b('flame')}, 'elements': el}
    model('ritual_candle', candle(False)); model('ritual_candle_lit', candle(True))
    state('ritual_candle', {'variants': {'lit=false': {'model': b('ritual_candle')}, 'lit=true': {'model': b('ritual_candle_lit')}}})
    item_model('ritual_candle', b('ritual_candle'))

    def brazier(lit):
        el = [box([3, 0, 3], [13, 2, 13], '#metal'), box([6, 2, 6], [10, 8, 10], '#metal'), box([2, 8, 2], [14, 12, 14], '#metal', faces=('north', 'south', 'east', 'west', 'down')),
              box([3, 11, 3], [13, 11.5, 13], '#embers' if lit else '#coals', faces=('up',), emis=lit)]
        if lit:
            el += flame_quads(8, 11.5, 8, 8, 8) + flame_quads(5, 11.5, 6, 4, 5) + flame_quads(11, 11.5, 10, 4, 5)
        return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
                'textures': {'particle': b('brazier_metal'), 'metal': b('brazier_metal'), 'coals': b('brazier_coals'), 'embers': b('brazier_embers'), 'flame': b('flame')},
                'elements': el}
    model('oath_brazier', brazier(False)); model('oath_brazier_lit', brazier(True))
    state('oath_brazier', {'variants': {'lit=false': {'model': b('oath_brazier')}, 'lit=true': {'model': b('oath_brazier_lit')}}})
    item_model('oath_brazier', b('oath_brazier_lit'))

    model('vigil_lantern', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent', 'ambientocclusion': False,
                            'textures': {'particle': b('vigil_lantern_metal'), 'metal': b('vigil_lantern_metal'), 'glass': b('vigil_lantern_glass')},
                            'elements': [box([5, 0, 5], [11, 1, 11], '#metal'), box([5.5, 1, 5.5], [10.5, 8, 10.5], '#glass', emis=True),
                                         box([5, 8, 5], [11, 9, 11], '#metal'), box([7, 9, 7], [9, 16, 9], '#metal')]})
    state('vigil_lantern', {'variants': {'': {'model': b('vigil_lantern')}}})
    item_model('vigil_lantern', b('vigil_lantern'))

    model('grandfather_clock', {'parent': 'minecraft:block/block',
                                'textures': {'particle': b('clock_side'), 'side': b('clock_side'), 'front': b('clock_front'), 'top': b('clock_top')},
                                'elements': [{'from': [2, 0, 2], 'to': [14, 16, 14], 'faces': {
                                    'north': {'texture': '#front'}, 'south': {'texture': '#side'}, 'east': {'texture': '#side'}, 'west': {'texture': '#side'},
                                    'up': {'texture': '#top'}, 'down': {'texture': '#top', 'cullface': 'down'}}}]})
    rot = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    state('grandfather_clock', {'variants': {f'facing={f}': ({'model': b('grandfather_clock'), 'y': y} if y else {'model': b('grandfather_clock')}) for f, y in rot.items()}})
    item_model('grandfather_clock', b('grandfather_clock'))

    variants = {}
    for subject in ('guests', 'widow', 'king', 'storm', 'edmund', 'landscape'):
        for stage in range(4):
            name = f'portrait_{subject}_{stage}'
            model(name, {'parent': 'minecraft:block/block', 'textures': {'particle': b('portrait_frame'), 'frame': b('portrait_frame'), 'art': b(name)},
                         'elements': [
                             {'from': [0, 0, 15], 'to': [16, 16, 16], 'faces': {d: {'texture': '#frame'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}},
                             {'from': [1, 1, 14.5], 'to': [15, 15, 15], 'faces': {'north': {'texture': '#art', 'uv': [1, 1, 15, 15]}}},
                             {'from': [0, 0, 14], 'to': [16, 1, 15], 'faces': {d: {'texture': '#frame'} for d in ('north', 'up', 'down', 'east', 'west')}},
                             {'from': [0, 15, 14], 'to': [16, 16, 15], 'faces': {d: {'texture': '#frame'} for d in ('north', 'up', 'down', 'east', 'west')}},
                             {'from': [0, 1, 14], 'to': [1, 15, 15], 'faces': {d: {'texture': '#frame'} for d in ('north', 'east', 'west')}},
                             {'from': [15, 1, 14], 'to': [16, 15, 15], 'faces': {d: {'texture': '#frame'} for d in ('north', 'east', 'west')}}]})
            for f, y in rot.items():
                v = {'model': b(name)}
                if y:
                    v['y'] = y
                variants[f'facing={f},stage={stage},subject={subject}'] = v
    state('portrait', {'variants': variants})
    item_model('portrait', b('portrait_guests_0'))


if __name__ == '__main__':
    gen_textures()
    gen_models()
    print('blocks ok')
