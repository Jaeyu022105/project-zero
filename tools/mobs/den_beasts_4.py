"""The monsters of the fourth den gates (DESIGN-DOCUMENT §9g): the Hoarfrost Hold's Hoarkin Bowhand, Hoarkin Blade, Snowmaw
and Hravane; the Vacant Throne's Oath Hollow, Pennant Hollow and Caldrith.

Not run on its own: tools/mobs/wave.py imports this after den_beasts_3 and appends MOBS. Part names are the ones
WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
import anatomy as A
from anatomy import kid, lock, sb
from den_beasts import hull, side_box
from den_beasts_2 import LR, arm_of, blob, drum, leg_of
from mobmodel import Part
from myth_beasts import ring

W.MATS.update({
    # Hoarfrost Hold: people grown out of a frozen birch wood
    "hh_bark": ((186, 196, 206), (228, 236, 242), (104, 116, 132), "bark", False),
    "hh_dark": ((66, 76, 94), (104, 118, 138), (38, 44, 60), "bark", False),
    "hh_leaf": ((92, 132, 146), (150, 190, 200), (54, 84, 100), "feather", False),
    "hh_cloak": ((52, 74, 108), (92, 120, 158), (28, 42, 68), "feather", False),
    "hh_down": ((224, 234, 242), (252, 254, 255), (168, 188, 206), "fur", False),
    "hh_wrap": ((122, 96, 82), (166, 138, 120), (78, 58, 52), "bands", False),
    "hh_ice": ((156, 212, 240), (232, 250, 255), (92, 156, 206), "smooth", False),
    "hh_horn": ((150, 134, 124), (204, 190, 178), (96, 82, 78), "horn", False),
    "hh_glow": ((150, 232, 255), (244, 254, 255), (72, 170, 236), "flame", True),
    "hh_red": ((196, 58, 74), (238, 116, 122), (128, 28, 48), "smooth", False),
    "hh_silver": ((174, 188, 204), (236, 244, 250), (108, 122, 144), "metal", False),
    "hh_maw": ((116, 58, 76), (160, 92, 108), (70, 30, 46), "smooth", False),
    "hh_claw": ((60, 74, 100), (120, 142, 172), (34, 42, 62), "bone", False),
    # Vacant Throne: armour that kept its oath after the knight inside was gone
    "vt_steel": ((112, 116, 128), (172, 178, 192), (64, 66, 78), "metal", False),
    "vt_dark": ((46, 44, 54), (80, 78, 92), (26, 24, 32), "metal", False),
    "vt_mail": ((74, 74, 84), (112, 112, 124), (42, 42, 50), "chain", False),
    "vt_wine": ((104, 26, 38), (150, 52, 62), (62, 12, 24), "cloth", False),
    "vt_lacquer": ((108, 20, 32), (168, 52, 58), (60, 8, 18), "metal", False),
    "vt_brass": ((184, 146, 82), (236, 204, 136), (116, 86, 44), "metal", False),
    "vt_bone": ((206, 198, 184), (238, 232, 220), (150, 140, 128), "bone", False),
    "vt_blade": ((178, 184, 198), (238, 242, 250), (112, 118, 134), "metal", False),
    "vt_ember": ((255, 112, 62), (255, 224, 170), (206, 40, 34), "flame", True),
    "vt_pale": ((190, 214, 236), (240, 248, 255), (118, 150, 190), "flame", True),
    "vt_wood": ((78, 56, 50), (116, 88, 76), (46, 32, 32), "grain", False),
})


def antler_bit(p, s, ln, w, ice=True):
    """A tapering length of antler, ridged, with ice at the point."""
    p.box("hh_horn", -w / 2, -ln * 0.5, -w / 2, w, ln * 0.5 + 0.3, w, s < 0)
    p.box("hh_horn", -w * 0.38, -ln, -w * 0.38, w * 0.76, ln * 0.55, w * 0.76, s < 0)
    p.box(W.dk("hh_horn"), -w * 0.56, -ln * 0.3, -w * 0.3, w * 1.12, ln * 0.22, w * 0.6, s < 0)
    if ice:
        p.box("hh_ice", -w * 0.3, -ln - w * 0.9, -w * 0.3, w * 0.6, w * 1.2, w * 0.6, s < 0)


def tine(p, name, mat, s, x, y, z, rx, rz, ln, w):
    """One point of an antler, leaning away from the middle of the head."""
    t = p.add(Part(name, (s * x, y, z), (rx, 0, s * rz)))
    antler_bit(t, s, ln, w, False)
    return t


def icicle_ear(head, mat, tip, s, x, y, ln):
    """A long ear that ends in ice; it points out and a little back."""
    e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * x, y, 0.2), (0, s * -0.45, s * -0.3)))
    for i, (x0, l, h) in enumerate(((0, 0.34, 2.0), (0.3, 0.32, 1.6), (0.55, 0.26, 1.1))):
        side_box(e, mat, s, ln * x0, -h * 0.52, -0.4 + 0.05 * i, ln * l, h, 0.8 - 0.1 * i)
    side_box(e, "hh_maw", s, ln * 0.08, -0.4, -0.52, ln * 0.45, 0.8, 0.3)
    side_box(e, tip, s, ln * 0.74, -0.42, -0.25, ln * 0.2, 0.8, 0.5)
    side_box(e, tip, s, ln * 0.9, -0.25, -0.18, ln * 0.18, 0.45, 0.36)
    for i in range(2):                                                        # icicles hanging from the lobe
        A.shard(e, tip, (s * ln * (0.25 + 0.25 * i), 0.7 - 0.2 * i, 0), (math.pi, 0, 0), 0.45, 1.3 - 0.4 * i)
    return e


def leaf_row(p, mat, s, w, y, z, n, l, tip=None, rx=0.1, alt=None):
    """One row of stiff overlapping leaves across a width w, starting at x = -w / 2."""
    for i in range(n):
        x = -w / 2 + (i + 0.5) * w / n
        lock(p, alt if alt and i % 2 else mat, (x, y + 0.15 * (i % 2), z - 0.08 * (i % 2)), (rx, 0, -0.05 * (i - (n - 1) / 2)), w / n * 1.15, l, 0.45, tip)


# ---------------------------------------------------------------- the Hoarfrost Hold

def hoarkin_head(body, y, k=1.0):
    """Bark for skin: long narrow face, high cheekbones, lit eyes under a heavy brow, a crown of frost."""
    bk, dk = "hh_bark", "hh_dark"
    head = body.add(Part("head", (0, y, -0.2)))
    drum(head, dk, 1.05, -1.8, 2.2)
    head.box(bk, -2.3, -7.0, -2.4, 4.6, 3.2, 4.6)
    head.box(bk, -2.1, -4.2, -2.5, 4.2, 1.7, 4.0)
    head.box(bk, -1.6, -2.8, -2.6, 3.2, 1.0, 2.8)
    head.box(bk, -0.9, -2.0, -2.8, 1.8, 0.9, 1.5)
    q = kid(head, (0, -5.1, -2.5), (-0.2, 0, 0))
    q.box(bk, -0.34, 0, -0.5, 0.68, 1.9, 0.9)
    head.box(dk, -0.8, -2.5, -2.75, 1.6, 0.25, 0.4)
    for s in (1, -1):
        A.eye(head, s, (1.2, -4.7, -2.55), 1.3, 0.7, ("socket", "hh_glow"), yaw=0.18, tilt=0.35, brow=dk, deep=0.5)
        kid(head, (s * 1.6, -3.5, -2.5), (0.2, s * -0.3, s * 0.35)).box(bk, -0.9, -0.35, -0.5, 1.8, 0.8, 0.9)
        for i in range(3):                                                    # grain of the bark, frost paint on the cheek
            kid(head, (s * (0.7 + i * 0.6), -6.7 + i * 0.15, -2.55), (0, 0, s * 0.08)).box(dk, -0.12, 0, -0.1, 0.24, 1.1 - 0.2 * i, 0.3)
        kid(head, (s * 1.5, -3.0, -2.75), (0, 0, s * 0.5)).box("hh_ice", -0.7, -0.12, -0.1, 1.4, 0.24, 0.3)
        A.bark(kid(head, (s * 2.2, 0, 0)), dk, 0.6, 2.6, 2.6, 2, y=-5.4, seed=int(4 + s))
        for i in range(3):
            lock(head, "hh_down", (s * 2.3, -6.9, -1.4 + i * 1.3), (0.10, 0, s * -0.12), 0.9, 3.4 + i * 1.2, 0.8, "hh_ice")
    for i in range(7):
        x = (i - 3) * 0.68
        lock(head, "hh_down", (x, -7.1 + abs(x) * 0.08, -2.0), (-0.95, 0, x * 0.2), 1.0, 2.6 + (i * 3 % 4) * 0.4, 0.7, up=True)
        lock(head, "hh_down", (x, -7.0, 2.0), (0.14, 0, -x * 0.05), 1.0, 5.2 + (i % 3) * 0.9, 0.8, "hh_ice")
    head.box("hh_down", -2.3, -7.7, -2.0, 4.6, 1.2, 4.4)
    return head


def bark_limb(p, s, w, l, y=0.4, seed=3):
    """Frost and ridges of bark over a bare limb."""
    A.bark(p, "hh_dark" if seed % 2 else "hh_bark", w, l, w, 6, y=y, seed=seed)


def hoarkin_archer():
    """A hunter of the Hoarkin. Bark for skin, frost needles for hair, a cloak of stiff blue leaves; the bow is a shed
    antler strung with something that hums in the cold."""
    bk, dk, lf, ck, dn, wr, ice, hn, gl, sil = "hh_bark", "hh_dark", "hh_leaf", "hh_cloak", "hh_down", "hh_wrap", "hh_ice", "hh_horn", "hh_glow", "hh_silver"
    root, body, head0, e = W.person(14, 12, 6.6, 3.6, 12, 1.9, bk, wr, lean=0.08)
    body.children.remove(head0)
    A.bark(body, dk, 5.8, 5.0, 3.2, 7, y=-6.0, seed=2)
    for r in range(3):                                                        # jerkin of leaves, laid like shingles
        leaf_row(body, lf, 1, 6.6 - 0.3 * r, -11.9 + r * 2.0, -2.0, 5, 3.0, None, -0.08, ck)
        leaf_row(kid(body, (0, 0, 0), (0, math.pi, 0)), lf, 1, 6.6 - 0.3 * r, -11.9 + r * 2.0, -2.0, 5, 3.0, None, -0.08, ck)
        for s in (1, -1):
            leaf_row(kid(body, (s * 3.2, 0, 0), (0, s * math.pi / 2 * -1, 0)), lf, 1, 3.6, -11.6 + r * 2.0, -0.2, 3, 3.0, None, -0.05, ck)
    A.belt(body, wr, sil, 6.6, 4.2, -5.0, 1.2)
    for i in range(5):                                                        # strap of silver plates across the chest
        kid(body, (-2.7 + i * 1.35, -11.4 + i * 1.4, -2.75), (0, 0, 0.8)).box(sil if i % 2 else wr, -0.95, -0.55, -0.2, 1.9, 1.1, 0.5)
    for i, x in enumerate((-2.2, 2.4)):
        q = kid(body, (x, -4.2, -2.3), (-0.05, 0, 0.1 * (-1) ** i))
        q.box(wr, -0.8, 0, -0.6, 1.6, 2.0, 1.1)
        q.box(dn, -0.9, -0.3, -0.7, 1.8, 0.7, 1.3)
    A.ruff(body, dn, 2.4, 0.0, 11, 2.6, -2.6, 2.6, lean=-1.2, w=1.4, t=0.8, y=-12.0)
    head = hoarkin_head(body, -12.0)
    m = head.add(Part("mane", (0, -6.8, 1.4), (-0.5, 0, 0)))
    for i in range(5):
        x = (i - 2) * 1.05
        t = m.add(Part(f"needle{i}", (x, 0.2, 0), (-0.55 - 0.1 * (i % 2), 0, x * 0.2)))
        ln = 5.6 - abs(i - 2) * 0.7
        for k in range(3):
            lock(t, dn if k == 1 else ice, ((k - 1) * 0.4, 0, (k - 1) * 0.3), (0.10 * (k - 1), 0, 0.10 * (k - 1)), 0.8, ln * (1.2 if k == 1 else 0.8), 0.6, ice, up=True)
    for n, s in LR:
        icicle_ear(head, bk, ice, s, 2.2, -4.2, 5.4)
        c = body.add(Part(f"coat_{n}", (s * 1.8, -11.6, 2.4), (0.16, 0, s * -0.08)))
        c.box(ck, -1.7, 0, -0.1, 3.4, 11.4, 0.4)
        for r in range(6):                                                    # cloak of stiff blue leaves in rows
            leaf_row(kid(c, (0, 0, 0), (0, math.pi, 0)), ck if r % 2 else lf, s, 3.9 - r * 0.08, r * 2.1 - 0.4, -0.6 - r * 0.05, 3, 3.6, ice if r == 5 else None, -0.09, W.dk(ck) if r % 2 else ck)
        for i in range(3):
            lock(c, dn, ((i - 1) * 1.2, -0.9, 0.5), (0.5, 0, 0), 1.5, 2.2, 0.9)
        k = body.add(Part(f"kilt_{n}", (s * 1.9, -4.0, -0.2), (-0.05, 0, s * -0.08)))
        for r in range(2):
            leaf_row(k, lf if r == 0 else ck, s, 3.6, r * 2.2 - 0.2, -2.0, 3, 4.0, ice if r else None, -0.08, W.dk(lf))
            leaf_row(kid(k, (0, 0, 0), (0, math.pi, 0)), lf if r == 0 else ck, s, 3.6, r * 2.2 - 0.2, -2.0, 3, 4.0, None, -0.08, W.dk(lf))
            leaf_row(kid(k, (s * 1.7, 0, 0), (0, -s * math.pi / 2, 0)), lf if r == 0 else ck, s, 3.8, r * 2.2 - 0.2, -0.1, 3, 4.0, None, -0.08, W.dk(lf))
    q = body.add(Part("quiver", (-1.6, -9.6, 3.6), (0.1, 0, 0.42)))
    drum(q, wr, 1.4, -1.6, 9.0)
    for y in (-1.8, 2.4, 6.6):
        drum(q, sil if y != 2.4 else dk, 1.6, y, 0.7)
    drum(q, dn, 1.7, -2.4, 0.9)
    for i, (x, z) in enumerate(((-0.7, -0.4), (0.4, 0.5), (0.8, -0.5), (-0.2, -0.9), (-0.5, 0.8))):
        y = -5.6 + (i * 3 % 4) * 0.5
        q.box(dk, x - 0.16, y, z - 0.16, 0.32, 5.0, 0.32)
        for r in (0, 1):                                                      # fletching: two crossed vanes
            kid(q, (x, y + 0.2, z), (0, r * math.pi / 2 + 0.4, 0)).box("hh_red" if i % 2 == 0 else dn, -0.5, 0, -0.07, 1.0, 1.7, 0.14)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        bark_limb(a, s, 1.9, 3.8, 1.2, 3)
        for r in range(2):
            leaf_row(kid(a, (s * 0.2, 0, 0), (0, -s * math.pi / 2, 0)), lf if r else ck, s, 3.0, -1.7 + r * 1.4, -1.1 + 0.2 * r, 3, 2.8, ice if r else None, -0.25)
            leaf_row(a, lf if r else ck, s, 2.4, -1.5 + r * 1.4, -1.2, 2, 2.6, None, -0.14)
        for i in range(4):
            kid(f, (0, 0.8 + i * 0.95, 0), (0.06, 0, 0.16 * (-1) ** i)).box(wr if i % 2 else dk, -1.05, -0.45, -1.05, 2.1, 0.9, 2.1)
        A.hand(w, s, 1.9, bk, "hh_claw", fingers=4, fl=2.2, palm=1.5, curl=0.7 if s > 0 else 0.35, claw=0.8, y=-0.4)
        lg, sh = leg_of(root, side), e[f"shin_{side}"]
        for p, n0 in ((lg, 4), (sh, 5)):
            for i in range(n0):
                kid(p, (0, 0.6 + i * 1.25, 0), (0.05, 0, 0.14 * (-1) ** i)).box(wr if i % 2 else W.dk(wr), -1.35, -0.5, -1.4, 2.7, 1.0, 2.8)
        sh.box(bk, -0.9, -0.8, -1.8, 1.8, 2.0, 0.9, s < 0)
        A.boot(e[f"leg_{side}"], s, 2.5, 3.8, dk, dn, h=2.6)
        for i in range(4):
            lock(e[f"leg_{side}"], dn, (math.sin(i * 1.57) * 1.3, -2.8, math.cos(i * 1.57) * 1.3), (math.cos(i * 1.57) * 0.3, 0, -math.sin(i * 1.57) * 0.3), 1.2, 1.5, 0.7)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-0.5, 0, -0.1), (-0.25, 0, 0.08)
    b = e["arm_l"].add(Part("hand_l", (0, 1.0, -0.4), (0.5, 0, 0)))                 # the bow: upright when the arm points ahead
    for i in range(4):
        kid(b, (0, -1.3 + i * 0.75, 0), (0, 0, 0.15 * (-1) ** i)).box(wr if i % 2 else dk, -0.6, -0.4, -0.7, 1.2, 0.8, 1.4)
    for d in (1, -1):
        prev, pv = b, (0, d * 1.2, -0.2)
        for i, (ln, a) in enumerate(((4.4, 0.30), (4.0, 0.32), (3.0, -0.55))):
            seg = prev.add(Part(f"limb_{'a' if d > 0 else 'b'}{i}", pv, (d * a, 0, 0)))
            w = 1.25 - i * 0.24
            for k in range(2):
                ww = w - 0.1 * k
                seg.box(hn, -ww / 2, d * ln * 0.5 * k if d > 0 else -ln * 0.5 * (k + 1), -ww / 2, ww, ln * 0.5 + 0.1, ww * 1.1)
            seg.box(W.dk(hn), -w * 0.58, d * ln * 0.4 - 0.5, -w * 0.3, w * 1.16, 1.0, w * 0.6)
            if i < 2:                                                         # side tines and frost
                q = kid(seg, (0, d * ln * 0.7, -w * 0.4), (d * 0.9, 0, 0.3 * (-1) ** i))
                q.box(hn, -0.3, 0 if d > 0 else -1.6, -0.3, 0.6, 1.6, 0.6)
                q.box(ice, -0.2, 1.5 if d > 0 else -2.4, -0.2, 0.4, 0.9, 0.4)
            else:
                seg.box(sil, -0.5, d * (ln - 0.4) - 0.3, -0.5, 1.0, 0.6, 1.0)
            prev, pv = seg, (0, d * (ln - 0.2), 0)
    b.box(gl, -0.1, -9.6, 3.0, 0.2, 19.2, 0.2)
    b.box(dn, -0.2, -0.7, 2.9, 0.4, 1.4, 0.4)
    return root


def hoarkin_blade():
    """The Hoarkin who come close: no cloak, no noise, a wolf's hood and two long knives of ice that never quite melt."""
    bk, dk, lf, ck, dn, wr, ice, gl, sil, claw = "hh_bark", "hh_dark", "hh_leaf", "hh_cloak", "hh_down", "hh_wrap", "hh_ice", "hh_glow", "hh_silver", "hh_claw"
    root, body, head0, e = W.person(13, 11.4, 6.6, 3.8, 11, 2.1, dk, dk, lean=0.34)
    body.children.remove(head0)
    A.bark(body, bk, 5.8, 5.0, 3.2, 7, y=-6.2, seed=6)
    for r in range(2):
        leaf_row(body, lf if r == 0 else ck, 1, 7.0, -11.4 + r * 2.1, -2.1, 5, 3.4, None, -0.10, W.dk(ck))
        leaf_row(kid(body, (0, 0, 0), (0, math.pi, 0)), lf if r == 0 else ck, 1, 7.0, -11.4 + r * 2.1, -2.1, 5, 3.4, None, -0.10, W.dk(ck))
    for i in range(3):
        kid(body, (0, -6.6 + i * 1.1, 0), (0.05, 0, 0.12 * (-1) ** i)).box(wr if i % 2 else W.dk(wr), -3.2, -0.5, -2.05, 6.4, 1.0, 4.1)
    A.belt(body, wr, sil, 6.9, 4.4, -3.2, 1.3)
    A.straps(body, wr, sil, 6.6, 4.8, -11.0, -3.0)
    for i in range(6):                                                        # a string of claws
        x = (i - 2.5) * 1.05
        A.shard(body, claw, (x, -11.4 + 0.9 - abs(x) * 0.35, -3.1), (math.pi + 0.1, 0, x * 0.08), 0.6, 2.2 - abs(x) * 0.25)
        body.box("hh_red", x - 0.25, -11.6 + 0.9 - abs(x) * 0.35, -3.3, 0.5, 0.5, 0.5)
    for x, s in ((2.9, 1), (-2.9, -1)):                                          # throwing knives on the hips
        for i in range(3):
            q = kid(body, (x, -2.4, -1.4 + i * 1.3), (0.25, 0, s * -0.12))
            q.box(dk, -0.3, -0.4, -0.3, 0.6, 1.5, 0.6)
            q.box(ice, -0.25, 1.0, -0.4, 0.5, 2.4, 0.8)
    head = hoarkin_head(body, -11.4)
    head.rot = (-0.22, 0, 0)
    for i in range(3):                                                        # cloth over the mouth, wrapped
        kid(head, (0, -3.1 + i * 0.9, 0), (0.08, 0, 0.07 * (-1) ** i)).box(wr if i % 2 else W.dk(wr), -2.45 + 0.2 * i, -0.6, -3.1 + 0.05 * i, 4.9 - 0.4 * i, 1.2, 4.8)
    lock(head, wr, (1.4, -2.4, 2.0), (0.5, 0, -0.3), 0.9, 4.2, 0.3)
    lock(head, wr, (0.6, -2.4, 2.0), (0.7, 0, -0.1), 0.9, 3.4, 0.3)
    h = head.add(Part("mane", (0, -6.6, 0.4), (-0.12, 0, 0)))                      # the wolf's head worn as a hood
    h.box(dn, -2.9, -2.2, -2.4, 5.8, 2.6, 5.4)
    h.box(dn, -2.5, -2.7, -1.8, 5.0, 0.9, 4.4)
    m = {"fur": dn, "dark": ck, "nose": claw, "socket": "socket", "lip": claw, "tooth": ice}
    A.muzzle(h, m, -2.2, 3.6, 3.4, 2.2, 2.0, 1.5, -1.5, nose=0.8, steps=3, tooth_n=3, fang_h=1.9)
    for s in (1, -1):
        A.eye(h, s, (1.6, -1.6, -2.5), 1.1, 0.7, ("socket", "hh_dark"), yaw=0.35, tilt=0.3, brow=ck, deep=0.5)
        w = h.add(Part(f"hood_ear_{'l' if s > 0 else 'r'}", (s * 1.9, -1.9, 0.4), (-0.15, 0, s * 0.22)))
        A.ear(w, s, dn, "hh_maw", 1.9, 3.0, 0.8, tip=ck)
        for r in range(3):                                                    # pelt falling over the shoulders
            for i in range(3):
                lock(h, dn if (r + i) % 2 else ck, (s * (2.7 + 0.1 * r), -0.8 + r * 1.7, -1.2 + i * 1.5), (0.25, 0, s * -0.22), 1.5, 3.4, 0.8)
        icicle_ear(head, bk, ice, s, 2.6, -4.0, 4.6)
    for r in range(4):
        for i in range(4):
            lock(h, dn if (r + i) % 2 else ck, ((i - 1.5) * 1.35, -1.6 + r * 1.7, 2.8 + 0.1 * r), (0.35, 0, (1.5 - i) * 0.06), 1.6, 3.6, 0.8)
    A.ruff(body, dn, 2.8, 0.2, 13, 3.4, -2.8, 2.8, lean=-1.3, w=1.7, t=0.9, alt=ck, y=-11.2)
    for n, s in LR:
        k = body.add(Part(f"kilt_{n}", (s * 1.9, -2.2, 0), (0.0, 0, s * -0.1)))
        for face, ww, off in ((0, 3.8, 2.1), (math.pi, 3.8, 2.1), (-s * math.pi / 2, 4.2, 1.6)):
            q = kid(k, (-math.sin(face) * 0 + (s * off if abs(face) == math.pi / 2 else 0), 0, 0), (0, face, 0))
            z = -0.2 if abs(face) == math.pi / 2 else -off
            for r in range(2):
                leaf_row(q, dn if r == 0 else ck, s, ww, r * 2.2 - 0.3, z, 3, 3.4, None if r == 0 else dn, -0.10, W.dk(ck) if r else None)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        for i in range(8):
            an = i * math.pi / 4
            lock(a, dn if i % 2 else ck, (math.sin(an) * 1.3, -1.6, math.cos(an) * 1.3), (math.cos(an) * 0.45, 0, -math.sin(an) * 0.45), 1.4, 2.8, 0.8)
        bark_limb(a, s, 2.0, 3.0, 1.4, 4)
        for i in range(5):
            kid(f, (0, 0.2 + i * 0.85, 0), (0.06, 0, 0.16 * (-1) ** i)).box(wr if i % 2 else W.dk(wr), -1.15, -0.45, -1.15, 2.3, 0.9, 2.3)
        for i in range(2):
            A.shard(f, claw, (s * 1.0, 1.0 + i * 1.5, 0.6), (-0.5, 0, s * 1.2), 0.6, 1.6)
        A.fist(w, s, 2.2, bk, dk, y=-0.8, h=1.9)
        lg, sh = leg_of(root, side), e[f"shin_{side}"]
        bark_limb(lg, s, 2.7, 4.6, 0.4, 8 + (s > 0))
        for i in range(4):
            kid(sh, (0, 0.6 + i * 1.1, 0), (0.05, 0, 0.14 * (-1) ** i)).box(wr if i % 2 else W.dk(wr), -1.3, -0.5, -1.35, 2.6, 1.0, 2.7)
        kid(sh, (0, -0.2, -1.4), (0.15, 0, 0)).box(bk, -1.0, -1.1, -0.5, 2.0, 2.2, 1.0)
        A.paw(e[f"leg_{side}"], s, 2.6, 3.4, dn, ck, claw, toes=3, h=1.2, cl=1.0, y=-1.2)
        for i in range(5):
            an = i * 1.256
            lock(sh, dn, (math.sin(an) * 1.1, 4.4, math.cos(an) * 1.1), (math.cos(an) * 0.25, 0, -math.sin(an) * 0.25), 1.2, 1.9, 0.7)
        k = w.add(Part(f"hand_{side}", (0, 0.2, 0), (1.25, 0, s * -0.12)))
        for i in range(4):
            k.box(wr if i % 2 else dk, -0.45 - 0.05 * (i % 2), -1.4 + i * 0.85, -0.45, 0.9 + 0.1 * (i % 2), 0.9, 0.9)
        k.box(sil, -0.7, 2.0, -0.6, 1.4, 0.9, 1.2)
        for sg in (1, -1):
            q = kid(k, (0, -1.6, 0), (0, 0, sg * -0.25))
            q.box(sil, 0 if sg > 0 else -1.5, -0.35, -0.55, 1.5, 0.7, 1.1)
            A.shard(q, ice, (sg * 1.3, -0.2, 0), (0, 0, sg * 0.3), 0.5, 1.4)
        k.box(ice, -0.85, -4.8, -0.32, 1.7, 3.0, 0.64, s < 0)                       # knives of ice: stepped, notched, a cold light in the core
        k.box(ice, -0.95, -7.6, -0.28, 1.6, 3.0, 0.56, s < 0)
        k.box(ice, -0.8, -9.8, -0.24, 1.2, 2.4, 0.48, s < 0)
        k.box(ice, -0.6, -11.2, -0.18, 0.7, 1.6, 0.36, s < 0)
        for i in range(3):
            A.shard(k, ice, (0.7, -3.2 - i * 1.8, 0), (0, 0, 0.9), 0.5, 1.1)
        k.box(gl, -0.2, -9.0, -0.42, 0.36, 7.0, 0.84)
        lock(k, "hh_red", (0.3, 2.6, 0), (0.2, 0, 0.1), 0.5, 2.4, 0.3)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-0.65, 0, -0.32), (-0.65, 0, 0.32)
    return root


def snowmaw():
    """The bear the Hoarkin ride out with when the hunt is large. Hump and shoulders are one drift of snow, the jaw is wide
    enough for a door, and ice has grown through its back where riders used to sit."""
    dn, dd, bk, ice, gl, wr, sil, claw, maw, dk = "hh_down", W.dk("hh_down"), "hh_bark", "hh_ice", "hh_glow", "hh_wrap", "hh_silver", "hh_claw", "hh_maw", "hh_dark"
    root = Part("root")
    body = root.add(Part("body", (0, 8.5, 0)))
    hull(body, dn, 14.8, 13.8, 12.6, y=-1.2, z=-10.0)
    hull(body, dn, 13.6, 12.0, 8.0, y=-0.8, z=-1.0)
    hull(body, dn, 13.8, 12.2, 7.6, y=-1.0, z=5.0)
    body.box(bk, -5.0, 4.6, -8.6, 10.0, 1.4, 17.0)
    for s in (1, -1):                                                         # heavy coat in rows, dripping with ice at the hem
        for r in range(4):
            for i in range(8):
                z = -9.0 + i * 2.7 + (r % 2) * 1.2
                hw = (7.2, 7.4, 7.2, 6.8, 6.8, 6.8, 6.9, 6.7)[i] * (0.80, 0.98, 1.0, 0.96)[r]
                lock(body, dn if (i + r) % 3 else dd, (s * hw, -6.8 + r * 2.9, z), (0.5, 0, s * -0.12), 3.0, 5.0 + (i * 3 + r) % 3 * 0.5, 1.1, ice if r == 3 and i % 2 else None)
        for i in range(3):
            lock(body, dn if i % 2 else dd, (s * (1.2 + i * 1.9), -5.0 + i * 0.8, 12.4), (0.18, 0, s * -0.08), 2.6, 7.0 - i, 1.1)
            lock(body, dn if i % 2 else dd, (s * (1.0 + i * 1.8), 0.4 - i * 0.6, -9.8), (-0.06, 0, s * -0.12), 2.6, 7.0 - i * 0.8, 1.2, ice if i == 0 else None)
    hump = body.add(Part("shell", (0, -7.4, -4.4), (0.08, 0, 0)))
    hull(hump, dn, 11.6, 5.6, 10.0, y=-0.9, z=-4.8)
    hull(hump, dn, 7.8, 3.4, 6.6, y=-3.4, z=-3.2)
    for i in range(18):
        a = i * 2.4
        r = 2.0 + (i % 4) * 1.0
        lock(hump, dn if i % 3 else dd, (math.sin(a) * r, -3.6 + r * 0.38, math.cos(a) * r), (1.1 * abs(math.cos(a * 0.5)) + 0.3, 0, -math.sin(a) * 0.8), 2.4, 4.0, 1.1)
    for i, (x, z, ln, w, rx, rz) in enumerate(((0, -1.6, 7.6, 2.4, -0.3, 0), (-3.0, 0.4, 5.6, 2.0, -0.4, -0.45), (3.0, 0.6, 6.2, 2.0, -0.45, 0.42), (-1.2, 4.0, 6.0, 2.0, -0.7, -0.15), (1.8, 5.2, 4.6, 1.7, -0.8, 0.25), (0, 8.4, 4.2, 1.6, -0.9, 0))):
        c = hump.add(Part(f"shard{i}", (x, -3.6 + max(0, z) * 0.35, z), (rx, 0, rz)))
        c.box(ice, -w * 0.5, -ln * 0.55, -w * 0.5, w, ln * 0.55, w)
        kid(c, (0, 0, 0), (0, 0.78, 0)).box(ice, -w * 0.46, -ln * 0.42, -w * 0.46, w * 0.92, ln * 0.42, w * 0.92)
        c.box(ice, -w * 0.38, -ln * 0.9, -w * 0.38, w * 0.76, ln * 0.4, w * 0.76)
        c.box(gl, -w * 0.22, -ln - 1.0, -w * 0.22, w * 0.44, ln * 0.6, w * 0.44)
        for k in range(3):                                                    # smaller crystals round the foot
            an = k * 2.1 + i
            A.shard(c, ice, (math.sin(an) * w * 0.6, 0, math.cos(an) * w * 0.6), (-math.cos(an) * 0.5, 0, math.sin(an) * 0.5), w * 0.45, ln * 0.4)
    for s in (1, -1):                                                         # what is left of the harness
        for i in range(4):
            kid(body, (s * 7.5, -6.2 + i * 2.9, -1.6), (0.06 * (-1) ** i, 0, 0)).box(wr, -0.35, 0, -1.0, 0.8, 3.0, 2.0, s < 0)
        ring(kid(body, (s * 8.1, -0.4, -1.6), (0, math.pi / 2, 0)), sil, 1.4, 8, (1.0, 0.6, 0.7))
        side_box(body, sil, s, 7.7, -4.6, -2.3, 0.7, 1.2, 1.4)
        for i in range(3):
            lock(body, wr, (s * 7.9, 0.8, -2.4 + i * 0.8), (0.1, 0, s * -0.1), 0.6, 3.6 - i * 0.7, 0.3)
        q = kid(body, (s * 7.6, 1.4, 4.0), (0.15, 0, s * -0.08))                   # a bone charm
        q.box(wr, -0.2, -3.6, -0.2, 0.4, 3.8, 0.4)
        q.box("hh_silver", -0.5, 0, -0.9, 1.0, 1.8, 1.8)
    body.box(wr, -7.0, 5.6, -2.6, 14.0, 0.8, 2.0)
    neck = body.add(Part("neck", (0, -2.6, -9.0), (0.18, 0, 0)))
    hull(neck, dn, 10.4, 9.8, 6.8, y=0.0, z=-5.0)
    for r in range(2):
        for i in range(12):
            a = i * math.pi / 6
            lock(neck, dn if (i + r) % 3 else dd, (math.sin(a) * 5.0, 0.2 - math.cos(a) * 4.6, -4.0 + r * 2.6), (0.95, 0, -math.sin(a) * 0.35 - (math.pi if False else 0)), 2.8, 4.6, 1.1)
    head = neck.add(Part("head", (0, 0, -4.4), (0.0, 0, 0)))
    hull(head, dn, 9.2, 7.6, 6.8, y=-0.9, z=-5.8)
    m = {"fur": dn, "dark": dd, "nose": claw, "socket": "socket", "lip": claw, "tooth": ice, "mouth": maw, "tongue": "hh_red"}
    A.muzzle(head, m, -5.2, 5.6, 5.8, 4.2, 4.0, 3.0, -1.8, nose=1.5, tooth_n=5, fang_h=3.4)
    for s in (1, -1):
        A.eye(head, s, (2.3, -2.2, -5.7), 1.7, 1.0, ("socket", gl), yaw=0.25, tilt=0.3, brow=dd, deep=0.8)
        for i in range(4):                                                    # cheek ruff
            lock(head, dn if i % 2 else dd, (s * 4.2, -2.6 + i * 1.3, -3.8 + 0.4 * i), (0.7, 0, s * -0.35), 2.0, 4.4, 1.0)
        for i in range(2):
            A.shard(head, ice, (s * (3.4 + i * 0.6), -3.6 + i * 1.2, -4.2 + i), (-0.8, 0, s * (0.7 + 0.2 * i)), 0.8, 2.4)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 3.4, -4.2, -1.6), (-0.1, 0, s * 0.35)))
        A.ear(e, s, dn, maw, 3.0, 2.9, 1.3, tuft=dd)
        kid(head, (s * 1.7, -3.4, -5.9), (0.1, 0, s * 0.5)).box(maw, -0.18, -1.0, -0.2, 0.36, 2.2, 0.5)            # old scars
    for i in range(5):
        lock(head, dn if i % 2 else dd, ((i - 2) * 1.4, -4.6, -4.2), (0.9, 0, (2 - i) * 0.05), 1.8, 3.2, 0.8, up=False)
    jaw = head.add(Part("jaw", (0, 2.2, -3.4), (0.22, 0, 0)))
    A.lower_jaw(jaw, m, 6.6, 5.6, 4.0, h=2.0, tooth_n=5, fang_h=2.8)
    for i in range(5):                                                        # icicles in the beard
        lock(jaw, dn if i % 2 else dd, ((i - 2) * 1.0, 1.4, -5.6 + abs(i - 2) * 0.7), (0.15, 0, (2 - i) * 0.06), 1.2, 3.2 - abs(i - 2) * 0.4, 0.8, ice)
    for name, s, z in (("fl", 1, -6.4), ("fr", -1, -6.4), ("bl", 1, 8.0), ("br", -1, 8.0)):
        fr = z < 0
        lg = root.add(Part(f"leg_{name}", (s * 5.0, 11.4, z)))
        lg.box(dn, -2.9, -4.6, -3.2, 5.8, 7.4, 6.6 if fr else 7.2, s < 0)
        u = kid(lg, (0, 1.6, 0), (0.16 if fr else -0.24, 0, 0))
        A.limb(u, dn, 4.8, 5.4, 4.6, 5.8, 4.8, s)
        lo = kid(u, (0, 4.4, 0), (-0.30 if fr else 0.50, 0, 0))
        A.limb(lo, dn, 4.4, 4.6, 4.2, 4.8, 4.4, s)
        ft = kid(lg, (0, 10.4, -0.3), (0, 0, 0))
        A.paw(ft, s, 6.0, 6.6, dn, dd, claw, toes=5, h=2.2, cl=2.2)
        for r in range(3):
            for i in range(3):
                lock(lg, dn if (r + i) % 2 else dd, (s * 2.7, -3.2 + r * 2.8, -1.8 + i * 1.8), (0.3, 0, s * -0.08), 2.0, 4.0, 0.9)
        for i in range(3):
            lock(lg, dn if i % 2 else dd, ((i - 1) * 1.5, 4.4, -2.5), (-0.12, 0, 0), 1.7, 4.6, 0.8, ice if i == 1 else None)
            lock(lo, dn, ((i - 1) * 1.4, 1.0, 2.0), (0.4, 0, 0), 1.6, 3.4, 0.8)
        if fr:                                                                # plates of ice on the shoulder
            for i in range(3):
                q = kid(lg, (s * 3.2, -3.0 + i * 1.9, -0.4), (0, 0, s * -0.2))
                side_box(q, ice, s, -0.4, -1.4, -1.8 + 0.2 * i, 1.1, 2.4, 3.6 - 0.4 * i)
                A.shard(q, ice, (s * 0.4, -1.0, 0), (0, 0, s * 0.8), 0.9, 2.2)
    t = body.add(Part("tail1", (0, -2.4, 11.6), (-0.5, 0, 0)))
    A.bushy(t, dn, 3.8, 3.4, dd, 7)
    return root


def hravane():
    """Hravane, the First Frost. The oldest tree of the wood got up one winter and called itself their king: bark skin,
    a crown of antlers hung with ice, one arm a long branch he fights with. When half of him is broken off, what shines
    inside comes out."""
    bk, bd, dk, lf, ck, dn, ice, hn, gl, red, sil, claw = "hh_bark", W.dk("hh_bark"), "hh_dark", "hh_leaf", "hh_cloak", "hh_down", "hh_ice", "hh_horn", "hh_glow", "hh_red", "hh_silver", "hh_claw"
    root, body, head, e = W.person(17, 17, 8.4, 4.8, 17, 2.7, bk, dk, lean=0.05)
    body.box(dk, -3.0, -15.6, -2.7, 6.0, 12.6, 0.8)                               # hollow trunk
    for s in (1, -1):                                                         # ribs of bark closing over it from both sides
        for i in range(6):
            q = kid(body, (s * 3.9, -15.4 + i * 2.05, -1.8), (0, s * 0.55, s * 0.18))
            l = 3.6 - (0.9 if 2 <= i <= 3 else 0) - 0.1 * i
            q.box(bk if i % 2 else bd, 0 if s < 0 else -l, -0.6, -0.7, l, 1.3, 1.0, s < 0)
            q2 = kid(q, (-s * l, 0, -0.2), (0, s * -0.4, s * 0.25))
            q2.box(bk, 0 if s < 0 else -1.0, -0.4, -0.5, 1.0, 0.8, 0.8, s < 0)
        A.bark(kid(body, (s * 2.4, 0, 0)), bd, 4.0, 14.0, 5.0, 5, y=-16.4, seed=int(5 + s))
        for i in range(3):
            kid(body, (s * (1.0 + i * 0.9), -16.0 + i, 2.5), (0.05, 0, s * (0.15 + 0.1 * i))).box(dk, -0.35, 0, -0.3, 0.7, 11.0 - i * 2, 0.7)     # vines down the spine
    core = body.add(Part("core", (0, -9.6, -2.5)))
    core.box(gl, -1.1, -1.6, -0.7, 2.2, 3.2, 0.9)
    core.box(gl, -0.7, -2.4, -0.6, 1.4, 4.8, 0.8)
    core.box("glint", -0.4, -0.9, -0.95, 0.8, 1.4, 0.4)
    for i in range(8):
        a = i * math.pi / 4 + 0.2
        A.shard(core, ice, (math.sin(a) * 1.4, -math.cos(a) * 1.9, -0.4), (-0.3 * math.cos(a), 0, a), 0.6, 1.9)
    A.belt(body, sil, red, 8.8, 5.6, -3.0, 1.5)
    for i in range(6):
        A.shard(body, ice, (-3.4 + i * 1.36, -1.6, -3.1), (math.pi, 0, 0), 0.6, 1.6 + (i * 3 % 4) * 0.5)
    for n, s in LR:                                                           # shoulders: drifts, frost feathers, dead leaves
        m = body.add(Part(f"mantle_{n}", (s * 4.2, -16.2, 0.2), (0, 0, s * 0.12)))
        q = kid(m, (s * 1.0, -0.6, 0))
        hull(q, dn, 6.4, 4.0, 7.4, z=-3.7)
        hull(q, dn, 4.4, 2.4, 5.0, y=-2.0, z=-2.5)
        for i in range(10):
            an = i * math.pi / 5
            lock(q, dn if i % 2 else W.dk(dn), (math.sin(an) * 2.6, 0.4, math.cos(an) * 3.2), (math.cos(an) * 0.45, 0, -math.sin(an) * 0.45), 2.0, 3.8, 0.9, ice if i % 3 == 0 else None)
        for i in range(3):
            f = m.add(Part(f"mantle_{n}_p{i}", (s * (2.2 + i * 0.4), -1.6, 2.2 - i * 2.0), (-0.35 + i * 0.3, 0, s * (0.8 + 0.12 * i))))
            l = 6.4 - i
            f.box(dk, -0.2, -l, -0.35, 0.4, l, 0.7)
            for k in range(4):                                                # a frost feather: barbs up both sides
                for sg in (1, -1):
                    kid(f, (0, -l * (0.12 + 0.22 * k), 0), (0, 0, sg * 0.45)).box(lf if k % 2 else ck, -0.5, -2.2 + 0.2 * k, -0.2, 1.0, 2.3 - 0.2 * k, 0.4)
            A.shard(f, ice, (0, -l + 0.4, 0), (0, 0, 0), 0.8, 2.6)
        c = body.add(Part(f"coat_{n}", (s * 2.2, -15.6, 2.8), (0.14, 0, s * -0.07)))
        c.box(ck, -2.3, 0, 0.0, 4.6, 26.0, 0.5)
        for r in range(10):                                                   # cloak of a whole winter's leaves
            leaf_row(kid(c, (0, 0, 0), (0, math.pi, 0)), (ck, lf)[r % 2], s, 5.0 + r * 0.12, r * 2.6 - 0.4, -0.7 - r * 0.07, 4, 4.2, ice if r in (4, 9) else None, -0.08, W.dk((ck, lf)[r % 2]))
        for q in range(4):
            A.shard(c, ice, (s * (-1.8 + q * 1.3), 27.4, 0.9), (math.pi, 0, 0), 0.8, 2.6 + (q % 2) * 1.2)
        k = body.add(Part(f"kilt_{n}", (s * 2.3, -1.8, -0.3), (-0.04, 0, s * -0.08)))
        for r in range(4):
            leaf_row(k, (ck, lf)[r % 2], s, 4.6, r * 2.5 - 0.2, -2.6 - 0.1 * r, 3, 4.0, ice if r == 3 else None, -0.06, W.dk((ck, lf)[r % 2]))
            leaf_row(kid(k, (s * 2.3, 0, 0), (0, -s * math.pi / 2, 0)), (ck, lf)[r % 2], s, 5.4, r * 2.5 - 0.2, -0.2 - 0.1 * r, 4, 4.0, ice if r == 3 else None, -0.06, W.dk((ck, lf)[r % 2]))
            leaf_row(kid(k, (0, 0, 0), (0, math.pi, 0)), (ck, lf)[r % 2], s, 4.6, r * 2.5 - 0.2, -2.6 - 0.1 * r, 3, 4.0, None, -0.06)
    A.ruff(body, dn, 3.0, -0.2, 15, 4.4, -2.9, 2.9, lean=-1.25, w=1.8, t=1.0, alt=W.dk(dn), y=-17.0)
    head.pivot = (0, -17.4, -0.6)
    drum(head, bk, 1.4, -2.6, 3.0)
    head.box(bk, -2.6, -9.0, -2.7, 5.2, 4.0, 5.2)
    head.box(bk, -2.4, -5.6, -2.8, 4.8, 2.2, 4.6)
    head.box(bk, -1.9, -3.6, -2.9, 3.8, 1.2, 3.2)
    q = kid(head, (0, -6.6, -2.8), (-0.18, 0, 0))
    q.box(bk, -0.42, 0, -0.65, 0.84, 2.6, 1.1)
    for s in (1, -1):
        A.eye(head, s, (1.3, -6.0, -2.9), 1.5, 0.85, ("socket", gl), yaw=0.16, tilt=0.35, brow=dk, deep=0.6)
        kid(head, (s * 1.9, -4.4, -2.8), (0.2, s * -0.3, s * 0.35)).box(bk, -1.1, -0.45, -0.6, 2.2, 1.0, 1.1)
        A.bark(kid(head, (s * 2.5, 0, 0)), dk, 0.6, 4.6, 3.4, 3, y=-7.6, seed=int(7 + s))
        for i in range(3):
            kid(head, (s * (0.6 + 0.7 * i), -8.6 + 0.2 * i, -2.85), (0, 0, s * 0.1)).box(dk, -0.14, 0, -0.1, 0.28, 1.4, 0.35)
        kid(head, (s * 1.4, -4.9, -3.1), (0, 0, s * 0.1)).box(gl, -0.1, 0, -0.1, 0.2, 1.8, 0.25)
        for i in range(3):
            lock(head, dn, (s * 2.6, -7.8, -0.8 + i * 1.2), (0.05, 0, s * -0.08), 1.1, 8.0 + i * 1.4, 0.9, ice)
    for i in range(10):                                                       # silver circlet, thorned
        a = i * math.pi / 5
        q = kid(head, (math.sin(a) * 2.8, -8.0, -math.cos(a) * 2.8), (0, -a, 0))
        q.box(sil, -1.0, -0.6, -0.4, 2.0, 1.1, 0.7)
        A.shard(q, sil, (0, -0.4, -0.1), (-0.15, 0, 0), 0.6, 1.4 + (i == 0) * 1.4)
    kid(head, (0, -7.9, -3.4), (0, 0, 0.78)).box(red, -0.55, -0.55, -0.2, 1.1, 1.1, 0.5)
    jaw = head.add(Part("jaw", (0, -2.8, -0.8), (0.05, 0, 0)))
    jaw.box(bk, -1.8, 0, -2.2, 3.6, 1.2, 3.2)
    jaw.box(bk, -1.2, 0.5, -2.5, 2.4, 1.1, 1.8)
    jaw.box(dk, -1.2, -0.3, -2.3, 2.4, 0.4, 0.8)
    for i in range(9):                                                        # a beard of frost and icicles
        x = (i - 4) * 0.45
        lock(jaw, dn if i % 2 else ice, (x, 0.6 + abs(x) * -0.2, -2.4 + abs(x) * 0.25), (-0.03, 0, -x * 0.05), 0.75, 6.4 - abs(i - 4) * 0.9 + (i % 2) * 0.8, 0.7, ice)
    hair = head.add(Part("mane", (0, -8.0, 2.0), (0.14, 0, 0)))
    for i in range(7):
        x = (i - 3) * 0.72
        lock(hair, dn if i % 2 else W.dk(dn), (x, 0, 0.2 * (i % 2)), (0.02 * (i % 3), 0, -x * 0.03), 1.1, 13.0 + (i * 5 % 4) - abs(x), 0.9, ice)
    for n, s in LR:
        icicle_ear(head, bk, ice, s, 2.5, -5.6, 6.6)
        a = tine(head, f"antler_{n}", hn, s, 1.9, -8.6, -0.6, -0.12, 0.62, 5.6, 1.6)
        drum(a, W.dk(hn), 1.2, -0.7, 0.8)
        b = a.add(Part(f"antler_{n}_b", (0, -5.3, 0), (-0.1, 0, s * -0.5)))
        antler_bit(b, s, 6.4, 1.4, False)
        t = b.add(Part(f"antler_{n}_c", (0, -6.1, 0), (0.1, 0, s * 0.3)))
        antler_bit(t, s, 4.6, 1.0)
        for i, (par, y, r, ln) in enumerate(((a, -3.0, 0.75, 3.4), (b, -1.8, 0.8, 4.2), (b, -4.4, 0.85, 3.4))):
            q = par.add(Part(f"antler_{n}_t{i}", (s * 0.3, y, -0.2), (-0.35, 0, s * r)))
            antler_bit(q, s, ln * 0.6, 1.0, False)
            antler_bit(kid(q, (0, -ln * 0.55, 0), (0.1, 0, s * -0.45)), s, ln * 0.55, 0.75)
        for i, (par, y) in enumerate(((a, -2.0), (a, -4.4), (b, -1.2), (b, -3.2), (b, -5.2), (t, -2.0))):
            A.shard(par, ice, (s * -0.2 * (i % 2), y, 0.3 * (-1) ** i), (math.pi, 0, s * (0.62 if par is a else 0.12)), 0.5, 1.6 + (i * 3 % 4) * 0.4)      # hung with ice
        A.shard(t, hn, (s * 0.3, -2.2, 0), (0.4, 0, s * 0.8), 0.6, 2.2)
    g = head.add(Part("f2_halo", (0, -12.6, 1.8)))                                 # second half: the light gets out
    for i in range(9):
        a = (i - 4) * 0.36
        r = g.add(Part(f"f2_ray{i}", (0, 0, 0), (0, 0, a)))
        A.shard(r, gl, (0, -7.0, 0), (0, 0, 0), 0.8, 4.4 + (i % 2) * 2.4)
        r.box(gl, -0.14, -6.6, -0.15, 0.28, 2.4, 0.3)
        kid(r, (0, -6.4, 0), (0, 0, 0.78)).box(gl, -0.4, -0.4, -0.2, 0.8, 0.8, 0.4)
    for i, (x, y, r) in enumerate(((-2.8, -13.6, 0.2), (1.8, -12.4, -0.25), (-1.6, -6.4, 0.3))):
        q = kid(body.add(Part(f"f2_crack{i}", (0, 0, 0))), (x, y, -3.4), (0, 0, r))
        q.box(gl, -0.3, 0, -0.2, 0.6, 2.6, 0.6)
        kid(q, (0, 2.4, 0), (0, 0, -r * 3)).box(gl, -0.22, 0, -0.2, 0.44, 2.4, 0.55)
        kid(q, (0, 1.4, 0), (0, 0, r * 4)).box(gl, -0.18, 0, -0.2, 0.36, 1.8, 0.5)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        for r in range(2):
            for fa in (0, math.pi, -s * math.pi / 2):
                leaf_row(kid(a, (0, 0, 0), (0, fa, 0)), lf if r else ck, s, 3.4, -0.8 + r * 1.7, -1.6, 3, 3.6, ice if r else None, -0.12)
        A.bark(f, dk if s < 0 else bd, 2.4, 6.4, 2.4, 7, y=0.0, seed=int(11 + s))
        for i in range(2):
            A.shard(f, bk, (s * 0.8, 1.2 + i * 2.2, 0.8), (-0.7, 0, s * 0.9), 0.8, 2.6)
        lg, sh = leg_of(root, side), e[f"shin_{side}"]
        A.bark(sh, bk, 3.0, 6.4, 3.0, 7, y=0.2, seed=int(14 + s))
        kid(sh, (0, 0, -1.6), (0.12, 0, 0)).box(bk, -1.2, -1.6, -0.6, 2.4, 3.0, 1.2)
        ft = e[f"leg_{side}"]                                                 # roots for feet
        drum(ft, dk, 1.7, -1.8, 1.8)
        for i in range(5):
            q = kid(ft, (0, -0.8, 0), (0, (i - 2) * 0.55 * (1 if i != 4 else 1), 0))
            l = 3.4 - abs(i - 2) * 0.3
            q.box(dk if i % 2 else bd, -0.65, -0.5, -l, 1.3, 1.3, l)
            kid(q, (0, 0.1, -l + 0.2), (0, 0.3 * (-1) ** i, 0)).box(dk if i % 2 else bd, -0.4, -0.2, -1.6, 0.8, 0.9, 1.8)
        kid(ft, (0, -0.7, 0.6), (0, math.pi, 0)).box(dk, -0.6, -0.4, -2.4, 1.2, 1.1, 2.6)
    w = e["arm_l"]
    e["fore_l"].box(sil, -1.6, 3.8, -1.6, 3.2, 1.3, 3.2)
    A.hand(w, 1, 2.8, dk, ice, fingers=4, fl=3.4, palm=2.0, curl=0.3, claw=1.6, y=-0.8)
    rf = e["fore_r"]                                                          # the right arm grows into a spear of wood and ice
    for i in range(5):
        an = i * 1.256
        kid(rf, (math.sin(an) * 1.2, 1.6, math.cos(an) * 1.2), (0.08 * math.cos(an), an, 0.2)).box(dk if i % 2 else bk, -0.55, 0, -0.45, 1.1, 6.4, 0.9)
    h = e["arm_r"].add(Part("hand_r", (0, 0.4, 0), (0.7, 0, 0)))
    for i, (r, y, l) in enumerate(((1.5, -1.6, 2.6), (1.3, 0.8, 2.6), (1.15, 3.2, 2.8), (1.0, 5.8, 2.8), (0.9, 8.4, 2.8))):
        drum(h, dk if i % 2 == 0 else bk, r, y, l)
    for i in range(8):                                                        # roots wound round the shaft
        an = i * 1.1
        kid(h, (math.sin(an) * 1.1, -1.0 + i * 1.4, math.cos(an) * 1.1), (0, an, 0.7)).box(hn if i % 2 else bk, -1.0, -0.3, -0.3, 2.0, 0.6, 0.6)
    for y, l, r in ((10.4, 3.6, 3.0), (13.6, 3.8, 2.5), (17.0, 3.2, 1.8), (19.8, 2.6, 1.2), (22.0, 2.0, 0.6)):
        h.box(ice, -r / 2, y, -0.5, r, l, 1.0)
        h.box(ice, -r * 0.3, y, -0.75, r * 0.6, l, 1.5)
    for i in range(4):
        A.shard(h, ice, ((-1) ** i * 1.0, 12.0 + i * 1.6, 0), (0, 0, math.pi + (-1) ** i * -0.7), 0.8, 2.6)
        an = i * math.pi / 2 + 0.78
        A.shard(h, ice, (math.sin(an) * 1.0, 10.8, math.cos(an) * 1.0), (math.pi + 0.5 * math.cos(an), 0, 0.5 * math.sin(an)), 0.8, 3.0)
    h.box(gl, -0.26, 9.4, -0.9, 0.52, 11.4, 1.8)
    for i, (y, s, r) in enumerate(((3.0, 1, 2.3), (6.4, -1, 2.2), (9.0, 1, 2.4))):
        q = h.add(Part(f"twig{i}", (s * 0.6, y, 0), (0.2, 0, s * -(3.14 - r))))
        q.box(hn, -0.4, 0, -0.4, 0.8, 2.6, 0.8)
        q2 = kid(q, (0, 2.4, 0), (0.2, 0, s * 0.4))
        q2.box(hn, -0.28, 0, -0.28, 0.56, 1.9, 0.56)
        A.shard(q2, ice, (0, 1.6, 0), (math.pi, 0, 0), 0.5, 1.7)
        lock(q, lf, (0, 1.4, 0), (0.4, 0, s * -0.6), 0.9, 2.2, 0.25)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-0.22, 0, -0.2), (-0.42, 0, 0.14)
    return root


# ---------------------------------------------------------------- the Vacant Throne

def helm(head, k, plate, trim, glow, horned=False):
    """A closed helm with nobody in it, only a light behind the slit: rounded skull, hinged visor with breaths, gorget."""
    pd = W.dk(plate)
    drum(head, "vt_mail", 1.9 * k, -1.8 * k, 2.4 * k)
    head.box("vt_dark", -2.4 * k, -7.0 * k, -2.4 * k, 4.8 * k, 5.8 * k, 4.8 * k)
    A.dome(head, plate, 5.9 * k, 3.0 * k, 6.0 * k, -4.9 * k, 4)
    head.box(plate, -2.5 * k, -4.9 * k, 1.8 * k, 5.0 * k, 4.4 * k, 1.1 * k)
    for i in range(3):                                                        # neck lames flaring at the back
        kid(head, (0, (-1.2 + i * 0.75) * k, 2.2 * k), (0.35, 0, 0)).box(plate if i % 2 == 0 else pd, (-2.4 - 0.15 * i) * k, -0.5 * k, -0.3 * k, (4.8 + 0.3 * i) * k, 1.0 * k, (0.9 + 0.2 * i) * k)
    for s in (1, -1):
        side_box(head, plate, s, 2.3 * k, -4.9 * k, -0.9 * k, 0.8 * k, 3.6 * k, 3.4 * k)
        side_box(head, pd, s, 2.2 * k, -1.8 * k, -1.4 * k, 0.8 * k, 1.3 * k, 3.2 * k)
        ring(kid(head, (s * 3.1 * k, -4.2 * k, -0.4 * k), (0, math.pi / 2, 0)), trim, 0.8 * k, 8, (0.7 * k, 0.45 * k, 0.5 * k))
        side_box(head, trim, s, 2.9 * k, -4.5 * k, -0.7 * k, 0.6 * k, 0.6 * k, 0.6 * k)
        q = kid(head, (s * 0.1 * k, -5.0 * k, -2.75 * k), (0.12, s * -0.16, s * -0.10))          # brow ridge over the slit
        side_box(q, trim, s, 0, -0.5 * k, -0.4 * k, 2.9 * k, 0.6 * k, 1.0 * k)
        side_box(head, glow, s, 0.35 * k, -4.6 * k, -2.75 * k, 1.8 * k, 0.6 * k, 0.4 * k)
        side_box(head, "glint", s, 1.0 * k, -4.5 * k, -2.85 * k, 0.6 * k, 0.35 * k, 0.3 * k)
    head.box("socket", -2.3 * k, -4.9 * k, -2.55 * k, 4.6 * k, 1.1 * k, 0.4 * k)
    visor = head.add(Part("jaw", (0, -4.0 * k, -1.2 * k), (0.0, 0, 0)))
    for s in (1, -1):
        q = kid(visor, (0, 0.1 * k, -2.0 * k), (0.04, s * -0.32, 0))                              # two faces meeting in a keel
        side_box(q, plate, s, -0.1 * k, 0, -0.5 * k, 2.8 * k, 1.5 * k, 0.9 * k)
        side_box(q, plate, s, -0.1 * k, 1.4 * k, -0.45 * k, 2.5 * k, 1.4 * k, 0.9 * k)
        side_box(q, trim, s, -0.1 * k, -0.15 * k, -0.62 * k, 2.8 * k, 0.35 * k, 0.6 * k)
        for i in range(4):
            side_box(q, "socket", s, (0.6 + i * 0.5) * k, (0.8 + 0.12 * i) * k, -0.62 * k, 0.24 * k, (1.3 - 0.2 * i) * k, 0.3 * k)
        side_box(visor, plate, s, 2.0 * k, 0.2 * k, -1.6 * k, 0.8 * k, 2.4 * k, 1.8 * k)
        side_box(q, trim, s, 2.0 * k, 2.2 * k, -0.6 * k, 0.4 * k, 0.4 * k, 0.4 * k)
    visor.box(plate, -0.35 * k, 0, -2.85 * k, 0.7 * k, 2.8 * k, 0.8 * k)
    visor.box(pd, -1.2 * k, 2.5 * k, -2.3 * k, 2.4 * k, 0.7 * k, 1.6 * k)
    head.box(trim, -0.35 * k, -8.1 * k, -2.9 * k, 0.7 * k, 1.0 * k, 5.8 * k)
    head.box(trim, -0.35 * k, -7.4 * k, -3.2 * k, 0.7 * k, 2.4 * k, 0.6 * k)


def plate_body(body, w, th, td, plate, trim, cloth):
    """Cuirass with a keel, layered belly plates, mail at the edges, gorget, belt, torn tabard."""
    pd = W.dk(plate)
    for s in (1, -1):
        q = kid(body, (0, -th - 0.2, -td / 2 - 0.2), (0.08, s * -0.16, 0))
        side_box(q, plate, s, -0.1, 0, -0.9, w * 0.52, th * 0.28, 1.6)
        side_box(q, plate, s, -0.1, th * 0.26, -1.1, w * 0.50, th * 0.22, 1.8)
        side_box(q, pd, s, -0.05, th * 0.46, -0.9, w * 0.46, th * 0.06, 1.5)
        side_box(q, trim, s, 0.2, -0.15, -1.05, w * 0.48, 0.5, 1.5)
        kid(q, (s * w * 0.22, th * 0.12, -1.0), (0, 0, s * 0.5)).box(pd, -0.15, -1.4, -0.2, 0.3, 3.2, 0.4)
        for i in range(2):
            side_box(q, trim, s, w * 0.40, 0.9 + i * th * 0.24, -1.2, 0.5, 0.5, 0.4)
        q = kid(body, (0, -th - 0.2, td / 2 + 0.1), (-0.06, s * 0.12, 0))
        side_box(q, plate, s, -0.1, 0, -0.5, w * 0.52, th * 0.30, 1.2)
        side_box(q, pd, s, -0.1, th * 0.29, -0.5, w * 0.47, th * 0.24, 1.1)
        side_box(q, plate, s, 0.4, 0.6, 0.6, w * 0.14, th * 0.42, 0.4)
        side_box(body, pd, s, w / 2 - 0.2, -th * 0.86, -td / 2, 0.7, th * 0.38, td)
        kid(body, (s * w * 0.32, -th - 0.1, 0), (0, 0, s * 0.18)).box(plate, -w * 0.24, -0.5, -td / 2 - 0.4, w * 0.48, 1.1, td + 0.8, s < 0)
    body.box(trim, -0.35, -th, -td / 2 - 1.5, 0.7, th * 0.5, 0.7)
    A.lames(body, plate, trim, w - 0.6, td + 0.6, -th * 0.52, th * 0.125, 3, flare=0.08)
    for i in range(10):
        a = i * math.pi / 5
        q = kid(body, (math.sin(a) * w * 0.27, -th - 0.2, -math.cos(a) * td * 0.42), (0, -a, 0))
        kid(q, (0, 0, 0), (0.25, 0, 0)).box(plate if i % 2 else pd, -w * 0.10, -1.3, -0.3, w * 0.2, 1.7, 0.6)
    A.belt(body, "vt_wood", trim, w + 0.4, td + 1.2, -th * 0.17, 1.5, pouch="vt_wood")
    A.skirt(body, "vt_mail", w - 0.2, td + 0.4, -th * 0.08, 2.6, 4, lean=-0.10, alt=W.dk("vt_mail"), t=0.4)
    t = body.add(Part("tabard", (0, -th * 0.12, -td / 2 - 0.6), (-0.05, 0, 0)))
    A.drape(t, cloth, 4.0, 7.6, 4, rx=0.0, alt=W.dk(cloth), t=0.4, rag=0.35, seed=4)
    t.box(trim, -0.25, 1.4, -0.85, 0.5, 3.6, 0.3)
    t.box(trim, -1.1, 2.4, -0.85, 2.2, 0.5, 0.3)
    kid(t, (0, 5.2, -0.7), (0, 0, 0.78)).box(trim, -0.45, -0.45, -0.15, 0.9, 0.9, 0.3)
    b = body.add(Part("kilt_b", (0, -th * 0.12, td / 2 + 0.3), (0.08, 0, 0)))
    A.drape(b, cloth, w - 1.0, 8.0, 5, rx=0.0, alt=W.dk(cloth), t=0.4, rag=0.35, seed=6)


def plate_limbs(root, body, e, plate, trim, aw, arm, leg, lw):
    pd = W.dk(plate)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.pauldron(a, s, (0.1, -1.5, 0), aw + 2.2, aw + 2.4, plate, trim, lames=3, tilt=0.18, h=aw * 0.5)
        A.rivets(a, trim, [(s * aw * 0.7, -1.2, z) for z in (-aw * 0.7, aw * 0.7)], 0.5)
        A.cuff(a, s, plate, trim, arm * 0.16, arm * 0.20, aw + 0.6, aw + 0.6, ridge_=False)
        blob(f, plate, 0, -0.1, 0.2, aw * 0.66)                                    # couter with a fan
        q = kid(f, (s * aw * 0.62, -0.1, 0.1))
        for i in range(3):
            kid(q, (0, 0, 0), ((i - 1) * 0.6, 0, 0)).box(trim if i == 1 else pd, -0.25, -aw * 0.6, -aw * 0.18, 0.5, aw * 1.2, aw * 0.36)
        A.cuff(f, s, plate, trim, arm * 0.10, arm * 0.30, aw + 0.7, aw + 0.8)
        for i in range(3):                                                    # gauntlet plates
            kid(w, (s * 0.1, -0.7 + i * 0.6, 0), (0, 0, 0)).box(pd if i % 2 else plate, -aw * 0.56 + 0.06 * i, -0.3, -aw * 0.56, aw * 1.12 - 0.12 * i, 0.62, aw * 1.12, s < 0)
        A.fist(w, s, aw * 1.06, "vt_dark", plate, y=0.3, h=aw * 0.85)
        lg, sh, ft = leg_of(root, side), e[f"shin_{side}"], e[f"leg_{side}"]
        for i in range(2):                                                    # tassets
            q = kid(lg, (s * 0.3, 0.4 + i * 1.5, -lw * 0.5), (-0.10 - 0.04 * i, 0, 0))
            q.box(plate if i == 0 else pd, -lw * 0.56, 0, -0.6, lw * 1.12, 1.9, 0.8, s < 0)
            q.box(trim, -lw * 0.58, 1.6, -0.7, lw * 1.16, 0.4, 0.9, s < 0)
        side_box(lg, plate, s, lw * 0.42, 0.2, -lw * 0.5, 0.7, leg * 0.22, lw)
        A.cuff(lg, s, plate, pd, leg * 0.24, leg * 0.18, lw + 0.6, lw + 0.7, ridge_=False)
        q = kid(sh, (0, 0, -lw * 0.45), (0.12, 0, 0))                              # knee
        q.box(plate, -lw * 0.42, -1.3, -0.8, lw * 0.84, 2.6, 1.5, s < 0)
        q.box(trim, -lw * 0.2, -0.9, -1.15, lw * 0.4, 1.8, 0.7, s < 0)
        kid(q, (s * lw * 0.45, 0, 0.6), (0.78, 0, 0)).box(trim, -0.2, -0.8, -0.8, 0.5, 1.6, 1.6)
        A.cuff(sh, s, plate, trim, 1.4, leg * 0.32, lw + 0.6, lw + 0.8)
        ft.box(plate, -lw * 0.5, -1.6, -lw * 0.5, lw, 1.6, lw * 1.1, s < 0)               # sabaton in lames
        for i in range(4):
            wd = lw * (1.02 - 0.12 * i)
            kid(ft, (0, -0.1, -lw * 0.35 - i * 0.75), (0.0, 0, 0)).box(plate if i % 2 == 0 else pd, -wd / 2, -1.3 + i * 0.22, -0.9, wd, 1.4 - i * 0.22, 1.1, s < 0)
        A.shard(ft, trim, (0, -0.8, lw * 0.6), (-1.5, 0, 0), 0.6, 1.4)


def longsword(p, ln, w, blade, guard, glow=None):
    """Point up from the hand (y goes down)."""
    bd = W.dk(blade)
    for i in range(4):
        r = 0.42 if i % 2 else 0.5
        p.box("vt_wood" if i % 2 else "vt_dark", -r, -1.6 + i * 1.0, -r, 2 * r, 1.05, 2 * r)
    blob(p, guard, 0, 2.9, 0, 0.95)
    p.box(glow or "vt_wine", -0.35, 2.55, -1.1, 0.7, 0.7, 2.2)
    for s in (1, -1):
        q = kid(p, (0, -2.0, 0), (0, 0, s * 0.10))
        q.box(guard, 0 if s > 0 else -w * 1.5, -0.45, -0.5, w * 1.5, 0.9, 1.0, s < 0)
        kid(q, (s * w * 1.45, 0, 0), (0, 0, 0.78)).box(guard, -0.6, -0.6, -0.6, 1.2, 1.2, 1.2)
    p.box(guard, -w * 0.42, -2.9, -0.55, w * 0.84, 1.4, 1.1)
    y = -2.4
    for f, k in ((0.40, 1.0), (0.36, 0.88), (0.24, 0.72)):
        l = ln * f
        p.box(blade, -w * k / 2, y - l, -0.26, w * k, l + 0.05, 0.52)
        p.box(bd, -w * k * 0.32, y - l, -0.36, w * k * 0.64, l + 0.05, 0.72)
        y -= l
    p.box(blade, -w * 0.24, y - 1.2, -0.2, w * 0.48, 1.3, 0.4)
    p.box(blade, -w * 0.1, y - 2.0, -0.14, w * 0.2, 0.9, 0.28)
    p.box(glow or "vt_dark", -0.16, -2.0 - ln * 0.8, -0.44, 0.32, ln * 0.76, 0.88)
    for i, x in enumerate((0.46, -0.42)):                                       # nicks
        kid(p, (w * x, -ln * (0.45 + 0.2 * i), 0), (0, 0, 0.78)).box(bd, -0.28, -0.28, -0.32, 0.56, 0.56, 0.64)


def plume(p, mat, n, l, w=1.0, z0=0.0, dz=1.0, alt=None):
    """A horsehair crest falling backwards."""
    for i in range(n):
        for s in (1, -1):
            lock(p, alt if alt and i % 2 else mat, (s * w * 0.2, 0, z0 + i * dz), (0.5 + 0.12 * i, 0, s * -0.10), w, l * (1 - 0.06 * i), 0.8, up=False)
        lock(p, mat, (0, 0.2, z0 + i * dz), (-0.5 - 0.22 * i, 0, 0), w, l * 0.6, 1.0, up=True)


def oath_hollow():
    """A knight of the vigil. The oath was to stand until relieved; nobody came. Sword, shield, and a grey light in an
    empty helm."""
    st, sd, br, wine, wd, pale = "vt_steel", W.dk("vt_steel"), "vt_brass", "vt_wine", W.dk("vt_wine"), "vt_pale"
    root, body, head, e = W.person(12.4, 12, 7.2, 4.0, 11.4, 2.4, "vt_mail", "vt_mail", lean=0.02)
    plate_body(body, 7.2, 12, 4.0, st, br, wine)
    plate_limbs(root, body, e, st, br, 2.5, 11.4, 12.4, 2.9)
    helm(head, 1.0, st, br, pale)
    pl = head.add(Part("mane", (0, -7.8, 1.6), (-0.7, 0, 0)))
    pl.box(br, -0.5, -0.8, -2.0, 1.0, 1.4, 1.6)
    for i in range(5):
        for s in (1, 0, -1):
            lock(pl, wine if (i + s) % 2 else wd, (s * 0.35, 0.2, -1.4 + i * 0.9), (-0.1 - 0.28 * i, 0, s * 0.12), 0.8, 4.4 - i * 0.2, 0.7, up=True)
    c = body.add(Part("coat_l", (0, -11.6, 3.0), (0.12, 0, 0)))
    A.drape(c, wine, 7.6, 14.6, 6, rx=0.0, alt=wd, t=0.4, rag=0.35, seed=2, fold=0.5)
    c.box(br, -3.9, -0.4, -0.5, 7.8, 0.7, 1.1)
    for s in (1, -1):
        drum(kid(c, (s * 3.6, 0, -0.4), (math.pi / 2, 0, 0)), br, 0.8, -0.6, 0.7)
    sh = e["arm_l"].add(Part("hand_l", (1.7, -1.6, -0.4), (0.42, 0, 0.0)))           # heater shield: curved in five staves, rim, boss, arms
    for i in range(5):
        z = -4.2 + i * 1.68
        t, b = -5.6 + 0.12 * abs(i - 2), (1.6, 4.0, 5.8, 4.0, 1.6)[i]
        x = 0.55 - 0.22 * abs(i - 2)
        sh.box(st if i % 2 == 0 else sd, x - 0.5, t, z, 0.9, b - t, 1.7)
        sh.box(wine if i % 2 else wd, x + 0.2, t + 0.9, z, 0.4, b - t - 2.0, 1.7)
        sh.box(br, x - 0.4, t - 0.2, z, 1.1, 0.8, 1.72)
        kid(sh, (x, b - 0.4, z + 0.85), (0.9 * (1 if i < 2 else -1 if i > 2 else 0), 0, 0)).box(br, -0.4, -0.4, -1.2, 1.1, 0.8, 2.4)
    for z in (-4.5, 3.9):
        sh.box(br, -0.35, -5.6, z, 1.0, 7.2, 0.6)
    sh.box(br, 0.9, -4.8, -0.45, 0.5, 9.6, 0.9)
    sh.box(br, 0.85, -1.9, -3.8, 0.45, 0.9, 7.6)
    blob(kid(sh, (1.2, -1.4, 0)), br, 0, 0, 0, 1.2)
    sh.box(pale, 2.1, -1.8, -0.4, 0.4, 0.8, 0.8)
    for z, y in ((-2.6, -3.6), (2.6, -3.6)):
        ring(kid(sh, (1.0, y, z), (0, math.pi / 2, 0)), br, 0.7, 6, (0.7, 0.4, 0.3))
    for i in range(3):
        kid(sh, (1.0, 0.4 + i * 1.2, -1.8 + i), (0.6 - 0.3 * i, 0, 0)).box("socket", -0.1, -1.0, -0.1, 0.3, 2.0, 0.25)
    longsword(e["arm_r"].add(Part("hand_r", (0, 1.2, 0), (1.15, 0, 0))), 12.5, 1.6, "vt_blade", br)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-0.42, 0, -0.06), (-0.3, 0, 0.08)
    return root


def pennant_hollow():
    """The one who carried the colours. Lighter plate, no shield, a lance as long as two men with what is left of the
    banner on it. It walks as if a horse were still under it."""
    dk, st, br, wine, wd, pale, wood = "vt_dark", "vt_steel", "vt_brass", "vt_wine", W.dk("vt_wine"), "vt_pale", "vt_wood"
    root, body, head, e = W.person(13.4, 11.6, 6.6, 3.8, 11.8, 2.2, "vt_mail", "vt_mail", lean=0.1)
    plate_body(body, 6.6, 11.6, 3.8, dk, st, wine)
    plate_limbs(root, body, e, dk, st, 2.3, 11.8, 13.4, 2.6)
    helm(head, 0.94, dk, st, pale)
    for n, s in LR:                                                           # wings on the helm, one of them broken
        w = head.add(Part(f"helm_wing_{n}", (s * 2.8, -5.6, 0.4), (-0.35, 0, s * 0.42)))
        w.box(br, -0.5, -0.8, -1.2, 1.0, 1.6, 2.4)
        for i in range(5):
            l = (6.6 - i * 0.9) if s > 0 else (3.0 - i * 0.3 + (i % 2) * 0.8)
            q = kid(w, (0, 0.2 + i * 0.15, -0.8 + i * 0.75), (-0.10 - 0.20 * i, 0, 0))
            q.box(st if i % 2 == 0 else W.dk(st), -0.25 - 0.04 * i, -l * 0.7, -0.6, 0.5 + 0.08 * i, l * 0.75, 1.2)
            if s > 0:
                q.box(st, -0.2, -l, -0.4, 0.4, l * 0.35, 0.8)
            else:
                A.shard(q, st, (0, -l * 0.6, 0.2), (0.3, 0, 0), 0.4, 0.9)
    lock(head, wine, (0, -7.2, 2.4), (0.7, 0, 0.1), 1.0, 5.4, 0.4)
    b = body.add(Part("shell", (0, -10.6, 3.0), (0.12, 0, 0)))                      # a rolled banner over the back
    q = kid(b, (-4.6, 0, 1.2), (0, 0, -math.pi / 2))
    drum(q, wine, 1.4, 0, 9.2)
    for y in (-0.6, 2.6, 6.0, 9.0):
        drum(q, br if y in (-0.6, 9.0) else wood, 1.6, y, 0.7)
    for y in (-1.4, 9.6):
        blob(q, br, 0, y + 0.4, 0, 0.7)
    for s, (l, sd) in ((-1, (8.6, 3)), (1, (6.0, 5))):
        A.drape(b, wine, 2.8, l, 3, at=(s * 2.1, 0.8, 2.0), rx=0.05, alt=wd, t=0.35, rag=0.5, seed=sd)
    h = e["arm_r"].add(Part("hand_r", (0, 1.0, 0), (0.5, 0, 0)))                      # level when the arm goes forward
    for i in range(8):
        w = 1.0 if i % 2 else 1.15
        h.box(wood if i % 2 else dk, -w / 2, -20.0 + i * 3.65, -w / 2, w, 3.7, w)
    for i in range(6):                                                        # a red cloth wound up the shaft
        kid(h, (0, -17.4 + i * 1.9, 0), (0, 0, 0.5)).box(wine, -0.8, -0.25, -0.7, 1.6, 0.5, 1.4)
    drum(h, st, 2.2, -3.6, 0.7)                                                    # vamplate, a cone in steps
    drum(h, st, 1.7, -4.5, 1.0)
    drum(h, st, 1.2, -5.6, 1.2)
    drum(h, br, 2.4, -3.1, 0.4)
    drum(h, br, 0.9, -20.6, 1.6)
    for s in (1, -1):
        A.shard(h, st, (s * 0.8, -20.4, 0), (0, 0, s * 0.9), 0.7, 2.6)
    for y, l, w in ((-22.6, 2.2, 1.5), (-25.0, 2.6, 2.0), (-26.6, 1.8, 1.4), (-28.0, 1.6, 0.7)):
        h.box("vt_blade", -w / 2, y, -0.28, w, l, 0.56)
        h.box(W.dk("vt_blade"), -0.2, y, -0.45, 0.4, l, 0.9)
    A.shard(h, st, (0, 9.0, 0), (math.pi, 0, 0), 0.9, 2.2)
    f = h.add(Part("pennon", (0, -19.2, 0.4), (0, 0, 0)))
    for i in range(5):                                                        # what is left of the colours, folds and a torn edge
        hgt = 6.2 - i * 0.95
        q = kid(f, (0, i * 0.3, 0.2 + i * 1.9), (0, 0.16 * (-1) ** i, 0))
        q.box(wine if i % 2 else wd, -0.15, 0, 0, 0.3, hgt, 2.0)
        q.box(br, -0.22, 0, 0, 0.44, 0.4, 2.0)
        A.shard(q, wine, (0, hgt - 0.3, 1.0), (math.pi - 0.3, 0, 0), 0.7, 1.4 + (i * 3 % 4) * 0.5)
    for s in (1, -1):
        kid(f, (s * 0.25, 2.6, 2.4), (0.78, 0, 0)).box(br, -0.1, -0.8, -0.8, 0.2, 1.6, 1.6)
    for y in (0.2, 2.6, 5.0):
        f.box(wood, -0.6, y, -0.9, 1.2, 0.5, 1.2)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-0.35, 0, -0.12), (-0.5, 0, 0.1)
    return root


def caldrith():
    """Caldrith, the Crimson Vigil. Sworn sword of a throne nobody has sat on for an age. Oxblood lacquer over black mail,
    a torn standard for a cloak, a comb of iron feathers instead of a plume. The great sword is held one-handed and has
    never been put down. In the second half the lacquer splits and the ember behind it shows."""
    lac, ld, dk, dd, br, bd, wine, wd, emb, bl = "vt_lacquer", W.dk("vt_lacquer"), "vt_dark", W.dk("vt_dark"), "vt_brass", W.dk("vt_brass"), "vt_wine", W.dk("vt_wine"), "vt_ember", "vt_blade"
    root, body, head, e = W.person(17, 16.4, 9.4, 5.4, 15.6, 3.3, "vt_mail", "vt_mail", lean=0.0)
    plate_body(body, 9.4, 16.4, 5.4, lac, br, dk)
    plate_limbs(root, body, e, dk, br, 3.4, 15.6, 17, 3.8)
    for i in range(3):                                                        # layered faulds
        for s in (1, -1):
            q = kid(body, (s * (2.4 + i * 0.25), -1.6 + i * 1.9, -3.6 - i * 0.15), (-0.12, s * -0.14, s * -0.05))
            q.box(lac if i % 2 == 0 else ld, -2.1, 0, -0.5, 4.2, 2.3, 0.9, s < 0)
            q.box(br, -2.15, 1.95, -0.65, 4.3, 0.4, 1.0, s < 0)
            q.box(br, -0.3, 0.7, -0.75, 0.6, 0.6, 0.4)
            q = kid(body, (s * (4.9 + i * 0.3), -1.6 + i * 1.9, 0), (0, 0, s * -0.12))
            side_box(q, lac if i % 2 == 0 else ld, s, -0.3, 0, -3.2, 0.9, 2.3, 6.4)
            side_box(q, br, s, -0.35, 1.95, -3.3, 1.05, 0.4, 6.6)
    crest = kid(body, (0, -12.4, -4.9), (0.05, 0, 0))                                # crest on the breast: an empty throne under a flame
    crest.box(br, -1.7, -2.2, -0.2, 3.4, 4.4, 0.6)
    crest.box(dk, -1.2, -1.7, -0.45, 2.4, 3.4, 0.5)
    for s in (1, -1):
        sb(crest, br, s, 0.5, -0.8, -0.7, 0.4, 2.2, 0.4)
        kid(crest, (s * 1.7, -2.0, 0.1), (0, 0, s * 0.7)).box(br, -0.4, -1.8, -0.2, 0.8, 2.0, 0.5)
        kid(crest, (s * 1.9, -0.4, 0.1), (0, 0, s * 1.1)).box(bd, -0.4, -2.2, -0.2, 0.8, 2.4, 0.5)
    crest.box(br, -0.8, 0.2, -0.7, 1.6, 0.4, 0.4)
    A.shard(crest, emb, (0, -0.2, -0.5), (0, 0, 0), 0.6, 1.2)
    for i in range(9):                                                        # mail collar edged in lacquer points
        a = i * 2 * math.pi / 9
        q = kid(body, (math.sin(a) * 2.9, -17.0, -math.cos(a) * 2.6), (0, -a, 0))
        kid(q, (0, 0, 0), (0.22, 0, 0)).box(lac if i % 2 else ld, -1.05, -1.9, -0.4, 2.1, 2.4, 0.8)
        q.box(br, -1.0, -2.0, -0.1, 2.0, 0.4, 0.8)
    head.pivot = (0, -17.0, -0.3)
    helm(head, 1.22, dk, br, emb)
    comb = head.add(Part("mane", (0, -9.2, 0.2), (-0.1, 0, 0)))
    for i in range(6):                                                        # iron feathers, front to back, laid flat towards the neck
        q = comb.add(Part(f"plume{i}", (0, 0.3 + max(0, i - 2) * 0.9, -2.8 + i * 1.5), (-0.35 - i * 0.26, 0, 0)))
        ln = 5.0 + (2.6 if 1 <= i <= 3 else 1.0)
        q.box(br, -0.6, -0.8, -0.8, 1.2, 1.0, 1.7)
        q.box(dk, -0.35, -ln, -0.35, 0.7, ln, 0.8)
        for k in range(4):                                                    # barbs both ways along each one
            y = -ln * (0.2 + 0.2 * k)
            for sg in (1, -1):
                kid(q, (0, y, 0), (sg * 0.5, 0, 0)).box(dk if k % 2 else lac, -0.45 - 0.03 * k, -1.7, -0.5, 0.9 + 0.06 * k, 1.9, 1.0)
        A.shard(q, lac, (0, -ln + 0.3, 0), (0, 0, 0), 1.0, 2.4, br)
    for n, s in LR:
        w = head.add(Part(f"horn_{n}", (s * 3.3, -6.8, -0.6), (-0.5, 0, s * 0.75)))
        drum(w, bd, 1.1, -0.6, 0.9)
        w.box(br, -0.8, -2.2, -0.8, 1.6, 2.2, 1.6, s < 0)
        w.box(br, -0.68, -3.8, -0.68, 1.36, 1.8, 1.36, s < 0)
        for y in (-1.4, -2.4, -3.3):
            w.box(bd, -0.88, y, -0.88, 1.76, 0.3, 1.76, s < 0)
        t = w.add(Part(f"horn_{n}_tip", (0, -3.5, 0), (-0.35, 0, s * -0.5)))
        t.box(br, -0.55, -2.0, -0.55, 1.1, 2.2, 1.1, s < 0)
        q = kid(t, (0, -1.9, 0), (-0.2, 0, s * -0.3))
        q.box(br, -0.4, -1.6, -0.4, 0.8, 1.8, 0.8, s < 0)
        q.box(br, -0.2, -2.7, -0.2, 0.4, 1.2, 0.4, s < 0)
        p = body.add(Part(f"mantle_{n}", (s * 5.4, -16.2, 0), (0, 0, s * 0.16)))         # great pauldrons
        for i in range(4):
            q = kid(p, (s * (0.6 + i * 0.75), -2.0 + i * 1.45, 0), (0, 0, s * (0.10 + 0.14 * i)))
            ww, d = 5.2 - i * 0.35, 8.0 - i * 0.5
            q.box(lac if i % 2 == 0 else ld, -ww * 0.44, -0.6, -d / 2, ww, 1.7, d, s < 0)
            q.box(lac if i % 2 == 0 else ld, -ww * 0.3, -1.0, -d * 0.38, ww * 0.72, 0.7, d * 0.76, s < 0)
            side_box(q, br, s, ww * 0.56 - 0.5, 0.7, -d / 2 - 0.15, 0.7, 0.6, d + 0.3)
            for z in (-d * 0.38, d * 0.38):
                side_box(q, br, s, ww * 0.36, 0.1, z - 0.3, 0.7, 0.6, 0.6)
        for i in range(3):                                                    # a standing guard of points beside the neck
            A.shard(p, br if i == 1 else lac, (s * -0.8, -2.4, -2.2 + i * 2.2), (-0.1, 0, s * 0.25), 1.2, 3.2 + (i == 1) * 1.2, br)
        c = body.add(Part(f"coat_{n}", (s * 2.5, -16.4, 4.0), (0.1, 0, s * -0.05)))        # the standard he will not give back
        A.drape(c, wine, 5.8, 27.0, 5, at=(s * 0.2, 0, 0), rx=0.0, alt=wd, t=0.45, rag=0.22, seed=3 + s, fold=0.6)
        side_box(c, br, s, -2.7, -0.4, -0.6, 5.8, 0.9, 1.4)
        for i in range(4):                                                    # half of a device in brass thread on each side: a throne, a flame
            side_box(c, br, s, -2.5, 6.0 + i * 2.2, 0.75, 2.4 - 0.4 * (i % 2), 0.5, 0.3)
        side_box(c, br, s, -0.6, 4.4, 0.75, 0.6, 9.4, 0.3)
        for i in range(3):
            kid(c, (s * (-1.6 + i * 0.6), 4.2 - i * 0.5, 0.85), (0, 0, s * (0.4 - 0.4 * i))).box(br, -0.25, -2.6 + 0.4 * i, -0.1, 0.5, 2.6 - 0.4 * i, 0.3)
        for i in range(2):
            side_box(c, br, s, -2.6, 22.0 + i * 0.8, 0.75, 5.4, 0.3, 0.3)
        for i, (y, l) in enumerate(((-14.6, 5.0), (-9.0, 3.0))):
            q = kid(body.add(Part(f"f2_split_{n}{i}", (0, 0, 0))), (s * (2.8 - i * 0.6), y, -4.6 + i * 0.5), (0, 0, s * (0.25 - 0.4 * i)))
            q.box(emb, -0.35, 0, -0.3, 0.7, l * 0.55, 0.8)
            kid(q, (0, l * 0.5, 0), (0, 0, s * -0.5)).box(emb, -0.25, 0, -0.3, 0.5, l * 0.55, 0.7)
            kid(q, (0, l * 0.3, 0), (0, 0, s * 0.8)).box(emb, -0.2, 0, -0.25, 0.4, l * 0.45, 0.6)
        f = e[f"fore_{n}"].add(Part(f"f2_arm_{n}", (0, 0, 0)))
        kid(f, (0, 1.2, -2.6), (0, 0, 0.3)).box(emb, -0.3, 0, -0.3, 0.6, 2.4, 0.6)
        kid(f, (0.2, 3.2, -2.6), (0, 0, -0.4)).box(emb, -0.25, 0, -0.3, 0.5, 2.0, 0.6)
    fl = head.add(Part("f2_flare", (0, -8.6, 1.0)))
    for i in range(5):
        for sg in (1, 0, -1):
            lock(fl, emb, (sg * 0.5, -2.0 + i * 0.6, 0.6 + i * 1.3), (-0.4 - 0.18 * i, 0, sg * 0.25), 1.0 - 0.06 * i, 5.4 - i * 0.5 - abs(sg), 0.9, up=True)
    for side, s in LR:
        w = e[f"arm_{side}"]
        for i in range(4):                                                    # clawed gauntlet tips
            A.shard(w, br, (s * 1.7, 0.6, -1.3 + i * 0.85), (0, 0, s * 1.0), 0.6, 1.4)
        t = e[f"fore_{side}"].add(Part(f"spur_{side}", (s * 1.7, 1.0, 0.4), (0.2, 0, s * -2.4)))
        t.box(br, -0.6, 0, -0.6, 1.2, 1.6, 1.2)
        t.box(br, -0.42, 1.5, -0.42, 0.84, 1.4, 0.84)
        t.box(br, -0.22, 2.8, -0.22, 0.44, 1.2, 0.44)
    h = e["arm_r"].add(Part("hand_r", (0, 1.4, 0), (1.0, 0, 0)))
    for i in range(6):
        r = 0.6 if i % 2 else 0.72
        h.box("vt_wood" if i % 2 else dk, -r, -2.4 + i * 1.25, -r, 2 * r, 1.3, 2 * r)
    blob(h, br, 0, 5.9, 0, 1.5)
    kid(h, (0, 5.9, 0), (0, 0, 0.78)).box(emb, -0.6, -0.6, -1.7, 1.2, 1.2, 3.4)
    lock(h, wine, (0.4, 7.0, 0), (0.15, 0, 0.1), 0.9, 4.6, 0.35)
    lock(h, wd, (-0.3, 7.0, 0.3), (0.3, 0, -0.1), 0.8, 3.6, 0.35)
    for s in (1, -1):                                                         # crossguard: two arms bent up into claws
        q = kid(h, (0, -3.1, 0), (0, 0, s * -0.10))
        q.box(br, 0 if s > 0 else -2.6, -0.8, -0.95, 2.6, 1.6, 1.9, s < 0)
        q.box(br, 2.4 if s > 0 else -4.4, -0.6, -0.75, 2.0, 1.2, 1.5, s < 0)
        t = kid(q, (s * 4.0, 0.1, 0), (0, 0, s * 0.35))
        t.box(br, -0.6, -1.8, -0.65, 1.2, 2.2, 1.3)
        t.box(br, -0.35, -3.0, -0.4, 0.7, 1.4, 0.8)
    h.box(bd, -1.3, -4.6, -1.05, 2.6, 2.4, 2.1)
    kid(h, (0, -3.4, 0), (0, 0, 0.78)).box(emb, -0.7, -0.7, -1.25, 1.4, 1.4, 2.5)
    y = -4.0
    for l, w in ((6.0, 3.4), (6.4, 3.1), (6.2, 2.7), (4.2, 2.2)):
        h.box(bl, -w / 2, y - l, -0.34, w, l + 0.05, 0.68)
        h.box(W.dk(bl), -w * 0.34, y - l, -0.48, w * 0.68, l + 0.05, 0.96)
        y -= l
    h.box(bl, -0.75, y - 1.8, -0.28, 1.5, 1.9, 0.56)
    h.box(bl, -0.35, y - 3.2, -0.2, 0.7, 1.5, 0.4)
    h.box(lac, -0.4, -22.0, -0.62, 0.8, 18.0, 1.24)
    for i in range(6):                                                        # the oath, letter by letter, down the fuller
        for z in (-0.7, 0.4):
            kid(h, (0, -6.4 - i * 2.6, z), (0, 0, 0.6 * (-1) ** i)).box(br, -0.6, -0.15, 0, 1.2, 0.3, 0.3)
    for i in range(3):
        kid(h, (1.55 * (-1) ** i, -9.0 - i * 5.0, 0), (0, 0, 0.78)).box(dk, -0.35, -0.35, -0.4, 0.7, 0.7, 0.8)
    ed = h.add(Part("f2_edge", (0, 0, 0)))
    ed.box(emb, -1.9, -16.4, -0.22, 3.8, 12.0, 0.44)
    ed.box(emb, -1.6, -26.4, -0.2, 3.2, 10.2, 0.4)
    for i in range(6):
        for sg in (1, -1):
            lock(ed, emb, (sg * 1.5, -6.0 - i * 3.4, 0), (0, 0, sg * 0.7), 0.7, 1.8 + (i % 2) * 0.8, 0.35, up=True)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-0.12, 0, -0.14), (-0.22, 0, 0.12)
    return root


MOBS = [
    ("hoarkin_archer", hoarkin_archer, (128, 64), False, 8, 6),
    ("hoarkin_blade", hoarkin_blade, (128, 64), False, 8, 6),
    ("snowmaw", snowmaw, (128, 128), False, 7, 8),
    ("hravane", hravane, (128, 128), False, 5, -4),
    ("oath_hollow", oath_hollow, (128, 128), False, 8, 6),
    ("pennant_hollow", pennant_hollow, (128, 128), False, 7, 2),
    ("caldrith", caldrith, (256, 128), False, 5.2, -2),
]
