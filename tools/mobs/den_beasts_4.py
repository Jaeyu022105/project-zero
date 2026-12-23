"""The monsters of the fourth den gates (DESIGN-DOCUMENT §9g): the Hoarfrost Hold's Hoarkin Bowhand, Hoarkin Blade, Snowmaw
and Hravane; the Vacant Throne's Oath Hollow, Pennant Hollow and Caldrith.

Not run on its own: tools/mobs/wave.py imports this after den_beasts_3 and appends MOBS. Part names are the ones
WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
from den_beasts import side_box
from den_beasts_2 import LR
from mobmodel import Part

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


def tine(p, name, mat, s, x, y, z, rx, rz, ln, w):
    """One point of an antler, leaning away from the middle of the head."""
    t = p.add(Part(name, (s * x, y, z), (rx, 0, s * rz)))
    t.box(mat, -w / 2, -ln, -w / 2, w, ln, w, s < 0)
    return t


def icicle_ear(head, mat, tip, s, x, y, ln):
    """A long ear that ends in ice; it points out and a little back."""
    e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * x, y, 0.2), (0, s * -0.45, s * -0.3)))
    side_box(e, mat, s, 0, -0.9, -0.4, ln * 0.62, 1.8, 0.8)
    side_box(e, tip, s, ln * 0.55, -0.5, -0.3, ln * 0.5, 1.0, 0.6)
    return e


# ---------------------------------------------------------------- the Hoarfrost Hold

def hoarkin_head(body, y, k=1.0):
    head = body.add(Part("head", (0, y, -0.2)))
    head.box("hh_dark", -1.0, -1.6, -0.9, 2.0, 2.0, 1.8)
    head.box("hh_bark", -2.4, -7.0, -2.7, 4.8, 5.6, 4.9)
    head.box("hh_bark", -1.7, -2.0, -2.6, 3.4, 1.4, 3.0)                                    # narrow chin
    head.box("hh_dark", -2.1, -5.0, -2.9, 4.2, 1.4, 0.4)
    for s in (1, -1): side_box(head, "hh_glow", s, 0.6, -4.8, -3.1, 1.3, 0.7, 0.3)
    head.box("hh_bark", -0.4, -4.4, -3.2, 0.8, 1.7, 0.6)
    head.box("hh_down", -2.6, -7.8, -2.3, 5.2, 1.7, 5.0)
    return head


def hoarkin_archer():
    """A hunter of the Hoarkin. Bark for skin, frost needles for hair, a cloak of stiff blue leaves; the bow is a shed
    antler strung with something that hums in the cold."""
    root, body, head0, la, ra = W.biped(14, 12, 6.6, 3.6, 12, 2.0, "hh_bark", "hh_wrap", "hh_dark", 0.08)
    body.children.remove(head0)
    body.box("hh_leaf", -3.7, -12.3, -2.2, 7.4, 7.0, 4.4)
    body.box("hh_wrap", -3.5, -5.2, -2.0, 7.0, 1.4, 4.0)
    body.box("hh_silver", -0.8, -5.4, -2.3, 1.6, 1.6, 0.5)
    for i in range(4): body.box("hh_silver", -3.0 + i * 1.7, -11.0 + i * 1.6, -2.5, 1.5, 1.5, 0.4)   # strap across the chest
    head = hoarkin_head(body, -12.0)
    m = head.add(Part("mane", (0, -6.8, 1.4), (-0.5, 0, 0)))
    for i in range(5):
        x = (i - 2) * 1.05
        t = m.add(Part(f"needle{i}", (x, 0.2, 0), (-0.55 - 0.1 * (i % 2), 0, x * 0.2)))
        ln = 5.4 - abs(i - 2) * 0.7
        t.box("hh_down", -0.6, -ln, -0.4, 1.2, ln, 0.9); t.box("hh_ice", -0.35, -ln - 1.4, -0.25, 0.7, 1.6, 0.6)
    for n, s in LR:
        icicle_ear(head, "hh_bark", "hh_ice", s, 2.3, -4.2, 5.4)
        c = body.add(Part(f"coat_{n}", (s * 1.8, -11.6, 2.0), (0.16, 0, s * -0.08)))
        for r in range(4): side_box(c, "hh_cloak" if r % 2 else "hh_leaf", s, -1.9, r * 3.0, -0.2 + r * 0.12, 4.0 - r * 0.25, 3.6, 0.7)
        c.box("hh_down", -2.0, -0.8, -0.6, 4.0, 1.6, 1.4)
        k = body.add(Part(f"kilt_{n}", (s * 1.9, -4.0, -0.2), (-0.05, 0, s * -0.08)))
        side_box(k, "hh_leaf", s, -1.8, 0, -2.1, 3.5, 4.6, 4.2); side_box(k, "hh_cloak", s, -1.7, 4.0, -1.9, 3.1, 1.8, 3.8)
    q = body.add(Part("quiver", (-1.6, -9.6, 3.2), (0.1, 0, 0.42)))
    q.box("hh_wrap", -1.4, -1.6, -1.2, 2.8, 9.0, 2.4)
    for i, (x, z) in enumerate(((-0.7, -0.4), (0.4, 0.3), (0.7, -0.6))):
        q.box("hh_dark", x - 0.2, -5.4 + i * 0.5, z - 0.2, 0.4, 4.4, 0.4); q.box("hh_red", x - 0.5, -6.6 + i * 0.5, z - 0.15, 1.0, 1.8, 0.3)
    for a, s in ((la, 1), (ra, -1)):
        a.box("hh_leaf", -1.5, -1.5, -1.5, 3.0, 3.0, 3.0, s < 0)
        a.box("hh_wrap", -1.25, 5.6, -1.25, 2.5, 4.2, 2.5, s < 0)
        for z in (-0.8, 0.1): a.box("hh_dark", -0.7, 10.8, z, 1.4, 1.5, 0.6, s < 0)
    la.rot, ra.rot = (-0.5, 0, -0.1), (-0.25, 0, 0.08)
    b = la.add(Part("hand_l", (0, 11.0, -0.8), (0.5, 0, 0)))                                  # the bow: upright when the arm points ahead
    b.box("hh_wrap", -0.55, -1.4, -0.7, 1.1, 2.8, 1.4)
    for d in (1, -1):
        prev, pv = b, (0, d * 1.2, -0.2)
        for i, (ln, a) in enumerate(((4.4, 0.30), (4.0, 0.32), (3.0, -0.55))):
            seg = prev.add(Part(f"limb_{'a' if d > 0 else 'b'}{i}", pv, (d * a, 0, 0)))
            w = 1.1 - i * 0.2
            seg.box("hh_horn", -w / 2, 0 if d > 0 else -ln, -w / 2, w, ln, w)
            prev, pv = seg, (0, d * (ln - 0.2), 0)
    b.box("hh_glow", -0.12, -9.6, 3.0, 0.24, 19.2, 0.24)
    return root


def hoarkin_blade():
    """The Hoarkin who come close: no cloak, no noise, a wolf's hood and two long knives of ice that never quite melt."""
    root, body, head0, la, ra = W.biped(13, 11.4, 6.6, 3.8, 11, 2.2, "hh_dark", "hh_dark", "hh_wrap", 0.34)
    body.children.remove(head0)
    body.box("hh_leaf", -3.8, -11.8, -2.4, 7.6, 5.0, 4.8)
    body.box("hh_cloak", -3.6, -7.0, -2.2, 7.2, 3.2, 4.4)
    body.box("hh_wrap", -3.5, -3.4, -2.1, 7.0, 1.5, 4.2)
    for x in (-2.6, -0.5, 1.6): body.box("hh_claw", x, -11.4, -2.9, 0.9, 2.4, 0.7)             # a string of claws
    head = hoarkin_head(body, -11.4)
    head.rot = (-0.22, 0, 0)
    head.box("hh_wrap", -2.6, -3.4, -3.0, 5.2, 2.6, 4.4)                                      # cloth over the mouth
    h = head.add(Part("mane", (0, -6.6, 0.4), (-0.12, 0, 0)))                                  # the wolf's head worn as a hood
    h.box("hh_down", -3.0, -2.2, -2.8, 6.0, 2.8, 6.0); h.box("hh_down", -3.1, 0, 0.8, 6.2, 5.6, 2.6)
    h.box("hh_down", -1.6, -1.6, -5.4, 3.2, 1.8, 3.0); h.box("hh_claw", -0.8, -1.8, -5.9, 1.6, 1.0, 0.8)
    for s in (1, -1):
        side_box(h, "hh_claw", s, 0.8, 0, -5.2, 0.5, 1.3, 0.5); side_box(h, "hh_dark", s, 1.2, -1.8, -3.1, 0.9, 0.7, 0.5)
        w = h.add(Part(f"hood_ear_{'l' if s > 0 else 'r'}", (s * 1.9, -1.9, 0.4), (-0.15, 0, s * 0.22)))
        w.box("hh_down", -0.9, -2.6, -0.4, 1.8, 2.8, 0.9)
        icicle_ear(head, "hh_bark", "hh_ice", s, 2.8, -4.0, 4.6)
    for n, s in LR:
        k = body.add(Part(f"kilt_{n}", (s * 1.9, -2.2, 0), (0.0, 0, s * -0.1)))
        side_box(k, "hh_down", s, -1.9, 0, -2.3, 3.8, 3.4, 4.6); side_box(k, "hh_cloak", s, -1.6, 2.8, -1.9, 3.1, 2.4, 3.8)
    for a, s in ((la, 1), (ra, -1)):
        a.box("hh_down", -1.9, -1.7, -1.9, 3.8, 3.0, 3.8, s < 0)
        a.box("hh_bark", -1.0, 2.0, -1.2, 2.0, 3.4, 2.4, s < 0)
        a.box("hh_wrap", -1.35, 5.6, -1.35, 2.7, 3.8, 2.7, s < 0)
        a.box("hh_dark", -1.0, 9.6, -1.0, 2.0, 1.4, 2.0, s < 0)
        k = a.add(Part(f"hand_{'l' if s > 0 else 'r'}", (0, 10.4, -0.4), (1.25, 0, s * -0.12)))
        k.box("hh_wrap", -0.45, -1.4, -0.45, 0.9, 3.2, 0.9); k.box("hh_silver", -1.1, -1.9, -0.6, 2.2, 0.7, 1.2)
        k.box("hh_ice", -0.8, -7.6, -0.3, 1.6, 5.8, 0.6, s < 0); k.box("hh_ice", -0.5, -10.2, -0.25, 1.0, 2.8, 0.5, s < 0)
        k.box("hh_glow", -0.2, -8.8, -0.4, 0.4, 6.8, 0.8)
    la.rot, ra.rot = (-0.65, 0, -0.32), (-0.65, 0, 0.32)
    return root


def snowmaw():
    """The bear the Hoarkin ride out with when the hunt is large. Hump and shoulders are one drift of snow, the jaw is wide
    enough for a door, and ice has grown through its back where riders used to sit."""
    root = Part("root")
    body = root.add(Part("body", (0, 8.5, 0)))
    body.box("hh_down", -7.4, -8.0, -10.0, 14.8, 13.6, 12.0)
    body.box("hh_down", -6.6, -6.4, 1.6, 13.2, 11.4, 10.4)
    body.box("hh_bark", -5.4, 4.6, -8.6, 10.8, 1.6, 18.0)
    hump = body.add(Part("shell", (0, -7.4, -4.4), (0.08, 0, 0)))
    hump.box("hh_down", -5.6, -3.4, -4.6, 11.2, 4.2, 9.4); hump.box("hh_down", -3.8, -5.0, -3.2, 7.6, 2.0, 6.4)
    for i, (x, z, ln, w, rx, rz) in enumerate(((0, -1.6, 7.6, 2.4, -0.3, 0), (-3.0, 0.4, 5.6, 2.0, -0.4, -0.45), (3.0, 0.6, 6.2, 2.0, -0.45, 0.42), (-1.2, 4.0, 6.0, 2.0, -0.7, -0.15), (1.8, 5.2, 4.6, 1.7, -0.8, 0.25), (0, 8.4, 4.2, 1.6, -0.9, 0))):
        c = hump.add(Part(f"shard{i}", (x, -3.6 + max(0, z) * 0.35, z), (rx, 0, rz)))
        c.box("hh_ice", -w / 2, -ln, -w / 2, w, ln, w); c.box("hh_glow", -w / 4, -ln - 1.2, -w / 4, w / 2, 2.2, w / 2)
    for s in (1, -1):                                                                        # what is left of the harness
        side_box(body, "hh_wrap", s, 7.1, -6.0, -2.4, 0.8, 11.0, 1.8); side_box(body, "hh_silver", s, 7.4, -1.6, -2.9, 0.9, 2.6, 2.8)
    body.box("hh_wrap", -7.7, 5.0, -2.4, 15.4, 0.9, 1.8)
    neck = body.add(Part("neck", (0, -2.6, -9.0), (0.18, 0, 0)))
    neck.box("hh_down", -5.0, -4.6, -5.0, 10.0, 9.4, 6.4)
    head = neck.add(Part("head", (0, 0, -4.4), (0.0, 0, 0)))
    head.box("hh_down", -4.4, -4.6, -5.8, 8.8, 7.4, 6.6)
    head.box("hh_down", -2.6, -1.4, -10.4, 5.2, 3.4, 5.0)
    head.box("hh_claw", -1.4, -1.9, -11.0, 2.8, 1.7, 1.2)
    head.box("hh_dark", -3.2, -2.8, -6.1, 6.4, 1.2, 0.6)
    for s in (1, -1):
        side_box(head, "hh_glow", s, 1.5, -2.6, -6.35, 1.4, 0.8, 0.4)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 3.4, -4.2, -1.6), (-0.1, 0, s * 0.35)))
        e.box("hh_down", -1.5, -2.2, -0.6, 3.0, 2.6, 1.4); e.box("hh_maw", -0.9, -1.6, -0.8, 1.8, 1.6, 0.4)
        side_box(head, "hh_ice", s, 1.7, 1.4, -9.9, 0.9, 3.2, 0.9)                              # fangs of ice
        for q in range(3): side_box(head, "hh_silver", s, 1.8, 1.6, -8.4 + q * 1.4, 0.6, 1.2, 0.8)
        for q in range(2): side_box(neck, "hh_down", s, 4.4, -2.0 + q * 3.2, -3.8 + q, 1.6, 4.6, 4.0)
    jaw = head.add(Part("jaw", (0, 2.2, -3.4), (0.22, 0, 0)))
    jaw.box("hh_down", -2.5, 0, -6.2, 5.0, 2.0, 7.0); jaw.box("hh_maw", -1.9, -0.5, -5.8, 3.8, 0.7, 6.0)
    for s in (1, -1): side_box(jaw, "hh_ice", s, 1.4, -2.4, -5.9, 0.8, 2.6, 0.8)
    for name, s, z in (("fl", 1, -6.4), ("fr", -1, -6.4), ("bl", 1, 8.0), ("br", -1, 8.0)):
        fr = z < 0
        lg = root.add(Part(f"leg_{name}", (s * 5.0, 11.4, z)))
        lg.box("hh_down", -2.8, -3.4, -2.9, 5.6, 9.4, 6.0, s < 0)
        lg.box("hh_bark", -2.3, 5.4, -2.3, 4.6, 5.4, 4.8, s < 0)
        lg.box("hh_down", -2.9, 9.4, -3.6, 5.8, 3.2, 6.8, s < 0)
        for q in range(4): lg.box("hh_claw", -2.6 + q * 1.4, 10.6, -5.6 if fr else -5.0, 0.9, 2.0, 2.4, s < 0)
        if fr: side_box(lg, "hh_ice", s, 2.2, -2.8, -1.2, 1.4, 5.0, 2.4)
    t = body.add(Part("tail1", (0, -2.4, 11.6), (-0.5, 0, 0)))
    t.box("hh_down", -1.8, -1.4, 0, 3.6, 3.2, 3.2)
    return root


def hravane():
    """Hravane, the First Frost. The oldest tree of the wood got up one winter and called itself their king: bark skin,
    a crown of antlers hung with ice, one arm a long branch he fights with. When half of him is broken off, what shines
    inside comes out."""
    root, body, head, la, ra = W.biped(17, 17, 8.4, 4.8, 17, 2.8, "hh_bark", "hh_dark", "hh_dark", 0.05)
    body.box("hh_dark", -3.0, -15.6, -2.7, 6.0, 12.6, 0.8)                                     # hollow trunk
    for i in range(5): body.box("hh_bark", -3.4 + (i % 2) * 0.4, -14.6 + i * 2.5, -3.2, 6.4, 1.0, 0.9)   # ribs of bark over it
    core = body.add(Part("core", (0, -9.6, -2.5)))
    core.box("hh_glow", -1.3, -1.9, -0.6, 2.6, 3.8, 0.8)
    body.box("hh_silver", -4.6, -3.0, -2.9, 9.2, 1.4, 5.8); body.box("hh_red", -0.9, -3.3, -3.3, 1.8, 2.0, 0.7)
    for n, s in LR:                                                                          # shoulders: drifts, frost feathers, dead leaves
        m = body.add(Part(f"mantle_{n}", (s * 4.2, -16.2, 0.2), (0, 0, s * 0.12)))
        side_box(m, "hh_down", s, -2.0, -2.0, -3.4, 6.0, 3.6, 6.8); side_box(m, "hh_down", s, -1.0, -3.2, -2.2, 3.6, 1.6, 4.6)
        for i in range(3):
            f = m.add(Part(f"mantle_{n}_p{i}", (s * (2.2 + i * 0.4), -1.6, 2.2 - i * 2.0), (-0.35 + i * 0.3, 0, s * (0.8 + 0.12 * i))))
            f.box("hh_leaf", -1.1, -6.4 + i, -0.35, 2.2, 6.4 - i, 0.8); f.box("hh_ice", -0.6, -8.0 + i, -0.25, 1.2, 2.0, 0.6)
        c = body.add(Part(f"coat_{n}", (s * 2.2, -15.6, 2.8), (0.14, 0, s * -0.07)))
        for r in range(8): side_box(c, ("hh_cloak", "hh_leaf")[r % 2], s, -2.4 - r * 0.05, r * 3.3, -0.3 + r * 0.14, 5.0 + r * 0.22, 3.9, 0.8)
        for q in range(3): side_box(c, "hh_ice", s, -2.0 + q * 1.9, 26.6, 0.8, 0.9, 2.6 + (q % 2) * 1.4, 0.7)
        k = body.add(Part(f"kilt_{n}", (s * 2.3, -1.8, -0.3), (-0.04, 0, s * -0.08)))
        side_box(k, "hh_cloak", s, -2.3, 0, -2.9, 4.6, 9.4, 5.6); side_box(k, "hh_leaf", s, -2.4, 8.6, -3.0, 4.6, 2.4, 5.8)
    body.box("hh_down", -3.4, -18.2, -2.8, 6.8, 2.4, 6.2)
    head.pivot = (0, -17.4, -0.6)
    head.box("hh_bark", -1.3, -2.4, -1.2, 2.6, 3.0, 2.4)
    head.box("hh_bark", -2.7, -9.0, -3.0, 5.4, 7.0, 5.4)
    head.box("hh_dark", -2.3, -6.6, -3.2, 4.6, 1.7, 0.5)
    for s in (1, -1): side_box(head, "hh_glow", s, 0.6, -6.3, -3.4, 1.5, 0.9, 0.3)
    head.box("hh_bark", -0.45, -5.8, -3.6, 0.9, 2.2, 0.8)
    head.box("hh_silver", -3.0, -8.6, -3.3, 6.0, 1.1, 6.0)
    jaw = head.add(Part("jaw", (0, -2.8, -0.8), (0.05, 0, 0)))
    jaw.box("hh_bark", -2.0, 0, -2.4, 4.0, 1.4, 3.4)
    for x, ln in ((-1.5, 3.4), (-0.5, 5.6), (0.6, 4.6), (1.4, 2.8)): jaw.box("hh_ice", x - 0.4, 1.0, -2.6, 0.9, ln, 0.9)   # a beard of icicles
    hair = head.add(Part("mane", (0, -8.0, 2.0), (0.14, 0, 0)))
    for i, x in enumerate((-2.2, -1.0, 0.2, 1.4)): hair.box("hh_down", x, 0, -0.2 + (i % 2) * 0.3, 1.2, 11.0 + (i * 5 % 4), 1.0)
    for n, s in LR:
        icicle_ear(head, "hh_bark", "hh_ice", s, 2.6, -5.6, 6.6)
        a = tine(head, f"antler_{n}", "hh_horn", s, 1.9, -8.6, -0.6, -0.12, 0.62, 5.6, 1.5)
        b = a.add(Part(f"antler_{n}_b", (0, -5.3, 0), (-0.1, 0, s * -0.5)))
        b.box("hh_horn", -0.65, -6.4, -0.65, 1.3, 6.4, 1.3, s < 0)
        t = b.add(Part(f"antler_{n}_c", (0, -6.1, 0), (0.1, 0, s * 0.3)))
        t.box("hh_horn", -0.5, -4.6, -0.5, 1.0, 4.6, 1.0, s < 0); t.box("hh_ice", -0.35, -6.2, -0.35, 0.7, 1.8, 0.7, s < 0)
        for i, (par, y, r, ln) in enumerate(((a, -3.0, 0.75, 3.4), (b, -1.8, 0.8, 4.2), (b, -4.4, 0.85, 3.4))):
            q = par.add(Part(f"antler_{n}_t{i}", (s * 0.3, y, -0.2), (-0.35, 0, s * r)))
            q.box("hh_horn", -0.45, -ln, -0.45, 0.9, ln, 0.9, s < 0); q.box("hh_ice", -0.3, -ln - 1.2, -0.3, 0.6, 1.4, 0.6, s < 0)
        for i, y in enumerate((-2.2, -4.8)): b.box("hh_ice", -0.3, y, -0.9, 0.5, 2.6 - i * 0.6, 0.5, s < 0)
    g = head.add(Part("f2_halo", (0, -12.6, 1.8)))                                            # second half: the light gets out
    for i in range(9):
        a = (i - 4) * 0.36
        r = g.add(Part(f"f2_ray{i}", (0, 0, 0), (0, 0, a)))
        r.box("hh_glow", -0.35, -11.0 - (i % 2) * 2.4, -0.2, 0.7, 4.0 + (i % 2) * 2.0, 0.4)
    for i, (x, y, w) in enumerate(((-2.8, -13.6, 0.5), (1.6, -12.0, 0.6), (-1.6, -6.4, 0.5))):
        body.add(Part(f"f2_crack{i}", (0, 0, 0))).box("hh_glow", x, y, -3.35, w, 4.4, 0.4)
    la.box("hh_leaf", -1.9, -1.0, -1.9, 3.8, 4.4, 3.8)
    la.box("hh_silver", -1.7, 9.2, -1.7, 3.4, 1.4, 3.4)
    for i, x in enumerate((-1.2, -0.3, 0.6)): la.box("hh_dark", x, 15.6, -0.9 + (i % 2) * 0.3, 0.7, 4.0 - (i % 2) * 0.6, 0.8)
    la.box("hh_dark", -1.5, 14.8, -1.6, 0.8, 2.6, 0.9)
    ra.box("hh_leaf", -1.9, -1.0, -1.9, 3.8, 4.4, 3.8, True)                                  # the right arm grows into a spear of wood and ice
    ra.box("hh_dark", -1.7, 8.0, -1.7, 3.4, 5.0, 3.4, True)
    h = ra.add(Part("hand_r", (0, 15.6, 0), (0.7, 0, 0)))
    h.box("hh_dark", -1.2, -1.6, -1.2, 2.4, 6.0, 2.4)
    h.box("hh_bark", -0.9, 4.0, -0.9, 1.8, 7.0, 1.8)
    h.box("hh_ice", -1.4, 10.4, -0.5, 2.8, 7.0, 1.0); h.box("hh_ice", -0.9, 17.0, -0.4, 1.8, 4.2, 0.8); h.box("hh_ice", -0.4, 21.0, -0.3, 0.8, 2.6, 0.6)
    h.box("hh_glow", -0.3, 9.4, -0.7, 0.6, 10.4, 1.4)
    for i, (y, s, r) in enumerate(((3.0, 1, 2.3), (6.4, -1, 2.2), (9.0, 1, 2.4))):
        q = h.add(Part(f"twig{i}", (s * 0.6, y, 0), (0.2, 0, s * -(3.14 - r))))
        q.box("hh_horn", -0.4, 0, -0.4, 0.8, 4.2, 0.8); q.box("hh_ice", -0.25, 4.0, -0.25, 0.5, 1.5, 0.5)
    la.rot, ra.rot = (-0.22, 0, -0.2), (-0.42, 0, 0.14)
    return root


# ---------------------------------------------------------------- the Vacant Throne

def helm(head, k, plate, trim, glow):
    """A closed helm with nobody in it, only a light behind the slit."""
    head.box("vt_mail", -1.8 * k, -1.8 * k, -1.7 * k, 3.6 * k, 2.4 * k, 3.4 * k)
    head.box("vt_dark", -2.5 * k, -7.0 * k, -2.6 * k, 5.0 * k, 5.8 * k, 5.0 * k)
    head.box(plate, -2.9 * k, -7.6 * k, -2.9 * k, 5.8 * k, 2.8 * k, 5.8 * k)
    head.box(plate, -2.9 * k, -4.8 * k, -0.9 * k, 5.8 * k, 3.8 * k, 3.8 * k)
    visor = head.add(Part("jaw", (0, -4.0 * k, -1.2 * k), (0.0, 0, 0)))
    visor.box(plate, -2.7 * k, 0, -2.1 * k, 5.4 * k, 2.9 * k, 2.2 * k)
    visor.box(plate, -0.8 * k, 0.1 * k, -2.9 * k, 1.6 * k, 2.5 * k, 1.0 * k)
    for i in range(3):
        for s in (1, -1): side_box(visor, "vt_dark", s, 1.3 * k, (0.7 + i * 0.7) * k, -2.25 * k, 0.9 * k, 0.35 * k, 0.3 * k)
    head.box(glow, -2.2 * k, -4.85 * k, -2.75 * k, 4.4 * k, 0.75 * k, 0.3 * k)
    head.box(trim, -0.5 * k, -8.0 * k, -3.1 * k, 1.0 * k, 3.4 * k, 6.2 * k)
    for s in (1, -1): side_box(head, trim, s, 2.6 * k, -5.0 * k, -1.2 * k, 0.7 * k, 1.5 * k, 1.5 * k)


def plate_body(body, w, th, td, plate, trim, cloth):
    body.box(plate, -w / 2 - 0.5, -th - 0.3, -td / 2 - 0.7, w + 1.0, th * 0.52, td + 1.4)
    body.box(plate, -w / 2 + 0.2, -th * 0.5, -td / 2 - 0.4, w - 0.4, th * 0.18, td + 0.8)
    body.box(plate, -w / 2 + 0.5, -th * 0.33, -td / 2 - 0.3, w - 1.0, th * 0.16, td + 0.6)
    body.box(trim, -0.6, -th, -td / 2 - 1.1, 1.2, th * 0.5, 0.6)
    body.box("vt_wood", -w / 2 - 0.2, -th * 0.17, -td / 2 - 0.5, w + 0.4, 1.5, td + 1.0)
    body.box(trim, -1.1, -th * 0.17 - 0.2, -td / 2 - 0.9, 2.2, 1.9, 0.7)
    t = body.add(Part("tabard", (0, -th * 0.12, -td / 2 - 0.4), (-0.05, 0, 0)))
    t.box(cloth, -1.9, 0, -0.25, 3.8, 6.8, 0.5)
    t.box(cloth, -1.9, 6.6, -0.25, 1.4, 1.6, 0.5); t.box(cloth, 0.5, 6.6, -0.25, 1.4, 1.0, 0.5)
    b = body.add(Part("kilt_b", (0, -th * 0.12, td / 2 + 0.3), (0.08, 0, 0)))
    b.box(cloth, -w / 2 + 0.6, 0, -0.25, w - 1.2, 7.4, 0.5)


def plate_limbs(root, la, ra, plate, trim, aw, arm, leg, lw):
    for a, s in ((la, 1), (ra, -1)):
        side_box(a, plate, s, -aw / 2 - 0.5, -2.0, -aw / 2 - 0.9, aw + 1.7, 2.4, aw + 1.8)
        side_box(a, plate, s, -aw / 2 - 0.2, 0.3, -aw / 2 - 0.6, aw + 1.0, 1.7, aw + 1.2)
        side_box(a, trim, s, -aw / 2 - 0.5, 0.1, -aw / 2 - 1.0, aw + 1.8, 0.5, aw + 2.0)
        a.box(trim, -aw / 2 - 0.35, arm * 0.42, -aw / 2 - 0.35, aw + 0.7, 1.3, aw + 0.7, s < 0)
        a.box(plate, -aw / 2 - 0.4, arm * 0.54, -aw / 2 - 0.4, aw + 0.8, arm * 0.30, aw + 0.8, s < 0)
        a.box("vt_dark", -aw / 2 - 0.1, arm * 0.84, -aw / 2 - 0.1, aw + 0.2, arm * 0.17, aw + 0.2, s < 0)
    for lg in root.children:
        if not lg.name.startswith("leg_"): continue
        s = 1 if lg.name.endswith("l") else -1
        lg.box(plate, -lw / 2 - 0.4, 1.6, -lw / 2 - 0.6, lw + 0.8, leg * 0.28, lw + 0.9, s < 0)
        lg.box(trim, -lw / 2 - 0.5, leg * 0.45, -lw / 2 - 1.0, lw + 1.0, 1.5, lw + 1.2, s < 0)
        lg.box(plate, -lw / 2 - 0.4, leg * 0.56, -lw / 2 - 0.6, lw + 0.8, leg * 0.36, lw + 1.0, s < 0)


def longsword(p, ln, w, blade, guard, glow=None):
    """Point up from the hand (y goes down)."""
    p.box("vt_wood", -0.45, -1.6, -0.45, 0.9, 4.2, 0.9); p.box(guard, -0.8, 2.4, -0.8, 1.6, 1.4, 1.6)
    p.box(guard, -w * 1.5, -2.5, -0.6, w * 3, 1.0, 1.2)
    p.box(blade, -w / 2, -2.4 - ln, -0.3, w, ln, 0.6); p.box(blade, -w / 3.4, -4.4 - ln, -0.25, w / 1.7, 2.1, 0.5)
    p.box(glow or "vt_dark", -0.2, -1.8 - ln * 0.8, -0.4, 0.4, ln * 0.7, 0.8)


def oath_hollow():
    """A knight of the vigil. The oath was to stand until relieved; nobody came. Sword, shield, and a grey light in an
    empty helm."""
    root, body, head, la, ra = W.biped(12.4, 12, 7.2, 4.0, 11.4, 2.6, "vt_mail", "vt_mail", "vt_dark", 0.02)
    plate_body(body, 7.2, 12, 4.0, "vt_steel", "vt_brass", "vt_wine")
    plate_limbs(root, la, ra, "vt_steel", "vt_brass", 2.6, 11.4, 12.4, 3.0)
    helm(head, 1.0, "vt_steel", "vt_brass", "vt_pale")
    pl = head.add(Part("mane", (0, -7.8, 1.6), (-0.7, 0, 0)))
    for i in range(3): pl.box("vt_wine", -0.6, -4.4 + i * 0.4, 0.2 + i * 1.3, 1.2, 4.6 - i * 0.7, 1.4)
    c = body.add(Part("coat_l", (0, -11.6, 2.6), (0.12, 0, 0)))
    c.box("vt_wine", -3.6, 0, -0.25, 7.2, 13.0, 0.5)
    for i, x in enumerate((-3.6, -1.4, 1.2)): c.box("vt_wine", x, 12.8, -0.25, 1.7, 2.4 - i * 0.6, 0.5)
    sh = la.add(Part("hand_l", (1.7, 8.6, -0.8), (0.42, 0, 0.0)))
    sh.box("vt_steel", 0, -5.6, -4.2, 0.9, 8.0, 8.4); sh.box("vt_steel", 0, 2.2, -3.0, 0.9, 2.6, 6.0); sh.box("vt_steel", 0, 4.6, -1.4, 0.9, 1.8, 2.8)
    sh.box("vt_wine", 0.75, -4.6, -3.2, 0.4, 6.8, 6.4); sh.box("vt_brass", 0.9, -5.6, -0.5, 0.5, 10.4, 1.0); sh.box("vt_brass", 0.9, -1.8, -4.2, 0.5, 1.0, 8.4)
    longsword(ra.add(Part("hand_r", (0, 10.8, -0.6), (1.15, 0, 0))), 12.5, 1.5, "vt_blade", "vt_brass")
    la.rot, ra.rot = (-0.42, 0, -0.06), (-0.3, 0, 0.08)
    return root


def pennant_hollow():
    """The one who carried the colours. Lighter plate, no shield, a lance as long as two men with what is left of the
    banner on it. It walks as if a horse were still under it."""
    root, body, head, la, ra = W.biped(13.4, 11.6, 6.6, 3.8, 11.8, 2.3, "vt_mail", "vt_mail", "vt_dark", 0.1)
    plate_body(body, 6.6, 11.6, 3.8, "vt_dark", "vt_steel", "vt_wine")
    plate_limbs(root, la, ra, "vt_dark", "vt_steel", 2.3, 11.8, 13.4, 2.7)
    helm(head, 0.94, "vt_dark", "vt_steel", "vt_pale")
    for n, s in LR:                                                                          # wings on the helm, one of them broken
        w = head.add(Part(f"helm_wing_{n}", (s * 2.8, -5.6, 0.4), (-0.35, 0, s * 0.42)))
        for i in range(3): w.box("vt_steel", -0.3, -(5.4 if s > 0 else 2.6) + i * 1.1, i * 1.2 - 0.6, 0.6, (5.2 if s > 0 else 2.6) - i * 1.1, 1.3)
    b = body.add(Part("shell", (0, -10.6, 2.4), (0.12, 0, 0)))                                 # a rolled banner over the back
    b.box("vt_wine", -4.6, -1.4, 0, 9.2, 2.8, 2.6); b.box("vt_brass", -5.0, -1.0, 0.4, 0.8, 2.0, 1.8); b.box("vt_brass", 4.2, -1.0, 0.4, 0.8, 2.0, 1.8)
    b.box("vt_wine", -3.4, 1.0, 0.8, 2.6, 7.4, 0.4); b.box("vt_wine", 0.6, 1.0, 1.0, 2.4, 5.2, 0.4)
    h = ra.add(Part("hand_r", (0, 11.0, -0.4), (0.5, 0, 0)))                                   # level when the arm goes forward
    h.box("vt_wood", -0.5, -20.0, -0.5, 1.0, 29.0, 1.0)
    h.box("vt_steel", -1.5, -4.2, -1.5, 3.0, 1.6, 3.0); h.box("vt_steel", -1.0, -5.6, -1.0, 2.0, 1.6, 2.0)
    h.box("vt_blade", -0.9, -24.6, -0.35, 1.8, 5.0, 0.7); h.box("vt_blade", -0.5, -27.0, -0.25, 1.0, 2.6, 0.5); h.box("vt_brass", -0.8, -20.4, -0.8, 1.6, 1.2, 1.6)
    f = h.add(Part("pennon", (0, -19.2, 0.4), (0, 0, 0)))
    for i in range(4): f.box("vt_wine", -0.15, i * 0.3, 0.2 + i * 2.4, 0.3, 5.6 - i * 1.1, 2.5)
    la.rot, ra.rot = (-0.35, 0, -0.12), (-0.5, 0, 0.1)
    return root


def caldrith():
    """Caldrith, the Crimson Vigil. Sworn sword of a throne nobody has sat on for an age. Oxblood lacquer over black mail,
    a torn standard for a cloak, a comb of iron feathers instead of a plume. The great sword is held one-handed and has
    never been put down. In the second half the lacquer splits and the ember behind it shows."""
    root, body, head, la, ra = W.biped(17, 16.4, 9.4, 5.4, 15.6, 3.5, "vt_mail", "vt_mail", "vt_dark", 0.0)
    plate_body(body, 9.4, 16.4, 5.4, "vt_lacquer", "vt_brass", "vt_dark")
    plate_limbs(root, la, ra, "vt_dark", "vt_brass", 3.5, 15.6, 17, 3.9)
    for i in range(3):                                                                       # layered faulds
        for s in (1, -1): side_box(body, "vt_lacquer", s, 1.4 + i * 0.4, -1.4 + i * 2.0, -3.4 - i * 0.1, 4.0, 2.4, 6.8 + i * 0.2)
    body.box("vt_brass", -2.0, -15.4, -4.1, 4.0, 4.4, 0.6); body.box("vt_dark", -1.2, -14.8, -4.3, 2.4, 3.2, 0.4)
    body.box("vt_mail", -3.4, -17.8, -2.9, 6.8, 2.2, 5.8)
    head.pivot = (0, -17.0, -0.3)
    helm(head, 1.22, "vt_dark", "vt_brass", "vt_ember")
    comb = head.add(Part("mane", (0, -9.2, 0.2), (-0.1, 0, 0)))
    for i in range(6):                                                                       # iron feathers, front to back, laid flat towards the neck
        q = comb.add(Part(f"plume{i}", (0, 0.3 + max(0, i - 2) * 0.9, -2.8 + i * 1.5), (-0.35 - i * 0.26, 0, 0)))
        ln = 5.0 + (2.6 if 1 <= i <= 3 else 1.0)
        q.box("vt_dark", -0.4, -ln, -0.7, 0.8, ln, 1.6); q.box("vt_lacquer", -0.55, -ln - 1.2, -0.45, 1.1, 2.8, 1.1)
    for n, s in LR:
        w = head.add(Part(f"horn_{n}", (s * 3.3, -6.8, -0.6), (-0.5, 0, s * 0.75)))
        w.box("vt_brass", -0.8, -3.8, -0.8, 1.6, 4.0, 1.6, s < 0)
        t = w.add(Part(f"horn_{n}_tip", (0, -3.5, 0), (-0.35, 0, s * -0.5)))
        t.box("vt_brass", -0.5, -3.8, -0.5, 1.0, 3.9, 1.0, s < 0)
        p = body.add(Part(f"mantle_{n}", (s * 5.4, -16.2, 0), (0, 0, s * 0.16)))                # great pauldrons
        for i in range(3): side_box(p, "vt_lacquer", s, -1.2 + i * 1.0, -2.4 + i * 1.7, -3.9 + i * 0.3, 5.4 - i * 0.3, 2.2, 7.8 - i * 0.6)
        side_box(p, "vt_brass", s, -1.3, -2.8, -4.1, 5.0, 0.7, 8.2); side_box(p, "vt_brass", s, 1.8, -4.4, -0.8, 1.2, 2.0, 1.6)
        c = body.add(Part(f"coat_{n}", (s * 2.5, -16.4, 3.6), (0.1, 0, s * -0.05)))             # the standard he will not give back
        side_box(c, "vt_wine", s, -2.6, 0, -0.3, 5.6, 25.0, 0.6)
        side_box(c, "vt_brass", s, -2.6, 0.2, -0.45, 5.6, 0.8, 0.9)
        side_box(c, "vt_brass", s, -2.5, 8.0, 0.2, 2.6, 0.8, 0.3); side_box(c, "vt_brass", s, -2.5, 5.4, 0.2, 0.8, 6.0, 0.3)
        for i, x in enumerate((-2.6, -0.6, 1.4)): side_box(c, "vt_wine", s, x, 24.8, -0.3, 1.5, 3.8 - (i * 7 % 3) * 1.1 + (s > 0), 0.6)
        for i, (y, h) in enumerate(((-14.6, 5.0), (-9.0, 3.0))):
            body.add(Part(f"f2_split_{n}{i}", (0, 0, 0))).box("vt_ember", s * (2.6 - i * 0.6) - 0.3, y, -3.75 + i * 0.4, 0.6, h, 0.4)
        a = la if s > 0 else ra
        a.add(Part(f"f2_arm_{n}", (0, 0, 0))).box("vt_ember", -0.4, 8.6, -2.5, 0.8, 4.0, 0.4)
    fl = head.add(Part("f2_flare", (0, -8.6, 1.0)))
    for i in range(4): fl.box("vt_ember", -0.5, -7.0 + i * 1.5, 1.0 + i * 1.7, 1.0, 4.6 - i * 0.6, 1.2)
    for a, s in ((la, 1), (ra, -1)):
        for i in range(3): a.box("vt_dark", -1.5 + i * 1.05, 15.6, -1.3, 0.85, 1.7, 2.4, s < 0)
        t = a.add(Part(f"spur_{'l' if s > 0 else 'r'}", (s * 1.9, 9.4, 0.4), (0.2, 0, s * -2.4)))
        t.box("vt_brass", -0.5, 0, -0.5, 1.0, 3.2, 1.0)
    h = ra.add(Part("hand_r", (0, 15.4, -0.8), (1.0, 0, 0)))
    h.box("vt_wood", -0.65, -2.4, -0.65, 1.3, 7.4, 1.3); h.box("vt_brass", -1.2, 4.8, -1.2, 2.4, 2.2, 2.4)
    h.box("vt_brass", -4.4, -3.8, -0.9, 8.8, 1.5, 1.8)
    for s in (1, -1): side_box(h, "vt_brass", s, 3.6, -5.6, -0.7, 1.2, 2.2, 1.4)
    h.box("vt_blade", -1.6, -24.6, -0.45, 3.2, 21.0, 0.9); h.box("vt_blade", -1.1, -27.4, -0.4, 2.2, 3.0, 0.8); h.box("vt_blade", -0.5, -29.6, -0.3, 1.0, 2.4, 0.6)
    h.box("vt_lacquer", -0.5, -22.0, -0.6, 1.0, 18.0, 1.2)
    h.add(Part("f2_edge", (0, 0, 0))).box("vt_ember", -1.9, -25.0, -0.25, 3.8, 20.6, 0.5)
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
