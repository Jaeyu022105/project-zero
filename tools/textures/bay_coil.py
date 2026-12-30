"""The Coil Beneath the Bay (DESIGN-DOCUMENT §22e): keystone and rubble blocks, drop icon, attacks, texts, tags and worldgen files.

Usage from the repo root:  python tools/textures/bay_coil.py      (then tools/textures/items_3d.py for the 3D drop)
The model and its skin are tools/mobs/long_beasts.py. Shares its helpers with den_blocks.py; re-running changes nothing else.
"""
import json
import math

from den_blocks import A, D, P, add_tag, atk, canvas, dump, field, put, ramp, save
from den_blocks_2 import held, spun
from den_blocks_3 import clamp

MOB = "coil_beneath"
LINES = {
    "entity.projectzero.coil_beneath": "The Coil Beneath the Bay",
    "item.projectzero.coil_beneath_spawn_egg": "Coil Beneath the Bay Spawn Egg",
    "item.projectzero.coil_scale": "Tideband Scale",
    "tooltip.projectzero.source.coil_beneath": "Dropped by the Coil Beneath the Bay",
    "block.projectzero.coil_keystone": "Cracked Keystone",
    "block.projectzero.coil_rubble": "Fallen Cave Rock",
    "message.projectzero.coil_beneath.pinned": "The cave came down on it. Strike while it is held!",
    "message.projectzero.coil_beneath.keystone_idle": "The stone carries the cave below. Nothing lies under it now.",
    "message.projectzero.coil_beneath.keystone_spent": "This cave has already fallen in.",
    "message.projectzero.coil_beneath.phase_two": "The whole bay is rising. When the wave comes, be up high.",
    "message.projectzero.coil_beneath.phase_three": "A storm stands over the bay. It will not let go after one squeeze.",
    "guide.projectzero.entry.continents_seal.the_coil.how": "Defeat the Coil Beneath the Bay. Look for a ring of green towers joined by stone arches in Karst Tower Bay.",
}


def stone(seed, base, lo=0.62, hi=1.28):
    n, pal = field(seed, 4), ramp(base, lo=lo, hi=hi)
    f = field(seed + 1, 8)
    return lambda x, y, k=0: pal[clamp(2 + k + (1 if n(x, y) > 0.66 else -1 if n(x, y) < 0.32 else 0) + (1 if f(x, y) > 0.7 else 0))]


CRACKS = [(8, 0), (8, 1), (7, 2), (7, 3), (8, 4), (9, 5), (9, 6), (8, 7), (7, 8), (6, 9), (6, 10), (7, 11), (7, 12), (6, 13), (5, 14), (5, 15),
          (10, 5), (11, 4), (12, 4), (13, 3), (5, 8), (4, 8), (3, 7), (2, 7), (8, 11), (9, 11), (10, 12), (11, 13), (12, 13), (6, 2), (5, 2), (4, 1)]


def keystone():
    """A dressed block of the bay's stone, carved with the serpent in a ring; the cracks fill with sea light when it is ready."""
    ring = {(round(7.5 + 4.6 * math.cos(a / 20 * math.pi)), round(7.5 + 4.6 * math.sin(a / 20 * math.pi))) for a in range(3, 38)}
    head = {(12, 7), (13, 7), (13, 8), (12, 6)}
    for state in ("whole", "ready", "spent"):
        for face in ("side", "top"):
            rock = stone(911 if face == "side" else 913, (150, 146, 134) if state != "spent" else (96, 94, 92))
            im = canvas()
            for y in range(16):
                for x in range(16):
                    rim = x in (0, 15) or y in (0, 15)
                    put(im, x, y, rock(x, y, -1 if rim and (x == 15 or y == 15) else 1 if rim else 0))
            if face == "top":
                for x, y in ring | head:
                    put(im, x, y, (60, 96, 104) if state == "whole" else (120, 246, 246) if state == "ready" else (44, 46, 50))
                    if (x + 1, y + 1) not in ring | head: put(im, x + 1, y + 1, rock(x + 1, y + 1, 1))
            for i, (x, y) in enumerate(CRACKS):
                if face == "top" and (x, y) in ring: continue
                put(im, x, y, {"whole": (72, 70, 66), "ready": (190, 255, 250) if i % 3 else (92, 224, 232), "spent": (24, 24, 28)}[state])
                if state == "spent" and i % 2: put(im, x + 1, y, (40, 40, 44))
                if state == "ready" and x + 1 < 16: put(im, x + 1, y, (70, 150, 156))
            save(f"coil_keystone_{state}_{face}", im)
        dump(A / f"models/block/coil_keystone_{state}.json", {"parent": "minecraft:block/block", "textures": {
            "side": f"{P}block/coil_keystone_{state}_side", "top": f"{P}block/coil_keystone_{state}_top", "particle": f"{P}block/coil_keystone_{state}_side"},
            "elements": [
                {"from": [0, 0, 0], "to": [16, 4, 16], "faces": {f: {"texture": "#side", "uv": [0, 12, 16, 16]} if f not in ("up", "down") else {"texture": "#side"} for f in ("north", "south", "east", "west", "up", "down")}},
                {"from": [1.5, 4, 1.5], "to": [14.5, 12, 14.5], "faces": {f: {"texture": "#side", "uv": [1.5, 4, 14.5, 12]} for f in ("north", "south", "east", "west")}},
                {"from": [0.5, 12, 0.5], "to": [15.5, 16, 15.5], "faces": {f: {"texture": "#side", "uv": [0.5, 0, 15.5, 4]} for f in ("north", "south", "east", "west")} | {"up": {"texture": "#top"}, "down": {"texture": "#side"}}}]})
    dump(A / "blockstates/coil_keystone.json", {"variants": {f"state={s}": {"model": f"{P}block/coil_keystone_{s}"} for s in ("whole", "ready", "spent")}})


def rubble():
    """Broken cave rock: big wet lumps with dark gaps."""
    from den_blocks import cells
    im, c, tone = canvas(), cells(57, 9), field(58, 4)
    pals = [ramp(b, lo=0.55, hi=1.2) for b in ((150, 144, 128), (126, 124, 118), (112, 118, 112))]
    for y in range(16):
        for x in range(16):
            i, d1, d2 = c(x, y)
            gap = d2 - d1
            pal = pals[i % 3]
            put(im, x, y, (30, 34, 38) if gap < 0.7 else pal[clamp((1 if gap < 1.5 else 3) + (1 if tone(x, y) > 0.62 else -1 if tone(x, y) < 0.3 else 0))])
    save("coil_rubble", im)
    dump(A / "models/block/coil_rubble.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/coil_rubble"}})
    spun("coil_rubble")


def icon():
    im = canvas()
    rows = [(6, 9), (4, 11), (3, 12), (2, 13), (2, 13), (1, 14), (1, 14), (2, 13), (2, 13), (3, 12), (4, 11), (6, 9)]
    for j, (a, b) in enumerate(rows):
        for x in range(a, b + 1):
            pale = 4 <= j + (abs(x - 7.5) * 0.25) < 7.4
            pal = ramp((206, 200, 172) if pale else (40, 82, 98), lo=0.5, hi=1.4)
            lit = 3 - (x - a) * 3 // max(1, b - a) + (1 if j < 3 else 0) - (1 if j > 8 else 0)
            put(im, x, j + 3, (10, 24, 34) if x in (a, b) or j in (0, 11) else pal[clamp(lit)])
    for x, y in ((5, 6), (4, 5), (4, 4), (3, 3), (3, 2), (5, 4), (6, 3), (6, 2), (2, 4), (1, 3)):
        put(im, x, y, (206, 86, 72))
    for x, y in ((3, 1), (6, 1), (1, 2)): put(im, x, y, (250, 158, 126))
    save("coil_scale", im, item=True)
    f = A / "models/item/coil_scale.json"
    if not f.exists():
        dump(f, {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/coil_scale"}})


def attacks():
    m = "minecraft:"
    growl, roar = m + "entity.ender_dragon.growl", m + "entity.ravager.roar"
    atk(MOB, "strike", 46, 10, 16, 6, 62, 4.0, 140, 1.35, 30, 1.3, (0, 90), 34, 60, sounds=(growl, roar, m + "entity.phantom.swoop"))
    atk(MOB, "brine_spit", 40, 8, 32, 6, 34, 4.0, 140, 0.75, 14, 0.7, (0, 90), 24, 160, parry=False, sounds=(m + "entity.elder_guardian.ambient", m + "entity.llama.angry", m + "entity.llama.spit"))
    atk(MOB, "squeeze", 40, 10, 58, 8, 60, 4.0, 360, 1.9, 44, 1.6, (0, 90), 30, 300, parry=False, sounds=(growl, m + "block.deepslate.break", m + "block.chain.step"))
    atk(MOB, "breach", 44, 14, 52, 4, 40, 4.0, 180, 1.45, 34, 1.5, (0, 90), 24, 240, parry=False, sounds=(m + "entity.elder_guardian.ambient_land", growl, m + "entity.generic.splash"))
    atk(MOB, "tidal_wave", 50, 12, 20, 6, 40, 4.0, 360, 1.3, 26, 2.0, (0, 90), 26, 420, parry=False, phase=2, sounds=(m + "entity.elder_guardian.curse", roar, m + "entity.generic.splash"))


def data():
    dump(A / f"models/item/{MOB}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    dump(D / f"projectzero/affinities/{MOB}.json", {"kind": "aquatic", "weak": ["storm"], "resist": ["sun"]})
    for t in ("bosses", "sounds_like/scale"):
        add_tag(D / f"projectzero/tags/entity_type/{t}.json", [P + MOB])
    w = D / "projectzero/worldgen"
    dump(w / "structure/coil_bay.json", {"type": P + "coil_bay", "biomes": "#projectzero:has_structure/coil_bay", "step": "surface_structures",
                                         "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}, "terrain_adaptation": "none"})
    dump(w / "structure_set/coil_bay.json", {"structures": [{"structure": P + "coil_bay", "weight": 1}],
                                             "placement": {"type": "minecraft:random_spread", "spacing": 14, "separation": 6, "salt": 655038231}})
    dump(D / "projectzero/tags/worldgen/biome/has_structure/coil_bay.json", {"replace": False, "values": [P + "karst_bay"]})
    g = D / "projectzero/guide/chapters/04_continents_seal.json"
    s = g.read_text()
    old = '"id": "the_coil",\n      "criterion": {\n        "type": "PLANNED"\n      }'
    if old in s:
        g.write_text(s.replace(old, '"id": "the_coil",\n      "criterion": {\n        "type": "KILL_ANY",\n        "entities": [\n          "projectzero:coil_beneath"\n        ],\n        "count": 1\n      }'))


def texts(lines=LINES):
    f = A / "lang/en_us.json"
    d = json.loads(f.read_text(encoding="utf-8"))
    if any(d.get(k) != v for k, v in lines.items()):
        d.update(lines)
        f.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    keystone(); rubble(); icon(); attacks(); data(); texts()
