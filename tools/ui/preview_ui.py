"""Preview renders of the Ranking window and the mob nameplates (not the game itself).

Mirrors the layout constants in RankingScreen.java and MobNameplateRenderer.java so the shapes can be
reviewed without a build. Text uses a stand-in monospace font sized to Minecraft's 6px advance.
Usage: python tools/ui/preview_ui.py <out_dir>
"""
import math
import sys
from PIL import Image, ImageDraw, ImageFont

S = 4  # output pixels per GUI pixel
FONT_PATH = "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf"


def argb(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >> 24) & 255)


class Canvas:
    def __init__(self, w, h, bg):
        self.img = Image.new("RGBA", (w * S, h * S), bg)
        self.fonts = {}

    def font(self, scale):
        k = round(scale * 100)
        if k not in self.fonts:
            self.fonts[k] = ImageFont.truetype(FONT_PATH, max(6, int(9.6 * S * scale)))
        return self.fonts[k]

    def layer(self):
        return Image.new("RGBA", self.img.size, (0, 0, 0, 0))

    def poly(self, pts, c):
        lay = self.layer()
        ImageDraw.Draw(lay).polygon([(x * S, y * S) for x, y in pts], fill=argb(c))
        self.img = Image.alpha_composite(self.img, lay)

    def fill(self, x0, y0, x1, y1, c):
        self.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], c)

    def outline(self, x, y, w, h, c):
        self.fill(x, y, x + w, y + 1, c)
        self.fill(x, y + h - 1, x + w, y + h, c)
        self.fill(x, y, x + 1, y + h, c)
        self.fill(x + w - 1, y, x + w, y + h, c)

    @staticmethod
    def width(text, scale=1.0):
        return len(text) * 6 * scale

    def text(self, t, x, y, c, scale=1.0, shadow=False):
        lay = self.layer()
        d = ImageDraw.Draw(lay)
        f = self.font(scale)
        if shadow:
            d.text(((x + scale) * S, (y + scale - 1) * S), t, font=f, fill=(20, 20, 20, argb(c)[3]))
        d.text((x * S, (y - 1) * S), t, font=f, fill=argb(c))
        self.img = Image.alpha_composite(self.img, lay)

    def center(self, t, cx, y, c, scale=1.0):
        self.text(t, cx - self.width(t, scale) / 2, y, c, scale, shadow=True)


# ---------------------------------------------------------------- ranking window
def ranking(out):
    W, H, ROW_TOP, ROW_H = 300, 252, 64, 14
    PAD = 20
    cv = Canvas(W + PAD * 2, H + PAD * 2, (34, 52, 44, 255))
    x, y = PAD, PAD
    cv.fill(x - 3, y - 3, x + W + 3, y + H + 3, 0x553FD0FF)
    cv.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF3FD0FF)
    cv.fill(x, y, x + W, y + H, 0xF00A1220)
    cv.fill(x, y, x + W, y + 26, 0xF0060C16)
    for (cx, cy, dx, dy) in [(x - 1, y - 1, 1, 1), (x + W, y - 1, -1, 1), (x - 1, y + H, 1, -1), (x + W, y + H, -1, -1)]:
        x0 = cx if dx > 0 else cx - 7
        y0 = cy if dy > 0 else cy - 7
        hy = cy if dy > 0 else cy - 1
        vx = cx if dx > 0 else cx - 1
        cv.fill(x0, hy, x0 + 8, hy + 2, 0xFFBFF4FF)
        cv.fill(vx, y0, vx + 2, y0 + 8, 0xFFBFF4FF)
    cv.fill(x + 12, y + 26, x + W - 12, y + 27, 0x803FD0FF)
    cv.fill(x + 12, y + ROW_TOP - 4, x + W - 12, y + ROW_TOP - 3, 0x803FD0FF)
    cv.fill(x + 12, y + H - 20, x + W - 12, y + H - 19, 0x803FD0FF)

    LABEL, VALUE, MUTED, HI = 0xFF7FE8FF, 0xFFFFFFFF, 0xFF8090A0, 0xFFFFD34D
    cv.center("HUNTER RANKINGS", x + W / 2, y + 9, LABEL)
    cv.center("ASSOCIATION REGISTRY  ·  14 HUNTERS", x + W / 2, y + 34, MUTED)
    hy = y + 48
    cv.text("#", x + 18, hy, LABEL)
    cv.text("HUNTER", x + 44, hy, LABEL)
    cv.text("RANK", x + 176, hy, LABEL)
    cv.text("LV", x + W - 18 - 12, hy, LABEL)

    ranks = {"E": 0xFF4CA8FF, "D": 0xFF55E075, "C": 0xFFFFE04D, "B": 0xFFFF9A3C, "A": 0xFFC060FF, "S": 0xFFFF4545}
    rows = [("Kaelthorn", 82, "A"), ("Mireval", 71, "A"), ("Dev", 64, "B"), ("Ashgrove", 55, "B"),
            ("Tarrow_", 48, "C"), ("Nyxie", 41, "C"), ("Holt", 33, "C"), ("brambleking", 27, "D"),
            ("Sef", 19, "D"), ("Quill", 12, "E")]
    podium = [0xFFFFD34D, 0xFFC8D6E0, 0xFFD08A4C]
    top_level = max(r[1] for r in rows)

    def row(ry, place, name, lv, rank, you, index):
        left, right = x + 12, x + W - 12
        if you:
            cv.fill(left, ry - 3, right, ry + ROW_H - 4, 0x4018A0D0)
            cv.fill(left, ry - 3, left + 2, ry + ROW_H - 4, 0xFF3FD0FF)
        elif index % 2 == 1:
            cv.fill(left, ry - 3, right, ry + ROW_H - 4, 0x200F2A40)
        if place <= 3:
            c = podium[place - 1]
            bx, by, w, h = x + 14, ry - 2, 20, 11
            cv.fill(bx + 1, by + 1, bx + w - 1, by + h - 1, c & 0x60FFFFFF)
            cv.fill(bx, by, bx + w - 3, by + 1, c)
            cv.fill(bx, by + h - 1, bx + w, by + h, c)
            cv.fill(bx, by, bx + 1, by + h, c)
            cv.fill(bx + w - 1, by + 3, bx + w, by + h, c)
            cv.fill(bx + w - 3, by + 1, bx + w - 2, by + 2, c)
            cv.fill(bx + w - 2, by + 2, bx + w - 1, by + 3, c)
            cv.center(str(place), x + 24, ry, c)
        else:
            cv.center(str(place), x + 24, ry, MUTED)
        cv.text(name, x + 44, ry, HI if you else VALUE, shadow=False)
        if you:
            cx = x + 48 + cv.width(name)
            cv.fill(cx, ry - 1, cx + 18 + 4, ry + 9, 0x803FD0FF)
            cv.text("YOU", cx + 2, ry, 0xFF060C16)
        rc = ranks[rank]
        bx = x + 182
        cv.fill(bx, ry - 2, bx + 13, ry + 10, 0xFF0E2234)
        cv.outline(bx, ry - 2, 13, 12, rc)
        cv.center(rank, bx + 7, ry, rc)
        lvs = str(lv)
        cv.text(lvs, right - 6 - cv.width(lvs), ry, VALUE)
        barx, barw = x + 206, 46
        f = min(1, lv / max(top_level, 50))
        cv.fill(barx, ry + 3, barx + barw, ry + 5, 0xFF1A2A3A)
        cv.fill(barx, ry + 3, barx + max(1, round(barw * f)), ry + 5, rc)

    for i, (n, lv, rk) in enumerate(rows):
        row(y + ROW_TOP + i * ROW_H, i + 1, n, lv, rk, False, i)
    sy = y + ROW_TOP + len(rows) * ROW_H + 2
    cv.center("· · ·", x + W / 2, sy, 0xFF1F5A78)
    row(sy + 10, 13, "Jaime", 9, "E", True, 11)
    cv.text("Rank follows level. Climb by clearing gates.", x + 14, y + H - 13, MUTED)
    cv.img.save(out)


# ---------------------------------------------------------------- nameplates
def plate(cv, ox_center, base_y, name, lv, rank_letter, rank_c, threat, hp, ghost, kind, hp_text,
          boss=False, targeted=False, scale=1.0):
    """Draws one plate with its bottom-center at (ox_center, base_y), in plate units * scale."""
    PANEL, EDGE, BOSS = 0xD00A1220, 0xFF3FD0FF, 0xFFFFC94D
    edge = BOSS if boss else EDGE
    name = name.upper()
    inner = max(64, cv.width(name) + 8 + cv.width(lv))
    px1 = inner + 14
    total = 18 + px1
    ox = -total / 2
    py0, py1 = -30, 0
    k = scale * (1.35 if boss else 1) * (1.08 if targeted else 1)

    def T(px, py):
        return (ox_center + px * k, base_y + py * k)

    def q(pts, c):
        cv.poly([T(a, b) for a, b in pts], c)

    def t(text, px, py, c, sc=1.0):
        X, Y = T(px, py)
        cv.text(text, X, Y, c, sc * k)

    # chevron
    cy = py0 - 9
    q([(-6, cy - 4), (-4, cy - 4), (0.5, cy + 2), (-0.5, cy + 2)], threat)
    q([(4, cy - 4), (6, cy - 4), (0.5, cy + 2), (-0.5, cy + 2)], threat)
    q([(-2, cy - 4), (2, cy - 4), (0, cy - 1)], threat & 0x80FFFFFF)
    l, r = ox + 18, ox + 18 + px1
    q([(l + 5, py0), (r, py0), (r, py1 - 4), (r - 4, py1), (l, py1)], PANEL)
    q([(l + 5, py0 - 1), (r, py0 - 1), (r, py0), (l + 4.8, py0)], edge)
    q([(l, py1), (r - 4, py1), (r - 4, py1 + 0.6), (l, py1 + 0.6)], edge & 0x80FFFFFF)
    if targeted:
        q([(l + 5, py0 - 2.5), (r + 1.5, py0 - 2.5), (r + 1.5, py0 - 2), (l + 5, py0 - 2)], edge & 0x70FFFFFF)
    dcx, dcy, dr = ox + 10, (py0 + py1) / 2, 10
    for rad, c in [(dr, rank_c), (dr - 1.5, 0xF0060C16), (dr - 3, rank_c & 0x30FFFFFF)]:
        q([(dcx, dcy - rad), (dcx + rad, dcy), (dcx, dcy + rad), (dcx - rad, dcy)], c)
    bx0, bx1, by0, by1 = l + 4, r - 4, -16, -12
    bw = bx1 - bx0
    q([(bx0 + 1, by0), (bx1 + 1, by0), (bx1, by1), (bx0, by1)], 0xFF1A2A3A)
    if ghost > hp:
        q([(bx0 + 1 + bw * hp, by0), (bx0 + 1 + bw * ghost, by0), (bx0 + bw * ghost, by1), (bx0 + bw * hp, by1)], 0xD0FFFFFF)
    fillc = 0xFF3FD0FF if hp > 0.5 else 0xFFFFD34D if hp > 0.25 else 0xFFFF4D4D
    q([(bx0 + 1, by0), (bx0 + 1 + bw * hp, by0), (bx0 + bw * hp, by1), (bx0, by1)], fillc)
    q([(bx0 + 1, by0), (bx0 + 1 + bw * hp, by0), (bx0 + 1 + bw * hp, by0 + 1), (bx0 + 1, by0 + 1)], 0x80FFFFFF)
    for i in range(1, 10):
        tx = bx0 + bw * i / 10
        q([(tx + 0.6, by0), (tx + 1.2, by0), (tx + 0.6, by1), (tx, by1)], 0x900A1220)
    t(rank_letter, dcx - 3 + 0.5, dcy - 3.5, rank_c)
    t(name, l + 7, py0 + 4, BOSS if boss else 0xFFFFFFFF)
    t(lv, r - 4 - cv.width(lv), py0 + 4, threat)
    t(kind, l + 6, -9.5, 0xFF7FE8FF if kind != "UNRECORDED" else 0xFF8090A0, 0.6)
    t(hp_text, r - 5 - cv.width(hp_text) * 0.6, -9.5, 0xFF8090A0, 0.6)
    if boss:
        cw = cv.width("BOSS") * 0.6 + 6
        cx1 = r - 2
        cx0 = cx1 - cw
        q([(cx0 + 2, py0 - 8), (cx1 + 2, py0 - 8), (cx1, py0 - 1), (cx0, py0 - 1)], BOSS)
        t("BOSS", cx0 + 3.5, py0 - 6.5, 0xFF2A1A00, 0.6)


def mob_silhouette(cv, cx, base_y, w, h, c):
    cv.fill(cx - w / 2, base_y - h, cx + w / 2, base_y, c)


def nameplates(out):
    Wd, Hd = 520, 200
    cv = Canvas(Wd, Hd, (0, 0, 0, 255))
    # dusk sky and ground
    for yy in range(Hd):
        t = yy / Hd
        col = (int(40 + 40 * t), int(55 + 30 * t), int(80 + 10 * t), 255)
        ImageDraw.Draw(cv.img).rectangle([0, yy * S, Wd * S, (yy + 1) * S], fill=col)
    cv.fill(0, 160, Wd, Hd, 0xFF2E3B2A)
    mob_silhouette(cv, 70, 168, 18, 32, 0xFF3C5A34)    # goblin
    mob_silhouette(cv, 200, 170, 34, 30, 0xFF4A4A52)   # warg
    mob_silhouette(cv, 390, 172, 40, 70, 0xFF3A2E4A)   # boss
    plate(cv, 70, 120, "Goblin", "LV 6", "E", 0xFF4CA8FF, 0xFF3FD0FF, 0.72, 0.9, "HUMANOID", "13 / 18")
    plate(cv, 200, 124, "Warg", "LV 19", "D", 0xFF55E075, 0xFFFFD34D, 0.38, 0.38, "UNRECORDED", "23 / 60",
          targeted=True)
    plate(cv, 390, 88, "Riftbound Sentinel", "LV 50", "C", 0xFFFFE04D, 0xFFFF4D4D, 0.18, 0.31, "CONSTRUCT",
          "86 / 480", boss=True)
    cv.img.save(out)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "."
    ranking(f"{out}/ranking-screen.png")
    nameplates(f"{out}/mob-nameplates.png")
