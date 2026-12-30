"""Monster parts, consumables and trophies Gemini left as flat 2-4 colour placeholders (DESIGN-DOCUMENT §17a).

Run from the repo root:  python tools/textures/kit_items.py [--sheet out.png]

Each icon is drawn from its own shapes (no shared template that only takes colours): a silhouette built from
ellipses, polygons and strokes per material, then shaded from the top-left with a five-step hue-shifted ramp,
a material pattern (fur strands, crystal facets, wood grain, glass shine...) and a dark rim. Also gives the
three items that borrowed another texture (briar_heartwood, guild_hall_charter, stillwater_draught) their own.
"""
from __future__ import annotations

import colorsys
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path("src/main/resources/assets/projectzero/textures/item")


def ramp(base, hue=0.03):
    r, g, b = (c / 255 for c in base)
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    out = []
    for k, dl in enumerate((-0.30, -0.16, 0.0, 0.13, 0.25)):
        hh = (h + (k - 2) * hue) % 1.0                 # cool shadows, warm lights
        ll = max(0.03, min(0.97, l + dl))
        ss = max(0.0, min(1.0, s * (1.08 if k < 2 else 0.95)))
        rr, gg, bb = colorsys.hls_to_rgb(hh, ll, ss)
        out.append((int(rr * 255), int(gg * 255), int(bb * 255)))
    return out


MAT = {   # name -> (base colour, pattern)
    "bone": ((214, 202, 172), "smooth"), "ivory": ((230, 220, 190), "smooth"), "tusk": ((222, 206, 168), "bands"),
    "fur_brown": ((128, 86, 56), "fur"), "fur_rust": ((150, 86, 52), "fur"), "fur_grey": ((190, 190, 182), "fur"),
    "fur_dark": ((60, 52, 50), "fur"), "skin_in": ((176, 120, 100), "smooth"),
    "meat_raw": ((178, 52, 56), "marble"), "meat_cooked": ((140, 82, 46), "grill"), "meat_salt": ((190, 120, 110), "salt"),
    "fat": ((236, 214, 200), "smooth"), "red": ((168, 34, 40), "smooth"), "sinew": ((120, 128, 96), "strand"),
    "fibre": ((176, 40, 48), "strand"), "glass": ((200, 228, 236), "glass"), "cork": ((150, 108, 70), "grain"),
    "oil_blight": ((96, 140, 50), "liquid"), "oil_frost": ((120, 200, 240), "liquid"), "oil_sun": ((250, 190, 60), "liquid"),
    "still_water": ((170, 214, 236), "liquid"), "wax": ((170, 36, 40), "smooth"), "parchment": ((226, 206, 160), "paper"),
    "ink": ((60, 46, 40), "smooth"), "ooze": ((96, 108, 52), "goo"), "jelly": ((210, 232, 240), "goo"),
    "gel": ((150, 90, 210), "goo"), "ice": ((170, 220, 245), "crystal"), "salt": ((238, 226, 226), "crystal"),
    "crystal_v": ((160, 100, 220), "crystal"), "crystal_c": ((90, 210, 240), "crystal"), "amber": ((230, 150, 40), "glass"),
    "sulfur": ((236, 170, 40), "crystal"), "wood": ((112, 80, 50), "grain"), "wood_dark": ((62, 48, 36), "grain"),
    "heart": ((176, 140, 92), "rings"), "thorn": ((52, 64, 44), "grain"), "thorn_tip": ((200, 192, 150), "smooth"),
    "moss": ((86, 124, 58), "fur"), "leaf": ((70, 120, 60), "smooth"), "sap": ((200, 220, 90), "glow"),
    "seed": ((150, 220, 110), "glow"), "chitin": ((60, 54, 78), "gloss"), "slate": ((84, 88, 100), "stone"),
    "stone": ((132, 130, 124), "stone"), "calcite": ((226, 222, 208), "smooth"), "iron": ((110, 108, 112), "metal"),
    "rust": ((132, 72, 42), "metal"), "bronze": ((176, 126, 64), "metal"), "gold": ((236, 188, 70), "metal"),
    "jade": ((92, 168, 120), "gloss"), "cloth_v": ((86, 58, 116), "weave"), "cloth_r": ((140, 36, 34), "weave"),
    "thread_c": ((80, 200, 230), "strand"), "thread_g": ((120, 196, 90), "strand"), "thread_y": ((236, 196, 80), "strand"),
    "petal": ((150, 30, 52), "smooth"), "petal_pink": ((240, 160, 190), "smooth"), "mauve": ((170, 110, 150), "spots"),
    "cap": ((112, 70, 90), "spots"), "gill": ((220, 206, 180), "smooth"), "teal": ((80, 210, 190), "glow"),
    "vine": ((60, 36, 74), "strand"), "magenta": ((220, 70, 200), "glow"), "green_glow": ((130, 230, 110), "glow"),
    "skin_goblin": ((116, 126, 84), "smooth"), "ochre": ((180, 74, 40), "smooth"), "pill_blue": ((170, 214, 240), "gloss"),
    "pill_gold": ((240, 222, 160), "gloss"), "pill_root": ((130, 110, 70), "gloss"), "wyvern": ((70, 96, 92), "scale"),
    "bamboo": ((120, 170, 90), "grain"), "rank": ((200, 200, 200), "crystal"), "string": ((190, 170, 130), "strand"),
    "needle": ((190, 196, 206), "metal"), "plum": ((120, 50, 110), "gloss"),
    "silk": ((222, 224, 232), "strand"), "lantern": ((250, 176, 70), "glow"), "plate_rust": ((132, 56, 40), "gloss"),
    "dust": ((150, 144, 132), "salt"), "web_glow": ((170, 230, 255), "glow"),
    # wyvern gear, matched to the young wyvern's dark charcoal-and-oxblood hide
    "wyv_scale": ((70, 50, 48), "scale"), "wyv_hide": ((92, 60, 50), "fur"), "wyv_belly": ((128, 96, 72), "bands"),
    "wyv_horn": ((206, 192, 164), "bands"), "ember": ((236, 120, 40), "glow"), "leather_d": ((96, 64, 44), "grain"),
}


class Icon:
    def __init__(self, seed):
        self.layers = []                     # (material, mask image)
        self.rng = random.Random(seed)

    def _layer(self, mat):
        im = Image.new("L", (16, 16), 0)
        self.layers.append((mat, im))
        return ImageDraw.Draw(im)

    def ell(self, mat, box):
        self._layer(mat).ellipse(box, fill=255)
        return self

    def poly(self, mat, pts):
        self._layer(mat).polygon(pts, fill=255)
        return self

    def line(self, mat, pts, w=1):
        self._layer(mat).line(pts, fill=255, width=w)
        return self

    def rect(self, mat, box):
        self._layer(mat).rectangle(box, fill=255)
        return self

    def px(self, mat, pts):
        d = self._layer(mat)
        for p in pts:
            d.point(p, fill=255)
        return self

    def render(self):
        owner = [[None] * 16 for _ in range(16)]
        for i, (mat, im) in enumerate(self.layers):
            for y in range(16):
                for x in range(16):
                    if im.getpixel((x, y)) > 127:
                        owner[y][x] = i
        out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

        def filled(x, y):
            return 0 <= x < 16 and 0 <= y < 16 and owner[y][x] is not None

        for y in range(16):
            for x in range(16):
                i = owner[y][x]
                if i is None:
                    continue
                mat = self.layers[i][0]
                base, pat = MAT[mat]
                r = ramp(base)
                k = 2.0
                same = lambda xx, yy: 0 <= xx < 16 and 0 <= yy < 16 and owner[yy][xx] == i
                if not same(x - 1, y) or not same(x, y - 1):
                    k += 1                                   # lit top-left edge of each part
                if not same(x + 1, y) or not same(x, y + 1):
                    k -= 1                                   # shaded bottom-right edge
                if not filled(x + 1, y + 1) and not filled(x, y + 1):
                    k -= 0.5
                rnd = self.rng.random()
                if pat == "fur":
                    k += 0.8 if (x * 3 + y) % 4 == 0 else -0.6 if (x * 3 + y) % 4 == 2 else 0
                elif pat in ("crystal",):
                    k += 1.2 if (x - y) % 4 == 0 else -0.5 if (x + y) % 5 == 0 else 0
                elif pat in ("glass", "liquid"):
                    if same(x - 1, y) and not same(x - 2, y) and y % 3 != 2:
                        k = 4.4                              # shine line
                    if pat == "liquid" and rnd < 0.1:
                        k += 0.8
                elif pat == "gloss":
                    if same(x - 1, y - 1) and not same(x - 2, y - 2):
                        k += 1.3
                elif pat in ("grain", "strand"):
                    k += 0.7 if (x + 2 * y) % 3 == 0 else -0.4 if (x + 2 * y) % 3 == 2 else 0
                elif pat == "rings":
                    k += 0.8 if int(math.hypot(x - 8, y - 8)) % 2 == 0 else -0.3
                elif pat == "stone":
                    k += -0.8 if rnd < 0.15 else 0.6 if rnd > 0.85 else 0
                elif pat == "metal":
                    k += 1.2 if (x + y) % 7 == 0 else 0
                    if rnd < 0.08:
                        k -= 0.8
                elif pat == "marble":
                    k += 1.4 if (x * 2 + y) % 5 == 0 else 0      # fat streaks
                elif pat == "grill":
                    k -= 1.6 if (x + y) % 4 == 0 else 0
                elif pat == "salt":
                    k += 2.2 if rnd < 0.18 else 0
                elif pat == "goo":
                    k += 1.8 if rnd < 0.08 else 0
                elif pat == "spots":
                    k += 1.6 if (x * 5 + y * 3) % 7 == 0 else 0
                elif pat == "scale":
                    k += 1.0 if (x + (y // 2) * 2) % 4 == 0 else -0.5 if y % 2 == 0 else 0
                elif pat == "weave":
                    k += 0.5 if (x + y) % 2 == 0 else -0.2
                elif pat == "bands":
                    k += -0.7 if y % 4 == 0 else 0
                elif pat == "paper":
                    k += -0.6 if rnd < 0.1 else 0
                elif pat == "glow":
                    k = 4 if same(x - 1, y) and same(x + 1, y) and same(x, y - 1) and same(x, y + 1) else 3
                k = max(0, min(4, int(round(k))))
                out.putpixel((x, y), (*r[k], 255))
        # dark rim around the silhouette, tinted by the part it touches
        rim = []
        for y in range(16):
            for x in range(16):
                if owner[y][x] is not None:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < 16 and 0 <= yy < 16 and owner[yy][xx] is not None:
                        c = ramp(MAT[self.layers[owner[yy][xx]][0]][0])[0]
                        rim.append((x, y, tuple(int(v * 0.55) for v in c)))
                        break
        for x, y, c in rim:
            out.putpixel((x, y), (*c, 255))
        return out


# ------------------------------------------------------------------ the icons

def I(seed=0):
    return Icon(seed)


def vial(body, liquid, neck, cork, extra=None, seed=0):
    ic = I(seed)
    ic.poly("glass", body)
    ic.rect("glass", neck)
    ic.rect("cork", cork)
    return ic


ICONS = {}


def icon(fn):
    ICONS[fn.__name__] = fn
    return fn


@icon
def beast_claw():
    return I(1).poly("bone", [(4, 12), (6, 7), (9, 4), (12, 3), (11, 5), (9, 8), (8, 12), (6, 13)]).rect("fur_brown", (3, 11, 8, 13))


@icon
def beast_fang():
    return I(2).poly("ivory", [(6, 3), (10, 3), (10, 6), (9, 10), (7, 13), (7, 9), (6, 6)]).rect("skin_in", (5, 2, 10, 4))


@icon
def beast_pelt():
    ic = I(3).poly("fur_brown", [(4, 4), (7, 5), (9, 5), (12, 4), (11, 7), (12, 11), (10, 13), (8, 12), (6, 13), (4, 11), (5, 7)])
    return ic.poly("fur_dark", [(7, 5), (9, 5), (9, 11), (7, 11)]).px("skin_in", [(5, 8), (11, 9)])


@icon
def carcass_sling():
    ic = I(61).poly("parchment", [(3, 6), (13, 6), (12, 11), (8, 14), (4, 11)]).poly("oil_sun", [(4, 7), (12, 7), (8, 9)])
    ic.line("wood", [(3, 6), (5, 2), (8, 1), (11, 2), (13, 6)], 1)
    return ic.rect("gold", (3, 5, 4, 6)).rect("gold", (12, 5, 13, 6)).line("wood", [(8, 9), (8, 13)], 1)


@icon
def wrapped_carcass():
    ic = I(62).ell("parchment", (2, 4, 14, 13)).poly("parchment", [(12, 5), (15, 3), (14, 7)])
    ic.line("wood", [(5, 4), (4, 12)], 1).line("wood", [(8, 4), (8, 13)], 1).line("wood", [(11, 4), (12, 12)], 1)
    return ic.line("wood", [(3, 9), (13, 8)], 1).rect("red", (9, 10, 10, 11)).px("red", [(6, 11), (9, 12)])


@icon
def blood_fibre():
    ic = I(4)
    for i, off in enumerate((0, 2, 4)):
        ic.line("fibre", [(3 + off, 13), (5 + off, 9), (4 + off, 6), (7 + off, 3)], 1)
    return ic.rect("cloth_r", (5, 8, 10, 9))


@icon
def bog_ooze():
    return I(5).ell("ooze", (3, 6, 13, 13)).ell("ooze", (5, 4, 10, 9)).ell("jelly", (9, 7, 11, 9)).line("leaf", [(6, 7), (5, 2)], 1)


@icon
def bond_crystal():
    ic = I(6).poly("crystal_c", [(4, 12), (4, 6), (6, 3), (8, 6), (8, 12)]).poly("crystal_v", [(8, 12), (8, 7), (10, 4), (12, 7), (12, 12)])
    return ic.line("gold", [(3, 9), (13, 9)], 1)


@icon
def bone_shard():
    return I(7).poly("bone", [(4, 11), (9, 3), (11, 4), (10, 6), (12, 7), (8, 12), (6, 13)]).px("fat", [(8, 6), (9, 8)])


@icon
def bonecaller_fetish():
    ic = I(8).line("string", [(8, 1), (8, 5)], 1).ell("bone", (5, 5, 11, 10)).rect("bone", (6, 9, 10, 11))
    ic.px("ink", [(6, 7), (9, 7), (8, 10)]).line("fur_dark", [(5, 11), (4, 14)], 1).line("fur_dark", [(11, 11), (12, 14)], 1)
    return ic.line("ochre", [(8, 11), (8, 14)], 1)


@icon
def brine_jelly():
    return I(9).rect("jelly", (4, 5, 12, 12)).rect("salt", (5, 4, 7, 5)).px("salt", [(10, 6), (6, 10), (11, 11)])


@icon
def captains_horn():
    return I(10).poly("tusk", [(3, 6), (6, 5), (10, 6), (13, 9), (12, 11), (9, 9), (5, 9), (3, 8)])


@icon
def captains_war_horn():
    ic = I(11).poly("tusk", [(2, 10), (5, 8), (9, 7), (12, 4), (14, 5), (12, 9), (8, 11), (4, 12)])
    ic.line("bronze", [(5, 8), (5, 12)], 1).line("bronze", [(9, 7), (9, 11)], 1).rect("bronze", (1, 9, 2, 12))
    return ic.line("cloth_r", [(6, 12), (7, 14), (9, 14)], 1)


@icon
def chitin_plate():
    ic = I(12)
    for i, y in enumerate((3, 6, 9)):
        ic.poly("chitin", [(4 + i, y), (12 - i, y), (11 - i, y + 3), (5 + i, y + 3)])
    return ic


@icon
def clear_breath_pill():
    return I(13).ell("pill_blue", (4, 4, 12, 12)).line("glass", [(6, 9), (8, 6), (10, 8)], 1)


@icon
def light_body_pill():
    return I(14).ell("pill_gold", (3, 5, 13, 11)).line("fat", [(6, 8), (10, 7)], 1)


@icon
def steady_root_pill():
    return I(15).rect("pill_root", (4, 4, 11, 11)).line("leaf", [(5, 10), (7, 7), (7, 5)], 1).line("leaf", [(7, 7), (10, 9)], 1)


@icon
def cloudstep_fur():
    ic = I(16).poly("fur_grey", [(3, 12), (5, 6), (7, 3), (9, 5), (11, 3), (13, 8), (11, 13)])
    return ic.line("moss", [(8, 5), (8, 12)], 1)


def steak(ic, mat):
    ic.ell(mat, (3, 4, 13, 12)).ell("fat", (3, 4, 6, 7)).rect("bone", (11, 9, 14, 11))
    return ic


@icon
def raw_beast_meat():
    return steak(I(17), "meat_raw")


@icon
def cooked_beast_meat():
    return steak(I(18), "meat_cooked").px("meat_cooked", [(7, 11)])


@icon
def salted_meat():
    return steak(I(19), "meat_salt").line("string", [(5, 5), (10, 11)], 1)


@icon
def dusk_cloth():
    ic = I(20).poly("cloth_v", [(3, 5), (12, 4), (13, 11), (4, 12)]).poly("cloth_v", [(3, 5), (12, 4), (11, 7), (4, 8)])
    return ic.line("crystal_v", [(4, 10), (12, 9)], 1)


@icon
def founding_scripture():
    ic = I(21).rect("parchment", (3, 4, 12, 12)).rect("wood", (2, 3, 13, 4)).rect("wood", (2, 12, 13, 13))
    return ic.line("ink", [(5, 6), (10, 6)], 1).line("ink", [(5, 8), (9, 8)], 1).ell("crystal_c", (6, 9, 9, 11))


@icon
def goblin_ear():
    return I(22).poly("skin_goblin", [(3, 11), (8, 8), (13, 3), (11, 8), (8, 12), (5, 13)]).line("skin_in", [(5, 11), (10, 7)], 1)


@icon
def hexers_charm():
    return I(23).line("string", [(4, 2), (8, 6), (12, 2)], 1).poly("bone", [(6, 6), (10, 6), (11, 10), (8, 14), (5, 10)]).ell("green_glow", (7, 8, 9, 10))


@icon
def hexweaver_sigil():
    ic = I(24).ell("wood_dark", (3, 3, 13, 13)).ell("crystal_v", (5, 5, 11, 11))
    return ic.line("magenta", [(8, 4), (8, 12)], 1).line("magenta", [(4, 8), (12, 8)], 1)


@icon
def hobgoblin_shield_boss():
    return I(25).ell("bronze", (3, 3, 13, 13)).ell("iron", (6, 6, 10, 10)).px("gold", [(4, 8), (12, 8), (8, 4), (8, 12)])


@icon
def mana_gel():
    return I(26).ell("gel", (3, 6, 13, 13)).ell("gel", (6, 3, 11, 9)).poly("crystal_c", [(8, 7), (9, 9), (8, 11), (7, 9)])


def spool(seed, thread):
    ic = I(seed).rect("wood", (5, 3, 11, 4)).rect("wood", (5, 12, 11, 13)).rect(thread, (6, 5, 10, 11))
    return ic


@icon
def mana_stitch():
    return spool(27, "thread_c").line("thread_c", [(10, 7), (13, 10), (13, 14)], 1)


@icon
def swiftweave_stitch():
    ic = I(28).line("thread_g", [(2, 12), (5, 4), (8, 12), (11, 4), (14, 12)], 1)
    return ic.line("needle", [(12, 2), (14, 4)], 1)


@icon
def wardthread_stitch():
    ic = I(29).ell("thread_y", (3, 3, 13, 13)).ell("gold", (6, 6, 10, 10))
    return ic.line("thread_y", [(10, 10), (14, 14)], 1)


@icon
def unpicking_needle():
    return I(30).line("needle", [(3, 13), (12, 4)], 1).line("needle", [(12, 4), (13, 2), (11, 3)], 1).px("thread_c", [(4, 13), (5, 13)])


def rank_crystal(seed, color, size):
    MAT["rank_" + str(seed)] = (color, "crystal")
    m = "rank_" + str(seed)
    t = 8 - size
    ic = I(seed).poly(m, [(8, 2 + t // 2), (12 - t // 3, 7), (8, 14 - t // 3), (4 + t // 3, 7)])
    return ic.poly(m, [(8, 2 + t // 2), (12 - t // 3, 7), (8, 8)])


for _i, (_r, _c, _s) in enumerate((("e", (76, 168, 255), 4), ("d", (85, 224, 117), 5), ("c", (255, 224, 77), 6),
                                   ("b", (255, 154, 60), 7), ("a", (192, 96, 255), 8), ("s", (255, 69, 69), 8))):
    ICONS[f"monster_crystal_{_r}"] = (lambda c=_c, s=_s, i=_i: rank_crystal(60 + i, c, s))


@icon
def mossback_amber():
    return I(31).poly("amber", [(4, 9), (6, 4), (11, 4), (13, 9), (10, 13), (6, 13)]).line("leaf", [(7, 10), (9, 7)], 1).rect("moss", (5, 4, 11, 4))


@icon
def mossback_heartwood():
    return I(32).ell("heart", (3, 4, 13, 13)).ell("wood_dark", (7, 7, 9, 9)).poly("moss", [(3, 6), (8, 3), (13, 6), (12, 7), (4, 7)])


@icon
def orc_tusk():
    return I(33).poly("tusk", [(4, 13), (5, 8), (8, 4), (12, 2), (10, 6), (8, 10), (7, 14)]).line("ochre", [(4, 11), (7, 12)], 1)


@icon
def pillarstone_plate():
    ic = I(34).rect("stone", (3, 3, 12, 12)).line("calcite", [(3, 6), (12, 6)], 1).line("slate", [(3, 9), (12, 9)], 1)
    return ic.line("moss", [(3, 3), (7, 3)], 1)


@icon
def pink_lotus():
    ic = I(35).ell("leaf", (2, 10, 14, 14))
    for pts in ([(8, 3), (10, 8), (8, 11), (6, 8)], [(3, 6), (7, 8), (8, 11), (4, 10)], [(13, 6), (9, 8), (8, 11), (12, 10)]):
        ic.poly("petal_pink", pts)
    return ic.px("gold", [(8, 9)])


@icon
def rift_vine_tendril():
    return I(36).line("vine", [(3, 13), (6, 9), (5, 6), (9, 3), (12, 5), (11, 8)], 2).px("magenta", [(6, 9), (9, 4), (11, 7)])


@icon
def rime_slimeball():
    ic = I(37).ell("jelly", (4, 5, 12, 13)).poly("ice", [(5, 6), (6, 2), (8, 5)]).poly("ice", [(9, 5), (11, 2), (12, 7)])
    return ic.ell("ice", (7, 8, 9, 10))


@icon
def rootwalker_heart():
    ic = I(38).poly("wood", [(8, 13), (3, 7), (4, 4), (7, 4), (8, 5), (9, 4), (12, 4), (13, 7)]).ell("seed", (6, 6, 10, 10))
    return ic.line("wood_dark", [(8, 1), (8, 4)], 1)


@icon
def rotten_sinew():
    return I(39).line("sinew", [(3, 4), (7, 8), (5, 11), (10, 13)], 2).line("sinew", [(8, 3), (12, 7), (11, 10)], 1)


@icon
def salt():
    ic = I(40).poly("salt", [(2, 13), (6, 8), (8, 6), (11, 9), (14, 13)])
    return ic.rect("salt", (6, 5, 7, 6)).px("salt", [(11, 7), (4, 11)])


@icon
def scavenger_talon():
    return I(41).poly("chitin", [(4, 13), (5, 9), (8, 5), (12, 3), (10, 7), (8, 11), (6, 14)]).rect("crystal_v", (3, 12, 6, 13))


@icon
def sentinel_crystal_plate():
    ic = I(42).poly("slate", [(3, 5), (12, 3), (13, 12), (4, 13)])
    return ic.poly("crystal_v", [(6, 10), (8, 4), (10, 10)]).line("crystal_c", [(8, 6), (8, 9)], 1)


@icon
def snapjaw_petal():
    return I(43).poly("petal", [(3, 13), (4, 7), (8, 3), (12, 5), (13, 10), (8, 12)]).px("thorn_tip", [(6, 8), (8, 6), (10, 7), (11, 9)])


@icon
def spirit_bamboo_door():
    ic = I(44).rect("bamboo", (4, 1, 11, 14))
    for y in (4, 8, 12):
        ic.line("jade", [(4, y), (11, y)], 1)
    return ic.line("wood_dark", [(7, 1), (7, 14)], 1).px("gold", [(10, 8)])


@icon
def spitbloom_sac():
    return I(45).ell("mauve", (3, 4, 13, 13)).ell("teal", (6, 7, 9, 10)).line("leaf", [(8, 4), (8, 1)], 1)


@icon
def spore_crown():
    ic = I(46).poly("cap", [(2, 10), (4, 5), (6, 7), (8, 3), (10, 7), (12, 5), (14, 10)]).rect("gill", (3, 10, 13, 12))
    return ic.px("teal", [(5, 8), (8, 6), (11, 8)])


@icon
def spore_mother_cap():
    ic = I(47).ell("cap", (2, 3, 14, 11)).rect("gill", (4, 10, 12, 12)).px("fat", [(5, 5), (9, 4), (11, 7), (7, 7)])
    return ic.px("teal", [(6, 9), (10, 9)])


@icon
def stolen_sect_relic():
    ic = I(48).poly("jade", [(6, 3), (10, 3), (12, 12), (4, 12)]).rect("bronze", (5, 12, 11, 13)).ell("jade", (6, 1, 10, 4))
    return ic.px("gold", [(8, 7)])


@icon
def stone_circlet():
    ic = I(49).ell("calcite", (2, 4, 14, 12)).ell("calcite", (4, 6, 12, 10))
    ic.layers[-1] = ("calcite", ic.layers[-1][1])
    ring = Icon(49)
    ring.layers = []
    d = ring._layer("calcite")
    d.ellipse((2, 4, 13, 12), outline=255, width=2)
    return ring.ell("slate", (7, 3, 9, 6))


@icon
def sulfur_core():
    return I(50).poly("sulfur", [(8, 2), (13, 7), (11, 13), (5, 13), (3, 7)]).ell("oil_sun", (6, 6, 10, 10))


@icon
def thornwalker_bark():
    ic = I(51).poly("thorn", [(4, 3), (11, 2), (12, 13), (5, 14)])
    return ic.px("thorn_tip", [(3, 6), (13, 5), (3, 10), (13, 10)]).line("wood_dark", [(7, 3), (8, 13)], 1)


@icon
def totem_shard():
    ic = I(52).poly("wood", [(4, 3), (12, 4), (11, 13), (5, 12)])
    return ic.px("ochre", [(6, 6), (9, 6)]).line("bone", [(6, 9), (10, 9)], 1)


@icon
def venom_gland():
    return I(53).ell("oil_blight", (3, 4, 12, 13)).line("red", [(5, 7), (8, 9), (10, 7)], 1).line("sinew", [(11, 5), (14, 2)], 1)


@icon
def warboss_cleaver_shard():
    return I(54).poly("rust", [(3, 12), (4, 4), (12, 2), (10, 7), (13, 10), (7, 13)]).line("iron", [(4, 4), (12, 2)], 1)


@icon
def warboss_tusk_charm():
    ic = I(55).line("string", [(3, 2), (8, 6), (13, 2)], 1).poly("tusk", [(7, 6), (10, 6), (9, 11), (7, 14)])
    return ic.px("cloth_r", [(5, 4), (11, 4)])


@icon
def warg_pelt():
    ic = I(56).poly("fur_rust", [(3, 4), (7, 5), (9, 5), (13, 4), (12, 8), (13, 12), (10, 13), (8, 12), (6, 13), (3, 12), (4, 8)])
    return ic.line("fur_dark", [(8, 5), (8, 12)], 2)


@icon
def wyvern_bone():
    ic = I(57).line("bone", [(4, 12), (12, 4)], 2).ell("bone", (2, 10, 6, 14)).ell("bone", (10, 2, 14, 6))
    return ic


@icon
def wyvern_scale():
    return I(58).poly("wyv_scale", [(8, 2), (13, 7), (12, 12), (8, 14), (4, 12), (3, 7)]).line("ember", [(8, 4), (8, 12)], 1)


# ---- wyvern gear (owner 2026-12-12: "the wyvern stuff has no textures"; these were flat 2-3 colour placeholders)

@icon
def wyvern_hide():
    ic = I(59).poly("wyv_hide", [(3, 4), (6, 3), (10, 4), (13, 3), (12, 8), (13, 12), (9, 13), (6, 12), (3, 13), (4, 8)])
    ic.poly("wyv_scale", [(6, 4), (10, 4), (10, 11), (6, 11)])                 # scaled back strip
    return ic.px("ember", [(8, 6), (8, 9)]).px("wyv_belly", [(4, 6), (12, 10)])


@icon
def wyvern_saddle():
    ic = I(60).poly("leather_d", [(2, 7), (5, 5), (11, 5), (14, 7), (13, 10), (3, 10)])
    ic.poly("leather_d", [(4, 4), (6, 2), (7, 5)]).poly("leather_d", [(10, 5), (11, 2), (12, 4)])  # pommel and cantle
    ic.rect("wyv_scale", (5, 6, 10, 8))                                          # scale-hide seat
    ic.line("leather_d", [(4, 10), (4, 14)], 1).line("leather_d", [(12, 10), (12, 14)], 1)
    return ic.rect("iron", (3, 13, 5, 14)).rect("iron", (11, 13, 13, 14)).px("ember", [(8, 9)])


@icon
def wyvern_bone_spear():
    ic = I(61).line("wyv_horn", [(2, 14), (10, 6)], 1).line("leather_d", [(6, 10), (8, 8)], 1)
    ic.poly("wyv_horn", [(10, 4), (13, 2), (14, 3), (12, 6), (10, 7), (9, 6)])  # fang head
    return ic.px("ember", [(12, 4)]).px("wyv_scale", [(2, 13), (3, 14)])


@icon
def wyvern_bone_greatsword():
    ic = I(62).poly("wyv_horn", [(5, 9), (12, 2), (14, 2), (14, 4), (7, 11)])   # bone blade
    ic.line("wyv_belly", [(7, 9), (13, 3)], 1)
    ic.line("wyv_scale", [(3, 9), (7, 13)], 2)                                  # scale guard
    ic.line("leather_d", [(2, 14), (5, 11)], 2)
    return ic.px("ember", [(5, 11), (10, 5)])


@icon
def wyvernhide_helmet():
    ic = I(63).poly("wyv_scale", [(3, 12), (3, 6), (5, 3), (11, 3), (13, 6), (13, 12), (11, 12), (11, 8), (5, 8), (5, 12)])
    ic.poly("wyv_horn", [(4, 4), (2, 1), (5, 3)]).poly("wyv_horn", [(12, 4), (14, 1), (11, 3)])   # swept horns
    return ic.line("ember", [(6, 7), (10, 7)], 1)


@icon
def wyvernhide_chestplate():
    ic = I(64).poly("wyv_scale", [(2, 3), (5, 2), (11, 2), (14, 3), (13, 7), (12, 14), (4, 14), (3, 7)])
    ic.poly("wyv_belly", [(6, 5), (10, 5), (10, 13), (6, 13)])                  # belly plates
    ic.line("leather_d", [(4, 3), (6, 6)], 1).line("leather_d", [(12, 3), (10, 6)], 1)
    return ic.px("ember", [(8, 4)])


@icon
def wyvernhide_leggings():
    ic = I(65).poly("wyv_hide", [(3, 2), (13, 2), (13, 14), (10, 14), (9, 6), (7, 6), (6, 14), (3, 14)])
    ic.rect("leather_d", (3, 2, 13, 3)).rect("wyv_scale", (4, 6, 6, 11)).rect("wyv_scale", (10, 6, 12, 11))
    return ic.px("ember", [(8, 3)])


@icon
def wyvernhide_boots():
    ic = I(66).poly("wyv_hide", [(2, 5), (6, 5), (6, 11), (7, 13), (2, 13)]).poly("wyv_hide", [(10, 5), (14, 5), (14, 13), (9, 13), (10, 11)])
    ic.rect("wyv_scale", (2, 5, 6, 7)).rect("wyv_scale", (10, 5, 14, 7))
    return ic.px("wyv_horn", [(1, 13), (8, 13)]).px("ember", [(4, 6), (12, 6)])


@icon
def blight_oil():
    ic = I(70).ell("glass", (3, 6, 13, 14)).rect("glass", (7, 3, 9, 6)).rect("cork", (6, 2, 10, 3))
    return ic.ell("oil_blight", (5, 9, 11, 13))


@icon
def frost_oil():
    ic = I(71).rect("glass", (6, 4, 10, 14)).rect("cork", (6, 2, 10, 3))
    return ic.rect("oil_frost", (7, 8, 9, 13)).px("ice", [(10, 6)])


@icon
def sun_oil():
    ic = I(72).poly("glass", [(8, 4), (12, 10), (10, 14), (6, 14), (4, 10)]).rect("cork", (7, 2, 9, 4))
    return ic.poly("oil_sun", [(6, 10), (10, 10), (9, 13), (7, 13)])


@icon
def briar_heartwood():
    ic = I(73).poly("wood_dark", [(3, 6), (8, 3), (13, 6), (12, 12), (7, 14), (3, 11)]).ell("heart", (5, 6, 11, 12))
    return ic.line("sap", [(6, 8), (8, 9), (10, 7)], 1).px("thorn_tip", [(2, 8), (13, 9), (8, 2)])


@icon
def guild_hall_charter():
    ic = I(74).rect("parchment", (3, 3, 12, 13)).ell("parchment", (10, 2, 14, 6))
    ic.line("ink", [(5, 6), (10, 6)], 1).line("ink", [(5, 8), (9, 8)], 1)
    return ic.ell("wax", (5, 10, 9, 14)).line("cloth_r", [(7, 13), (6, 15)], 1)


@icon
def stillwater_draught():
    ic = I(75).ell("glass", (3, 6, 13, 15)).rect("glass", (6, 3, 10, 6)).rect("wax", (5, 2, 11, 3))
    return ic.ell("still_water", (5, 9, 11, 14))



@icon
def gnawer_tooth():
    ic = I(91).poly("crystal_v", [(6, 2), (10, 2), (11, 9), (9, 14), (7, 14), (5, 9)])
    return ic.rect("skin_in", (5, 11, 11, 14)).line("crystal_c", [(8, 3), (8, 8)], 1)


@icon
def lantern_chitin():
    ic = I(92).poly("plate_rust", [(2, 6), (8, 3), (14, 6), (13, 12), (8, 14), (3, 12)])
    return ic.poly("lantern", [(5, 7), (8, 5), (11, 7), (10, 10), (8, 11), (6, 10)])


@icon
def silkfang_silk():
    ic = I(93).ell("silk", (3, 4, 13, 13))
    return ic.line("web_glow", [(4, 6), (12, 11)], 1).line("silk", [(12, 3), (14, 1)], 1)


@icon
def loom_heartsilk():
    ic = I(94).rect("wood", (2, 2, 13, 3)).rect("wood", (2, 12, 13, 13)).rect("wood", (2, 3, 3, 12)).rect("wood", (12, 3, 13, 12))
    return ic.rect("web_glow", (4, 4, 11, 11)).px("silk", [(6, 6), (9, 9), (6, 9), (9, 6)])


@icon
def rampager_tusk():
    ic = I(95).poly("tusk", [(3, 14), (4, 9), (7, 5), (11, 2), (13, 3), (10, 6), (8, 10), (6, 14)])
    return ic.rect("moss", (2, 12, 7, 14))


@icon
def gravemoth_dust():
    ic = I(96).ell("glass", (4, 5, 12, 15)).rect("glass", (6, 2, 10, 5)).rect("cork", (5, 1, 11, 2))
    return ic.ell("dust", (5, 8, 11, 14))

@icon
def scalekin_shell():
    ic = I(97).poly("calcite", [(3, 4), (8, 2), (13, 4), (13, 10), (8, 14), (3, 10)])
    ic.line("slate", [(8, 3), (8, 13)], 1).line("slate", [(4, 8), (12, 8)], 1)
    return ic.px("salt", [(5, 5), (11, 6), (6, 11), (10, 11)]).px("moss", [(3, 9), (13, 5)])


@icon
def vow_ember():
    ic = I(98).ell("iron", (4, 9, 12, 15)).poly("crystal_c", [(8, 2), (11, 7), (10, 11), (6, 11), (5, 7)])
    return ic.poly("glass", [(8, 5), (9, 8), (8, 10), (7, 8)]).rect("rust", (5, 13, 11, 14))


@icon
def rime_shard():
    ic = I(99).poly("ice", [(7, 1), (10, 4), (11, 11), (8, 15), (5, 11), (6, 4)])
    return ic.line("glass", [(8, 3), (8, 12)], 1).px("slate", [(6, 12), (10, 10)])


@icon
def grave_salt():
    ic = I(100).ell("leather_d", (3, 8, 13, 15)).rect("leather_d", (6, 6, 10, 9)).line("string", [(5, 8), (11, 8)], 1)
    return ic.poly("salt", [(5, 6), (7, 3), (9, 3), (11, 6)]).px("salt", [(4, 11), (12, 12), (8, 13)])


@icon
def hobgoblin_spearhead():
    ic = I(101).poly("iron", [(12, 1), (14, 3), (12, 9), (8, 11), (5, 8), (7, 4)]).line("needle", [(12, 3), (7, 9)], 1)
    return ic.line("wood_dark", [(6, 10), (3, 13)], 2).px("cloth_r", [(4, 10), (3, 11), (6, 12), (7, 12)])   # snapped shaft


@icon
def sworn_blade_shard():
    ic = I(102).poly("needle", [(6, 2), (10, 1), (11, 6), (9, 8), (11, 11), (8, 15), (5, 12), (6, 8), (4, 5)])
    return ic.line("crystal_c", [(5, 6), (8, 8), (10, 7)], 1).px("web_glow", [(8, 11), (7, 12)])


@icon
def dusk_edge():
    ic = I(103).poly("chitin", [(3, 14), (2, 11), (6, 5), (13, 1), (14, 3), (9, 8), (6, 13)])
    return ic.line("magenta", [(3, 14), (6, 13), (9, 8), (14, 3)], 1).px("amber", [(4, 11)])


def main():
    sheet = None
    if "--sheet" in sys.argv:
        sheet = Path(sys.argv[sys.argv.index("--sheet") + 1])
    images = {}
    for name, fn in ICONS.items():
        im = fn().render()
        im.save(OUT / f"{name}.png")
        images[name] = im
    print(f"wrote {len(images)} icons")
    if sheet:
        cols = 12
        rows = (len(images) + cols - 1) // cols
        S = Image.new("RGBA", (cols * 72, rows * 72), (60, 64, 72, 255))
        for i, (n, im) in enumerate(images.items()):
            S.paste(im.resize((64, 64), Image.NEAREST), ((i % cols) * 72 + 4, (i // cols) * 72 + 4), im.resize((64, 64), Image.NEAREST))
        S.save(sheet)


if __name__ == "__main__":
    main()
