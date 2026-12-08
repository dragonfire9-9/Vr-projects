"""Every skeletal entity: skeleton JSON, painted texture (+ glow) and animation clips."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from entlib import *


def humanoid(sk, leg_h, body_h, bw, bd, head, arm_len, aw, lw, mats, hunch=0, head_rot=(0, 0, 0), face=None, body_front=None):
    hip = 24 - leg_h
    sh = hip - body_h
    root = sk.bone('root', None, [0, 24, 0])
    body = sk.bone('body', 'root', [0, hip, 0], (hunch, 0, 0))
    body.cube([-bw / 2, -body_h, -bd / 2], [bw, body_h, bd], mats['body'], front=body_front)
    hd = sk.bone('head', 'body', [0, sh, 0], head_rot)
    hw, hh, hdp = head
    hd.cube([-hw / 2, -hh, -hdp / 2], [hw, hh, hdp], mats['head'], front=face)
    for side, sx in (('right', -1), ('left', 1)):
        a = sk.bone('arm_' + side, 'body', [sx * (bw / 2 + aw / 2), sh + 1, 0])
        a.cube([-aw / 2, -1, -aw / 2], [aw, arm_len, aw], mats['arm'])
        l = sk.bone('leg_' + side, 'root', [sx * lw / 2, hip, 0])
        l.cube([-lw / 2, 0, -lw / 2], [lw, leg_h, lw], mats['leg'])
    return sk


# ================================================================ creatures

def watcher():
    pale = Mat(['#8a857c', '#b8b2a6', '#d8d4cc'], 0.25, seed=1)
    dark = Mat(['#14121a', '#22202a', '#302e38'], 0.3, seed=2, pattern='cloth')
    sk = Skeleton('watcher', 1.0, 0.4)
    face = chain(eyes([(0.2, 0.45), (0.8, 0.45)], '#000000', glow=False, size=1),
                 eyes([(0.25, 0.45), (0.75, 0.45)], '#d8e8ff', glow=True), mouth(0.8, '#1a0a0a', 0.6))
    humanoid(sk, 22, 13, 5, 3, (6, 8, 6), 21, 2, 2, {'body': dark, 'head': pale, 'arm': pale, 'leg': dark}, hunch=8, face=face)
    sk.write(); sk.paint()
    a = Anim('watcher')
    biped_basics(a, s=0.7, hunch=8, walk_len=34, arm_swing=0.2)
    c = a.clip('lunge', 16)
    c.rot('body', hold_curve(16, [(4, [-10, 0, 0]), (8, [35, 0, 0]), (12, [30, 0, 0])]))
    c.rot('arm_right', hold_curve(16, [(4, [-40, 0, 0]), (8, [-110, 0, 10]), (12, [-90, 0, 0])]))
    c.rot('arm_left', hold_curve(16, [(4, [-40, 0, 0]), (8, [-110, 0, -10]), (12, [-90, 0, 0])]))
    c = a.clip('head_tilt', 40)
    c.rot('head', hold_curve(40, [(8, [0, 0, 45]), (14, [0, 0, 80]), (30, [10, 0, 95])]))
    c = a.clip('vanish', 18)
    c.scale('root', [(0, [1, 1, 1]), (8, [0.8, 1.15, 0.8]), (18, [0.05, 1.4, 0.05])])
    c.rot('head', [(0, [0, 0, 0]), (6, [0, 180, 0]), (18, [0, 360, 0])])
    c = a.clip('dormant', 60, True)
    c.wave('body', [0.5, 0, 0], 0, (30, 0, 0)); c.wave('head', [0, 0, 0], 0, (40, 0, 0))
    c.wave('arm_left', [0, 0, 0], 0, (0, 0, -2)); c.wave('arm_right', [0, 0, 0], 0, (0, 0, 2))
    a.write()


def hollow_villager():
    flesh = Mat(['#3a4a40', '#52625a', '#6e7e74'], 0.35, seed=3)
    robe = Mat(['#2a2420', '#3a3028', '#4a3e34'], 0.3, seed=4, pattern='tatter')
    face = chain(eyes([(0.25, 0.4), (0.75, 0.4)], '#000000', glow=False, size=2),
                 eyes([(0.3, 0.45), (0.7, 0.45)], '#a0ffb0', glow=True), mouth(0.78, '#0a0606', 0.5, teeth='#b8b0a0'))
    sk = Skeleton('hollow_villager', 1.0, 0.5)
    humanoid(sk, 12, 12, 8, 5, (8, 10, 8), 14, 3, 4, {'body': robe, 'head': flesh, 'arm': flesh, 'leg': robe}, hunch=18, face=face)
    sk.write(); sk.paint()
    a = Anim('hollow_villager')
    biped_basics(a, s=0.8, hunch=18, walk_len=30, arm_swing=0.3)
    c = a.clip('claw', 14)
    c.rot('arm_right', hold_curve(14, [(4, [-150, 0, 20]), (8, [-30, 0, -10])]))
    c.rot('body', hold_curve(14, [(4, [-6, 10, 0]), (8, [12, -15, 0])]))
    c = a.clip('grab', 20)
    for s in ('left', 'right'):
        c.rot('arm_' + s, hold_curve(20, [(5, [-95, 0, 0]), (12, [-80, 0, 0])]))
    c = a.clip('wail', 40)
    c.rot('head', hold_curve(40, [(8, [-40, 0, 0]), (30, [-45, 0, 0])]))
    c.rot('body', hold_curve(40, [(8, [-15, 0, 0]), (30, [-20, 0, 0])]))
    c.rot('arm_left', hold_curve(40, [(10, [0, 0, -40])])); c.rot('arm_right', hold_curve(40, [(10, [0, 0, 40])]))
    c = a.clip('twitch', 10)
    c.rot('head', [(0, [0, 0, 0]), (2, [10, 0, 35]), (4, [-5, 0, -20]), (6, [12, 0, 40]), (10, [0, 0, 0])])
    a.write()


def gloam_crawler():
    skin = Mat(['#18141c', '#2a2430', '#3a3440'], 0.35, seed=5, pattern='ribs')
    bone_m = Mat(['#7a7266', '#a29a8c', '#c4bcae'], 0.3, seed=6)
    sk = Skeleton('gloam_crawler', 1.0, 0.7)
    root = sk.bone('root', None, [0, 24, 0])
    body = sk.bone('body', 'root', [0, 16, 0])
    body.cube([-5, -4, -8], [10, 5, 16], skin)
    face = chain(eyes([(0.15, 0.3), (0.38, 0.25), (0.62, 0.25), (0.85, 0.3)], '#ff4060', glow=True), mouth(0.8, '#000000', 0.8, teeth='#e0dcd0'))
    head = sk.bone('head', 'body', [0, 15, -8])
    head.cube([-3.5, -3, -6], [7, 5, 6], bone_m, front=face)
    for name, x, z in (('leg_fl', -5, -6), ('leg_fr', 5, -6), ('leg_bl', -5, 6), ('leg_br', 5, 6)):
        sx = -1 if x < 0 else 1
        up = sk.bone(name, 'body', [x, 14, z], (0, 0, sx * -55))
        up.cube([-1, -1, -1] if sx > 0 else [-1, -1, -1], [2, 10, 2], bone_m)
        lo = sk.bone(name + '_lower', name, [x + sx * 0, 14 + 9, z], (0, 0, sx * 100))
        lo.cube([-1, 0, -1], [2, 11, 2], bone_m)
    sk.write(); sk.paint()
    a = Anim('gloam_crawler')
    quad_basics(a, ('leg_fl', 'leg_fr', 'leg_bl', 'leg_br'), walk_len=12)
    c = a.clip('climb', 14, True)
    c.wave('leg_fl', [0, 0, 30], 0); c.wave('leg_fr', [0, 0, 30], 0.5); c.wave('leg_bl', [0, 0, 30], 0.5); c.wave('leg_br', [0, 0, 30], 0)
    c.wave('body', [0, 0, 0], 0, (-80, 0, 0))
    c = a.clip('bite', 10)
    c.rot('head', hold_curve(10, [(3, [-25, 0, 0]), (6, [20, 0, 0])]))
    c.pos('body', hold_curve(10, [(6, [0, 0, -3])]))
    c = a.clip('pounce', 20)
    c.rot('body', hold_curve(20, [(5, [12, 0, 0]), (10, [-20, 0, 0]), (16, [5, 0, 0])]))
    c.pos('body', hold_curve(20, [(5, [0, -2, 2]), (10, [0, 4, -4])]))
    for l in ('leg_fl', 'leg_fr'):
        c.rot(l, hold_curve(20, [(10, [-60, 0, 0])]))
    c = a.clip('recoil', 12)
    c.rot('body', hold_curve(12, [(3, [-25, 0, 8])])); c.pos('body', hold_curve(12, [(3, [0, 1, 3])]))
    a.write()


def shade():
    cloak = Mat(['#2a2a4a', '#4a4a7a', '#7a7aaa'], 0.35, seed=7, pattern='tatter', alpha=0.9)
    face_m = Mat(['#b8b8e0', '#d8d8ff', '#f0f0ff'], 0.2, seed=8)
    sk = Skeleton('shade', 1.0, 0.0)
    root = sk.bone('root', None, [0, 24, 0])
    body = sk.bone('body', 'root', [0, 6, 0])
    body.cube([-4, -14, -2.5], [8, 14, 5], cloak)
    tail = sk.bone('tatters', 'body', [0, 6, 0])
    tail.cube([-3, 0, -2], [6, 12, 4], cloak)
    face = chain(eyes([(0.25, 0.5), (0.75, 0.5)], '#000000', glow=False, size=2), mouth(0.85, '#000000', 0.4))
    head = sk.bone('head', 'body', [0, -8, 0])
    head.cube([-3.5, -8, -3.5], [7, 8, 7], face_m, front=face)
    hood = head.cube([-4, -9, -4], [8, 9, 8], cloak, inflate=0.3)
    for side, sx in (('right', -1), ('left', 1)):
        a_ = sk.bone('arm_' + side, 'body', [sx * 5, -7, 0], (0, 0, sx * 8))
        a_.cube([-1, -1, -1], [2, 16, 2], face_m)
    sk.write(); sk.paint()
    a = Anim('shade')
    c = a.clip('idle', 60, True)
    c.wave('root', [0, 1.2, 0], 0, channel='position')
    c.wave('tatters', [10, 0, 6], 0.2); c.wave('body', [2, 0, 2], 0)
    c.wave('arm_left', [6, 0, -4], 0.3, (-10, 0, 0)); c.wave('arm_right', [6, 0, 4], 0.8, (-10, 0, 0))
    c.wave('head', [0, 0, 6], 0.5)
    for nm, L in (('walk', 30), ('run', 18)):
        c = a.clip(nm, L, True)
        c.wave('root', [0, 1.5, 0], 0, channel='position')
        c.wave('body', [3, 0, 0], 0, (14 if nm == 'run' else 8, 0, 0))
        c.wave('tatters', [8, 0, 0], 0, (30, 0, 0), freq=2)
        c.wave('arm_left', [8, 0, 0], 0, (25, 0, 0)); c.wave('arm_right', [8, 0, 0], 0.5, (25, 0, 0))
    c = a.clip('touch', 16)
    c.rot('arm_right', hold_curve(16, [(6, [-100, 0, 0]), (12, [-95, 0, 0])]))
    c.rot('arm_left', hold_curve(16, [(6, [-100, 0, 0]), (12, [-95, 0, 0])]))
    c = a.clip('wail', 40)
    c.rot('head', hold_curve(40, [(8, [-35, 0, 0]), (32, [-40, 0, 0])]))
    c.scale('head', [(0, [1, 1, 1]), (8, [1, 1.3, 1]), (32, [1, 1.35, 1]), (40, [1, 1, 1])])
    c.rot('arm_left', hold_curve(40, [(8, [-150, 0, -30])])); c.rot('arm_right', hold_curve(40, [(8, [-150, 0, 30])]))
    c = a.clip('death', 20)
    c.scale('root', [(0, [1, 1, 1]), (20, [1.6, 0.05, 1.6])])
    a.write()


def crimson_hound():
    hide = Mat(['#3a0a10', '#5a1218', '#7a1c20'], 0.35, seed=9, pattern='veins')
    bone_m = Mat(['#8a7a6a', '#b0a08a', '#d0c4ae'], 0.25, seed=10)
    sk = Skeleton('crimson_hound', 1.0, 0.6)
    sk.bone('root', None, [0, 24, 0])
    body = sk.bone('body', 'root', [0, 13, 0])
    body.cube([-4, -4, -8], [8, 8, 16], hide)
    body.cube([-1, -6, -7], [2, 2, 12], bone_m)   # spine ridge
    face = chain(eyes([(0.2, 0.3), (0.8, 0.3)], '#ffb030', glow=True))
    head = sk.bone('head', 'body', [0, 10, -8])
    head.cube([-3.5, -4, -6], [7, 7, 6], hide, front=face)
    head.cube([-2, -1, -11], [4, 3, 5], bone_m)
    jaw = sk.bone('jaw', 'head', [0, 12, -11 + 5 + 0])
    jaw.cube([-2, 0, -5], [4, 2, 5], bone_m)
    for name, x, z in (('leg_fl', -3, -6), ('leg_fr', 3, -6), ('leg_bl', -3, 6), ('leg_br', 3, 6)):
        l = sk.bone(name, 'root', [x, 15, z])
        l.cube([-1.5, 0, -1.5], [3, 9, 3], hide)
    tail = sk.bone('tail', 'body', [0, 10, 8], (-30, 0, 0))
    tail.cube([-1, -1, 0], [2, 2, 9], bone_m)
    sk.write(); sk.paint()
    a = Anim('crimson_hound')
    quad_basics(a, ('leg_fl', 'leg_fr', 'leg_bl', 'leg_br'), tail='tail', walk_len=14)
    c = a.clip('bite', 10)
    c.rot('jaw', hold_curve(10, [(3, [40, 0, 0]), (6, [0, 0, 0])]))
    c.rot('head', hold_curve(10, [(3, [-15, 0, 0]), (6, [15, 0, 0])]))
    c = a.clip('maul', 24)
    c.rot('body', hold_curve(24, [(6, [-30, 0, 0]), (14, [-25, 0, 0])]))
    c.rot('leg_fl', hold_curve(24, [(6, [-80, 0, 0]), (10, [-20, 0, 0]), (14, [-80, 0, 0])]))
    c.rot('leg_fr', hold_curve(24, [(8, [-80, 0, 0]), (12, [-20, 0, 0]), (16, [-80, 0, 0])]))
    c.rot('jaw', hold_curve(24, [(8, [35, 0, 0]), (16, [35, 0, 0])]))
    c = a.clip('howl', 50)
    c.rot('head', hold_curve(50, [(10, [-55, 0, 0]), (40, [-60, 0, 0])]))
    c.rot('jaw', hold_curve(50, [(10, [30, 0, 0]), (40, [35, 0, 0])]))
    c.rot('body', hold_curve(50, [(10, [-10, 0, 0])]))
    a.write()


def hollow_squire():
    armor = Mat(['#2a2a30', '#44444e', '#6a6a76'], 0.25, seed=11, pattern='plates')
    gold = Mat(['#6a4a1a', '#a07a30', '#d0a850'], 0.2, seed=12)
    blade = Mat(['#7a7e88', '#a8acb8', '#d8dce8'], 0.15, seed=13)
    face = chain(eyes([(0.3, 0.5), (0.7, 0.5)], '#ffc860', glow=True))
    def visor(img, gl, x, y, w, h):
        for i in range(w):
            px(img, x + i, y + h // 2 - 1, '#0a0a0c')
        return False
    sk = Skeleton('hollow_squire', 1.0, 0.5)
    humanoid(sk, 13, 13, 8, 5, (8, 9, 8), 13, 4, 4, {'body': armor, 'head': armor, 'arm': armor, 'leg': armor},
             face=chain(visor, face), body_front=emblem('#c8a040'))
    arm_r = [b for b in sk.bones if b.name == 'arm_right'][0]
    sword = sk.bone('sword', 'arm_right', [arm_r.pivot[0], arm_r.pivot[1] + 11, arm_r.pivot[2] - 1], (-90, 0, 0))
    sword.cube([-0.5, -2, -0.5], [1, 3, 1], gold)
    sword.cube([-2, 0, -0.5], [4, 1, 1], gold)
    sword.cube([-1, 1, -0.5], [2, 16, 1], blade)
    arm_l = [b for b in sk.bones if b.name == 'arm_left'][0]
    shield = sk.bone('shield', 'arm_left', [arm_l.pivot[0] + 2, arm_l.pivot[1] + 6, arm_l.pivot[2]])
    shield.cube([0, -6, -5], [1, 12, 10], armor, sides=None)
    sk.write(); sk.paint()
    a = Anim('hollow_squire')
    biped_basics(a, s=0.8, walk_len=26, arm_swing=0.3)
    c = a.clip('overhead', 24)
    c.rot('arm_right', hold_curve(24, [(8, [-170, 0, 10]), (12, [-175, 0, 10]), (16, [-40, 0, 0]), (20, [-30, 0, 0])]))
    c.rot('body', hold_curve(24, [(8, [-12, 0, 0]), (16, [18, 0, 0])]))
    c = a.clip('thrust', 16)
    c.rot('arm_right', hold_curve(16, [(5, [-60, -20, 0]), (9, [-90, 10, 0]), (12, [-90, 10, 0])]))
    c.pos('body', hold_curve(16, [(9, [0, 0, -2])]))
    c = a.clip('block', 30)
    c.rot('arm_left', hold_curve(30, [(5, [-80, -40, 0]), (25, [-80, -40, 0])]))
    c.rot('body', hold_curve(30, [(5, [8, 10, 0]), (25, [8, 10, 0])]))
    a.write()


def storm_wraith():
    storm = Mat(['#1a2a40', '#2a4a6a', '#4a7aa0'], 0.4, seed=14, alpha=0.95)
    core = Mat(['#6ab0ff', '#a0d8ff', '#e8f8ff'], 0.3, seed=15, glow=True)
    sk = Skeleton('storm_wraith', 1.0, 0.0)
    sk.bone('root', None, [0, 24, 0])
    body = sk.bone('body', 'root', [0, 10, 0])
    body.cube([-4, -10, -2.5], [8, 10, 5], storm, front=emblem('#e8f8ff', glow=True))
    head = sk.bone('head', 'body', [0, 0, 0])
    head.cube([-3, -7, -3], [6, 7, 6], storm, front=eyes([(0.25, 0.5), (0.75, 0.5)], '#e8f8ff'))
    head.cube([-4, -9, 0], [1, 4, 1], core); head.cube([3, -9, 0], [1, 4, 1], core)
    for side, sx in (('right', -1), ('left', 1)):
        a_ = sk.bone('arm_' + side, 'body', [sx * 5, 1, 0])
        a_.cube([-1, -1, -1], [2, 12, 2], storm)
        a_.cube([-1.5, 9, -1.5], [3, 3, 3], core)
    prev = 'body'
    for i in range(3):
        t = sk.bone(f'tail{i}', prev, [0, 10 + i * 5, 0])
        s = 4 - i
        t.cube([-s / 2, 0, -s / 2], [s, 5, s], storm if i < 2 else core)
        prev = f'tail{i}'
    sk.write(); sk.paint()
    a = Anim('storm_wraith')
    c = a.clip('fly', 40, True)
    c.wave('root', [0, 1.5, 0], 0, channel='position')
    for i in range(3):
        c.wave(f'tail{i}', [12, 0, 10], i * 0.15, (10, 0, 0))
    c.wave('arm_left', [10, 0, -6], 0, (-20, 0, -15)); c.wave('arm_right', [10, 0, 6], 0.5, (-20, 0, 15))
    c.wave('body', [4, 0, 0], 0, (10, 0, 0))
    a.clips['idle'] = a.clips['fly']
    c = a.clip('shock', 16)
    c.rot('arm_right', hold_curve(16, [(5, [-120, 0, 0]), (10, [-90, 0, 0])]))
    c.rot('arm_left', hold_curve(16, [(5, [-120, 0, 0]), (10, [-90, 0, 0])]))
    c.scale('body', [(0, [1, 1, 1]), (5, [1.2, 1.1, 1.2]), (16, [1, 1, 1])])
    c = a.clip('dive', 20)
    c.rot('body', hold_curve(20, [(6, [60, 0, 0]), (14, [70, 0, 0])]))
    c.rot('arm_left', hold_curve(20, [(6, [30, 0, -10])])); c.rot('arm_right', hold_curve(20, [(6, [30, 0, 10])]))
    c = a.clip('death', 20)
    c.scale('root', [(0, [1, 1, 1]), (10, [1.3, 1.3, 1.3]), (20, [0.01, 0.01, 0.01])])
    a.write()


# ================================================================ bosses

def widow(ident='widow', glassy=False):
    dress = Mat(['#0c0a10', '#18141e', '#26202e'], 0.3, seed=16, pattern='cloth')
    lace = Mat(['#2a2630', '#3e3846', '#56505e'], 0.35, seed=17, pattern='tatter', alpha=0.85)
    skin = Mat(['#9a96a0', '#c4c0ca', '#e0dce6'], 0.2, seed=18)
    claw = Mat(['#0a0808', '#1a1414', '#2a2020'], 0.2, seed=19)
    def recolor(m):
        if not glassy:
            return m
        return Mat(['#5a6a80', '#9ab0c8', '#d8e8ff'], m.noise, m.cell, m.seed, m.pattern, m.glow, 0.75, m.gradient)
    face = chain(eyes([(0.3, 0.42), (0.7, 0.42)], '#000000', glow=False, size=2), eyes([(0.35, 0.47), (0.65, 0.47)], '#e8f0ff'),
                 mouth(0.82, '#200810', 0.6, teeth='#e8e0d8'))
    sk = Skeleton(ident, 1.0, 1.2)
    sk.bone('root', None, [0, 24, 0])
    skirt = sk.bone('skirt', 'root', [0, 2, 0])
    skirt.cube([-8, 0, -8], [16, 22, 16], dress)
    skirt.cube([-9, 14, -9], [18, 8, 18], lace)
    body = sk.bone('body', 'root', [0, 2, 0])
    body.cube([-5, -16, -3.5], [10, 16, 7], dress, front=emblem('#6a6070'))
    head = sk.bone('head', 'body', [0, -16, 0])
    head.cube([-4, -9, -4], [8, 9, 8], skin, front=face)
    veil = sk.bone('veil', 'head', [0, -23, 0])
    veil.cube([-6, -1, -6], [12, 1, 12], dress)          # hat brim
    veil.cube([-3, -4, -3], [6, 3, 6], dress)            # crown of the mourning hat
    veil.cube([-5, 0, 0], [10, 18, 5], lace)             # lace drape down her back
    veil.cube([-4.5, 0, -4.6], [9, 3, 1], lace)          # short fringe over the brow; the face stays visible
    for side, sx in (('right', -1), ('left', 1)):
        up = sk.bone('arm_' + side, 'body', [sx * 6.5, -15, 0], (0, 0, sx * 6))
        up.cube([-1.5, -1, -1.5], [3, 14, 3], dress)
        lo = sk.bone('forearm_' + side, 'arm_' + side, [sx * 6.5, -2, 0])
        lo.cube([-1, 0, -1], [2, 14, 2], skin)
        hand = sk.bone('claw_' + side, 'forearm_' + side, [sx * 6.5, 12, 0])
        for k in (-1, 0, 1):
            hand.cube([k * 1 - 0.5, 0, -0.5], [1, 6, 1], claw)
    sk.write(); sk.paint(recolor=recolor)
    a = Anim(ident)
    c = a.clip('idle', 80, True)
    c.wave('root', [0, 1, 0], 0, channel='position')          # she hovers, the skirt never touches
    c.wave('body', [2, 0, 2], 0, (6, 0, 0)); c.wave('skirt', [0, 0, 3], 0.3)
    c.wave('head', [4, 6, 4], 0.2); c.wave('veil', [5, 0, 3], 0.35)
    c.wave('arm_left', [4, 0, -3], 0.1, (-10, 0, -5)); c.wave('arm_right', [4, 0, 3], 0.6, (-10, 0, 5))
    c.wave('forearm_left', [5, 0, 0], 0.4, (-25, 0, 0)); c.wave('forearm_right', [5, 0, 0], 0.9, (-25, 0, 0))
    for p in range(3):
        a.clips[f'idle_p{p}'] = a.clips['idle']
    for nm, L, lean in (('walk', 40, 12), ('run', 22, 25)):
        c = a.clip(nm, L, True)
        c.wave('root', [0, 1.4, 0], 0, channel='position', freq=2)
        c.wave('body', [3, 4, 0], 0, (lean, 0, 0))
        c.wave('skirt', [6, 0, 4], 0, (-lean * 0.6, 0, 0), freq=2)
        c.wave('veil', [10, 0, 0], 0.2, (-15, 0, 0))
        c.wave('arm_left', [10, 0, 0], 0, (-30 - lean, 0, -10)); c.wave('arm_right', [10, 0, 0], 0.5, (-30 - lean, 0, 10))
    c = a.clip('slash', 20)
    c.rot('arm_right', hold_curve(20, [(7, [-160, -30, 30]), (11, [-30, 40, -20]), (15, [-25, 40, -20])]))
    c.rot('forearm_right', hold_curve(20, [(7, [-40, 0, 0]), (11, [0, 0, 0])]))
    c.rot('body', hold_curve(20, [(7, [-8, 25, 0]), (11, [14, -30, 0])]))
    c = a.clip('lunge', 24)
    c.rot('body', hold_curve(24, [(8, [-15, 0, 0]), (12, [45, 0, 0]), (18, [40, 0, 0])]))
    c.pos('root', hold_curve(24, [(8, [0, 1, 2]), (12, [0, 0, -6]), (18, [0, 0, -6])]))
    for s in ('left', 'right'):
        c.rot('arm_' + s, hold_curve(24, [(8, [-20, 0, 0]), (12, [-130, 0, 0]), (18, [-120, 0, 0])]))
    c = a.clip('scream', 40)
    c.rot('head', hold_curve(40, [(6, [-30, 0, 0]), (34, [-35, 0, 0])]))
    c.scale('head', [(0, [1, 1, 1]), (6, [1.05, 1.25, 1.05]), (34, [1.05, 1.3, 1.05]), (40, [1, 1, 1])])
    c.rot('arm_left', hold_curve(40, [(6, [-60, 0, -70])])); c.rot('arm_right', hold_curve(40, [(6, [-60, 0, 70])]))
    c.rot('veil', hold_curve(40, [(6, [-50, 0, 0]), (20, [-40, 0, 10]), (34, [-50, 0, -10])]))
    c = a.clip('split', 30)
    c.scale('root', [(0, [1, 1, 1]), (10, [1.25, 0.9, 1.25]), (18, [0.85, 1.1, 0.85]), (30, [1, 1, 1])])
    c.rot('body', [(0, [0, 0, 0]), (15, [0, 360, 0]), (30, [0, 360, 0])])
    c = a.clip('tether', 30)
    c.rot('arm_right', hold_curve(30, [(8, [-90, 0, 0]), (24, [-95, 0, 0])]))
    c.rot('forearm_right', hold_curve(30, [(8, [0, 0, 0]), (24, [10, 0, 0])]))
    c.rot('arm_left', hold_curve(30, [(8, [-30, 0, -20])]))
    c = a.clip('leap', 30)
    c.pos('root', hold_curve(30, [(6, [0, -2, 0]), (14, [0, 14, 0]), (20, [0, 0, 0]), (24, [0, -1, 0])]))
    c.rot('body', hold_curve(30, [(6, [20, 0, 0]), (14, [-10, 0, 0]), (20, [35, 0, 0])]))
    for s in ('left', 'right'):
        c.rot('arm_' + s, hold_curve(30, [(14, [-170, 0, 0]), (20, [-20, 0, 0])]))
    c = a.clip('debris', 30)
    for s, sx in (('left', -1), ('right', 1)):
        c.rot('arm_' + s, hold_curve(30, [(10, [-175, 0, sx * -20]), (24, [-170, 0, sx * -25])]))
    c.rot('head', hold_curve(30, [(10, [-35, 0, 0])]))
    c = a.clip('stagger', 40)
    c.rot('body', hold_curve(40, [(5, [-20, 0, 12]), (20, [30, 0, -10]), (34, [28, 0, -8])]))
    c.rot('head', hold_curve(40, [(5, [-20, 0, 0]), (20, [40, 0, 20])]))
    c.pos('root', hold_curve(40, [(20, [0, -2, 2])]))
    c = a.clip('death', 40)
    c.scale('root', [(0, [1, 1, 1]), (15, [1.05, 1.1, 1.05]), (30, [1.3, 0.3, 1.3]), (40, [1.6, 0.01, 1.6])])
    c.rot('head', [(0, [0, 0, 0]), (15, [-40, 0, 0]), (40, [-40, 0, 0])])
    a.write()


def hollow_king():
    armor = Mat(['#2a2620', '#4a4236', '#6a5e4c'], 0.3, seed=20, pattern='plates')
    gold = Mat(['#6a4a10', '#a8801e', '#e0c050'], 0.25, seed=21)
    ash = Mat(['#3a3634', '#5a5450', '#7a746e'], 0.4, seed=22, pattern='tatter')
    cape = Mat(['#3a0a0e', '#5a1418', '#7a2024'], 0.3, seed=23, pattern='tatter')
    hollow = Mat(['#0c0a08', '#14100c', '#1c1612'], 0.2, seed=24)
    ember = Mat(['#a03010', '#e06018', '#ffc050'], 0.4, seed=25, glow=True)
    face = chain(eyes([(0.28, 0.45), (0.72, 0.45)], '#ff9a30', size=2), mouth(0.85, '#000000', 0.5))
    sk = Skeleton('hollow_king', 1.0, 1.4)
    humanoid(sk, 18, 20, 14, 8, (10, 11, 10), 20, 5, 6, {'body': armor, 'head': hollow, 'arm': armor, 'leg': armor},
             hunch=6, face=face, body_front=emblem('#ffb040', glow=True))
    body = [b for b in sk.bones if b.name == 'body'][0]
    body.cube([-8, -21, -5], [16, 6, 10], armor)                       # pauldron yoke
    body.cube([-4, -12, -4.5], [8, 6, 1], ember)                       # burning heart through the breastplate
    head = [b for b in sk.bones if b.name == 'head'][0]
    crown = sk.bone('crown', 'head', [0, head.pivot[1] - 11, 0], (-6, 0, 4))
    for i, x in enumerate((-5, -2.5, 0.5, 3.5)):
        crown.cube([x, -4 - (i % 2) * 2, -5], [1.5, 4 + (i % 2) * 2, 10], gold)
    crown.cube([-5.5, 0, -5.5], [11, 2, 11], gold)
    cp = sk.bone('cape', 'body', [0, body.pivot[1] - 20, 5], (8, 0, 0))
    cp.cube([-7, 0, 0], [14, 34, 1], cape)
    arm_r = [b for b in sk.bones if b.name == 'arm_right'][0]
    ham = sk.bone('hammer', 'arm_right', [arm_r.pivot[0], arm_r.pivot[1] + 18, arm_r.pivot[2] - 1], (-80, 0, 0))
    ham.cube([-1, -6, -1], [2, 30, 2], armor)
    ham.cube([-4, 22, -5], [8, 8, 10], ash)
    ham.cube([-4.5, 25, -5.5], [9, 2, 11], gold)
    sk.write(); sk.paint()
    a = Anim('hollow_king')
    biped_basics(a, s=0.6, hunch=6, walk_len=36, arm_swing=0.25, idle_sway=0.6)
    c = ClipB(a.clips['idle'])
    c.wave('cape', [4, 0, 2], 0.3, (8, 0, 0))
    a.clips['idle_p0'] = a.clips['idle']
    c = a.clip('idle_p1', 60, True)
    c.wave('body', [3, 0, 2], 0, (16, 0, 0)); c.wave('head', [5, 5, 0], 0.2, (-6, 0, 0)); c.wave('cape', [6, 0, 3], 0.3, (12, 0, 0))
    c.wave('arm_right', [3, 0, 0], 0, (-35, 0, 8))
    c = a.clip('idle_p2', 40, True)   # cracked: the king trembles and burns
    c.wave('body', [5, 3, 3], 0, (22, 0, 0), freq=2); c.wave('head', [8, 10, 6], 0.2, (-12, 0, 0), freq=3)
    c.wave('arm_left', [6, 0, 6], 0, (-20, 0, -20), freq=2); c.wave('arm_right', [3, 0, 0], 0, (-40, 0, 8))
    c.wave('cape', [10, 0, 6], 0.3, (20, 0, 0), freq=2)
    c = a.clip('combo', 36)
    c.rot('arm_right', hold_curve(36, [(6, [-140, 40, 20]), (10, [-40, -50, -10]), (18, [-150, -40, -20]), (22, [-40, 50, 20]), (30, [-35, 40, 10])]))
    c.rot('body', hold_curve(36, [(6, [-6, 30, 0]), (10, [10, -30, 0]), (18, [-6, -30, 0]), (22, [10, 30, 0])]))
    c = a.clip('overhead', 40)
    c.rot('arm_right', hold_curve(40, [(14, [-185, 0, 0]), (20, [-190, 0, 0]), (24, [-35, 0, 0]), (34, [-30, 0, 0])]))
    c.rot('arm_left', hold_curve(40, [(14, [-175, 0, 10]), (24, [-40, 0, 0])]))
    c.rot('body', hold_curve(40, [(14, [-18, 0, 0]), (24, [30, 0, 0]), (34, [26, 0, 0])]))
    c.pos('root', hold_curve(40, [(24, [0, -1, 0])]))
    c = a.clip('summon', 40)
    c.rot('arm_left', hold_curve(40, [(10, [-160, 0, -20]), (30, [-165, 0, -25])]))
    c.rot('head', hold_curve(40, [(10, [-30, 0, 0])]))
    c = a.clip('bell', 30)
    c.rot('arm_right', hold_curve(30, [(8, [-120, 0, 30]), (14, [-60, 0, -10])]))
    c.rot('body', hold_curve(30, [(8, [-8, 20, 0]), (14, [5, -10, 0])]))
    c = a.clip('ash_wave', 40)
    c.rot('arm_right', hold_curve(40, [(12, [-180, 0, 0]), (18, [-10, 0, 0]), (32, [-5, 0, 0])]))
    c.rot('body', hold_curve(40, [(12, [-20, 0, 0]), (18, [40, 0, 0]), (32, [36, 0, 0])]))
    c.rot('leg_left', hold_curve(40, [(18, [-30, 0, 0])])); c.rot('leg_right', hold_curve(40, [(18, [20, 0, 0])]))
    c = a.clip('sigil', 30)
    c.rot('arm_left', hold_curve(30, [(8, [-90, -40, 0]), (22, [-90, 40, 0])]))
    c = a.clip('relight', 50)
    c.rot('body', hold_curve(50, [(10, [25, 0, 0]), (40, [25, 0, 0])]))
    c.rot('arm_left', hold_curve(50, [(10, [-60, 0, -40]), (40, [-60, 0, -40])]))
    c.rot('arm_right', hold_curve(50, [(10, [-60, 0, 40]), (40, [-60, 0, 40])]))
    c.rot('head', hold_curve(50, [(10, [-40, 0, 0])]))
    c = a.clip('beam', 50)
    c.rot('head', hold_curve(50, [(10, [-60, 0, 0]), (44, [-60, 0, 0])]))
    c.rot('arm_left', hold_curve(50, [(10, [-170, 0, -30]), (44, [-170, 0, -30])]))
    c.rot('arm_right', hold_curve(50, [(10, [-60, 0, 40])]))
    c = a.clip('charge', 40)
    c.rot('body', hold_curve(40, [(8, [35, 0, 0]), (34, [35, 0, 0])]))
    c.rot('arm_right', hold_curve(40, [(8, [-80, 0, 30]), (34, [-80, 0, 30])]))
    c.wave('leg_left', [55, 0, 0], 0, freq=4); c.wave('leg_right', [55, 0, 0], 0.5, freq=4)
    c = a.clip('stagger', 60)
    c.rot('body', hold_curve(60, [(6, [-25, 0, 10]), (20, [45, 0, -5]), (50, [42, 0, -5])]))
    c.rot('leg_left', hold_curve(60, [(20, [-80, 0, 0]), (50, [-80, 0, 0])]))
    c.pos('root', hold_curve(60, [(20, [0, -6, 0]), (50, [0, -6, 0])]))
    c.rot('arm_right', hold_curve(60, [(20, [-20, 0, 30])]))
    c = a.clip('death', 60)
    c.rot('body', [(0, [0, 0, 0]), (20, [40, 0, 0]), (60, [60, 0, 0])])
    c.pos('root', [(0, [0, 0, 0]), (20, [0, -8, 0]), (60, [0, -10, 0])])
    c.rot('leg_left', [(0, [0, 0, 0]), (20, [-90, 0, 0]), (60, [-90, 0, 0])]); c.rot('leg_right', [(0, [0, 0, 0]), (20, [-90, 0, 0]), (60, [-90, 0, 0])])
    c.rot('head', [(0, [0, 0, 0]), (60, [50, 0, 0])])
    c.rot('crown', [(0, [0, 0, 0]), (30, [0, 0, 0]), (45, [60, 0, 40]), (60, [90, 0, 60])])
    a.write()


def stormbringer():
    hide = Mat(['#0a0e18', '#141c2c', '#20304a'], 0.35, seed=26, pattern='scales')
    core = Mat(['#80c8ff', '#c0e8ff', '#ffffff'], 0.3, seed=27, glow=True)
    horn = Mat(['#1a1a20', '#2e2e38', '#46465a'], 0.25, seed=28)
    wing = Mat(['#0e1420', '#1a2438', '#2a3a58'], 0.35, seed=29, pattern='tatter', alpha=0.92)
    face = chain(eyes([(0.2, 0.4), (0.8, 0.4), (0.5, 0.25)], '#e8f8ff', size=2), mouth(0.85, '#000000', 0.6, teeth='#c8e0ff'))
    sk = Skeleton('stormbringer', 1.6, 2.0)
    sk.bone('root', None, [0, 24, 0])
    body = sk.bone('body', 'root', [0, 6, 0])
    body.cube([-7, -16, -4.5], [14, 16, 9], hide)
    body.cube([-3, -12, -5], [6, 6, 1], core)
    chest = sk.bone('chest', 'body', [0, -6, 0])
    chest.cube([-8, -6, -5], [16, 6, 10], hide)
    head = sk.bone('head', 'body', [0, -16, -1])
    head.cube([-4, -8, -5], [8, 8, 8], hide, front=face)
    for sx in (-1, 1):
        head.cube([sx * 4 - (1 if sx < 0 else 0), -12, -1], [1, 5, 1], horn)
        head.cube([sx * 5 - (1 if sx < 0 else 0), -14, -1], [1, 3, 1], horn)
    for side, sx in (('right', -1), ('left', 1)):
        a_ = sk.bone('arm_' + side, 'body', [sx * 8.5, -14, 0], (0, 0, sx * 10))
        a_.cube([-2, -1, -2], [4, 14, 4], hide)
        f = sk.bone('forearm_' + side, 'arm_' + side, [sx * 8.5, -1, 0])
        f.cube([-1.5, 0, -1.5], [3, 12, 3], hide)
        f.cube([-2, 10, -2], [4, 3, 4], core)
        w = sk.bone('wing_' + side, 'body', [sx * 4, -14, 4], (0, sx * -20, 0))
        w.cube([0 if sx > 0 else -24, -2, 0], [24, 22, 1], wing)
    prev = 'body'
    for i in range(4):
        t = sk.bone(f'tail{i}', prev, [0, 6 + i * 5, 0])
        s = 7 - i * 1.5
        t.cube([-s / 2, 0, -s / 2], [int(s), 5, int(s)], hide if i < 3 else core)
        prev = f'tail{i}'
    sk.write(); sk.paint()
    a = Anim('stormbringer')
    for form, speed, amp in ((0, 40, 1.0), (1, 30, 1.4), (2, 20, 2.0)):
        c = a.clip(f'fly_form{form}', speed, True)
        c.wave('root', [0, 2 * amp, 0], 0, channel='position')
        c.wave('wing_left', [0, 0, 25 * amp], 0, (0, -20, -10)); c.wave('wing_right', [0, 0, -25 * amp], 0, (0, 20, 10))
        c.wave('body', [3 * amp, 0, 2], 0.2, (8, 0, 0))
        for i in range(4):
            c.wave(f'tail{i}', [8 * amp, 6 * amp, 0], i * 0.12, (12, 0, 0))
        c.wave('arm_left', [8, 0, -6], 0.3, (-15, 0, -10)); c.wave('arm_right', [8, 0, 6], 0.8, (-15, 0, 10))
        c.wave('head', [4, 8 * amp, 0], 0.4)
    a.clips['idle'] = a.clips['fly_form0']; a.clips['fly'] = a.clips['fly_form0']
    c = a.clip('bolt', 20)
    c.rot('arm_right', hold_curve(20, [(6, [-150, 0, 20]), (10, [-90, 0, 0]), (14, [-90, 0, 0])]))
    c.rot('forearm_right', hold_curve(20, [(6, [-40, 0, 0]), (10, [0, 0, 0])]))
    c.scale('chest', [(0, [1, 1, 1]), (8, [1.1, 1.05, 1.1]), (20, [1, 1, 1])])
    c = a.clip('call_lightning', 40)
    for s, sx in (('left', -1), ('right', 1)):
        c.rot('arm_' + s, hold_curve(40, [(10, [-170, 0, sx * -30]), (34, [-175, 0, sx * -30])]))
    c.rot('head', hold_curve(40, [(10, [-45, 0, 0])]))
    c.rot('wing_left', hold_curve(40, [(10, [0, 0, -40])])); c.rot('wing_right', hold_curve(40, [(10, [0, 0, 40])]))
    c = a.clip('gale', 30)
    c.rot('wing_left', hold_curve(30, [(8, [0, -60, -30]), (14, [0, 30, 20])]))
    c.rot('wing_right', hold_curve(30, [(8, [0, 60, 30]), (14, [0, -30, -20])]))
    c.rot('body', hold_curve(30, [(8, [-15, 0, 0]), (14, [15, 0, 0])]))
    c = a.clip('mimic', 40)
    c.rot('head', hold_curve(40, [(6, [0, 0, 30]), (20, [0, 0, -30]), (34, [0, 0, 20])]))
    c.scale('head', [(0, [1, 1, 1]), (10, [0.8, 1.2, 0.8]), (30, [0.8, 1.2, 0.8]), (40, [1, 1, 1])])
    c = a.clip('summon', 40)
    for s, sx in (('left', -1), ('right', 1)):
        c.rot('arm_' + s, hold_curve(40, [(12, [-90, sx * 60, 0]), (32, [-90, sx * 70, 0])]))
    c = a.clip('fracture', 30)
    c.rot('body', hold_curve(30, [(10, [-25, 0, 0]), (16, [35, 0, 0])]))
    c.pos('root', hold_curve(30, [(10, [0, 6, 0]), (16, [0, -4, 0])]))
    for s in ('left', 'right'):
        c.rot('arm_' + s, hold_curve(30, [(10, [-170, 0, 0]), (16, [-20, 0, 0])]))
    c = a.clip('invert', 40)
    c.rot('root', [(0, [0, 0, 0]), (20, [0, 0, 180]), (40, [0, 0, 360])])
    c = a.clip('shift', 16)
    c.scale('root', [(0, [1, 1, 1]), (6, [0.2, 1.6, 0.2]), (10, [0.2, 1.6, 0.2]), (16, [1, 1, 1])])
    c = a.clip('stagger', 50)
    c.rot('body', hold_curve(50, [(6, [-30, 0, 15]), (20, [40, 0, -10]), (40, [35, 0, -10])]))
    c.pos('root', hold_curve(50, [(20, [0, -8, 0]), (40, [0, -8, 0])]))
    c.rot('wing_left', hold_curve(50, [(20, [40, 0, 50])])); c.rot('wing_right', hold_curve(50, [(20, [40, 0, -50])]))
    c = a.clip('finale', 280)
    c.rot('root', [(0, [0, 0, 0]), (60, [0, 90, 0]), (180, [-20, 540, 0]), (260, [-60, 900, 0]), (280, [-90, 1080, 0])])
    c.scale('root', [(0, [1, 1, 1]), (100, [1.1, 1.1, 1.1]), (240, [1.4, 1.4, 1.4]), (270, [0.4, 0.4, 0.4]), (280, [0.01, 0.01, 0.01])])
    for s, sx in (('left', -1), ('right', 1)):
        c.rot('arm_' + s, [(0, [0, 0, 0]), (40, [-170, 0, sx * -40]), (280, [-170, 0, sx * -60])])
        c.rot('wing_' + s, [(0, [0, 0, 0]), (40, [0, 0, sx * -60]), (280, [0, 0, sx * -80])])
    c = a.clip('death', 20)
    c.scale('root', [(0, [0.01, 0.01, 0.01]), (20, [0.01, 0.01, 0.01])])
    a.write()


# ================================================================ friends

def friend():
    skins = {
        'mara': dict(hair=['#6a4a10', '#a87a20', '#d8b048'], coat=['#4a3818', '#6a5226', '#8a6e36'], legs=['#1e1e26', '#2c2c36', '#3a3a46'], eye='#3a6a3a'),
        'theo': dict(hair=['#1a1410', '#2a2018', '#3a2e22'], coat=['#1a2a40', '#2a4060', '#3a5880'], legs=['#2a2420', '#3a3228', '#4a4034'], eye='#4a3020'),
        'iris': dict(hair=['#100c10', '#1e161e', '#2e222e'], coat=['#4a1a40', '#6a2a5c', '#8a3c7a'], legs=['#1a1418', '#2a2026', '#3a2e34'], eye='#4a6a8a'),
    }
    a = Anim('friend')
    roles = {}
    def role(name):
        m = Mat(['#000000', '#808080', '#ffffff'], seed=30 + len(roles))
        m.role = name
        roles[name] = m
        return m
    cur = {}
    def face_paint(img, gl, x, y, w, h):
        s = cur['s']
        for yy in range(0, 2):
            for xx in range(w):
                px(img, x + xx, y + yy, s['hair'][1])
        px(img, x, y + 2, s['hair'][1]); px(img, x + w - 1, y + 2, s['hair'][1])
        ey = y + 4
        for ex in (x + 1, x + w - 3):
            px(img, ex, ey, '#f0ece4'); px(img, ex + 1, ey, s['eye'])
        if cur['id'] == 'theo':
            for ex in (x + 1, x + w - 3):
                for dx, dy in ((-1, -1), (2, -1), (-1, 1), (2, 1), (0, -1), (1, -1)):
                    px(img, ex + dx, ey + dy, '#1a1a1a')
        px(img, x + w // 2 - 1, y + 6, '#8a5a4a'); px(img, x + w // 2, y + 6, '#8a5a4a')
        return False
    def long_hair(img, gl, x, y, w, h, *rest):
        if cur['id'] == 'theo':
            img[y:y + h, x:x + w, 3] = 0
    sk = Skeleton('friend', 0.9375, 0.5)
    humanoid(sk, 12, 12, 8, 4, (8, 8, 8), 12, 4, 4, {'body': role('coat'), 'head': role('skin'), 'arm': role('coat'), 'leg': role('legs')}, face=face_paint)
    head = [b for b in sk.bones if b.name == 'head'][0]
    shell = head.cube([-4, -8, -4], [8, 8, 8], role('hair'), inflate=0.5)
    shell.front = lambda img, gl, x, y, w, h: _clear_face(img, x, y, w, h)
    lh = head.cube([-4.5, -7, 3.5], [9, 12, 2], role('hair'))
    lh.front = long_hair; lh.sides = long_hair; lh.top = long_hair
    sk.write()
    pal = {'skin': (['#b08868', '#c8a080', '#dcb898'], 0.15, None, 0.05)}
    for fid, s in skins.items():
        cur['s'], cur['id'] = s, fid
        def recolor(m, s=s):
            if m.role == 'skin':
                return Mat(['#b08868', '#c8a080', '#dcb898'], 0.15, seed=m.seed, gradient=0.05)
            if m.role == 'hair':
                return Mat(s['hair'], 0.35, seed=m.seed)
            if m.role == 'coat':
                return Mat(s['coat'], 0.25, seed=m.seed, pattern='cloth')
            return Mat(s['legs'], 0.25, seed=m.seed)
        sk.paint(tex_id='friend_' + fid, recolor=recolor)
    biped_basics(a, s=1.0, walk_len=22, arm_swing=0.7)
    c = a.clip('wave', 30)
    c.rot('arm_right', hold_curve(30, [(5, [-160, 0, 20]), (10, [-160, 0, -10]), (15, [-160, 0, 25]), (20, [-160, 0, -10])]))
    c = a.clip('point', 30)
    c.rot('arm_right', hold_curve(30, [(6, [-90, -10, 0]), (24, [-90, -10, 0])]))
    c.rot('head', hold_curve(30, [(6, [0, -15, 0])]))
    c = a.clip('flinch', 12)
    c.rot('body', hold_curve(12, [(3, [-12, 0, 0])])); c.rot('head', hold_curve(12, [(3, [10, 0, 0])]))
    for s, sx in (('left', 1), ('right', -1)):
        c.rot('arm_' + s, hold_curve(12, [(3, [-110, 0, sx * 30])]))
    c = a.clip('kneel', 60)
    c.rot('leg_right', hold_curve(60, [(10, [-90, 0, 0]), (50, [-90, 0, 0])]))
    c.rot('leg_left', hold_curve(60, [(10, [90, 0, 0]), (50, [90, 0, 0])]))
    c.pos('root', hold_curve(60, [(10, [0, -6, 0]), (50, [0, -6, 0])]))
    c.rot('arm_right', hold_curve(60, [(14, [-40, 0, 0]), (50, [-40, 0, 0])]))
    c = a.clip('reach', 40)
    c.rot('arm_right', hold_curve(40, [(8, [-100, 0, 0]), (34, [-105, 0, 0])]))
    c.rot('arm_left', hold_curve(40, [(10, [-95, 0, 0]), (34, [-100, 0, 0])]))
    c.rot('body', hold_curve(40, [(8, [10, 0, 0])]))
    c = a.clip('look_back', 40)
    c.rot('head', hold_curve(40, [(8, [0, 80, 0]), (32, [0, 85, 0])]))
    c.rot('body', hold_curve(40, [(8, [0, 25, 0])]))
    c = a.clip('cower', 60)
    c.rot('body', hold_curve(60, [(8, [30, 0, 0]), (52, [30, 0, 0])]))
    c.pos('root', hold_curve(60, [(8, [0, -4, 0]), (52, [0, -4, 0])]))
    for s, sx in (('left', 1), ('right', -1)):
        c.rot('arm_' + s, hold_curve(60, [(8, [-150, 0, sx * -25]), (52, [-150, 0, sx * -25])]))
    c.rot('leg_left', hold_curve(60, [(8, [-50, 0, 0])])); c.rot('leg_right', hold_curve(60, [(8, [-50, 0, 0])]))
    c = a.clip('embrace', 60)
    for s, sx in (('left', 1), ('right', -1)):
        c.rot('arm_' + s, hold_curve(60, [(10, [-80, sx * 30, 0]), (50, [-80, sx * 45, 0])]))
    c.rot('head', hold_curve(60, [(10, [15, 0, 8])]))
    a.write()


def _clear_face(img, x, y, w, h):
    # The hair shell is open at the face except for a fringe across the top.
    img[y + 2:y + h, x + 1:x + w - 1, 3] = 0
    return False


def widow_reflection():
    widow('widow_reflection', glassy=True)


if __name__ == '__main__':
    for f in (watcher, hollow_villager, gloam_crawler, shade, crimson_hound, hollow_squire, storm_wraith,
              widow, widow_reflection, hollow_king, stormbringer, friend):
        f()
    print('entities ok')
