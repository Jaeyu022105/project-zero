"""Draw the Hunter Association staff skins (64x64, player skin layout).

Six original characters for the Frontier Office (DESIGN-DOCUMENT §16c):
receptionist (slim arms), quest clerk, appraiser, and three lounge hunters.
The staff share the Association uniform: deep navy, cyan System trim, a silver crest.

Run from the repo root:  python tools/textures/association_npcs.py [--preview out.png]
"""
from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image

from pz_art import save

OUT = Path("src/main/resources/assets/projectzero/textures/entity/association")

# ---------------------------------------------------------------- skin layout

FACES = ("top", "bottom", "right", "front", "left", "back")


def box(u, v, w, h, d):
    """Face rectangles (x, y, w, h) of a model box unwrapped at (u, v)."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
    }


def parts(slim):
    aw = 3 if slim else 4
    return {
        "head": box(0, 0, 8, 8, 8), "hat": box(32, 0, 8, 8, 8),
        "body": box(16, 16, 8, 12, 4), "jacket": box(16, 32, 8, 12, 4),
        "rarm": box(40, 16, aw, 12, 4), "rsleeve": box(40, 32, aw, 12, 4),
        "larm": box(32, 48, aw, 12, 4), "lsleeve": box(48, 48, aw, 12, 4),
        "rleg": box(0, 16, 4, 12, 4), "rpant": box(0, 32, 4, 12, 4),
        "lleg": box(16, 48, 4, 12, 4), "lpant": box(0, 48, 4, 12, 4),
    }


# One top-left light: lit top, the character's right side faces the light when seen from the front.
FACE_LIGHT = {"top": 1.10, "front": 1.0, "right": 0.94, "left": 0.84, "back": 0.88, "bottom": 0.74}
SIDES = ("front", "right", "back", "left")


def hexc(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def mul(c, k):
    return (min(255, round(c[0] * k)), min(255, round(c[1] * k)), min(255, round(c[2] * k)), c[3])


class Skin:
    def __init__(self, slim=False):
        self.slim = slim
        self.aw = 3 if slim else 4
        self.p = parts(slim)
        self.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.px = self.im.load()
        self.glow = set()     # pixels that must not be shaded (emissive-looking marks)

    # -- primitives (local face coordinates, inclusive rectangles)
    def dot(self, part, face, x, y, c, glow=False):
        fx, fy, fw, fh = self.p[part][face]
        if 0 <= x < fw and 0 <= y < fh:
            self.px[fx + x, fy + y] = c
            if glow:
                self.glow.add((fx + x, fy + y))

    def rect(self, part, face, x0, y0, x1, y1, c, glow=False):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.dot(part, face, x, y, c, glow)

    def size(self, part, face):
        return self.p[part][face][2:]

    def fill(self, part, c, faces=FACES):
        for f in faces:
            w, h = self.size(part, f)
            self.rect(part, f, 0, 0, w - 1, h - 1, c)

    def band(self, part, y0, y1, c, faces=SIDES):
        """Paint rows y0..y1 all the way round a limb or the torso."""
        for f in faces:
            w, _ = self.size(part, f)
            self.rect(part, f, 0, y0, w - 1, y1, c)

    def clear(self, part):
        for f in FACES:
            fx, fy, fw, fh = self.p[part][f]
            for y in range(fy, fy + fh):
                for x in range(fx, fx + fw):
                    self.px[x, y] = (0, 0, 0, 0)

    def finish(self):
        """Apply the face lighting and a soft top-to-bottom falloff on side faces."""
        for part in self.p.values():
            for f, (fx, fy, fw, fh) in part.items():
                for y in range(fy, fy + fh):
                    k = FACE_LIGHT[f]
                    if f in SIDES and fh > 4:
                        k *= 1.03 - 0.07 * (y - fy) / (fh - 1)
                    for x in range(fx, fx + fw):
                        c = self.px[x, y]
                        if c[3] and (x, y) not in self.glow:
                            self.px[x, y] = mul(c, k)
        return self.im


# ---------------------------------------------------------------- shared pieces

NAVY = [hexc("101a2c"), hexc("17243b"), hexc("1f304d"), hexc("2c4266"), hexc("3d5884")]
CYAN = [hexc("1d6f91"), hexc("2aa6d4"), hexc("3fd0ff"), hexc("b8f3ff")]
SILVER = [hexc("8a97a6"), hexc("c8d4e0"), hexc("eef3f8")]
SHIRT = [hexc("b9c1cb"), hexc("dfe4ea"), hexc("f4f6f8")]
BOOT_BLACK = [hexc("15151b"), hexc("23232c"), hexc("363643")]


def head_base(s, skin, hair):
    """Skin on every head face, then hair over the top, back and upper sides."""
    s.fill("head", skin[1])
    s.fill("head", hair[1], ("top",))
    s.rect("head", "back", 0, 0, 7, 7, hair[1])
    for f in ("right", "left"):
        s.rect("head", f, 0, 0, 7, 2, hair[1])
        s.rect("head", f, 4, 3, 7, 5, hair[1])     # hair behind the ear
        s.dot("head", f, 3, 4, skin[0])           # ear shadow
    s.rect("head", "bottom", 0, 0, 7, 7, skin[0])
    s.rect("head", "front", 0, 7, 7, 7, skin[1])
    s.rect("head", "front", 1, 7, 6, 7, skin[0])  # jaw shadow under the chin


def eyes(s, iris, white=hexc("f2efe9"), pupil=hexc("1b1620"), y=4, lash=None, brow=None, gap_l=1, gap_r=5):
    s.dot("head", "front", gap_l, y, white)
    s.dot("head", "front", gap_l + 1, y, iris)
    s.dot("head", "front", gap_r, y, iris)
    s.dot("head", "front", gap_r + 1, y, white)
    if pupil:
        s.dot("head", "front", gap_l + 1, y, mul(iris, 0.78))
        s.dot("head", "front", gap_r, y, mul(iris, 0.78))
    if lash:
        s.rect("head", "front", gap_l, y - 1, gap_l + 1, y - 1, lash)
        s.rect("head", "front", gap_r, y - 1, gap_r + 1, y - 1, lash)
    if brow:
        s.rect("head", "front", gap_l, y - 1, gap_l + 1, y - 1, brow)
        s.rect("head", "front", gap_r, y - 1, gap_r + 1, y - 1, brow)


def arm(s, side, sleeve, cuff, hand, sleeve_end=8, cuff_rows=1):
    a = "rarm" if side == "r" else "larm"
    s.fill(a, sleeve)
    s.band(a, sleeve_end, sleeve_end + cuff_rows - 1, cuff)
    s.band(a, sleeve_end + cuff_rows, 11, hand)
    s.rect(a, "bottom", 0, 0, s.aw - 1, 3, hand)


def leg(s, side, cloth, shoe, shoe_from=9, sole=None):
    l = "rleg" if side == "r" else "lleg"
    s.fill(l, cloth)
    s.band(l, shoe_from, 11, shoe)
    s.fill(l, sole or mul(shoe, 0.7), ("bottom",))
    s.rect(l, "front", 0, 11, 3, 11, sole or mul(shoe, 0.7))


def crest(s, part, face, x, y):
    """Association crest: a tiny silver shield with a cyan core."""
    s.dot(part, face, x, y, SILVER[2])
    s.dot(part, face, x + 1, y, SILVER[1])
    s.dot(part, face, x, y + 1, CYAN[2], glow=True)
    s.dot(part, face, x + 1, y + 1, SILVER[0])


def navy_coat(s, inner, lapel=CYAN[1], open_rows=4):
    """Association blazer on the torso: V opening down the middle, cyan piped lapels."""
    s.fill("body", NAVY[2])
    s.rect("body", "top", 0, 0, 7, 3, NAVY[3])
    for y in range(open_rows):
        w = max(0, 1 - y // 2)
        s.rect("body", "front", 3 - w, y, 4 + w, y, inner)
        s.dot("body", "front", 2 - w, y, lapel)
        s.dot("body", "front", 5 + w, y, lapel)
    s.rect("body", "front", 3, open_rows, 4, 11, NAVY[1])           # button line
    s.dot("body", "front", 3, open_rows + 1, SILVER[1])
    s.dot("body", "front", 3, open_rows + 4, SILVER[0])
    s.rect("body", "front", 0, 11, 7, 11, NAVY[1])                  # hem
    s.rect("body", "back", 3, 6, 4, 11, NAVY[1])                    # back seam
    s.rect("body", "back", 0, 0, 7, 0, NAVY[3])


# ---------------------------------------------------------------- the staff

def receptionist():
    """Calm first face of the office: teal-black bob with a low bun, ribbon bow, headset."""
    s = Skin(slim=True)
    skin = [hexc("c99677"), hexc("e8bd9c"), hexc("f5d4b8")]
    hair = [hexc("12262e"), hexc("1d3a46"), hexc("2c5767"), hexc("467d90")]
    head_base(s, skin, hair)
    # side-swept fringe: heavy on her right, thin on the left
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    s.rect("head", "front", 0, 2, 3, 2, hair[1])
    s.dot("head", "front", 0, 3, hair[1])
    s.dot("head", "front", 7, 2, hair[1])
    s.dot("head", "front", 7, 3, hair[0])
    s.rect("head", "front", 1, 0, 4, 0, hair[2])
    s.dot("head", "front", 2, 1, hair[3])
    s.rect("head", "top", 1, 1, 4, 3, hair[2])
    s.dot("head", "top", 2, 2, hair[3])
    for f in ("right", "left"):
        s.rect("head", f, 0, 3, 3, 3, hair[1])
        s.rect("head", f, 4, 3, 7, 6, hair[1])
        s.rect("head", f, 5, 6, 7, 6, hair[0])
    s.rect("head", "back", 0, 6, 7, 7, hair[0])
    s.rect("head", "back", 2, 1, 5, 2, hair[2])
    eyes(s, hexc("c88a34"), lash=hexc("2a1c1c"))
    s.dot("head", "front", 3, 5, skin[0])                       # nose
    s.rect("head", "front", 3, 6, 4, 6, hexc("c47466"))         # soft smile
    s.dot("head", "front", 1, 5, hexc("eba795"))                # blush
    s.dot("head", "front", 6, 5, hexc("eba795"))
    # hat layer: bun with a cyan pin, headset on her left ear
    s.rect("hat", "back", 2, 4, 5, 6, hair[1])
    s.rect("hat", "back", 3, 4, 4, 5, hair[2])
    s.dot("hat", "back", 5, 4, CYAN[2], glow=True)
    s.dot("hat", "back", 2, 6, hair[0])
    s.rect("hat", "bottom", 2, 6, 5, 7, hair[0])
    s.rect("hat", "left", 3, 3, 4, 5, NAVY[0])
    s.dot("hat", "left", 3, 4, CYAN[2], glow=True)
    s.rect("hat", "left", 4, 1, 4, 2, NAVY[1])                  # headband over the top
    s.rect("hat", "top", 7, 3, 7, 4, NAVY[1])
    s.dot("hat", "front", 7, 5, NAVY[1])                        # mic tip by the cheek
    s.dot("hat", "front", 7, 6, CYAN[1])

    navy_coat(s, SHIRT[1], open_rows=5)
    s.rect("body", "front", 2, 0, 5, 0, SHIRT[2])               # blouse collar
    s.rect("body", "front", 3, 1, 4, 1, CYAN[2])                # ribbon bow
    s.dot("body", "front", 2, 1, CYAN[1])
    s.dot("body", "front", 5, 1, CYAN[1])
    s.dot("body", "front", 3, 2, CYAN[0])
    crest(s, "body", "front", 5, 5)
    s.rect("body", "front", 1, 7, 6, 7, NAVY[0])                # fitted waist seam
    s.rect("body", "front", 0, 6, 0, 11, NAVY[3])
    # jacket layer: a short peplum flare over the hips
    for f in SIDES:
        w, _ = s.size("jacket", f)
        s.rect("jacket", f, 0, 8, w - 1, 9, NAVY[2])
        s.rect("jacket", f, 0, 9, w - 1, 9, CYAN[0])
    s.rect("jacket", "front", 3, 8, 4, 9, (0, 0, 0, 0))

    for side in "rl":
        arm(s, side, NAVY[2], SHIRT[2], skin[1], sleeve_end=9)
        a = "rarm" if side == "r" else "larm"
        s.band(a, 8, 8, CYAN[1])
        s.rect(a, "top", 0, 0, 2, 3, NAVY[3])
    s.dot("larm", "front", 1, 4, SILVER[1])                     # Association armband pin
    for side in "rl":
        l = "rleg" if side == "r" else "lleg"
        leg(s, side, hexc("2a2733"), BOOT_BLACK[1], shoe_from=10)
        s.band(l, 0, 4, NAVY[2])                                # pencil skirt
        s.band(l, 4, 4, NAVY[1])
        s.rect(l, "front", 0, 9, 3, 9, hexc("33303d"))
        s.rect(l, "front", 1, 10, 2, 10, CYAN[0])               # strap shoes with cyan buckle
    s.rect("rleg", "front", 3, 0, 3, 4, NAVY[1])                # skirt slit shadow
    return s.finish()


def quest_clerk():
    """The stamp keeper: grey-streaked hair, round spectacles, green eyeshade, quill, ink-stained fingers."""
    s = Skin()
    skin = [hexc("b98160"), hexc("d7a47f"), hexc("e8bf9c")]
    hair = [hexc("43362b"), hexc("5e4c3d"), hexc("7d6a58"), hexc("a39c94")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    s.dot("head", "front", 0, 2, hair[1])
    s.dot("head", "front", 7, 2, hair[1])
    s.rect("head", "front", 1, 1, 2, 1, hair[3])                 # grey streak
    s.rect("head", "top", 1, 0, 2, 7, hair[3])
    for f in ("right", "left"):
        s.dot("head", f, 6, 2, hair[3])
        s.rect("head", f, 0, 3, 2, 3, skin[1])
    s.dot("head", "right", 7, 3, hair[3])
    # spectacles: round brass rims around the eyes, joined over the nose
    brass = hexc("b78a3a")
    eyes(s, hexc("5b7a8c"), y=4)
    for x0 in (0, 4):
        s.dot("head", "front", x0, 4, brass)
        s.dot("head", "front", x0 + 3, 4, brass)
        s.rect("head", "front", x0 + 1, 3, x0 + 2, 3, brass)
        s.rect("head", "front", x0 + 1, 5, x0 + 2, 5, mul(brass, 0.8))
    s.rect("head", "front", 3, 4, 4, 4, brass)
    s.dot("head", "front", 1, 4, hexc("e6ecef"))                 # lens glint
    s.rect("head", "front", 2, 6, 5, 6, hair[2])                 # neat moustache
    s.rect("head", "front", 3, 7, 4, 7, hexc("a4645a"))
    for f in ("right", "left"):
        s.rect("head", f, 1, 4, 3, 4, brass)                     # temple arms
    # hat layer: green eyeshade band with a translucent-looking visor and a quill behind the right ear
    shade_g = [hexc("1d4a33"), hexc("2a6a48"), hexc("3f8d62")]
    for f in SIDES:
        s.rect("hat", f, 0, 1, 7, 2, shade_g[0])
    s.rect("hat", "front", 0, 1, 7, 2, shade_g[2])
    s.rect("hat", "front", 0, 2, 7, 2, shade_g[1])
    s.rect("hat", "front", 1, 1, 2, 1, hexc("6fb88e"))
    s.rect("hat", "top", 0, 7, 7, 7, shade_g[1])
    s.rect("hat", "right", 3, 0, 3, 4, hexc("efe6d2"))           # quill shaft
    s.dot("hat", "right", 4, 0, hexc("d9cfb8"))
    s.dot("hat", "right", 2, 1, hexc("d9cfb8"))
    s.dot("hat", "right", 3, 5, hexc("1f2a4a"))                  # inked nib

    # white shirt, brown waistcoat, Association armband, red sleeve garters
    vest = [hexc("3a271c"), hexc("4f3626"), hexc("664632")]
    s.fill("body", SHIRT[1])
    s.rect("body", "front", 0, 2, 7, 11, vest[1])
    s.rect("body", "front", 3, 2, 4, 5, SHIRT[1])
    s.rect("body", "front", 3, 0, 4, 1, hexc("7a2a2e"))          # bow tie
    s.dot("body", "front", 2, 0, hexc("5e1f23"))
    s.dot("body", "front", 5, 0, hexc("5e1f23"))
    s.rect("body", "front", 3, 6, 4, 11, vest[0])
    for y in (6, 8, 10):
        s.dot("body", "front", 4, y, hexc("d9b25c"))
    s.dot("body", "front", 1, 4, vest[2])                        # pocket and watch chain
    s.rect("body", "front", 1, 5, 2, 5, hexc("c9a24f"))
    for f in ("back", "right", "left"):
        w, _ = s.size("body", f)
        s.rect("body", f, 0, 2, w - 1, 11, vest[0] if f == "back" else vest[1])
    s.rect("body", "back", 1, 7, 6, 7, vest[2])                  # back buckle strap
    s.rect("body", "front", 0, 11, 7, 11, hexc("2b2b33"))        # trouser waist
    for side in "rl":
        arm(s, side, SHIRT[1], SHIRT[2], skin[1], sleeve_end=9)
        a = "rarm" if side == "r" else "larm"
        s.band(a, 4, 4, hexc("9b2f33"))                          # garter
        s.rect(a, "top", 0, 0, 3, 3, SHIRT[2])
    s.band("larm", 1, 2, NAVY[2])                                # armband
    s.dot("larm", "front", 1, 1, CYAN[2], glow=True)
    s.dot("larm", "front", 2, 2, CYAN[1])
    s.rect("rarm", "front", 0, 11, 1, 11, hexc("24345c"))        # ink-stained fingertips
    s.dot("rarm", "bottom", 1, 1, hexc("24345c"))
    for side in "rl":
        leg(s, side, hexc("2d2d36"), hexc("4a3022"), shoe_from=10)
        l = "rleg" if side == "r" else "lleg"
        s.rect(l, "front", 1, 0, 1, 9, hexc("26262e"))            # crease
        s.rect(l, "front", 0, 10, 3, 10, hexc("6a4430"))
    return s.finish()


def appraiser():
    """Gem-and-bone appraiser: silver hair tied back, brass loupe, leather apron, crystal vials."""
    s = Skin()
    skin = [hexc("a9714c"), hexc("c68e64"), hexc("dcab82")]
    hair = [hexc("8f949c"), hexc("b9bec6"), hexc("dde1e6"), hexc("f3f5f7")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    s.dot("head", "front", 0, 2, hair[1])
    s.dot("head", "front", 6, 2, hair[1])
    s.dot("head", "front", 7, 2, hair[1])
    s.rect("head", "front", 2, 0, 5, 0, hair[2])                # swept-back shine
    s.rect("head", "top", 2, 0, 5, 7, hair[2])
    s.rect("head", "top", 3, 2, 4, 5, hair[3])
    eyes(s, hexc("4f8a6e"), brow=hair[0])
    s.dot("head", "front", 3, 5, skin[0])
    s.rect("head", "front", 2, 6, 5, 6, hexc("8c5442"))         # wry line of a mouth
    s.dot("head", "front", 5, 5, skin[0])
    s.dot("head", "front", 7, 6, hexc("b07a58"))                 # old scratch on the cheek
    # hat layer: ponytail at the back, brass loupe over the left eye on a strap
    s.rect("hat", "back", 3, 2, 4, 7, hair[1])
    s.rect("hat", "back", 3, 2, 4, 2, hexc("6b3a2a"))           # leather tie
    s.dot("hat", "back", 3, 4, hair[2])
    brass = [hexc("8a6326"), hexc("c39a45"), hexc("e8c77a")]
    s.rect("hat", "front", 4, 3, 7, 5, brass[1])
    s.dot("hat", "front", 5, 4, CYAN[2], glow=True)              # lens
    s.dot("hat", "front", 6, 4, CYAN[3], glow=True)
    s.dot("hat", "front", 4, 3, brass[2])
    s.dot("hat", "front", 7, 5, brass[0])
    for f in ("left",):
        s.rect("hat", f, 0, 3, 7, 3, hexc("3a2a22"))             # strap round the head
    s.rect("hat", "back", 0, 3, 2, 3, hexc("3a2a22"))
    s.rect("hat", "back", 5, 3, 7, 3, hexc("3a2a22"))

    shirt = [hexc("4a1c26"), hexc("632634"), hexc("7d3343")]
    leather = [hexc("4a2f1c"), hexc("664126"), hexc("845634"), hexc("a06c43")]
    s.fill("body", shirt[1])
    s.rect("body", "front", 2, 0, 5, 1, shirt[2])               # open collar
    s.rect("body", "front", 3, 0, 4, 1, skin[1])
    s.rect("body", "back", 0, 0, 7, 11, shirt[0])
    s.rect("body", "front", 0, 9, 7, 10, hexc("2a1d16"))         # belt
    s.dot("body", "front", 3, 9, brass[2])
    # belt vials: three corked crystal tubes on the right hip
    for x, c in ((5, CYAN[2]), (6, hexc("b46cff")), (7, hexc("ff5d6c"))):
        s.dot("body", "front", x, 8, hexc("cbb79a"))
        s.dot("body", "front", x, 9, c, glow=True)
        s.dot("body", "front", x, 10, mul(c, 0.7), glow=True)
    # jacket layer: leather apron over the front, straps over the shoulders crossing at the back
    s.rect("jacket", "front", 1, 2, 6, 11, leather[1])
    s.rect("jacket", "front", 1, 2, 6, 2, leather[3])
    s.rect("jacket", "front", 1, 3, 1, 11, leather[2])
    s.rect("jacket", "front", 2, 5, 5, 7, leather[2])           # pocket
    s.rect("jacket", "front", 2, 7, 5, 7, leather[0])
    s.dot("jacket", "front", 3, 5, hexc("e8e2d4"))               # chalk stick in the pocket
    s.rect("jacket", "front", 1, 0, 1, 1, leather[0])
    s.rect("jacket", "front", 6, 0, 6, 1, leather[0])
    s.rect("jacket", "top", 1, 0, 1, 3, leather[0])
    s.rect("jacket", "top", 6, 0, 6, 3, leather[0])
    for y in range(0, 8):
        s.dot("jacket", "back", 1 + y * 6 // 7, y, leather[0])
        s.dot("jacket", "back", 6 - y * 6 // 7, y, leather[0])
    s.rect("jacket", "front", 0, 9, 0, 10, hexc("2a1d16"))
    s.rect("jacket", "front", 7, 9, 7, 10, hexc("2a1d16"))
    for side in "rl":
        a = "rarm" if side == "r" else "larm"
        arm(s, side, shirt[1], shirt[2], skin[1], sleeve_end=4, cuff_rows=1)
        s.band(a, 8, 11, leather[1])                             # work gloves
        s.band(a, 8, 8, leather[3])
        s.rect(a, "bottom", 0, 0, 3, 3, leather[0])
        s.rect(a, "top", 0, 0, 3, 3, shirt[2])
    for side in "rl":
        leg(s, side, hexc("2f2b2a"), leather[0], shoe_from=8)
        l = "rleg" if side == "r" else "lleg"
        s.rect(l, "front", 0, 8, 3, 8, leather[2])               # boot cuff
    s.rect("lleg", "front", 2, 2, 3, 4, hexc("3a3433"))          # knee patch
    return s.finish()


def hunter_blade():
    """Lounge hunter 0: a blade runner back from a gate, red scarf, one steel pauldron, sword on the back."""
    s = Skin()
    skin = [hexc("c08a66"), hexc("deaa84"), hexc("efc4a0")]
    hair = [hexc("121218"), hexc("1d1d26"), hexc("30303e"), hexc("48485c")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 1, hair[1])
    for x, y in ((0, 2), (1, 2), (3, 2), (6, 2), (7, 2), (0, 3), (7, 3)):
        s.dot("head", "front", x, y, hair[1])                    # ragged fringe
    s.dot("head", "front", 2, 1, hair[3])
    s.dot("head", "front", 5, 0, hair[2])
    s.rect("head", "top", 2, 2, 5, 4, hair[2])
    eyes(s, hexc("b0402e"), brow=hair[0])
    s.rect("head", "front", 4, 5, 5, 5, hexc("b86c5e"))           # scar across the nose
    s.dot("head", "front", 6, 6, hexc("b86c5e"))
    s.rect("head", "front", 3, 6, 4, 6, hexc("8e5248"))
    # hat layer: spiky tufts sticking out
    for f, pts in (("front", ((0, 0), (2, 0), (6, 0))), ("right", ((1, 1), (5, 0))),
                   ("left", ((2, 0), (6, 1))), ("back", ((1, 0), (4, 1), (6, 0))), ("top", ((0, 0), (7, 7), (3, 6)))):
        for x, y in pts:
            s.dot("hat", f, x, y, hair[2])

    leather = [hexc("261a14"), hexc("36261d"), hexc("4a3428"), hexc("5f4434")]
    red = [hexc("6e1418"), hexc("9c1f24"), hexc("c8343a")]
    steel = [hexc("5a6470"), hexc("8a94a0"), hexc("c4ccd5")]
    s.fill("body", leather[1])
    s.rect("body", "front", 3, 3, 4, 11, leather[0])             # jerkin lacing
    for y in (4, 6, 8):
        s.dot("body", "front", 3, y, leather[3])
    s.rect("body", "front", 0, 10, 7, 10, hexc("1a1410"))         # belt
    s.dot("body", "front", 4, 10, steel[2])
    for y in range(12):                                          # baldric across the chest
        x = 7 - y * 7 // 11
        s.dot("body", "front", x, y, hexc("17100c"))
    # back: sheathed sword, hilt over the right shoulder
    for y in range(12):
        x = y * 7 // 11
        s.dot("body", "back", x, y, hexc("17100c"))
    s.rect("body", "back", 1, 1, 2, 8, hexc("23232c"))
    s.dot("body", "back", 1, 0, steel[2])
    s.rect("body", "back", 0, 1, 3, 1, hexc("8c7a3c"))
    s.dot("body", "back", 2, 9, steel[1])
    # jacket layer: red scarf wrapped round the neck, tail over the left shoulder
    for f in SIDES:
        w, _ = s.size("jacket", f)
        s.rect("jacket", f, 0, 0, w - 1, 1, red[1])
        s.rect("jacket", f, 0, 0, w - 1, 0, red[2])
    s.rect("jacket", "front", 5, 2, 6, 4, red[1])
    s.dot("jacket", "front", 6, 4, red[0])
    s.rect("jacket", "back", 1, 2, 2, 5, red[0])
    s.rect("jacket", "top", 0, 0, 7, 3, red[1])
    s.rect("jacket", "top", 2, 1, 5, 2, (0, 0, 0, 0))
    for side in "rl":
        a = "rarm" if side == "r" else "larm"
        arm(s, side, hexc("2c2c34"), leather[2], skin[1], sleeve_end=6, cuff_rows=4)
        s.band(a, 6, 6, leather[3])
        s.band(a, 11, 11, hexc("2a201a"))                        # fingerless glove grip
    # left pauldron on the sleeve layer
    s.fill("lsleeve", steel[1], ("top", "front", "back", "left"))
    for f in ("front", "back", "left"):
        w, _ = s.size("lsleeve", f)
        s.rect("lsleeve", f, 0, 3, w - 1, 11, (0, 0, 0, 0))
        s.rect("lsleeve", f, 0, 2, w - 1, 2, steel[0])
        s.rect("lsleeve", f, 0, 0, w - 1, 0, steel[2])
    s.dot("lsleeve", "front", 1, 1, hexc("d8a64a"))              # rivet
    s.rect("lsleeve", "top", 0, 0, 3, 3, steel[1])
    s.dot("lsleeve", "top", 1, 1, steel[2])
    for side in "rl":
        leg(s, side, hexc("2a2a30"), leather[2], shoe_from=7)
        l = "rleg" if side == "r" else "lleg"
        s.rect(l, "front", 0, 7, 3, 7, leather[3])
        s.dot(l, "front", 1, 8, steel[1])                        # buckle
    s.rect("rleg", "front", 0, 3, 3, 3, hexc("1d1d22"))          # thigh strap with a knife
    s.rect("rleg", "right", 1, 2, 2, 5, hexc("1b1b20"))
    s.dot("rleg", "right", 1, 1, steel[2])
    return s.finish()


def hunter_mage():
    """Lounge hunter 1: a rune-caster in a hooded pale cloak with cyan rune trim and violet eyes."""
    s = Skin()
    skin = [hexc("d6a989"), hexc("efcbb0"), hexc("f8e0cc")]
    hair = [hexc("a8adc0"), hexc("cfd3e3"), hexc("eceef6"), hexc("ffffff")]
    head_base(s, skin, hair)
    s.rect("head", "front", 0, 0, 7, 2, hair[1])
    s.rect("head", "front", 2, 2, 4, 2, skin[1])
    s.dot("head", "front", 0, 3, hair[1])
    s.dot("head", "front", 7, 3, hair[1])
    s.dot("head", "front", 0, 4, hair[0])
    s.rect("head", "front", 2, 0, 3, 1, hair[2])
    eyes(s, hexc("9a5ce0"), lash=hexc("5d4a78"))
    s.dot("head", "front", 3, 5, skin[0])
    s.rect("head", "front", 3, 6, 4, 6, hexc("c08090"))
    s.dot("head", "front", 6, 2, CYAN[2], glow=True)             # rune mark on the brow
    cloak = [hexc("4c5668"), hexc("6b7789"), hexc("8a97a8"), hexc("aab6c6")]
    # hat layer: the hood, framing the face
    for f in ("top", "right", "left", "back"):
        w, h = s.size("hat", f)
        s.rect("hat", f, 0, 0, w - 1, h - 1, cloak[2])
    s.rect("hat", "top", 0, 0, 7, 7, cloak[3])
    s.rect("hat", "top", 2, 0, 5, 1, cloak[2])
    s.rect("hat", "back", 0, 6, 7, 7, cloak[1])
    s.rect("hat", "back", 3, 0, 4, 7, cloak[1])                  # hood seam
    s.rect("hat", "front", 0, 0, 7, 0, cloak[3])
    s.rect("hat", "front", 0, 1, 0, 7, cloak[2])
    s.rect("hat", "front", 7, 1, 7, 7, cloak[1])
    s.rect("hat", "front", 1, 1, 6, 1, CYAN[1])                  # rune-stitched hood edge
    for x in (2, 5):
        s.dot("hat", "front", x, 1, CYAN[2], glow=True)
    for f in ("right", "left"):
        s.rect("hat", f, 0, 0, 0, 7, CYAN[0])
        s.rect("hat", f, 6, 6, 7, 7, cloak[1])

    robe = [hexc("221f33"), hexc("2e2a44"), hexc("3d3858")]
    s.fill("body", robe[1])
    s.rect("body", "front", 0, 8, 7, 8, hexc("6e5232"))         # sash
    s.dot("body", "front", 2, 8, CYAN[2], glow=True)
    s.rect("body", "front", 3, 1, 4, 5, robe[2])
    # jacket layer: open cloak with rune trim down the edges
    for f in ("right", "left", "back"):
        w, _ = s.size("jacket", f)
        s.rect("jacket", f, 0, 0, w - 1, 11, cloak[2])
    s.rect("jacket", "back", 0, 0, 7, 0, cloak[3])
    s.rect("jacket", "back", 3, 1, 4, 11, cloak[1])
    for y in (3, 6, 9):
        s.dot("jacket", "back", 1, y, CYAN[1])
        s.dot("jacket", "back", 6, y, CYAN[1])
    s.rect("jacket", "front", 0, 0, 1, 11, cloak[2])
    s.rect("jacket", "front", 6, 0, 7, 11, cloak[2])
    s.rect("jacket", "front", 1, 0, 1, 11, CYAN[0])
    s.rect("jacket", "front", 6, 0, 6, 11, CYAN[0])
    for y in (2, 5, 8, 11):
        s.dot("jacket", "front", 1, y, CYAN[2], glow=True)
        s.dot("jacket", "front", 6, y, CYAN[2], glow=True)
    s.rect("jacket", "front", 2, 0, 5, 0, cloak[3])              # clasp band
    s.rect("jacket", "front", 3, 0, 4, 0, SILVER[2])
    s.rect("jacket", "top", 0, 0, 7, 3, cloak[3])
    s.rect("jacket", "top", 2, 1, 5, 2, (0, 0, 0, 0))
    for side in "rl":
        a = "rarm" if side == "r" else "larm"
        sl = "rsleeve" if side == "r" else "lsleeve"
        arm(s, side, robe[1], robe[2], skin[1], sleeve_end=9)
        for f in SIDES:                                          # wide cloak sleeves
            w, _ = s.size(sl, f)
            s.rect(sl, f, 0, 0, w - 1, 8, cloak[2])
            s.rect(sl, f, 0, 8, w - 1, 8, CYAN[0])
        s.rect(sl, "top", 0, 0, 3, 3, cloak[3])
        s.rect(sl, "front", 1, 8, 1, 8, CYAN[2], glow=True)
    for side in "rl":
        leg(s, side, robe[1], hexc("3b2e24"), shoe_from=9)
        l = "rleg" if side == "r" else "lleg"
        s.band(l, 0, 8, robe[1])
        s.rect(l, "front", 0, 8, 3, 8, robe[0])
    s.rect("rleg", "front", 0, 2, 3, 5, hexc("5a4432"))          # satchel
    s.rect("rleg", "front", 0, 2, 3, 2, hexc("7a5c42"))
    s.dot("rleg", "front", 2, 3, CYAN[1])
    return s.finish()


def hunter_brawler():
    """Lounge hunter 2: a gate-breaker in a plated vest with taped fists and a big belt buckle."""
    s = Skin()
    skin = [hexc("8f5a38"), hexc("b57a4e"), hexc("cc9466")]
    hair = [hexc("a8843a"), hexc("d0ab58"), hexc("e8cc80"), hexc("f6e2a8")]
    head_base(s, skin, hair)
    # buzz cut: short hair on the top and a fade on the sides
    s.rect("head", "front", 0, 0, 7, 0, hair[1])
    s.rect("head", "front", 1, 0, 6, 0, hair[2])
    for f in ("right", "left", "back"):
        w, _ = s.size("head", f)
        s.rect("head", f, 0, 0, w - 1, 1, hair[1])
        s.rect("head", f, 0, 2, w - 1, 7, skin[1])
        for x in range(0, w, 2):
            s.dot("head", f, x, 2, hair[0])
    s.rect("head", "back", 0, 0, 7, 1, hair[1])
    s.rect("head", "top", 0, 0, 7, 7, hair[1])
    s.rect("head", "top", 2, 2, 5, 5, hair[2])
    eyes(s, hexc("3e6db0"), brow=hexc("8a6a2e"))
    s.dot("head", "front", 3, 5, skin[0])
    s.dot("head", "front", 4, 5, skin[0])
    s.rect("head", "front", 2, 6, 5, 6, hexc("7f4a33"))          # grin
    s.dot("head", "front", 3, 6, hexc("e8e0d0"))
    s.rect("head", "front", 1, 7, 6, 7, hexc("9a6a48"))          # stubble
    for f in ("right", "left"):
        s.rect("head", f, 0, 6, 3, 7, hexc("9a6a48"))
    s.dot("head", "left", 2, 3, hexc("cfd6de"))                  # earring
    # hat layer: a sweatband
    for f in SIDES:
        s.rect("hat", f, 0, 2, 7, 2, hexc("b02c2c"))
    s.dot("hat", "back", 3, 3, hexc("b02c2c"))
    s.dot("hat", "back", 4, 4, hexc("b02c2c"))

    olive = [hexc("343b26"), hexc("4a5435"), hexc("5f6b44"), hexc("78865a")]
    plate = [hexc("525a62"), hexc("7a838c"), hexc("a8b1ba")]
    s.fill("body", hexc("2a2a2e"))                              # dark undershirt
    s.rect("body", "front", 2, 0, 5, 0, skin[1])
    s.rect("body", "front", 0, 9, 7, 9, hexc("1f1812"))          # belt
    s.rect("body", "front", 3, 9, 4, 10, hexc("c9a23e"))         # big buckle
    s.dot("body", "front", 3, 9, hexc("f0d27a"))
    # jacket layer: sleeveless padded vest with two chest plates, open at the front
    for f in ("right", "left", "back"):
        w, _ = s.size("jacket", f)
        s.rect("jacket", f, 0, 0, w - 1, 8, olive[1])
    s.rect("jacket", "back", 0, 0, 7, 8, olive[1])
    for y in (2, 5):
        s.rect("jacket", "back", 0, y, 7, y, olive[0])           # quilted rows
    s.rect("jacket", "back", 2, 1, 5, 4, plate[1])
    s.rect("jacket", "back", 2, 1, 5, 1, plate[2])
    s.rect("jacket", "front", 0, 0, 2, 8, olive[1])
    s.rect("jacket", "front", 5, 0, 7, 8, olive[1])
    s.rect("jacket", "front", 0, 2, 2, 5, plate[1])
    s.rect("jacket", "front", 5, 2, 7, 5, plate[1])
    s.rect("jacket", "front", 0, 2, 2, 2, plate[2])
    s.rect("jacket", "front", 5, 2, 7, 2, plate[2])
    s.dot("jacket", "front", 1, 4, plate[0])
    s.dot("jacket", "front", 6, 4, plate[0])
    s.rect("jacket", "front", 0, 8, 2, 8, olive[0])
    s.rect("jacket", "front", 5, 8, 7, 8, olive[0])
    s.rect("jacket", "top", 0, 0, 7, 3, olive[2])
    s.rect("jacket", "top", 3, 0, 4, 3, (0, 0, 0, 0))
    s.dot("jacket", "front", 6, 6, CYAN[1])                      # Association hunter pin
    wrap = [hexc("b8ae98"), hexc("ddd4bf"), hexc("f0eadb")]
    for side in "rl":
        a = "rarm" if side == "r" else "larm"
        s.fill(a, skin[1])
        s.rect(a, "top", 0, 0, 3, 3, skin[2])
        s.band(a, 7, 11, wrap[1])                                # taped forearms and fists
        for y in (8, 10):
            s.band(a, y, y, wrap[0])
        s.band(a, 11, 11, wrap[2])
        s.rect(a, "bottom", 0, 0, 3, 3, wrap[0])
        s.dot(a, "front", 1, 3, skin[0])                         # bicep shadow
    s.rect("rarm", "right", 1, 1, 2, 3, hexc("3c5a7a"))          # tattoo
    s.dot("rarm", "right", 1, 2, CYAN[1])
    cargo = [hexc("4b3f2f"), hexc("6b5b45"), hexc("85735a")]
    for side in "rl":
        l = "rleg" if side == "r" else "lleg"
        leg(s, side, cargo[1], hexc("22201e"), shoe_from=8)
        s.rect(l, "front", 0, 8, 3, 8, hexc("34302c"))
        s.rect(l, "front", 1, 10, 2, 10, hexc("4a4642"))         # steel toe
    s.rect("rleg", "right", 0, 3, 3, 5, cargo[2])                # cargo pocket
    s.rect("lleg", "left", 0, 3, 3, 5, cargo[2])
    return s.finish()


SKINS = {
    "receptionist": receptionist,
    "quest_clerk": quest_clerk,
    "appraiser": appraiser,
    "lounge_hunter_0": hunter_blade,
    "lounge_hunter_1": hunter_mage,
    "lounge_hunter_2": hunter_brawler,
}


# ---------------------------------------------------------------- preview

def preview(skins, path, scale=8):
    """Front, right-side and back views of each skin, base layer under the outer layer."""
    def view(im, slim, face):
        p = parts(slim)
        aw = 3 if slim else 4
        canvas = Image.new("RGBA", (16 + 4, 34), (0, 0, 0, 0))
        side = face in ("right", "left")

        def put(part, f, x, y):
            fx, fy, fw, fh = p[part][f]
            canvas.alpha_composite(im.crop((fx, fy, fx + fw, fy + fh)), (x, y))

        if side:
            put("head", face, 6, 1); put("hat", face, 6, 1)
            for b, o in (("body", "jacket"), ("rleg" if face == "right" else "lleg", "rpant" if face == "right" else "lpant")):
                pass
            put("body", face, 8, 9); put("jacket", face, 8, 9)
            lg, lp = ("rleg", "rpant") if face == "right" else ("lleg", "lpant")
            put(lg, face, 8, 21); put(lp, face, 8, 21)
            am, sl = ("rarm", "rsleeve") if face == "right" else ("larm", "lsleeve")
            put(am, face, 8, 9); put(sl, face, 8, 9)
            return canvas
        back = face == "back"
        x0 = 2 + (4 - aw)
        put("head", face, x0 + aw, 1); put("hat", face, x0 + aw, 1)
        put("body", face, x0 + aw, 9); put("jacket", face, x0 + aw, 9)
        left_arm, right_arm = (("larm", "lsleeve"), ("rarm", "rsleeve"))
        first, second = (right_arm, left_arm) if not back else (left_arm, right_arm)
        put(first[0], face, x0, 9); put(first[1], face, x0, 9)
        put(second[0], face, x0 + aw + 8, 9); put(second[1], face, x0 + aw + 8, 9)
        l1, l2 = (("rleg", "rpant"), ("lleg", "lpant")) if not back else (("lleg", "lpant"), ("rleg", "rpant"))
        put(l1[0], face, x0 + aw, 21); put(l1[1], face, x0 + aw, 21)
        put(l2[0], face, x0 + aw + 4, 21); put(l2[1], face, x0 + aw + 4, 21)
        return canvas

    cols = []
    for name, (im, slim) in skins.items():
        row = Image.new("RGBA", (20 * 3 + 64 + 8, 64), (40, 44, 52, 255))
        for i, f in enumerate(("front", "right", "back")):
            row.alpha_composite(view(im, slim, f), (i * 20, 2))
        row.alpha_composite(im, (20 * 3 + 6, 0))
        cols.append(row)
    sheet = Image.new("RGBA", (cols[0].width, 66 * len(cols)), (30, 32, 38, 255))
    for i, r in enumerate(cols):
        sheet.alpha_composite(r, (0, i * 66))
    sheet = sheet.resize((sheet.width * scale, sheet.height * scale), Image.NEAREST)
    sheet.save(path)


def main():
    done = {}
    for name, fn in SKINS.items():
        im = fn()
        save(im, OUT / f"{name}.png")
        done[name] = (im, name == "receptionist")
    if "--preview" in sys.argv:
        preview(done, sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
