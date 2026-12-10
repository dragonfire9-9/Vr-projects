#!/usr/bin/env python3
"""LUMINA - true 3D sword view models built from cuboids.

Each sword has a pommel, wrapped grip, crossguard, a bevelled blade with a
raised fuller and a tapered tip. The model is built upright and every element
is turned -45 degrees around the model centre, so it matches the angle of the
vanilla sprite and fits the vanilla handheld pose.
"""
import json, os, sys
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)

MATS = {
    "wooden_sword":    dict(blade="block/oak_planks",      guard="block/oak_log",         grip="block/stripped_oak_log",    pommel="block/oak_log"),
    "stone_sword":     dict(blade="block/stone",           guard="block/cobblestone",     grip="block/stripped_spruce_log", pommel="block/cobblestone"),
    "iron_sword":      dict(blade="block/iron_block",      guard="block/smooth_stone",    grip="block/stripped_dark_oak_log", pommel="block/iron_block"),
    "golden_sword":    dict(blade="block/gold_block",      guard="block/gold_block",      grip="block/red_wool",            pommel="block/raw_gold_block"),
    "diamond_sword":   dict(blade="block/diamond_block",   guard="block/gold_block",      grip="block/black_wool",          pommel="block/diamond_block"),
    "netherite_sword": dict(blade="block/netherite_block", guard="block/ancient_debris_side", grip="block/black_wool",      pommel="block/netherite_block"),
}

HANDHELD = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand":  {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [-6, -84, 32], "translation": [2.0, 2.4, 0.2], "scale": [0.76, 0.76, 0.76]},
    "firstperson_lefthand":  {"rotation": [-6, 84, -32], "translation": [2.0, 2.4, 0.2], "scale": [0.76, 0.76, 0.76]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
}

ROT = {"angle": -45, "axis": "z", "origin": [8, 8, 8]}

def box(frm, to, tex, uvscale=1.0):
    faces = {}
    sx, sy, sz = (to[i] - frm[i] for i in range(3))
    def uv(w, h):
        w = min(16, max(0.5, w * uvscale)); h = min(16, max(0.5, h * uvscale))
        return [4, 0, 4 + w, h] if 4 + w <= 16 else [0, 0, w, h]
    for f, (w, h) in {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy), "up": (sx, sz), "down": (sx, sz)}.items():
        faces[f] = {"uv": uv(w, h), "texture": "#" + tex}
    return {"from": frm, "to": to, "rotation": ROT, "faces": faces}

def sword(m):
    e = []
    e.append(box([7.1, -3.2, 7.1], [8.9, -1.6, 8.9], "pommel"))
    e.append(box([7.35, -1.6, 7.35], [8.65, 3.4, 8.65], "grip"))
    for y in (-0.6, 0.9, 2.4):  # leather wraps
        e.append(box([7.25, y, 7.25], [8.75, y + 0.45, 8.75], "grip"))
    e.append(box([4.2, 3.4, 7.0], [11.8, 4.7, 9.0], "guard"))
    e.append(box([3.6, 3.6, 7.2], [4.2, 4.9, 8.8], "guard"))     # flared quillon tips
    e.append(box([11.8, 3.6, 7.2], [12.4, 4.9, 8.8], "guard"))
    e.append(box([7.0, 4.7, 7.65], [9.0, 16.4, 8.35], "blade", 1.0))  # blade body
    e.append(box([6.55, 4.9, 7.85], [7.0, 15.8, 8.15], "blade"))      # bevelled edges
    e.append(box([9.0, 4.9, 7.85], [9.45, 15.8, 8.15], "blade"))
    e.append(box([7.7, 5.2, 7.55], [8.3, 14.2, 8.45], "fuller"))      # raised fuller ridge
    e.append(box([7.3, 16.4, 7.72], [8.7, 17.8, 8.28], "blade"))      # tapered tip
    e.append(box([7.65, 17.8, 7.8], [8.35, 18.9, 8.2], "blade"))
    tex = {"blade": m["blade"], "guard": m["guard"], "grip": m["grip"], "pommel": m["pommel"],
           "fuller": m["guard"] if m["blade"] == m["guard"] else m["pommel"], "particle": m["blade"]}
    # No parent: anything inheriting builtin/generated would ignore our elements.
    return {"gui_light": "front", "textures": tex, "elements": e,
            "display": {**HANDHELD, "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
                        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
                        "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]}}}

for name, m in MATS.items():
    json.dump(sword(m), open(os.path.join(OUT, name + ".json"), "w"), indent=1)
print("swords:", ", ".join(MATS))
