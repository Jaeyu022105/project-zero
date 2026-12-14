"""Draw the Hunter's Road guide book: item icon, 3D hand model texture, the open-book
GUI sheet and the chapter icons (DESIGN-DOCUMENT.md §27).

Run from the repo root:  python tools/textures/hunters_road_book.py

Outputs
  textures/item/hunters_road.png          16x16 inventory icon
  textures/item/hunters_road_3d.png       32x32 texture for the 3D in-hand model
  textures/gui/guide/book.png             512x256 sheet: the spread + every UI sprite
  textures/gui/guide/chapter_icons.png    7 ink icons, 24x24 each, in one row
The sprite rectangles are listed in SPRITES below and mirrored in GuideBookArt.java
(the builder copies them from the comment block this script prints).
"""
from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

from pz_art import save

ROOT = Path("src/main/resources/assets/projectzero/textures")

# ---- palette: System navy leather, cyan inlay, worn brass, warm parchment ----
LEATHER = [(9, 14, 26), (14, 22, 38), (21, 33, 54), (31, 47, 74), (44, 64, 96)]
CYAN = [(22, 92, 128), (40, 150, 196), (63, 208, 255), (150, 236, 255), (220, 250, 255)]
BRASS = [(84, 58, 26), (132, 96, 44), (186, 142, 70), (228, 192, 118)]
PAPER = [(150, 128, 98), (186, 164, 128), (214, 196, 160), (230, 216, 184), (241, 231, 204)]
INK = (34, 46, 66)
INK_SOFT = (92, 104, 120)
RIBBON = [(70, 18, 30), (112, 30, 44), (150, 46, 60), (186, 76, 86)]
WAX = [(18, 50, 84), (28, 78, 124), (44, 112, 168), (90, 168, 220)]


def rgba(c, a=255):
    return (*c[:3], a)


# =====================================================================================
# 1. Item icon (16x16): a closed navy book, cyan glyph on the cover, brass corners,
#    page block on the right, red ribbon tail at the bottom.
# =====================================================================================
def item_icon():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = im.load()
    # page block (seen on the fore-edge, lower right)
    for y in range(3, 14):
        p[13, y] = rgba(PAPER[3] if y % 2 else PAPER[2])
    for x in range(4, 14):
        p[x, 14] = rgba(PAPER[1] if x % 2 else PAPER[2])
    p[13, 14] = rgba(PAPER[0])
    # cover
    for y in range(1, 14):
        for x in range(2, 13):
            edge = x in (2, 12) or y in (1, 13)
            if edge:
                p[x, y] = rgba(LEATHER[0])
            else:
                lit = (x + (13 - y)) / 22
                p[x, y] = rgba(LEATHER[2] if lit > 0.62 else LEATHER[1] if lit < 0.35 else LEATHER[2 if (x + y) % 5 else 1])
    # spine (left), darker with two raised bands
    for y in range(1, 14):
        p[2, y] = rgba(LEATHER[0]); p[3, y] = rgba(LEATHER[3] if y in (3, 11) else LEATHER[1])
    # brass corner caps
    for (x, y) in ((11, 2), (11, 12), (12, 1), (12, 13)):
        p[x, y] = rgba(BRASS[2])
    p[12, 2] = rgba(BRASS[1]); p[12, 12] = rgba(BRASS[1]); p[11, 1] = rgba(BRASS[1]); p[11, 13] = rgba(BRASS[0])
    # cover glyph: a cyan road-diamond with a line running through it (the "road")
    for y in range(3, 12):
        p[7, y] = rgba(CYAN[1] if y not in (6, 7, 8) else CYAN[2])
    for d, c in ((0, CYAN[4]), (1, CYAN[2]), (2, CYAN[1])):
        for (x, y) in ((7 - d, 7 - (2 - d)), (7 + d, 7 - (2 - d)), (7 - d, 7 + (2 - d)), (7 + d, 7 + (2 - d))):
            p[x, y] = rgba(c)
    p[7, 7] = rgba(CYAN[4])
    p[5, 3] = rgba(CYAN[0]); p[9, 11] = rgba(CYAN[0])
    # ribbon tail under the book
    p[9, 14] = rgba(RIBBON[2]); p[9, 15] = rgba(RIBBON[1]); p[10, 15] = rgba(RIBBON[0])
    return im


# =====================================================================================
# 2. 3D model texture (32x32). Regions (u,v,w,h) in 16-unit model space = 2px per unit:
#    cover front  (0,0,20,26)   cover back (0,0,...) reuses front without glyph -> (20,0) strip
#    spine        (20,0,4,26)   page fore-edge (24,0,4,26)  page top/bottom (0,26,20,4)
# =====================================================================================
def model_texture():
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    p = im.load()
    rng = random.Random(27)
    for y in range(26):
        for x in range(20):
            edge = x in (0, 19) or y in (0, 25)
            base = LEATHER[0] if edge else LEATHER[2 if rng.random() > 0.3 else 1]
            p[x, y] = rgba(base)
    # brass corners
    for (cx, cy) in ((1, 1), (18, 1), (1, 24), (18, 24)):
        for dx in (0, -1 if cx > 9 else 1):
            for dy in (0, -1 if cy > 12 else 1):
                p[cx + dx, cy + dy] = rgba(BRASS[2 if dx == 0 and dy == 0 else 1])
    # glyph (scaled road-diamond)
    cx, cy = 10, 13
    for y in range(4, 23):
        p[cx, y] = rgba(CYAN[1]); p[cx - 1, y] = rgba(CYAN[0])
    for r in range(0, 6):
        for sx, sy in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
            x, y = cx + sx * r, cy + sy * (5 - r)
            if 0 <= x < 20:
                p[x, y] = rgba(CYAN[2] if r % 2 == 0 else CYAN[1])
    p[cx, cy] = rgba(CYAN[4]); p[cx - 1, cy] = rgba(CYAN[3])
    # spine with raised bands
    for y in range(26):
        for x in range(20, 24):
            band = y in (3, 4, 21, 22)
            p[x, y] = rgba(LEATHER[3] if band else (LEATHER[1] if x in (20, 23) else LEATHER[2]))
        if y in (11, 12, 13, 14):
            p[21, y] = rgba(CYAN[1]); p[22, y] = rgba(CYAN[2])
    # fore-edge pages
    for y in range(26):
        for x in range(24, 28):
            p[x, y] = rgba(PAPER[3] if (y + x) % 3 else PAPER[2])
    # top/bottom page edge
    for y in range(26, 30):
        for x in range(20):
            p[x, y] = rgba(PAPER[3] if x % 3 else PAPER[1])
    # ribbon strip (for the ribbon tail element)
    for y in range(26, 32):
        p[28, y] = rgba(RIBBON[2]); p[29, y] = rgba(RIBBON[1])
    return im


# =====================================================================================
# 3. GUI sheet 512x256. The spread is 300x190 at (0,0). Sprites live to the right.
# =====================================================================================
SPREAD = (0, 0, 300, 190)
SPRITES = {
    # name: (u, v, w, h)
    "tab": (304, 0, 22, 20),            # chapter ribbon tab, resting
    "tab_selected": (328, 0, 26, 20),   # sticks out 4px further
    "tab_sealed": (356, 0, 22, 20),     # planned chapter: dull with a wax dot
    "state_locked": (304, 24, 9, 9),
    "state_open": (314, 24, 9, 9),
    "state_ready": (324, 24, 9, 9),
    "state_claimed": (334, 24, 9, 9),
    "row_hover": (304, 36, 118, 12),    # translucent ink wash behind a hovered entry row
    "row_selected": (304, 50, 118, 12),
    "claim": (304, 64, 54, 18),
    "claim_hover": (360, 64, 54, 18),
    "claim_disabled": (416, 64, 54, 18),
    "bar_frame": (304, 86, 104, 7),
    "bar_fill": (304, 95, 100, 3),      # drawn inside the frame at +2,+2, cropped to progress
    "arrow_prev": (412, 86, 14, 10),
    "arrow_prev_hover": (428, 86, 14, 10),
    "arrow_next": (444, 86, 14, 10),
    "arrow_next_hover": (460, 86, 14, 10),
    "stamp_recorded": (304, 102, 44, 44),   # cyan ink stamp over a claimed entry's page
    "seal_wax": (352, 102, 40, 44),         # wax seal + cord for a planned (sealed) chapter
    "reward_slot": (396, 102, 20, 20),      # slot frame for one reward item
    "divider": (304, 150, 120, 5),          # ink rule with a diamond, under page headers
    "glint": (420, 102, 16, 16),            # 4-frame sparkle strip, 16x16 each, for "ready"
}


def paper_page(w, h, seed, gutter_side):
    """Warm parchment with soft fibre noise, darkening toward the spine gutter."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (w, h))
    p = im.load()
    # low-frequency blotches
    blot = [[rng.random() for _ in range(w // 12 + 3)] for _ in range(h // 12 + 3)]
    for y in range(h):
        for x in range(w):
            gx, gy = x / 12, y / 12
            ix, iy = int(gx), int(gy)
            fx, fy = gx - ix, gy - iy
            fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
            b = (blot[iy][ix] * (1 - fx) + blot[iy][ix + 1] * fx) * (1 - fy) + \
                (blot[iy + 1][ix] * (1 - fx) + blot[iy + 1][ix + 1] * fx) * fy
            g = x if gutter_side == "left" else (w - 1 - x)
            gutter = max(0.0, 1.0 - g / 30.0) ** 1.8
            edge = max(0.0, 1.0 - min(y, h - 1 - y, (w - 1 - x) if gutter_side == "left" else x) / 6.0) ** 2
            v = 3.3 + (b - 0.5) * 0.7 - gutter * 2.6 - edge * 0.8
            if rng.random() < 0.035:
                v -= 0.45  # fibre fleck
            i = max(0, min(len(PAPER) - 2, int(v)))
            f = max(0.0, min(1.0, v - i))
            c = tuple(round(PAPER[i][k] * (1 - f) + PAPER[i + 1][k] * f) for k in range(3))
            p[x, y] = rgba(c)
    return im


def draw_spread():
    W, H = SPREAD[2], SPREAD[3]
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    rng = random.Random(9)
    # --- leather cover behind the pages, rounded corners ---
    for y in range(H):
        for x in range(W):
            cx = min(x, W - 1 - x); cy = min(y, H - 1 - y)
            if cx + cy < 3:
                continue
            edge = cx == 0 or cy == 0
            n = rng.random()
            c = LEATHER[0] if edge else LEATHER[1] if cx < 3 or cy < 3 else (LEATHER[2] if n > 0.25 else LEATHER[1])
            if not edge and (cx in (4,) or cy in (4,)) and (x + y) % 4 < 2 and cx >= 4 and cy >= 4:
                c = CYAN[0]  # stitched cyan seam just inside the edge
            im.putpixel((x, y), rgba(c))
    # brass corner caps
    for (ox, oy, sx, sy) in ((0, 0, 1, 1), (W - 1, 0, -1, 1), (0, H - 1, 1, -1), (W - 1, H - 1, -1, -1)):
        for i in range(9):
            for j in range(9 - i):
                if i + j < 3:
                    continue
                c = BRASS[3] if i + j == 3 else BRASS[2] if (i == 1 or j == 1) else BRASS[1]
                if i + j == 8:
                    c = BRASS[0]
                im.putpixel((ox + sx * i, oy + sy * j), rgba(c))
    # --- page stacks (a few offset sheets under each page) ---
    PL = (10, 8, 148, 182)   # left page box x0,y0,x1,y1
    PR = (152, 8, 290, 182)
    for k, shade in ((3, PAPER[0]), (2, PAPER[1]), (1, PAPER[2])):
        d.rectangle((PL[0] - k + 1, PL[1] + k, PL[2], PL[3] + k), fill=rgba(shade))
        d.rectangle((PR[0], PR[1] + k, PR[2] + k - 1, PR[3] + k), fill=rgba(shade))
    left = paper_page(PL[2] - PL[0] + 1, PL[3] - PL[1] + 1, 3, "right")
    right = paper_page(PR[2] - PR[0] + 1, PR[3] - PR[1] + 1, 4, "left")
    im.alpha_composite(left, (PL[0], PL[1]))
    im.alpha_composite(right, (PR[0], PR[1]))
    # spine gutter
    for x in range(PL[2] + 1, PR[0]):
        for y in range(PL[1] - 2, PL[3] + 4):
            im.putpixel((x, y), rgba(PAPER[0] if y < PL[3] + 1 else LEATHER[1]))
    # top-centre ribbon bookmark hanging over the left page's top edge
    for y in range(2, 30):
        for x in range(143, 147):
            c = RIBBON[1] if x in (143,) else RIBBON[2] if x == 146 else RIBBON[3] if y < 12 else RIBBON[2]
            im.putpixel((x, y), rgba(c))
    for x in range(143, 147):  # notched tail
        im.putpixel((x, 30), rgba(RIBBON[0]) if x in (143, 146) else (0, 0, 0, 0))
    # faint printed corner flourishes in ink (cyan-ish System ink, low alpha)
    for (px, py, sx) in ((PL[0] + 6, PL[1] + 6, 1), (PR[2] - 6, PR[1] + 6, -1)):
        for i in range(10):
            im.putpixel((px + sx * i, py), rgba(CYAN[0], 120))
            im.putpixel((px, py + i), rgba(CYAN[0], 120))
        im.putpixel((px + sx, py + 1), rgba(CYAN[1], 160))
    for (px, py, sx) in ((PL[0] + 6, PL[3] - 6, 1), (PR[2] - 6, PR[3] - 6, -1)):
        for i in range(10):
            im.putpixel((px + sx * i, py), rgba(CYAN[0], 120))
            im.putpixel((px, py - i), rgba(CYAN[0], 120))
    return im


def tab(selected=False, sealed=False):
    w = 26 if selected else 22
    im = Image.new("RGBA", (w, 20), (0, 0, 0, 0))
    base = RIBBON if not sealed else [(40, 44, 52), (60, 64, 74), (78, 84, 96), (98, 104, 116)]
    if not selected and not sealed:
        base = [(16, 48, 70), (24, 74, 104), (34, 104, 140), (58, 140, 180)]  # cyan-navy cloth
    for y in range(1, 19):
        for x in range(0, w - 1):
            if x == w - 2 and y in (1, 18):
                continue
            c = base[1] if y in (1, 18) or x == w - 2 else base[2] if y % 4 else base[1] if x % 2 else base[2]
            if y == 2:
                c = base[3]
            im.putpixel((x, y), rgba(c))
    for y in range(2, 18):  # shadow edge
        im.putpixel((w - 1, y), rgba(base[0]))
    if sealed:
        for (x, y) in ((w - 8, 9), (w - 7, 9), (w - 8, 10), (w - 7, 10), (w - 9, 10), (w - 6, 10), (w - 8, 11), (w - 7, 11)):
            im.putpixel((x, y), rgba(WAX[2]))
    return im


def state_icon(kind):
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    p = im.load()
    if kind == "locked":  # small padlock in soft ink
        for x in range(2, 7):
            for y in range(4, 8):
                p[x, y] = rgba(INK_SOFT)
        for (x, y) in ((3, 1), (4, 1), (5, 1), (2, 2), (6, 2), (2, 3), (6, 3)):
            p[x, y] = rgba(INK_SOFT)
        p[4, 5] = rgba(PAPER[3])
    else:
        pts = [(4, 0), (5, 1), (6, 2), (7, 3), (8, 4), (7, 5), (6, 6), (5, 7), (4, 8), (3, 7), (2, 6), (1, 5), (0, 4), (1, 3), (2, 2), (3, 1)]
        ring = {"open": INK, "ready": CYAN[2], "claimed": CYAN[1]}[kind]
        for (x, y) in pts:
            p[x, y] = rgba(ring)
        if kind == "ready":
            for y in range(9):
                for x in range(9):
                    if abs(x - 4) + abs(y - 4) <= 2:
                        p[x, y] = rgba(CYAN[3] if abs(x - 4) + abs(y - 4) <= 1 else CYAN[2])
            p[4, 4] = rgba(CYAN[4])
        if kind == "claimed":
            for y in range(9):
                for x in range(9):
                    if abs(x - 4) + abs(y - 4) <= 3:
                        p[x, y] = rgba(CYAN[1])
            for (x, y) in ((2, 4), (3, 5), (4, 6), (5, 5), (6, 4), (6, 3)):  # check
                p[x, y] = rgba(PAPER[4])
    return im


def row_wash(selected):
    im = Image.new("RGBA", (118, 12), (0, 0, 0, 0))
    for y in range(12):
        for x in range(118):
            fade = min(1.0, x / 6) * min(1.0, (117 - x) / 18)
            a = (70 if selected else 38) * fade
            if selected and x < 2:
                im.putpixel((x, y), rgba(CYAN[1], 220)); continue
            im.putpixel((x, y), rgba(CYAN[0] if selected else INK, int(a)))
    return im


def claim_button(state):
    im = Image.new("RGBA", (54, 18), (0, 0, 0, 0))
    if state == "disabled":
        face, rim, hi = (70, 76, 88), (48, 52, 60), (96, 102, 114)
    elif state == "hover":
        face, rim, hi = LEATHER[3], CYAN[3], CYAN[4]
    else:
        face, rim, hi = LEATHER[2], CYAN[2], CYAN[3]
    for y in range(18):
        for x in range(54):
            cut = (x + y < 3) or ((53 - x) + y < 3) or (x + (17 - y) < 3) or ((53 - x) + (17 - y) < 3)
            if cut:
                continue
            onrim = x in (0, 53) or y in (0, 17) or x + y == 3 or (53 - x) + y == 3 or x + (17 - y) == 3 or (53 - x) + (17 - y) == 3
            if onrim:
                im.putpixel((x, y), rgba(rim))
            elif y == 1 or x == 1:
                im.putpixel((x, y), rgba(hi, 140))
            elif y >= 15:
                im.putpixel((x, y), rgba(LEATHER[0] if state != "disabled" else (40, 44, 50)))
            else:
                im.putpixel((x, y), rgba(face))
    # little diamond studs left and right; the word CLAIM is drawn by the game font
    for cx in (6, 47):
        for (dx, dy) in ((0, -2), (-1, -1), (0, -1), (1, -1), (-2, 0), (-1, 0), (0, 0), (1, 0), (2, 0), (-1, 1), (0, 1), (1, 1), (0, 2)):
            im.putpixel((cx + dx, 8 + dy), rgba(rim if (dx, dy) != (0, 0) else hi))
    return im


def bar_frame():
    im = Image.new("RGBA", (104, 7), (0, 0, 0, 0))
    for x in range(104):
        for y in range(7):
            if (x in (0, 103)) and y in (0, 6):
                continue
            if x in (0, 103) or y in (0, 6):
                im.putpixel((x, y), rgba(INK))
            elif x == 1 or y == 1 or x == 102 or y == 5:
                im.putpixel((x, y), rgba(PAPER[1]))
            else:
                im.putpixel((x, y), rgba(PAPER[2]))
    return im


def bar_fill():
    im = Image.new("RGBA", (100, 3))
    for x in range(100):
        im.putpixel((x, 0), rgba(CYAN[3]))
        im.putpixel((x, 1), rgba(CYAN[2] if x % 8 else CYAN[3]))
        im.putpixel((x, 2), rgba(CYAN[1]))
    return im


def arrow(direction, hover):
    im = Image.new("RGBA", (14, 10), (0, 0, 0, 0))
    col = CYAN[2] if hover else INK
    shaft = CYAN[1] if hover else INK_SOFT
    for i in range(5):
        for y in range(5 - i, 5 + i):
            x = i if direction == "prev" else 13 - i
            im.putpixel((x, y), rgba(col))
    for x in range(5, 13) if direction == "prev" else range(1, 9):
        im.putpixel((x, 4), rgba(shaft)); im.putpixel((x, 5), rgba(shaft))
    return im


def stamp_recorded():
    """A round System ink stamp, slightly rotated and broken like a real stamp."""
    S = 44
    big = Image.new("RGBA", (S * 4, S * 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    c = rgba(CYAN[1], 200)
    d.ellipse((6, 6, S * 4 - 7, S * 4 - 7), outline=c, width=10)
    d.ellipse((26, 26, S * 4 - 27, S * 4 - 27), outline=c, width=4)
    # centre road-diamond
    m = S * 2
    d.polygon([(m, m - 34), (m + 24, m), (m, m + 34), (m - 24, m)], outline=c, width=7)
    d.line((m, m - 52, m, m + 52), fill=c, width=6)
    # ticks around the ring like a dial
    for k in range(24):
        a = k * math.tau / 24
        r0, r1 = S * 2 - 30, S * 2 - 22
        d.line((m + r0 * math.cos(a), m + r0 * math.sin(a), m + r1 * math.cos(a), m + r1 * math.sin(a)), fill=c, width=3)
    big = big.rotate(-14, resample=Image.BICUBIC)
    im = big.resize((S, S), Image.LANCZOS)
    # quantise alpha to a pixel-art stamp and knock out a few specks (uneven ink)
    rng = random.Random(5)
    p = im.load()
    for y in range(S):
        for x in range(S):
            a = p[x, y][3]
            if a < 70 or rng.random() < 0.07:
                p[x, y] = (0, 0, 0, 0)
            else:
                p[x, y] = rgba(CYAN[1] if a > 150 else CYAN[0], 210 if a > 150 else 150)
    return im


def seal_wax():
    im = Image.new("RGBA", (40, 44), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # cord
    for y in range(0, 14):
        im.putpixel((19, y), rgba(BRASS[1])); im.putpixel((20, y), rgba(BRASS[2]))
    # blob with lumpy rim
    rng = random.Random(11)
    cx, cy = 20, 26
    for y in range(44):
        for x in range(40):
            a = math.atan2(y - cy, x - cx)
            r = 15 + 1.6 * math.sin(a * 5 + 0.7) + 0.8 * math.sin(a * 9)
            dist = math.hypot(x - cx, y - cy)
            if dist <= r:
                shade = 2 if (x - cx) + (y - cy) < -6 else 1 if (x - cx) + (y - cy) < 8 else 0
                if dist > r - 1.2:
                    shade = 0
                im.putpixel((x, y), rgba(WAX[shade + (1 if dist < 9 else 0)]))
    # pressed crown glyph (the Crowns are sealed): three points over a band
    for x in range(13, 28):
        im.putpixel((x, 30), rgba(WAX[0]))
        im.putpixel((x, 31), rgba(WAX[3]))
    for (px, top) in ((14, 21), (20, 19), (26, 21)):
        for y in range(top, 30):
            w = (y - top) // 3
            for dx in range(-w, w + 1):
                if 13 <= px + dx <= 27:
                    im.putpixel((px + dx, y), rgba(WAX[0] if dx == -w else WAX[3] if dx == w else WAX[1]))
    return im


def reward_slot():
    im = Image.new("RGBA", (20, 20), (0, 0, 0, 0))
    for y in range(20):
        for x in range(20):
            if x in (0, 19) or y in (0, 19):
                if not (x in (0, 19) and y in (0, 19)):
                    im.putpixel((x, y), rgba(INK, 200))
            elif x == 1 or y == 1:
                im.putpixel((x, y), rgba(PAPER[0], 160))
            else:
                im.putpixel((x, y), rgba(PAPER[1], 110))
    return im


def divider():
    im = Image.new("RGBA", (120, 5), (0, 0, 0, 0))
    for x in range(120):
        fade = min(1.0, x / 30, (119 - x) / 30)
        if fade > 0:
            im.putpixel((x, 2), rgba(INK, int(60 + 150 * fade)))
    for (dx, dy) in ((0, -2), (-1, -1), (1, -1), (-2, 0), (2, 0), (-1, 1), (1, 1), (0, 2)):
        im.putpixel((60 + dx, 2 + dy), rgba(CYAN[1]))
    im.putpixel((60, 2), rgba(CYAN[3]))
    return im


def glint_strip():
    im = Image.new("RGBA", (64, 16), (0, 0, 0, 0))
    for f, r in enumerate((2, 4, 6, 3)):
        ox = f * 16
        for i in range(-r, r + 1):
            a = int(255 * (1 - abs(i) / (r + 1)))
            im.putpixel((ox + 8 + i, 8), rgba(CYAN[4], a))
            im.putpixel((ox + 8, 8 + i), rgba(CYAN[4], a))
        im.putpixel((ox + 8, 8), rgba((255, 255, 255)))
    return im


def gui_sheet():
    sheet = Image.new("RGBA", (512, 256), (0, 0, 0, 0))
    sheet.alpha_composite(draw_spread(), (0, 0))
    put = lambda name, img: sheet.alpha_composite(img, SPRITES[name][:2])
    put("tab", tab()); put("tab_selected", tab(selected=True)); put("tab_sealed", tab(sealed=True))
    for k in ("locked", "open", "ready", "claimed"):
        put("state_" + k, state_icon(k))
    put("row_hover", row_wash(False)); put("row_selected", row_wash(True))
    put("claim", claim_button("normal")); put("claim_hover", claim_button("hover")); put("claim_disabled", claim_button("disabled"))
    put("bar_frame", bar_frame()); put("bar_fill", bar_fill())
    put("arrow_prev", arrow("prev", False)); put("arrow_prev_hover", arrow("prev", True))
    put("arrow_next", arrow("next", False)); put("arrow_next_hover", arrow("next", True))
    put("stamp_recorded", stamp_recorded()); put("seal_wax", seal_wax())
    put("reward_slot", reward_slot()); put("divider", divider())
    sheet.alpha_composite(glint_strip(), SPRITES["glint"][:2])
    return sheet


# =====================================================================================
# 4. Chapter icons: 24x24 ink drawings, one per chapter, in a 168x24 row.
#    Order: I shed lantern, II kneeling door, III tower, IV seal & wolf-chain,
#    V coral swarm, VI crown, Field Records quill.
# =====================================================================================
CHAPTERS = ["weakest_hunter", "hidden_test", "the_rise", "continents_seal", "swarm_isle", "war_of_crowns", "field_records"]


def icon(name):
    S = 24 * 4
    big = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    ink = rgba(INK)
    cy = rgba(CYAN[1])
    w = 6
    if name == "weakest_hunter":      # a hanging lantern with a small flame (waking in the shed)
        d.line((48, 4, 48, 18), fill=ink, width=w)
        d.arc((34, 6, 62, 30), 200, 340, fill=ink, width=w)
        d.polygon([(30, 30), (66, 30), (60, 78), (36, 78)], outline=ink, width=w)
        d.line((26, 82, 70, 82), fill=ink, width=w + 2)
        d.ellipse((40, 44, 56, 68), fill=cy)
        d.ellipse((45, 52, 51, 64), fill=rgba(CYAN[4]))
    elif name == "hidden_test":       # an arched great door with a kneeling figure before it
        d.arc((22, 6, 74, 58), 180, 360, fill=ink, width=w)
        d.line((22, 32, 22, 90), fill=ink, width=w); d.line((74, 32, 74, 90), fill=ink, width=w)
        d.line((48, 8, 48, 90), fill=ink, width=3)
        d.line((10, 90, 86, 90), fill=ink, width=w)
        d.ellipse((42, 56, 54, 68), fill=cy)          # kneeling head
        d.polygon([(38, 70), (58, 70), (62, 88), (34, 88)], fill=cy)
    elif name == "the_rise":          # a tall thorn tower with a light at its top
        d.polygon([(36, 90), (60, 90), (56, 26), (40, 26)], outline=ink, width=w)
        d.polygon([(36, 26), (60, 26), (48, 8)], outline=ink, width=w)
        for y in (44, 62, 80):
            d.line((38, y, 58, y), fill=ink, width=3)
        for (x0, y0, x1, y1) in ((36, 50, 24, 42), (60, 68, 72, 60), (36, 78, 26, 72)):
            d.line((x0, y0, x1, y1), fill=ink, width=4)
        d.ellipse((42, 30, 54, 42), fill=cy)
    elif name == "continents_seal":   # a round seal stamped with a four-point star (the continent's seal)
        d.ellipse((12, 12, 84, 84), outline=ink, width=w)
        d.ellipse((22, 22, 74, 74), outline=ink, width=3)
        d.polygon([(48, 26), (54, 42), (70, 48), (54, 54), (48, 70), (42, 54), (26, 48), (42, 42)], fill=cy)
        d.ellipse((44, 44, 52, 52), fill=rgba(CYAN[4]))
    elif name == "swarm_isle":        # an island under a coral-shelled swarm
        d.arc((8, 58, 88, 104), 180, 360, fill=ink, width=w)
        d.line((4, 84, 92, 84), fill=ink, width=4)
        for (x, y) in ((26, 28), (56, 16), (70, 42), (40, 46)):
            d.ellipse((x - 9, y - 6, x + 9, y + 6), fill=cy)
            d.line((x, y - 6, x, y + 6), fill=ink, width=3)
            d.line((x - 14, y - 10, x - 6, y - 2), fill=ink, width=4); d.line((x + 14, y - 10, x + 6, y - 2), fill=ink, width=4)
    elif name == "war_of_crowns":     # a cracked crown
        d.polygon([(14, 74), (82, 74), (86, 28), (66, 52), (48, 18), (30, 52), (10, 28)], outline=ink, width=w)
        d.line((14, 84, 82, 84), fill=ink, width=w)
        d.line((48, 30, 42, 50, 54, 60, 46, 76), fill=cy, width=5)
        for x in (22, 48, 74):
            d.ellipse((x - 5, 62, x + 5, 70), fill=cy)
    elif name == "field_records":     # a quill over tally marks
        for i, x in enumerate((16, 28, 40, 52)):
            d.line((x, 56, x, 88), fill=ink, width=w)
        d.line((10, 84, 60, 60), fill=ink, width=w)
        d.line((84, 6, 52, 74), fill=cy, width=6)
        d.polygon([(84, 6), (70, 18), (60, 50), (66, 52), (80, 26)], fill=cy)
    im = big.resize((24, 24), Image.LANCZOS)
    p = im.load()
    for y in range(24):
        for x in range(24):
            r, g, b, a = p[x, y]
            if a < 90:
                p[x, y] = (0, 0, 0, 0)
            else:
                cyanish = b > r + 40
                p[x, y] = rgba(CYAN[1] if cyanish else INK)
    return im


def chapter_icons():
    row = Image.new("RGBA", (24 * len(CHAPTERS), 24), (0, 0, 0, 0))
    for i, n in enumerate(CHAPTERS):
        row.alpha_composite(icon(n), (24 * i, 0))
    return row


def main():
    save(item_icon(), ROOT / "item/hunters_road.png")
    save(model_texture(), ROOT / "item/hunters_road_3d.png")
    save(gui_sheet(), ROOT / "gui/guide/book.png")
    save(chapter_icons(), ROOT / "gui/guide/chapter_icons.png")
    print("// GuideBookArt sprite table (u, v, w, h) on textures/gui/guide/book.png, 512x256")
    print(f"// SPREAD = {SPREAD}")
    for k, v in SPRITES.items():
        print(f"// {k:<18} = {v}")
    print("// chapter_icons.png: 24x24 each, order", CHAPTERS)


if __name__ == "__main__":
    main()
