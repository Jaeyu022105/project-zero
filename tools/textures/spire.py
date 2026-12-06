"""Draw the Azure Spire art (MAGIC-COMBAT-PLAN §10c): four mage faces (64x64 player skins; their
robes come from the robe armor model), the Spire Charter icon and the Skill Workbench block.

Run from the repo root:  python tools/textures/spire.py
"""
from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from pz_art import save  # noqa: E402
from association_npcs import Skin, hexc, mul, head_base, eyes, arm, leg, SIDES  # noqa: E402

ROOT = Path("src/main/resources/assets/projectzero/textures")
AZURE = [hexc("17305e"), hexc("23305e"), hexc("2f5fa8"), hexc("7fd8ff"), hexc("d6f6ff")]
UNDER = [hexc("2a2a36"), hexc("3a3a4a"), hexc("4d4d60")]


def undershirt(s, cloth):
    """Plain tunic, trousers and soft boots under the robe (seen at the cuffs and when robes are off)."""
    s.fill("body", cloth[1])
    s.rect("body", "front", 3, 0, 4, 2, cloth[0])
    s.rect("body", "front", 0, 7, 7, 7, cloth[0])
    for side in "rl":
        arm(s, side, cloth[1], cloth[2], None or hexc("e2b89a"), sleeve_end=10)
        leg(s, side, UNDER[1], hexc("3b2a20"))


def examiner():
    """Stern, older: iron-grey hair swept back, short beard, one azure earring, the Spire's pin."""
    s = Skin()
    skin = [hexc("b98468"), hexc("d6a184"), hexc("e8bca0")]
    hair = [hexc("4a4c54"), hexc("6e717b"), hexc("969aa4"), hexc("c3c6cc")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    s.rect("head", "front", 1, 0, 6, 0, hair[2])
    s.dot("head", "front", 0, 2, hair[1])
    s.dot("head", "front", 7, 2, hair[1])
    s.rect("head", "top", 1, 1, 6, 6, hair[2])
    s.rect("head", "top", 2, 2, 5, 3, hair[3])
    eyes(s, hexc("4a7fb8"), brow=hair[0], y=4)
    s.dot("head", "front", 3, 5, skin[0])
    s.dot("head", "front", 4, 5, skin[0])
    # beard: chin and jaw, a cleaner moustache line
    s.rect("head", "front", 1, 6, 6, 7, hair[1])
    s.rect("head", "front", 2, 6, 5, 6, hair[0])
    s.rect("head", "front", 3, 7, 4, 7, hair[2])
    for f in ("right", "left"):
        s.rect("head", f, 0, 6, 2, 7, hair[1])
    s.dot("head", "left", 2, 5, AZURE[3], glow=True)
    undershirt(s, [hexc("1c2236"), hexc("26304a"), hexc("34405e")])
    s.dot("body", "front", 5, 2, AZURE[4], glow=True)
    return s.finish()


def tailor():
    """Warm and quick: chestnut hair in a high knot with a needle through it, round spectacles."""
    s = Skin(slim=True)
    skin = [hexc("c78a6a"), hexc("e4ae8c"), hexc("f2c9ab")]
    hair = [hexc("4a2718"), hexc("6b3a22"), hexc("8c5030"), hexc("b06e44")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    s.rect("head", "front", 0, 2, 1, 2, hair[1])
    s.rect("head", "front", 6, 2, 7, 3, hair[1])
    s.rect("head", "top", 2, 2, 5, 5, hair[2])
    eyes(s, hexc("5c8a3c"), lash=hexc("2a1810"))
    # spectacles: brass rims round each eye
    rim = hexc("c9a24a")
    for x in (0, 3, 4, 7):
        s.dot("head", "front", x, 4, rim)
    s.rect("head", "front", 1, 3, 2, 3, rim)
    s.rect("head", "front", 5, 3, 6, 3, rim)
    s.dot("head", "front", 3, 5, skin[0])
    s.rect("head", "front", 3, 6, 4, 6, hexc("b5655a"))
    # hat layer: the knot on top with a silver needle
    s.rect("hat", "top", 2, 2, 5, 5, hair[2])
    s.rect("hat", "top", 3, 3, 4, 4, hair[3])
    s.rect("hat", "back", 2, 0, 5, 1, hair[1])
    s.rect("hat", "right", 2, 0, 6, 0, hexc("dfe6ee"))
    undershirt(s, [hexc("5a3a52"), hexc("74506a"), hexc("8e6884")])
    s.rect("body", "front", 0, 8, 7, 8, hexc("c9a24a"))            # measuring tape at the waist
    return s.finish()


def archivist():
    """Old and gentle: shaved head with a faint rune tattoo, a long white beard tied once."""
    s = Skin()
    skin = [hexc("8a5a3e"), hexc("a8714f"), hexc("c28b67")]
    beard = [hexc("b8b4aa"), hexc("dcd8ce"), hexc("f2efe8")]
    head_base(s, skin, [skin[0], skin[1], skin[2], skin[2]])
    s.rect("head", "top", 3, 2, 4, 5, hexc("6fb8c8"), glow=True)    # rune line over the crown
    s.dot("head", "top", 2, 3, hexc("6fb8c8"), glow=True)
    s.dot("head", "top", 5, 4, hexc("6fb8c8"), glow=True)
    eyes(s, hexc("9a7a3a"), brow=beard[1], y=4)
    s.dot("head", "front", 3, 5, skin[0])
    s.rect("head", "front", 1, 6, 6, 7, beard[1])
    s.rect("head", "front", 2, 5, 5, 5, beard[0])
    for f in ("right", "left"):
        s.rect("head", f, 0, 5, 1, 7, beard[1])
    # hat layer: the beard hangs below the chin, tied with an azure cord
    s.rect("hat", "front", 2, 7, 5, 7, beard[1])
    undershirt(s, [hexc("3e3424"), hexc("54472f"), hexc("6c5c3e")])
    for y in range(0, 5):
        s.rect("body", "front", 2, y, 5, y, beard[1 if y < 3 else 0])
    s.rect("body", "front", 3, 2, 4, 2, AZURE[2])
    s.rect("body", "front", 3, 5, 4, 5, beard[0])
    return s.finish()


def candidate():
    """A young exam candidate: short black hair, an azure headband with the candidate's knot."""
    s = Skin()
    skin = [hexc("c8956d"), hexc("e3b088"), hexc("f1c7a3")]
    hair = [hexc("151418"), hexc("232128"), hexc("34313b"), hexc("4a4654")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    s.dot("head", "front", 2, 2, hair[1])
    s.dot("head", "front", 5, 2, hair[1])
    s.rect("head", "top", 1, 1, 6, 6, hair[2])
    eyes(s, hexc("6b4a2e"), brow=hair[0])
    s.dot("head", "front", 3, 5, skin[0])
    s.rect("head", "front", 3, 6, 4, 6, hexc("b06a5e"))
    for f in ("front", "right", "back", "left"):
        s.rect("hat", f, 0, 2, 7, 2, AZURE[2])
    s.rect("hat", "back", 3, 3, 4, 4, AZURE[2])
    s.dot("hat", "front", 3, 2, AZURE[3], glow=True)
    undershirt(s, [hexc("2f4a3a"), hexc("3e604c"), hexc("52785f")])
    return s.finish()


def rift_magus():
    """The Rift Magus: a smooth porcelain mask split by a glowing rift, dark hood-hair, violet undercloth."""
    s = Skin()
    mask = [hexc("b9b2c4"), hexc("d9d3e2"), hexc("f1edf6")]
    hood = [hexc("120c1a"), hexc("1e1429"), hexc("2c1f3b"), hexc("3d2c52")]
    rift = hexc("c07bff")
    head_base(s, mask, hood)
    s.rect("head", "front", 0, 0, 7, 0, hood[1])
    s.rect("head", "front", 1, 1, 6, 6, mask[1])
    s.rect("head", "front", 1, 1, 6, 1, mask[2])
    s.rect("head", "front", 1, 4, 2, 4, hood[0])        # eye slits
    s.rect("head", "front", 5, 4, 6, 4, hood[0])
    for x, y in ((4, 1), (4, 2), (3, 3), (4, 4), (3, 5), (4, 6), (4, 7)):
        s.dot("head", "front", x, y, rift, glow=True)
    s.dot("head", "front", 1, 4, rift, glow=True)
    s.dot("head", "front", 6, 4, rift, glow=True)
    for f in ("front", "right", "back", "left"):
        s.rect("hat", f, 0, 0, 7, 0, hood[2])
    s.rect("hat", "top", 0, 0, 7, 7, hood[2])
    undershirt(s, [hexc("2a1a3c"), hexc("3a2652"), hexc("4e3570")])
    for side in "rl":
        a = "rarm" if side == "r" else "larm"
        s.band(a, 10, 11, mask[0])                       # pale gloved hands
        s.rect(a, "bottom", 0, 0, 3, 3, mask[0])
    return s.finish()


def spellblade():
    """Duskborn Spellblade: our Dusk Blade skin, cooled to violet, with hex runes along the arms."""
    base = Image.open(ROOT / "entity" / "dusk_blade.png").convert("RGBA")
    px = base.load()
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (min(255, int(r * 0.8 + b * 0.25)), int(g * 0.75), min(255, int(b * 1.15 + r * 0.1)), a)
    rune = hexc("b06cff")
    for (u, v) in ((44, 22), (44, 25), (45, 28), (36, 54), (36, 57), (37, 60)):
        px[u, v] = rune
    return base


def charter():
    """A rolled azure charter with a lapis seal and a tiny tower stamp."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    paper = [hexc("b8aa88"), hexc("d8cba6"), hexc("efe5c6")]
    for i in range(11):
        x, y = 3 + i, 12 - i
        for d in range(-1, 2):
            px[x + d, y] = paper[1 + (d < 0)] if d else paper[1]
        px[x + 1, y] = paper[0]
    for x, y in ((2, 13), (3, 13), (2, 12), (13, 2), (14, 2), (14, 3)):
        px[x, y] = paper[0]
    for x, y in ((7, 9), (8, 8), (9, 7)):
        px[x, y] = AZURE[2]
    for x, y in ((7, 8), (8, 9), (8, 7), (9, 8)):
        px[x, y] = AZURE[1]
    px[8, 8] = AZURE[3]
    # tower stamp
    for y in range(4, 7):
        px[11, y] = AZURE[1]
    px[11, 3] = AZURE[3]
    return im


def workbench():
    """Top: a dark slab with a chalk binding circle and a page; sides: spruce with a shard drawer; legs."""
    dark = [hexc("2a2622"), hexc("3a342e"), hexc("4a423a")]
    spruce = [hexc("4a3220"), hexc("5e4029"), hexc("745034"), hexc("8a6240")]
    top = Image.new("RGBA", (16, 16))
    t = top.load()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            t[x, y] = spruce[1] if edge else dark[(x * 7 + y * 3) % 5 == 0 and 2 or 1]
    import math
    for a in range(48):
        r = 5.2
        x = round(8 + r * math.cos(a / 48 * 2 * math.pi) - 0.5)
        y = round(8 + r * math.sin(a / 48 * 2 * math.pi) - 0.5)
        t[x, y] = hexc("cfe9f2")
    for x, y in ((7, 5), (8, 5), (5, 8), (10, 7), (7, 10), (8, 10)):
        t[x, y] = AZURE[3]
    for y in range(6, 10):
        for x in range(6, 10):
            t[x, y] = hexc("e8dfc4")
    t[7, 7] = t[8, 8] = hexc("5c5040")
    side = Image.new("RGBA", (16, 16))
    sd = side.load()
    for y in range(16):
        for x in range(16):
            sd[x, y] = spruce[2] if y % 5 == 0 else spruce[1 + ((x * 3 + y) % 7 == 0)]
    for y in range(6, 10):
        for x in range(5, 11):
            sd[x, y] = spruce[0] if y in (6, 9) or x in (5, 10) else spruce[3]
    sd[7, 8] = sd[8, 8] = AZURE[3]
    leg = Image.new("RGBA", (16, 16))
    lg = leg.load()
    for y in range(16):
        for x in range(16):
            lg[x, y] = spruce[(x + (y // 4)) % 3 + (1 if x % 4 == 0 else 0)]
    return top, side, leg


def main():
    out = ROOT / "entity" / "spire"
    for name, fn in (("examiner", examiner), ("tailor", tailor), ("archivist", archivist), ("candidate", candidate)):
        save(fn(), out / f"{name}.png")
    save(charter(), ROOT / "item" / "spire_charter.png")
    save(rift_magus(), ROOT / "entity" / "rift_magus.png")
    save(spellblade(), ROOT / "entity" / "duskborn_spellblade.png")
    top, side, leg = workbench()
    save(top, ROOT / "block" / "skill_workbench_top.png")
    save(side, ROOT / "block" / "skill_workbench_side.png")
    save(leg, ROOT / "block" / "skill_workbench_leg.png")


if __name__ == "__main__":
    main()
