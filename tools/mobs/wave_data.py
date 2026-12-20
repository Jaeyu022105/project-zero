"""Writes the mob wave's data files: attack JSONs for the hostiles and affinity files for every wave mob.

Run from the repo root:  python tools/mobs/wave_data.py
"""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "data", "projectzero")


def atk(windup, signal, strike, end, recover, reach, arc, damage, poise, kb, lunge, rmin, rmax, weight, cd,
        sounds, parryable=True):
    return {
        "type": "melee", "windup": windup, "signal": signal, "strike": strike, "end_pose": end,
        "recover": recover, "reach": reach, "arc": arc, "damage": damage, "poise_damage": poise,
        "knockback": kb, "parryable": parryable, "ground_only": False, "lunge": lunge,
        "min_range": rmin, "max_range": rmax, "weight": weight, "cooldown": cd, "min_phase": 1,
        "sounds": {k: "minecraft:" + v for k, v in sounds.items()},
    }


HURT = "entity.player.hurt"
ATTACKS = {
    "coffer_maw": {
        "lid_chomp": atk(10, 5, 3, 5, 18, 2.2, 90, 1.3, 12, 0.4, 0.5, 0, 3.0, 40, 30,
                         {"windup": "block.chest.open", "signal": "block.wood.hit", "strike": "block.chest.close", "impact": HURT}),
        "tongue_lash": atk(12, 6, 3, 4, 20, 4.0, 30, 0.9, 6, 0.1, 0.0, 2.0, 4.5, 25, 60,
                           {"windup": "entity.frog.tongue", "signal": "block.wood.hit", "strike": "entity.frog.tongue", "impact": HURT}),
    },
    "delve_eel": {
        "eel_bite": atk(8, 4, 3, 4, 14, 2.0, 70, 1.1, 8, 0.3, 0.6, 0, 3.0, 40, 30,
                        {"windup": "block.rooted_dirt.step", "signal": "entity.silverfish.ambient", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
        "burst_strike": atk(14, 6, 4, 5, 22, 2.4, 60, 1.6, 16, 0.6, 1.1, 2.0, 6.0, 25, 80,
                            {"windup": "block.rooted_dirt.break", "signal": "entity.silverfish.ambient", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
    },
    "hushfang": {
        "fang_bite": atk(8, 4, 3, 4, 14, 2.1, 70, 1.15, 9, 0.35, 0.6, 0, 3.0, 40, 30,
                         {"windup": "entity.wolf.growl", "signal": "entity.wolf.growl", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
        "screech_pounce": atk(14, 7, 4, 5, 22, 2.4, 70, 1.5, 14, 0.6, 1.2, 3.0, 7.0, 25, 70,
                              {"windup": "entity.warden.listening", "signal": "entity.phantom.swoop", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
    },
    "cinderling": {
        "ember_claw": atk(7, 4, 3, 4, 12, 1.9, 80, 1.0, 6, 0.3, 0.5, 0, 3.2, 40, 25,
                          {"windup": "entity.blaze.burn", "signal": "block.fire.ambient", "strike": "entity.player.attack.sweep", "impact": HURT}),
        "cinder_spit": atk(12, 6, 2, 4, 18, 1.0, 20, 0.0, 0, 0.0, 0.0, 3.0, 12.0, 30, 60,
                           {"windup": "entity.blaze.ambient", "signal": "block.fire.ambient", "strike": "entity.blaze.shoot", "impact": HURT},
                           parryable=False),
    },
    "rotspinner": {
        "venom_bite": atk(8, 4, 3, 4, 14, 2.0, 70, 1.1, 8, 0.3, 0.6, 0, 3.0, 40, 30,
                          {"windup": "entity.spider.ambient", "signal": "entity.spider.step", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
        "web_spit": atk(12, 6, 2, 4, 20, 1.0, 20, 0.0, 0, 0.0, 0.0, 3.0, 10.0, 25, 120,
                        {"windup": "entity.spider.ambient", "signal": "block.cobweb.place", "strike": "entity.llama.spit", "impact": HURT},
                        parryable=False),
    },
    "glyph_warden": {
        "rune_slam": atk(16, 7, 4, 6, 24, 2.6, 100, 1.6, 22, 0.8, 0.3, 0, 3.2, 40, 40,
                         {"windup": "block.respawn_anchor.charge", "signal": "block.enchantment_table.use", "strike": "entity.iron_golem.attack", "impact": HURT}),
        "glyph_sweep": atk(12, 6, 4, 5, 20, 3.0, 160, 1.2, 14, 0.6, 0.2, 0, 3.4, 30, 50,
                           {"windup": "block.stone.step", "signal": "block.enchantment_table.use", "strike": "entity.player.attack.sweep", "impact": HURT}),
    },
    "riftleech": {
        "leech_latch": atk(9, 5, 3, 4, 16, 1.8, 60, 0.9, 6, 0.1, 0.7, 0, 3.0, 40, 30,
                           {"windup": "entity.slime.squish_small", "signal": "block.honey_block.slide", "strike": "entity.honey_bottle.drink", "impact": HURT}),
    },
    "cliffcaller_harpy": {
        "wing_slash": atk(8, 4, 3, 4, 14, 2.2, 110, 1.0, 8, 0.4, 0.4, 0, 3.0, 40, 30,
                          {"windup": "entity.phantom.flap", "signal": "entity.parrot.ambient", "strike": "entity.player.attack.sweep", "impact": HURT}),
        "talon_dive": atk(14, 8, 4, 5, 24, 2.4, 70, 1.5, 16, 0.6, 0.0, 3.0, 9.0, 25, 70,
                          {"windup": "entity.parrot.imitate.phantom", "signal": "entity.phantom.swoop", "strike": "entity.phantom.bite", "impact": HURT}),
    },
    "duskprowler": {
        "raking_claws": atk(7, 4, 3, 4, 12, 2.1, 100, 1.05, 8, 0.35, 0.5, 0, 3.0, 40, 25,
                            {"windup": "entity.cat.hiss", "signal": "entity.ocelot.ambient", "strike": "entity.player.attack.sweep", "impact": HURT}),
        "prowler_pounce": atk(12, 6, 4, 5, 20, 2.4, 70, 1.5, 14, 0.6, 0.0, 3.0, 7.5, 30, 60,
                              {"windup": "entity.cat.hiss", "signal": "entity.cat.hiss", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
    },
    "brine_scuttler": {
        "pincer_snap": atk(9, 4, 3, 4, 14, 2.0, 70, 1.1, 10, 0.4, 0.4, 0, 3.0, 40, 30,
                           {"windup": "entity.turtle.shamble", "signal": "block.wood.hit", "strike": "entity.turtle.egg_crack", "impact": HURT}),
        "shell_charge": atk(14, 6, 5, 5, 22, 2.2, 60, 1.3, 18, 0.9, 1.0, 2.5, 6.0, 25, 70,
                            {"windup": "entity.turtle.shamble", "signal": "entity.turtle.ambient_land", "strike": "entity.iron_golem.attack", "impact": HURT}),
    },
    "vent_skink": {
        "skink_bite": atk(7, 4, 3, 4, 12, 1.9, 70, 1.0, 7, 0.3, 0.5, 0, 3.2, 40, 25,
                          {"windup": "entity.frog.ambient", "signal": "block.lava.pop", "strike": "entity.evoker_fangs.attack", "impact": HURT}),
        "magma_spit": atk(12, 6, 2, 4, 18, 1.0, 20, 0.0, 0, 0.0, 0.0, 3.0, 12.0, 35, 50,
                          {"windup": "block.lava.ambient", "signal": "block.lava.pop", "strike": "entity.blaze.shoot", "impact": HURT},
                          parryable=False),
    },
}

AFFINITIES = {
    # summons
    "inkling": ("spirit", ["sun"], ["hex"]),
    "spirit_hound": ("spirit", ["frost"], ["soul"]),
    "bramble_golem": ("plant", ["blight"], ["physical", "blunt"]),
    "lantern_choir": ("undead", ["sun"], ["soul"]),
    "glass_kestrel": ("beast", ["blunt"], ["arcane"]),
    "mendmoth_swarm": ("beast", ["storm"], ["blight"]),
    "echo_knight": ("undead", ["sun"], ["slash", "pierce"]),
    # lifestyle
    "furrowback": ("beast", [], []), "downhen": ("beast", [], []), "burrwool": ("beast", ["sun"], ["frost"]),
    "hearthkit": ("beast", [], []), "postwing": ("beast", ["storm"], []), "granary_nibbler": ("beast", ["frost"], []),
    "packstrider": ("beast", [], ["blunt"]),
    # nature
    "bracken_doe": ("beast", [], []), "shardhare": ("beast", ["blunt"], ["arcane"]),
    "glowshell_snail": ("beast", ["blunt"], ["pierce", "slash"]), "stiltwader": ("beast", ["storm"], []),
    "steam_toad": ("aqua", ["frost"], ["sun"]), "shoot_badger": ("beast", [], ["physical"]),
    "glimmerfin": ("aqua", ["storm"], []), "petal_wisp": ("spirit", ["blight"], ["arcane"]),
    "driftmote": ("spirit", ["storm"], []),
    # dungeon
    "coffer_maw": ("construct", ["sun", "blunt"], ["pierce"]), "delve_eel": ("abyssal", ["frost"], ["blunt"]),
    "hushfang": ("beast", ["storm", "sun"], ["soul"]), "cinderling": ("spirit", ["frost"], ["sun"]),
    "rotspinner": ("beast", ["sun"], ["blight"]), "glyph_warden": ("construct", ["blunt", "storm"], ["slash", "arcane"]),
    "riftleech": ("abyssal", ["sun"], ["arcane", "hex"]),
    # overworld
    "cliffcaller_harpy": ("beast", ["storm", "pierce"], []), "duskprowler": ("beast", ["sun"], ["hex"]),
    "brine_scuttler": ("aqua", ["blunt", "storm"], ["slash", "pierce"]), "vent_skink": ("draconic", ["frost"], ["sun"]),
}


ASSETS = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets")

NAMES = {
    "inkling": "Inkling", "spirit_hound": "Spirit Hound", "bramble_golem": "Bramble Golem",
    "lantern_choir": "Lantern Choir", "glass_kestrel": "Glass Kestrel", "mendmoth_swarm": "Mendmoth Swarm",
    "echo_knight": "Echo Knight", "furrowback": "Furrowback", "downhen": "Downhen", "burrwool": "Burrwool",
    "hearthkit": "Hearthkit", "postwing": "Postwing", "granary_nibbler": "Granary Nibbler",
    "packstrider": "Packstrider", "bracken_doe": "Bracken Doe", "shardhare": "Shardhare",
    "glowshell_snail": "Glowshell Snail", "stiltwader": "Stiltwader", "steam_toad": "Steam Toad",
    "shoot_badger": "Shoot Badger", "glimmerfin": "Glimmerfin", "petal_wisp": "Petal Wisp", "driftmote": "Driftmote",
    "coffer_maw": "Coffer Maw", "delve_eel": "Delve Eel", "hushfang": "Hushfang", "cinderling": "Cinderling",
    "rotspinner": "Rotspinner", "glyph_warden": "Glyph Warden", "riftleech": "Riftleech",
    "cliffcaller_harpy": "Cliffcaller Harpy", "duskprowler": "Duskprowler", "brine_scuttler": "Brine Scuttler",
    "vent_skink": "Vent Skink",
}
SUMMONS = {"inkling": (40, 30, 70), "spirit_hound": (80, 200, 230), "bramble_golem": (70, 110, 220),
           "lantern_choir": (70, 110, 220), "glass_kestrel": (80, 200, 230), "mendmoth_swarm": (80, 200, 230),
           "echo_knight": (130, 40, 180)}

# loot: (item, min, max, chance)
LOOT = {
    "furrowback": [("leather", 1, 3, 1), ("beef", 2, 4, 1)], "downhen": [("feather", 1, 3, 1), ("chicken", 1, 1, 1)],
    "burrwool": [("white_wool", 1, 1, 1), ("mutton", 1, 2, 1)], "hearthkit": [("string", 0, 1, 1)],
    "postwing": [("feather", 1, 2, 1)], "granary_nibbler": [("wheat_seeds", 1, 3, 1)],
    "packstrider": [("leather", 1, 3, 1)], "bracken_doe": [("leather", 1, 2, 1), ("fern", 0, 2, 1)],
    "shardhare": [("rabbit_hide", 0, 1, 1), ("amethyst_shard", 1, 2, 1)], "glowshell_snail": [("glow_ink_sac", 0, 1, 1), ("slime_ball", 0, 1, 0.5)],
    "stiltwader": [("feather", 1, 3, 1)], "steam_toad": [("slime_ball", 0, 1, 1)],
    "shoot_badger": [("leather", 0, 1, 1), ("moss_block", 0, 1, 0.5)], "glimmerfin": [("glowstone_dust", 0, 1, 1), ("cod", 1, 1, 0.5)],
    "petal_wisp": [("pink_petals", 1, 2, 1)], "driftmote": [("glowstone_dust", 0, 1, 0.5)],
    "coffer_maw": [("gold_nugget", 3, 9, 1), ("oak_planks", 1, 3, 1), ("emerald", 0, 1, 0.3)],
    "delve_eel": [("cod", 0, 1, 1), ("flint", 0, 2, 1)], "hushfang": [("bone", 1, 2, 1), ("echo_shard", 0, 1, 0.08)],
    "cinderling": [("blaze_powder", 0, 1, 1), ("coal", 0, 2, 1)], "rotspinner": [("string", 1, 3, 1), ("spider_eye", 0, 1, 1)],
    "glyph_warden": [("lapis_lazuli", 2, 5, 1), ("cobblestone", 1, 3, 1)], "riftleech": [("amethyst_shard", 0, 2, 1), ("ender_pearl", 0, 1, 0.1)],
    "cliffcaller_harpy": [("feather", 1, 3, 1), ("phantom_membrane", 0, 1, 0.3)], "duskprowler": [("leather", 0, 2, 1), ("ink_sac", 0, 1, 1)],
    "brine_scuttler": [("turtle_scute", 0, 1, 0.25), ("cod", 0, 2, 1), ("nautilus_shell", 0, 1, 0.04)],
    "vent_skink": [("magma_cream", 0, 1, 1), ("blaze_powder", 0, 1, 0.3)],
}

V = "minecraft:"
P = "projectzero:"
FORESTS = [V + b for b in ("forest", "birch_forest", "old_growth_birch_forest", "dark_forest", "flower_forest", "taiga",
                           "old_growth_pine_taiga", "old_growth_spruce_taiga")] + [P + "elderwood", P + "capwood", P + "cloud_forest"]
PLAINS = [V + b for b in ("plains", "sunflower_plains", "meadow", "savanna")] + [P + "baobab_savanna", P + "bloodmoon_steppe"]
MOUNTAINS = [V + b for b in ("windswept_hills", "windswept_gravelly_hills", "jagged_peaks", "stony_peaks", "grove", "meadow")] + [
    P + "shattered_plateau", P + "sky_pillars", P + "tsingy"]
WETLANDS = [V + b for b in ("swamp", "mangrove_swamp", "river")] + [P + "sunken_marsh"]
HOT = [V + b for b in ("desert", "badlands", "eroded_badlands", "wooded_badlands")] + [P + "geyser_basin", P + "salt_flats"]
BEACHES = [V + b for b in ("beach", "stony_shore")] + [P + "karst_bay"]
WATER = [V + b for b in ("river", "warm_ocean", "lukewarm_ocean", "ocean")]
FLOWERS = [V + b for b in ("flower_forest", "meadow", "cherry_grove", "sunflower_plains")] + [P + "spirit_bamboo"]
ANYLAND = sorted(set(FORESTS + PLAINS + MOUNTAINS + WETLANDS))

SPAWNS = {
    "wave_forest_spawns": (FORESTS, [("bracken_doe", 8, 2, 4), ("shoot_badger", 5, 1, 2), ("petal_wisp", 2, 1, 1)]),
    "wave_plains_spawns": (PLAINS, [("shoot_badger", 4, 1, 2), ("burrwool", 4, 2, 3), ("downhen", 3, 2, 4)]),
    "wave_mountain_spawns": (MOUNTAINS, [("shardhare", 6, 1, 3), ("cliffcaller_harpy", 4, 1, 2)]),
    "wave_wetland_spawns": (WETLANDS, [("stiltwader", 7, 2, 5), ("glowshell_snail", 5, 1, 2), ("steam_toad", 5, 1, 3)]),
    "wave_hot_spawns": (HOT, [("vent_skink", 6, 1, 2), ("steam_toad", 3, 1, 2)]),
    "wave_beach_spawns": (BEACHES, [("brine_scuttler", 8, 1, 3)]),
    "wave_water_spawns": (sorted(set(WATER)), [("glimmerfin", 10, 3, 7)]),
    "wave_flower_spawns": (FLOWERS, [("petal_wisp", 6, 1, 2), ("driftmote", 6, 2, 4)]),
    "wave_night_spawns": (ANYLAND, [("duskprowler", 4, 1, 1)]),
    "wave_ambient_spawns": ([P + "mana_wastes", P + "crystal_tundra", P + "skyfall_isles"], [("driftmote", 10, 2, 5)]),
}


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="\n", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def loot_table(entries):
    pools = []
    for item, lo, hi, chance in entries:
        funcs = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
                 {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                  "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": V + item, "functions": funcs}]}
        if chance < 1:
            pool["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
        pools.append(pool)
    return {"type": "minecraft:entity", "pools": pools}


def item_textures():
    from PIL import Image
    tex = os.path.join(ASSETS, "projectzero", "textures", "item", "wave")
    os.makedirs(tex, exist_ok=True)
    for sid, seal in SUMMONS.items():
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        px = im.load()
        for y in range(3, 13):
            for x in range(3, 13):
                shade = 226 - (x + y) % 3 * 6
                px[x, y] = (shade, shade - 18, shade - 52, 255)
        for x in range(2, 14):
            px[x, 2] = px[x, 13] = (150, 110, 70, 255)
        for y in (6, 8):
            for x in range(5, 11):
                px[x, y] = (120, 100, 80, 255)
        for y in range(9, 13):
            for x in range(9, 13):
                if (x - 10.5) ** 2 + (y - 10.5) ** 2 <= 3.2:
                    px[x, y] = seal + (255,)
        im.save(os.path.join(tex, sid + "_contract.png"))
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d <= 6.8:
                px[x, y] = (30, 60, 120, 255) if d > 5.6 else (60, 140, 230, 255) if d > 4.5 else (18, 30, 60, 255)
            if d <= 2.2 or (abs(x - 7.5) < 0.6 and d < 5) or (abs(y - 7.5) < 0.6 and d < 5):
                px[x, y] = (150, 230, 255, 255)
    im.save(os.path.join(tex, "summoner_sigil.png"))


def assets():
    lang = {"itemGroup.projectzero.wave": "Project Zero: Creatures and Summons",
            "item.projectzero.summoner_sigil": "Summoner's Sigil"}
    models = os.path.join(ASSETS, "projectzero", "models", "item")
    for mob, name in NAMES.items():
        lang["entity.projectzero." + mob] = name
        lang["item.projectzero." + mob + "_spawn_egg"] = name + " Spawn Egg"
        write_json(os.path.join(models, mob + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    for sid in SUMMONS:
        lang["item.projectzero." + sid + "_contract"] = "Summon Contract: " + NAMES[sid]
        write_json(os.path.join(models, sid + "_contract.json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": P + "item/wave/" + sid + "_contract"}})
    write_json(os.path.join(models, "summoner_sigil.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": P + "item/wave/summoner_sigil"}})
    write_json(os.path.join(ASSETS, "projectzero_wave", "lang", "en_us.json"), lang)
    item_textures()


def main():
    assets()
    for mob, entries in LOOT.items():
        write_json(os.path.join(ROOT, "loot_table", "entities", mob + ".json"), loot_table(entries))
    for name, (biomes, spawners) in SPAWNS.items():
        write_json(os.path.join(ROOT, "forge", "biome_modifier", name + ".json"), {
            "type": "forge:add_spawns", "biomes": biomes,
            "spawners": [{"type": P + m, "weight": w, "minCount": a, "maxCount": b} for m, w, a, b in spawners]})
    for mob, attacks in ATTACKS.items():
        d = os.path.join(ROOT, "enemy_attacks", mob)
        os.makedirs(d, exist_ok=True)
        for name, data in attacks.items():
            with open(os.path.join(d, name + ".json"), "w", newline="\n") as f:
                json.dump(data, f, indent=2)
                f.write("\n")
    d = os.path.join(ROOT, "affinities")
    for mob, (kind, weak, resist) in AFFINITIES.items():
        path = os.path.join(d, mob + ".json")
        with open(path, "w", newline="\n") as f:
            json.dump({"kind": kind, "weak": weak, "resist": resist}, f, indent=2)
            f.write("\n")
    print("attacks:", sum(len(a) for a in ATTACKS.values()), "affinities:", len(AFFINITIES))


if __name__ == "__main__":
    main()
