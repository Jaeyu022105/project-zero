"""Blocky 3D wands and staffs, one design per element (owner, 2026-12-06: "possibly blocky 3d staffs
and wands", "everything unique and cool"). Our own designs, built from cubes like a block model.

Writes, under assets/projectzero:
  textures/item/catalyst/<style>.png   a 16x16 parts sheet (wood, bands, gem, head materials)
  models/item/catalyst/<style>_staff.json and <style>_wand.json
and points the Apprentice Wand/Staff (by socketed core gem) and the test wands at them.

Designs (staff head; the wand carries a smaller copy):
  arcane    a silver collar holding a floating diamond and two orbiting rune studs
  sun       a gold sunburst: eight rays around a blazing gem
  frost     a cluster of ice spikes leaning outward
  storm     a copper fork with a lightning gem crackling between the prongs
  hex       a black crook hooked over, an eye gem hanging from the hook
  soul      an iron lantern cage around a teal soul flame
  blight    a gnarled branch crowned with a wide mushroom cap and leaves
  geomancy  a hewn stone block with two chunks orbiting it
  apprentice  plain oak and brass with a small blue gem (the starter look)

Run from the repo root: python tools/textures/catalyst_models.py
"""
import json
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero")
TEX = os.path.join(ROOT, "textures", "item", "catalyst")
MOD = os.path.join(ROOT, "models", "item")
os.makedirs(TEX, exist_ok=True)
os.makedirs(os.path.join(MOD, "catalyst"), exist_ok=True)

# Swatch slots on the 16x16 sheet: (column, row) of a 4x4 block.
SLOTS = {"shaft": (0, 0), "shaft2": (1, 0), "band": (2, 0), "band2": (3, 0),
         "gem": (0, 1), "gem2": (1, 1), "acc": (2, 1), "acc2": (3, 1),
         "head": (0, 2), "head2": (1, 2), "leaf": (2, 2), "dark": (3, 2),
         "glow": (0, 3), "trim": (1, 3)}

PALETTES = {
    "apprentice": dict(shaft=0x8A6239, shaft2=0x6E4B2A, band=0xC9A24A, band2=0x8F6E2C, gem=0x9FE6FF, gem2=0x4FB8E8,
                       acc=0xD8C9A0, acc2=0xA8946A, head=0xC9A24A, head2=0x8F6E2C, leaf=0x7FAE4A, dark=0x3A2A1A, glow=0xE8FBFF, trim=0xE0C070),
    "arcane": dict(shaft=0x4A3424, shaft2=0x34241A, band=0xD6DCE6, band2=0x8E98A8, gem=0xBFF0FF, gem2=0x5CC8F0,
                   acc=0xFFFFFF, acc2=0x9FD8F0, head=0xC8D0DC, head2=0x7A8494, leaf=0x7FD8FF, dark=0x22202A, glow=0xF4FDFF, trim=0x7FD8FF),
    "sun": dict(shaft=0x7A3B1E, shaft2=0x5A2A14, band=0xF2C23C, band2=0xB8861E, gem=0xFFE27A, gem2=0xFF8A1E,
                acc=0xFF5A1E, acc2=0xC8361A, head=0xF7CF4A, head2=0xC48A1C, leaf=0xFFB347, dark=0x3A1A0A, glow=0xFFF6D0, trim=0xFF9A2E),
    "frost": dict(shaft=0xB8C6D2, shaft2=0x8A9CAE, band=0xE6EEF6, band2=0x9AAABC, gem=0xDDF6FF, gem2=0x7CC8FF,
                  acc=0xFFFFFF, acc2=0xB4E2FF, head=0xA8DCFF, head2=0x6AB4EC, leaf=0xEAF8FF, dark=0x3A4E66, glow=0xF0FBFF, trim=0x7CC8FF),
    "storm": dict(shaft=0x3A4250, shaft2=0x2A303A, band=0xC8723A, band2=0x4E9E8A, gem=0xEEF4FF, gem2=0x9AB6FF,
                  acc=0xFFF7B0, acc2=0x6A88E0, head=0xD08048, head2=0x5AAE98, leaf=0x9AB6FF, dark=0x1E222A, glow=0xFFFDE0, trim=0x9AB6FF),
    "hex": dict(shaft=0x1E1824, shaft2=0x120E16, band=0x5A5462, band2=0x36323C, gem=0xD8A8FF, gem2=0x7A2BC8,
                acc=0xE8E0C8, acc2=0xA89C80, head=0x2A2230, head2=0x16121A, leaf=0x6E2BB8, dark=0x0A080C, glow=0xE3B6FF, trim=0xB06CFF),
    "soul": dict(shaft=0xD8D0BC, shaft2=0xA89E88, band=0x4A5A5E, band2=0x2E3A3E, gem=0xC8FFF4, gem2=0x3FE0C5,
                 acc=0x5A6A70, acc2=0x3A464A, head=0x3E4A4E, head2=0x262E32, leaf=0x8FFFE8, dark=0x161C1E, glow=0xE9FFFB, trim=0x3FE0C5),
    "blight": dict(shaft=0x5A4A2A, shaft2=0x3E3420, band=0x5E7A34, band2=0x3E5420, gem=0xD8FF8A, gem2=0x6BBF3A,
                   acc=0xA8342A, acc2=0x7A2018, head=0xB84A3A, head2=0x8A3024, leaf=0x6BBF3A, dark=0x2A2414, glow=0xEFFFC2, trim=0xE8DCC0),
    "geomancy": dict(shaft=0x8A6A44, shaft2=0x6A4E30, band=0xB87A44, band2=0x8A5A30, gem=0xFFC86A, gem2=0xD08A2A,
                     acc=0x9A9890, acc2=0x6E6C66, head=0x8E8C86, head2=0x5E5C58, leaf=0x7A9A4A, dark=0x3A3834, glow=0xF4E8C8, trim=0xC8A060),
}


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def shade(c, k):
    return tuple(max(0, min(255, int(x * k))) for x in c)


def sheet(style):
    pal = PALETTES[style]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(hash(style) & 0xFFFF)
    for name, (cx, cy) in SLOTS.items():
        base = rgb(pal[name])
        for y in range(4):
            for x in range(4):
                k = 1.0 + rnd.uniform(-0.06, 0.06)
                if x == 0 or y == 0:
                    k += 0.12            # lit top-left edge: reads as a bevel
                if x == 3 or y == 3:
                    k -= 0.14
                if name in ("gem", "glow") and (x, y) == (1, 1):
                    k = 1.35             # a glint
                px[cx * 4 + x, cy * 4 + y] = shade(base, k) + (255,)
    return img


def box(frm, to, part, rot=None, glow=False):
    """A cube with every face showing the part's swatch. rot = (axis, angle, origin)."""
    cx, cy = SLOTS[part]
    uv = [cx * 4, cy * 4, cx * 4 + 4, cy * 4 + 4]
    e = {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to],
         "faces": {f: {"uv": uv, "texture": "#parts"} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        axis, angle, origin = rot
        e["rotation"] = {"angle": angle, "axis": axis, "origin": [round(v, 3) for v in origin]}
    if glow:
        # Gems glow in the dark: Forge reads light per face.
        for face in e["faces"].values():
            face["forge_data"] = {"block_light": 15, "sky_light": 15}
        e["shade"] = False
    return e


class Builder:
    """Places head parts given in local units (x, z around the shaft axis; y up from the head base)."""

    def __init__(self, base_y, s):
        self.base_y, self.s, self.out = base_y, s, []

    def p(self, x, y, z):
        return [8 + x * self.s, self.base_y + y * self.s, 8 + z * self.s]

    def add(self, frm, to, part, rot=None, glow=False):
        f, t = self.p(*frm), self.p(*to)
        r = None
        if rot:
            axis, angle, origin = rot
            r = (axis, angle, self.p(*origin))
        self.out.append(box(f, t, part, r, glow))


def head(style, b):
    """Each element's head design, in local units (1 = one model pixel on the staff)."""
    collar = lambda w=1.5, h=1.5, part="band": b.add((-w, 0, -w), (w, h, w), part)
    if style in ("arcane", "apprentice"):
        collar()
        b.add((-0.5, 1.5, -0.5), (0.5, 3, 0.5), "band2")
        gem = 1.6 if style == "arcane" else 1.1
        b.add((-gem / 2, 3.6, -gem / 2), (gem / 2, 3.6 + gem * 1.6, gem / 2), "gem", ("y", 45, (0, 4, 0)), glow=True)
        if style == "arcane":
            for x, z in ((-2.6, 0), (2.6, 0)):
                b.add((x - 0.4, 4.4, z - 0.4), (x + 0.4, 5.2, z + 0.4), "acc", glow=True)
            b.add((-2.2, 7.2, -0.3), (2.2, 7.6, 0.3), "band")
    elif style == "sun":
        collar(1.6, 1.2)
        b.add((-1.2, 3.2, -0.6), (1.2, 5.6, 0.6), "gem", glow=True)
        cy = 4.4
        for angle, ln in ((0, 4.5), (45, 3.6), (-45, 3.6)):
            b.add((-0.35, cy - ln, -0.3), (0.35, cy + ln, 0.3), "head", ("z", angle, (0, cy, 0)))
        b.add((-4.5, cy - 0.35, -0.3), (4.5, cy + 0.35, 0.3), "head")
        b.add((-1.6, 1.2, -0.5), (1.6, 2.0, 0.5), "head2")
        for x in (-4.6, 4.2):
            b.add((x, cy - 0.3, -0.25), (x + 0.4, cy + 0.3, 0.25), "acc", glow=True)
    elif style == "frost":
        collar(1.4, 1.0)
        b.add((-0.8, 1.0, -0.8), (0.8, 8.5, 0.8), "head", ("y", 45, (0, 4, 0)))
        b.add((-0.3, 8.5, -0.3), (0.3, 9.4, 0.3), "glow", glow=True)
        for angle, x in ((22.5, -1.4), (-22.5, 1.4)):
            b.add((x - 0.6, 0.8, -0.6), (x + 0.6, 5.8, 0.6), "head2", ("z", angle, (x, 1, 0)))
        b.add((-0.5, 0.8, 0.6), (0.5, 4.6, 1.6), "head2", ("x", 22.5, (0, 1, 1)))
        b.add((-0.5, 0.8, -1.6), (0.5, 4.2, -0.6), "acc", ("x", -22.5, (0, 1, -1)))
        b.add((-0.5, 3.0, -0.5), (0.5, 4.0, 0.5), "gem", glow=True)
    elif style == "storm":
        collar(1.2, 1.0)
        b.add((-3.2, 1.0, -0.5), (3.2, 2.0, 0.5), "head")
        for x in (-3.2, 2.2):
            b.add((x, 2.0, -0.5), (x + 1.0, 7.5, 0.5), "head")
            b.add((x + 0.2, 7.5, -0.3), (x + 0.8, 8.6, 0.3), "head2")
        # The crackling gem: a zigzag of glowing bits between the prongs.
        b.add((-0.6, 2.6, -0.35), (0.6, 3.6, 0.35), "gem", glow=True)
        b.add((-0.2, 3.6, -0.25), (0.9, 4.4, 0.25), "glow", glow=True)
        b.add((-0.9, 4.4, -0.25), (0.2, 5.2, 0.25), "glow", glow=True)
        b.add((-0.2, 5.2, -0.25), (0.9, 6.0, 0.25), "glow", glow=True)
        b.add((-0.5, 6.0, -0.35), (0.5, 6.8, 0.35), "gem2", glow=True)
    elif style == "hex":
        collar(1.1, 1.2, "band2")
        b.add((-0.7, 1.2, -0.7), (0.7, 8.0, 0.7), "head")
        b.add((-0.7, 6.8, -0.7), (4.2, 8.2, 0.7), "head")
        b.add((3.0, 4.6, -0.7), (4.4, 6.8, 0.7), "head")
        b.add((3.4, 4.0, -0.5), (4.2, 4.6, 0.5), "head2")
        for y in (2.5, 4.5):
            b.add((-1.1, y, -0.35), (-0.7, y + 0.7, 0.35), "acc")
        b.add((3.3, 2.0, -0.6), (4.3, 3.4, 0.6), "gem", glow=True)
        b.add((3.6, 2.4, -0.7), (4.0, 3.0, 0.7), "dark")
        b.add((3.7, 3.4, -0.1), (3.9, 4.0, 0.1), "band")
    elif style == "soul":
        collar(1.3, 1.0)
        b.add((-2.0, 1.0, -2.0), (2.0, 1.8, 2.0), "head")
        b.add((-2.0, 6.6, -2.0), (2.0, 7.4, 2.0), "head")
        b.add((-1.0, 7.4, -1.0), (1.0, 8.2, 1.0), "head2")
        b.add((-0.3, 8.2, -0.3), (0.3, 9.2, 0.3), "band")
        for x, z in ((-2, -2), (1.4, -2), (-2, 1.4), (1.4, 1.4)):
            b.add((x, 1.8, z), (x + 0.6, 6.6, z + 0.6), "head2")
        b.add((-1.1, 2.6, -1.1), (1.1, 5.4, 1.1), "gem", glow=True)
        b.add((-0.5, 5.4, -0.5), (0.5, 6.2, 0.5), "glow", glow=True)
    elif style == "blight":
        b.add((-0.8, 0, -0.8), (0.8, 2.5, 0.8), "shaft")
        b.add((-0.2, 2.5, -0.8), (1.4, 4.6, 0.8), "shaft2")
        b.add((-0.9, 4.6, -0.7), (0.7, 6.4, 0.7), "shaft")
        b.add((1.0, 3.0, -0.4), (2.6, 3.8, 0.4), "shaft2")
        b.add((2.2, 3.4, -0.6), (3.2, 4.2, 0.6), "leaf")
        b.add((-2.6, 2.0, -0.5), (-0.8, 2.8, 0.5), "leaf")
        b.add((-3.6, 6.4, -3.6), (3.6, 7.6, 3.6), "head")
        b.add((-2.6, 7.6, -2.6), (2.6, 8.4, 2.6), "head2")
        for x, z in ((-2.2, -1.0), (1.2, 1.6), (0.4, -2.4)):
            b.add((x, 7.6, z), (x + 0.8, 8.0, z + 0.8), "trim")
        b.add((-0.5, 5.2, -0.5), (0.5, 6.2, 0.5), "gem", glow=True)
    elif style == "geomancy":
        collar(1.4, 1.0)
        b.add((-2.4, 1.0, -2.4), (2.4, 5.8, 2.4), "head", ("y", 22.5, (0, 3, 0)))
        b.add((-1.6, 5.8, -1.6), (1.6, 6.6, 1.6), "head2", ("y", 22.5, (0, 3, 0)))
        b.add((-0.7, 2.6, -2.6), (0.7, 4.2, -2.3), "gem", ("y", 22.5, (0, 3, 0)), glow=True)
        b.add((3.4, 6.4, -0.6), (4.6, 7.6, 0.6), "acc", ("z", 22.5, (4, 7, 0)))
        b.add((-4.4, 2.6, -0.5), (-3.4, 3.6, 0.5), "acc2", ("z", -22.5, (-4, 3, 0)))


def catalyst(style, staff):
    out = []
    if staff:
        # Shaft from y -8 to 20, a grip wrap and a pommel, then the head at 1.25 scale (tops out under 32).
        out.append(box((7.25, -8, 7.25), (8.75, 20, 8.75), "shaft"))
        out.append(box((7.0, 3, 7.0), (9.0, 7, 9.0), "shaft2"))
        out.append(box((6.9, 7, 6.9), (9.1, 7.6, 9.1), "band2"))
        out.append(box((6.75, -8.5, 6.75), (9.25, -7.2, 9.25), "band"))
        out.append(box((7.0, 15.0, 7.0), (9.0, 15.6, 9.0), "band"))
        b = Builder(20, 1.25)
    else:
        # Wand: a short thin rod with a grip, the head at 0.55 scale.
        out.append(box((7.5, -2, 7.5), (8.5, 10, 8.5), "shaft"))
        out.append(box((7.3, -2, 7.3), (8.7, 3, 8.7), "shaft2"))
        out.append(box((7.2, 3, 7.2), (8.8, 3.5, 8.8), "band"))
        b = Builder(10, 0.55)
    head(style, b)
    out.extend(b.out)
    # The game negates y and z for the left hand, so the left entries carry opposite signs: both hands then hold
    # the same side (a hex staff's hook) forward.
    if staff:
        display = {
            "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 1.5, 1.0], "scale": [0.9, 0.9, 0.9]},
            "thirdperson_lefthand": {"rotation": [0, -90, 0], "translation": [0, 1.5, 1.0], "scale": [0.9, 0.9, 0.9]},
            "firstperson_righthand": {"rotation": [0, 90, 12], "translation": [1.5, 0.5, 0], "scale": [0.6, 0.6, 0.6]},
            "firstperson_lefthand": {"rotation": [0, -90, -12], "translation": [1.5, 0.5, 0], "scale": [0.6, 0.6, 0.6]},
            "gui": {"rotation": [0, 0, -45], "translation": [0.5, 0.5, 0], "scale": [0.42, 0.42, 0.42]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
            "fixed": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
            "head": {"rotation": [0, 0, 0], "translation": [0, 8, 0], "scale": [0.6, 0.6, 0.6]},
        }
    else:
        display = {
            "thirdperson_righthand": {"rotation": [-20, 90, 0], "translation": [0, 3.0, 1.5], "scale": [0.9, 0.9, 0.9]},
            "thirdperson_lefthand": {"rotation": [-20, -90, 0], "translation": [0, 3.0, 1.5], "scale": [0.9, 0.9, 0.9]},
            "firstperson_righthand": {"rotation": [0, 90, 20], "translation": [1.5, 2.5, 0], "scale": [0.8, 0.8, 0.8]},
            "firstperson_lefthand": {"rotation": [0, -90, -20], "translation": [1.5, 2.5, 0], "scale": [0.8, 0.8, 0.8]},
            "gui": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "fixed": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
        }
    return {"credit": "Project Zero, our own design", "texture_size": [16, 16],
            "textures": {"parts": f"projectzero:item/catalyst/{style}", "particle": f"projectzero:item/catalyst/{style}"},
            "elements": out, "display": display}


ELEMENTS = ["arcane", "sun", "frost", "storm", "hex", "soul", "blight", "geomancy"]


def write(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def overrides(kind):
    # projectzero:core = (element ordinal + 1) / 10 for a socketed core gem, 0 for none (ClientModEvents).
    return [{"predicate": {"projectzero:core": (i + 1) / 10 - 0.01}, "model": f"projectzero:item/catalyst/{e}_{kind}"}
            for i, e in enumerate(ELEMENTS)]


def main():
    for style in ["apprentice"] + ELEMENTS:
        sheet(style).save(os.path.join(TEX, f"{style}.png"))
        for kind, staff in (("staff", True), ("wand", False)):
            write(os.path.join(MOD, "catalyst", f"{style}_{kind}.json"), catalyst(style, staff))
    for kind in ("wand", "staff"):
        write(os.path.join(MOD, f"apprentice_{kind}.json"),
              {"parent": f"projectzero:item/catalyst/apprentice_{kind}", "overrides": overrides(kind)})
    for e in ELEMENTS:
        write(os.path.join(MOD, f"test_wand_{e}.json"), {"parent": f"projectzero:item/catalyst/{e}_wand"})
    print("catalyst models written")


if __name__ == "__main__":
    main()
