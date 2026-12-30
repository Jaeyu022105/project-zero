"""Data files of the biome lords (DESIGN-DOCUMENT §22j): attacks, affinities, tags, names, egg models. Run from the repo root."""
from __future__ import annotations

import json
from pathlib import Path

R = Path("src/main/resources")
D, A = R / "data/projectzero", R / "assets/projectzero"
P = "projectzero:"


def dump(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


BEAST = ("minecraft:entity.ravager.step", "minecraft:entity.ravager.attack", "minecraft:entity.player.attack.sweep")
HOOF = ("minecraft:entity.horse.breathe", "minecraft:entity.horse.angry", "minecraft:entity.player.attack.sweep")
FOX = ("minecraft:entity.fox.sniff", "minecraft:entity.fox.aggro", "minecraft:entity.player.attack.sweep")
STONE = ("minecraft:block.pointed_dripstone.land", "minecraft:entity.ravager.attack", "minecraft:entity.player.attack.sweep")
BIRD = ("minecraft:entity.phantom.flap", "minecraft:entity.phantom.swoop", "minecraft:entity.phantom.bite")
ICE = ("minecraft:block.powder_snow.step", "minecraft:entity.player.hurt_freeze", "minecraft:entity.player.attack.sweep")
WYRM = ("minecraft:entity.ender_dragon.flap", "minecraft:entity.ender_dragon.ambient", "minecraft:entity.phantom.bite")
HEAVY = "minecraft:item.mace.smash_ground_heavy"


def blow(snd, windup, reach, arc, damage, poise, cooldown, weight, *, signal=8, strike=3, end=9, recover=22, push=1.0, parry=True,
         lunge=0.0, lo=0.0, hi=None, phase=1, chain=None, ripple=None, hit=None, ground=False):
    out = {"type": "melee", "windup": windup, "signal": signal, "strike": strike, "end_pose": end, "recover": recover, "reach": reach, "arc": arc,
           "damage": damage, "poise_damage": poise, "knockback": push, "parryable": parry, "ground_only": ground, "lunge": lunge, "min_range": lo,
           "max_range": hi if hi is not None else round(reach + 0.3, 1), "weight": weight, "cooldown": cooldown, "min_phase": phase}
    if ripple:
        out["ripple"] = ripple
    if chain:
        out["chain"] = chain
    out["sounds"] = {"windup": snd[0], "signal": snd[1], "strike": hit or snd[2], "impact": "minecraft:entity.player.attack.strong"}
    return out


def far(snd, windup, cooldown, weight, lo, hi, *, strike=3, end=10, recover=24, phase=1, signal=9, hit=None, parry=False):
    """The blow itself is code: marks, leaps, shots."""
    return blow(snd, windup, 1.5, 40, 0.0, 0, cooldown, weight, signal=signal, strike=strike, end=end, recover=recover, push=0.0, parry=parry, lo=lo, hi=hi, phase=phase, hit=hit)


ATTACKS = {
    "dawnantler": {
        "gore": blow(HOOF, 16, 5.2, 80, 1.0, 20, 36, 34, lunge=0.5, chain="antler_sweep"),
        "antler_sweep": blow(HOOF, 14, 5.6, 170, 0.95, 20, 50, 26, push=1.5),
        "antler_charge": blow(HOOF, 24, 4.2, 100, 1.4, 34, 150, 30, strike=16, end=10, recover=30, push=2.0, parry=False, lunge=2.1, lo=8, hi=24),
        "root_stamp": far(HOOF, 20, 130, 30, 3, 26, hit=HEAVY),
        "waking_call": far(HOOF, 24, 420, 24, 0, 30, hit="minecraft:item.goat_horn.sound.6"),
        "ring_of_roots": far(HOOF, 24, 240, 28, 0, 16, phase=2, hit=HEAVY),
        "dawn_lances": far(HOOF, 24, 220, 30, 4, 28, phase=2, hit="minecraft:block.beacon.power_select"),
    },
    "goldhide": {
        "paw_right": blow(BEAST, 13, 4.8, 110, 0.9, 18, 30, 36, lunge=0.5, chain="paw_left"),
        "paw_left": blow(BEAST, 10, 4.8, 110, 0.9, 18, 40, 20, lunge=0.4),
        "maul": blow(BEAST, 15, 4.4, 70, 1.25, 26, 60, 26, lunge=0.7, push=0.6),
        "pounce": far(BEAST, 18, 110, 34, 7, 22, strike=17, end=8, recover=22, hit="minecraft:entity.ravager.roar"),
        "mane_roar": far(BEAST, 22, 190, 26, 0, 10, hit="minecraft:entity.ravager.roar"),
        "rolling_maul": far(BEAST, 20, 200, 32, 5, 18, strike=26, end=6, recover=30, phase=2),
    },
    "needlequeen": {
        "snap": blow(STONE, 14, 4.8, 70, 1.0, 18, 34, 30, lunge=0.6),
        "claw_rake": blow(STONE, 13, 4.8, 120, 0.9, 18, 36, 30, lunge=0.4),
        "tail_smash": far(STONE, 20, 90, 28, 3, 9, hit=HEAVY),
        "tail_whirl": blow(STONE, 18, 6.6, 360, 1.0, 24, 110, 22, parry=False, push=1.6, recover=26),
        "spine_volley": far(STONE, 17, 80, 32, 7, 30, parry=True, hit="minecraft:item.trident.throw"),
        "wall_run": far(STONE, 14, 260, 40, 4, 28, strike=16, end=60, recover=22),
        "spine_rain": far(STONE, 24, 220, 30, 0, 28, phase=2, hit="minecraft:item.trident.throw"),
    },
    "ninelamp": {
        "bite": blow(FOX, 13, 4.8, 70, 1.0, 16, 30, 28, lunge=0.7, hit="minecraft:entity.fox.bite"),
        "paw_flurry": blow(FOX, 11, 5.0, 130, 0.85, 16, 34, 32, lunge=0.6, chain="bite"),
        "lantern_volley": far(FOX, 18, 90, 34, 6, 30, parry=True, hit="minecraft:item.firecharge.use"),
        "fox_lanes": far(FOX, 22, 180, 32, 0, 30, hit="minecraft:entity.fox.screech"),
        "ghost_step": far(FOX, 13, 130, 30, 6, 22, strike=9, end=4, recover=10, hit="minecraft:entity.fox.teleport"),
        "ninefold_fire": far(FOX, 26, 300, 34, 0, 20, phase=2, end=30, hit="minecraft:item.firecharge.use"),
    },
    "stormroc": {
        "beak": blow(BIRD, 15, 5.8, 60, 1.15, 22, 36, 34, lunge=0.4),
        "talon_stamp": far(BIRD, 18, 70, 28, 0, 6, hit=HEAVY),
        "wing_gust": far(BIRD, 20, 150, 32, 0, 16, end=12, hit="minecraft:entity.ender_dragon.flap"),
        "feather_storm": far(BIRD, 18, 100, 30, 7, 32, parry=True, hit="minecraft:entity.breeze.shoot"),
        "thunder_dive": far(BIRD, 20, 420, 46, 0, 40, end=4, recover=6, hit="minecraft:entity.ender_dragon.flap"),
        "storm_call": far(BIRD, 24, 260, 30, 0, 34, phase=2, hit="minecraft:item.trident.thunder"),
    },
    "rime_jarl": {
        "club_slam": blow(ICE, 26, 9.4, 80, 1.5, 40, 80, 34, signal=9, recover=32, push=1.4, parry=False, ripple=11.0, hit=HEAVY),
        "club_sweep": blow(ICE, 22, 9.0, 190, 1.1, 30, 60, 34, push=1.8, chain="club_slam", recover=26),
        "stamp": blow(ICE, 18, 6.0, 360, 0.9, 24, 70, 22, parry=False, ripple=8.0, hit=HEAVY, hi=5.0, ground=True),
        "frozen_ground": far(ICE, 24, 170, 30, 0, 28, hit=HEAVY),
        "ice_throw": far(ICE, 22, 110, 32, 10, 36, parry=True, hit="minecraft:block.glass.break"),
        "hall_call": far(ICE, 26, 460, 24, 0, 36, hit="minecraft:item.goat_horn.sound.2"),
        "whiteout": far(ICE, 30, 360, 34, 0, 26, phase=2, end=20, hit="minecraft:entity.warden.sonic_boom"),
    },
    "vyre": {
        "venom_bite": blow(WYRM, 16, 7.4, 60, 1.15, 24, 40, 34, lunge=0.5),
        "wing_slam": far(WYRM, 20, 80, 28, 0, 9, hit=HEAVY),
        "tail_sting": blow(WYRM, 18, 8.4, 50, 1.2, 26, 70, 28, parry=True, push=0.6, lo=3.0),
        "tail_whirl": blow(WYRM, 20, 8.0, 360, 1.0, 26, 120, 22, parry=False, push=1.8, recover=28),
        "venom_breath": far(WYRM, 22, 140, 32, 5, 30, end=14, hit="minecraft:entity.ender_dragon.shoot"),
        "wing_gust": far(WYRM, 20, 200, 22, 0, 15, end=12, hit="minecraft:entity.ender_dragon.flap"),
        "sky_hunt": far(WYRM, 20, 440, 46, 0, 42, end=4, recover=6, hit="minecraft:entity.ender_dragon.flap"),
        "brood_call": far(WYRM, 24, 520, 26, 0, 40, phase=2, hit="minecraft:entity.ender_dragon.growl"),
    },
}

# kind, weak, resist, immune, what a hit on it sounds like
AFFINITY = {
    "dawnantler": ("beast", ["hex"], ["sun"], [], "hide"),
    "goldhide": ("beast", ["blunt", "hex"], ["slash", "pierce"], [], "hide"),
    "needlequeen": ("beast", ["blunt"], ["pierce"], [], "stone"),
    "ninelamp": ("spirit", ["soul", "hex"], ["physical"], [], "soft"),
    "stormroc": ("beast", ["frost"], [], ["storm"], "soft"),
    "rime_jarl": ("humanoid", ["sun", "blunt"], [], ["frost"], "crystal"),
    "vyre": ("draconic", ["frost"], ["blight", "pierce"], [], "scale"),
}

NAMES = {"dawnantler": "Dawnantler", "goldhide": "Goldhide", "needlequeen": "The Needlequeen", "ninelamp": "Ninelamp", "stormroc": "Stormroc",
         "rime_jarl": "The Rime Jarl", "vyre": "Vyre, the Venom Mother"}
NOTES = {
    "dawnantler": "Lord of the Elderwood. Its stamp sends roots up under your feet, so keep moving; its charge cannot be parried. Hex bites deep, Sun hardly at all.",
    "goldhide": "Lord of the Baobab Savanna. Its hide turns edges and points. Bring a mace or a curse, and raise your shield when it draws breath to roar.",
    "needlequeen": "Lord of the Tsingy. When it runs up a wall, count its three volleys and leave the place where you stand. Blunt weapons crack its stone.",
    "ninelamp": "Lord of the Spirit Bamboo Sea. Each lantern on its tails makes its fire longer. Soul puts one out at a blow, steel has to work at the tails. With all nine dark it lies open.",
    "stormroc": "Lord of the Skyfall Isles. Crouch when it lifts its wings, or the wind takes you over the edge. Break its poise in the air and it falls.",
    "rime_jarl": "Lord of the Ice Cathedral, eleven blocks tall. No guard stops his club. The rows of frost leave gaps; stand in them. Fire and heavy weapons.",
    "vyre": "Lord of the Shattered Sky Plateau. Her sting and breath poison. In the second half her claws close on whoever stays under her dive.",
}
PHASE = {
    "dawnantler": "Dawn catches fire in the antlers. The forest leans in to listen.",
    "goldhide": "Goldhide lowers its head. The mane stands up like a blaze.",
    "needlequeen": "The Needlequeen shakes her tail, and every wall of the canyon answers.",
    "ninelamp": "Ninelamp opens a third eye. All the lanterns burn white.",
    "stormroc": "The sky has gone dark, and it is not night. The Stormroc has called its weather.",
    "rime_jarl": "Something blue beats behind the ribs of the Jarl. The hall grows colder.",
    "vyre": "Vyre screams. Far off, something small answers, and then another.",
}
ITEMS = {
    "dawn_tine": ("Dawn Tine", None), "golden_hide": ("Golden Hide", None), "stone_needle": ("Stone Needle", None), "foxfire_wick": ("Foxfire Wick", None),
    "storm_pinion": ("Storm Pinion", None), "jarls_ice_heart": ("Jarl's Ice Heart", None), "vyre_venom_sac": ("Vyre's Venom Sac", None),
    "dawnwood_charm": ("Dawnwood Charm", "Your blows are 8% stronger by daylight."),
    "goldhide_cloak": ("Goldhide Cloak", "Edges and points hurt you 15% less."),
    "spine_ring": ("Spine Ring", "Whoever strikes you up close takes 15% of the blow back."),
    "tenth_lantern": ("Tenth Lantern", "You see in the dark."),
    "roc_plume": ("Roc Plume", "Crouch while you fall and you glide down."),
    "jarls_torc": ("Jarl's Torc", "You never freeze, and frost hurts you 30% less."),
    "broodmothers_fang": ("Broodmother's Fang", "Poison cannot hold you, and one blow in seven poisons."),
}
TROPHIES = [n for n, (_, power) in ITEMS.items() if power]


def tag(rel: str, ids) -> None:
    path = D / "tags" / rel
    data = json.loads(path.read_text(encoding="utf-8"))
    for i in ids:
        if P + i not in data["values"]:
            data["values"].append(P + i)
    dump(path, data)


def main() -> None:
    lang_path = A / "lang/en_us.json"
    lang = json.loads(lang_path.read_text(encoding="utf-8"))
    for lord, attacks in ATTACKS.items():
        for name, data in attacks.items():
            dump(D / f"enemy_attacks/{lord}/{name}.json", data)
        kind, weak, resist, immune, sound = AFFINITY[lord]
        dump(D / f"affinities/{lord}.json", {"kind": kind, "weak": weak, "resist": resist, "immune": immune})
        tag(f"entity_type/sounds_like/{sound}.json", [lord])
        lang[f"entity.projectzero.{lord}"] = NAMES[lord]
        lang[f"item.projectzero.{lord}_spawn_egg"] = NAMES[lord].split(",")[0].removeprefix("The ") + " Spawn Egg"
        lang[f"notes.projectzero.{lord}"] = NOTES[lord]
        lang[f"message.projectzero.{lord}.phase_two"] = PHASE[lord]
        short = NAMES[lord].split(",")[0].replace("The ", "the ")
        lang[f"tooltip.projectzero.source.{lord}"] = f"Taken from {short}, beaten in its lair"
        dump(A / f"models/item/{lord}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    lang["message.projectzero.lords.trophy"] = "The strength of a lord passes to you: %s."
    for item, (label, power) in ITEMS.items():
        lang[f"item.projectzero.{item}"] = label
        model = A / f"models/item/{item}.json"
        if not model.exists():                       # tools/textures/items_3d.py then adds the 3D shape
            dump(model, {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/{item}"}})
        if power:
            lang[f"item.projectzero.{item}.power"] = power
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    tag("entity_type/bosses.json", ATTACKS)
    tag("entity_type/cannot_be_raised.json", ATTACKS)
    tag("item/unstealable.json", TROPHIES)


if __name__ == "__main__":
    main()
