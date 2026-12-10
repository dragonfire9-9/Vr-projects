#!/usr/bin/env python3
"""Generates the mod's data pack JSON (dimension, worldgen, damage types, loot, recipes, tags).

Run from the project root:  python3 tools/gen_data.py
Everything is written under src/main/resources/data/. The script is the source of truth:
edit here and re-run rather than editing the JSON by hand.
"""
import json, os, shutil

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "data")
NS = "nightmarestorm"
M = NS + ":"


def write(path, obj):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        json.dump(obj, f, indent=2)


def state(name, **props):
    s = {"Name": name if ":" in name else M + name}
    if props:
        s["Properties"] = {k: str(v).lower() for k, v in props.items()}
    return s


# =============================================================== blocks
WOOD = ["ashgrave_planks", "ashgrave_plank_stairs", "ashgrave_plank_slab", "ashgrave_floorboards", "ashgrave_panel",
        "ashgrave_wallpaper", "ashgrave_wallpaper_torn", "ashgrave_bookshelf", "portrait", "grandfather_clock",
        "deadwood_log", "deadwood_planks", "drowned_planks"]
STONE = ["ashgrave_bricks", "ashgrave_brick_stairs", "ashgrave_brick_slab", "ashgrave_tiles", "cracked_marble", "ashgrave_slate",
         "cathedral_stone", "cathedral_bricks", "cathedral_brick_stairs", "cathedral_brick_slab", "carved_cathedral_stone",
         "cathedral_pillar", "crimson_rock", "veined_crimson_rock", "storm_basalt", "storm_spire", "vigil_lantern", "candelabra"]
SOIL = ["pale_soil", "ashen_dirt", "silt", "crimson_crust"]
GLASS = ["grimy_glass", "crimson_stained_glass", "violet_stained_glass", "storm_glass"]
PLANTS = ["gloomcap", "wraithgrass", "ember_bloom"]
MISC = ["ritual_candle"]
NO_DROP = ["rift_frame", "rift_portal", "sealed_gate", "oath_brazier", "light_anchor"]
SLABS = [b for b in WOOD + STONE if b.endswith("_slab")]

# =============================================================== dimension
write(f"{NS}/dimension_type/otherworld.json", {
    "ambient_light": 0.06, "bed_works": False, "coordinate_scale": 1.0, "effects": M + "otherworld",
    "fixed_time": 18000, "has_ceiling": False, "has_raids": False, "has_skylight": True, "height": 256,
    "infiniburn": "#minecraft:infiniburn_overworld", "logical_height": 256, "min_y": 0,
    "monster_spawn_block_light_limit": 0,
    "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 11},
    "natural": False, "piglin_safe": False, "respawn_anchor_works": False, "ultrawarm": False})

BIOMES = {"forest": "forgotten_forest", "drowned": "drowned_village", "cathedral": "hollow_cathedral",
          "crimson": "crimson_expanse", "eye": "eye_of_the_storm"}

write(f"{NS}/dimension/otherworld.json", {
    "type": M + "otherworld",
    "generator": {"type": "minecraft:noise", "settings": M + "otherworld",
                  "biome_source": dict({"type": M + "regions"}, **{k: M + v for k, v in BIOMES.items()})}})


def biome_is(*names):
    return {"type": "minecraft:biome", "biome_is": [M + n for n in names]}


def block_rule(b):
    return {"type": "minecraft:block", "result_state": state(b)}


def cond(c, then):
    return {"type": "minecraft:condition", "if_true": c, "then_run": then}


FLOOR = {"type": "minecraft:stone_depth", "offset": 0, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}
UNDER = {"type": "minecraft:stone_depth", "offset": 0, "surface_type": "floor", "add_surface_depth": True, "secondary_depth_range": 0}
ABOVE_WATER = {"type": "minecraft:water", "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False}

surface = {"type": "minecraft:sequence", "sequence": [
    cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
          "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 4}}, block_rule("minecraft:bedrock")),
    cond(biome_is("crimson_expanse"), {"type": "minecraft:sequence", "sequence": [
        cond(FLOOR, block_rule("crimson_crust")),
        cond({"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": 0.45, "max_threshold": 9}, block_rule("veined_crimson_rock")),
        block_rule("crimson_rock")]}),
    cond(biome_is("eye_of_the_storm"), {"type": "minecraft:sequence", "sequence": [
        cond(FLOOR, block_rule("storm_basalt")), block_rule("storm_basalt")]}),
    cond(biome_is("hollow_cathedral"), {"type": "minecraft:sequence", "sequence": [
        cond(FLOOR, cond(ABOVE_WATER, block_rule("ashen_dirt"))), cond(UNDER, block_rule("cathedral_stone"))]}),
    cond(biome_is("drowned_village"), {"type": "minecraft:sequence", "sequence": [
        cond(FLOOR, block_rule("silt")), cond(UNDER, block_rule("silt"))]}),
    cond(FLOOR, cond(ABOVE_WATER, block_rule("pale_soil"))),
    cond(FLOOR, block_rule("silt")),
    cond(UNDER, block_rule("ashen_dirt")),
]}

terrain = {"type": M + "otherworld_terrain"}
router = {k: 0.0 for k in ["barrier", "continents", "depth", "erosion", "fluid_level_floodedness", "fluid_level_spread",
                           "lava", "ridges", "temperature", "vegetation", "vein_gap", "vein_ridged", "vein_toggle"]}
router["initial_density_without_jaggedness"] = terrain
router["final_density"] = terrain
write(f"{NS}/worldgen/noise_settings/otherworld.json", {
    "sea_level": 62, "disable_mob_generation": False, "aquifers_enabled": False, "ore_veins_enabled": False,
    "legacy_random_source": False,
    "default_block": state("minecraft:deepslate"), "default_fluid": state("minecraft:water", level=0),
    "noise": {"min_y": 0, "height": 256, "size_horizontal": 1, "size_vertical": 2},
    "noise_router": router, "spawn_target": [], "surface_rule": surface})

# =============================================================== features
def configured(name, cfg):
    write(f"{NS}/worldgen/configured_feature/{name}.json", cfg)


def placed(name, feature, placement):
    write(f"{NS}/worldgen/placed_feature/{name}.json", {"feature": feature, "placement": placement})


def count(n): return {"type": "minecraft:count", "count": n}
def chance(n): return {"type": "minecraft:rarity_filter", "chance": n}
SQUARE = {"type": "minecraft:in_square"}
SURFACE = {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}
OCEAN_FLOOR = {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}
BIOME = {"type": "minecraft:biome"}

for f in ["dead_tree", "crimson_spike", "storm_pillar", "floating_debris"]:
    configured(f, {"type": M + f, "config": {}})


def patch(name, block, tries, spread):
    configured(name, {"type": "minecraft:random_patch", "config": {
        "tries": tries, "xz_spread": spread, "y_spread": 3,
        "feature": {"feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": state(block)}}},
                    "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                        {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                        {"type": "minecraft:would_survive", "state": state(block)}]}}]}}})


patch("patch_gloomcap", "gloomcap", 24, 6)
patch("patch_wraithgrass", "wraithgrass", 64, 7)
patch("patch_ember_bloom", "ember_bloom", 20, 5)

placed("dead_tree_dense", M + "dead_tree", [count(5), SQUARE, SURFACE, BIOME])
placed("dead_tree_sparse", M + "dead_tree", [chance(3), SQUARE, SURFACE, BIOME])
placed("crimson_spike", M + "crimson_spike", [count(2), SQUARE, SURFACE, BIOME])
placed("storm_pillar", M + "storm_pillar", [chance(2), SQUARE, SURFACE, BIOME])
placed("floating_debris", M + "floating_debris", [chance(3), SQUARE, SURFACE, BIOME])
placed("patch_gloomcap", M + "patch_gloomcap", [chance(4), SQUARE, SURFACE, BIOME])
placed("patch_wraithgrass", M + "patch_wraithgrass", [count(3), SQUARE, SURFACE, BIOME])
placed("patch_wraithgrass_sparse", M + "patch_wraithgrass", [chance(2), SQUARE, SURFACE, BIOME])
placed("patch_ember_bloom", M + "patch_ember_bloom", [chance(2), SQUARE, SURFACE, BIOME])

# =============================================================== biomes
def spawn(t, w, lo, hi):
    return {"type": t if ":" in t else M + t, "weight": w, "minCount": lo, "maxCount": hi}


def features(veg):
    steps = [[] for _ in range(11)]
    steps[9] = veg  # vegetal_decoration
    return steps


def biome(name, fog, sky, water, water_fog, particle, prob, ambient, additions, mood, veg, monsters, precip=False, temp=0.4):
    effects = {"fog_color": fog, "sky_color": sky, "water_color": water, "water_fog_color": water_fog,
               "foliage_color": 0x4a4a42, "grass_color": 0x55554a,
               "particle": {"options": {"type": M + particle}, "probability": prob},
               "ambient_sound": M + ambient,
               "additions_sound": {"sound": M + additions, "tick_chance": 0.0035},
               "mood_sound": {"sound": M + mood, "tick_delay": 3000, "block_search_extent": 8, "offset": 2.0}}
    write(f"{NS}/worldgen/biome/{name}.json", {
        "has_precipitation": precip, "temperature": temp, "downfall": 0.6 if precip else 0.0, "effects": effects,
        "spawners": {"monster": monsters, "creature": [], "ambient": [], "axolotls": [], "underground_water_creature": [],
                     "water_creature": [], "water_ambient": [], "misc": []},
        "spawn_costs": {}, "carvers": {}, "features": features(veg)})


biome("forgotten_forest", 0x2b2d33, 0x16181d, 0x2c3a3f, 0x0b1012, "ethereal_mote", 0.004, "ambient.forest", "ambient.whisper",
      "ambient.creak", [M + "dead_tree_dense", M + "patch_wraithgrass", M + "patch_gloomcap"],
      [spawn("watcher", 20, 1, 1), spawn("hollow_villager", 60, 1, 3), spawn("gloam_crawler", 50, 1, 2), spawn("shade", 15, 1, 1)])
biome("drowned_village", 0x27323a, 0x141b22, 0x1c3a40, 0x061418, "mist", 0.012, "ambient.water", "ambient.drip",
      "ambient.whisper", [M + "dead_tree_sparse", M + "patch_wraithgrass_sparse"],
      [spawn("hollow_villager", 80, 2, 4), spawn("shade", 30, 1, 2), spawn("gloam_crawler", 20, 1, 1)], precip=True)
biome("hollow_cathedral", 0x2d2a33, 0x18141f, 0x2a2a3a, 0x0c0b12, "spirit_dust", 0.006, "ambient.choir", "ambient.whisper",
      "ambient.hum", [M + "patch_wraithgrass_sparse"],
      [spawn("hollow_squire", 70, 1, 2), spawn("shade", 30, 1, 1), spawn("hollow_villager", 30, 1, 2)])
biome("crimson_expanse", 0x3a1414, 0x2a0808, 0x5a1a1a, 0x1a0505, "ash", 0.02, "ambient.rumble", "ambient.heartbeat",
      "ambient.whisper", [M + "crimson_spike", M + "patch_ember_bloom"],
      [spawn("crimson_hound", 80, 2, 4), spawn("watcher", 10, 1, 1), spawn("shade", 20, 1, 1)], temp=1.2)
biome("eye_of_the_storm", 0x1e2633, 0x0b1220, 0x20304a, 0x080c14, "storm_streak", 0.01, "ambient.storm", "ambient.thunder",
      "ambient.wind_gust", [M + "storm_pillar", M + "floating_debris"],
      [spawn("storm_wraith", 60, 1, 2)], precip=True)

# =============================================================== structures
ALL_BIOMES = [M + v for v in BIOMES.values()]
LANDMARKS = {"arrival": (0, 0), "mirror_manor": (0, -150), "drowned_village": (560, 0), "hollow_cathedral": (1000, 0),
             "observatory": (1420, 180), "eye_of_the_storm": (2000, 0)}
for i, (bp, (x, z)) in enumerate(LANDMARKS.items()):
    write(f"{NS}/worldgen/structure/{bp}.json", {
        "type": M + "blueprint", "biomes": ALL_BIOMES, "spawn_overrides": {}, "step": "surface_structures",
        "terrain_adaptation": "none", "blueprint": bp, "landmark": True})
    write(f"{NS}/worldgen/structure_set/{bp}.json", {
        "placement": {"type": M + "fixed", "block_x": x, "block_z": z, "salt": 7310 + i},
        "structures": [{"structure": M + bp, "weight": 1}]})

SPREAD = {"forest_camp": (["forgotten_forest"], 18, 8), "forest_ruin": (["forgotten_forest"], 24, 10),
          "drowned_house": (["drowned_village"], 10, 4), "crimson_obelisk": (["crimson_expanse"], 20, 9)}
for i, (bp, (biomes, spacing, sep)) in enumerate(SPREAD.items()):
    write(f"{NS}/worldgen/structure/{bp}.json", {
        "type": M + "blueprint", "biomes": [M + b for b in biomes], "spawn_overrides": {}, "step": "surface_structures",
        "terrain_adaptation": "none", "blueprint": bp})
    write(f"{NS}/worldgen/structure_set/{bp}.json", {
        "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": sep, "salt": 99120 + i * 31},
        "structures": [{"structure": M + bp, "weight": 1}]})

# =============================================================== damage types
for name, scaling, exhaustion in [("bleeding", "never", 0.0), ("spectral", "when_caused_by_living_non_player", 0.1),
                                  ("storm", "when_caused_by_living_non_player", 0.1), ("storm_wall", "never", 0.0)]:
    write(f"{NS}/damage_type/{name}.json", {"message_id": f"{NS}.{name}", "scaling": scaling, "exhaustion": exhaustion})


def tag(path, values, replace=False):
    write(path, {"replace": replace, "values": values})


tag("minecraft/tags/damage_type/bypasses_armor.json", [M + "bleeding", M + "storm_wall"])
tag("minecraft/tags/damage_type/no_knockback.json", [M + "bleeding", M + "storm_wall"])
tag("minecraft/tags/damage_type/no_impact.json", [M + "bleeding"])
tag("minecraft/tags/damage_type/is_lightning.json", [M + "storm"])
tag(f"{NS}/tags/damage_type/blessed.json", [M + "spectral", M + "storm"])

# =============================================================== entity & item tags
MOBS = ["watcher", "hollow_villager", "gloam_crawler", "shade", "crimson_hound", "hollow_squire", "storm_wraith"]
BOSSES = ["widow", "widow_reflection", "hollow_king", "stormbringer"]
tag(f"{NS}/tags/entity_type/otherworldly.json", [M + m for m in MOBS + BOSSES])
tag(f"{NS}/tags/item/blessed_weapons.json", [M + i for i in ["ceremonial_blade", "wraithbone_spear", "penitent_hammer", "lumen_repeater"]])
tag("minecraft/tags/item/swords.json", [M + "ceremonial_blade", M + "ashgraves_regret"])

tag("minecraft/tags/block/mineable/axe.json", [M + b for b in WOOD])
tag("minecraft/tags/block/mineable/pickaxe.json", [M + b for b in STONE])
tag("minecraft/tags/block/mineable/shovel.json", [M + b for b in SOIL])
tag("minecraft/tags/block/logs.json", [M + "deadwood_log"])
tag("minecraft/tags/item/logs.json", [M + "deadwood_log"])
tag("minecraft/tags/block/planks.json", [M + "ashgrave_planks", M + "deadwood_planks", M + "drowned_planks"])
tag("minecraft/tags/item/planks.json", [M + "ashgrave_planks", M + "deadwood_planks", M + "drowned_planks"])
tag("minecraft/tags/block/stairs.json", [M + "ashgrave_plank_stairs", M + "ashgrave_brick_stairs", M + "cathedral_brick_stairs"])
tag("minecraft/tags/block/slabs.json", [M + s for s in SLABS])
tag("minecraft/tags/block/dirt.json", [M + "pale_soil", M + "ashen_dirt", M + "silt", M + "crimson_crust"])
tag("minecraft/tags/block/impermeable.json", [M + g for g in GLASS])
tag("minecraft/tags/block/infiniburn_overworld.json", [])

# =============================================================== loot tables
def self_drop(b):
    entry = {"type": "minecraft:item", "name": M + b}
    if b in SLABS:
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                               "conditions": [{"condition": "minecraft:block_state_property", "block": M + b, "properties": {"type": "double"}}]},
                              {"function": "minecraft:explosion_decay"}]
    pool = {"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": f"{NS}:blocks/{b}"}


for b in WOOD + STONE + SOIL + PLANTS + MISC:
    write(f"{NS}/loot_table/blocks/{b}.json", self_drop(b))
for g in GLASS:  # glass needs silk touch, like vanilla
    t = self_drop(g)
    t["pools"][0]["conditions"] = [{"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]
    write(f"{NS}/loot_table/blocks/{g}.json", t)


def item_entry(item, weight=1, lo=1, hi=1, extra=None):
    e = {"type": "minecraft:item", "name": item if ":" in item else M + item, "weight": weight}
    fns = []
    if (lo, hi) != (1, 1):
        fns.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if extra:
        fns += extra
    if fns:
        e["functions"] = fns
    return e


def chest(name, rolls, entries):
    write(f"{NS}/loot_table/chests/{name}.json", {"type": "minecraft:chest", "random_sequence": f"{NS}:chests/{name}",
                                                   "pools": [{"rolls": {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": entries}]})


chest("manor_common", (2, 4), [item_entry("minecraft:candle", 10, 1, 3), item_entry("bandage", 8, 1, 2), item_entry("minecraft:paper", 8, 1, 4),
                               item_entry("minecraft:book", 5), item_entry("minecraft:string", 6, 1, 3), item_entry("minecraft:clock", 2),
                               item_entry("laudanum", 3), item_entry("minecraft:gold_nugget", 5, 1, 4), item_entry("ritual_candle", 3),
                               item_entry("minecraft:bone", 4, 1, 2)])
chest("manor_kitchen", (2, 5), [item_entry("minecraft:bread", 10, 1, 3), item_entry("minecraft:apple", 6, 1, 2), item_entry("minecraft:potato", 6, 1, 4),
                                item_entry("minecraft:rotten_flesh", 5, 1, 3), item_entry("minecraft:glass_bottle", 5, 1, 2),
                                item_entry("minecraft:honey_bottle", 2), item_entry("bandage", 4)])
chest("forest_camp", (3, 5), [item_entry("bandage", 10, 1, 3), item_entry("splint", 6), item_entry("minecraft:cooked_beef", 8, 1, 3),
                              item_entry("minecraft:torch", 8, 2, 6), item_entry("lumen_bolt", 6, 4, 10), item_entry("minecraft:arrow", 5, 2, 8),
                              item_entry("ritual_candle", 4), item_entry("holy_water", 2), item_entry("spirit_thread", 3, 1, 2)])
chest("ruin", (2, 4), [item_entry("minecraft:iron_ingot", 6, 1, 3), item_entry("spirit_thread", 6, 1, 3), item_entry("holy_water", 4),
                       item_entry("minecraft:amethyst_shard", 5, 1, 4), item_entry("laudanum", 3), item_entry("lumen_bolt", 5, 4, 8),
                       item_entry("ceremonial_blade", 1), item_entry("protective_talisman", 1)])
chest("drowned_house", (2, 4), [item_entry("minecraft:kelp", 8, 2, 5), item_entry("minecraft:cod", 6, 1, 3), item_entry("bandage", 6, 1, 2),
                                item_entry("splint", 4), item_entry("minecraft:prismarine_shard", 4, 1, 3), item_entry("holy_water", 3),
                                item_entry("minecraft:nautilus_shell", 1), item_entry("spirit_thread", 4, 1, 2)])


def mob_loot(name, entries):
    write(f"{NS}/loot_table/entities/{name}.json", {"type": "minecraft:entity", "random_sequence": f"{NS}:entities/{name}",
                                                     "pools": [{"rolls": 1, "entries": entries}]})


looting = [{"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]
mob_loot("watcher", [item_entry("spirit_thread", 1, 1, 2, looting)])
mob_loot("hollow_villager", [item_entry("minecraft:rotten_flesh", 3, 0, 2, looting), item_entry("bandage", 1)])
mob_loot("gloam_crawler", [item_entry("minecraft:string", 3, 0, 2, looting), item_entry("gloomcap", 1)])
mob_loot("shade", [item_entry("spirit_thread", 1, 0, 1, looting)])
mob_loot("crimson_hound", [item_entry("minecraft:bone", 3, 0, 2, looting), item_entry("ember_bloom", 1)])
mob_loot("hollow_squire", [item_entry("minecraft:iron_nugget", 3, 1, 4, looting), item_entry("holy_water", 1)])
mob_loot("storm_wraith", [item_entry("minecraft:amethyst_shard", 2, 0, 2, looting), item_entry("lumen_bolt", 1, 2, 4)])
for b in BOSSES + ["friend"]:
    write(f"{NS}/loot_table/entities/{b}.json", {"type": "minecraft:entity", "pools": []})

# =============================================================== recipes
def shaped(name, pattern, key, result, n=1):
    write(f"{NS}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                       "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v if ":" in v else M + v}) for k, v in key.items()},
                                       "result": {"id": result if ":" in result else M + result, "count": n}})


def shapeless(name, ingredients, result, n=1):
    write(f"{NS}/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                       "ingredients": [({"tag": i[1:]} if i.startswith("#") else {"item": i if ":" in i else M + i}) for i in ingredients],
                                       "result": {"id": result if ":" in result else M + result, "count": n}})


shapeless("storm_sigil", ["fragment_of_grief", "fragment_of_ash", "fragment_of_wrath"], "storm_sigil")
shapeless("bandage", ["minecraft:paper", "minecraft:string", "#minecraft:wool"], "bandage", 2)
shaped("splint", ["S", "B", "S"], {"S": "minecraft:stick", "B": "bandage"}, "splint")
shapeless("laudanum", ["minecraft:glass_bottle", "gloomcap", "minecraft:sugar"], "laudanum")
shapeless("holy_water", ["minecraft:glass_bottle", "ritual_candle", "minecraft:glowstone_dust"], "holy_water")
shaped("spirit_thread", ["SGS"], {"S": "minecraft:string", "G": "gloomcap"}, "spirit_thread", 2)
shaped("ritual_candle", ["S", "W", "G"], {"S": "minecraft:string", "W": "minecraft:honeycomb", "G": "gloomcap"}, "ritual_candle", 2)
shaped("lumen_bolt", ["G", "A"], {"G": "minecraft:glowstone_dust", "A": "minecraft:arrow"}, "lumen_bolt", 4)
shaped("protective_talisman", [" T ", "TAT", " T "], {"T": "spirit_thread", "A": "minecraft:amethyst_shard"}, "protective_talisman")
shaped("ancient_lantern", [" I ", "IGI", " I "], {"I": "minecraft:iron_ingot", "G": "gloomcap"}, "ancient_lantern")
shaped("candelabra", ["CCC", " I ", " I "], {"C": "minecraft:candle", "I": "minecraft:gold_ingot"}, "candelabra")
shapeless("deadwood_planks", ["deadwood_log"], "deadwood_planks", 4)
shapeless("ashgrave_planks", ["deadwood_planks", "minecraft:charcoal"], "ashgrave_planks", 1)
shaped("ashgrave_plank_stairs", ["P  ", "PP ", "PPP"], {"P": "ashgrave_planks"}, "ashgrave_plank_stairs", 4)
shaped("ashgrave_plank_slab", ["PPP"], {"P": "ashgrave_planks"}, "ashgrave_plank_slab", 6)
shaped("ashgrave_brick_stairs", ["P  ", "PP ", "PPP"], {"P": "ashgrave_bricks"}, "ashgrave_brick_stairs", 4)
shaped("ashgrave_brick_slab", ["PPP"], {"P": "ashgrave_bricks"}, "ashgrave_brick_slab", 6)
shaped("cathedral_bricks", ["SS", "SS"], {"S": "cathedral_stone"}, "cathedral_bricks", 4)
shaped("cathedral_brick_stairs", ["P  ", "PP ", "PPP"], {"P": "cathedral_bricks"}, "cathedral_brick_stairs", 4)
shaped("cathedral_brick_slab", ["PPP"], {"P": "cathedral_bricks"}, "cathedral_brick_slab", 6)
shaped("cathedral_pillar", ["S", "S"], {"S": "cathedral_bricks"}, "cathedral_pillar", 2)
shaped("ashgrave_floorboards", ["PP", "PP"], {"P": "ashgrave_planks"}, "ashgrave_floorboards", 4)
shaped("ashgrave_bookshelf", ["PPP", "BBB", "PPP"], {"P": "ashgrave_planks", "B": "minecraft:book"}, "ashgrave_bookshelf")
print("data written to", os.path.normpath(ROOT))
