"""The demons of the Pyrehold (DESIGN-DOCUMENT §9h): Cindling, Pyre Bailiff, Pyre Cantor, Tollkeeper and King Izkarath.

Full detail (owner, 2026-12-24: "full detail for all mobs and bosses"): bent legs on hooves, brows over sunk eyes, rows of
teeth, fingers, layered plate and wings with bones and skin. Not run on its own: tools/mobs/wave.py imports this last and
appends MOBS. Part names are the ones WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
from den_beasts import side_box
from den_beasts_2 import LR
from mobmodel import Part

W.MATS.update({
    "py_hide": ((92, 76, 92), (138, 116, 132), (52, 40, 54), "skin", False),
    "py_hide_dark": ((58, 48, 62), (90, 76, 94), (32, 26, 36), "skin", False),
    "py_belly": ((132, 96, 100), (170, 132, 130), (86, 58, 66), "bands", False),
    "py_soot": ((48, 42, 46), (82, 72, 76), (24, 20, 24), "fur", False),
    "py_red": ((142, 58, 50), (190, 96, 78), (86, 30, 32), "skin", False),
    "py_red_dark": ((98, 38, 40), (138, 62, 58), (58, 20, 26), "skin", False),
    "py_horn": ((66, 54, 54), (112, 94, 88), (38, 30, 32), "bands", False),
    "py_horn_tip": ((206, 188, 160), (240, 228, 204), (150, 132, 108), "smooth", False),
    "py_hoof": ((36, 30, 34), (74, 64, 68), (18, 14, 18), "smooth", False),
    "py_tooth": ((226, 214, 188), (250, 244, 226), (170, 154, 124), "smooth", False),
    "py_maw": ((112, 32, 38), (160, 60, 58), (62, 14, 22), "slime", False),
    "py_iron": ((62, 58, 66), (108, 102, 112), (34, 30, 38), "metal", False),
    "py_iron_light": ((116, 112, 120), (172, 168, 178), (70, 66, 76), "metal", False),
    "py_gold": ((186, 138, 58), (240, 202, 118), (116, 78, 30), "metal", False),
    "py_mail": ((70, 64, 70), (110, 102, 108), (38, 34, 40), "chain", False),
    "py_cloth": ((44, 36, 48), (74, 62, 78), (24, 18, 28), "cloth", False),
    "py_trim": ((170, 74, 34), (222, 122, 62), (108, 40, 22), "cloth", False),
    "py_leather": ((82, 54, 42), (120, 84, 64), (48, 30, 26), "leather", False),
    "py_wood": ((70, 48, 40), (106, 76, 62), (42, 28, 26), "grain", False),
    "py_wing": ((104, 44, 44), (150, 78, 66), (60, 22, 28), "wing", False),
    "py_bone": ((190, 176, 152), (226, 214, 192), (136, 120, 100), "bone", False),
    "py_steel": ((150, 144, 148), (216, 210, 210), (92, 86, 94), "metal", False),
    "py_fire": ((255, 146, 40), (255, 236, 160), (226, 74, 20), "flame", True),
    "py_hot": ((255, 206, 110), (255, 250, 220), (246, 140, 50), "flame", True),
    "py_eye": ((255, 196, 70), (255, 250, 210), (240, 110, 24), "eye", True),
    "py_coal": ((40, 34, 36), (70, 60, 60), (20, 16, 18), "rock", False),
})


# ---------------------------------------------------------------- shared anatomy

def curl(p, name, pivot, rot, segs, mat="py_horn", tip="py_horn_tip"):
    """A horn as a chain: segs are (length, width, bend x, bend z). The last piece is the pale tip."""
    prev, piv, r = p, pivot, rot
    first = None
    for i, (ln, w, bx, bz) in enumerate(segs):
        q = prev.add(Part(name if i == 0 else f"{name}_{i}", piv, r))
        q.box(tip if i == len(segs) - 1 else mat, -w / 2, -ln, -w / 2, w, ln + 0.3, w)
        if i < len(segs) - 1: q.box(mat, -w / 2 - 0.2, -ln * 0.5, -w / 2 - 0.2, w + 0.4, 0.6, w + 0.4)   # a growth ring
        first = first or q
        prev, piv, r = q, (0, -ln + 0.2, 0), (bx, 0, bz)
    return first


def goat_leg(root, side, s, x, hip, w, skin, dark, hoof="py_hoof", tuft=None):
    """A bent leg: thigh forward, shank back, cannon down onto a split hoof. Only the top part swings."""
    leg = 24 - hip
    a, b = leg * 0.40, leg * 0.42
    c = leg - a * math.cos(0.55) - b * math.cos(0.62) - 1.6
    t = root.add(Part(f"leg_{side}", (s * x, hip, 0), (-0.55, 0, s * -0.05)))
    t.box(skin, -w / 2, -1.0, -w * 0.62, w, a + 1.4, w * 1.24, s < 0)
    t.box(skin, -w / 2 - 0.3, 0.4, -w * 0.42, w + 0.6, a * 0.62, w * 0.9, s < 0)                     # the thigh's muscle
    k = t.add(Part(f"shank_{side}", (0, a, 0), (1.17, 0, 0)))
    k.box(dark, -w * 0.36, -0.9, -w * 0.42, w * 0.72, b + 0.9, w * 0.8, s < 0)
    k.box(skin, -w * 0.42, -1.2, -w * 0.52, w * 0.84, w * 0.8, w * 0.5, s < 0)                       # knee
    k.box(dark, -w * 0.3, b * 0.15, w * 0.2, w * 0.6, b * 0.5, w * 0.4, s < 0)                       # calf
    f = k.add(Part(f"cannon_{side}", (0, b - 0.3, 0), (-0.62, 0, 0)))
    f.box(dark, -w * 0.27, -0.6, -w * 0.27, w * 0.54, c + 0.8, w * 0.54, s < 0)
    f.box(tuft or dark, -w * 0.36, c - 1.2, -w * 0.2, w * 0.72, 1.5, w * 0.66, s < 0)                # fetlock
    for q in (1, -1): f.box(hoof, q * w * 0.24 - w * 0.2, c + 0.1, -w * 0.52, w * 0.4, 1.7, w * 0.86)
    return t, k, f


def fist(a, s, y, w, skin, claw="py_horn_tip", open_=False):
    """A palm, a thumb and three clawed fingers at the end of an arm."""
    a.box(skin, -w / 2, y, -w / 2, w, w * 0.8, w, s < 0)
    for i in range(3):
        x = -w / 2 + i * w * 0.36
        ln = w * (0.9 if i == 1 else 0.75)
        a.box(skin, x, y + w * 0.7, -w * 0.45, w * 0.28, ln, w * 0.34, s < 0)
        a.box(claw, x + 0.05, y + w * 0.7 + ln - 0.1, -w * 0.5, w * 0.2, w * 0.4, w * 0.24, s < 0)
    side_box(a, skin, -s, w * 0.35, y + w * 0.2, -w * 0.5, w * 0.34, w * 0.8, w * 0.34)


def arm(body, side, s, x, y, up, low, w, skin, dark, rot=(0, 0, 0), bend=-0.35):
    """Upper arm with a shoulder and a muscle, forearm bent at the elbow. Returns (arm, forearm)."""
    a = body.add(Part(f"arm_{side}", (s * x, y, 0), rot))
    a.box(skin, -w / 2, -w * 0.4, -w / 2, w, up + w * 0.4, w, s < 0)
    a.box(skin, -w * 0.62, -w * 0.6, -w * 0.62, w * 1.24, w * 1.1, w * 1.24, s < 0)
    a.box(dark, -w * 0.56, up * 0.42, -w * 0.6, w * 1.1, up * 0.36, w * 0.5, s < 0)
    f = a.add(Part(f"fore_{side}", (0, up - 0.2, 0), (bend, 0, 0)))
    f.box(skin, -w * 0.46, -0.4, -w * 0.46, w * 0.92, low, w * 0.92, s < 0)
    f.box(dark, -w * 0.54, 0.4, -w * 0.4, w * 1.08, low * 0.46, w * 0.94, s < 0)
    side_box(f, dark, s, w * 0.2, -0.9, w * 0.2, w * 0.4, 1.4, w * 0.5)                               # elbow spur
    return a, f


def demon_head(head, k, skin, dark, snout=1.0, nose_ring=False):
    """Skull, heavy brow, sunk eyes, cheekbones, a stepped muzzle with lips and rows of teeth, and a jaw that opens."""
    head.box(skin, -2.6 * k, -6.4 * k, -2.4 * k, 5.2 * k, 4.6 * k, 5.2 * k)
    head.box(dark, -2.2 * k, -7.2 * k, -1.6 * k, 4.4 * k, 1.2 * k, 4.0 * k)
    head.box(skin, -2.9 * k, -5.6 * k, -1.2 * k, 5.8 * k, 2.6 * k, 2.6 * k)
    head.box(dark, -2.7 * k, -5.7 * k, -3.0 * k, 5.4 * k, 1.0 * k, 0.9 * k)                              # brow
    for s in (1, -1):
        side_box(head, dark, s, 0.7 * k, -4.8 * k, -2.65 * k, 1.8 * k, 1.2 * k, 0.4 * k)                    # socket
        side_box(head, "py_eye", s, 1.0 * k, -4.65 * k, -2.85 * k, 1.1 * k, 0.75 * k, 0.4 * k)
        b = head.add(Part(f"brow_{'l' if s > 0 else 'r'}", (s * 1.5 * k, -5.2 * k, -2.9 * k), (0.1, 0, s * -0.34)))
        b.box(skin, -1.3 * k, -0.5 * k, -0.5 * k, 2.6 * k, 0.8 * k, 1.0 * k)
        side_box(head, skin, s, 1.5 * k, -3.6 * k, -2.7 * k, 1.3 * k, 1.1 * k, 1.8 * k)                     # cheekbone
    m = 2.4 * snout * k
    head.box(skin, -1.6 * k, -4.0 * k, -2.4 * k - m * 0.6, 3.2 * k, 1.9 * k, m * 0.7)
    head.box(skin, -1.3 * k, -3.6 * k, -2.4 * k - m, 2.6 * k, 1.6 * k, m * 0.6)
    head.box(dark, -0.9 * k, -4.1 * k, -2.5 * k - m, 1.8 * k, 0.8 * k, 1.0 * k)                            # nose
    for s in (1, -1):
        side_box(head, "py_hoof", s, 0.3 * k, -3.7 * k, -2.6 * k - m, 0.45 * k, 0.4 * k, 0.3 * k)
        for q in range(3): side_box(head, "py_tooth", s, 0.95 * k, -2.1 * k, (-2.2 * k - m) + q * m * 0.36, 0.35 * k, (0.95 - q * 0.2) * k, 0.4 * k)
    head.box("py_tooth", -0.55 * k, -2.1 * k, -2.35 * k - m, 0.4 * k, 0.6 * k, 0.3 * k); head.box("py_tooth", 0.15 * k, -2.1 * k, -2.35 * k - m, 0.4 * k, 0.6 * k, 0.3 * k)
    if nose_ring: head.box("py_gold", -0.7 * k, -3.0 * k, -2.75 * k - m, 1.4 * k, 1.5 * k, 0.4 * k)
    jaw = head.add(Part("jaw", (0, -1.9 * k, -0.6 * k), (0.12, 0, 0)))
    jaw.box(skin, -1.9 * k, 0, -2.2 * k, 3.8 * k, 1.5 * k, 3.0 * k)
    jaw.box(skin, -1.2 * k, 0.1 * k, -1.7 * k - m, 2.4 * k, 1.2 * k, m)
    jaw.box("py_maw", -1.0 * k, -0.25 * k, -1.5 * k - m, 2.0 * k, 0.4 * k, m + 1.2 * k)
    for s in (1, -1):
        side_box(jaw, "py_tooth", s, 0.75 * k, -1.1 * k, -1.6 * k - m, 0.42 * k, 1.3 * k, 0.42 * k)
        for q in range(2): side_box(jaw, "py_tooth", s, 0.8 * k, -0.6 * k, (-0.7 * k - m) + q * 0.9 * k, 0.3 * k, 0.7 * k, 0.4 * k)
    return jaw


def ears(head, k, skin, inner, x=2.6, y=-4.6, ln=3.6, drop=0.25):
    for n, s in LR:
        e = head.add(Part(f"ear_{n}", (s * x * k, y * k, 0.6 * k), (0, s * -0.5, s * drop)))
        side_box(e, skin, s, 0, -0.8 * k, -0.3 * k, ln * 0.6 * k, 1.6 * k, 0.6 * k)
        side_box(e, skin, s, ln * 0.55 * k, -0.45 * k, -0.25 * k, ln * 0.5 * k, 0.9 * k, 0.5 * k)
        side_box(e, inner, s, 0.4 * k, -0.4 * k, -0.45 * k, ln * 0.45 * k, 0.8 * k, 0.25 * k)


def spade_tail(body, y, z, n, ln, w, skin, dark, fire=False, droop=-0.9):
    prev, piv, r = body, (0, y, z), (droop, 0, 0)
    for i in range(1, n + 1):
        t = prev.add(Part(f"tail{i}", piv, r))
        ww = w * (1 - (i - 1) / (n + 1))
        t.box(skin, -ww / 2, -ww / 2, 0, ww, ww, ln + 0.3)
        t.box(dark, -ww * 0.2, -ww / 2 - 0.5, ln * 0.3, ww * 0.4, 0.7, ln * 0.4)
        prev, piv, r = t, (0, 0, ln), (0.30, 0, 0)
    for s in (1, -1):
        b = prev.add(Part(f"spade_{'l' if s > 0 else 'r'}", (0, 0, ln), (0, s * 0.5, 0)))
        b.box("py_fire" if fire else dark, -0.35 if s > 0 else -0.65, -0.35, 0, 1.0, 0.7, 2.6)
    prev.box("py_fire" if fire else dark, -0.4, -0.3, ln, 0.8, 0.6, 3.6)


def bat_wing(body, side, s, x, y, z, up, down, rot, holes=False):
    """A folded wing: one arm bone up from the back, a hooked thumb, then four finger bones hanging down with skin between
    them. wingtip_* opens when the wing does."""
    w = body.add(Part(f"wing_{side}", (s * x, y, z), rot))
    w.box("py_red_dark", -0.8, -up, -0.8, 1.6, up + 0.6, 1.6, s < 0)
    w.box("py_red", -1.0, -up * 0.45, -1.0, 2.0, up * 0.4, 2.0, s < 0)
    w.box("py_horn", -1.1, -up - 0.9, -1.1, 2.2, 1.8, 2.2, s < 0)
    th = w.add(Part(f"thumb_{side}", (0, -up - 0.6, -0.6), (0.7, 0, 0)))
    th.box("py_horn_tip", -0.45, -3.2, -0.45, 0.9, 3.4, 0.9)
    tip = w.add(Part(f"wingtip_{side}", (0, -up, 0), (0.12, 0, s * -0.42)))
    for i in range(4):
        f = tip.add(Part(f"finger_{side}{i}", (0, 0, 0.2 + i * 0.35), (0.06 * i, 0, s * (0.10 - 0.17 * i))))
        ln = down * (1.0, 0.94, 0.82, 0.66)[i]
        f.box("py_red_dark", -0.45, 0, -0.45, 0.9, ln * 0.6, 0.9); f.box("py_red_dark", -0.3, ln * 0.55, -0.3, 0.6, ln * 0.42, 0.6)
        f.box("py_horn_tip", -0.25, ln * 0.95, -0.25, 0.5, 1.6, 0.5)
        if i < 3:
            for q in range(5):                                                                  # skin, wider further down, with a ragged hem
                y0 = 0.8 + q * ln * 0.17
                wd = 0.8 + q * ln * 0.036
                if holes and (i * 3 + q) % 7 == 5: continue
                side_box(f, "py_wing", -s, 0.2, y0, -0.12 + i * 0.02, wd + 0.5, ln * 0.18, 0.24)
            side_box(f, "py_wing", -s, 0.2, 0.8 + 5 * ln * 0.17, -0.1, ln * 0.10, ln * 0.07, 0.2)
    return w


def chain_links(p, name, pivot, rot, n, mat="py_iron_light", ln=1.5):
    """A hanging chain; the first link is its own part so it can sway."""
    prev, piv, r = p, pivot, rot
    for i in range(n):
        c = prev.add(Part(f"{name}{i}", piv, r))
        a, b = (1.1, 0.4) if i % 2 == 0 else (0.4, 1.1)
        c.box(mat, -a / 2, 0, -b / 2, a, ln, b)
        prev, piv, r = c, (0, ln - 0.25, 0), (0.05, 0, 0.04)
    return prev


def plate_shoulder(body, n, s, x, y, k, trim="py_gold", spikes=3):
    p = body.add(Part(f"mantle_{n}", (s * x, y, 0), (0, 0, s * 0.18)))
    for i in range(3): side_box(p, "py_iron", s, (-1.4 + i * 0.9) * k, (-1.9 + i * 1.5) * k, (-3.1 + i * 0.25) * k, (4.6 - i * 0.2) * k, 1.9 * k, (6.2 - i * 0.5) * k)
    side_box(p, trim, s, -1.5 * k, -2.3 * k, -3.3 * k, 4.4 * k, 0.6 * k, 6.6 * k)
    side_box(p, trim, s, 2.6 * k, 2.6 * k, -2.5 * k, 0.8 * k, 0.6 * k, 5.0 * k)
    for i in range(spikes):
        q = p.add(Part(f"spike_{n}{i}", (s * (0.4 + i * 1.2) * k, (-1.9 + i * 0.7) * k, 0), (0, 0, s * (0.25 + i * 0.4))))
        q.box("py_horn_tip", -0.5 * k, -2.6 * k, -0.5 * k, 1.0 * k, 2.8 * k, 1.0 * k); q.box("py_iron", -0.8 * k, -0.7 * k, -0.8 * k, 1.6 * k, 0.9 * k, 1.6 * k)
    return p


# ---------------------------------------------------------------- Cindling

def cindling():
    """The castle's vermin: knee-high, all belly and mouth. The belly is a coal that never went out, and it coughs it up at
    whoever is slower than it is. Wings too small to carry it, which it has not accepted."""
    root = Part("root")
    body = root.add(Part("body", (0, 17.6, 0), (0.28, 0, 0)))
    body.box("py_red", -2.9, -5.6, -2.4, 5.8, 5.6, 4.8); body.box("py_red_dark", -2.4, -6.6, -2.0, 4.8, 1.6, 4.0)
    for i in range(4): body.box("py_red_dark", -0.5, -6.0 + i * 1.5, 2.2, 1.0, 1.0, 0.9 + (i % 2) * 0.5)               # spine
    sac = body.add(Part("sac", (0, -2.6, -1.8)))
    sac.box("py_coal", -2.4, -2.2, -1.3, 4.8, 4.6, 2.4); sac.box("py_fire", -1.7, -1.5, -1.6, 3.4, 3.2, 1.0)
    for x, y, w, h in ((-1.9, -1.0, 1.3, 0.6), (0.5, -1.7, 0.6, 1.8), (-0.4, 0.4, 2.0, 0.5), (-1.0, -1.7, 0.5, 1.2), (0.2, 0.9, 0.5, 1.0)): sac.box("py_coal", x, y, -1.8, w, h, 0.4)
    head = body.add(Part("head", (0, -6.0, -1.2), (-0.24, 0, 0)))
    demon_head(head, 0.92, "py_red", "py_red_dark", 0.75)
    ears(head, 0.92, "py_red", "py_maw", ln=5.2, drop=-0.15)
    for n, s in LR:
        curl(head, f"horn_{n}", (s * 1.5, -6.0, -1.0), (-0.45, 0, s * 0.3), ((1.6, 1.1, 0.3, 0), (1.5, 0.8, 0.3, s * -0.3), (1.5, 0.5, 0, 0)))
    tuft = head.add(Part("mane", (0, -6.4, 0.6), (-0.5, 0, 0)))
    for i in range(5): tuft.box("py_fire", (i - 2) * 0.8 - 0.35, -2.6 + abs(i - 2) * 0.6, -0.4 + (i % 2) * 0.5, 0.7, 3.0 - abs(i - 2) * 0.6, 0.7)
    for n, s in LR:
        a, f = arm(body, n, s, 3.5, -4.8, 3.6, 4.2, 1.5, "py_red", "py_red_dark", (-0.55, 0, s * -0.2), -0.7)
        fist(f, s, 4.0, 1.7, "py_red_dark")
        goat_leg(root, n, s, 1.8, 17.0, 2.1, "py_red", "py_red_dark")
        w = body.add(Part(f"wing_{n}", (s * 1.4, -5.0, 2.2), (0.2, s * 0.5, s * 0.75)))
        w.box("py_red_dark", -0.4, -3.6, -0.4, 0.8, 3.8, 0.8)
        for i in range(3):
            q = w.add(Part(f"finger_{n}{i}", (0, -3.4, 0), (0, 0, s * (0.7 + i * 0.5))))
            ln = 5.0 - i * 0.8
            q.box("py_red_dark", -0.25, -ln, -0.25, 0.5, ln, 0.5); side_box(q, "py_wing", s, 0, -ln + 0.8, -0.1, 1.7, ln - 1.0, 0.2)
    spade_tail(body, -0.8, 2.2, 4, 2.4, 1.1, "py_red", "py_red_dark", fire=True, droop=-0.2)
    return root


# ---------------------------------------------------------------- Pyre Bailiff

def pyre_bailiff():
    """The castle's soldier and its debt collector. Black plate over a goat's legs, a hood of mail, and a pole with a hook
    behind the blade: the hook brings you, the blade settles it. A ledger hangs from the belt, chained shut."""
    root = Part("root")
    hip = 10.6
    body = root.add(Part("body", (0, hip, 0), (0.1, 0, 0)))
    body.box("py_hide", -3.3, -11.4, -2.0, 6.6, 11.4, 4.0)
    body.box("py_mail", -3.5, -4.6, -2.2, 7.0, 4.4, 4.4)
    body.box("py_iron", -3.9, -11.8, -2.7, 7.8, 5.8, 5.4); body.box("py_iron", -3.5, -6.2, -2.5, 7.0, 1.5, 5.0)
    body.box("py_gold", -0.5, -11.6, -3.0, 1.0, 5.6, 0.5)
    for i in range(3):
        for s in (1, -1): side_box(body, "py_gold", s, 0.9, -10.6 + i * 1.6, -2.95, 2.3 - i * 0.4, 0.45, 0.4)               # ribs worked into the plate
    body.box("py_iron", -3.0, -12.8, -2.4, 6.0, 1.4, 4.8); body.box("py_gold", -3.1, -13.0, -2.5, 6.2, 0.5, 5.0)
    for i in range(5): body.box("py_horn", -0.45, -11.6 + i * 2.0, 2.5, 0.9, 1.1, 1.0 + (i % 2) * 0.6)
    body.box("py_leather", -3.7, -1.6, -2.4, 7.4, 1.5, 4.8); body.box("py_gold", -1.0, -1.8, -2.8, 2.0, 1.9, 0.6); body.box("py_eye", -0.4, -1.3, -3.0, 0.8, 0.9, 0.3)
    t = body.add(Part("tabard", (0, -0.4, -2.3), (-0.12, 0, 0)))
    t.box("py_cloth", -1.8, 0, -0.25, 3.6, 7.0, 0.5); t.box("py_trim", -1.8, 5.6, -0.35, 3.6, 0.7, 0.7); t.box("py_cloth", -1.8, 6.8, -0.25, 1.2, 1.8, 0.5); t.box("py_cloth", 0.4, 6.8, -0.25, 1.4, 1.1, 0.5)
    t.box("py_trim", -0.35, 1.0, -0.4, 0.7, 3.8, 0.3); t.box("py_trim", -1.1, 2.2, -0.4, 2.2, 0.6, 0.3)
    for n, s in LR:
        k = body.add(Part(f"kilt_{n}", (s * 2.5, -0.6, 0), (0, 0, s * -0.16)))
        for i in range(3): side_box(k, "py_iron", s, -1.1 + i * 0.15, i * 1.7, -2.3 + i * 0.1, 1.9, 2.0, 4.6 - i * 0.2); side_box(k, "py_gold", s, -1.0 + i * 0.15, 1.6 + i * 1.7, -2.35, 1.95, 0.4, 4.7 - i * 0.2)
        plate_shoulder(body, n, s, 4.4, -11.2, 0.72)
    lb = body.add(Part("ledger", (3.9, 0.4, 0.8), (0.1, 0, -0.18)))
    lb.box("py_leather", 0, 0, -1.8, 1.5, 4.6, 3.6); lb.box("py_bone", 0.2, 0.25, -1.95, 1.1, 4.1, 3.6); lb.box("py_gold", -0.1, 1.9, -2.1, 1.7, 0.7, 4.1); lb.box("py_iron_light", 1.4, 1.5, -0.6, 0.5, 1.5, 1.2)
    head = body.add(Part("head", (0, -12.6, -0.9), (-0.08, 0, 0)))
    head.box("py_mail", -2.0, -2.0, -1.4, 4.0, 2.6, 3.8)
    demon_head(head, 0.98, "py_hide", "py_hide_dark", 1.05)
    head.box("py_mail", -2.95, -6.8, -0.9, 5.9, 5.6, 4.2); head.box("py_iron", -3.0, -7.4, -2.2, 6.0, 1.6, 5.4); head.box("py_gold", -3.1, -6.1, -2.5, 6.2, 0.5, 5.8)
    head.box("py_iron", -0.6, -6.6, -3.4, 1.2, 2.4, 0.7)
    for n, s in LR:
        curl(head, f"horn_{n}", (s * 2.4, -6.8, 0.2), (0.35, 0, s * 1.05), ((2.6, 1.7, -0.3, s * -0.45), (2.4, 1.4, -0.35, s * -0.5), (2.2, 1.0, -0.3, s * -0.35), (2.0, 0.6, 0, 0)))
        goat_leg(root, n, s, 2.1, hip, 3.0, "py_hide", "py_hide_dark", tuft="py_soot")
    for lg in root.children:
        if lg.name.startswith("leg_"):
            lg.box("py_iron", -1.9, 0.2, -2.3, 3.8, 3.4, 1.4); lg.box("py_gold", -1.95, 3.3, -2.4, 3.9, 0.5, 1.4)
            lg.children[0].box("py_iron", -1.3, -0.6, -1.9, 2.6, 4.2, 1.0); lg.children[0].box("py_horn_tip", -0.4, -1.4, -2.5, 0.8, 1.6, 0.9)
    arms = {}
    for n, s in LR:
        a, f = arm(body, n, s, 4.6, -10.0, 5.6, 5.4, 2.4, "py_hide", "py_hide_dark", ((-0.62, 0, -0.35) if s > 0 else (-0.45, 0, 0.16)), -0.62)
        f.box("py_iron", -1.5, 1.0, -1.5, 3.0, 3.6, 3.0); f.box("py_gold", -1.6, 0.8, -1.6, 3.2, 0.5, 3.2); f.box("py_gold", -1.6, 4.3, -1.6, 3.2, 0.5, 3.2)
        fist(f, s, 5.2, 2.2, "py_hide_dark")
        arms[n] = f
    h = arms["r"].add(Part("hand_r", (0, 6.4, -0.5), (1.3, 0, 0.0)))                               # the pole: along the forearm's front
    h.box("py_wood", -0.5, -17.0, -0.5, 1.0, 27.0, 1.0)
    for y in (-12.4, -5.0, 3.6): h.box("py_gold", -0.7, y, -0.7, 1.4, 1.0, 1.4)
    h.box("py_iron", -0.8, -18.8, -0.8, 1.6, 4.4, 1.6); h.box("py_horn_tip", -0.4, 9.8, -0.4, 0.8, 2.6, 0.8)
    h.box("py_steel", -0.35, -26.0, -1.6, 0.7, 9.4, 2.4); h.box("py_steel", -0.3, -28.0, -1.0, 0.6, 2.2, 1.6); h.box("py_steel", -0.25, -29.6, -0.4, 0.5, 1.8, 0.9)
    h.box("py_steel", -0.3, -24.6, -2.6, 0.6, 6.6, 1.2); h.box("py_fire", -0.4, -24.4, -0.2, 0.8, 6.4, 0.4)
    g = h.add(Part("hook0", (0, -17.6, 0.6), (-0.2, 0, 0)))
    g.box("py_steel", -0.4, -0.7, 0, 0.8, 1.4, 3.8)
    g2 = g.add(Part("hook1", (0, 0, 3.6), (-1.1, 0, 0))); g2.box("py_steel", -0.35, -0.6, -0.2, 0.7, 1.2, 3.4)
    g3 = g2.add(Part("hook2", (0, 0, 3.0), (-1.0, 0, 0))); g3.box("py_steel", -0.3, -0.4, -0.2, 0.6, 0.8, 2.8)
    chain_links(h, "links", (0, -14.2, 0.7), (0.4, 0, 0), 4)
    spade_tail(body, -0.8, 2.0, 5, 2.8, 1.3, "py_hide", "py_hide_dark", droop=-0.75)
    return root


# ---------------------------------------------------------------- Pyre Cantor

def pyre_cantor():
    """A choir of one. Robes to the floor, a goat's skull for a mask with a candle burnt down in the crown of it, and a
    censer on a chain. What it sings is the list of who is owed."""
    root = Part("root")
    body = root.add(Part("body", (0, 9.0, 0), (0.03, 0, 0)))
    body.box("py_hide_dark", -2.6, -11.0, -1.7, 5.2, 11.0, 3.4)
    body.box("py_cloth", -3.2, -11.4, -2.1, 6.4, 7.2, 4.2); body.box("py_cloth", -2.7, -4.6, -1.9, 5.4, 4.8, 3.8)
    for i in range(4): body.box("py_bone", -1.6 + i * 0.1, -9.6 + i * 1.3, -2.5, 3.2 - i * 0.2, 0.55, 0.5)                     # ribs sewn on the robe
    body.box("py_gold", -2.9, -3.6, -2.2, 5.8, 1.0, 4.4); body.box("py_gold", -0.8, -4.0, -2.6, 1.6, 1.8, 0.5); body.box("py_fire", -0.4, -3.5, -2.8, 0.8, 0.8, 0.3)
    for i in range(8):                                                                          # the skirt, eight panels with burnt hems
        a = (i + 0.5) * math.tau / 8
        k = body.add(Part(f"skirt{i}", (math.sin(a) * 2.3, -0.4, -math.cos(a) * 1.7), (0, -a, 0)))
        q = k.add(Part(f"skirt{i}_b", (0, 0, 0), (-0.17, 0, 0)))
        q.box("py_cloth", -1.4, 0, -0.35, 2.8, 5.4, 0.7); q.box("py_cloth", -1.7, 5.2, -0.45, 3.4, 5.0, 0.8); q.box("py_trim", -1.7, 9.2, -0.6, 3.4, 0.7, 1.0)
        q.box("py_cloth", -1.6, 10.0, -0.4, 1.4, 2.0 + (i * 5 % 3) * 0.7, 0.6); q.box("py_cloth", 0.1, 10.0, -0.4, 1.5, 1.2 + (i * 7 % 4) * 0.7, 0.6)
        if i % 2 == 0: q.box("py_gold", -0.25, 1.0, -0.55, 0.5, 7.4, 0.3)
    st = body.add(Part("tabard", (0, -3.0, -2.6), (-0.10, 0, 0)))
    for s in (1, -1):
        side_box(st, "py_trim", s, 0.5, 0, -0.25, 1.3, 10.4, 0.4)
        for i in range(4): side_box(st, "py_gold", s, 0.7, 1.4 + i * 2.2, -0.4, 0.9, 0.5, 0.3)
        side_box(st, "py_gold", s, 0.4, 10.2, -0.35, 1.5, 0.8, 0.6)
    for n, s in LR:                                                                             # a cope over the shoulders, feathered with soot
        c = body.add(Part(f"mantle_{n}", (s * 2.6, -11.0, 0.2), (0, 0, s * 0.34)))
        side_box(c, "py_cloth", s, -1.6, -0.9, -2.7, 4.0, 1.6, 5.4); side_box(c, "py_trim", s, -1.4, 0.6, -2.8, 4.0, 0.5, 5.6)
        for i in range(4): side_box(c, "py_soot", s, -0.9 + i * 0.85, 0.9, -2.5 + (i % 2) * 0.3, 0.8, 2.6 + (i % 2) * 0.8, 5.0 - (i % 2) * 0.6)
        b = body.add(Part(f"coat_{n}", (s * 1.6, -10.8, 2.2), (0.12, 0, s * -0.06)))
        side_box(b, "py_cloth", s, -1.7, 0, -0.3, 3.8, 16.0, 0.6); side_box(b, "py_trim", s, 1.5, 0, -0.4, 0.6, 16.0, 0.8); side_box(b, "py_cloth", s, -1.6, 15.8, -0.25, 1.4, 3.0, 0.5); side_box(b, "py_cloth", s, 0.2, 15.8, -0.25, 1.2, 1.8, 0.5)
    body.box("py_soot", -2.6, -12.4, -2.2, 5.2, 1.8, 4.6)
    head = body.add(Part("head", (0, -11.8, -0.5), (0.10, 0, 0)))
    head.box("py_hide_dark", -1.4, -1.8, -1.0, 2.8, 2.6, 2.6)
    head.box("py_cloth", -2.7, -7.2, -1.4, 5.4, 6.4, 4.6); head.box("py_cloth", -2.9, -7.6, -1.9, 5.8, 1.6, 4.6)                # hood
    for s in (1, -1): side_box(head, "py_cloth", s, 2.2, -6.4, -2.2, 0.9, 5.8, 2.6)
    head.box("py_bone", -2.0, -6.4, -2.7, 4.0, 3.4, 2.6); head.box("py_bone", -1.4, -4.4, -4.6, 2.8, 2.2, 2.6); head.box("py_bone", -1.0, -3.6, -6.2, 2.0, 1.7, 2.0)   # the skull mask
    head.box("py_hoof", -0.7, -3.4, -6.4, 0.5, 0.8, 0.4); head.box("py_hoof", 0.2, -3.4, -6.4, 0.5, 0.8, 0.4); head.box("py_hoof", -0.15, -4.6, -4.75, 0.3, 1.6, 0.3)
    for s in (1, -1):
        side_box(head, "py_hoof", s, 0.7, -5.6, -2.9, 1.5, 1.5, 0.5); side_box(head, "py_eye", s, 1.0, -5.2, -3.0, 0.8, 0.8, 0.3); side_box(head, "py_bone", s, 0.5, -6.2, -3.2, 1.8, 0.7, 0.8)
        for q in range(4): side_box(head, "py_tooth", s, 0.75, -2.1, -5.8 + q * 0.8, 0.35, 0.7, 0.45)
    jaw = head.add(Part("jaw", (0, -2.0, -1.8), (0.16, 0, 0)))
    jaw.box("py_bone", -1.1, 0, -3.8, 2.2, 0.8, 4.2); jaw.box("py_bone", -1.5, -0.6, -0.9, 3.0, 1.2, 1.4)
    for s in (1, -1):
        for q in range(3): side_box(jaw, "py_tooth", s, 0.7, -0.6, -3.5 + q * 0.9, 0.3, 0.7, 0.4)
    beard = jaw.add(Part("beard", (0, 0.7, -2.4), (0.1, 0, 0)))
    for i, ln in enumerate((2.4, 4.2, 3.0)): beard.box("py_soot", -1.0 + i * 0.7, 0, -0.5 + (i % 2) * 0.3, 0.7, ln, 0.8)
    for n, s in LR:                                                                             # tall horns that lean back and out again
        curl(head, f"horn_{n}", (s * 1.6, -6.9, -0.9), (-0.45, 0, s * 0.36), ((3.0, 1.4, -0.1, s * 0.16), (3.0, 1.2, 0.18, s * 0.1), (2.8, 0.95, 0.25, s * -0.3), (2.4, 0.6, 0, 0)))
    head.box("py_bone", -1.1, -8.8, -1.6, 2.2, 1.6, 2.2); head.box("py_tooth", -1.3, -8.0, -1.8, 0.7, 1.8, 0.7); head.box("py_tooth", 0.7, -8.2, -0.4, 0.6, 1.4, 0.7)
    mane = head.add(Part("mane", (0, -8.8, -0.5))); mane.box("py_hot", -0.45, -1.8, -0.45, 0.9, 1.8, 0.9); mane.box("py_fire", -0.7, -1.2, -0.7, 1.4, 1.2, 1.4); mane.box("py_fire", -0.25, -3.0, -0.25, 0.5, 1.4, 0.5)
    arms = {}
    for n, s in LR:
        a, f = arm(body, n, s, 3.7, -9.9, 5.0, 5.2, 1.8, "py_cloth", "py_cloth", ((-0.75, 0, -0.18) if s > 0 else (-0.95, 0, 0.12)), -0.75)
        f.box("py_cloth", -1.5, 0.6, -1.3, 3.0, 3.6, 3.4, s < 0); f.box("py_trim", -1.6, 4.0, -1.4, 3.2, 0.6, 3.8, s < 0); f.box("py_cloth", -1.2, 4.0, 1.2, 2.4, 3.2, 1.0, s < 0)
        fist(f, s, 5.0, 1.6, "py_hide_dark"); arms[n] = f
    h = arms["r"].add(Part("hand_r", (0, 6.0, -0.5), (1.55, 0, 0.0)))                              # the censer hangs straight down
    end = chain_links(h, "chainlink", (0, 0, 0), (0, 0, 0), 5, "py_gold", 1.3)
    b = end.add(Part("orb_censer", (0, 1.2, 0)))
    b.name = "censer"
    b.box("py_gold", -1.5, 0, -1.5, 3.0, 0.6, 3.0); b.box("py_iron", -1.9, 0.5, -1.9, 3.8, 0.8, 3.8); b.box("py_fire", -1.6, 1.2, -1.6, 3.2, 2.2, 3.2); b.box("py_iron", -1.9, 3.2, -1.9, 3.8, 0.8, 3.8); b.box("py_gold", -1.2, 3.9, -1.2, 2.4, 1.0, 2.4); b.box("py_gold", -0.4, 4.8, -0.4, 0.8, 1.2, 0.8)
    for x in (-1.9, 1.3):
        for z in (-1.9, 1.3): b.box("py_iron", x, 1.2, z, 0.6, 2.2, 0.6)
    o = arms["l"].add(Part("hand_l", (0, 6.2, -1.0), (1.3, 0, 0)))                                   # the open list of who is owed
    for s in (1, -1):
        pg = o.add(Part(f"page_{'l' if s > 0 else 'r'}", (0, 0, 0), (0, 0, s * -0.22)))
        side_box(pg, "py_leather", s, 0, -0.1, -2.6, 3.6, 0.4, 5.2); side_box(pg, "paper", s, 0.1, -0.6, -2.4, 3.2, 0.55, 4.8)
    return root


# ---------------------------------------------------------------- Tollkeeper

def tollkeeper():
    """One stands on every storey. A bull's head on a jailer's body: the belly under a chained apron, the ring with the
    castle's keys on his hip, a coin press for a helmet's crest. The maul is the last thing people pay with."""
    root = Part("root")
    hip = 11.2
    body = root.add(Part("body", (0, hip, 0), (0.14, 0, 0)))
    body.box("py_red", -6.0, -13.4, -3.8, 12.0, 8.4, 7.6); body.box("py_red", -5.4, -5.6, -4.4, 10.8, 5.8, 8.4)
    body.box("py_belly", -4.6, -6.6, -5.6, 9.2, 6.4, 2.4); body.box("py_belly", -3.6, -7.8, -5.0, 7.2, 1.6, 2.0); body.box("py_maw", -0.4, -3.6, -5.8, 0.8, 0.8, 0.4)
    for s in (1, -1): side_box(body, "py_red", s, 0.4, -12.4, -4.7, 5.0, 3.6, 1.6); side_box(body, "py_red_dark", s, 3.6, -8.4, -4.0, 2.2, 1.2, 5.0)
    hump = body.add(Part("shell", (0, -12.8, 1.6), (0.12, 0, 0)))
    hump.box("py_red_dark", -4.8, -2.6, -3.4, 9.6, 4.2, 6.2)
    for i in range(6):
        for j in range(2):
            m = hump.add(Part(f"bristle{i}{j}", ((i - 2.5) * 1.5, -2.2 + j * 1.2, -1.0 + j * 2.4), (-0.7 - j * 0.35, 0, (i - 2.5) * 0.08)))
            ln = 4.2 - abs(i - 2.5) * 0.6
            m.box("py_soot", -0.75, -ln, -0.4, 1.5, ln + 0.6, 0.9)
    body.box("py_leather", -6.2, -1.8, -4.8, 12.4, 2.4, 9.2)
    for i in range(6): body.box("py_gold", -5.4 + i * 1.9, -1.3, -5.0, 1.2, 1.3, 0.4)                                      # coins on the belt
    ap = body.add(Part("tabard", (0, 0.2, -4.8), (-0.16, 0, 0)))
    ap.box("py_leather", -3.8, 0, -0.35, 7.6, 7.6, 0.7); ap.box("py_leather", -3.2, 7.4, -0.3, 2.6, 1.6, 0.6); ap.box("py_leather", 0.2, 7.4, -0.3, 3.0, 0.9, 0.6)
    for y in (1.2, 4.2): ap.box("py_iron_light", -4.0, y, -0.7, 8.0, 0.7, 0.6)
    ap.box("py_iron", -1.7, 1.6, -1.1, 3.4, 3.4, 0.9); ap.box("py_gold", -1.2, 2.1, -1.3, 2.4, 2.4, 0.4); ap.box("py_hoof", -0.35, 2.7, -1.45, 0.7, 1.4, 0.3)
    for n, s in LR:
        d = body.add(Part(f"kilt_{n}", (s * 4.8, -0.2, 0.2), (0, 0, s * -0.14)))
        side_box(d, "py_cloth", s, -1.6, 0, -3.8, 3.0, 5.6, 7.4); side_box(d, "py_trim", s, -1.5, 5.2, -3.9, 3.0, 0.8, 7.6)
        side_box(body, "py_leather", s, 2.0, -13.6, -5.0, 1.8, 12.0, 0.7); side_box(body, "py_leather", s, 2.0, -13.8, -4.6, 1.8, 0.7, 9.2); side_box(body, "py_gold", s, 1.8, -9.2, -5.3, 2.2, 1.6, 0.5)
    r = body.add(Part("keyring", (-6.6, 0.4, -0.6), (0.1, 0, 0.12)))                                  # the keys
    for x, y, w, h in ((-0.3, 0, 0.6, 0.6),): r.box("py_iron_light", x, y, -2.0, w, h, 4.0)
    r.box("py_iron_light", -0.3, 0, -2.4, 0.6, 3.6, 0.6); r.box("py_iron_light", -0.3, 0, 1.8, 0.6, 3.6, 0.6); r.box("py_iron_light", -0.3, 3.4, -2.0, 0.6, 0.6, 4.0)
    for i, (z, a, ln, c) in enumerate(((-1.4, 0.3, 4.6, "py_gold"), (-0.3, 0.05, 5.6, "py_iron_light"), (0.8, -0.2, 4.2, "py_gold"), (1.6, -0.45, 5.0, "py_steel"))):
        q = r.add(Part(f"key{i}", (0, 3.6, z), (a, 0, 0.06 * (i - 1))))
        q.box(c, -0.3, 0, -0.9, 0.6, 1.8, 1.8); q.box(c, -0.3, 1.6, -0.3, 0.6, ln, 0.6); q.box(c, -0.3, ln - 0.2, 0.2, 0.6, 0.6, 1.2); q.box(c, -0.3, ln + 0.9, 0.2, 0.6, 0.6, 1.6)
    head = body.add(Part("head", (0, -12.0, -4.4), (-0.10, 0, 0)))
    demon_head(head, 1.32, "py_red", "py_red_dark", 1.45, nose_ring=True)
    ears(head, 1.2, "py_red", "py_maw", x=3.0, y=-3.6, ln=4.6, drop=0.35)
    head.box("py_soot", -2.4, -9.8, -3.0, 4.8, 1.8, 4.6)
    for i in range(3): head.box("py_soot", -1.8 + i * 1.2, -8.6, -4.6 + (i % 2) * 0.4, 1.1, 2.0 + (i % 2) * 0.8, 1.0)
    head.box("py_iron", -3.6, -9.0, -0.6, 7.2, 1.4, 4.0); head.box("py_gold", -3.7, -8.0, -0.7, 7.4, 0.5, 4.2)
    for n, s in LR:                                                                             # the bull's horns: out, forward, up
        curl(head, f"horn_{n}", (s * 3.2, -7.4, -0.4), (0.15, 0, s * 1.45), ((4.6, 2.7, 0.55, s * -0.4), (4.4, 2.2, 0.5, s * -0.55), (4.0, 1.6, 0.2, s * -0.5), (3.2, 0.9, 0, 0)))
        side_box(head, "py_gold", s, 4.6, -8.9, -1.9, 1.2, 3.2, 3.2)
        t, k, f = goat_leg(root, n, s, 3.7, hip, 4.6, "py_red", "py_red_dark", tuft="py_soot")
        t.box("py_red_dark", -2.7, 0.4, -3.2, 5.4, 3.6, 1.0); k.box("py_iron", -1.9, 2.0, -2.2, 3.8, 1.0, 3.8); k.box("py_iron", -1.9, 3.8, -2.1, 3.8, 0.8, 3.6)
    chain_links(root.children[1], "shackle", (0, 9.4, 3.6), (0.3, 0, 0), 3)
    arms = {}
    for n, s in LR:
        a, f = arm(body, n, s, 7.4, -11.6, 7.2, 7.0, 3.9, "py_red", "py_red_dark", ((-0.35, 0, -0.28) if s > 0 else (-0.5, 0, 0.22)), -0.55)
        f.box("py_iron", -2.3, 2.6, -2.3, 4.6, 3.4, 4.6, s < 0); f.box("py_gold", -2.4, 2.4, -2.4, 4.8, 0.5, 4.8); f.box("py_gold", -2.4, 5.6, -2.4, 4.8, 0.5, 4.8)
        fist(f, s, 6.8, 3.4, "py_red_dark"); arms[n] = f
    plate_shoulder(body, "r", -1, 6.4, -13.0, 1.05)
    bn = body.add(Part("mantle_l", (6.6, -12.8, 0), (0, 0, 0.14)))
    bn.box("py_leather", -1.6, -1.6, -3.4, 4.4, 2.2, 6.8); bn.box("py_iron_light", -1.7, 0.2, -3.5, 4.8, 0.6, 7.0)
    for i in range(3): bn.box("py_bone", 0.2 + (i % 2) * 0.8, -2.6, -2.8 + i * 2.0, 1.6, 1.6, 1.6); bn.box("py_hoof", 0.5 + (i % 2) * 0.8, -2.1, -2.95 + i * 2.0, 0.4, 0.4, 0.3)
    h = arms["r"].add(Part("hand_r", (0, 8.6, -0.6), (1.35, 0, -0.26)))                               # the maul: a coin press on a beam
    h.box("py_wood", -0.8, -14.0, -0.8, 1.6, 22.0, 1.6)
    for y in (-9.4, -3.0, 4.8): h.box("py_iron", -1.0, y, -1.0, 2.0, 1.2, 2.0)
    h.box("py_iron", -3.0, -20.6, -5.0, 6.0, 7.0, 10.0); h.box("py_iron_light", -3.4, -21.0, -5.8, 6.8, 7.8, 1.4); h.box("py_iron_light", -3.4, -21.0, 4.4, 6.8, 7.8, 1.4)
    h.box("py_gold", -3.2, -18.0, -3.4, 6.4, 1.8, 6.8); h.box("py_iron", -1.2, -22.4, -1.2, 2.4, 2.0, 2.4)
    for z in (-6.2, 5.6):
        h.box("py_gold", -2.2, -19.4, z, 4.4, 4.6, 0.6); h.box("py_iron", -0.9, -18.4, z - 0.15 if z < 0 else z + 0.15, 1.8, 2.6, 0.6)
    for x in (-3.3, 2.7): h.box("py_fire", x, -19.6, -2.8, 0.6, 1.0, 5.6); h.box("py_fire", x, -15.6, -2.8, 0.6, 1.0, 5.6)
    spade_tail(body, -0.6, 3.6, 5, 3.4, 1.7, "py_red", "py_red_dark", droop=-0.8)
    return root


# ---------------------------------------------------------------- King Izkarath

def izkarath():
    """Izkarath, King of the Pyre. Everything in the castle is owed to him. Ram's horns grown twice round, a crown hammered
    straight onto them, a beard of chain with a seal on every link, and wings he wears folded as a cloak until somebody
    is worth standing up for. In the right hand the Settling, a cleaver as long as a man; in the left a hook on a chain."""
    root = Part("root")
    hip = 6.0
    body = root.add(Part("body", (0, hip, 0), (0.04, 0, 0)))
    body.box("py_hide", -4.9, -17.4, -3.0, 9.8, 9.6, 6.0); body.box("py_hide", -3.9, -8.4, -2.6, 7.8, 8.6, 5.2)
    for s in (1, -1):
        side_box(body, "py_hide", s, 0.3, -16.2, -3.7, 4.2, 3.6, 1.2); side_box(body, "py_hide_dark", s, 0.3, -12.7, -3.3, 3.8, 0.5, 0.6)          # chest
        for i in range(3): side_box(body, "py_hide", s, 0.25, -11.6 + i * 2.1, -3.15, 2.4 - i * 0.2, 1.7, 0.8)
        side_box(body, "py_hide_dark", s, 3.2, -12.0, -2.8, 1.5, 4.6, 5.4)
    core = body.add(Part("core", (0, -13.6, -3.7)))
    core.box("py_fire", -0.9, -1.4, -0.3, 1.8, 2.8, 0.5); core.box("py_hot", -0.45, -0.8, -0.5, 0.9, 1.6, 0.4); core.box("py_gold", -1.4, -2.0, -0.2, 2.8, 0.6, 0.6); core.box("py_gold", -1.4, 1.4, -0.2, 2.8, 0.6, 0.6)
    for i in range(6): body.box("py_horn", -0.6, -17.0 + i * 2.8, 2.8, 1.2, 1.6, 1.3 + (i % 2) * 0.8)
    body.box("py_gold", -4.4, -1.8, -3.1, 8.8, 0.6, 6.2); body.box("py_iron", -4.3, -1.3, -3.0, 8.6, 2.2, 6.0); body.box("py_gold", -4.4, 0.8, -3.1, 8.8, 0.6, 6.2)
    body.box("py_bone", -1.6, -2.2, -4.0, 3.2, 2.8, 1.4); body.box("py_bone", -1.1, 0.4, -3.9, 2.2, 1.2, 1.2); body.box("py_eye", -1.1, -1.4, -4.15, 0.8, 0.8, 0.3); body.box("py_eye", 0.3, -1.4, -4.15, 0.8, 0.8, 0.3)   # a skull for a buckle
    for s in (1, -1): side_box(body, "py_horn_tip", s, 1.4, -3.2, -3.7, 0.7, 1.5, 0.7)
    t = body.add(Part("tabard", (0, 1.2, -3.1), (-0.10, 0, 0)))
    t.box("py_cloth", -2.4, 0, -0.35, 4.8, 13.2, 0.7); t.box("py_gold", -2.5, 11.8, -0.5, 5.0, 0.8, 1.0); t.box("py_cloth", -2.3, 13.0, -0.3, 1.6, 2.2, 0.6); t.box("py_cloth", 0.6, 13.0, -0.3, 1.7, 1.4, 0.6)
    for s in (1, -1): side_box(t, "py_gold", s, 2.0, 0, -0.5, 0.5, 12.0, 0.4)
    for y, w in ((1.4, 2.4), (3.4, 1.6), (5.4, 2.4), (7.4, 1.0)): t.box("py_trim", -w / 2, y, -0.55, w, 1.0, 0.4)
    t.box("py_trim", -0.4, 1.4, -0.55, 0.8, 8.2, 0.35)
    for n, s in LR:
        k = body.add(Part(f"kilt_{n}", (s * 3.6, 0.6, 0), (0, 0, s * -0.12)))
        for i in range(4):
            side_box(k, "py_iron", s, -1.8 + i * 0.12, i * 2.1, -2.9 + i * 0.05, 2.6, 2.4, 5.8 - i * 0.1); side_box(k, "py_gold", s, -1.7 + i * 0.12, 2.0 + i * 2.1, -3.0 + i * 0.05, 2.7, 0.4, 6.0 - i * 0.1)
        side_box(k, "py_cloth", s, -1.4, 8.2, -2.6, 2.4, 5.4, 5.2); side_box(k, "py_trim", s, -1.4, 13.0, -2.7, 2.5, 0.7, 5.4)
        b = body.add(Part(f"coat_{n}", (s * 1.7, 0.4, 2.9), (0.14, 0, s * -0.05)))
        side_box(b, "py_cloth", s, -1.7, 0, -0.35, 4.0, 14.2, 0.7); side_box(b, "py_gold", s, 1.9, 0, -0.45, 0.5, 14.2, 0.9); side_box(b, "py_cloth", s, -1.6, 14.0, -0.3, 1.6, 2.6, 0.6); side_box(b, "py_cloth", s, 0.4, 14.0, -0.3, 1.4, 1.4, 0.6)
        goat_leg(root, n, s, 2.7, hip, 3.9, "py_hide", "py_hide_dark", tuft="py_soot")
        lg = root.children[-1]
        lg.box("py_iron", -2.3, 0.6, -3.1, 4.6, 5.2, 1.2); lg.box("py_gold", -2.4, 5.6, -3.2, 4.8, 0.6, 1.3)
        sh = lg.children[0]
        sh.box("py_iron", -1.8, -1.0, -2.5, 3.6, 6.6, 1.3); sh.box("py_gold", -0.4, -0.6, -2.8, 0.8, 5.8, 0.5); sh.box("py_horn_tip", -0.6, -2.4, -3.0, 1.2, 2.2, 1.2)
        plate_shoulder(body, n, s, 6.2, -17.0, 1.22, spikes=4)
        side_box(body, "py_gold", s, 1.0, -17.9, -3.3, 4.6, 0.8, 6.6)
        bat_wing(body, n, s, 3.0, -15.0, 3.6, 10.0, 26.0, (0.16, 0, s * 0.42), holes=True)
    body.box("py_soot", -4.2, -19.6, -2.8, 8.4, 2.6, 6.4)                                          # a collar of soot-black fur
    for i in range(7): body.box("py_soot", -4.4 + i * 1.25, -18.4, -3.6 + abs(i - 3) * 0.25, 1.2, 2.2 + (i % 2) * 1.0, 1.2)
    head = body.add(Part("head", (0, -18.6, -1.2), (0.02, 0, 0)))
    head.box("py_hide", -1.9, -1.8, -1.4, 3.8, 3.4, 3.4)
    jaw = demon_head(head, 1.22, "py_hide", "py_hide_dark", 0.95)
    ears(head, 1.15, "py_hide", "py_maw", x=2.9, y=-3.4, ln=4.4, drop=0.2)
    for i, (x, ln) in enumerate(((-1.6, 3), (-0.8, 5), (0, 6), (0.8, 5), (1.6, 3))):                         # the beard: a chain and a seal
        e = chain_links(jaw, f"beard{i}_", (x, 1.4, -3.4 + abs(i - 2) * 0.5), (0.12, 0, 0), ln, "py_gold", 1.15)
        e.box("py_gold", -0.7, 0.9, -0.3, 1.4, 1.5, 0.6); e.box("py_trim", -0.4, 1.2, -0.42, 0.8, 0.9, 0.2)
    for n, s in LR:                                                                             # ram's horns, once and a half round
        curl(head, f"horn_{n}", (s * 2.6, -7.0, 0.2), (-0.5, 0, s * 0.85), ((3.6, 2.9, -0.75, s * 0.25), (3.4, 2.7, -0.8, s * 0.12), (3.2, 2.4, -0.85, 0), (3.0, 2.0, -0.9, s * 0.1), (2.8, 1.6, -0.8, s * 0.2), (2.6, 1.2, -0.4, s * 0.3), (2.4, 0.7, 0, 0)))
        curl(head, f"spire_{n}", (s * 1.5, -8.2, -0.6), (-0.1, 0, s * 0.20), ((3.4, 1.4, -0.1, s * -0.12), (3.2, 1.0, -0.05, s * -0.1), (2.8, 0.6, 0, 0)))
    head.box("py_gold", -3.4, -9.0, -3.2, 6.8, 1.6, 6.8); head.box("py_iron", -3.5, -8.0, -3.3, 7.0, 0.5, 7.0)                 # the crown
    for i in range(5):
        a = (i - 2) * 0.42
        q = head.add(Part(f"point{i}", (math.sin(a) * 3.2, -8.9, -3.0 + (1 - math.cos(a)) * 3.0), (0.10, 0, a * 0.45)))
        ln = 4.4 - abs(i - 2) * 0.8
        q.box("py_gold", -0.7, -ln, -0.35, 1.4, ln, 0.7); q.box("py_gold", -0.35, -ln - 1.4, -0.25, 0.7, 1.5, 0.5); q.box("py_eye", -0.35, -ln * 0.55, -0.5, 0.7, 0.9, 0.3)
    mane = head.add(Part("mane", (0, -8.6, 1.0), (-0.25, 0, 0)))
    for i in range(5):
        for j in range(2): mane.box("py_fire" if j == 0 else "py_hot", (i - 2) * 1.15 - 0.45, -3.6 + abs(i - 2) * 0.7 + j * 1.6, -0.4 + j * 1.3, 0.9, 4.0 - abs(i - 2) * 0.6 - j * 1.2, 1.0)
    fl = head.add(Part("f2_blaze", (0, -9.4, 1.4), (-0.35, 0, 0)))                                   # second half: the crown takes fire
    for i in range(7):
        q = fl.add(Part(f"f2_tongue{i}", ((i - 3) * 1.0, 0, (i % 2) * 0.9), (-0.1 * (i % 3), 0, (i - 3) * 0.12)))
        ln = 9.5 - abs(i - 3) * 1.4 + (i % 2)
        q.box("py_fire", -0.6, -ln, -0.5, 1.2, ln, 1.0); q.box("py_hot", -0.35, -ln * 0.6, -0.65, 0.7, ln * 0.55, 0.4); q.box("py_fire", -0.3, -ln - 1.8, -0.25, 0.6, 2.0, 0.5)
    for i, (x, y, w, hh) in enumerate(((-3.6, -15.8, 0.5, 5.0), (2.4, -11.6, 0.6, 4.4), (-1.8, -9.0, 0.5, 5.6), (3.0, -16.0, 1.6, 0.5), (-3.2, -11.4, 1.8, 0.5))):
        body.add(Part(f"f2_crack{i}", (0, 0, 0))).box("py_fire", x, y, -3.95, w, hh, 0.4)
    arms = {}
    for n, s in LR:
        a, f = arm(body, n, s, 6.6, -15.2, 8.6, 8.4, 3.5, "py_hide", "py_hide_dark", ((-0.30, 0, -0.30) if s > 0 else (-0.34, 0, 0.24)), -0.5)
        f.box("py_iron", -2.15, 1.6, -2.15, 4.3, 5.6, 4.3, s < 0); f.box("py_gold", -2.25, 1.2, -2.25, 4.5, 0.6, 4.5); f.box("py_gold", -2.25, 6.8, -2.25, 4.5, 0.6, 4.5)
        for i in range(3):
            q = f.add(Part(f"spur_{n}{i}", (s * 2.0, 2.4 + i * 1.7, 0.4), (0.2, 0, s * 0.95)))
            q.box("py_horn_tip", -0.4, -2.4 + i * 0.4, -0.4, 0.8, 2.6 - i * 0.4, 0.8)
        a.add(Part(f"f2_arm_{n}", (0, 0, 0))).box("py_fire", -0.4, 1.8, -2.05, 0.7, 4.8, 0.4)
        fist(f, s, 8.2, 3.0, "py_hide_dark"); arms[n] = f
    h = arms["r"].add(Part("hand_r", (0, 9.8, -0.6), (1.15, 0, -0.3)))                               # the Settling
    h.box("py_leather", -0.7, -2.6, -0.7, 1.4, 9.4, 1.4)
    for y in (-1.6, 0.6, 2.8, 5.0): h.box("py_gold", -0.8, y, -0.8, 1.6, 0.4, 1.6)
    h.box("py_bone", -1.3, 6.4, -1.3, 2.6, 2.6, 2.6); h.box("py_eye", -0.9, 7.2, -1.45, 0.6, 0.6, 0.3); h.box("py_eye", 0.3, 7.2, -1.45, 0.6, 0.6, 0.3)
    h.box("py_gold", -1.0, -4.0, -3.4, 2.0, 1.6, 6.8)
    for z, r in ((-3.4, 0.6), (3.4, -0.6)):
        q = h.add(Part(f"quillon_{'a' if z < 0 else 'b'}", (0, -3.2, z), (r, 0, 0))); q.box("py_horn_tip", -0.5, -3.2, -0.5, 1.0, 3.4, 1.0)
    h.box("py_iron", -0.55, -9.0, -1.6, 1.1, 5.2, 3.2)
    h.box("py_steel", -0.45, -27.0, -2.4, 0.9, 18.4, 5.4); h.box("py_iron", -0.6, -27.4, 1.6, 1.2, 19.0, 1.4)
    h.box("py_steel", -0.4, -30.0, -3.2, 0.8, 3.4, 5.4); h.box("py_steel", -0.35, -32.4, -3.6, 0.7, 2.6, 3.8); h.box("py_steel", -0.3, -34.2, -3.8, 0.6, 2.0, 2.0)          # the hooked tip
    for i in range(4): h.box("py_steel", -0.35, -24.4 + i * 4.0, -3.2, 0.7, 2.4, 1.0)                                          # notches, one for each great debt
    for i in range(4): h.box("py_hoof", -0.6, -24.8 + i * 4.2, 0.2, 1.2, 1.4, 1.0)
    h.box("py_trim", -0.55, -25.0, -0.6, 1.1, 14.6, 0.5)
    h.add(Part("f2_edge", (0, 0, 0))).box("py_fire", -0.25, -28.6, -3.9, 0.5, 21.0, 1.0).box("py_hot", -0.65, -25.0, -0.65, 1.3, 14.6, 0.6)
    g = arms["l"].add(Part("hand_l", (0, 10.0, -0.8), (0.9, 0, 0)))                                  # the hook
    e = chain_links(g, "haul", (0, 0, 0), (0, 0, 0), 7, "py_iron_light", 1.5)
    e.box("py_iron", -0.8, 1.2, -0.8, 1.6, 1.6, 1.6)
    k1 = e.add(Part("hook_a", (0, 2.6, 0), (0, 0, 0))); k1.box("py_steel", -0.5, 0, -0.5, 1.0, 3.4, 1.0)
    k2 = k1.add(Part("hook_b", (0, 3.1, 0), (-1.1, 0, 0))); k2.box("py_steel", -0.45, -0.2, -0.45, 0.9, 3.0, 0.9)
    k3 = k2.add(Part("hook_c", (0, 2.6, 0), (-1.1, 0, 0))); k3.box("py_steel", -0.4, -0.2, -0.4, 0.8, 2.8, 0.8)
    k4 = k3.add(Part("hook_d", (0, 2.4, 0), (-0.6, 0, 0))); k4.box("py_steel", -0.25, -0.1, -0.25, 0.5, 2.0, 0.5)
    chain_links(arms["l"], "wrap", (1.8, 7.4, 1.6), (0.3, 0, -0.1), 4)
    spade_tail(body, 0.4, 2.8, 6, 4.0, 1.9, "py_hide", "py_hide_dark", droop=-0.85)
    return root


MOBS = [
    ("cindling", cindling, (128, 128), False, 14, 14),
    ("pyre_bailiff", pyre_bailiff, (128, 128), False, 7.6, 4),
    ("pyre_cantor", pyre_cantor, (128, 128), False, 8.4, 6),
    ("tollkeeper", tollkeeper, (256, 128), False, 6.4, 4),
    ("izkarath", izkarath, (256, 256), False, 5, -2),
]
