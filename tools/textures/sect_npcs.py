"""Draw the Hanging Mist Sect NPC skins (64x64, player skin layout; DESIGN-DOCUMENT §22c, §22i).

Ten original characters of our own sect on the Sky Pillars. The sect dresses in wrap-front robes in the
colours of the pillars: mist white and pale calcite for the masters, grey-green like the sect's roof tiles for
disciples, slate for the elders' working robes, with a sash, leg wraps and straw sandals. No gold anywhere:
pins and beads are calcite and pillar stone.

Run from the repo root:  python tools/textures/sect_npcs.py [--preview out.png]
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from association_npcs import Skin, hexc, mul, head_base, eyes, preview  # noqa: E402
from pz_art import save  # noqa: E402

OUT = Path("src/main/resources/assets/projectzero/textures/entity/sect")

SKIN = {
    "fair": [hexc("c99a7a"), hexc("e2b896"), hexc("f0cfb0")],
    "tan": [hexc("a8774f"), hexc("c49167"), hexc("d8a87e")],
    "deep": [hexc("7a5136"), hexc("94654a"), hexc("ab7a5c")],
    "old": [hexc("b58c72"), hexc("d0a88c"), hexc("e0bea4")],
}
HAIR = {
    "black": [hexc("17141a"), hexc("26212a"), hexc("3a3340")],
    "grey": [hexc("6e6c70"), hexc("97959a"), hexc("bdbbc0")],
    "white": [hexc("b8b6b2"), hexc("dcdad6"), hexc("f4f2ee")],
    "brown": [hexc("2e2018"), hexc("46301f"), hexc("5e4330")],
}
ROBE = {
    "mist": [hexc("a9b0ad"), hexc("cfd5d2"), hexc("e8ecea")],
    "calcite": [hexc("bdb4a2"), hexc("dcd4c2"), hexc("f0eadb")],
    "tile": [hexc("4c5e55"), hexc("647a6e"), hexc("82988b")],     # grey-green
    "slate": [hexc("3c4148"), hexc("525861"), hexc("6b727c")],
    "earth": [hexc("5a4a34"), hexc("76623f"), hexc("90794f")],
    "oat": [hexc("9e9078"), hexc("bcae94"), hexc("d4c8b0")],
    "herb": [hexc("4b6338"), hexc("627f49"), hexc("7c9a5e")],
    "ink": [hexc("2c3040"), hexc("3c4256"), hexc("52596f")],
}
SASH = {
    "dark": hexc("23262b"), "sky": hexc("5d8aa8"), "moss": hexc("5f7a3a"), "rust": hexc("8a4b32"),
    "stone": hexc("8f8a82"), "ink": hexc("1a1c26"),
}
SANDAL = [hexc("6b5636"), hexc("8a7148"), hexc("a68b5c")]
WRAP = [hexc("cfc8b8"), hexc("e2ddd0")]


def robe(s: Skin, r, sash, inner=None, sleeve="long", wraps=True):
    """Wrap-front robe on torso, arms and legs, with a sash and leg wraps over sandals."""
    inner = inner or r[2]
    s.fill("body", r[1])
    s.rect("body", "top", 0, 0, 7, 3, r[2])
    for y in range(6):                              # crossed collar, left over right
        s.dot("body", "front", 3 + y // 2, y, inner if y < 3 else r[0])
        s.dot("body", "front", 4 + y // 2, y, r[0])
    s.rect("body", "front", 2, 0, 2, 1, inner)
    s.rect("body", "front", 5, 0, 5, 1, inner)
    s.band("body", 7, 8, sash)                      # the sash
    s.rect("body", "front", 5, 9, 5, 10, sash)      # its knot ends
    s.rect("body", "back", 3, 1, 4, 6, r[0])         # back seam
    for side, a in (("r", "rarm"), ("l", "larm")):
        s.fill(a, r[1])
        if sleeve == "long":
            s.band(a, 9, 9, r[2])                   # wide cuff
            s.band(a, 10, 11, SKIN_NOW[1])
        else:                                       # rolled to the elbow
            s.band(a, 5, 5, r[2])
            s.band(a, 6, 11, SKIN_NOW[1])
        s.rect(a, "bottom", 0, 0, s.aw - 1, 3, SKIN_NOW[1])
        s.rect(a, "front", 0, 0, s.aw - 1, 0, r[2])
    for l in ("rleg", "lleg"):
        s.fill(l, r[0])
        s.band(l, 0, 3, r[1])                       # robe skirt over the trousers
        if wraps:
            for y in (6, 8):
                s.band(l, y, y, WRAP[1])
            s.band(l, 7, 7, WRAP[0])
        s.band(l, 10, 11, SANDAL[1])
        s.fill(l, SANDAL[0], ("bottom",))
        s.rect(l, "front", 1, 10, 2, 10, SKIN_NOW[1])   # toes in the sandal
    # jacket layer: the robe skirt hangs below the sash, open at the front
    s.band("jacket", 9, 11, r[1])
    s.rect("jacket", "front", 3, 9, 4, 11, (0, 0, 0, 0))
    s.band("jacket", 11, 11, r[0])


SKIN_NOW = SKIN["fair"]


def face(s, skin, hair, iris=hexc("3a2a20"), brow=None, closed=False):
    global SKIN_NOW
    SKIN_NOW = skin
    head_base(s, skin, hair)
    if closed:
        s.rect("head", "front", 1, 4, 2, 4, mul(skin[0], 0.8))
        s.rect("head", "front", 5, 4, 6, 4, mul(skin[0], 0.8))
        if brow:
            s.rect("head", "front", 1, 3, 2, 3, brow)
            s.rect("head", "front", 5, 3, 6, 3, brow)
    else:
        eyes(s, iris, brow=brow or hair[0])
    s.dot("head", "front", 3, 5, skin[0])           # nose
    s.dot("head", "front", 4, 5, skin[0])
    s.rect("head", "front", 3, 6, 4, 6, mul(skin[0], 0.85))   # mouth


def shaved(s, skin, stubble=None):
    """Clear the hair to a shaved scalp (with optional stubble shading)."""
    top = stubble or skin[2]
    s.fill("head", top, ("top",))
    s.rect("head", "back", 0, 0, 7, 7, skin[1])
    for f in ("right", "left"):
        s.rect("head", f, 0, 0, 7, 7, skin[1])
        s.dot("head", f, 3, 4, skin[0])
    s.rect("head", "back", 0, 0, 7, 2, top)
    for f in ("right", "left"):
        s.rect("head", f, 0, 0, 7, 1, top)


def bun(s, hair, pin=None):
    """A topknot bun on the hat layer, with a stone pin through it."""
    s.rect("hat", "top", 2, 2, 5, 5, hair[2])
    s.rect("hat", "top", 3, 3, 4, 4, hair[1])
    s.rect("hat", "back", 2, 0, 5, 1, hair[1])
    if pin:
        s.rect("hat", "top", 0, 3, 7, 3, pin)
        s.dot("hat", "right", 3, 0, pin)
        s.dot("hat", "left", 4, 0, pin)


def beard(s, hair, length=2, wide=True):
    x0, x1 = (1, 6) if wide else (2, 5)
    s.rect("head", "front", x0, 6, x1, 7, hair[1])
    s.rect("head", "front", 3, 6, 4, 6, mul(SKIN_NOW[0], 0.85))
    s.rect("head", "bottom", x0, 4, x1, 7, hair[1])
    for i in range(length):                         # long beard hangs over the chest on the jacket layer
        s.rect("jacket", "front", 2 + (i > 1), i, 5 - (i > 1), i, hair[1 + (i % 2)])


def gatekeeper():
    s = Skin()
    face(s, SKIN["tan"], HAIR["black"], brow=hexc("120e10"))
    shaved(s, SKIN["tan"], stubble=hexc("5f4c3e"))
    robe(s, ROBE["tile"], SASH["dark"])
    s.rect("head", "front", 1, 3, 2, 3, hexc("120e10"))      # heavy stern brows
    s.rect("head", "front", 5, 3, 6, 3, hexc("120e10"))
    s.rect("jacket", "front", 0, 0, 7, 1, ROBE["slate"][1])  # a slate tabard over the shoulders
    return s.finish()


def sect_master():
    s = Skin()
    face(s, SKIN["old"], HAIR["white"], iris=hexc("5a6a78"), brow=HAIR["white"][2])
    robe(s, ROBE["calcite"], SASH["sky"], inner=ROBE["mist"][2])
    beard(s, HAIR["white"], length=5)
    bun(s, HAIR["white"], pin=hexc("7f9a8c"))
    for f in ("front", "back", "right", "left"):             # grey-green mantle over the shoulders
        w, _ = s.size("jacket", f)
        s.rect("jacket", f, 0, 0, w - 1, 0, ROBE["tile"][1])
    s.rect("jacket", "front", 0, 1, 1, 6, ROBE["tile"][1])
    s.rect("jacket", "front", 6, 1, 7, 6, ROBE["tile"][1])
    s.fill("rsleeve", (0, 0, 0, 0))
    s.band("rsleeve", 0, 2, ROBE["tile"][1])
    s.band("lsleeve", 0, 2, ROBE["tile"][1])
    return s.finish()


def elder_of_steps():
    s = Skin()
    face(s, SKIN["old"], HAIR["grey"], brow=HAIR["grey"][0])
    robe(s, ROBE["earth"], SASH["stone"], wraps=True)
    beard(s, HAIR["grey"], length=1, wide=False)
    bun(s, HAIR["grey"], pin=SASH["stone"])
    for l in ("rpant", "lpant"):                            # long walking wraps all the way up the shin
        for y in range(4, 10):
            s.band(l, y, y, WRAP[y % 2])
    return s.finish()


def elder_of_palm():
    s = Skin()
    face(s, SKIN["deep"], HAIR["grey"], brow=hexc("2a2420"))
    shaved(s, SKIN["deep"])
    robe(s, ROBE["slate"], SASH["rust"], sleeve="rolled")
    for a in ("rarm", "larm"):                              # calloused, taped palms
        s.band(a, 10, 10, WRAP[0])
    s.rect("head", "front", 1, 3, 2, 3, hexc("d0ccc4"))      # thick white brows
    s.rect("head", "front", 5, 3, 6, 3, hexc("d0ccc4"))
    return s.finish()


def elder_of_stillness():
    s = Skin()
    face(s, SKIN["fair"], HAIR["white"], closed=True, brow=HAIR["white"][2])
    shaved(s, SKIN["fair"])
    robe(s, ROBE["mist"], SASH["stone"], inner=ROBE["calcite"][2])
    beard(s, HAIR["white"], length=4, wide=False)
    for i in range(6):                                      # prayer beads of pillar stone
        s.dot("jacket", "front", 1 + (i % 2), 1 + i, hexc("6f6a66") if i % 2 else hexc("a49c90"))
    return s.finish()


def elder_of_staff():
    s = Skin()
    face(s, SKIN["tan"], HAIR["grey"], brow=HAIR["grey"][0])
    robe(s, ROBE["slate"], SASH["moss"])
    bun(s, HAIR["grey"])
    s.band("hat", 2, 2, SASH["moss"], ("front", "right", "left", "back"))   # headband
    s.dot("head", "front", 6, 3, hexc("8a5a46"))             # an old scar across the brow
    s.dot("head", "front", 5, 2, hexc("8a5a46"))
    s.dot("head", "front", 6, 5, hexc("8a5a46"))
    return s.finish()


def senior_disciple():
    s = Skin()
    face(s, SKIN["fair"], HAIR["black"])
    robe(s, ROBE["tile"], SASH["sky"])
    bun(s, HAIR["black"], pin=hexc("dcd4c2"))
    return s.finish()


def outer_disciple():
    s = Skin()
    face(s, SKIN["tan"], HAIR["brown"])
    robe(s, ROBE["oat"], SASH["dark"], sleeve="rolled", wraps=False)
    s.rect("hat", "front", 0, 1, 7, 1, HAIR["brown"][1])     # short fringe
    return s.finish()


def herbalist():
    s = Skin()
    face(s, SKIN["deep"], HAIR["black"], iris=hexc("4a3a1e"))
    robe(s, ROBE["herb"], SASH["rust"], sleeve="rolled")
    s.band("hat", 1, 2, ROBE["oat"][1], ("front", "right", "left", "back"))   # cloth head wrap
    s.rect("jacket", "front", 1, 0, 6, 11, ROBE["oat"][2])  # apron
    s.rect("jacket", "front", 1, 0, 6, 0, ROBE["oat"][0])
    s.rect("jacket", "front", 2, 4, 3, 5, hexc("6f8a3c"))   # a sprig in the apron pocket
    for y in range(12):                                     # basket strap across the chest
        s.dot("jacket", "front", min(7, y * 8 // 12), y, SANDAL[0])
    return s.finish()


def scripture_keeper():
    s = Skin()
    face(s, SKIN["old"], HAIR["grey"], iris=hexc("2a3448"))
    robe(s, ROBE["ink"], SASH["stone"], inner=ROBE["calcite"][1])
    beard(s, HAIR["grey"], length=2, wide=False)
    s.fill("hat", (0, 0, 0, 0))
    s.rect("hat", "top", 1, 1, 6, 6, ROBE["ink"][0])        # flat scholar's cap
    s.band("hat", 0, 1, ROBE["ink"][0], ("front", "right", "left", "back"))
    s.rect("rarm", "front", 0, 10, 3, 11, hexc("2b2c38"))    # ink-stained fingers
    return s.finish()


SKINS = {
    "gatekeeper": gatekeeper,
    "sect_master": sect_master,
    "elder_of_steps": elder_of_steps,
    "elder_of_palm": elder_of_palm,
    "elder_of_stillness": elder_of_stillness,
    "elder_of_staff": elder_of_staff,
    "senior_disciple": senior_disciple,
    "outer_disciple": outer_disciple,
    "herbalist": herbalist,
    "scripture_keeper": scripture_keeper,
}


def main():
    done = {}
    for name, fn in SKINS.items():
        im = fn()
        save(im, OUT / f"{name}.png")
        done[name] = (im, False)
    if "--preview" in sys.argv:
        preview(done, sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
