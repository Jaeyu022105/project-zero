"""Writes the data files of the hidden realms (DESIGN-DOCUMENT §16h): attacks, circles, affinities, tags, loot, worlds, peoples, shops.
Run from the repo root: python tools/reach/data.py   (texts: tools/reach/texts.py)"""
from __future__ import annotations

import json
from pathlib import Path

DATA = Path("src/main/resources/data")
PZ = DATA / "projectzero"


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- attacks
def blow(windup, signal, recover, reach, arc, damage, near, far, weight, cooldown, strike=3, hold=8, poise=None, push=0.7, parry=True, lunge=0.0, phase=1, chain=None, ripple=0.0, ground=False):
    d = {"type": "melee", "windup": windup, "signal": signal, "strike": strike, "end_pose": hold, "recover": recover, "reach": reach, "arc": arc,
         "damage": damage, "poise_damage": round(12 + damage * 12) if poise is None else poise, "knockback": push, "parryable": parry, "ground_only": ground, "lunge": lunge,
         "min_range": near, "max_range": far, "weight": weight, "cooldown": cooldown, "min_phase": phase}
    if chain:
        d["chain"] = chain
    if ripple:
        d["ripple"] = ripple
    return d


def cast(windup, recover, near, far, weight, cooldown, signal=9, hold=12, phase=1, chain=None, parry=False):
    """The pose only; what it does is in the creature's own code."""
    return blow(windup, signal, recover, 1.0, 20, 0.0, near, far, weight, cooldown, hold=hold, poise=0, push=0.0, parry=parry, phase=phase, chain=chain)


STONE = ("block.stone.step", "block.amethyst_block.chime", "entity.player.attack.sweep", "block.calcite.break")
BEAST = ("entity.ravager.step", "entity.ravager.ambient", "entity.player.attack.sweep", "entity.player.attack.strong")
BONE = ("entity.wolf.pant", "entity.wolf.growl", "entity.player.attack.sweep", "entity.player.attack.strong")
IRON = ("block.chain.step", "block.chain.place", "entity.player.attack.sweep", "block.chain.break")
WHEEL = ("block.grindstone.use", "block.amethyst_block.resonate", "entity.illusioner.cast_spell", "block.amethyst_block.break")
WING = ("entity.phantom.flap", "entity.phantom.ambient", "entity.phantom.swoop", "entity.phantom.bite")
STAG = ("entity.horse.breathe", "entity.goat.prepare_ram", "entity.player.attack.sweep", "entity.goat.ram_impact")
CRANE = ("entity.phantom.flap", "block.bell.resonate", "entity.player.attack.sweep", "entity.generic.splash")
SMITH = ("block.anvil.place", "item.trident.thunder", "entity.player.attack.sweep", "block.anvil.land")
CAIRN = ("block.bone_block.step", "entity.ravager.roar", "entity.player.attack.sweep", "block.bone_block.break")
FURNACE = ("block.blastfurnace.fire_crackle", "block.lava.extinguish", "entity.player.attack.sweep", "block.netherite_block.break")
GULLET = ("block.slime_block.step", "entity.warden.listening", "entity.player.attack.sweep", "entity.frog.eat")
KEEPER = ("block.chain.step", "block.bell.use", "entity.player.attack.sweep", "block.anvil.land")

ATTACKS = {
    "plumb_warden": (STONE, {
        "plumb_swing": blow(13, 7, 17, 3.6, 130, 1.0, 0, 3.7, 44, 26),
        "plumb_drop": blow(19, 8, 26, 4.0, 60, 1.3, 1.5, 4.6, 26, 90, parry=False, ripple=4.0),
        "straighten": cast(18, 24, 0, 14, 16, 260),
    }),
    "vigil_lion": (BEAST, {
        "maul": blow(11, 6, 15, 3.4, 120, 1.0, 0, 3.4, 44, 22, lunge=0.3),
        "pounce": blow(14, 7, 20, 3.0, 110, 1.25, 4, 11, 34, 90, strike=7, lunge=1.3, push=0.9),
        "verdict_roar": cast(20, 24, 2, 14, 18, 220),
    }),
    "ashlistener": (BONE, {
        "rush_bite": blow(10, 6, 16, 2.8, 100, 1.1, 3, 9, 40, 60, strike=5, lunge=1.0),
        "snap": blow(8, 5, 12, 2.6, 110, 0.9, 0, 2.7, 40, 20),
    }),
    "chainhaul": (IRON, {
        "hook_cast": cast(17, 8, 5, 15, 36, 130, signal=8, hold=4, chain="hook_smash", parry=True),
        "hook_smash": blow(14, 7, 24, 4.2, 70, 1.35, 0, 4.4, 34, 50, parry=False, ripple=4.0),
        "shoulder": blow(11, 6, 16, 3.2, 110, 0.9, 0, 3.2, 30, 40, push=1.4),
    }),
    "watchwheel": (WHEEL, {
        "gaze_lance": cast(20, 20, 4, 24, 46, 70, signal=10),
        "rim_charge": blow(16, 7, 22, 2.6, 360, 1.15, 3, 14, 30, 110, strike=9, lunge=1.4, push=1.1),
    }),
    "cinderwing": (WING, {
        "cinder_spit": cast(13, 16, 4, 18, 40, 70, signal=8),
        "dive": blow(14, 7, 18, 2.6, 120, 1.15, 3, 16, 40, 70, strike=8, lunge=1.3),
    }),
    "dawnhart": (STAG, {
        "antler_gore": blow(17, 8, 24, 5.2, 80, 1.35, 5, 18, 34, 110, strike=9, lunge=1.6, push=1.5, parry=False),
        "antler_sweep": blow(14, 7, 16, 6.0, 170, 1.0, 0, 6.2, 42, 34, push=1.0),
        "hoof_quake": blow(18, 8, 26, 5.0, 120, 1.3, 0, 9, 26, 120, parry=False, ripple=9.0),
        "petal_fall": cast(22, 26, 0, 26, 26, 220),
        "call_the_watch": cast(22, 24, 0, 30, 16, 520, phase=2),
    }),
    "stillwader": (CRANE, {
        "beak_lance": blow(13, 7, 16, 7.6, 40, 1.25, 0, 7.8, 42, 36, chain="wing_buffet"),
        "wing_buffet": blow(13, 7, 18, 6.0, 220, 0.9, 0, 6.2, 30, 60, push=1.8),
        "bell_toll": cast(22, 24, 0, 26, 26, 210),
        "mirror_step": blow(12, 7, 14, 5.0, 130, 1.1, 6, 18, 30, 110, strike=5, lunge=1.2),
        "still_water": cast(26, 34, 0, 26, 28, 360, signal=10, hold=30, phase=2),
    }),
    "stormwright": (SMITH, {
        "hammer_fall": blow(20, 8, 28, 7.0, 70, 1.45, 0, 7.2, 34, 70, parry=False, ripple=9.0, push=1.2),
        "hammer_sweep": blow(16, 7, 18, 6.8, 180, 1.05, 0, 7.0, 40, 36, push=1.3, chain="hammer_fall"),
        "bolt_cast": cast(16, 18, 6, 28, 32, 90, signal=8),
        "held_storm": cast(26, 32, 0, 30, 28, 320, signal=10, hold=24, phase=2),
        "rush_of_wings": blow(17, 8, 24, 5.2, 150, 1.2, 7, 22, 28, 140, strike=9, lunge=1.7, push=1.4, parry=False),
    }),
    "cairnback": (CAIRN, {
        "bone_bite": blow(13, 7, 16, 6.6, 90, 1.2, 0, 6.8, 42, 34, lunge=0.4),
        "tail_sweep": blow(16, 7, 20, 7.6, 300, 1.05, 0, 7.6, 30, 70, push=1.6, parry=False, ground=True),
        "bone_march": blow(20, 8, 26, 5.0, 100, 1.2, 4, 20, 26, 130, parry=False, ripple=8.0),
        "bone_charge": blow(18, 8, 26, 5.6, 110, 1.35, 8, 22, 28, 150, strike=11, lunge=1.6, push=1.7, parry=False),
        "bone_spit": cast(17, 20, 7, 28, 26, 120),
        "grave_rise": cast(24, 28, 0, 28, 26, 280, phase=2),
    }),
    "slagwarden": (FURNACE, {
        "ladle_pour": blow(21, 9, 30, 6.6, 60, 1.4, 0, 8, 34, 90, parry=False, ripple=7.0),
        "chain_sweep": blow(16, 7, 20, 7.4, 190, 1.0, 0, 7.6, 40, 40, push=1.2),
        "furnace_breath": cast(20, 26, 2, 20, 28, 140, hold=20),
        "flue_rain": cast(26, 34, 0, 30, 26, 340, signal=10, hold=26, phase=2),
        "drag_chain": cast(17, 8, 7, 22, 30, 140, signal=8, hold=4, chain="shoulder", parry=True),
        "shoulder": blow(13, 7, 20, 5.4, 120, 1.15, 0, 5.6, 26, 60, push=1.8),
    }),
    "gloamgullet": (GULLET, {
        "swallow": blow(17, 8, 26, 5.8, 80, 1.5, 0, 6.0, 38, 60, parry=False, lunge=0.6),
        "lure_light": cast(22, 26, 0, 26, 26, 230),
        "tongue_lash": cast(15, 8, 6, 20, 34, 120, signal=8, hold=4, chain="swallow", parry=True),
        "belly_slam": blow(20, 9, 30, 6.0, 360, 1.35, 0, 9, 28, 130, parry=False, ripple=12.0),
        "lights_out": cast(24, 30, 0, 30, 26, 420, signal=10, phase=2),
        "call_the_deep": cast(22, 24, 0, 30, 14, 560, phase=2),
    }),
    "veilkeeper": (KEEPER, {
        "chain_lash": blow(16, 7, 18, 10.5, 150, 1.0, 0, 10.8, 40, 34, push=0.9),
        "chain_snare": cast(18, 8, 8, 26, 30, 150, signal=8, hold=4, chain="bound_kick", parry=True),
        "bound_kick": blow(14, 7, 20, 7.0, 90, 1.15, 0, 7.0, 26, 60, push=2.0),
        "hour_falls": cast(22, 22, 0, 40, 34, 110, signal=9),
        "round_the_dial": cast(30, 60, 0, 40, 30, 420, signal=10, hold=60, phase=2),
        "judges_step": blow(20, 8, 26, 7.0, 130, 1.25, 8, 26, 32, 130, strike=9, lunge=1.6, push=1.4, parry=False, phase=3, ripple=9.0),
        "hour_cleave": blow(19, 8, 26, 9.0, 100, 1.4, 0, 9.2, 38, 50, parry=False, phase=3, ripple=10.0),
        "twelfth_hour": cast(44, 60, 0, 60, 60, 640, signal=12, hold=40, phase=4),
    }),
}
UPPER = ["plumb_warden", "vigil_lion", "watchwheel", "dawnhart", "stillwader", "stormwright", "veilkeeper"]
UNDER = ["ashlistener", "chainhaul", "cinderwing", "cairnback", "slagwarden", "gloamgullet"]
KEEPERS = ["dawnhart", "stillwader", "stormwright", "cairnback", "slagwarden", "gloamgullet", "veilkeeper"]


def attacks():
    for mob, (snd, moves) in ATTACKS.items():
        for name, d in moves.items():
            write(PZ / "enemy_attacks" / mob / f"{name}.json", {**d, "sounds": {k: f"minecraft:{v}" for k, v in zip(("windup", "signal", "strike", "impact"), snd)}})


# ---------------------------------------------------------------- circles, only on what is cast
def feet(r, **k): return {"at": "feet", "radius": r, **k}
def over(r, h, **k): return {"at": "overhead", "radius": r, "height": h, **k}
def hand(r, part="hand_r", along=1.0): return {"at": "weapon", "radius": r, "part": part, "along": along}


GLYPHS = {
    "watchwheel": ("sun", "FFFFFF", "FFD98A", {"gaze_lance": [{"at": "overhead", "radius": 1.0, "height": 0.6}]}),
    "dawnhart": ("sun", "FFFBEA", "F4C98A", {"petal_fall": [feet(4.2), over(2.4, 2.0)], "call_the_watch": [feet(5.0, wall=True, hold=20)]}),
    "stillwader": ("frost", "FFFFFF", "7FB0E8", {"bell_toll": [feet(4.6)], "still_water": [feet(6.0, wall=True, hold=40), over(2.6, 2.0, hold=40)]}),
    "stormwright": ("storm", "FFFFFF", "8FC4FF", {"bolt_cast": [hand(1.3)], "held_storm": [over(3.6, 2.2, count=2, dist=0.9, hold=30), feet(5.0, wall=True)]}),
    "cairnback": ("bones", "EDE3C8", "8A6A4A", {"grave_rise": [feet(5.0, wall=True, hold=20)]}),
    "slagwarden": ("pyre", "FFF2C8", "FF6A1E", {"flue_rain": [over(3.4, 2.0, hold=34), feet(4.6)]}),
    "gloamgullet": ("tide", "D8FFF0", "3FA088", {"lure_light": [feet(4.0)], "lights_out": [feet(6.4, wall=True, hold=20)], "call_the_deep": [feet(4.6)]}),
    "veilkeeper": ("vigil", "FFFFFF", "FFD27A", {"hour_falls": [over(2.6, 2.6)], "round_the_dial": [feet(9.0, wall=True, hold=60)],
                                                "twelfth_hour": [feet(12.0, wall=True, hold=40), over(5.0, 3.0, count=2, dist=1.4, hold=40), {"at": "back", "radius": 6.0, "hold": 40}]}),
}


# ---------------------------------------------------------------- what hurts them
AFFINITY = {
    "plumb_warden": ("construct", ["blunt", "storm"], ["slash", "sun"]), "vigil_lion": ("spirit", ["hex", "blight"], ["sun"]), "watchwheel": ("construct", ["blunt", "hex"], ["sun", "pierce"]),
    "dawnhart": ("spirit", ["blight", "hex"], ["sun"]), "stillwader": ("spirit", ["storm", "hex"], ["frost", "sun"]), "stormwright": ("construct", ["blunt", "frost"], ["storm", "slash"]),
    "veilkeeper": ("spirit", ["soul"], ["hex", "pierce"]),
    "ashlistener": ("infernal", ["frost", "sun"], ["hex"]), "chainhaul": ("infernal", ["frost", "pierce"], ["hex", "blunt"]), "cinderwing": ("infernal", ["frost", "storm"], ["hex"]),
    "cairnback": ("infernal", ["blunt", "sun"], ["pierce", "hex"]), "slagwarden": ("construct", ["frost", "storm"], ["sun", "slash"]), "gloamgullet": ("abyssal", ["sun", "storm"], ["frost", "hex"]),
}


# ---------------------------------------------------------------- tags
def ids(names): return [f"projectzero:{n}" for n in names]


def add_tag(path, names, new=False):
    f = DATA / path
    d = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {"replace": False, "values": []}
    if new:
        d["values"] = []
    d["values"] += [n for n in names if n not in d["values"]]
    write(f, d)


def tags():
    e = "projectzero/tags/entity_type/"
    add_tag(e + "upper_reach.json", ids(UPPER), True)
    add_tag(e + "under_reach.json", ids(UNDER), True)
    add_tag(e + "judges.json", ids(UPPER), True)
    add_tag(e + "bosses.json", ids(KEEPERS))
    add_tag(e + "cannot_be_raised.json", ids(KEEPERS + ["reach_folk"]))
    add_tag("minecraft/tags/entity_type/fall_damage_immune.json", ids(UPPER + UNDER + ["reach_folk"]))
    for kind, who in {"stone": ["plumb_warden", "veilkeeper", "stormwright"], "plate": ["slagwarden", "watchwheel"], "hide": ["vigil_lion", "chainhaul", "dawnhart", "cinderwing", "gloamgullet"],
                      "bone": ["ashlistener", "cairnback"], "soft": ["stillwader"]}.items():
        add_tag(e + f"sounds_like/{kind}.json", ids(who))
    stone = ids(["vigil_marble", "vigil_bricks", "vigil_tiles", "vigil_pillar", "vigil_stairs", "vigil_slab", "cloudstone", "gilded_cloudstone", "halo_lamp",
                 "cinder_rock", "cinder_bricks", "cinder_tiles", "cinder_pillar", "cinder_stairs", "cinder_slab", "ember_vein", "soot_lantern"])
    b = "minecraft/tags/block/"
    add_tag(b + "mineable/pickaxe.json", stone)
    add_tag(b + "mineable/shovel.json", ids(["cloudturf", "ashen_soil", "cloudbank"]))
    add_tag(b + "mineable/hoe.json", ids(["haloleaf"]))
    for where in ("block", "item"):
        add_tag(f"minecraft/tags/{where}/stairs.json", ids(["vigil_stairs", "cinder_stairs"]))
        add_tag(f"minecraft/tags/{where}/slabs.json", ids(["vigil_slab", "cinder_slab"]))
        add_tag(f"minecraft/tags/{where}/leaves.json", ids(["haloleaf"]))
    w = "projectzero/tags/item/weapon_class/"
    add_tag(w + "whip.json", ids(["seventh_hour"]))
    add_tag(w + "rapier.json", ids(["dawnmeasure"]))
    add_tag(w + "great_axe.json", ids(["grudgehook"]))
    for f in ("sword", "sharp_weapon", "durability", "weapon"):
        add_tag(f"minecraft/tags/item/enchantable/{f}.json", ids(["seventh_hour", "dawnmeasure", "grudgehook"]))
    add_tag("projectzero/tags/dimension_type/no_waypoint_stones.json", ids(["upper_reach", "under_reach", "reach_floors"]))


# ---------------------------------------------------------------- loot
def item(name, lo=1, hi=1, weight=None, looting=0):
    d = {"type": "minecraft:item", "name": name if ":" in name else f"projectzero:{name}"}
    if weight:
        d["weight"] = weight
    f = []
    if (lo, hi) != (1, 1):
        f.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if looting:
        f.append({"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": looting}})
    if f:
        d["functions"] = f
    return d


def pool(entries, rolls=1, chance=None):
    d = {"rolls": rolls if not isinstance(rolls, tuple) else {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": entries}
    if chance:
        d["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return d


def loot():
    t = PZ / "loot_table"
    for who, part, extra in ((UPPER, "vigil_feather", "keepers_halo"), (UNDER, "cinder_link", "keepers_ember")):
        for m in who:
            pools = [pool([item(part, 4, 7, looting=2)]), pool([item(extra)])] if m in KEEPERS else [pool([item(part, 0, 2, looting=1)])]
            write(t / "entities" / f"{m}.json", {"type": "minecraft:entity", "pools": pools})
    write(t / "entities/reach_folk.json", {"type": "minecraft:entity"})
    for realm, part, token, stone, extras in (
            ("upper_reach", "vigil_feather", "skyward_feather", "gilded_cloudstone", [item("minecraft:golden_apple", weight=5), item("minecraft:gold_ingot", 3, 8, 10), item("minecraft:glowstone_dust", 4, 10, 8)]),
            ("under_reach", "cinder_link", "downward_ember", "cinder_tiles", [item("ashwater_flask", 1, 3, 12), item("minecraft:netherite_scrap", 1, 2, 4), item("minecraft:blaze_powder", 3, 8, 8)])):
        write(t / "chests" / f"{realm}.json", {"type": "minecraft:chest", "pools": [
            pool([item(part, 1, 3, 12), item("mana_crystal_shard", 3, 8, 10), item("monster_crystal_a", 1, 3, 8), item("monster_crystal_s", weight=3), item(stone, 4, 12, 6), item("minecraft:diamond", 1, 3, 5), *extras], (4, 7)),
            pool([item(token)], chance=0.25)]})
    write(t / "chests/lost_luggage.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:leather_boots", weight=4), item("minecraft:paper", 1, 6, 8), item("minecraft:book", 1, 2, 6), item("minecraft:bread", 1, 4, 8), item("minecraft:white_wool", 1, 3, 6),
              item("minecraft:compass", weight=3), item("minecraft:clock", weight=3), item("minecraft:music_disc_wait", weight=1), item("minecraft:name_tag", weight=3), item("torn_ticket", weight=6)], (5, 8)),
        pool([item("ashwater_flask", 1, 2)])]})
    # blocks
    def block(name, entries): write(t / "blocks" / f"{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": entries, "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for b in ("vigil_marble vigil_bricks vigil_tiles vigil_pillar vigil_stairs cloudturf cloudstone gilded_cloudstone cloudbank halo_lamp "
              "cinder_rock cinder_bricks cinder_tiles cinder_pillar cinder_stairs ashen_soil ember_vein soot_lantern").split():
        block(b, [item(b)])
    for b in ("vigil_slab", "cinder_slab"):
        write(t / "blocks" / f"{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"projectzero:{b}", "functions": [
            {"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": f"projectzero:{b}", "properties": {"type": "double"}}]},
            {"function": "minecraft:explosion_decay"}]}]}]})
    silk = {"condition": "minecraft:any_of", "terms": [
        {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
        {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]}
    write(t / "blocks/haloleaf.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{**item("haloleaf"), "conditions": [silk]}]}]})
    for b in ("lightfall", "updraft"):
        write(t / "blocks" / f"{b}.json", {"type": "minecraft:block"})


# ---------------------------------------------------------------- the worlds
def worlds():
    for n, light, time in (("upper_reach", 0.25, 6000), ("under_reach", 0.16, 18000), ("reach_floors", 0.2, 6000)):
        write(PZ / "dimension_type" / f"{n}.json", {
            "ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": n != "under_reach", "has_ceiling": False, "ambient_light": light, "fixed_time": time,
            "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0, "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False, "has_raids": False,
            "logical_height": 384, "min_y": 0, "height": 384, "infiniburn": "#minecraft:infiniburn_overworld", "effects": f"projectzero:{n}"})
    floors = ["dawn_orchard", "bell_shallows", "storm_stair", "hall_of_hours", "ash_barrows", "chain_foundry", "drowned_dark", "black_hall"]
    source = {"upper_reach": {"type": "minecraft:fixed", "biome": "projectzero:upper_reach"}, "under_reach": {"type": "minecraft:fixed", "biome": "projectzero:under_reach"},
              "reach_floors": {"type": "minecraft:checkerboard", "scale": 6, "biomes": ids(floors)}}
    for n, land in (("upper_reach", "upper"), ("under_reach", "under"), ("reach_floors", "floors")):
        write(PZ / "dimension" / f"{n}.json", {"type": f"projectzero:{n}", "generator": {"type": "projectzero:reach", "land": land, "biome_source": source[n]}})
    up, down = (0xCFDDF0, 0x9FC0F0, 0x8FB8E8), (0x3A1A12, 0x2A1210, 0x5A2A1A)

    def biome(name, c, loop=None, mood="minecraft:ambient.cave", grass=0xE8E4C8, leaves=0xE6CF86):
        fx = {"fog_color": c[0], "sky_color": c[1], "water_color": c[2], "water_fog_color": c[1], "grass_color": grass, "foliage_color": leaves,
              "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": mood, "tick_delay": 3000}}
        if loop:
            fx["ambient_sound"] = loop
        write(PZ / "worldgen/biome" / f"{name}.json", {"carvers": {}, "downfall": 0.0, "effects": fx, "features": [], "has_precipitation": False, "spawn_costs": {}, "spawners": {}, "temperature": 0.8 if c is not down else 2.0})
    biome("upper_reach", up)
    biome("under_reach", down, "minecraft:ambient.basalt_deltas.loop", "minecraft:ambient.basalt_deltas.mood", 0x6A5A50, 0x6A4A3A)
    for f in floors[:2]:
        biome(f, up)
    biome("storm_stair", (0x7A8CA8, 0x5A6C8C, 0x6A8CB8), "minecraft:ambient.soul_sand_valley.loop")
    biome("hall_of_hours", (0x9AA4C0, 0x4A5478, 0x8FB8E8))
    biome("ash_barrows", (0x4A3A34, 0x3A2A26, 0x5A4A3A), "minecraft:ambient.soul_sand_valley.loop", "minecraft:ambient.basalt_deltas.mood")
    biome("chain_foundry", down, "minecraft:ambient.basalt_deltas.loop", "minecraft:ambient.basalt_deltas.mood")
    biome("drowned_dark", (0x0E1A1A, 0x081010, 0x123A38), "minecraft:ambient.warped_forest.loop", "minecraft:ambient.warped_forest.mood")
    biome("black_hall", (0x100C10, 0x0A080A, 0x201820), None, "minecraft:ambient.crimson_forest.mood")


# ---------------------------------------------------------------- the peoples and what they sell
def peoples():
    for fid, other, gifts in (("upper_reach_angels", "under_reach_devils", [("projectzero:vigil_feather", 10), ("minecraft:gold_ingot", 6), ("minecraft:glow_ink_sac", 6), ("projectzero:keepers_halo", 60)]),
                              ("under_reach_devils", "upper_reach_angels", [("projectzero:cinder_link", 10), ("minecraft:iron_ingot", 4), ("minecraft:powder_snow_bucket", 12), ("projectzero:keepers_ember", 60)])):
        write(PZ / "factions" / f"{fid}.json", {
            "id": fid, "display_name": f"faction.projectzero.{fid}", "description": f"faction.projectzero.{fid}.desc", "speaker_factions": [fid], "entity_types": [], "entity_tags": [],
            "rivals": {other: 0.5}, "gifts": [{"item": i, "standing": n} for i, n in gifts],
            "band_unlocks": {b: f"standing.projectzero.unlock.{fid}.{b}" for b in ("wary", "neutral", "friendly", "honored", "revered", "exalted")}})
    shops = {
        "upper_reach": ("upper_reach_angels", [("halo_lamp", 4, 260, 6, None), ("vigil_bricks", 32, 240, 6, None), ("cloudbank", 16, 220, 6, None), ("minecraft:golden_apple", 1, 380, 4, None),
                                               ("skyward_feather", 1, 2600, 2, "friendly"), ("minecraft:enchanted_golden_apple", 1, 9000, 1, "revered"), ("halcyar_circlet", 1, 26000, 1, "honored"), ("dawnmeasure", 1, 48000, 1, "exalted")]),
        "under_reach": ("under_reach_devils", [("ashwater_flask", 1, 140, 12, None), ("soot_lantern", 4, 220, 6, None), ("cinder_bricks", 32, 240, 6, None), ("minecraft:fire_charge", 8, 160, 6, None),
                                               ("downward_ember", 1, 2600, 2, "friendly"), ("minecraft:netherite_scrap", 1, 5200, 2, "revered"), ("cindral_shackle", 1, 26000, 1, "honored"), ("grudgehook", 1, 48000, 1, "exalted")]),
    }
    for realm, (fid, offers) in shops.items():
        out = []
        for name, count, price, stock, band in offers:
            o = {"item": name if ":" in name else f"projectzero:{name}", "count": count, "price": price, "stock_per_day": stock}
            if band:
                o["min_standing"] = {"faction": fid, "band": band}
            out.append(o)
        write(PZ / "reach_shop" / f"{realm}.json", {"offers": out})


# ---------------------------------------------------------------- recipes: the building stones, from what lies about
def recipes():
    r = PZ / "recipe"
    def shaped(name, pattern, key, count): write(r / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern, "key": {k: {"item": v if ":" in v else f"projectzero:{v}"} for k, v in key.items()},
                                                                        "result": {"id": f"projectzero:{name}", "count": count}})
    def cut(src, out, count=1): write(r / f"{out}_from_{src}_stonecutting.json", {"type": "minecraft:stonecutting", "ingredient": {"item": f"projectzero:{src}"}, "result": {"id": f"projectzero:{out}", "count": count}})
    for p, raw, gem in (("vigil", "vigil_marble", "minecraft:gold_nugget"), ("cinder", "cinder_rock", "minecraft:iron_nugget")):
        shaped(f"{p}_bricks", ["##", "##"], {"#": raw}, 4)
        shaped(f"{p}_tiles", ["#n", "n#"], {"#": raw, "n": gem}, 2)
        shaped(f"{p}_pillar", ["#", "#"], {"#": raw}, 2)
        shaped(f"{p}_stairs", ["#  ", "## ", "###"], {"#": f"{p}_bricks"}, 4)
        shaped(f"{p}_slab", ["###"], {"#": f"{p}_bricks"}, 6)
        for out, n in ((f"{p}_bricks", 1), (f"{p}_pillar", 1), (f"{p}_stairs", 1), (f"{p}_slab", 2)):
            cut(raw, out, n)
        cut(f"{p}_bricks", f"{p}_stairs")
        cut(f"{p}_bricks", f"{p}_slab", 2)
    write(r / "vigil_marble_from_cloudstone.json", {"type": "minecraft:smelting", "category": "blocks", "ingredient": {"item": "projectzero:cloudstone"}, "result": {"id": "projectzero:vigil_marble"}, "experience": 0.1, "cookingtime": 200})
    shaped("halo_lamp", ["ngn", "g#g", "ngn"], {"n": "minecraft:gold_nugget", "g": "minecraft:glowstone_dust", "#": "vigil_marble"}, 1)
    shaped("soot_lantern", ["iii", "i#i", "iii"], {"i": "minecraft:iron_nugget", "#": "ember_vein"}, 1)
    write(r / "ashwater_flask.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:glass_bottle"}, {"item": "projectzero:ashen_soil"}, {"item": "minecraft:snowball"}, {"item": "minecraft:snowball"}],
                                       "result": {"id": "projectzero:ashwater_flask", "count": 1}})


def main():
    attacks()
    for m, (style, core, edge, a) in GLYPHS.items():
        write(PZ / "enemy_glyphs" / f"{m}.json", {"style": style, "core": core, "edge": edge, "attacks": a})
    for m, (kind, weak, resist) in AFFINITY.items():
        write(PZ / "affinities" / f"{m}.json", {"kind": kind, "weak": weak, "resist": resist})
    tags()
    loot()
    worlds()
    peoples()
    recipes()


if __name__ == "__main__":
    main()
