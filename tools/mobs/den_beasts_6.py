"""The Tallyback, which the System sends to a Monarch who skipped the Daily Rite (DESIGN-DOCUMENT §24c, the Reckoning Ground).

A centipede as long as a cart: sand-worn plates with a count scratched into every one, pincers, whip feelers and two dozen
jointed legs. Full detail like den_beasts_5.py. Not run on its own: tools/mobs/wave.py imports this last and appends MOBS.
WaveModel moves seg1.. as a chain, step_l/step_r as a travelling wave of legs, and opens mand_l/mand_r.
"""
from __future__ import annotations

import wave as W
from den_beasts import side_box
from mobmodel import Part

W.MATS.update({
    "tb_plate": ((116, 88, 66), (166, 132, 98), (68, 48, 38), "bands", False),
    "tb_plate_dark": ((76, 56, 46), (112, 86, 68), (44, 30, 28), "bands", False),
    "tb_edge": ((188, 160, 118), (226, 204, 162), (132, 104, 74), "smooth", False),
    "tb_belly": ((150, 118, 98), (190, 158, 132), (98, 70, 60), "bands", False),
    "tb_leg": ((156, 104, 58), (206, 150, 92), (98, 60, 36), "smooth", False),
    "tb_leg_tip": ((52, 38, 34), (88, 68, 58), (28, 20, 20), "smooth", False),
    "tb_fang": ((60, 36, 36), (122, 78, 66), (30, 16, 18), "smooth", False),
    "tb_maw": ((120, 40, 44), (168, 74, 70), (62, 16, 24), "slime", False),
    "tb_tooth": ((226, 212, 180), (250, 242, 220), (168, 148, 112), "smooth", False),
    "tb_eye": ((110, 226, 255), (236, 252, 255), (40, 150, 220), "eye", True),
    "tb_tally": ((92, 214, 255), (224, 250, 255), (34, 140, 210), "flame", True),
})


def leg(p, i, s, x, y, z, k, back):
    """Hip knob, a thigh that lifts out, a shin that comes down past the belly and a black claw."""
    n = "l" if s > 0 else "r"
    a = p.add(Part(f"step_{n}{i}", (s * x, y, z), (0, s * -back, s * -0.42)))
    side_box(a, "tb_plate_dark", s, -0.8, -0.9 * k, -0.9 * k, 1.8, 1.8 * k, 1.8 * k)
    side_box(a, "tb_leg", s, 0.6, -0.6 * k, -0.6 * k, 5.2 * k, 1.2 * k, 1.2 * k)
    side_box(a, "tb_leg", s, 2.0 * k, -0.85 * k, -0.45 * k, 2.4 * k, 0.6 * k, 0.9 * k)
    b = a.add(Part(f"shin_{n}{i}", (s * (5.6 * k), 0, 0), (0, 0, s * 1.28)))
    side_box(b, "tb_leg", s, -0.3, -0.5 * k, -0.5 * k, 4.4 * k, 1.0 * k, 1.0 * k)
    side_box(b, "tb_edge", s, 0.4, -0.75 * k, -0.35 * k, 1.0, 0.5 * k, 0.7 * k)
    c = b.add(Part(f"claw_{n}{i}", (s * (3.9 * k), 0, 0), (0, 0, s * 0.42)))
    side_box(c, "tb_leg_tip", s, -0.2, -0.35 * k, -0.35 * k, 3.4 * k, 0.7 * k, 0.7 * k)


def plate(p, w, ln, z, tally, spikes=True):
    """One ring of armour from z to z + ln: belly, two lapping side plates, the back plate with its lip, ridge and count."""
    p.box("tb_belly", -w * 0.36, -0.6, z + 0.2, w * 0.72, 2.6, ln - 0.2)
    p.box("tb_plate_dark", -w * 0.5, -3.0, z + 0.3, w, 3.4, ln - 0.5)
    p.box("tb_plate", -w * 0.42, -4.4, z, w * 0.84, 2.0, ln + 0.5)
    p.box("tb_plate", -w * 0.28, -5.1, z + 0.4, w * 0.56, 1.0, ln - 0.3)
    p.box("tb_edge", -w * 0.44, -4.6, z + ln - 0.3, w * 0.88, 1.5, 0.9)                                    # the lip over the next ring
    for s in (1, -1):
        q = p.add(Part(f"skirt_{'l' if s > 0 else 'r'}{tally}", (s * w * 0.43, -3.6, z + ln * 0.5), (0, 0, s * 0.5)))
        side_box(q, "tb_plate", s, -0.3, -0.5, -ln * 0.46, w * 0.2, 1.1, ln * 0.96)
        side_box(q, "tb_edge", s, w * 0.17, -0.35, -ln * 0.36, 0.8, 0.8, ln * 0.8)
        if spikes: side_box(q, "tb_edge", s, w * 0.2, -0.3, ln * 0.18, 1.7, 0.6, 0.9)
    if spikes:
        k = p.add(Part(f"ridge{tally}", (0, -5.0, z + ln * 0.62), (-0.7, 0, 0)))
        k.box("tb_plate_dark", -0.7, -1.6, -0.6, 1.4, 1.9, 1.3).box("tb_edge", -0.4, -2.7, -0.35, 0.8, 1.3, 0.8)
    n = tally % 5 + 1                                                                                      # one to four strokes, and the fifth across them
    for i in range(min(n, 4)): p.box("tb_tally", w * 0.05 + i * 0.95 - w * 0.36, -5.25, z + 1.0, 0.42, 0.3, ln - 2.0)
    if n == 5: p.box("tb_tally", -w * 0.38, -5.35, z + ln * 0.44, 4.6, 0.3, 0.5)


def tallyback():
    root = Part("root")
    body = root.add(Part("body", (0, 18.4, -8), (0, 0, 0)))
    plate(body, 11.0, 6.4, -3.4, 0)
    for s in (1, -1): leg(body, 0, s, 4.6, -0.8, -0.4, 1.1, 0.35)
    # ---- the front third is carried upright
    prev, piv, rot = body, (0, -1.0, -2.8), (-0.62, 0, 0)
    for i, w in enumerate((10.4, 9.8)):
        n = prev.add(Part("neck" if i == 0 else "neck2", piv, rot))
        n.box("tb_belly", -w * 0.36, 0.4, -5.4, w * 0.72, 2.4, 5.8)
        n.box("tb_plate_dark", -w * 0.5, -2.4, -5.2, w, 3.2, 5.6)
        n.box("tb_plate", -w * 0.42, -3.8, -5.6, w * 0.84, 1.9, 6.0)
        n.box("tb_edge", -w * 0.44, -4.0, -0.6, w * 0.88, 1.4, 0.9)
        n.box("tb_plate", -w * 0.26, -4.5, -5.0, w * 0.52, 0.9, 4.6)
        for q in range(i + 2): n.box("tb_tally", -w * 0.2 + q * 1.1, -4.7, -4.2, 0.42, 0.3, 3.0)
        for s in (1, -1):
            side_box(n, "tb_plate", s, w * 0.4, -2.9, -4.8, 1.6, 1.0, 4.6)
            side_box(n, "tb_edge", s, w * 0.4 + 1.3, -2.7, -3.6, 1.1, 0.7, 1.0)
            t = n.add(Part(f"grab_{'l' if s > 0 else 'r'}{i}", (s * w * 0.42, 1.0, -2.6), (0.5, s * -0.5, s * 0.55)))    # short forelegs, held ready
            side_box(t, "tb_leg", s, -0.3, -0.55, -0.55, 4.2, 1.1, 1.1)
            u = t.add(Part(f"grab_{'l' if s > 0 else 'r'}{i}b", (s * 3.8, 0, 0), (0, s * 1.15, 0)))
            side_box(u, "tb_leg", s, -0.3, -0.42, -0.42, 3.4, 0.84, 0.84); side_box(u, "tb_leg_tip", s, 2.9, -0.3, -0.3, 2.2, 0.6, 0.6)
        prev, piv, rot = n, (0, -0.2, -5.0), (-0.34, 0, 0)
    # ---- the head hangs level from it
    h = prev.add(Part("head", (0, -0.4, -5.2), (1.0, 0, 0)))
    h.box("tb_plate_dark", -4.6, -2.8, -5.4, 9.2, 4.4, 6.4)
    h.box("tb_plate", -5.0, -4.0, -5.8, 10.0, 2.0, 7.0)
    h.box("tb_plate", -3.6, -4.9, -4.8, 7.2, 1.1, 5.4)
    h.box("tb_edge", -5.2, -3.6, -6.3, 10.4, 1.1, 0.9)                                                     # brow
    h.box("tb_plate_dark", -3.0, -2.6, -7.0, 6.0, 3.0, 2.0)
    h.box("tb_edge", -0.6, -5.6, -4.6, 1.2, 1.0, 4.6)
    h.box("tb_tally", -2.6, -5.1, -3.8, 0.45, 0.3, 3.2).box("tb_tally", 2.15, -5.1, -3.8, 0.45, 0.3, 3.2)
    for s in (1, -1):
        for x, y, z, k in ((2.4, -2.6, -6.6, 1.5), (3.9, -2.3, -5.9, 1.2), (3.0, -1.1, -6.2, 0.9), (4.5, -1.2, -4.9, 0.8)):
            side_box(h, "tb_leg_tip", s, x - 0.25, y - 0.25, z + 0.15, k + 0.5, k + 0.5, 0.8)
            side_box(h, "tb_eye", s, x, y, z - 0.1, k, k, 0.7)
        side_box(h, "tb_edge", s, 4.6, -3.2, -2.4, 1.9, 0.9, 1.4)                                         # cheek spur
        n = "l" if s > 0 else "r"
        a = h.add(Part(f"ear_{n}", (s * 2.2, -4.2, -5.6), (-0.5, s * -0.42, 0)))                           # feelers
        a.box("tb_leg", -0.5, -0.5, -5.4, 1.0, 1.0, 5.8)
        b = a.add(Part(f"feel_{n}1", (0, 0, -5.2), (0.42, s * -0.22, 0))); b.box("tb_leg", -0.38, -0.38, -5.6, 0.76, 0.76, 5.9)
        c = b.add(Part(f"feel_{n}2", (0, 0, -5.4), (0.42, s * -0.25, 0))); c.box("tb_leg_tip", -0.27, -0.27, -6.0, 0.54, 0.54, 6.2)
        m = h.add(Part(f"mand_{n}", (s * 3.3, 0.4, -5.4), (0.1, s * -0.35, 0)))                             # pincers: out, forward, back in
        side_box(m, "tb_plate_dark", s, -1.0, -1.1, -2.2, 2.4, 2.2, 3.2)
        side_box(m, "tb_fang", s, -0.2, -0.8, -5.2, 1.5, 1.6, 3.4)
        d = m.add(Part(f"mand_{n}b", (s * 0.6, 0, -4.9), (0, s * 0.72, 0)))
        side_box(d, "tb_fang", s, -0.6, -0.62, -3.6, 1.2, 1.24, 4.0)
        e = d.add(Part(f"mand_{n}c", (0, 0, -3.3), (0, s * 0.6, 0)))
        side_box(e, "tb_fang", s, -0.42, -0.42, -2.8, 0.84, 0.84, 3.0); side_box(e, "tb_edge", s, -0.24, -0.24, -4.0, 0.48, 0.48, 1.4)
        for q in range(2): side_box(m, "tb_tooth", -s, 0.1, -0.35, -4.6 + q * 1.5, 0.9, 0.6, 0.6)
    j = h.add(Part("jaw", (0, 1.4, -3.4), (0.14, 0, 0)))
    j.box("tb_plate_dark", -2.8, -0.3, -3.6, 5.6, 1.3, 4.4).box("tb_maw", -2.2, -0.7, -3.4, 4.4, 0.6, 3.6)
    for x in (-2.3, -1.0, 0.4, 1.7): j.box("tb_tooth", x, -1.4, -3.7, 0.6, 1.3, 0.6)
    # ---- the long rest of it, ring by ring
    prev, z = body, 3.2
    for i in range(1, 9):
        w = 11.2 if i < 4 else 11.2 - (i - 3) * 1.05
        ln = 6.0 if i < 5 else 5.4
        p = prev.add(Part(f"seg{i}", (0, 0.0 if i < 5 else 0.18, z), (0, 0, 0)))
        plate(p, w, ln, 0, i, i % 2 == 0)
        for s in (1, -1): leg(p, i, s, w * 0.42, -0.8, ln * 0.5, 1.12 - max(0, i - 4) * 0.07, -0.05 - i * 0.045)
        prev, z = p, ln - 0.1
    for s in (1, -1):                                                                                            # two trailing hooks
        q = prev.add(Part(f"hook_{'l' if s > 0 else 'r'}", (s * 1.6, -1.6, 5.0), (0.25, s * 0.3, 0)))
        q.box("tb_leg", -0.7, -0.7, 0, 1.4, 1.4, 5.0)
        r = q.add(Part(f"hook_{'l' if s > 0 else 'r'}b", (0, 0, 4.7), (0.45, s * -0.2, 0)))
        r.box("tb_leg", -0.5, -0.5, 0, 1.0, 1.0, 4.4).box("tb_leg_tip", -0.35, -0.35, 4.2, 0.7, 0.7, 2.6)
    return root


MOBS = [("tallyback", tallyback, (256, 128), False, 7.6, 2)]
