"""The den gates' monsters (DESIGN-DOCUMENT §9d "Den gates"): the Amberjaw ants and their queen and heir, the
Webstalker and the Pale Weaver, the Mire Adder and the Ringed Coil, the orc War Drummer and Highcaller.

Not run on its own: tools/mobs/wave.py imports this after myth_beasts and appends MOBS, so these models land in
WaveLayers.java and are animated by WaveModel (part names: body, neck, head, jaw, claw_* for mandibles, leg_*,
arm_*, wing_*, tailN for abdomens, segN for snake bodies, ear_* for antennae).
"""
from __future__ import annotations

import math

import wave as W
from mobmodel import Part

W.MATS.update({
    # Amberjaws: burnt-umber chitin with amber between the plates
    "aj_chitin": ((132, 70, 40), (190, 116, 66), (72, 36, 26), "shell_plate", False),
    "aj_dark": ((84, 40, 34), (134, 72, 56), (42, 20, 20), "shell_plate", False),
    "aj_red": ((116, 46, 30), (170, 80, 46), (66, 24, 18), "shell_plate", False),
    "aj_joint": ((176, 116, 54), (214, 160, 88), (120, 74, 32), "bands", False),
    "aj_amber": ((255, 172, 48), (255, 226, 140), (214, 116, 20), "flame", True),
    "aj_acid": ((190, 226, 70), (236, 255, 160), (120, 160, 30), "slime", True),
    "aj_jaw": ((206, 176, 120), (240, 220, 176), (140, 108, 64), "bone", False),
    "aj_eye": ((30, 24, 28), (120, 96, 90), (14, 10, 12), "eye", False),
    "aj_wing": ((214, 178, 120), (246, 224, 176), (150, 112, 66), "wing", False),
    # Ossara: near-black plates, honey belly
    "os_plate": ((88, 46, 50), (142, 84, 80), (44, 20, 26), "shell_plate", False),
    "os_belly": ((206, 142, 74), (244, 194, 120), (142, 86, 40), "bands", False),
    "os_crown": ((226, 192, 128), (252, 232, 186), (160, 120, 70), "bone", False),
    # Veyrax: ivory shell just out of the egg, amber still wet in the seams
    "vx_shell": ((222, 208, 186), (252, 244, 228), (156, 138, 116), "shell_plate", False),
    "vx_under": ((70, 50, 54), (106, 80, 82), (38, 26, 30), "bands", False),
    "vx_blade": ((248, 226, 170), (255, 250, 226), (186, 146, 84), "bone", False),
    # Webstalker and Velmira
    "ws_fur": ((62, 58, 74), (98, 92, 112), (34, 32, 42), "fur", False),
    "ws_band": ((150, 140, 158), (190, 182, 196), (98, 90, 108), "fur", False),
    "ws_eye": ((120, 255, 226), (226, 255, 248), (50, 190, 164), "eye", True),
    "vl_pale": ((206, 200, 208), (238, 234, 240), (148, 140, 154), "fur", False),
    "vl_plate": ((120, 104, 128), (164, 148, 172), (74, 62, 82), "shell_plate", False),
    "vl_silk": ((226, 232, 238), (252, 254, 255), (176, 184, 196), "cloth", False),
    "vl_glow": ((150, 220, 255), (232, 250, 255), (80, 150, 220), "rune", True),
    "vl_fang": ((46, 34, 48), (96, 78, 98), (22, 16, 24), "bone", False),
    # Mire Adder and Sythra
    "ma_scale": ((74, 84, 44), (112, 124, 66), (42, 48, 26), "scale", False),
    "ma_belly": ((186, 176, 116), (216, 208, 152), (136, 126, 78), "bands", False),
    "sy_scale": ((30, 58, 66), (62, 100, 106), (14, 30, 38), "scale", False),
    "sy_ring": ((60, 170, 255), (184, 232, 255), (30, 100, 214), "rune", True),
    "sy_belly": ((196, 190, 160), (228, 224, 198), (140, 134, 108), "bands", False),
    "sy_frill": ((120, 52, 92), (172, 88, 130), (70, 28, 54), "fin", False),
    "sy_mouth": ((160, 62, 74), (204, 104, 110), (100, 34, 46), "slime", False),
    "sy_eye": ((255, 214, 70), (255, 246, 180), (210, 150, 20), "eye", True),
    # Orcs: War Drummer and Highcaller
    "ho_skin": ((86, 104, 66), (120, 140, 92), (52, 66, 40), "skin", False),
    "ho_hide": ((112, 78, 52), (150, 110, 78), (68, 46, 30), "leather", False),
    "ho_fur": ((80, 66, 58), (116, 98, 86), (46, 38, 34), "fur", False),
    "ho_bone": ((222, 212, 186), (246, 240, 220), (160, 148, 122), "bone", False),
    "ho_red": ((150, 40, 34), (196, 72, 54), (92, 22, 20), "cloth", False),
    "ho_iron": ((86, 84, 90), (130, 128, 136), (50, 48, 54), "metal", False),
    "ho_spirit": ((255, 92, 60), (255, 196, 140), (200, 40, 24), "flame", True),
    "ho_drumskin": ((206, 184, 146), (232, 216, 184), (152, 130, 96), "cloth", False),
    "ho_wood": ((92, 64, 42), (130, 94, 62), (56, 38, 26), "bark", False),
})

SPOTS6 = (("fl", 1, -1), ("fr", -1, -1), ("ml", 1, 0), ("mr", -1, 0), ("bl", 1, 1), ("br", -1, 1))


def side_box(p, mat, s, x, y, z, w, h, d):
    """A box that starts at x on the left side, mirrored for the right side."""
    p.box(mat, x if s > 0 else -x - w, y, z, w, h, d, s < 0)


def jointed_leg(root, name, s, pivot, yaw, femur, rise, out, thick, mats, claw="aj_jaw"):
    """An insect leg: the femur rises outwards to a knee, the shin drops to the floor (y = 24)."""
    up_mat, low_mat, joint = mats
    x, y, z = pivot
    leg = root.add(Part(f"leg_{name}", (s * x, y, z), (0, s * yaw, 0)))
    fem = leg.add(Part(f"leg_{name}_up", (0, 0, 0), (0, 0, -s * rise)))
    side_box(fem, up_mat, s, 0, -thick / 2, -thick / 2, femur, thick, thick)
    side_box(fem, joint, s, femur - thick * 0.5, -thick * 0.6, -thick * 0.6, thick * 1.1, thick * 1.2, thick * 1.2)
    drop = (24 - y + femur * math.sin(rise)) / math.cos(out)
    t = thick * 0.72
    shin = fem.add(Part(f"leg_{name}_low", (s * femur, 0, 0), (0, 0, s * (rise - out))))
    shin.box(up_mat, -t * 0.65, 0, -t * 0.65, t * 1.3, drop * 0.45, t * 1.3, s < 0)
    shin.box(low_mat, -t / 2, drop * 0.4, -t / 2, t, drop * 0.55, t, s < 0)
    shin.box(claw, -t * 0.3, drop * 0.9, -t * 1.1, t * 0.6, drop * 0.1, t * 1.6, s < 0)
    shin.box(low_mat, -t * 0.2 + (t * 0.5 if s > 0 else -t * 0.7), drop * 0.25, -t * 0.2, t * 0.5, drop * 0.12, t * 0.5, s < 0)
    return leg


def ant(k=1.0, plate="aj_chitin", head_k=1.0, jaw_k=1.0, gaster="aj_chitin", gaster_k=1.0, glow="aj_amber",
        gaster_glow=False, wings=False, spikes=False):
    """One Amberjaw caste: head, thorax and abdomen, elbowed antennae, six jointed legs, amber in the joints."""
    root = Part("root")
    hip = 24 - 7.5 * k
    body = root.add(Part("body", (0, hip, 0)))
    b = lambda p, m, x, y, z, w, h, d, mir=False: p.box(m, x * k, y * k, z * k, w * k, h * k, d * k, mir)
    b(body, plate, -2.4, -3.6, -4.6, 4.8, 4.4, 4.6)                        # front thorax
    b(body, "aj_joint", -1.7, -2.8, -0.4, 3.4, 3.2, 1.2)
    b(body, plate, -2.0, -3.4, 0.4, 4.0, 3.8, 3.6)                         # rear thorax
    b(body, "aj_dark", -1.5, -4.4, -4.0, 3.0, 1.0, 3.6)                    # back plate
    b(body, glow, -2.45, -1.6, -3.6, 0.2, 0.6, 2.6)
    b(body, glow, 2.25, -1.6, -3.6, 0.2, 0.6, 2.6, True)
    b(body, "aj_joint", -0.9, -1.8, 3.8, 1.8, 1.8, 1.8)                    # waist
    if spikes:
        for s in (1, -1):
            sp = body.add(Part(f"spike_{'l' if s > 0 else 'r'}", (s * 1.6 * k, -4 * k, -1 * k), (-0.6, 0, s * 0.5)))
            b(sp, "aj_jaw", -0.4, -3, -0.4, 0.8, 3, 0.8, s < 0)
    # abdomen
    g = gaster_k
    t1 = body.add(Part("tail1", (0, -1.2 * k, 5.2 * k), (-0.12, 0, 0)))
    b(t1, gaster, -2.4 * g, -2.4 * g, 0, 4.8 * g, 4.6 * g, 3.2 * g)
    b(t1, "aj_joint", -2.2 * g, -2.2 * g, 3.1 * g, 4.4 * g, 4.2 * g, 0.6)
    t2 = t1.add(Part("tail2", (0, 0, 3.5 * g * k)))
    b(t2, gaster, -2.9 * g, -2.9 * g, 0, 5.8 * g, 5.4 * g, 3.4 * g)
    b(t2, glow if gaster_glow else "aj_dark", -2.0 * g, -3.3 * g, 0.4, 4.0 * g, 0.6, 2.4 * g)
    if gaster_glow:
        b(t2, glow, -3.05 * g, -1.8 * g, 0.6, 0.3, 2.6 * g, 2.0 * g)
        b(t2, glow, 2.8 * g, -1.8 * g, 0.6, 0.3, 2.6 * g, 2.0 * g, True)
    t3 = t2.add(Part("tail3", (0, 0, 3.4 * g * k), (-0.1, 0, 0)))
    b(t3, gaster, -2.0 * g, -2.0 * g, 0, 4.0 * g, 3.8 * g, 2.6 * g)
    b(t3, "aj_jaw", -0.4, -0.4, 2.4 * g, 0.8, 0.8, 2.0)
    # head
    h = head_k
    head = body.add(Part("head", (0, -2.0 * k, -4.4 * k), (0.12, 0, 0)))
    b(head, "aj_joint", -1.1, -1.0, -0.8, 2.2, 2.2, 1.4)
    b(head, plate, -2.7 * h, -2.6 * h, -4.6 * h, 5.4 * h, 4.4 * h, 4.2 * h)
    b(head, plate, -3.1 * h, -2.2 * h, -2.2 * h, 6.2 * h, 3.4 * h, 1.8 * h)   # broad cheeks
    b(head, "aj_dark", -1.6 * h, -3.0 * h, -4.2 * h, 3.2 * h, 0.7, 3.2 * h)
    for s in (1, -1):
        side_box(head, "aj_eye", s, 2.35 * h * k, -1.9 * h * k, -4.2 * h * k, 0.6 * k, 1.6 * h * k, 1.7 * h * k)
        m = head.add(Part(f"claw_{'l' if s > 0 else 'r'}", (s * 1.7 * h * k, 0.9 * h * k, -4.4 * h * k), (0, s * 0.35, 0)))
        j = jaw_k
        b(m, "aj_jaw", -0.6 * j, -0.5 * j, -3.0 * j, 1.2 * j, 1.0 * j, 3.2 * j, s < 0)
        tip = m.add(Part(f"claw_{'l' if s > 0 else 'r'}_tip", (0, 0, -2.9 * j * k), (0, s * -0.0 + s * 0.75, 0)))
        b(tip, "aj_jaw", -0.45 * j, -0.4 * j, -2.4 * j, 0.9 * j, 0.8 * j, 2.6 * j, s < 0)
        b(m, "aj_dark", -0.2 * j + s * -0.6 * j, -0.3 * j, -2.2 * j, 0.4 * j, 0.6 * j, 0.6 * j)
        a = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 1.2 * h * k, -2.4 * h * k, -4.2 * h * k), (-0.5, -s * 0.5, 0)))
        b(a, "aj_joint", -0.3, -0.3, -3.2, 0.6, 0.6, 3.2, s < 0)
        a2 = a.add(Part(f"ear_{'l' if s > 0 else 'r'}_tip", (0, 0, -3.1 * k), (1.1, 0, 0)))
        b(a2, plate, -0.25, -0.25, -3.6, 0.5, 0.5, 3.6, s < 0)
        b(a2, glow, -0.35, -0.35, -4.1, 0.7, 0.7, 0.8, s < 0)
    b(head, glow, -0.9 * h, 1.2 * h, -4.7 * h, 1.8 * h, 0.5, 0.3)
    for name, s, zz in SPOTS6:
        jointed_leg(root, name, s, (2.0 * k, hip - 0.6 * k, (zz * 2.4 - 1.0) * k), -zz * 0.55, 5.0 * k, 0.75, 0.28,
                    1.15 * k, (plate, "aj_dark", "aj_joint"))
    if wings:
        for s in (1, -1):
            n = "l" if s > 0 else "r"
            w = body.add(Part(f"wing_{n}", (s * 1.4 * k, -4.4 * k, -2.0 * k), (0, -s * 0.5, 0)))
            side_box(w, "aj_joint", s, 0, -0.3 * k, -0.4 * k, 12 * k, 0.5 * k, 0.8 * k)
            side_box(w, "aj_wing", s, 0.4 * k, -0.1 * k, 0.3 * k, 12.5 * k, 0.2 * k, 4.4 * k)
            w2 = body.add(Part(f"wing_{n}2", (s * 1.4 * k, -4.2 * k, 0.4 * k), (0, -s * 0.9, 0)))
            side_box(w2, "aj_wing", s, 0, -0.1 * k, 0, 9 * k, 0.2 * k, 3.6 * k)
    return root


def amberjaw_worker():
    return ant(0.95)


def amberjaw_soldier():
    return ant(1.3, plate="aj_red", head_k=1.45, jaw_k=1.7, gaster="aj_chitin", gaster_k=0.95, spikes=True)


def amberjaw_spitter():
    return ant(1.1, plate="aj_chitin", head_k=0.95, jaw_k=0.7, gaster="aj_chitin", gaster_k=1.45, glow="aj_acid",
               gaster_glow=True)


def amberjaw_drone():
    return ant(0.9, plate="aj_dark", head_k=1.05, jaw_k=0.8, gaster="aj_red", gaster_k=0.85, wings=True)


def ossara():
    """The Brood Queen: an ant's front half held high, a crown of horns, two raking arms, and an abdomen the size
    of a cart, honey-coloured where the plates have been pushed apart by eggs. Form 2 lights the seams."""
    root = Part("root")
    body = root.add(Part("body", (0, 12, -4)))
    body.box("os_plate", -4.5, -6, -6, 9, 8, 8)
    body.box("os_plate", -3.8, -5, 2, 7.6, 7, 6)
    body.box("aj_dark", -3, -7.4, -5, 6, 1.8, 11)
    body.box("aj_joint", -3.4, -4, 1.4, 6.8, 5.6, 1.2)
    for s in (1, -1):
        side_box(body, "aj_amber", s, 4.45, -3.4, -4.6, 0.2, 1.0, 5.4)
        for k in range(3):
            sp = body.add(Part(f"spine_{'l' if s > 0 else 'r'}{k}", (s * 2.6, -6.6, -4 + k * 4), (-0.5, 0, s * 0.6)))
            sp.box("os_crown", -0.6, -4.2 + k * 0.6, -0.6, 1.2, 4.2 - k * 0.6, 1.2, s < 0)
    # neck and head, held up
    neck = body.add(Part("neck", (0, -3.5, -5.5), (0.5, 0, 0)))
    neck.box("os_plate", -2.6, -7, -2.6, 5.2, 8, 5.2)
    neck.box("aj_joint", -2.8, -3.6, -2.8, 5.6, 0.8, 5.6)
    neck.box("aj_joint", -2.8, -5.8, -2.8, 5.6, 0.8, 5.6)
    head = neck.add(Part("head", (0, -7, 0), (-0.35, 0, 0)))
    head.box("os_plate", -4, -4.6, -6.5, 8, 6.4, 7.5)
    head.box("os_plate", -4.7, -3.8, -3.2, 9.4, 4.8, 3.6)
    head.box("aj_dark", -2.4, -5.4, -6, 4.8, 1.2, 6)
    head.box("aj_amber", -1.4, 0.6, -6.7, 2.8, 0.7, 0.3)
    for i, (x, y) in enumerate(((1.4, -5.2), (3.2, -4.4), (4.4, -3.0))):       # crown
        for s in (1, -1):
            c = head.add(Part(f"crown_{'l' if s > 0 else 'r'}{i}", (s * x, y, -0.6), (-0.55, 0, s * (0.15 + i * 0.42))))
            c.box("os_crown", -0.6, -6.5 + i * 1.3, -0.6, 1.2, 6.5 - i * 1.3, 1.2, s < 0)
            c.box("aj_amber", -0.35, -7.3 + i * 1.3, -0.35, 0.7, 0.9, 0.7, s < 0)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        side_box(head, "aj_eye", s, 3.6, -3.2, -6.0, 0.8, 2.4, 2.8)
        side_box(head, "aj_amber", s, 4.2, -2.6, -5.2, 0.3, 1.0, 1.0)
        m = head.add(Part(f"claw_{n}", (s * 2.6, 1.0, -6.2), (0, s * 0.4, 0)))
        m.box("os_crown", -0.9, -0.8, -4.6, 1.8, 1.6, 4.8, s < 0)
        tip = m.add(Part(f"claw_{n}_tip", (0, 0, -4.4), (0, s * 0.8, 0)))
        tip.box("os_crown", -0.7, -0.6, -3.8, 1.4, 1.2, 4.0, s < 0)
        a = head.add(Part(f"ear_{n}", (s * 1.6, -4.6, -6.0), (-0.6, -s * 0.55, 0)))
        a.box("aj_joint", -0.4, -0.4, -5, 0.8, 0.8, 5, s < 0)
        a2 = a.add(Part(f"ear_{n}_tip", (0, 0, -4.8), (1.0, 0, 0)))
        a2.box("os_plate", -0.3, -0.3, -6, 0.6, 0.6, 6, s < 0)
        # raking arms
        arm = body.add(Part(f"arm_{n}", (s * 4.6, -3, -5), (-0.7, 0, s * -0.35)))
        arm.box("os_plate", -1.2, -1, -1.2, 2.4, 8, 2.4, s < 0)
        arm.box("aj_joint", -1.4, 6.4, -1.4, 2.8, 1.6, 2.8, s < 0)
        fore = arm.add(Part(f"arm_{n}_blade", (0, 7.4, 0), (-1.0, 0, 0)))
        fore.box("os_plate", -0.9, 0, -0.9, 1.8, 6, 1.8, s < 0)
        fore.box("os_crown", -0.5, 1, -2.2, 1.0, 9, 1.6, s < 0)
        fore.box("os_crown", -0.4, 9.2, -1.6, 0.8, 2.6, 0.9, s < 0)
        # torn stubs of the wings she no longer needs
        w = body.add(Part(f"wing_{n}", (s * 2.6, -7, 2), (0.25, -s * 1.0, -s * 0.25)))
        side_box(w, "aj_joint", s, 0, -0.3, -0.5, 9, 0.6, 1.0)
        side_box(w, "aj_wing", s, 0.6, -0.1, 0.4, 7, 0.2, 4)
        side_box(w, "aj_wing", s, 7.4, -0.1, 0.4, 2.4, 0.2, 2.2)
    # abdomen: tail1..tail4, resting on the floor
    prev, pv = body, (0, -1, 7.5)
    for i, (r, ln) in enumerate(((4.6, 5.5), (7.0, 7.5), (7.8, 8.5), (6.2, 7), (3.6, 5))):
        t = prev.add(Part(f"tail{i + 1}", pv, (0.1 if i == 0 else 0.0, 0, 0)))
        up = r * 0.95
        t.box("os_belly", -r, -up, 0, r * 2, up + min(r, 7.4) * 1.0, ln)
        t.box("os_plate", -r - 0.3, -up - 0.9, 0.6, r * 2 + 0.6, 3.0, ln - 1.6)
        t.box("os_plate", -r * 0.55, -up - 1.8, 1.2, r * 1.1, 1.4, ln - 2.8)
        for s in (1, -1):
            side_box(t, "os_plate", s, r - 0.2, -up + 2.6, 1.2, 0.8, r * 0.9, ln - 2.8)
            for q in range(2):
                side_box(t, "aj_amber", s, r - 0.05, r * (-0.1 + 0.4 * q), 1.6 + q * (ln * 0.4), 0.35, 1.5, 1.5)
        prev, pv = t, (0, 0, ln - 0.3)
    prev.box("aj_jaw", -0.8, -0.8, 4.6, 1.6, 1.6, 3.6)
    for name, s, zz in SPOTS6:
        jointed_leg(root, name, s, (4.0, 11.5, -4.5 + zz * 4.6), -zz * 0.5, 9.5, 0.75, 0.25, 2.2,
                    ("os_plate", "aj_dark", "aj_joint"), "os_crown")
    return root


def veyrax():
    """The heir: upright, ivory shell still soft, four arms ending in blades, long folded wings, a swept-back
    crest and a barbed tail. Leaner than anything else in the nest."""
    root, body, head, la, ra = W.biped(11, 12, 7.5, 4.6, 9, 2.0, "vx_shell", "vx_shell", "vx_blade", 0.18)
    body.box("vx_under", -2.6, -4.6, -2.0, 5.2, 4.8, 4.0)                    # narrow banded waist
    body.box("vx_shell", -4.4, -12.6, -3.2, 8.8, 5.2, 6.4)                   # chest
    body.box("aj_amber", -0.4, -11.6, -3.4, 0.8, 4.6, 0.3)
    for s in (1, -1):
        side_box(body, "aj_amber", s, 1.0, -9.4, -3.35, 2.2, 0.5, 0.3)
        side_box(body, "vx_shell", s, 3.4, -13.8, -2.2, 2.6, 3.0, 4.4)       # shoulder caps
        sp = body.add(Part(f"spine_{'l' if s > 0 else 'r'}", (s * 4.8, -13.4, 0), (-0.3, 0, s * 0.7)))
        sp.box("vx_blade", -0.5, -3.6, -0.5, 1, 3.6, 1, s < 0)
    head.box("vx_under", -1.3, -2.4, -1.3, 2.6, 3.0, 2.6)
    head.box("vx_shell", -2.6, -6.6, -4.0, 5.2, 4.8, 5.4)
    head.box("vx_shell", -1.8, -3.4, -4.8, 3.6, 2.2, 2.6)
    head.box("vx_shell", -2.0, -7.4, -2.6, 4.0, 1.4, 5.6)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        side_box(head, "aj_amber", s, 0.8, -5.0, -4.2, 1.9, 0.9, 0.5)        # slanted eyes
        c = head.add(Part(f"ear_{n}", (s * 1.8, -6.8, 0.6), (-1.05, s * 0.25, s * 0.15)))   # crest blades
        c.box("vx_shell", -0.7, -7.5, -0.6, 1.4, 7.5, 1.4, s < 0)
        c.box("vx_blade", -0.4, -10, -0.3, 0.8, 2.8, 0.8, s < 0)
        m = head.add(Part(f"claw_{n}", (s * 1.5, -1.6, -4.6), (0.2, s * 0.35, 0)))
        m.box("vx_blade", -0.4, -0.4, -2.2, 0.8, 0.8, 2.4, s < 0)
    for arm, s in ((la, 1), (ra, -1)):
        n = "l" if s > 0 else "r"
        arm.box("vx_shell", -1.4, 1.0, -1.5, 2.8, 3.8, 3.0, s < 0)
        arm.box("vx_under", -1.1, 4.8, -1.1, 2.2, 1.2, 2.2, s < 0)
        bl = arm.add(Part(f"arm_{n}_blade", (0, 6.6, 0), (-0.75, 0, 0)))
        bl.box("vx_shell", -1.2, 0, -1.2, 2.4, 6, 2.4, s < 0)
        bl.box("vx_blade", -0.4, 1.0, 1.0, 0.8, 7.5, 1.4, s < 0)              # elbow blade
        for q in (-0.8, 0.0, 0.8):
            bl.box("vx_blade", q - 0.25, 5.8, -0.9 + abs(q) * 0.5, 0.5, 3.4, 0.6, s < 0)
        low = body.add(Part(f"arm2_{n}", (s * 3.6, -7.4, -1.6), (-0.9, 0, s * -0.5)))       # second pair, folded
        low.box("vx_shell", -0.8, 0, -0.8, 1.6, 5.2, 1.6, s < 0)
        l2 = low.add(Part(f"arm2_{n}_fore", (0, 5.0, 0), (-1.2, 0, s * 0.5)))
        l2.box("vx_shell", -0.65, 0, -0.65, 1.3, 4.6, 1.3, s < 0)
        l2.box("vx_blade", -0.3, 3.8, -0.9, 0.6, 3.2, 0.8, s < 0)
        w = body.add(Part(f"wing_{n}", (s * 1.6, -11.8, 3.0), (0.25, -s * 1.05, 0)))
        side_box(w, "vx_shell", s, 0, -0.4, -0.5, 14, 0.7, 1.0)
        side_box(w, "aj_wing", s, 0.6, -0.1, 0.4, 14, 0.2, 5.4)
        w2 = body.add(Part(f"wing_{n}2", (s * 1.4, -9.6, 3.0), (0.4, -s * 1.25, 0)))
        side_box(w2, "aj_wing", s, 0, -0.1, 0, 10.5, 0.2, 4.2)
    for lg in root.children:
        if lg.name in ("leg_l", "leg_r"):
            lg.box("vx_shell", -1.9, -1.5, -2.2, 3.8, 5.0, 4.0)
            lg.box("vx_under", -1.4, 4.6, -1.3, 2.8, 1.2, 2.6)
            lg.box("vx_blade", -0.4, 4.0, -2.4, 0.8, 3.2, 1.0)                # knee spur
    seg = W.tail_chain(body, "vx_under", 5, 4.4, 2.4, (0, -1.6, 2.0), -0.35)
    seg.box("vx_blade", -0.5, -0.9, 3.8, 1.0, 1.8, 4.2)
    return root


SPOTS8 = (("fl", 1, -1.5, 0.75), ("fr", -1, -1.5, 0.75), ("ml", 1, -0.5, 0.25), ("mr", -1, -0.5, 0.25),
          ("ml2", 1, 0.5, -0.25), ("mr2", -1, 0.5, -0.25), ("bl", 1, 1.5, -0.75), ("br", -1, 1.5, -0.75))


def webstalker():
    """A jumping spider the size of a wolf: a high square face with two lamp eyes, thick front legs."""
    root = Part("root")
    body = root.add(Part("body", (0, 17.5, 0)))
    body.box("ws_fur", -4, -4.5, -5, 8, 5.5, 7)
    body.box("ws_band", -3, -5.2, -3.6, 6, 1, 4.6)
    head = body.add(Part("head", (0, -2, -4.8)))
    head.box("ws_fur", -4.4, -3.6, -3.6, 8.8, 5.6, 4.2)
    head.box("ws_band", -4.6, 0.6, -3.8, 9.2, 1.2, 3)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        side_box(head, "ws_eye", s, 0.4, -2.8, -4.1, 2.4, 2.4, 0.6)
        side_box(head, "ws_eye", s, 3.2, -3.0, -3.8, 1.0, 1.0, 0.4)
        side_box(head, "ws_eye", s, 3.0, -3.9, -1.4, 0.9, 0.5, 0.9)
        f = head.add(Part(f"claw_{n}", (s * 1.5, 1.6, -3.4), (0.25, 0, 0)))
        f.box("ws_band", -1.0, 0, -0.8, 2.0, 2.0, 1.6, s < 0)
        f.box("vl_fang", -0.4, 1.8, -0.5, 0.8, 2.0, 0.8, s < 0)
        e = head.add(Part(f"ear_{n}", (s * 3.0, -3.4, -1), (0, 0, s * 0.35)))    # brow tufts
        e.box("ws_band", -0.5, -2.2, -0.5, 1, 2.2, 1, s < 0)
        p = head.add(Part(f"arm_{n}", (s * 3.2, 1.2, -3.0), (-0.9, 0, 0)))       # feelers
        p.box("ws_band", -0.7, 0, -0.7, 1.4, 3.6, 1.4, s < 0)
    t = body.add(Part("tail1", (0, -2, 2), (0.15, 0, 0)))
    t.box("ws_fur", -4, -3.6, 0, 8, 6.4, 5)
    t2 = t.add(Part("tail2", (0, 0, 4.6)))
    t2.box("ws_fur", -3.4, -3.2, 0, 6.8, 5.6, 4.4)
    t2.box("ws_band", -1.2, -3.9, -3.2, 2.4, 1.0, 6.6)
    t2.box("ws_band", -3.0, -3.7, -1.6, 6, 0.8, 1.2)
    t2.box("vl_silk", -0.6, 0.6, 4.2, 1.2, 1.2, 1.4)
    for name, s, zz, yaw in SPOTS8:
        thick = 2.0 if name[0] == "f" else 1.5
        jointed_leg(root, name, s, (3.4, 17, -1.5 + zz * 1.9), yaw, 5.6, 0.7, 0.2, thick,
                    ("ws_fur", "ws_band", "ws_band"), "vl_fang")
    return root


def velmira():
    """The Pale Weaver: a bone-white spider under a veil of her own silk, sigils burning along her abdomen, front
    legs long enough to rake across the arena."""
    root = Part("root")
    body = root.add(Part("body", (0, 9, 0)))
    body.box("vl_pale", -6, -5.5, -8, 12, 8, 12)
    body.box("vl_plate", -5, -6.8, -7, 10, 1.8, 10)
    for k in range(4):
        sp = body.add(Part(f"spine_l{k}", (0, -6.4, -5 + k * 2.8), (-0.55, 0, 0)))
        sp.box("vl_plate", -0.7, -4.2 + abs(k - 1), -0.7, 1.4, 4.2 - abs(k - 1), 1.4)
    head = body.add(Part("head", (0, -1.4, -7.6), (0.1, 0, 0)))
    head.box("vl_pale", -4.6, -4.4, -5.6, 9.2, 7.0, 6.2)
    head.box("vl_plate", -5.0, -5.2, -5.0, 10, 1.8, 5.4)
    for (x, y, sz) in ((0.4, -3.0, 1.7), (2.4, -3.4, 1.3), (3.8, -2.6, 0.9), (1.2, -1.0, 1.0)):
        for s in (1, -1):
            side_box(head, "vl_glow", s, x, y, -5.9, sz * 0.8, sz, 0.5)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        f = head.add(Part(f"claw_{n}", (s * 2.2, 2.0, -5.0), (0.15, 0, 0)))
        f.box("vl_plate", -1.6, 0, -1.4, 3.2, 3.2, 2.8, s < 0)
        f.box("vl_fang", -0.7, 2.8, -1.0, 1.4, 4.2, 1.4, s < 0)
        f.box("vl_fang", -0.4, 6.8, -0.4, 0.8, 1.4, 0.9, s < 0)
        v = head.add(Part(f"ear_{n}", (s * 4.2, -4.6, -2.0), (0.2, 0, s * -0.12)))   # silk veil, both sides of the face
        v.box("vl_silk", -0.3, 0, -1.8, 0.6, 9.5, 5.6, s < 0)
        p = head.add(Part(f"arm_{n}", (s * 4.0, 1.6, -4.4), (-0.7, 0, s * -0.2)))
        p.box("vl_pale", -1.0, 0, -1.0, 2.0, 5.4, 2.0, s < 0)
        p.box("vl_plate", -1.2, 4.8, -1.2, 2.4, 1.2, 2.4, s < 0)
    head.box("vl_silk", -4.8, -5.8, -1.2, 9.6, 1.0, 2.4)
    t = body.add(Part("tail1", (0, -2.4, 4), (0.28, 0, 0)))
    t.box("vl_plate", -2.4, -2.2, -0.4, 4.8, 4.4, 3)
    t2 = t.add(Part("tail2", (0, -1, 2.2)))
    t2.box("vl_pale", -7, -7.5, 0, 14, 13, 8)
    t2.box("vl_plate", -5, -8.5, 0.8, 10, 1.4, 7)
    t2.box("vl_glow", -1.0, -8.8, 1.6, 2.0, 0.5, 6.4)
    t3 = t2.add(Part("tail3", (0, 0, 7.6)))
    t3.box("vl_pale", -6.2, -6.6, 0, 12.4, 11.4, 7)
    t3.box("vl_plate", -4.2, -7.5, 0, 8.4, 1.4, 6)
    t3.box("vl_glow", -3.2, -7.8, 1.0, 6.4, 0.5, 1.2)
    t3.box("vl_glow", -1.0, -7.8, 2.2, 2.0, 0.5, 3.6)
    for s in (1, -1):
        side_box(t2, "vl_glow", s, 6.9, -4.6, 2, 0.3, 1.2, 4.4)
        side_box(t2, "vl_glow", s, 6.9, -2.2, 3.4, 0.3, 4.4, 1.2)
        side_box(t3, "vl_glow", s, 6.1, -3.4, 1.6, 0.3, 3.6, 1.0)
        side_box(t2, "vl_silk", s, 6.6, 1.2, 1.0, 0.6, 6.4, 5.4)              # silk rags
        side_box(t3, "vl_silk", s, 5.6, 1.4, 0.6, 0.6, 5.0, 4.2)
    t4 = t3.add(Part("tail4", (0, 0.4, 6.8)))
    t4.box("vl_pale", -3.8, -4, 0, 7.6, 7.2, 4)
    t4.box("vl_plate", -1.4, 0.8, 3.6, 1.2, 1.2, 2.6)
    t4.box("vl_plate", 0.2, 0.8, 3.6, 1.2, 1.2, 2.6)
    for name, s, zz, yaw in SPOTS8:
        front = name[0] == "f"
        jointed_leg(root, name, s, (5.4, 9.5, -2.0 + zz * 2.8), yaw, 13 if front else 11, 0.8 if front else 0.7, 0.2,
                    2.6 if front else 2.1, ("vl_pale", "vl_plate", "vl_plate"), "vl_fang")
    return root


def snake(k, mats, segs, neck_h, hood=False, frill=False, eye="sy_eye", rings=None):
    """A snake reared up from its own coils: body on the floor, segN trailing behind, neck in an S, wide head."""
    scale, belly, mouth = mats
    r = 2.6 * k
    root = Part("root")
    body = root.add(Part("body", (0, 24 - r, 0)))
    body.box(scale, -r, -r, -4 * k, 2 * r, 2 * r, 8 * k)
    body.box(belly, -r * 0.8, r - 0.5 * k, -4 * k, r * 1.6, 0.55 * k, 8 * k)
    prev, pv = body, (0, 0, 3.6 * k)
    for i in range(segs):
        w = r * (1.0 + 0.18 * math.sin(math.pi * min(1, i / (segs * 0.5)))) * (1 - max(0, i - segs * 0.45) / (segs * 0.62))
        w = max(0.5 * k, w)
        t = prev.add(Part(f"seg{i + 1}", pv, (0, 0.55 * math.sin(i * 0.9 + 0.4), 0)))
        down = r - w                                                        # keeps the belly on the floor
        ln = 5.4 * k
        t.box(scale, -w, -w + (down if i == 0 else 0), 0, 2 * w, 2 * w, ln)
        t.box(belly, -w * 0.8, w - 0.45 * k, 0.1, w * 1.6, 0.5 * k, ln - 0.2)
        if rings and i % 2 == 0:
            t.box(rings, -w - 0.12 * k, -w - 0.12 * k, ln * 0.35, 2 * w + 0.24 * k, 1.6 * w, 1.1 * k)
        if frill:
            t.box("sy_frill", -0.3 * k, -w - 1.6 * k, 0.6 * k, 0.6 * k, 1.8 * k, ln - 1.4 * k)
        nxt = r * (1 - max(0, i + 1 - segs * 0.45) / (segs * 0.62))
        prev, pv = t, (0, max(0, (w - nxt) * 0.8) if i > segs * 0.45 else 0, ln - 0.5 * k)
    # neck: two bends of an S
    n1 = body.add(Part("neck", (0, -0.6 * k, -3.0 * k), (-0.35, 0, 0)))
    h1 = neck_h * 0.55
    n1.box(scale, -r * 0.92, -h1, -r * 0.9, r * 1.84, h1 + 1.5 * k, r * 1.8)
    n1.box(belly, -r * 0.72, -h1, -r * 0.9 - 0.3 * k, r * 1.44, h1 + 0.5 * k, 0.5 * k)
    n2 = n1.add(Part("neck2", (0, -h1 + 0.6 * k, 0), (0.75, 0, 0)))
    h2 = neck_h * 0.5
    n2.box(scale, -r * 0.84, -h2, -r * 0.8, r * 1.68, h2 + 0.8 * k, r * 1.6)
    n2.box(belly, -r * 0.66, -h2, -r * 0.8 - 0.3 * k, r * 1.32, h2, 0.5 * k)
    if rings:
        for q in (0.25, 0.65):
            n1.box(rings, -r * 0.96, -h1 * q - 1, -r * 0.4, r * 1.92, 1.1 * k, r * 1.4)
        n2.box(rings, -r * 0.88, -h2 * 0.5, -r * 0.4, r * 1.76, 1.1 * k, r * 1.3)
    if frill:
        n1.box("sy_frill", -0.3 * k, -h1, r * 0.8, 0.6 * k, h1, 2.2 * k)
        n2.box("sy_frill", -0.3 * k, -h2, r * 0.7, 0.6 * k, h2, 2.6 * k)
    head = n2.add(Part("head", (0, -h2 + 0.4 * k, 0), (-0.42, 0, 0)))
    H = lambda p, m, x, y, z, w, h, d, mir=False: p.box(m, x * k, y * k, z * k, w * k, h * k, d * k, mir)
    H(head, scale, -3.0, -2.6, -4.0, 6.0, 3.0, 5.4)
    H(head, scale, -2.3, -2.2, -7.4, 4.6, 2.4, 3.8)
    H(head, scale, -1.7, -1.7, -8.8, 3.4, 1.8, 1.8)
    H(head, scale, -3.3, -2.9, -3.4, 6.6, 0.9, 3.0)                          # brow
    H(head, mouth, -2.0, 0.0, -7.8, 4.0, 0.4, 8.0)
    for s in (1, -1):
        side_box(head, eye, s, 2.6 * k, -2.0 * k, -3.8 * k, 0.6 * k, 1.1 * k, 1.3 * k)
        side_box(head, "eye_black", s, 0.5 * k, -1.4 * k, -9.0 * k, 0.5 * k, 0.4 * k, 0.3 * k)
        side_box(head, "ho_bone", s, 1.0 * k, 0.2 * k, -7.6 * k, 0.5 * k, 2.2 * k, 0.6 * k)
        if hood or frill:
            f = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 2.8 * k, -1.2 * k, 0.4 * k), (0, s * -0.5, 0)))
            side_box(f, "sy_frill", s, 0, -3.4 * k, 0, 5.2 * k, 6.4 * k, 0.4 * k)
            for q in range(3):
                side_box(f, scale, s, 0, (-3.4 + q * 2.8) * k, -0.2 * k, (5.8 - q * 0.6) * k, 0.6 * k, 0.8 * k)
    jaw = head.add(Part("jaw", (0, 0.5 * k, 0.4 * k), (0.08, 0, 0)))
    H(jaw, scale, -2.4, 0, -7.4, 4.8, 1.2, 7.8)
    H(jaw, mouth, -1.8, -0.2, -7.0, 3.6, 0.3, 7.0)
    H(jaw, "ho_bone", -1.6, -1.0, -7.2, 0.4, 1.0, 0.4)
    H(jaw, "ho_bone", 1.2, -1.0, -7.2, 0.4, 1.0, 0.4, True)
    ton = jaw.add(Part("tongue", (0, -0.3 * k, -6.6 * k), (0.15, 0, 0)))
    H(ton, mouth, -0.25, -0.1, -4.2, 0.5, 0.2, 4.4)
    H(ton, mouth, -0.8, -0.1, -5.4, 0.4, 0.2, 1.4)
    H(ton, mouth, 0.4, -0.1, -5.4, 0.4, 0.2, 1.4, True)
    return root


def mire_adder():
    return snake(0.75, ("ma_scale", "ma_belly", "sy_mouth"), 8, 11.0)


def sythra():
    return snake(1.7, ("sy_scale", "sy_belly", "sy_mouth"), 13, 44.0, frill=True, rings="sy_ring")


def orc(leg, th, tw, td, arm, aw, lean):
    """The orc frame: heavy shoulders, low head, tusks."""
    root, body, head, la, ra = W.biped(leg, th, tw, td, arm, aw, "ho_skin", "ho_skin", "ho_hide", lean)
    body.box("ho_skin", -tw / 2 - 0.8, -th - 0.8, -td / 2 - 0.6, tw + 1.6, th * 0.5, td + 1.4)
    head.box("ho_skin", -3.0, -5.4, -4.6, 6.0, 5.6, 5.4)
    head.box("ho_skin", -3.3, -4.6, -5.0, 6.6, 1.2, 2.0)                      # brow
    head.box("ho_skin", -2.4, -1.8, -5.6, 4.8, 2.4, 3.0)                      # jaw
    head.box("ho_skin", -0.8, -3.6, -5.4, 1.6, 1.8, 1.0)                      # nose
    for s in (1, -1):
        side_box(head, "ho_bone", s, 1.5, -3.2, -6.0, 0.8, 2.4, 0.8)           # tusks
        side_box(head, "sy_eye", s, 1.0, -3.6, -5.1, 1.0, 0.7, 0.3)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 3.0, -3.4, -1.6), (0, s * -0.5, s * -0.2)))
        side_box(e, "ho_skin", s, 0, -0.8, 0, 3.0, 1.6, 0.6)
    for a, s in ((la, 1), (ra, -1)):
        a.box("ho_skin", -aw / 2 - 0.5, -1.6, -aw / 2 - 0.5, aw + 1, 4.6, aw + 1, s < 0)
        a.box("ho_hide", -aw / 2 - 0.3, arm - 5.4, -aw / 2 - 0.3, aw + 0.6, 2.6, aw + 0.6, s < 0)
        a.box("ho_skin", -aw / 2 - 0.2, arm - 2.4, -aw / 2 - 0.4, aw + 0.4, 2.6, aw + 0.8, s < 0)
    return root, body, head, la, ra


def orc_drummer():
    """A broad orc with a war drum strapped to the belly and a bone club in each fist."""
    root, body, head, la, ra = orc(9, 14, 12, 7, 12, 3.8, 0.08)
    body.box("ho_hide", -6.2, -4, -3.8, 12.4, 5, 7.6)
    body.box("ho_red", -2.6, 0.5, -4.0, 5.2, 6, 0.5)
    drum = body.add(Part("sac", (0, -6, -4.2)))                                 # swells when struck
    drum.box("ho_wood", -5.2, -4.6, -6.0, 10.4, 9.2, 6.0)
    drum.box("ho_drumskin", -4.6, -4.0, -6.5, 9.2, 8.0, 0.6)
    drum.box("ho_red", -5.5, -4.9, -5.4, 11.0, 9.8, 1.0)
    drum.box("ho_red", -5.5, -4.9, -1.6, 11.0, 9.8, 1.0)
    drum.box("ho_spirit", -1.4, -1.4, -6.6, 2.8, 2.8, 0.2)
    for s in (1, -1):
        side_box(drum, "ho_bone", s, 5.0, -3.0, -4.0, 0.8, 6.0, 0.8)
        side_box(body, "ho_hide", s, 2.6, -14.8, -4.4, 1.8, 11, 0.7)           # straps
        side_box(body, "ho_fur", s, 4.2, -16.0, -4.0, 4.2, 3.2, 8.0)
    head.box("ho_iron", -3.3, -6.4, -4.0, 6.6, 1.8, 5.2)
    head.box("ho_iron", -0.5, -8.4, -3.0, 1.0, 2.2, 4.0)
    for a, s in ((la, 1), (ra, -1)):
        c = a.add(Part(f"hand_{'l' if s > 0 else 'r'}", (0, 11.2, -0.6), (-1.25, 0, 0)))
        c.box("ho_wood", -0.7, -1.4, -0.7, 1.4, 9, 1.4, s < 0)
        c.box("ho_bone", -1.6, 6.6, -1.6, 3.2, 4.0, 3.2, s < 0)
    return root


def urzhak():
    """The Highcaller: a tall, stooped orc behind a horned beast skull, a mantle of fur and strung bones, and a
    staff topped with a burning spirit cage. Form 2 sets the mantle's charms alight."""
    root, body, head, la, ra = orc(13, 17, 12, 7, 15, 3.4, 0.22)
    body.box("ho_red", -6.3, -5, -4.0, 12.6, 6, 8.0)
    for x, h in ((-5.6, 9), (-2.0, 12), (1.8, 10)):                            # torn robe strips
        body.box("ho_red", x, 0.6, -4.2, 3.4, h, 0.5)
        body.box("ho_hide", x + 0.4, 0.6, 3.7, 3.4, h + 1, 0.5)
    body.box("ho_fur", -8.4, -19, -5.0, 16.8, 4.6, 10.4)                      # mantle
    body.box("ho_fur", -7.6, -14.6, 2.6, 15.2, 12, 1.6)
    for k in range(5):
        x = -5.2 + k * 2.4
        body.box("ho_bone", x, -14.4 + abs(k - 2) * -0.8, -4.9, 0.9, 3.0, 0.9)
    mane = body.add(Part("mane", (0, -18, 3)))
    for k in range(5):
        mane.box("ho_red", -6 + k * 2.6, -3.4 + abs(k - 2) * 0.7, 0, 1.4, 5, 0.6)  # feathers
    # skull mask over the face
    head.box("ho_bone", -3.4, -7.0, -5.8, 6.8, 4.6, 5.6)
    head.box("ho_bone", -2.2, -4.6, -8.6, 4.4, 2.6, 3.6)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        side_box(head, "ho_spirit", s, 1.0, -5.2, -6.0, 1.5, 1.3, 0.4)
        h1 = head.add(Part(f"horn_{n}", (s * 2.8, -6.4, -2.6), (-0.35, 0, s * 0.85)))
        h1.box("ho_wood", -0.9, -6, -0.9, 1.8, 6, 1.8, s < 0)
        h2 = h1.add(Part(f"horn_{n}_tip", (0, -5.8, 0), (0.2, 0, -s * 0.8)))
        h2.box("ho_wood", -0.65, -5.4, -0.65, 1.3, 5.4, 1.3, s < 0)
        h2.box("ho_bone", -0.4, -7.2, -0.4, 0.8, 1.9, 0.8, s < 0)
        h1.box("ho_bone", -0.3, 0.2, 0.9, 0.6, 3.4, 0.4, s < 0)                # hanging charms
    ra.rot, la.rot = (-0.95, 0, 0), (-0.35, 0, 0)                                             # staff held out in front
    st = ra.add(Part("hand_r", (0, 13.6, -0.8), (0.73, 0, 0)))
    st.box("ho_wood", -0.8, -16, -0.8, 1.6, 33, 1.6)
    st.box("ho_bone", -1.8, -18.4, -1.8, 3.6, 2.4, 3.6)
    for x, z in ((-1.9, -1.9), (1.1, -1.9), (-1.9, 1.1), (1.1, 1.1)):
        st.box("ho_bone", x, -23.6, z, 0.8, 5.4, 0.8)
    st.box("ho_bone", -1.9, -24.4, -1.9, 3.8, 1.0, 3.8)
    core = st.add(Part("core", (0, -21, 0)))
    core.box("ho_spirit", -1.2, -1.8, -1.2, 2.4, 3.6, 2.4)
    st.box("ho_red", 1.6, -17, -0.3, 0.4, 5, 0.9)
    for i, a in enumerate((0.4, 2.5, 4.6)):                                     # spirits that circle at half health
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(a) * 12, -12, math.sin(a) * 12)))
        o.box("ho_spirit", -1.1, -1.1, -1.1, 2.2, 2.2, 2.2)
        o.box("ho_bone", -0.7, -2.0, -0.7, 1.4, 1.0, 1.4)
    return root


# id, builder, texture size, rift variant, preview scale, preview centre y
MOBS = [
    ("amberjaw_worker", amberjaw_worker, (64, 64), False, 11, 16),
    ("amberjaw_soldier", amberjaw_soldier, (128, 64), False, 8, 14),
    ("amberjaw_spitter", amberjaw_spitter, (64, 64), False, 9, 14),
    ("amberjaw_drone", amberjaw_drone, (64, 64), False, 9, 15),
    ("ossara", ossara, (256, 128), False, 5, 8),
    ("veyrax", veyrax, (128, 64), False, 7.5, 4),
    ("webstalker", webstalker, (64, 64), False, 11, 16),
    ("velmira", velmira, (256, 128), False, 5.5, 8),
    ("mire_adder", mire_adder, (64, 64), False, 9, 16),
    ("sythra", sythra, (256, 128), False, 3.4, 4),
    ("orc_drummer", orc_drummer, (128, 128), False, 8, 8),
    ("urzhak", urzhak, (128, 128), False, 5.5, 2),
]
