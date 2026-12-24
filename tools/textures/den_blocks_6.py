"""Data of the Daily Rite and its Tallyback (DESIGN-DOCUMENT §24c): attacks, affinity, texts, spawn egg and tag.

Usage from the repo root:  python tools/textures/den_blocks_6.py
Shares its json helpers with the files before it; re-running it changes nothing else. The model is tools/mobs/den_beasts_6.py.
"""
import json

from den_blocks import A, D, P, add_tag, atk, dump

LINES = {
    "entity.projectzero.tallyback": "Tallyback",
    "item.projectzero.tallyback_spawn_egg": "Tallyback Spawn Egg",
    "notice.projectzero.rite": "DAILY RITE",
    "notice.projectzero.reckoning": "RECKONING GROUND",
    "message.projectzero.rite.first": "A weak crown is a target. Fight, gather or walk before each dawn.",
    "message.projectzero.rite.dawn": "A new day. Fight %s, gather %s or walk %s.",
    "message.projectzero.rite.dawn_debt": "You owe more today. Fight %s, gather %s or walk %s.",
    "message.projectzero.rite.done": "Rite complete. +%s stat points. Days in a row: %s.",
    "message.projectzero.rite.farewell": "You have outgrown the rite. The other Crowns know you now.",
    "message.projectzero.rite.warning": "You skipped the rite. The ground opens in %s seconds.",
    "message.projectzero.rite.wait": "The count waits. Stand on open ground, away from towns.",
    "message.projectzero.rite.open": "Stay alive for %s seconds.",
    "message.projectzero.rite.outside": "Outside for %s seconds and it ends, but you will owe more.",
    "message.projectzero.rite.survived": "You are still standing. The count is even.",
    "message.projectzero.rite.cleared": "Nothing is left to count. +%s stat point.",
    "message.projectzero.rite.left": "You walked away. The next rite will be larger.",
    "message.projectzero.rite.fell": "The count is even. It cost you a life.",
    "hud.projectzero.rite": "DAILY RITE",
    "hud.projectzero.rite.done": "RITE COMPLETE",
    "hud.projectzero.rite.dawn_in": "DAWN IN %s",
    "hud.projectzero.rite.streak": "Days in a row: %s",
    "hud.projectzero.rite.fight": "Fight",
    "hud.projectzero.rite.gather": "Gather",
    "hud.projectzero.rite.walk": "Walk",
    "hud.projectzero.reckoning": "RECKONING",
    "hud.projectzero.reckoning.soon": "Find open space",
    "hud.projectzero.reckoning.wait": "Needs open ground",
    "hud.projectzero.reckoning.foes": "Tallybacks: %s",
    "hud.projectzero.reckoning.outside": "Go back! %s",
}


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
    if any(lang.get(k) != v for k, v in LINES.items()):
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
    for f in (attacks, data): f()
