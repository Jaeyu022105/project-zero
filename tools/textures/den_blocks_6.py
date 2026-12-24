"""The Daily Rite and its Tallyback (DESIGN-DOCUMENT §24c): the tally stone, attacks, affinity, texts, spawn egg and tags.

Usage from the repo root:  python tools/textures/den_blocks_6.py
Shares its json helpers with the files before it; re-running it changes nothing else. The model is tools/mobs/den_beasts_6.py.
"""
import json

from den_blocks import A, D, P, add_tag, atk, canvas, dump, field, put, ramp, recipe, save
from den_blocks_2 import held, spun
from den_blocks_3 import clamp

LINES = {
    "entity.projectzero.tallyback": "Tallyback",
    "item.projectzero.tallyback_spawn_egg": "Tallyback Spawn Egg",
    "block.projectzero.tally_stone": "Tally Stone",
    "biome.projectzero.reckoning_ground": "Reckoning Ground",
    "notice.projectzero.rite": "DAILY RITE",
    "notice.projectzero.reckoning": "RECKONING GROUND",
    "message.projectzero.rite.first": "A weak crown is a target. Fight, gather or walk before each dawn.",
    "message.projectzero.rite.dawn": "A new day. Fight %s, gather %s or walk %s.",
    "message.projectzero.rite.dawn_debt": "You owe more today. Fight %s, gather %s or walk %s.",
    "message.projectzero.rite.done": "Rite complete. +%s stat points. Days in a row: %s.",
    "message.projectzero.rite.farewell": "You have outgrown the rite. It will not come back.",
    "message.projectzero.rite.warning": "You skipped the rite. The desert takes you in %s seconds.",
    "message.projectzero.rite.wait": "The desert waits until you are out of here.",
    "message.projectzero.rite.open": "Survive for %s seconds. The arch behind you leads out.",
    "message.projectzero.rite.survived": "You are still standing. The count is even.",
    "message.projectzero.rite.cleared": "Nothing is left to count. +%s stat point.",
    "message.projectzero.rite.left": "You walked away. The next rite will be larger.",
    "message.projectzero.rite.fell": "The desert keeps the count. Your things lie where it took you.",
    "hud.projectzero.rite": "DAILY RITE",
    "hud.projectzero.rite.done": "RITE COMPLETE",
    "hud.projectzero.rite.dawn_in": "DAWN IN %s",
    "hud.projectzero.rite.streak": "Days in a row: %s",
    "hud.projectzero.rite.fight": "Fight",
    "hud.projectzero.rite.gather": "Gather",
    "hud.projectzero.rite.walk": "Walk",
    "hud.projectzero.reckoning": "RECKONING",
    "hud.projectzero.reckoning.soon": "The desert is coming",
    "hud.projectzero.reckoning.wait": "Waiting for you",
    "hud.projectzero.reckoning.foes": "Tallybacks: %s",
}


def tally_stone():
    """Wind-worn sandstone with four strokes and one across them, cut deep, and the System's light in the cuts."""
    im, n = canvas(), field(271, 4)
    pal = ramp((206, 180, 128), lo=0.7, hi=1.2)
    cut = {(x + (1 if y < 5 else 0), y) for x in (3, 6, 9, 12) for y in range(3, 13 if x != 6 else 12)}
    cut |= {(x, 11 - round((x - 1) * 0.5)) for x in range(1, 15)}
    for y in range(16):
        for x in range(16):
            edge = x == 0 or y == 0
            worn = x == 15 or y == 15
            put(im, x, y, pal[clamp(2 + (1 if edge else -2 if worn else 0) + (1 if n(x, y) > 0.68 else -1 if n(x, y) < 0.3 else 0))])
    for x, y in cut:
        if (x, y + 1) not in cut: put(im, x, y + 1, (128, 104, 72))
    for x, y in cut: put(im, x, y, (216, 252, 255) if n(y, x) > 0.55 else (92, 220, 255) if n(y, x) > 0.25 else (48, 160, 214))
    save("tally_stone", im)
    dump(A / "models/block/tally_stone.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/tally_stone"}})
    spun("tally_stone", (0,))
    held("tally_stone")
    dump(D / "projectzero/loot_table/blocks/tally_stone.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + "tally_stone"}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    add_tag(D / "minecraft/tags/block/mineable/pickaxe.json", [P + "tally_stone"])
    recipe("tally_stone", ["SSS", "SGS", "SSS"], {"S": "minecraft:cut_sandstone", "G": "minecraft:glow_ink_sac"}, P + "tally_stone", 8)


def attacks():
    m = "minecraft:"
    bite = (m + "entity.spider.ambient", m + "block.bone_block.break", m + "entity.evoker_fangs.attack")
    tail = (m + "entity.spider.step", m + "entity.silverfish.ambient", m + "entity.player.attack.sweep")
    dive = (m + "entity.warden.dig", m + "block.rooted_dirt.break", m + "entity.generic.explode")
    atk("tallyback", "pincer", 12, 6, 3, 5, 14, 2.9, 100, 1.0, 10, 0.4, (0, 3.2), 40, 30, lunge=0.5, sounds=bite)
    atk("tallyback", "overhead_lash", 15, 7, 3, 7, 20, 3.8, 60, 1.2, 16, 0.6, (0, 4.2), 26, 80, sounds=tail)
    atk("tallyback", "undertow", 14, 13, 3, 9, 28, 2.4, 360, 1.3, 20, 0.9, (3, 18), 30, 170, parry=False, ground=True, sounds=dive)


def data():
    lf = A / "lang/en_us.json"
    lang = json.loads(lf.read_text(encoding="utf-8"))
    gone = [k for k in lang if k in ("message.projectzero.rite.outside", "hud.projectzero.reckoning.outside")]
    if gone or any(lang.get(k) != v for k, v in LINES.items()):
        for k in gone: del lang[k]
        lang.update(LINES)
        lf.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    dump(A / "models/item/tallyback_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    dump(D / "projectzero/affinities/tallyback.json", {"kind": "beast", "weak": ["frost", "blunt"], "resist": ["slash", "blight"]})
    dump(D / "projectzero/loot_table/entities/tallyback.json", {"type": "minecraft:entity", "pools": []})      # a debt pays nothing
    add_tag(D / "projectzero/tags/entity_type/gate_monsters.json", [P + "tallyback"])
    never = D / "projectzero/tags/entity_type/cannot_be_raised.json"                                           # it answers to the System
    tag = json.loads(never.read_text(encoding="utf-8"))
    if P + "tallyback" not in [v if isinstance(v, str) else v["id"] for v in tag["values"]]:
        tag["values"].append(P + "tallyback")
        dump(never, tag)


if __name__ == "__main__":
    for f in (tally_stone, attacks, data): f()
