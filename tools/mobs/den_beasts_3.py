"""The monsters of the third four den gates (DESIGN-DOCUMENT §9f): the Lost Line's Strapling, Cablegnaw and Halvorn;
the Cold Foundry's Slagling, Spoilheap and Brondt; the Ledger Court's Namebearer, Cudgelkin and Haesol; the Watching
Stage's Starhusk, Voidhound and Aurelith.

Not run on its own: tools/mobs/wave.py imports this after den_beasts_2 and appends MOBS. Part names are the ones
WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
from den_beasts import side_box
from den_beasts_2 import LR, joint
from mobmodel import Part

W.MATS.update({
    # Lost Line
    "ll_skin": ((168, 178, 172), (208, 216, 208), (112, 124, 122), "smooth", False),
    "ll_suit": ((58, 64, 74), (92, 100, 112), (34, 38, 46), "cloth", False),
    "ll_shirt": ((198, 200, 188), (228, 230, 220), (146, 148, 138), "cloth", False),
    "ll_tie": ((138, 46, 44), (178, 78, 70), (88, 26, 28), "cloth", False),
    "ll_strap": ((156, 146, 120), (196, 188, 162), (104, 96, 76), "bands", False),
    "ll_ring": ((224, 222, 208), (250, 250, 240), (166, 164, 150), "smooth", False),
    "ll_green": ((44, 82, 78), (80, 122, 114), (24, 50, 50), "cloth", False),
    "ll_brass": ((192, 154, 82), (240, 210, 136), (124, 92, 42), "metal", False),
    "ll_steel": ((138, 146, 154), (198, 206, 214), (82, 88, 98), "metal", False),
    "ll_black": ((30, 32, 38), (62, 66, 74), (16, 18, 22), "smooth", False),
    "ll_wire": ((44, 42, 48), (80, 76, 84), (24, 22, 28), "bands", False),
    "ll_hide": ((104, 90, 84), (142, 126, 116), (66, 56, 54), "fur", False),
    "ll_copper": ((202, 116, 70), (244, 170, 122), (136, 70, 40), "metal", False),
    "ll_ghost": ((132, 246, 210), (232, 255, 246), (62, 176, 146), "flame", True),
    "ll_spark": ((255, 232, 130), (255, 255, 230), (230, 160, 40), "flame", True),
    "ll_red": ((255, 82, 58), (255, 206, 176), (170, 26, 28), "eye", True),
    # Cold Foundry
    "cf_iron": ((78, 80, 92), (124, 126, 140), (46, 48, 58), "metal", False),
    "cf_soot": ((52, 46, 50), (84, 76, 80), (30, 26, 30), "rock", False),
    "cf_crust": ((88, 62, 56), (128, 94, 82), (54, 36, 34), "rock", False),
    "cf_melt": ((255, 148, 48), (255, 238, 164), (214, 76, 22), "flame", True),
    "cf_white": ((255, 222, 140), (255, 252, 226), (250, 156, 60), "flame", True),
    "cf_blade": ((158, 162, 176), (218, 222, 234), (98, 102, 116), "metal", False),
    "cf_rust": ((146, 88, 60), (188, 126, 88), (96, 54, 38), "metal", False),
    "cf_grip": ((84, 58, 44), (122, 88, 66), (52, 34, 28), "bands", False),
    "cf_apron": ((112, 76, 52), (150, 108, 78), (72, 46, 32), "cloth", False),
    "cf_skin": ((142, 112, 96), (180, 148, 128), (96, 72, 62), "smooth", False),
    "cf_beard": ((92, 88, 90), (142, 138, 138), (54, 50, 54), "fur", False),
    "cf_gold": ((212, 162, 72), (250, 216, 136), (140, 98, 38), "metal", False),
    # Ledger Court
    "lc_black": ((32, 30, 40), (62, 60, 76), (16, 14, 22), "cloth", False),
    "lc_ink": ((52, 58, 86), (86, 94, 128), (30, 34, 54), "cloth", False),
    "lc_white": ((226, 224, 232), (250, 250, 254), (170, 170, 186), "cloth", False),
    "lc_face": ((214, 216, 226), (242, 244, 250), (156, 160, 180), "smooth", False),
    "lc_red": ((160, 38, 40), (206, 78, 70), (100, 20, 26), "cloth", False),
    "lc_gold": ((210, 166, 78), (250, 222, 146), (138, 102, 42), "metal", False),
    "lc_paper": ((236, 224, 190), (252, 246, 226), (190, 174, 136), "paper", False),
    "lc_wood": ((98, 62, 44), (138, 94, 68), (62, 38, 28), "grain", False),
    "lc_iron": ((84, 88, 98), (136, 142, 154), (48, 52, 60), "metal", False),
    "lc_blue": ((74, 116, 158), (122, 166, 204), (42, 72, 110), "smooth", False),
    "lc_hair": ((58, 40, 38), (96, 70, 62), (32, 22, 22), "fur", False),
    "lc_tiger": ((196, 142, 72), (228, 184, 116), (72, 46, 34), "bands", False),
    "lc_wisp": ((112, 196, 255), (232, 248, 255), (52, 112, 220), "flame", True),
    "lc_eye": ((255, 74, 62), (255, 214, 190), (170, 22, 34), "eye", True),
    "lc_horn": ((214, 196, 160), (242, 230, 204), (150, 130, 98), "horn", False),
    # Watching Stage
    "ws_night": ((36, 36, 78), (66, 64, 122), (18, 18, 44), "smooth", False),
    "ws_deep": ((20, 20, 48), (42, 40, 86), (10, 10, 26), "smooth", False),
    "ws_plate": ((186, 188, 212), (234, 236, 250), (124, 126, 156), "metal", False),
    "ws_gold": ((220, 180, 98), (255, 230, 160), (148, 112, 54), "metal", False),
    "ws_cloth": ((74, 62, 144), (116, 102, 192), (44, 36, 94), "cloth", False),
    "ws_star": ((255, 244, 190), (255, 255, 248), (244, 196, 100), "flame", True),
    "ws_line": ((160, 170, 255), (226, 232, 255), (104, 112, 230), "rune", True),
    "ws_mane": ((92, 78, 190), (170, 156, 250), (52, 44, 122), "flame", True),
    "ws_marble": ((214, 212, 228), (246, 246, 252), (160, 156, 182), "smooth", False),
    "ws_crack": ((196, 132, 255), (244, 220, 255), (124, 62, 206), "rune", True),
    "ws_claw": ((206, 206, 236), (248, 248, 255), (142, 142, 184), "bone", False),
})


def star(p, mat, x, y, z, r, d=0.5):
    """A four-pointed star, flat to the front."""
    p.box(mat, x - r, y - r * 0.24, z - d / 2, 2 * r, r * 0.48, d)
    p.box(mat, x - r * 0.24, y - r, z - d / 2, r * 0.48, 2 * r, d)
    p.box(mat, x - r * 0.46, y - r * 0.46, z - d / 2 - 0.05, r * 0.92, r * 0.92, d + 0.1)


# ---------------------------------------------------------------- the Lost Line

def strapling():
    """A passenger of the last train who never let go. Loose suit, no face to speak of, arms pulled long by years of
    hanging on; the strap and a stretch of the bar are still in its left hand."""
    root, body, head, la, ra = W.biped(12, 12, 7.4, 4.0, 16, 2.4, "ll_suit", "ll_suit", "ll_black", 0.26)
    body.box("ll_shirt", -1.6, -11.8, -2.35, 3.2, 7.6, 0.6)
    body.box("ll_tie", -0.6, -11.4, -2.7, 1.2, 7.4, 0.5)
    for n, s in LR:
        side_box(body, "ll_suit", s, 1.2, -12.2, -2.5, 3.0, 11.4, 0.8)               # open jacket
        c = body.add(Part(f"coat_{n}", (s * 2.2, -0.8, 0.4), (0.12, 0, s * -0.1)))
        side_box(c, "ll_suit", s, -1.8, 0, -2.6, 3.8, 5.0 + (s > 0) * 1.4, 5.0)
        side_box(body, "ll_suit", s, 2.8, -12.6, -2.3, 1.8, 2.2, 4.6)
    head.rot = (0.35, 0, 0.22)
    head.box("ll_skin", -1.0, -1.6, -1.0, 2.0, 2.0, 2.0)
    head.box("ll_skin", -2.7, -7.6, -3.0, 5.4, 6.4, 5.6)
    head.box("ll_black", -2.9, -8.2, -2.6, 5.8, 2.6, 5.5)
    head.box("ll_black", -2.9, -6.2, 0.4, 5.8, 2.8, 2.5)
    head.box("ll_black", -2.0, -5.4, -3.15, 4.0, 1.3, 0.4)                          # where the eyes ought to be
    for s in (1, -1): side_box(head, "ll_ghost", s, 0.8, -5.0, -3.35, 0.8, 0.6, 0.3)
    jaw = head.add(Part("jaw", (0, -2.4, -0.6), (0.3, 0, 0)))
    jaw.box("ll_skin", -2.0, 0, -2.2, 4.0, 1.6, 3.0)
    jaw.box("ll_black", -1.4, -0.5, -2.1, 2.8, 0.6, 1.8)
    for a, s in ((la, 1), (ra, -1)):
        a.box("ll_suit", -1.6, -1.2, -1.6, 3.2, 8.6, 3.2, s < 0)
        a.box("ll_shirt", -1.4, 7.2, -1.4, 2.8, 1.0, 2.8, s < 0)
        a.box("ll_skin", -1.0, 8.0, -1.0, 2.0, 7.4, 2.0, s < 0)
        for q in (-0.9, 0.0, 0.9): a.box("ll_skin", q - 0.3, 14.8, -0.9, 0.6, 3.4 - abs(q) * 0.6, 0.7, s < 0)
    la.rot, ra.rot = (-2.7, 0, 0.18), (-0.5, 0, 0.1)                                  # one arm up, one groping ahead
    h = la.add(Part("hand_l", (0, 15.6, -0.4), (2.7, 0, 0)))
    for y, w, ht in ((-3.6, 4.0, 0.9), (0.4, 4.0, 0.9)): h.box("ll_ring", -w / 2, y, -0.5, w, ht, 1.0)
    for x in (-2.4, 1.5): h.box("ll_ring", x, -3.2, -0.5, 0.9, 4.0, 1.0)
    h.box("ll_strap", -0.8, -9.6, -0.3, 1.6, 6.2, 0.6)
    h.box("ll_steel", -5.6, -10.6, -0.7, 9.6, 1.4, 1.4)
    for lg in root.children:
        if lg.name.startswith("leg_"): lg.box("ll_suit", -1.9, 0, -1.9, 3.8, 9.6, 3.8)
    return root


def cablegnaw():
    """Something between a rat and a hound that lives on the third rail: bald flanks, a mane of torn cable, copper teeth
    and a tail that still carries the current."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    body.box("ll_hide", -3.6, -4.6, -6.4, 7.2, 7.4, 7.6)                            # deep chest
    body.box("ll_hide", -3.0, -3.8, 0.8, 6.0, 5.8, 6.6)
    body.box("ll_skin", -2.4, 1.6, -5.6, 4.8, 1.6, 11.0)
    for i in range(5): body.box("ll_copper", -0.5, -5.6 + i * 0.25, -5.4 + i * 2.5, 1.0, 1.4, 1.5)   # spine contacts
    for i in range(3):
        for s in (1, -1): side_box(body, "ll_wire", s, 3.0 - i * 0.2, -3.4 + i * 0.4, -4.6 + i * 3.6, 0.9, 5.2, 0.8)
    neck = body.add(Part("neck", (0, -2.4, -5.8), (0.35, 0, 0)))
    neck.box("ll_hide", -2.3, -2.6, -4.6, 4.6, 5.0, 5.4)
    mane = neck.add(Part("mane", (0, -2.0, -1.4)))
    for i in range(11):
        a = (i - 5) * 0.32
        c = mane.add(Part(f"cable{i}", (math.sin(a) * 2.4, -0.4 + abs(a) * 1.1, (i % 3) * 1.0 - 1), (-0.75 - 0.2 * (i % 3), 0, a * 0.95)))
        ln = 6.2 - abs(i - 5) * 0.35 + (i % 2)
        c.box("ll_wire", -0.45, -ln, -0.45, 0.9, ln, 0.9)
        c.box("ll_copper", -0.3, -ln - 1.0, -0.3, 0.6, 1.1, 0.6)
        if i % 3 == 0: c.box("ll_spark", -0.5, -ln - 1.8, -0.5, 1.0, 1.0, 1.0)
    head = neck.add(Part("head", (0, -0.6, -4.0), (-0.15, 0, 0)))
    head.box("ll_hide", -2.4, -2.6, -4.2, 4.8, 4.4, 4.8)
    head.box("ll_hide", -1.5, -1.0, -8.0, 3.0, 2.4, 4.2)
    head.box("ll_black", -0.8, -1.2, -8.5, 1.6, 1.1, 0.8)
    jaw = head.add(Part("jaw", (0, 1.4, -3.4), (0.25, 0, 0)))
    jaw.box("ll_hide", -1.3, 0, -4.2, 2.6, 1.0, 4.6)
    for i in range(3):
        for s in (1, -1):
            side_box(jaw, "ll_copper", s, 0.7, -1.2, -4.0 + i * 1.3, 0.5, 1.4, 0.6)
            side_box(head, "ll_copper", s, 0.8, 1.1, -7.8 + i * 1.3, 0.5, 1.3, 0.6)
    for n, s in LR:
        side_box(head, "ll_spark", s, 1.3, -1.7, -4.45, 0.9, 0.8, 0.4)
        e = head.add(Part(f"ear_{n}", (s * 1.8, -2.2, -0.8), (-0.3, 0, s * 0.45)))
        e.box("ll_skin", -1.2, -3.4, -0.3, 2.4, 3.6, 0.6)
    for name, s, z in (("fl", 1, -4.4), ("fr", -1, -4.4), ("bl", 1, 5.0), ("br", -1, 5.0)):
        lg = root.add(Part(f"leg_{name}", (s * 2.7, 14.6, z)))
        fr = z < 0
        lg.box("ll_hide", -1.3, -1.6, -1.6, 2.6, 5.2, 3.2, s < 0)
        lo = lg.add(Part(f"leg_{name}_low", (0, 3.2, 0.2 if fr else 0.8), (-0.18 if fr else 0.35, 0, 0)))
        lo.box("ll_skin", -0.8, 0, -0.8, 1.6, 5.6, 1.6, s < 0)
        lo.box("ll_wire", -1.0, 1.0, -1.0, 2.0, 0.8, 2.0, s < 0)
        ft = lo.add(Part(f"leg_{name}_foot", (0, 5.2, 0), (0.18 if fr else -0.35, 0, 0)))
        ft.box("ll_skin", -1.1, 0, -2.0, 2.2, 1.0, 3.0, s < 0)
        for q in (-0.8, 0.1): ft.box("ll_copper", q, 0.2, -2.8, 0.6, 0.7, 1.0, s < 0)
    p, pv, rt = body, (0, -2.0, 7.0), (0.5, 0, 0)
    for i in range(5):
        t = p.add(Part(f"tail{i + 1}", pv, rt))
        w = 1.5 - i * 0.18
        t.box("ll_wire", -w / 2, -w / 2, 0, w, w, 4.4)
        if i % 2: t.box("ll_copper", -w / 2 - 0.2, -w / 2 - 0.2, 1.4, w + 0.4, w + 0.4, 0.9)
        p, pv, rt = t, (0, 0, 4.2), (-0.32, 0, 0)
    for a in (0, 0.8, -0.8):
        f = p.add(Part(f"fray{int(a * 10)}", (0, 0, 4.2), (0, a, 0)))
        f.box("ll_copper", -0.2, -0.2, 0, 0.4, 0.4, 2.4)
        f.box("ll_spark", -0.5, -0.5, 2.2, 1.0, 1.0, 1.0)
    return root


def halvorn():
    """The last conductor. The uniform still fits; the man inside is mostly tunnel. His head is the lamp of the engine he
    would not leave, a ticket punch as long as he is tall hangs from his right hand, a lantern from the left."""
    root, body, head, la, ra = W.biped(15, 17, 10, 5.6, 15, 3.4, "ll_green", "ll_green", "ll_black", 0.1)
    body.box("ll_green", -5.8, -17.6, -3.4, 11.6, 8.0, 6.8)
    body.box("ll_black", -5.3, -4.2, -3.1, 10.6, 1.7, 6.2)
    body.box("ll_brass", -1.3, -4.5, -3.5, 2.6, 2.3, 0.8)
    for y in (-15.4, -12.4, -9.4, -6.6):
        for s in (1, -1): side_box(body, "ll_brass", s, 1.5, y, -3.75, 1.1, 1.1, 0.5)
    body.box("ll_ghost", -0.35, -16.6, -3.6, 0.7, 11.8, 0.4)                         # the coat does not quite close
    for n, s in LR:
        side_box(body, "ll_brass", s, 4.2, -18.4, -3.0, 4.8, 1.0, 6.0)               # epaulettes with fringe
        for z in (-2.6, -0.9, 0.8, 2.4): side_box(body, "ll_brass", s, 8.2, -17.6, z - 0.4, 0.8, 2.2, 0.8)
        c = body.add(Part(f"coat_{n}", (s * 2.9, -2.4, 0), (0, 0, s * -0.07)))
        side_box(c, "ll_green", s, -2.6, 0, -3.3, 5.6, 14.0, 6.6)
        side_box(c, "ll_brass", s, -2.7, 12.4, -3.45, 5.8, 0.7, 6.9)
        side_box(c, "ll_black", s, -2.8, 14.0, -2.9, 4.8, 1.8, 5.8)
    for i, x in enumerate((-3.4, 0, 3.4)):                                             # torn straps hang down his back
        t = body.add(Part(f"strap{i}", (x, -15.0, 3.6), (0.22, 0, x * 0.03)))
        t.box("ll_strap", -0.8, 0, -0.25, 1.6, 12.0 + (i % 2) * 3, 0.5)
        t.box("ll_ring", -1.7, 12.0 + (i % 2) * 3, -0.4, 3.4, 0.8, 0.8); t.box("ll_ring", -1.7, 15.0 + (i % 2) * 3, -0.4, 3.4, 0.8, 0.8)
        for q in (-1.7, 0.9): t.box("ll_ring", q, 12.6 + (i % 2) * 3, -0.4, 0.8, 2.6, 0.8)
    head.pivot = (0, -17.2, -0.4)
    head.box("ll_black", -1.7, -2.8, -1.7, 3.4, 3.4, 3.4)
    head.box("ll_black", -3.8, -10.2, -3.4, 7.6, 7.6, 6.8)
    head.box("ll_brass", -4.3, -10.7, -4.8, 8.6, 1.3, 1.8); head.box("ll_brass", -4.3, -3.4, -4.8, 8.6, 1.3, 1.8)
    for s in (1, -1): side_box(head, "ll_brass", s, 3.0, -9.6, -4.8, 1.3, 6.4, 1.8)
    head.box("ll_ghost", -3.0, -9.4, -4.4, 6.0, 6.0, 1.0)                              # headlamp
    head.box("ll_steel", -3.0, -6.7, -5.0, 6.0, 0.6, 0.6); head.box("ll_steel", -0.3, -9.4, -5.0, 0.6, 6.0, 0.6)
    cap = head.add(Part("mane", (0, -10.4, 0), (0.04, 0, 0.08)))
    cap.box("ll_green", -4.2, -2.2, -4.0, 8.4, 2.4, 8.0)
    cap.box("ll_green", -5.4, -4.4, -5.0, 10.8, 2.4, 10.4)
    cap.box("ll_black", -3.8, -0.4, -7.0, 7.6, 0.7, 3.4)
    cap.box("ll_brass", -4.3, -1.6, -4.2, 8.6, 0.8, 8.4)
    cap.box("ll_brass", -1.3, -4.0, -5.6, 2.6, 2.6, 0.8)
    r = head.add(Part("f2_glare", (0, -6.4, -4.7)))                                     # second half: the lamp turns red
    r.box("ll_red", -3.1, -3.1, -0.3, 6.2, 6.2, 0.6)
    for a, s in ((la, 1), (ra, -1)):
        a.box("ll_green", -2.2, -1.6, -2.2, 4.4, 8.8, 4.4, s < 0)
        a.box("ll_brass", -2.4, 7.0, -2.4, 4.8, 0.7, 4.8, s < 0); a.box("ll_brass", -2.4, 8.4, -2.4, 4.8, 0.7, 4.8, s < 0)
        a.box("ll_shirt", -1.9, 9.4, -1.9, 3.8, 1.0, 3.8, s < 0)
        a.box("ll_ring", -1.7, 10.4, -1.8, 3.4, 4.2, 3.6, s < 0)
    ra.rot, la.rot = (-0.5, 0, 0.12), (-0.35, 0, -0.18)
    h = ra.add(Part("hand_r", (0, 13.4, -0.4), (1.0, 0, 0)))                             # the ticket punch: a pair of steel jaws
    for n, s in LR:
        g = h.add(Part(f"punch_{n}", (0, -1.0, 0), (0, 0, s * 0.10)))
        g.box("ll_steel", -0.7 + s * 0.7, 0, -0.8, 1.4, 11.0, 1.6, s < 0)
        g.box("ll_brass", -0.9 + s * 0.7, 9.4, -1.0, 1.8, 2.4, 2.0, s < 0)
        j = h.add(Part(f"punch_jaw_{n}", (0, -1.0, 0), (0, 0, s * -0.16)))
        j.box("ll_steel", -1.1 + s * 1.2, -17.0, -1.1, 2.2, 17.0, 2.2, s < 0)
        j.box("ll_steel", -1.3 + s * 0.6, -19.4, -1.3, 2.6, 3.4, 2.6, s < 0)
        for q in range(3): j.box("ll_red" if q == 1 else "ll_steel", s * 0.2 - 0.5, -15.6 + q * 3.4, -0.6, 1.0, 1.4, 1.2, s < 0)
    h.box("ll_brass", -2.0, -2.6, -1.5, 4.0, 3.2, 3.0)
    lan = la.add(Part("hand_l", (0, 14.4, 0), (0.35, 0, 0.18)))
    lan.box("ll_steel", -2.2, 0, -0.3, 4.4, 0.6, 0.6)
    for x in (-2.2, 1.6): lan.box("ll_steel", x, 0.4, -0.3, 0.6, 3.6, 0.6)
    lan.box("ll_green", -2.4, 3.6, -2.4, 4.8, 1.4, 4.8)
    lan.box("ll_ghost", -1.8, 5.0, -1.8, 3.6, 4.4, 3.6)
    for x in (-2.1, 1.3):
        for z in (-2.1, 1.3): lan.box("ll_brass", x, 4.8, z, 0.8, 4.8, 0.8)
    lan.box("ll_green", -2.7, 9.4, -2.7, 5.4, 1.4, 5.4)
    return root


# ---------------------------------------------------------------- the Cold Foundry

def slagling():
    """What drips off a forge that is never put out: a knee-high lump of slag with a belly of melt, a crooked grin and a
    ladle it stole for a hat."""
    root, body, head, la, ra = W.biped(5, 7.6, 7.6, 6.0, 8, 2.2, "cf_crust", "cf_crust", "cf_soot", 0.12)
    body.box("cf_melt", -2.6, -5.4, -3.3, 5.2, 4.2, 0.6)
    body.box("cf_white", -1.4, -4.6, -3.5, 2.8, 2.4, 0.4)
    for x, y, w, h in ((-4.2, -7.0, 2.0, 2.2), (2.4, -3.2, 2.0, 2.6), (-3.6, -2.0, 1.6, 1.6)): body.box("cf_soot", x, y, -3.6, w, h, 6.6)
    body.box("cf_melt", -4.0, -4.2, -1.4, 8.0, 0.7, 2.6)
    back = body.add(Part("shell", (0, -5.0, 3.0), (-0.2, 0, 0)))
    for x, y, z, w in ((-2.8, -2.6, -0.4, 2.6), (0.2, -3.4, -0.6, 3.0), (-1.2, -0.4, 0, 2.8)): back.box("cf_soot", x, y, z, w, w, w * 0.8)
    back.box("cf_melt", -2.4, -0.4, 0.4, 4.8, 0.6, 1.4)
    head.pivot = (0, -6.8, -1.2)
    head.box("cf_crust", -3.4, -5.6, -3.6, 6.8, 5.8, 6.2)
    head.box("cf_soot", -3.8, -4.4, -3.9, 7.6, 1.2, 3.0)
    for s in (1, -1):
        side_box(head, "cf_white", s, 0.9, -3.4, -3.85, 1.7, 1.2, 0.5)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 3.0, -3.4, 0), (0, s * 0.4, s * -0.35)))
        side_box(e, "cf_crust", s, 0, -1.0, -0.4, 3.4, 1.8, 0.9)
    jaw = head.add(Part("jaw", (0, -1.4, -0.8), (0.22, 0, 0)))
    jaw.box("cf_soot", -2.9, 0, -3.2, 5.8, 1.9, 3.6)
    jaw.box("cf_melt", -2.3, -0.5, -2.9, 4.6, 0.6, 3.0)
    for x in (-2.2, -0.5, 1.3): jaw.box("cf_iron", x, -1.1, -3.1, 0.8, 1.3, 0.7)
    lad = head.add(Part("mane", (0, -5.4, -0.4), (-0.12, 0, 0.2)))
    lad.box("cf_iron", -4.0, -1.0, -4.0, 8.0, 1.2, 8.0)
    lad.box("cf_iron", -3.3, -3.6, -3.3, 6.6, 2.8, 6.6)
    lad.box("cf_rust", -0.7, -2.0, 3.0, 1.4, 1.0, 7.0)
    for a, s in ((la, 1), (ra, -1)):
        a.box("cf_soot", -1.5, 3.0, -1.6, 3.0, 4.0, 3.2, s < 0)
        a.box("cf_melt", -1.2, 2.2, -1.2, 2.4, 0.9, 2.4, s < 0)
        for q in (-1.1, 0, 1.1): a.box("cf_iron", q - 0.35, 6.8, -1.0, 0.7, 2.2, 0.8, s < 0)
    return root


def sword(p, x, y, z, rx, rz, ln, name, w=1.4, mat="cf_blade", guard="cf_rust"):
    """A blade standing up out of whatever it is stuck in."""
    q = p.add(Part(name, (x, y, z), (rx, 0, rz)))
    q.box(mat, -w / 2, -ln, -0.25, w, ln, 0.5)
    q.box(mat, -w / 4, -ln - 1.2, -0.2, w / 2, 1.3, 0.4)
    q.box(guard, -w * 1.15, -0.4, -0.5, w * 2.3, 0.8, 1.0)
    return q


def hilt(p, x, y, z, rx, rz, name, k=1.0):
    """The same sword the other way round: only the grip sticks out."""
    q = p.add(Part(name, (x, y, z), (rx, 0, rz)))
    q.box("cf_rust", -1.6 * k, -1.0, -0.5 * k, 3.2 * k, 0.8, 1.0 * k)
    q.box("cf_grip", -0.45 * k, -4.2 * k - 0.8, -0.45 * k, 0.9 * k, 3.6 * k, 0.9 * k)
    q.box("cf_gold", -0.7 * k, -5.2 * k - 0.8, -0.7 * k, 1.4 * k, 1.2 * k, 1.4 * k)
    return q


def spoilheap():
    """Every sword the smith threw away, and there were thousands. They got up together. Blades for shoulders, blades for
    fingers, one furnace-eye low in the pile, and it never stands quite still."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0), (0.12, 0, 0)))
    body.box("cf_iron", -5.0, -10.0, -4.0, 10.0, 10.4, 8.0)
    body.box("cf_rust", -6.0, -8.6, -3.2, 12.0, 4.0, 6.6)
    body.box("cf_soot", -4.2, -1.0, -3.4, 8.4, 3.0, 6.8)
    body.box("cf_melt", -2.0, -6.8, -4.4, 4.0, 2.6, 0.8)
    body.box("cf_white", -1.0, -6.1, -4.7, 2.0, 1.2, 0.5)
    for i, (x, y, z, rx, rz, ln) in enumerate(((-3.6, -9.4, 1.6, -0.35, -0.5, 11), (-1.4, -10.0, 2.2, -0.5, -0.15, 14), (1.0, -10.0, 1.6, -0.3, 0.12, 12), (3.2, -9.6, 2.4, -0.55, 0.42, 15),
                                               (-5.2, -7.0, 0.4, -0.1, -1.05, 10), (5.2, -7.4, 0.2, 0.1, 1.0, 11), (0.4, -5.0, 3.6, -1.1, 0.2, 10), (-2.6, -4.0, 3.4, -1.3, -0.4, 9))):
        sword(body, x, y, z, rx, rz, ln, f"blade{i}", 1.5 + (i % 3) * 0.35, "cf_rust" if i in (2, 6) else "cf_blade")
    for i, (x, y, z, rx, rz) in enumerate(((-4.4, -8.4, -2.6, 0.7, -0.6), (4.0, -8.8, -2.8, 0.8, 0.5), (-3.4, -2.6, -3.4, 1.3, -0.4), (3.4, -3.4, -3.4, 1.35, 0.3), (0.2, -9.8, -2.6, 0.9, 0.05), (-5.0, -4.0, 1.2, -0.2, -1.4), (5.0, -3.6, 1.4, -0.2, 1.4))):
        hilt(body, x, y, z, rx, rz, f"hilt{i}")
    head = body.add(Part("head", (0, -9.6, -2.8), (0.1, 0, 0)))                            # a helm that was not good enough either
    head.box("cf_iron", -2.8, -5.6, -3.4, 5.6, 5.8, 5.6)
    head.box("cf_rust", -3.1, -3.6, -3.7, 6.2, 0.9, 2.4)
    head.box("cf_soot", -2.2, -2.6, -3.6, 4.4, 1.4, 0.5)
    for s in (1, -1): side_box(head, "cf_melt", s, 0.6, -2.4, -3.8, 1.2, 0.8, 0.4)
    head.box("cf_iron", -0.5, -3.0, -4.1, 1.0, 3.4, 0.8)
    for s in (1, -1): sword(head, s * 2.4, -4.4, -0.4, -0.2, s * 0.75, 6, f"horn_{'l' if s > 0 else 'r'}", 1.1)
    for n, s in LR:
        a = body.add(Part(f"arm_{n}", (s * 6.4, -8.0, -0.4), (-0.35, 0, s * -0.28)))
        a.box("cf_iron", -1.8, -1.8, -1.8, 3.6, 3.6, 3.6)
        for q, (x, z, r) in enumerate(((-0.8, -0.6, 0.06), (0.8, 0.5, -0.05), (0, -0.9, 0))):
            b = a.add(Part(f"arm_{n}_b{q}", (x, 1.2, z), (0, 0, r)))
            b.box("cf_blade" if q else "cf_rust", -0.7, 0, -0.3, 1.4, 9.0, 0.6)
        f = a.add(Part(f"hand_{n}", (0, 9.4, -0.2), (-0.3, 0, 0)))
        f.box("cf_iron", -1.7, -1.0, -1.7, 3.4, 2.8, 3.4)
        for q in range(4):
            b = f.add(Part(f"hand_{n}_f{q}", ((q - 1.5) * 1.0, 1.4, -0.6 + abs(q - 1.5) * 0.5), (-0.15, 0, (q - 1.5) * -0.16)))
            b.box("cf_blade", -0.45, 0, -0.2, 0.9, 8.0 - abs(q - 1.5), 0.4)
            b.box("cf_blade", -0.2, 7.6 - abs(q - 1.5), -0.15, 0.4, 1.6, 0.3)
        lg = root.add(Part(f"leg_{n}", (s * 3.0, 14.6, 0)))
        lg.box("cf_soot", -1.8, -0.6, -1.8, 3.6, 3.4, 3.6)
        for q, (x, z, r) in enumerate(((-1.0, 0.8, 0.12), (1.0, 0.8, -0.12), (0, -1.0, 0.0))):
            b = lg.add(Part(f"leg_{n}_b{q}", (x, 2.0, z), (0.05 if z < 0 else -0.05, 0, r)))
            b.box("cf_blade" if q != 1 else "cf_rust", -0.75, 0, -0.3, 1.5, 7.4, 0.6)
        lg.box("cf_iron", -2.4, 8.4, -3.2, 4.8, 1.0, 5.4)
    return root


def brondt():
    """The unpaid smith. An order was placed, the customer was a god, the bill is still open. A giant in a leather apron
    with a furnace where his stomach was; the right arm ends in the hammer because letting go of it took too long."""
    root, body, head, la, ra = W.biped(13, 18, 17, 11, 15, 5.4, "cf_skin", "cf_apron", "cf_iron", 0.16)
    la.pivot, ra.pivot = (11.0, -15.0, -0.6), (-11.0, -15.0, -0.6)
    body.box("cf_skin", -10.4, -18.6, -5.8, 20.8, 7.6, 11.6)                        # shoulders
    body.box("cf_skin", -6.6, -20.2, -3.6, 13.2, 2.6, 7.8)
    body.box("cf_apron", -7.4, -13.0, -6.3, 14.8, 13.4, 1.2)
    body.box("cf_iron", -8.9, -3.0, -6.0, 17.8, 2.6, 12.0)
    body.box("cf_iron", -5.0, -12.0, -7.0, 10.0, 1.4, 1.4); body.box("cf_iron", -5.0, -4.8, -7.0, 10.0, 1.4, 1.4)   # furnace door
    for x in (-5.0, 3.6): body.box("cf_iron", x, -12.0, -7.0, 1.4, 8.0, 1.4)
    body.box("cf_melt", -3.8, -10.8, -6.6, 7.6, 6.2, 0.6)
    body.box("cf_white", -2.4, -8.4, -6.8, 4.8, 3.4, 0.4)
    for x in (-2.2, -0.4, 1.4): body.box("cf_iron", x, -10.8, -7.0, 0.8, 6.2, 0.5)
    heat = body.add(Part("f2_heat", (0, 0, 0)))                                       # second half: he opens it and glows through
    for (x, y, z, w, h, d) in ((-8.8, -16.4, -6.0, 0.8, 7, 0.4), (7.6, -15.6, -6.0, 0.8, 8, 0.4), (-8.0, -9.8, -6.0, 3.0, 0.8, 0.4), (5.0, -8.0, -6.0, 3.6, 0.8, 0.4), (-6.0, -17.6, 5.6, 0.8, 10, 0.5), (4.0, -16.0, 5.6, 0.8, 9, 0.5),
                               (-4.0, -10.8, 5.6, 8, 0.8, 0.5), (-10.6, -15.0, -3.0, 0.5, 0.8, 7), (10.1, -16.2, -4.0, 0.5, 0.8, 8)): heat.box("cf_melt", x, y, z, w, h, d)
    heat.box("cf_white", -4.0, -11.0, -7.3, 8.0, 6.6, 0.5)
    for i, x in enumerate((-4.4, 0, 4.4)):
        k = body.add(Part(f"kilt{i}", (x, -0.6, -5.6), (-0.1, 0, 0)))
        k.box("cf_apron", -2.3, 0, -0.5, 4.6, 9.0 + (i % 2) * 1.6, 1.0)
        k.box("cf_iron", -2.4, 7.8 + (i % 2) * 1.6, -0.7, 4.8, 1.0, 1.4)
    for i, x in enumerate((-6.6, 6.8)):                                                 # tools on the belt
        t = body.add(Part(f"tool{i}", (x, -1.0, 5.8), (0.12, 0, 0)))
        t.box("cf_grip", -0.7, 0, -0.5, 1.4, 6.0, 1.2); t.box("cf_iron", -1.6, 6.0, -0.9, 3.2, 3.0, 2.0)
    chim = body.add(Part("shell", (4.6, -17.6, 4.2), (-0.25, 0, 0.16)))                   # a flue out of his back
    chim.box("cf_iron", -2.2, -9.4, -2.2, 4.4, 10.4, 4.4)
    for y in (-9.8, -5.0): chim.box("cf_rust", -2.7, y, -2.7, 5.4, 1.2, 5.4)
    chim.box("cf_melt", -1.6, -10.2, -1.6, 3.2, 0.6, 3.2)
    head.pivot = (0, -18.4, -3.6)
    head.box("cf_skin", -3.9, -8.4, -4.4, 7.8, 8.6, 7.6)
    head.box("cf_skin", -1.1, -5.0, -5.6, 2.2, 2.4, 1.6)
    head.box("cf_soot", -4.3, -7.4, -4.9, 8.6, 1.5, 2.4)
    for s in (1, -1):
        side_box(head, "cf_melt", s, 1.1, -5.9, -4.75, 1.9, 1.1, 0.5)
        side_box(head, "cf_beard", s, 3.2, -6.4, -2.4, 1.5, 6.4, 4.6)
    head.box("cf_iron", -4.4, -10.4, -4.0, 8.8, 2.8, 8.0)                              # a skull cap riveted on
    head.box("cf_rust", -4.6, -8.2, -4.7, 9.2, 0.9, 9.0)
    for x in (-3.4, -0.5, 2.4): head.box("cf_gold", x, -8.4, -5.0, 1.0, 1.0, 0.6)
    beard = head.add(Part("jaw", (0, -2.0, -3.4), (0.12, 0, 0)))
    beard.box("cf_beard", -3.9, 0, -1.6, 7.8, 5.0, 3.4)
    for x, l in ((-2.6, 5.2), (0, 7.6), (2.6, 5.2)):
        beard.box("cf_beard", x - 1.1, 4.4, -1.3, 2.2, l, 2.4); beard.box("cf_gold", x - 1.3, 3.4 + l * 0.7, -1.5, 2.6, 1.2, 2.8)
        beard.box("cf_melt", x - 0.5, 4.2 + l, -0.6, 1.0, 0.8, 1.0)
    la.box("cf_iron", -3.2, 8.0, -3.2, 6.4, 5.6, 6.4); la.box("cf_rust", -3.5, 9.2, -3.5, 7.0, 1.0, 7.0)
    la.box("cf_skin", -2.6, 13.4, -2.8, 5.2, 3.6, 5.4)
    for q in (-1.8, 0, 1.8): la.box("cf_soot", q - 0.7, 16.2, -2.8, 1.4, 3.0, 1.6)
    tong = la.add(Part("hand_l", (0, 16.4, -1.0), (1.35, 0, 0)))                           # ladle of melt
    tong.box("cf_iron", -0.6, -9.0, -0.6, 1.2, 14.0, 1.2)
    tong.box("cf_iron", -2.8, -12.4, -2.8, 5.6, 3.6, 5.6); tong.box("cf_melt", -2.1, -12.9, -2.1, 4.2, 0.7, 4.2)
    ra.box("cf_iron", -3.4, 5.6, -3.4, 6.8, 8.6, 6.8, True)
    for y in (6.6, 10.6): ra.box("cf_rust", -3.8, y, -3.8, 7.6, 1.2, 7.6, True)
    ra.box("cf_melt", -3.55, 8.6, -3.55, 7.1, 0.9, 7.1, True)
    h = ra.add(Part("hand_r", (0, 14.0, -0.4), (-1.15, 0, 0)))                                # the hammer
    h.box("cf_grip", -1.2, -2.0, -1.2, 2.4, 9.6, 2.4)
    h.box("cf_iron", -5.2, 6.6, -8.6, 10.4, 8.6, 17.2)
    for z in (-9.6, 7.4): h.box("cf_gold", -5.7, 6.1, z, 11.4, 9.6, 2.2)
    for z in (-10.4, 9.2): h.box("cf_iron", -4.8, 7.0, z, 9.6, 7.8, 1.2)
    h.box("cf_melt", -5.4, 10.2, -5.0, 10.8, 1.0, 10.0)
    h.box("cf_melt", -1.4, 15.0, -3.6, 2.8, 0.5, 7.2)
    return root


# ---------------------------------------------------------------- the Ledger Court

def gat(head, y, brim, crown, mat="lc_black", bead="lc_wisp"):
    """The wide horsehair hat of the dead's messengers."""
    hat = head.add(Part("mane", (0, y, 0), (0.05, 0, 0)))
    hat.box(mat, -brim, -0.6, -brim, 2 * brim, 0.7, 2 * brim)
    hat.box(mat, -brim * 0.8, -1.1, -brim * 0.8, 1.6 * brim, 0.6, 1.6 * brim)
    hat.box(mat, -crown, -crown * 1.7, -crown, 2 * crown, crown * 1.7, 2 * crown)
    hat.box(mat, -crown * 0.8, -crown * 1.9, -crown * 0.8, crown * 1.6, 0.6, crown * 1.6)
    hat.box("lc_red", -crown - 0.15, -1.9, -crown - 0.15, 2 * crown + 0.3, 0.8, 2 * crown + 0.3)
    return hat


def namebearer():
    """The one who comes to fetch you. White face, black coat, a hat brim wide enough to hide the eyes until it is too
    late, and a book it reads from without hurry. It does not walk; the coat hangs a hand above the floor."""
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0)))
    body.box("lc_black", -3.8, -12.6, -2.3, 7.6, 12.8, 4.6)
    body.box("lc_white", -1.0, -12.8, -2.5, 2.0, 5.0, 0.5)
    for s in (1, -1): side_box(body, "lc_ink", s, 0.4, -12.6, -2.6, 1.2, 9.0, 0.5)
    body.box("lc_red", -4.0, -6.2, -2.6, 8.0, 1.0, 5.2)
    t = body.add(Part("tassel", (1.6, -5.4, -2.9), (-0.06, 0, 0)))
    t.box("lc_red", -0.4, 0, -0.3, 0.8, 5.4, 0.6); t.box("lc_gold", -0.7, 1.4, -0.5, 1.4, 1.0, 1.0); t.box("lc_red", -0.7, 5.0, -0.5, 1.4, 2.4, 1.0)
    sk = body.add(Part("shell", (0, -0.6, 0)))                                             # the coat below the belt, thinning into smoke
    for i, (w, d, y) in enumerate(((8.6, 5.4, 0), (9.6, 6.4, 3.4), (10.4, 7.2, 6.6))): sk.box("lc_black", -w / 2, y, -d / 2, w, 3.6, d)
    for i in range(8):
        a = i * math.pi / 4
        h = sk.add(Part(f"hem{i}", (4.4 * math.cos(a), 9.6, 3.0 * math.sin(a)), (0.22 * math.sin(a), 0, -0.22 * math.cos(a))))
        h.box("lc_black", -1.4, 0, -0.8, 2.8, 2.6 + (i % 3) * 0.9, 1.6)
        if i % 2: h.box("lc_wisp", -0.4, 2.4 + (i % 3) * 0.9, -0.4, 0.8, 1.2, 0.8)
    head = body.add(Part("head", (0, -12.6, 0), (0.1, 0, 0)))
    head.box("lc_face", -1.0, -1.8, -1.0, 2.0, 2.2, 2.0)
    head.box("lc_face", -2.4, -7.4, -2.7, 4.8, 6.0, 5.0)
    head.box("lc_black", -2.6, -7.6, -1.6, 5.2, 4.0, 4.2)
    for s in (1, -1):
        side_box(head, "lc_black", s, 0.5, -5.2, -2.95, 1.6, 1.1, 0.4)
        side_box(head, "lc_wisp", s, 0.9, -4.9, -3.1, 0.7, 0.6, 0.3)
        side_box(head, "lc_gold", s, 2.4, -3.2, -0.8, 0.3, 5.6, 0.3)                       # chin beads
    head.box("lc_black", -0.7, -2.7, -2.9, 1.4, 0.5, 0.4)
    gat(head, -6.9, 7.0, 2.7)
    for n, s in LR:
        a = body.add(Part(f"arm_{n}", (s * 4.6, -11.2, 0), (-0.85 if s > 0 else -0.5, 0, s * -0.1)))
        a.box("lc_black", -1.5, -1.0, -1.5, 3.0, 6.4, 3.0, s < 0)
        a.box("lc_black", -2.0, 4.8, -2.4, 4.0, 4.6, 5.2, s < 0)                              # wide sleeve
        a.box("lc_ink", -2.1, 8.8, -2.5, 4.2, 0.8, 5.4, s < 0)
        a.box("lc_face", -0.8, 9.2, -0.9, 1.6, 2.6, 1.8, s < 0)
        for q in (-0.6, 0.3): a.box("lc_face", q, 11.4, -0.7, 0.4, 2.0, 0.5, s < 0)
    b = body.children[-2].add(Part("hand_l", (0, 11.6, -0.8), (0.95, 0, 0)))                    # the open book
    for s in (1, -1):
        g = b.add(Part(f"page_{'l' if s > 0 else 'r'}", (0, 0, 0), (0, 0, s * -0.16)))
        side_box(g, "lc_ink", s, 0, -0.2, -3.4, 3.8, 0.5, 5.4)
        side_box(g, "lc_paper", s, 0.1, -0.9, -3.1, 3.4, 0.8, 4.8)
        for q in range(3): side_box(g, "lc_black", s, 0.7 + q * 0.9, -1.0, -2.6, 0.4, 0.2, 3.6)
    for i in range(3):                                                                        # name slips drifting round it
        a = i * 2 * math.pi / 3
        o = body.add(Part(f"orb{i + 1}", (8.6 * math.cos(a), -5 - i * 3, 8.6 * math.sin(a)), (0, 0, 0.15 * i)))
        o.box("lc_paper", -1.1, -2.6, -0.15, 2.2, 5.2, 0.3)
        o.box("lc_eye" if i == 0 else "lc_black", -0.4, -1.8, -0.3, 0.8, 3.4, 0.6)
    return root


def cudgelkin():
    """A dokkaebi of the lower courts: barrel body, one horn, tiger-hide kilt and an iron-studded club it is far too
    fond of. It likes wrestling, buckwheat, and people who fall over."""
    root, body, head, la, ra = W.biped(8, 11, 12, 8.4, 11, 4.2, "lc_blue", "lc_blue", "lc_blue", 0.14)
    la.pivot, ra.pivot = (7.8, -9.0, -0.4), (-7.8, -9.0, -0.4)
    body.box("lc_blue", -7.0, -11.6, -4.8, 14.0, 5.6, 9.4)
    body.box("lc_blue", -5.0, -5.4, -5.2, 10.0, 5.2, 2.0)
    body.box("lc_tiger", -6.6, -2.0, -4.9, 13.2, 2.6, 9.8)
    for i, x in enumerate((-3.8, 0, 3.8)):
        k = body.add(Part(f"kilt{i}", (x, 0, -4.4), (-0.12, 0, 0)))
        k.box("lc_tiger", -2.1, 0, -0.5, 4.2, 4.4 + (i % 2), 1.0)
    body.add(Part("kilt3", (0, 0, 4.4), (0.12, 0, 0))).box("lc_tiger", -5.6, 0, -0.5, 11.2, 4.8, 1.0)
    st = body.add(Part("strap", (0, -6.2, -5.0), (0, 0, 0.7)))
    st.box("lc_red", -8.2, -0.8, -0.2, 16.4, 1.6, 0.6)
    for x in (-3.0, 0.2, 3.4): st.box("lc_gold", x - 0.9, -0.9, -0.5, 1.8, 1.8, 0.5)                     # coins on a cord
    head.pivot = (0, -11.0, -1.6)
    head.box("lc_blue", -4.2, -7.0, -4.4, 8.4, 7.4, 7.4)
    head.box("lc_blue", -1.4, -3.8, -5.8, 2.8, 2.2, 1.8)
    head.box("lc_hair", -4.6, -8.2, -3.4, 9.2, 3.0, 7.2)
    head.box("lc_hair", -4.7, -5.4, 0.2, 9.4, 5.6, 3.6)
    head.box("lc_hair", -4.0, -5.3, -4.9, 8.0, 0.9, 0.9)
    hair = head.add(Part("mane", (0, -7.6, 1.6), (-0.4, 0, 0)))
    for i, x in enumerate((-3.4, -1.2, 1.2, 3.4)): hair.box("lc_hair", x - 1.1, -3.2 - (i % 2) * 1.4, -1.2, 2.2, 4.0 + (i % 2) * 1.4, 2.4)
    hr = head.add(Part("horn", (0.6, -7.8, -2.6), (0.15, 0, 0.1)))
    hr.box("lc_horn", -1.2, -2.4, -1.2, 2.4, 2.6, 2.4); hr.box("lc_horn", -0.8, -4.6, -0.8, 1.6, 2.4, 1.6); hr.box("lc_horn", -0.4, -6.2, -0.4, 0.8, 1.8, 0.8)
    for n, s in LR:
        side_box(head, "lc_eye", s, 1.1, -4.3, -4.65, 1.8, 1.3, 0.5)
        e = head.add(Part(f"ear_{n}", (s * 4.0, -3.8, -0.6), (0, s * 0.5, s * -0.3)))
        side_box(e, "lc_blue", s, 0, -1.2, -0.4, 3.6, 2.2, 0.9)
        side_box(e, "lc_gold", s, 2.0, 0.8, -0.3, 1.0, 1.4, 0.7)
    jaw = head.add(Part("jaw", (0, -1.0, -1.6), (0.16, 0, 0)))
    jaw.box("lc_blue", -3.8, 0, -3.4, 7.6, 2.4, 4.6)
    jaw.box("lc_red", -2.9, -0.5, -3.2, 5.8, 0.6, 2.8)
    for s in (1, -1): side_box(jaw, "lc_horn", s, 1.7, -2.4, -3.8, 1.1, 2.9, 1.1)
    jaw.box("lc_hair", -1.8, 2.0, -3.2, 3.6, 2.6, 2.2)
    for a, s in ((la, 1), (ra, -1)):
        a.box("lc_blue", -2.5, -1.8, -2.5, 5.0, 5.0, 5.0, s < 0)
        a.box("lc_hair", -2.35, 5.0, -2.35, 4.7, 2.2, 4.7, s < 0)
        a.box("lc_gold", -2.4, 7.4, -2.4, 4.8, 1.0, 4.8, s < 0)
        a.box("lc_blue", -2.4, 8.6, -2.6, 4.8, 3.6, 5.0, s < 0)
    ra.rot = (-0.4, 0, 0.1)
    h = ra.add(Part("hand_r", (0, 11.0, -0.8), (1.25, 0, 0)))                                       # the club
    h.box("lc_wood", -0.9, -3.0, -0.9, 1.8, 7.0, 1.8); h.box("lc_red", -1.1, 3.0, -1.1, 2.2, 1.2, 2.2)
    for i, (w, y0) in enumerate(((3.0, -7.6), (4.2, -12.6), (5.2, -18.0))): h.box("lc_wood", -w / 2, y0, -w / 2, w, 5.4, w)
    h.box("lc_iron", -2.9, -19.0, -2.9, 5.8, 1.4, 5.8); h.box("lc_iron", -2.4, -12.6, -2.4, 4.8, 0.9, 4.8)
    for y, r in ((-16.6, 2.6), (-14.4, 2.6), (-10.6, 2.1)):
        for (x, z) in ((r, 0), (-r, 0), (0, r), (0, -r)): h.box("lc_iron", x - 0.6, y, z - 0.6, 1.2, 1.2, 1.2)
        h.box("lc_wisp", r * 0.5, y + 0.2, -r - 0.3, 0.7, 0.7, 0.5)
    return root


def haesol():
    """The keeper of the ledger. Four and a half blocks of court robe, a beaded crown that never lets you see all of the
    face, a brush the size of a spear. Behind the shoulders stands a wheel of ten small doors; from the second half on
    they are open."""
    root, body, head, la, ra = W.biped(14, 18, 11, 6.4, 15, 3.6, "lc_red", "lc_black", "lc_black", 0.06)
    body.box("lc_red", -6.6, -18.4, -3.9, 13.2, 8.6, 7.8)
    body.box("lc_white", -1.7, -18.6, -4.1, 3.4, 4.6, 0.6)
    body.box("lc_black", -5.8, -6.6, -3.7, 11.6, 2.4, 7.4)
    for x in (-4.2, -1.4, 1.4, 4.2): body.box("lc_gold", x - 1.0, -6.4, -4.1, 2.0, 2.0, 0.6)             # jade belt
    body.box("lc_gold", -2.6, -13.8, -4.3, 5.2, 5.2, 0.6)                                                # rank badge
    body.box("lc_ink", -1.9, -13.1, -4.5, 3.8, 3.8, 0.4); body.box("lc_wisp", -0.8, -12.0, -4.7, 1.6, 1.6, 0.4)
    for i, (a, w) in enumerate(((0, 9.6), (1, 6.0), (2, 9.6), (3, 6.0))):                                 # robe skirts to the floor
        x, z = ((0, -3.2), (5.4, 0), (0, 3.2), (-5.4, 0))[i]
        k = body.add(Part(f"robe{i}", (x, -4.4, z), ((-0.14, 0, 0.14, 0)[i], 0, (0, -0.14, 0, 0.14)[i])))
        if i % 2 == 0:
            k.box("lc_red", -w / 2, 0, -0.6, w, 16.8, 1.2); k.box("lc_gold", -w / 2 - 0.1, 14.6, -0.75, w + 0.2, 0.9, 1.5); k.box("lc_black", -w / 2 - 0.1, 15.6, -0.75, w + 0.2, 1.4, 1.5)
        else:
            k.box("lc_red", -0.6, 0, -w / 2 - 0.6, 1.2, 16.6, w + 1.2); k.box("lc_gold", -0.75, 14.6, -w / 2 - 0.7, 1.5, 0.9, w + 1.4); k.box("lc_black", -0.75, 15.6, -w / 2 - 0.7, 1.5, 1.2, w + 1.4)
    ap = body.add(Part("tassel", (0, -4.6, -4.6), (-0.1, 0, 0)))
    ap.box("lc_ink", -1.6, 0, -0.2, 3.2, 14.0, 0.5); ap.box("lc_gold", -1.7, 12.6, -0.3, 3.4, 0.8, 0.7)
    for n, s in LR: side_box(body, "lc_gold", s, 5.4, -19.0, -3.4, 3.4, 1.1, 6.8)
    head.pivot = (0, -18.0, -0.2)
    head.box("lc_face", -1.5, -2.4, -1.5, 3.0, 3.0, 3.0)
    head.box("lc_face", -3.3, -9.6, -3.6, 6.6, 7.6, 6.6)
    head.box("lc_black", -3.6, -10.0, -1.8, 7.2, 5.4, 5.6)
    for s in (1, -1):
        side_box(head, "lc_black", s, 0.6, -7.2, -3.85, 2.2, 0.6, 0.4)
        side_box(head, "lc_eye", s, 0.8, -6.2, -3.9, 1.6, 0.8, 0.4)
        side_box(head, "lc_red", s, 3.4, -9.4, -0.6, 0.5, 10.0, 0.9)
    head.box("lc_black", -1.1, -3.6, -3.8, 2.2, 0.5, 0.4)
    beard = head.add(Part("jaw", (0, -2.4, -2.8), (0.08, 0, 0)))
    beard.box("lc_black", -1.6, 0, -0.8, 3.2, 5.0, 1.6); beard.box("lc_black", -0.9, 4.8, -0.6, 1.8, 4.2, 1.2)
    cr = head.add(Part("mane", (0, -9.8, 0)))                                                               # board crown with bead curtains
    cr.box("lc_black", -3.9, -3.2, -3.4, 7.8, 3.4, 7.0); cr.box("lc_gold", -4.1, -1.0, -3.7, 8.2, 1.0, 7.5)
    cr.box("lc_black", -4.6, -4.4, -7.4, 9.2, 1.2, 14.8); cr.box("lc_gold", -4.8, -4.6, -7.7, 9.6, 0.6, 15.4)
    for z in (-7.0, 6.6):
        for i in range(5):
            b = cr.add(Part(f"bead{'f' if z < 0 else 'b'}{i}", (-3.6 + i * 1.8, -3.2, z), (0, 0, 0)))
            for q in range(4): b.box("lc_wisp" if q % 2 else "lc_red", -0.35, q * 1.5, -0.35, 0.7, 0.9, 0.7)
            b.box("lc_gold", -0.12, 0, -0.12, 0.24, 6.0, 0.24)
    wheel = body.add(Part("shell", (0, -13.0, 5.6)))
    for i in range(10):
        r = wheel.add(Part(f"court{i}", (0, 0, 0), (0, 0, i * math.pi / 5)))
        r.box("lc_gold", -0.4, -9.0, -0.4, 0.8, 6.4, 0.8)
        r.box("lc_black", -2.0, -13.6, -0.8, 4.0, 5.0, 1.6)
        r.box("lc_gold", -2.3, -14.2, -1.0, 4.6, 0.9, 2.0)
        r.box("lc_red", -1.4, -12.8, -1.05, 2.8, 3.6, 0.5)
        o = r.add(Part(f"f2_door{i}", (0, 0, 0)))
        o.box("lc_eye" if i % 2 else "lc_wisp", -1.4, -12.8, -1.3, 2.8, 3.6, 0.5)
    for a, s in ((la, 1), (ra, -1)):
        a.box("lc_red", -2.3, -1.6, -2.3, 4.6, 7.0, 4.6, s < 0)
        a.box("lc_red", -2.9, 4.8, -3.4, 5.8, 8.2, 7.6, s < 0)                                              # sleeves like sails
        a.box("lc_white", -3.05, 12.0, -3.55, 6.1, 1.6, 7.9, s < 0); a.box("lc_gold", -3.0, 11.2, -3.5, 6.0, 0.7, 7.8, s < 0)
        a.box("lc_face", -1.3, 13.0, -1.5, 2.6, 3.2, 3.0, s < 0)
        for q in (-0.9, 0.0, 0.9): a.box("lc_face", q - 0.3, 15.8, -1.2, 0.6, 2.8, 0.7, s < 0)
    ra.rot, la.rot = (-0.7, 0, 0.22), (-0.95, 0, -0.12)
    h = ra.add(Part("hand_r", (0, 15.0, -0.8), (-0.1, 0, -0.2)))                                             # the brush, held like a spear, bristles first
    h.box("lc_black", -0.8, -10.0, -0.8, 1.6, 26.0, 1.6)
    h.box("lc_gold", -1.1, 14.4, -1.1, 2.2, 2.2, 2.2); h.box("lc_gold", -1.0, -10.8, -1.0, 2.0, 1.4, 2.0)
    for w, y, l in ((3.4, 16.4, 2.6), (4.4, 18.8, 3.0), (3.4, 21.6, 2.4), (2.0, 23.8, 2.2), (0.9, 25.8, 1.6)): h.box("lc_white" if y < 20 else "lc_ink", -w / 2, y, -w / 2, w, l, w)
    h.box("lc_eye", -0.6, 26.8, -0.6, 1.2, 1.0, 1.2)
    bk = la.add(Part("hand_l", (0, 16.0, -1.6), (1.0, 0, 0)))
    for s in (1, -1):
        g = bk.add(Part(f"page_{'l' if s > 0 else 'r'}", (0, 0, 0), (0, 0, s * -0.14)))
        side_box(g, "lc_black", s, 0, -0.4, -5.4, 6.2, 0.7, 8.8); side_box(g, "lc_paper", s, 0.2, -1.6, -5.0, 5.6, 1.3, 8.0)
        for q in range(4): side_box(g, "lc_eye" if (q, s) == (2, 1) else "lc_black", s, 1.0 + q * 1.2, -1.75, -4.4, 0.5, 0.25, 6.6)
    for i in range(5):
        a = i * 2 * math.pi / 5
        o = body.add(Part(f"orb{i + 1}", (15 * math.cos(a), -8 - (i % 3) * 4, 15 * math.sin(a)), (0, 0, 0.12 * i)))
        o.box("lc_paper", -1.7, -4.0, -0.2, 3.4, 8.0, 0.4); o.box("lc_black" if i % 2 else "lc_eye", -0.6, -2.8, -0.4, 1.2, 5.2, 0.8)
    return root


# ---------------------------------------------------------------- the Watching Stage

def starhusk():
    """A hero whose patron lost interest. The armour goes on performing: a hollow suit with night inside it, moved by the
    lines of the constellation that once chose it."""
    root, body, head, la, ra = W.biped(12, 13, 9.4, 5.6, 12, 3.0, "ws_night", "ws_night", "ws_plate", 0.05)
    body.box("ws_plate", -5.2, -13.6, -3.4, 10.4, 7.4, 6.8)
    body.box("ws_gold", -5.4, -6.4, -3.6, 10.8, 0.9, 7.2)
    body.box("ws_deep", -1.6, -11.8, -3.7, 3.2, 3.8, 0.6); star(body, "ws_star", 0, -9.9, -3.9, 1.5)                 # the hole where a heart was
    body.box("ws_plate", -4.9, -2.4, -3.0, 9.8, 2.4, 6.0)
    for i, x in enumerate((-3.2, 0, 3.2)):
        k = body.add(Part(f"kilt{i}", (x, -0.2, -2.9), (-0.12, 0, 0)))
        k.box("ws_plate" if i != 1 else "ws_cloth", -1.6, 0, -0.4, 3.2, 5.4 + (i == 1) * 3, 0.8); k.box("ws_gold", -1.7, 4.6 + (i == 1) * 3, -0.5, 3.4, 0.7, 1.0)
    cape = body.add(Part("cape", (0, -13.0, 3.4), (0.16, 0, 0)))
    cape.box("ws_cloth", -4.8, 0, -0.3, 9.6, 17.0, 0.6); cape.box("ws_gold", -4.9, 16.2, -0.4, 9.8, 0.8, 0.8)
    pts = [(-3.4, 3.0), (-0.6, 5.2), (2.6, 3.8), (1.2, 9.0), (3.2, 13.0), (-2.4, 12.0)]
    for x, y in pts: star(cape, "ws_star", x, y, 0.45, 0.8, 0.3)
    head.box("ws_plate", -2.9, -7.2, -3.2, 5.8, 7.2, 6.2)
    head.box("ws_deep", -2.2, -5.2, -3.5, 4.4, 3.6, 0.5)
    for s in (1, -1): side_box(head, "ws_star", s, 0.6, -4.4, -3.7, 1.0, 0.8, 0.4)
    head.box("ws_gold", -0.4, -7.6, -3.7, 0.8, 3.0, 0.8)
    cr = head.add(Part("mane", (0, -7.0, 0)))
    for i in range(5):
        a = (i - 2) * 0.5
        c = cr.add(Part(f"ray{i}", (math.sin(a) * 2.2, 0, 1.2), (-0.25, 0, a)))
        c.box("ws_gold", -0.45, -4.6 + abs(i - 2) * 0.8, -0.4, 0.9, 4.8 - abs(i - 2) * 0.8, 0.8)
        c.box("ws_star", -0.35, -5.4 + abs(i - 2) * 0.8, -0.35, 0.7, 0.9, 0.7)
    for a, s in ((la, 1), (ra, -1)):
        a.box("ws_plate", -2.6, -2.4, -2.6, 5.2, 3.6, 5.2, s < 0); a.box("ws_gold", -2.8, 0.8, -2.8, 5.6, 0.7, 5.6, s < 0)
        a.box("ws_plate", -1.9, 5.6, -1.9, 3.8, 4.4, 3.8, s < 0); a.box("ws_line", -1.6, 3.8, -1.6, 3.2, 0.5, 3.2, s < 0)
        a.box("ws_deep", -1.6, 10.0, -1.7, 3.2, 2.2, 3.4, s < 0)
        l = a.add(Part(f"line_{'l' if s > 0 else 'r'}", (0, 9.0, 0.4), (-0.06, 0, s * 0.1)))                              # the line that lifts the arm
        l.box("ws_line", -0.12, -22.0, -0.12, 0.24, 22.0, 0.24); star(l, "ws_star", 0, -22.4, 0, 1.0, 0.4)
    h = ra.add(Part("hand_r", (0, 11.0, -0.4), (1.3, 0, 0)))                                                               # greatsword
    h.box("ws_gold", -0.6, -1.4, -0.6, 1.2, 5.6, 1.2); h.box("ws_star", -0.9, 4.0, -0.9, 1.8, 1.6, 1.8)
    h.box("ws_gold", -0.8, -2.6, -3.6, 1.6, 1.4, 7.2)
    h.box("ws_plate", -0.5, -22.0, -1.7, 1.0, 19.6, 3.4); h.box("ws_plate", -0.4, -24.0, -0.9, 0.8, 2.2, 1.8)
    h.box("ws_line", -0.62, -19.6, -0.35, 1.24, 16.0, 0.7)
    for lg in root.children:
        if lg.name.startswith("leg_"): lg.box("ws_plate", -2.3, 5.2, -2.5, 4.6, 5.6, 4.6); lg.box("ws_gold", -1.5, 4.0, -2.9, 3.0, 2.2, 1.2)
    return root


def voidhound():
    """A piece of night sky that learned to hunt. You see the stars in its flank before you see the hound; the mane burns
    upwards like a comet's tail and the bite arrives a step ahead of the body."""
    root = Part("root")
    body = root.add(Part("body", (0, 11.6, 0)))
    body.box("ws_night", -3.8, -4.8, -7.4, 7.6, 8.0, 7.4)
    body.box("ws_deep", -2.9, -3.8, -0.4, 5.8, 5.8, 6.4)
    body.box("ws_night", -3.3, -4.4, 5.0, 6.6, 6.8, 4.6)
    for s in (1, -1):
        side_box(body, "ws_night", s, 3.0, -3.6, -6.8, 1.6, 6.0, 4.4)
        q = body.add(Part(f"flank_{'l' if s > 0 else 'r'}", (s * 4.0, 0, 0), (0, s * -math.pi / 2, 0)))
        for (x, y, r) in ((-5.4, -2.6, 0.8), (-2.8, 0.6, 0.55), (0.6, -1.6, 0.7), (3.4, -0.4, 0.5), (7.0, -2.4, 0.9)): star(q, "ws_star", x * s * 1.0, y, 0.0 if abs(x) > 4 else 0.7, r, 0.4)
    for i in range(8):                                                                      # comet mane along the spine
        m = body.add(Part(f"flare{i}", (0, -4.4, -6.6 + i * 1.9), (-0.7 - 0.05 * i, 0, 0.18 * (1 if i % 2 else -1))))
        ln = 5.4 - i * 0.45
        m.box("ws_mane", -0.8 + i * 0.05, -ln, -0.7, 1.6 - i * 0.1, ln, 1.6); m.box("ws_line", -0.4, -ln - 1.6, -0.3, 0.8, 1.8, 0.8)
    neck = body.add(Part("neck", (0, -2.8, -6.6), (0.5, 0, 0)))
    neck.box("ws_night", -2.4, -6.6, -2.4, 4.8, 7.6, 5.0)
    mane = neck.add(Part("mane", (0, -3.4, 1.8)))
    for i in range(7):
        a = (i - 3) * 0.42
        m = mane.add(Part(f"wisp{i}", (math.sin(a) * 2.2, -1.0, -math.cos(a) * 0.4), (-0.9, 0, a)))
        m.box("ws_mane", -0.8, -6.6 + abs(i - 3) * 0.6, -0.5, 1.6, 6.8 - abs(i - 3) * 0.6, 1.2); m.box("ws_line", -0.35, -8.2 + abs(i - 3) * 0.6, -0.3, 0.7, 1.8, 0.7)
    head = neck.add(Part("head", (0, -6.0, -0.8), (-0.5, 0, 0)))
    head.box("ws_night", -2.7, -3.0, -4.0, 5.4, 5.0, 5.0)
    head.box("ws_deep", -1.6, -1.0, -9.0, 3.2, 2.4, 5.4); head.box("ws_night", -1.2, -1.6, -8.4, 2.4, 0.9, 4.6)
    star(head, "ws_star", 0, -2.2, -4.2, 1.3)
    jaw = head.add(Part("jaw", (0, 1.5, -3.4), (0.22, 0, 0)))
    jaw.box("ws_deep", -1.4, 0, -5.2, 2.8, 1.1, 5.6)
    for i in range(4):
        for s in (1, -1):
            side_box(head, "ws_claw", s, 0.9, 1.2, -8.8 + i * 1.3, 0.5, 1.6 if i == 0 else 1.0, 0.6)
            side_box(jaw, "ws_claw", s, 0.7, -1.0, -4.8 + i * 1.3, 0.5, 1.2, 0.6)
    for n, s in LR:
        side_box(head, "ws_star", s, 1.4, -1.7, -4.4, 1.5, 0.7, 0.6)
        e = head.add(Part(f"ear_{n}", (s * 1.9, -2.6, -0.4), (-0.25, 0, s * 0.25)))
        e.box("ws_night", -0.9, -4.0, -0.5, 1.8, 4.2, 1.0); e.box("ws_mane", -0.4, -5.4, -0.3, 0.8, 1.6, 0.6)
    for name, s, z in (("fl", 1, -5.0), ("fr", -1, -5.0), ("bl", 1, 7.0), ("br", -1, 7.0)):
        fr = z < 0
        lg = root.add(Part(f"leg_{name}", (s * 3.1, 11.8, z)))
        lg.box("ws_night", -1.5, -2.4, -1.9, 3.0, 6.6, 3.8, s < 0)
        lo = lg.add(Part(f"leg_{name}_low", (0, 3.8, 0.4 if fr else 1.2), (-0.2 if fr else 0.45, 0, 0)))
        lo.box("ws_deep", -1.0, 0, -1.0, 2.0, 6.0, 2.0, s < 0); star(lo, "ws_star", 0, 1.6, -1.1, 0.7, 0.3)
        ft = lo.add(Part(f"leg_{name}_foot", (0, 5.6 if fr else 5.2, 0), (0.2 if fr else -0.45, 0, 0)))
        ft.box("ws_night", -1.4, 0, -2.4, 2.8, 1.5, 3.6, s < 0)
        for q in (-1.1, -0.2, 0.7): ft.box("ws_claw", q, 0.4, -3.4, 0.5, 0.9, 1.2, s < 0)
        ft.box("ws_mane", -0.6, -0.6, 1.0, 1.2, 1.2, 1.6, s < 0)
    p, pv, rt = body, (0, -3.0, 9.2), (0.35, 0, 0)
    for i in range(5):
        t = p.add(Part(f"tail{i + 1}", pv, rt)); w = 1.8 + (0.7 if i in (2, 3) else 0) - (i == 4) * 0.8
        t.box("ws_night" if i < 2 else "ws_mane", -w / 2, -w / 2, 0, w, w, 4.0)
        p, pv, rt = t, (0, 0, 3.8), (-0.16, 0, 0)
    star(p, "ws_star", 0, 0, 4.4, 1.5, 0.6)
    return root


def aurelith():
    """A constellation that fell and refused to go out. Marble skin cracked along the star lines, a crown of points, six
    wings that are only the drawing of wings: gold bones with light strung between them. In the second half the cracks
    open and a ring of twelve signs lights up behind."""
    root = Part("root")
    body = root.add(Part("body", (0, 5, 0)))
    body.box("ws_marble", -4.6, -15.6, -2.9, 9.2, 8.4, 5.8); body.box("ws_marble", -3.4, -7.6, -2.3, 6.8, 7.8, 4.6)
    body.box("ws_gold", -5.0, -16.2, -3.3, 10.0, 3.4, 6.6); body.box("ws_gold", -3.8, -1.8, -2.7, 7.6, 1.6, 5.4)
    body.box("ws_deep", -1.8, -12.0, -3.2, 3.6, 3.6, 0.6); star(body, "ws_star", 0, -10.2, -3.5, 2.6)
    for (x, y, w, h) in ((-3.8, -12.4, 0.4, 4.6), (-3.6, -8.2, 2.6, 0.4), (3.2, -11.0, 0.4, 3.4), (-1.4, -6.0, 0.4, 4.0), (1.4, -4.6, 1.8, 0.4)): body.box("ws_line", x, y, -3.05, w, h, 0.4)
    ck = body.add(Part("f2_cracks", (0, 0, 0)))
    for (x, y, w, h) in ((-4.4, -14.0, 0.7, 6.0), (-4.2, -8.8, 3.4, 0.7), (3.0, -13.4, 0.7, 7.0), (-1.2, -7.0, 0.7, 6.4), (0.6, -5.2, 3.0, 0.7), (-3.0, -3.6, 2.4, 0.7)): ck.box("ws_crack", x, y, -3.3, w, h, 0.7)
    sk = body.add(Part("shell", (0, -0.6, 0)))                                                                 # gown of night, hem of stars
    for i, r in enumerate((3.8, 4.8, 5.8, 6.6)): sk.box("ws_cloth" if i % 2 else "ws_night", -r, i * 4.0, -r * 0.8, 2 * r, 4.1, 1.6 * r); sk.box("ws_gold", -r - 0.2, i * 4.0 + 3.5, -r * 0.8 - 0.2, 2 * r + 0.4, 0.5, 1.6 * r + 0.4)
    for i in range(10):
        a = i * math.pi / 5
        h = sk.add(Part(f"hem{i}", (6.2 * math.cos(a), 15.6, 5.0 * math.sin(a)), (0.2 * math.sin(a), 0, -0.2 * math.cos(a))))
        h.box("ws_cloth", -1.6, 0, -0.8, 3.2, 2.6 + (i % 3) * 1.2, 1.6)
        if i % 2 == 0: h.box("ws_star", -0.5, 3.6 + (i % 3) * 1.2, -0.5, 1.0, 1.0, 1.0)
    neck = body.add(Part("neck", (0, -15.8, 0))); neck.box("ws_marble", -1.2, -2.8, -1.2, 2.4, 3.2, 2.4); neck.box("ws_gold", -1.6, -1.2, -1.6, 3.2, 0.7, 3.2)
    head = neck.add(Part("head", (0, -2.6, 0)))
    head.box("ws_marble", -2.9, -7.2, -3.1, 5.8, 7.0, 6.0)
    head.box("ws_gold", -3.1, -6.4, -3.4, 6.2, 2.6, 1.0)                                                          # a blindfold of gold with one star on it
    star(head, "ws_star", 0, -5.1, -3.6, 1.5); head.box("ws_marble", -0.4, -3.8, -3.6, 0.8, 1.4, 0.7); head.box("ws_line", -0.9, -1.9, -3.2, 1.8, 0.4, 0.4)
    for s in (1, -1): side_box(head, "ws_line", s, 1.5, -3.8, -3.2, 0.4, 3.0, 0.3)
    hair = head.add(Part("hair", (0, -6.0, 2.6), (0.18, 0, 0)))
    for i, x in enumerate((-2.4, 0, 2.4)): hair.box("ws_mane", x - 1.3, 0, -0.6, 2.6, 12.0 + (i == 1) * 4, 1.4)
    cr = head.add(Part("mane", (0, -7.0, 0)))
    cr.box("ws_gold", -3.3, -1.2, -3.5, 6.6, 1.4, 6.8)
    for i in range(7):
        a = (i - 3) * 0.42
        c = cr.add(Part(f"ray{i}", (math.sin(a) * 3.0, -0.8, -math.cos(a) * 1.6 + 0.6), (0.0, 0, a))); ln = 7.4 - abs(i - 3) * 1.2
        c.box("ws_gold", -0.5, -ln, -0.4, 1.0, ln, 0.8); c.box("ws_star", -0.7, -ln - 1.3, -0.6, 1.4, 1.4, 1.2)
    ring = body.add(Part("f2_ring", (0, -12.0, 5.4)))                                                              # twelve signs
    for i in range(12):
        r = ring.add(Part(f"f2_sign{i}", (0, 0, 0), (0, 0, i * math.pi / 6)))
        r.box("ws_line", -4.4, -17.3, -0.2, 8.8, 0.5, 0.4); star(r, "ws_star", 0, -17.0, -0.2, 1.7 if i % 3 == 0 else 1.1, 0.5); r.box("ws_line", -0.15, -15.4, -0.15, 0.3, 3.4, 0.3)
    halo = body.add(Part("halo", (0, -18.6, 4.0)))
    for i in range(12):
        r = halo.add(Part(f"halo{i}", (0, 0, 0), (0, 0, i * math.pi / 6)))
        r.box("ws_gold", -2.2, -8.4, -0.4, 4.4, 0.9, 0.8)
        if i % 2 == 0: r.box("ws_star", -0.35, -10.6, -0.3, 0.7, 2.2, 0.6)
    for n, s in LR:                                                                                                 # wings: bones and strung light
        for tag, y, up, out, ln in (("", -13.6, 0.6, 0.35, 24), ("2", -9.6, -0.1, 0.4, 19)):
            w = body.add(Part(f"wing_{n}{tag}", (s * 2.6, y, 3.0), (0, s * -out, s * -up)))
            side_box(w, "ws_gold", s, 0, -0.7, -0.6, ln, 1.4, 1.2); star(w, "ws_star", s * ln, 0, 0, 1.9, 0.6)
            for k in range(5):
                x = ln * (0.25 + 0.19 * k); fl = (9 + k * 3.4) if tag == "" else (7 + k * 2.3)
                f = w.add(Part(f"wing_{n}{tag}_f{k}", (s * x, 0.4, 0.2), (0, 0, s * (0.30 - 0.13 * k))))
                f.box("ws_plate", -0.9, 0, -0.25, 1.8, fl, 0.5); f.box("ws_line", -0.35, 0.4, -0.4, 0.7, fl - 0.6, 0.8); f.box("ws_star", -0.6, fl - 0.4, -0.5, 1.2, 1.2, 1.0)
        a = body.add(Part(f"arm_{n}", (s * 5.6, -14.4, -0.2), (-0.45 if s < 0 else -0.7, 0, s * -0.22)))
        a.box("ws_gold", -1.9, -1.7, -1.9, 3.8, 3.2, 3.8, s < 0); a.box("ws_marble", -1.2, 1.0, -1.2, 2.4, 6.0, 2.4, s < 0); a.box("ws_line", -1.35, 4.0, -1.35, 2.7, 0.4, 2.7, s < 0)
        a.box("ws_gold", -1.6, 6.8, -1.6, 3.2, 4.6, 3.2, s < 0); a.box("ws_marble", -1.1, 11.4, -1.2, 2.2, 2.4, 2.4, s < 0)
        for q in (-0.7, 0.0, 0.7): a.box("ws_marble", q - 0.25, 13.4, -1.0, 0.5, 2.4, 0.6, s < 0)
        if s > 0: star(a.add(Part("palm", (0, 16.8, -1.4), (0.7, 0, 0))), "ws_star", 0, 0, 0, 2.2, 1.0)
        else:
            h = a.add(Part("hand_r", (0, 12.8, -0.6), (1.2, 0, 0)))                                                   # the lance
            h.box("ws_gold", -0.6, -20.0, -0.6, 1.2, 32.0, 1.2); h.box("ws_line", -0.75, -14.0, -0.3, 1.5, 9.0, 0.6)
            h.box("ws_plate", -1.6, -28.0, -0.4, 3.2, 7.0, 0.8); h.box("ws_plate", -0.8, -32.0, -0.35, 1.6, 4.2, 0.7); h.box("ws_star", -0.4, -34.0, -0.3, 0.8, 2.4, 0.6)
            star(h, "ws_star", 0, -20.4, 0, 3.6, 0.9); h.box("ws_gold", -1.0, 11.6, -1.0, 2.0, 2.2, 2.0)
    for i in range(4):
        a = i * math.pi / 2
        star(body.add(Part(f"orb{i + 1}", (14 * math.cos(a), -4 - (i % 2) * 7, 14 * math.sin(a)))), "ws_star", 0, 0, 0, 1.7, 1.2)
    return root


MOBS = [
    ("strapling", strapling, (64, 64), False, 8, 6),
    ("cablegnaw", cablegnaw, (128, 64), False, 9, 8),
    ("halvorn", halvorn, (128, 128), False, 5.5, 0),
    ("slagling", slagling, (64, 64), False, 13, 18),
    ("spoilheap", spoilheap, (128, 128), False, 7, 6),
    ("brondt", brondt, (128, 128), False, 5, 0),
    ("namebearer", namebearer, (128, 64), False, 8, 6),
    ("cudgelkin", cudgelkin, (128, 64), False, 8, 8),
    ("haesol", haesol, (128, 128), False, 5, 0),
    ("starhusk", starhusk, (128, 64), False, 6.5, 0),
    ("voidhound", voidhound, (128, 64), False, 8, 10),
    ("aurelith", aurelith, (128, 128), False, 4.5, -4),
]
