"""Draw the staff of the bigger Association halls (64x64, player skin layout), two people per role.

Storekeeper, exchange clerk, butcher, trainer, briefing officer, archivist and the Association Master
(DESIGN-DOCUMENT §16c). All wear something of the Association's navy and cyan so they read as one house with
the Frontier Office staff (association_npcs.py), and each has the tools and wear of their own work.

Run from the repo root:  python tools/textures/association_hall_npcs.py [--preview out.png]
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from association_npcs import CYAN, NAVY, SHIRT, SILVER, SIDES, crest, hexc, mul, preview  # noqa: E402
from townsfolk_skins import (Npc, apron, belt, coat, cloak, dust, gloves, head, headwear, pauldrons,  # noqa: E402
                             person, satchel, shirt, skirt, tool_belt, trousers, vest)
from pz_art import save  # noqa: E402

OUT = Path("src/main/resources/assets/projectzero/textures/entity/association")
GOLD = [hexc("8a6a24"), hexc("c9a24f"), hexc("f0d88a")]


def armband(s, side="larm"):
    s.band(side, 1, 2, NAVY[2])
    s.dot(side, "front", 1, 1, CYAN[2], glow=True)
    s.dot(side, "front", 2, 2, CYAN[1])


def storekeeper(seed, slim):
    """Rolled sleeves, navy shop apron with cyan piping, tool belt and a price tag."""
    _, slim, skin, hair, iris, look = person(seed, slim)
    s = Npc(slim, seed)
    shirt(s, SHIRT[1], "rolled", skin, collar=SHIRT[2])
    trousers(s, hexc("4a4038"), hexc("33241a"), 9)
    apron(s, NAVY[3], top=1, strap=NAVY[1])
    s.rect("jacket", "front", 1, 4, 6, 4, CYAN[1])
    crest(s, "jacket", "front", 5, 2)
    tool_belt(s, hexc("6e4a2c"))
    s.rect("jacket", "front", 1, 8, 2, 9, hexc("efe6d2"))
    s.dot("jacket", "front", 1, 8, hexc("b85a4a"))
    armband(s)
    head(s, skin, hair, iris, look)
    return s


def exchange_clerk(seed, slim):
    """Dark waistcoat over a striped shirt, brass loupe, gloves for handling parts, a crystal on a chain."""
    _, slim, skin, hair, iris, look = person(seed, slim)
    s = Npc(slim, seed)
    shirt(s, hexc("c9d3dc"), "full", skin, collar=SHIRT[2])
    for a in ("rarm", "larm"):
        for x in (0, 2):
            s.rect(a, "front", x, 0, x, 8, hexc("9fb2c4"))
    vest(s, hexc("233a3c"), trim=GOLD[1], buttons=GOLD[2])
    s.rect("body", "front", 2, 3, 5, 3, GOLD[1])
    s.dot("body", "front", 3, 4, CYAN[2], glow=True)
    s.dot("body", "front", 4, 4, CYAN[3], glow=True)
    s.dot("body", "front", 3, 5, CYAN[1])
    trousers(s, hexc("2b2f3a"), hexc("1f1a16"), 10, tuck=False)
    gloves(s, hexc("5a4632"), 9)
    armband(s)
    head(s, skin, hair, iris, look)
    s.rect("hat", "front", 4, 3, 7, 3, GOLD[0])                 # loupe over one eye
    s.rect("hat", "front", 4, 5, 7, 5, GOLD[0])
    s.dot("hat", "front", 4, 4, GOLD[1])
    s.dot("hat", "front", 7, 4, GOLD[1])
    s.rect("hat", "left", 0, 3, 7, 3, hexc("33241a"))
    s.rect("hat", "right", 0, 3, 7, 3, hexc("33241a"))
    s.rect("hat", "back", 0, 3, 7, 3, hexc("33241a"))
    return s


def butcher(seed, slim):
    """White smock, stained leather apron, long gloves, knife roll at the hip, a cloth cap."""
    _, slim, skin, hair, iris, look = person(seed, slim, 1)
    s = Npc(slim, seed)
    shirt(s, hexc("e6e2d8"), "rolled", skin, collar=hexc("f4f1ea"))
    trousers(s, hexc("3e4650"), hexc("2a2220"), 8)
    apron(s, hexc("6a3a2a"), top=0, strap=hexc("4a261a"))
    dust(s, hexc("8a2a24"), 0.10, ("body",), (5, 11), seed=3)
    s.rect("jacket", "front", 2, 6, 3, 8, hexc("7c2620"))
    s.dot("jacket", "front", 4, 9, hexc("8a2a24"))
    gloves(s, hexc("4a3a32"), 7)
    belt(s, hexc("2e2018"), row=7, buckle=SILVER[1])
    for y, c in ((7, SILVER[0]), (8, SILVER[2]), (9, SILVER[1]), (10, SILVER[1])):   # cleaver on the belt
        s.rect("jacket", "right", 1, y, 2, y, c)
    s.dot("jacket", "right", 1, 6, hexc("5a3a24"))
    armband(s, "rarm")
    head(s, skin, hair, iris, look)
    headwear(s, "kerchief", NAVY[3])
    return s


def trainer(seed, slim):
    """Sleeveless navy training jacket, wrapped forearms, a broad sash and a whistle; an old hunter who still spars."""
    _, slim, skin, hair, iris, look = person(seed, slim, 1)
    look.update(scar=True, brow="heavy")
    s = Npc(slim, seed)
    shirt(s, NAVY[3], "short", skin)
    s.rect("body", "front", 3, 0, 4, 4, skin[1])
    for y in range(5):
        s.dot("body", "front", 2, y, CYAN[1])
        s.dot("body", "front", 5, y, CYAN[1])
    s.bands("body", 7, 8, hexc("8a2f2a"))
    s.rect("jacket", "front", 1, 8, 2, 11, hexc("a43c34"))      # sash end
    s.rect("body", "back", 2, 2, 5, 5, NAVY[1])                 # crest across the back
    crest(s, "body", "back", 3, 3)
    s.dot("body", "front", 4, 5, GOLD[2])                       # whistle
    for a in ("rarm", "larm"):
        s.bands(a, 7, 10, hexc("d8ccb0"))
        s.bands(a, 8, 8, hexc("b8ad92"))
        s.bands(a, 10, 10, hexc("b8ad92"))
    trousers(s, hexc("3a3d48"), hexc("2a2220"), 9)
    for l in ("rpant", "lpant"):
        s.bands(l, 5, 6, hexc("5a4632"))                        # knee guards
    head(s, skin, hair, iris, look)
    return s


def briefing_officer(seed, slim):
    """Long navy officer's coat, silver epaulettes, cyan aiguillette, map case at the hip, peaked cap."""
    _, slim, skin, hair, iris, look = person(seed, slim)
    s = Npc(slim, seed)
    shirt(s, SHIRT[1], "full", skin, collar=SHIRT[2])
    coat(s, NAVY[2], trim=SILVER[1], buttons=SILVER[2], skin=skin, inner=SHIRT[1])
    for a in ("rsleeve", "lsleeve"):
        s.rect(a, "top", 0, 0, s.aw - 1, 3, SILVER[1])
        s.rect(a, "front", 0, 0, s.aw - 1, 0, SILVER[0])
        s.rect(a, "right" if a[0] == "r" else "left", 0, 0, 3, 1, SILVER[1])
    for x, y in ((1, 1), (2, 2), (2, 3), (1, 4)):
        s.dot("jacket", "front", x, y, CYAN[2])
    crest(s, "jacket", "front", 6, 2)
    satchel(s, hexc("5a4632"))
    trousers(s, NAVY[1], hexc("1a1a22"), 7)
    gloves(s, hexc("e2e6ea"), 10)
    head(s, skin, hair, iris, look)
    headwear(s, "uniform_cap", NAVY[3], SILVER[1])
    return s


def archivist(seed, slim):
    """Slate robe with a cyan stole, ink-stained cuffs, a ring of archive keys and half-moon spectacles."""
    _, slim, skin, hair, iris, look = person(seed, slim, 2)
    s = Npc(slim, seed)
    robe = hexc("4a5264")
    shirt(s, robe, "full", skin, collar=SHIRT[1])
    skirt(s, robe)
    for x in (1, 6):
        s.rect("jacket", "front", x, 0, x, 11, NAVY[3])
        for y in (2, 6, 10):
            s.dot("jacket", "front", x, y, CYAN[2])
    s.rect("jacket", "back", 1, 0, 6, 1, NAVY[3])
    belt(s, hexc("3a2a1e"), row=7, buckle=GOLD[1])
    s.rect("jacket", "left", 1, 8, 2, 8, GOLD[1])
    for x, y in ((1, 9), (1, 10), (2, 9), (3, 9), (3, 10)):
        s.dot("jacket", "left", x, y, GOLD[0] if x % 2 else GOLD[2])
    for a in ("rarm", "larm"):
        s.bands(a, 8, 9, hexc("2c3347"))
    head(s, skin, hair, iris, look)
    for x0 in (1, 5):                                           # half-moon spectacles, low on the nose
        s.rect("hat", "front", x0, 5, x0 + 1, 5, GOLD[1])
    s.rect("hat", "front", 3, 5, 4, 5, GOLD[0])
    for f in ("right", "left"):
        s.rect("hat", f, 0, 4, 3, 4, GOLD[0])
    return s


def master(seed, slim):
    """The Association Master: white-lined navy greatcoat with gold, one pauldron, a mantle, the grey of long service."""
    _, slim, skin, hair, iris, look = person(seed, slim, 2)
    look.update(scar=True, brow="heavy", narrow=True)
    s = Npc(slim, seed)
    shirt(s, hexc("1b2130"), "full", skin, collar=GOLD[1])
    coat(s, NAVY[1], trim=GOLD[1], buttons=GOLD[2], skin=skin, inner=hexc("e9edf2"))
    cloak(s, NAVY[3], trim=GOLD[1])
    belt(s, hexc("2a1e18"), row=7, buckle=GOLD[2])
    pauldrons(s, hexc("aab4be"))
    s.rect("jacket", "front", 5, 2, 6, 2, GOLD[2])
    s.dot("jacket", "front", 5, 3, CYAN[2], glow=True)
    s.dot("jacket", "front", 6, 3, CYAN[3], glow=True)
    s.rect("jacket", "front", 5, 4, 6, 4, GOLD[0])
    trousers(s, hexc("20242e"), hexc("17171d"), 6)
    for l in ("rleg", "lleg"):
        s.bands(l, 6, 6, GOLD[0])
    gloves(s, hexc("17171d"), 8)
    head(s, skin, hair, iris, look)
    return s


ROLES = {
    "storekeeper": (storekeeper, (7101, True), (7113, False)),
    "exchange_clerk": (exchange_clerk, (7207, False), (7219, True)),
    "butcher": (butcher, (7309, False), (7317, True)),
    "trainer": (trainer, (7403, False), (7411, True)),
    "briefing_officer": (briefing_officer, (7507, True), (7523, False)),
    "archivist": (archivist, (7601, False), (7619, True)),
    "master": (master, (7703, True), (7727, False)),
}


def main():
    done = {}
    for role, (fn, *people) in ROLES.items():
        for n, (seed, slim) in enumerate(people):       # person 0 / 1: AssociationStaffRenderer knows who is slim
            s = fn(seed, slim)
            im = s.finish()
            save(im, OUT / f"{role}_{n}.png")
            done[f"{role}_{n}"] = (im, slim)
    if "--preview" in sys.argv:
        preview(done, sys.argv[sys.argv.index("--preview") + 1], scale=4)


if __name__ == "__main__":
    main()
