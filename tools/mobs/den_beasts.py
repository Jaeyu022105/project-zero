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
import anatomy as A
from anatomy import kid, sb, lock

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


def hull(p, mat, w, h, d, x=0.0, y=0.0, z=0.0, cut=0.2, ends=True):
    """A rounded block (eight-sided from the front, stepped at both ends) centred on x, y and running from z to z + d."""
    e = d * 0.1 if ends else 0
    p.box(mat, x - w / 2, y - h * (0.5 - cut), z + e, w, h * (1 - 2 * cut), d - 2 * e)
    p.box(mat, x - w * (0.5 - cut), y - h / 2, z + e, w * (1 - 2 * cut), h, d - 2 * e)
    if ends:
        p.box(mat, x - w * 0.38, y - h * 0.38, z, w * 0.76, h * 0.76, d)


def hair(p, mat, s, x, y, zs, l, w=0.5, out=0.7, back=0.3):
    """Stiff single hairs standing off a limb or shell."""
    for z in zs:
        lock(p, mat, (s * x, y, z), (back, 0, s * out), w, l, w * 0.6, up=True)


def jointed_leg(root, name, s, pivot, yaw, femur, rise, out, thick, mats, claw="aj_jaw", hairy=False):
    """An insect leg: hip knob, a swelling femur that rises outwards to a knee, a spined shin, a three-part foot with
    two hooked claws on the floor (y = 24)."""
    up_mat, low_mat, joint = mats
    x, y, z = pivot
    leg = root.add(Part(f"leg_{name}", (s * x, y, z), (0, s * yaw, 0)))
    t = thick
    hull_ = lambda p, m, a, l, k: (side_box(p, m, s, a, -k / 2, -k * 0.36, l, k, k * 0.72), side_box(p, m, s, a, -k * 0.36, -k / 2, l, k * 0.72, k))  # noqa: E731
    leg.box(joint, -t * 0.65, -t * 0.65, -t * 0.65, t * 1.3, t * 1.3, t * 1.3)
    fem = leg.add(Part(f"leg_{name}_up", (0, 0, 0), (0, 0, -s * rise)))
    hull_(fem, up_mat, 0, femur * 0.45, t * 1.05)
    hull_(fem, up_mat, femur * 0.36, femur * 0.42, t * 1.35)
    hull_(fem, low_mat, femur * 0.72, femur * 0.22, t * 1.05)
    side_box(fem, low_mat, s, femur * 0.15, -t * 0.8, -t * 0.22, femur * 0.6, t * 0.35, t * 0.44)     # ridge
    hull_(fem, joint, femur - t * 0.5, t * 1.0, t * 1.2)
    for i in range(3):                                                        # spines or hair above the thigh
        q = kid(fem, (s * femur * (0.3 + i * 0.2), -t * 0.5, 0), (0.25 * (i - 1), 0, s * 0.5))
        if hairy:
            lock(q, low_mat, (0, 0.2, 0), (0, 0, 0), t * 0.5, t * 1.5, t * 0.35, up=True)
        else:
            q.box(claw, -t * 0.13, -t * 0.75, -t * 0.13, t * 0.26, t * 0.85, t * 0.26)
    drop = (24 - y + femur * math.sin(rise)) / math.cos(out)
    k = t * 0.72
    shin = fem.add(Part(f"leg_{name}_low", (s * femur, 0, 0), (0, 0, s * (rise - out))))
    shin.box(up_mat, -k * 0.62, -k * 0.2, -k * 0.62, k * 1.24, drop * 0.40, k * 1.24, s < 0)
    shin.box(up_mat, -k * 0.75, drop * 0.06, -k * 0.45, k * 1.5, drop * 0.24, k * 0.9, s < 0)
    shin.box(joint, -k * 0.55, drop * 0.36, -k * 0.55, k * 1.1, k * 0.6, k * 1.1, s < 0)
    shin.box(low_mat, -k * 0.46, drop * 0.38, -k * 0.46, k * 0.92, drop * 0.32, k * 0.92, s < 0)
    for i in range(4):                                                        # spines down the back of the shin
        q = kid(shin, (s * k * 0.45, drop * (0.12 + i * 0.15), 0), (0, 0, s * (1.9 if not hairy else 2.4)))
        if hairy:
            lock(q, low_mat if i % 2 else up_mat, (0, 0.2, 0), (0.3 * (-1) ** i, 0, 0), k * 0.6, k * 1.6, k * 0.4, up=True)
        else:
            q.box(claw, -k * 0.13, -k * 0.95, -k * 0.13, k * 0.26, k * 1.0, k * 0.26)
    ft = kid(shin, (0, drop * 0.68, 0), (0, 0, s * out * 0.8))
    rest = (24 - y + femur * math.sin(rise) - drop * 0.68 * math.cos(out)) - 0.02
    ca = math.cos(out * 0.2)
    ft.box(low_mat, -k * 0.36, -k * 0.2, -k * 0.36, k * 0.72, rest * 0.52 / ca, k * 0.72, s < 0)
    ft.box(joint, -k * 0.42, rest * 0.42, -k * 0.42, k * 0.84, k * 0.35, k * 0.84, s < 0)
    ft.box(low_mat, -k * 0.30, rest * 0.5, -k * 0.30, k * 0.60, rest * 0.5 - k * 0.3, k * 0.60, s < 0)
    toe = kid(ft, (0, rest - k * 0.3, 0), (0, s * 0.35, s * out * 0.2))
    for c in (1, -1):
        q = kid(toe, (s * k * 0.1, 0, 0), (0, s * (0.5 * c), 0))
        side_box(q, claw, s, -k * 0.2, -k * 0.2, -k * 0.2, k * 0.9, k * 0.42, k * 0.4)
        side_box(q, claw, s, k * 0.6, -k * 0.1, -k * 0.14, k * 0.7, k * 0.4, k * 0.28)
    return leg


def insect_wing(p, s, span, chord, vein, web, k=1.0):
    """A clear wing: strong leading edge, membrane cut in cells by veins, ragged trailing edge."""
    side_box(p, vein, s, 0, -0.3 * k, -0.45 * k, span * 0.55, 0.55 * k, 0.9 * k)
    side_box(p, vein, s, span * 0.5, -0.22 * k, -0.35 * k, span * 0.5, 0.4 * k, 0.6 * k)
    n = 6
    for i in range(n):
        a = span * i / n
        w = span / n + 0.05
        d = chord * (0.62, 0.88, 1.0, 0.98, 0.84, 0.55)[i]
        side_box(p, web, s, a, -0.08 * k, 0.1 * k, w, 0.16 * k, d)
        q = kid(p, (s * a, 0, 0.1), (0, s * (0.24 if i else 0.1), 0))
        q.box(vein, -0.12 * k, -0.14 * k, 0, 0.24 * k, 0.28 * k, d * 0.98)
    for z in (0.34, 0.66):
        side_box(p, vein, s, span * 0.12, -0.13 * k, chord * z, span * (0.86 - z * 0.3), 0.26 * k, 0.2 * k)


def ant_head(head, k, h, j, plate, glow, eye="aj_eye"):
    """An ant's head: a heart-shaped skull with a deep crease, compound eyes with facets, toothed mandibles that move,
    palps, and elbowed antennae in many small joints."""
    u = h * k
    dark = "aj_dark" if plate != "aj_dark" else W.dk("aj_dark")
    hull(head, plate, 5.4 * u, 4.4 * u, 4.6 * u, y=-0.4 * u, z=-4.6 * u)
    for s in (1, -1):                                                         # the two lobes at the back of the skull
        q = kid(head, (s * 1.7 * u, -1.0 * u, -1.4 * u), (0.1, s * -0.2, s * 0.12))
        hull(q, plate, 3.0 * u, 3.6 * u, 2.8 * u, z=-1.2 * u)
        side_box(head, dark, s, 0.25 * u, -2.95 * u, -4.0 * u, 0.6 * u, 0.6 * u, 3.6 * u)
        e = kid(head, (s * 2.45 * u, -1.0 * u, -3.0 * u), (0.1, s * -0.35, s * 0.12))           # compound eye in a raised rim
        e.box(dark, -0.6 * u, -1.15 * u, -1.15 * u, 1.0 * u, 2.3 * u, 2.3 * u, s < 0)
        side_box(e, eye, s, 0.2 * u, -0.9 * u, -0.9 * u, 0.5 * u, 1.8 * u, 1.8 * u)
        side_box(e, eye, s, 0.5 * u, -0.6 * u, -0.6 * u, 0.4 * u, 1.2 * u, 1.2 * u)
        side_box(e, "glint", s, 0.72 * u, -0.6 * u, -0.7 * u, 0.25 * u, 0.4 * u, 0.4 * u)
        for i in range(3):
            side_box(head, dark, s, 0.5 * u + i * 0.55 * u, 0.75 * u, -4.75 * u, 0.35 * u, 0.7 * u, 0.5 * u)
        for i in range(2):                                                    # palps under the mouth
            q = kid(head, (s * (0.5 + i * 0.6) * u, 1.5 * u, -4.0 * u), (-0.6 - i * 0.2, 0, s * -0.1))
            q.box("aj_joint", -0.2 * k, 0, -0.2 * k, 0.4 * k, 1.3 * k, 0.4 * k)
            kid(q, (0, 1.2 * k, 0), (0.9, 0, 0)).box(dark, -0.16 * k, 0, -0.16 * k, 0.32 * k, 1.0 * k, 0.32 * k)
        n = "l" if s > 0 else "r"
        m = head.add(Part(f"claw_{n}", (s * 1.7 * u, 0.9 * u, -4.4 * u), (0, s * 0.35, 0)))
        J = j * k
        jd = W.dk("aj_jaw")
        m.box("aj_joint", -0.75 * J, -0.65 * J, -0.6 * J, 1.5 * J, 1.3 * J, 1.0 * J, s < 0)
        m.box("aj_jaw", -0.62 * J, -0.55 * J, -1.9 * J, 1.24 * J, 1.1 * J, 1.6 * J, s < 0)
        m.box("aj_jaw", -0.55 * J, -0.45 * J, -3.0 * J, 1.1 * J, 0.9 * J, 1.4 * J, s < 0)
        for i in range(3):                                                    # teeth on the inner edge
            q = kid(m, (-s * 0.5 * J, 0, (-1.0 - i * 0.75) * J), (0, 0, 0))
            side_box(q, "tooth", -s, 0, -0.22 * J, -0.22 * J, (0.55 + 0.12 * i) * J, 0.44 * J, 0.44 * J)
        side_box(m, jd, s, 0.45 * J, -0.6 * J, -2.4 * J, 0.35 * J, 0.4 * J, 2.0 * J)
        tip = m.add(Part(f"claw_{n}_tip", (0, 0, -2.9 * J), (0, s * 0.75, 0)))
        tip.box("aj_jaw", -0.45 * J, -0.4 * J, -1.4 * J, 0.9 * J, 0.8 * J, 1.7 * J, s < 0)
        q = kid(tip, (0, 0, -1.3 * J), (0, s * 0.35, 0))
        q.box("tooth", -0.3 * J, -0.28 * J, -1.4 * J, 0.6 * J, 0.56 * J, 1.6 * J, s < 0)
        side_box(kid(tip, (-s * 0.4 * J, 0, -0.7 * J)), "tooth", -s, 0, -0.2 * J, -0.2 * J, 0.5 * J, 0.4 * J, 0.4 * J)
        a = head.add(Part(f"ear_{n}", (s * 1.2 * u, -2.4 * u, -4.2 * u), (-0.5, -s * 0.5, 0)))
        a.box(dark, -0.5 * k, -0.5 * k, -0.6 * k, 1.0 * k, 1.0 * k, 1.0 * k, s < 0)
        a.box("aj_joint", -0.3 * k, -0.3 * k, -3.2 * k, 0.6 * k, 0.6 * k, 3.2 * k, s < 0)
        a2 = a.add(Part(f"ear_{n}_tip", (0, 0, -3.1 * k), (1.1, 0, 0)))
        for i in range(5):
            ww = 0.62 - i * 0.03
            a2.box(plate if i % 2 else "aj_joint", -ww * k / 2, -ww * k / 2, -(i + 1) * 0.75 * k, ww * k, ww * k, 0.62 * k, s < 0)
            a2.box(dark, -0.15 * k, -0.15 * k, -(i + 1) * 0.75 * k, 0.3 * k, 0.3 * k, 0.8 * k, s < 0)
        a2.box(glow, -0.38 * k, -0.38 * k, -4.4 * k, 0.76 * k, 0.76 * k, 0.8 * k, s < 0)
    head.box(glow, -0.9 * u, 0.55 * u, -4.85 * u, 1.8 * u, 0.4 * u, 0.4 * u)
    head.box(plate, -1.5 * u, -0.5 * u, -5.0 * u, 3.0 * u, 1.1 * u, 0.7 * u)     # upper lip plate
    for i in range(3):                                                        # three small eyes on the brow
        head.box(glow, (-0.9 + i * 0.7) * u, (-2.35 if i != 1 else -2.7) * u, -4.7 * u, 0.4 * u, 0.4 * u, 0.4 * u)


def gaster(p, plate, dark, joint, w, h, l, k, glow=None, last=False):
    """One abdomen ring: a rounded hull, an overlapping back plate with a raised rim, a belly plate, bristles."""
    hull(p, plate, w, h, l + 0.3 * k, y=-0.1 * h)
    q = kid(p, (0, -h * 0.5, l * 0.05), (0.06, 0, 0))
    q.box(plate, -w * 0.40, -0.45 * k, 0, w * 0.8, 0.9 * k, l * 0.9)
    q.box(dark, -w * 0.42, -0.6 * k, l * 0.72, w * 0.84, 0.7 * k, l * 0.2)
    for s in (1, -1):
        r = kid(p, (s * w * 0.42, -h * 0.36, l * 0.05), (0.04, 0, s * 0.8))
        r.box(plate, -w * 0.16, -0.4 * k, 0, w * 0.32, 0.8 * k, l * 0.88, s < 0)
        r.box(dark, -w * 0.17, -0.55 * k, l * 0.7, w * 0.34, 0.6 * k, l * 0.2, s < 0)
        for i in range(2):
            lock(p, joint, (s * w * 0.40, -h * 0.42 + i * h * 0.34, l * 0.75), (0.9, 0, s * 0.9), 0.32 * k, 1.5 * k, 0.24 * k, up=False)
        sb(p, joint, s, w * 0.46, -h * 0.05, l * 0.3, w * 0.06, h * 0.1, l * 0.12)             # breathing holes
        if glow:
            for i in range(3):
                sb(kid(p, (s * w * 0.46, -h * 0.22 + i * h * 0.17, l * (0.25 + 0.12 * (i % 2))), (0.2 * (i - 1), 0, 0)), glow, s, 0, -h * 0.07, 0, w * 0.07, h * 0.13, l * (0.55 - 0.1 * i))
    p.box(joint, -w * 0.32, h * 0.34, l * 0.08, w * 0.64, h * 0.08, l * 0.8)
    if not last:
        p.box(joint, -w * 0.36, -h * 0.42, l - 0.1 * k, w * 0.72, h * 0.74, 0.6 * k)


def ant(k=1.0, plate="aj_chitin", head_k=1.0, jaw_k=1.0, gaster_mat="aj_chitin", gaster_k=1.0, glow="aj_amber",
        gaster_glow=False, wings=False, spikes=False):
    """One Amberjaw caste: head, a thorax in three plated humps, a pinched waist, a ringed abdomen, elbowed antennae,
    six spined legs, amber in the joints."""
    root = Part("root")
    hip = 24 - 7.5 * k
    dark = "aj_dark" if plate != "aj_dark" else W.dk("aj_dark")
    body = root.add(Part("body", (0, hip, 0)))
    for z, d, w, h, y in ((-4.7, 3.0, 4.6, 4.4, -1.5), (-2.1, 2.6, 4.2, 4.0, -1.6), (0.5, 3.4, 4.0, 3.9, -1.5)):
        hull(body, plate, w * k, h * k, d * k, y=y * k, z=z * k)
        q = kid(body, (0, (y - h / 2) * k, z * k), (0.10, 0, 0))
        q.box(dark, -w * 0.36 * k, -0.35 * k, d * 0.1 * k, w * 0.72 * k, 0.8 * k, d * 0.8 * k)
        q.box(plate, -w * 0.24 * k, -0.7 * k, d * 0.3 * k, w * 0.48 * k, 0.7 * k, d * 0.55 * k)
        for s in (1, -1):
            sb(kid(body, (s * w * 0.5 * k, (y - 0.4) * k, (z + d * 0.2) * k), (0.35, 0, 0)), glow, s, -0.2 * k, 0, 0, 0.35 * k, 0.5 * k, d * 0.6 * k)
            lock(body, "aj_joint", (s * w * 0.36 * k, (y - h * 0.44) * k, (z + d * 0.6) * k), (-0.4, 0, s * 0.4), 0.28 * k, 1.6 * k, 0.2 * k, up=True)
    body.box("aj_joint", -1.6 * k, -2.8 * k, -4.0 * k, 3.2 * k, 3.4 * k, 7.6 * k)
    for i, (r, z) in enumerate(((1.7, 3.7), (2.2, 4.4), (1.6, 5.1))):             # pinched waist with its node
        hull(body, "aj_joint" if i != 1 else plate, r * k, r * k, 0.9 * k, y=-0.95 * k, z=z * k, ends=False)
    if spikes:
        for s in (1, -1):
            sp = body.add(Part(f"spike_{'l' if s > 0 else 'r'}", (s * 1.6 * k, -4 * k, -1 * k), (-0.6, 0, s * 0.5)))
            A.shard(sp, "aj_jaw", (0, 0.4 * k, 0), (0, 0, 0), 1.0 * k, 3.6 * k)
            for z, l in ((-3.6, 2.2), (2.0, 2.4)):
                A.shard(body, "aj_jaw", (s * 1.7 * k, -3.2 * k, z * k), (-0.6, 0, s * 0.8), 0.7 * k, l * k)
    g, gd = gaster_k * k, "aj_dark" if gaster_mat != "aj_dark" else W.dk("aj_dark")
    t1 = body.add(Part("tail1", (0, -1.2 * k, 5.2 * k), (-0.12, 0, 0)))
    gaster(t1, gaster_mat, gd, "aj_joint", 4.6 * g, 4.6 * g, 3.2 * g, g)
    t2 = t1.add(Part("tail2", (0, 0, 3.5 * g)))
    gaster(t2, gaster_mat, gd, "aj_joint", 5.8 * g, 5.7 * g, 3.4 * g, g, glow if gaster_glow else None)
    if gaster_glow:                                                           # the acid sac shows through the back
        for i in range(4):
            t2.box(glow, (-1.6 + (i % 2) * 1.7) * g, -3.95 * g, (0.5 + (i // 2) * 1.3) * g, 1.4 * g, 0.9 * g, 1.0 * g)
    t3 = t2.add(Part("tail3", (0, 0, 3.4 * g), (-0.1, 0, 0)))
    gaster(t3, gaster_mat, gd, "aj_joint", 4.2 * g, 4.2 * g, 2.0 * g, g, glow if gaster_glow else None, last=True)
    hull(t3, gd, 2.8 * g, 2.8 * g, 1.2 * g, y=-0.2 * g, z=1.9 * g)
    q = kid(t3, (0, -0.1 * g, 2.9 * g), (-0.15, 0, 0))
    q.box("aj_jaw", -0.45 * k, -0.45 * k, 0, 0.9 * k, 0.9 * k, 1.0 * k)
    q.box("tooth", -0.25 * k, -0.25 * k, 0.9 * k, 0.5 * k, 0.5 * k, 1.4 * k)
    head = body.add(Part("head", (0, -2.0 * k, -4.4 * k), (0.12, 0, 0)))
    hull(head, "aj_joint", 2.2 * k, 2.2 * k, 1.8 * k, z=-0.8 * k)
    ant_head(head, k, head_k, jaw_k, plate, glow)
    for name, s, zz in SPOTS6:
        jointed_leg(root, name, s, (2.0 * k, hip - 0.6 * k, (zz * 2.4 - 1.0) * k), -zz * 0.55, 5.0 * k, 0.75, 0.28,
                    1.15 * k, (plate, dark, "aj_joint"))
    if wings:
        for s in (1, -1):
            n = "l" if s > 0 else "r"
            w = body.add(Part(f"wing_{n}", (s * 1.4 * k, -4.4 * k, -2.0 * k), (0, -s * 0.5, 0)))
            insect_wing(w, s, 13.0 * k, 4.6 * k, "aj_joint", "aj_wing", k)
            w2 = body.add(Part(f"wing_{n}2", (s * 1.4 * k, -4.2 * k, 0.4 * k), (0, -s * 0.9, 0)))
            insect_wing(w2, s, 9.4 * k, 3.6 * k, "aj_joint", "aj_wing", k * 0.9)
    return root


def amberjaw_worker():
    return ant(0.95)


def amberjaw_soldier():
    return ant(1.3, plate="aj_red", head_k=1.45, jaw_k=1.7, gaster_mat="aj_chitin", gaster_k=0.95, spikes=True)


def amberjaw_spitter():
    return ant(1.1, plate="aj_chitin", head_k=0.95, jaw_k=0.7, gaster_mat="aj_chitin", gaster_k=1.45, glow="aj_acid",
               gaster_glow=True)


def amberjaw_drone():
    return ant(0.9, plate="aj_dark", head_k=1.05, jaw_k=0.8, gaster_mat="aj_red", gaster_k=0.85, wings=True)


def ossara():
    """The Brood Queen: an ant's front half held high, a crown of horns, two raking arms, and an abdomen the size
    of a cart, honey-coloured where the plates have been pushed apart by eggs. Form 2 lights the seams."""
    pl, dark, bone = "os_plate", W.dk("os_plate"), "os_crown"
    root = Part("root")
    body = root.add(Part("body", (0, 12, -4)))
    for z, d, w, h, y in ((-6.4, 5.2, 9.0, 8.2, -2.0), (-2.0, 4.6, 8.4, 7.8, -2.2), (2.2, 6.0, 7.6, 7.2, -1.6)):
        hull(body, pl, w, h, d, y=y, z=z)
        q = kid(body, (0, y - h / 2, z), (0.08, 0, 0))
        q.box("aj_dark", -w * 0.38, -0.8, d * 0.08, w * 0.76, 1.6, d * 0.84)
        q.box(pl, -w * 0.24, -1.5, d * 0.25, w * 0.48, 1.2, d * 0.6)
        for s in (1, -1):
            sb(kid(body, (s * w * 0.5, y - 0.6, z + d * 0.18), (0.3, 0, 0)), "aj_amber", s, -0.2, 0, 0, 0.45, 0.8, d * 0.6)
            q = kid(body, (s * w * 0.44, y - h * 0.3, z + d * 0.1), (0, 0, s * 0.7))
            q.box(pl, -1.6, -0.5, 0, 3.2, 1.0, d * 0.8, s < 0)
            q.box(dark, -1.7, -0.65, d * 0.6, 3.4, 0.7, d * 0.2, s < 0)
    body.box("aj_joint", -3.2, -4.6, -5, 6.4, 6.6, 13)
    for s in (1, -1):
        for k in range(3):
            sp = body.add(Part(f"spine_{'l' if s > 0 else 'r'}{k}", (s * 2.6, -6.6, -4 + k * 4), (-0.5, 0, s * 0.6)))
            A.shard(sp, bone, (0, 0.6, 0), (0, 0, 0), 1.4, 5.4 - k * 0.7)
            A.shard(sp, bone, (0, -0.2, 0.8), (-0.5, 0, s * 0.3), 0.8, 2.6 - k * 0.3)
    neck = body.add(Part("neck", (0, -3.5, -5.5), (0.5, 0, 0)))                 # neck and head, held up
    for i in range(5):
        w = 6.0 - i * 0.3
        neck.box("aj_joint" if i % 2 else pl, -w / 2, -6.8 + i * 1.7 - 0.2, -w / 2, w, 1.7, w)
        if i % 2 == 0:
            for s in (1, -1):
                A.shard(neck, bone, (s * w * 0.4, -6.2 + i * 1.7, w * 0.3), (-0.9, 0, s * 0.6), 0.7, 2.2)
    head = neck.add(Part("head", (0, -7, 0), (-0.35, 0, 0)))
    hull(head, pl, 8.0, 6.4, 7.2, y=-1.4, z=-6.5)
    head.box("aj_dark", -2.4, -5.5, -5.8, 4.8, 1.4, 6)
    head.box(pl, -1.2, -6.1, -5.0, 2.4, 1.0, 5.0)
    head.box(pl, -2.3, -0.8, -7.4, 4.6, 1.8, 1.4)
    head.box("aj_amber", -1.4, 0.7, -7.2, 2.8, 0.7, 0.6)
    for i, (x, y) in enumerate(((1.4, -5.2), (3.2, -4.4), (4.4, -3.0))):       # crown
        for s in (1, -1):
            c = head.add(Part(f"crown_{'l' if s > 0 else 'r'}{i}", (s * x, y, -0.6), (-0.55, 0, s * (0.15 + i * 0.42))))
            l = 6.5 - i * 1.3
            c.box(pl, -0.95, -0.9, -0.95, 1.9, 1.5, 1.9, s < 0)
            c.box(bone, -0.7, -l * 0.55, -0.7, 1.4, l * 0.55, 1.4, s < 0)
            c.box(bone, -0.5, -l, -0.5, 1.0, l * 0.5, 1.0, s < 0)
            c.box("aj_joint", -0.8, -l * 0.55, -0.8, 1.6, 0.5, 1.6, s < 0)
            c.box("aj_amber", -0.35, -l - 1.0, -0.35, 0.7, 1.1, 0.7, s < 0)
            A.shard(c, bone, (0, -l * 0.5, -0.4), (0.6, 0, 0), 0.6, 1.8)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        q = kid(head, (s * 2.9, -1.6, -2.6), (0.05, s * -0.2, s * 0.1))            # heavy cheeks
        hull(q, pl, 4.0, 5.2, 4.4, z=-1.6)
        e = kid(head, (s * 3.7, -2.0, -4.7), (0.1, s * -0.35, s * 0.12))
        e.box("aj_dark", -0.8, -1.7, -1.7, 1.4, 3.4, 3.4, s < 0)
        side_box(e, "aj_eye", s, 0.3, -1.35, -1.35, 0.6, 2.7, 2.7)
        side_box(e, "aj_eye", s, 0.7, -0.9, -0.9, 0.5, 1.8, 1.8)
        side_box(e, "aj_amber", s, 1.0, -0.8, -0.8, 0.35, 0.9, 0.9)
        kid(e, (0, -1.6, -0.2), (0.2, 0, s * 0.3)).box(dark, -1.0, -0.6, -1.9, 2.2, 0.9, 3.6, s < 0)
        for i in range(2):
            q = kid(head, (s * (0.8 + i * 0.9), 1.6, -5.6), (-0.7 - i * 0.2, 0, s * -0.1))
            q.box("aj_joint", -0.35, 0, -0.35, 0.7, 2.0, 0.7)
            kid(q, (0, 1.9, 0), (1.0, 0, 0)).box("aj_dark", -0.27, 0, -0.27, 0.54, 1.6, 0.54)
        m = head.add(Part(f"claw_{n}", (s * 2.6, 1.0, -6.2), (0, s * 0.4, 0)))
        m.box("aj_joint", -1.2, -1.1, -0.9, 2.4, 2.2, 1.6, s < 0)
        m.box(bone, -1.0, -0.9, -2.8, 2.0, 1.8, 2.4, s < 0)
        m.box(bone, -0.85, -0.75, -4.6, 1.7, 1.5, 2.2, s < 0)
        for i in range(4):
            side_box(kid(m, (-s * 0.75, 0, -1.2 - i * 0.95), (0, s * 0.2, 0)), "tooth", -s, 0, -0.35, -0.35, 0.8 + 0.2 * (i % 2), 0.7, 0.7)
        tip = m.add(Part(f"claw_{n}_tip", (0, 0, -4.4), (0, s * 0.8, 0)))
        tip.box(bone, -0.7, -0.6, -2.4, 1.4, 1.2, 2.8, s < 0)
        q = kid(tip, (0, 0, -2.2), (0, s * 0.35, 0))
        q.box("tooth", -0.45, -0.4, -2.2, 0.9, 0.8, 2.4, s < 0)
        a = head.add(Part(f"ear_{n}", (s * 1.6, -4.6, -6.0), (-0.6, -s * 0.55, 0)))
        a.box("aj_dark", -0.7, -0.7, -0.8, 1.4, 1.4, 1.4, s < 0)
        a.box("aj_joint", -0.4, -0.4, -5, 0.8, 0.8, 5, s < 0)
        a2 = a.add(Part(f"ear_{n}_tip", (0, 0, -4.8), (1.0, 0, 0)))
        for i in range(6):
            a2.box(pl if i % 2 else "aj_joint", -0.42, -0.42, -(i + 1) * 1.0, 0.84, 0.84, 0.8, s < 0)
        a2.box("aj_dark", -0.2, -0.2, -6.2, 0.4, 0.4, 6.2, s < 0)
        a2.box("aj_amber", -0.5, -0.5, -7.0, 1.0, 1.0, 1.0, s < 0)
        arm = body.add(Part(f"arm_{n}", (s * 4.6, -3, -5), (-0.7, 0, s * -0.35)))    # raking arms
        arm.box(pl, -1.5, -1.4, -1.5, 3.0, 2.8, 3.0, s < 0)
        arm.box(pl, -1.2, 0, -1.2, 2.4, 7, 2.4, s < 0)
        arm.box(dark, -1.45, 1.4, -1.0, 2.9, 3.8, 2.0, s < 0)
        arm.box("aj_joint", -1.4, 6.4, -1.4, 2.8, 1.6, 2.8, s < 0)
        for i in range(3):
            A.shard(arm, bone, (s * 1.0, 1.8 + i * 1.6, 0.6), (0.4, 0, s * 1.6), 0.6, 1.8)
        fore = arm.add(Part(f"arm_{n}_blade", (0, 7.4, 0), (-1.0, 0, 0)))
        fore.box(pl, -1.0, 0, -0.9, 2.0, 3.4, 1.9, s < 0)
        fore.box(pl, -0.8, 3, -0.8, 1.6, 3.2, 1.6, s < 0)
        fore.box(bone, -0.5, 1, -2.2, 1.0, 6.0, 1.6, s < 0)
        q = kid(fore, (0, 6.8, -1.4), (0.18, 0, 0))
        q.box(bone, -0.42, 0, -0.7, 0.84, 3.4, 1.4, s < 0)
        q = kid(q, (0, 3.2, 0), (0.25, 0, 0))
        q.box("tooth", -0.3, 0, -0.5, 0.6, 2.4, 0.9, s < 0)
        for i in range(5):                                                    # saw teeth along the blade
            kid(fore, (0, 1.6 + i * 1.3, -2.1), (0.5, 0, 0)).box("tooth", -0.25, -0.35, -0.9, 0.5, 0.7, 1.1)
        w = body.add(Part(f"wing_{n}", (s * 2.6, -7, 2), (0.25, -s * 1.0, -s * 0.25)))   # torn stubs of the wings she no longer needs
        side_box(w, "aj_joint", s, 0, -0.4, -0.6, 5, 0.8, 1.2)
        side_box(w, "aj_joint", s, 4.6, -0.3, -0.5, 4.6, 0.6, 0.9)
        for i in range(6):
            q = kid(w, (s * (0.5 + i * 1.5), 0, 0.2), (0.05 * (-1) ** i, s * 0.2, 0))
            l = (4.0, 5.2, 2.6, 4.4, 1.6, 2.6)[i]
            side_box(q, "aj_wing", s, 0, -0.1, 0, 1.4, 0.2, l)
            side_box(q, "aj_joint", s, 0, -0.16, 0, 0.3, 0.32, l + 0.6)
    prev, pv = body, (0, -1, 7.5)                                              # abdomen: tail1..tail5, resting on the floor
    od = W.dk("os_belly")
    for i, (r, ln) in enumerate(((4.6, 5.5), (7.0, 7.5), (7.8, 8.5), (6.2, 7), (3.6, 5))):
        t = prev.add(Part(f"tail{i + 1}", pv, (0.1 if i == 0 else 0.0, 0, 0)))
        up, dn = r * 0.95, min(r, 7.4)
        t.box("os_belly", -r, -up * 0.6, 0, r * 2, up * 0.6 + dn * 0.6, ln)
        t.box("os_belly", -r * 0.72, -up, 0.2, r * 1.44, up + dn, ln - 0.4)
        t.box(od, -r * 0.6, dn - 0.5, 0.5, r * 1.2, 0.55, ln - 1.2)
        for j in range(3):                                                    # stretch marks between the plates
            for s in (1, -1):
                sb(t, od, s, r - 0.15, -up * 0.3 + j * r * 0.32, 0.3, 0.3, 0.5, ln - 0.6)
        q = kid(t, (0, -up - 0.2, 0.4), (0.05, 0, 0))                           # back plates in three steps, rims lifted
        q.box(pl, -r * 0.8, -0.8, 0, r * 1.6, 1.8, ln - 1.2)
        q.box(pl, -r * 0.5, -1.7, 0.6, r * 1.0, 1.2, ln - 2.4)
        q.box("aj_dark", -r * 0.82, -1.0, ln - 2.6, r * 1.64, 1.2, 1.2)
        A.shard(q, bone, (0, -1.4, ln * 0.55), (-0.7, 0, 0), 1.0, 2.4)
        for s in (1, -1):
            q = kid(t, (s * r * 0.92, -up * 0.62, 0.6), (0.04, 0, s * 0.62))
            q.box(pl, -r * 0.30, -0.7, 0, r * 0.62, 1.5, ln - 1.4, s < 0)
            q.box("aj_dark", -r * 0.31, -0.9, ln - 2.8, r * 0.64, 1.1, 1.1, s < 0)
            q = kid(t, (s * (r + 0.1), -up * 0.32, 1.2), (0, 0, s * 0.06))
            side_box(q, pl, s, -0.3, 0, 0, 0.9, r * 0.62, ln - 2.8)
            side_box(q, "aj_dark", s, 0.3, r * 0.44, 0.2, 0.5, r * 0.16, ln - 3.2)
            for z in range(2):                                                # eggs glowing through the skin
                for y in range(2):
                    kid(t, (s * (r + 0.0), r * (0.36 + 0.26 * y), 1.6 + z * ln * 0.42 + y * 0.7), (0.4 * (z - y), 0, 0)).box("aj_amber", -0.3, -0.75, -0.6, 0.6, 1.5, 1.2)
        prev, pv = t, (0, 0, ln - 0.3)
    hull(prev, "aj_dark", 3.6, 3.6, 1.6, z=4.2)
    prev.box("aj_jaw", -0.9, -0.9, 5.4, 1.8, 1.8, 1.4)
    q = kid(prev, (0, 0, 6.6), (0.15, 0, 0))
    q.box("tooth", -0.5, -0.5, 0, 1.0, 1.0, 2.6)
    for name, s, zz in SPOTS6:
        jointed_leg(root, name, s, (4.0, 11.5, -4.5 + zz * 4.6), -zz * 0.5, 9.5, 0.75, 0.25, 2.2,
                    (pl, "aj_dark", "aj_joint"), bone)
    return root


def veyrax():
    """The heir: upright, ivory shell still soft, four arms ending in blades, long folded wings, a swept-back
    crest and a barbed tail. Leaner than anything else in the nest."""
    sh, sd, un, bl_, am = "vx_shell", W.dk("vx_shell"), "vx_under", "vx_blade", "aj_amber"
    root = Part("root")
    body = root.add(Part("body", (0, 13, 0), (0.18, 0, 0)))
    for i in range(5):                                                        # a banded waist, muscle showing between the bands
        w = 4.6 + abs(i - 2) * 0.45
        body.box(sd if i % 2 else un, -w / 2, -5.4 + i * 1.15, -1.9, w, 1.15, 3.8)
        kid(body, (0, -5.2 + i * 1.15, -1.9), (0.15, 0, 0)).box(sh, -w * 0.36, 0, -0.45, w * 0.72, 0.8, 0.8)
    body.box(sh, -3.2, -0.6, -2.2, 6.4, 2.4, 4.4)
    for s in (1, -1):                                                         # hip plates
        q = kid(body, (s * 2.9, -0.8, 0), (0, 0, s * -0.3))
        q.box(sh, -0.8, -0.6, -2.4, 1.8, 3.6, 4.8, s < 0)
        q.box(sd, -0.4, 2.4, -1.8, 1.4, 1.6, 3.6, s < 0)
    kid(body, (0, 0.2, -2.3), (0.05, 0, 0)).box(sh, -1.4, 0, -0.5, 2.8, 3.6, 0.9)
    body.box(un, -3.6, -12.0, -2.4, 7.2, 6.6, 4.8)                               # ribcage under the plates
    for s in (1, -1):
        q = kid(body, (s * 0.35, -12.4, -2.5), (0.12, s * -0.24, s * 0.03))        # breastplates, ribs below, amber in every seam
        side_box(q, sh, s, 0.1, 0, -0.9, 3.8, 3.4, 1.6)
        side_box(q, sd, s, 0.4, 3.0, -1.05, 3.2, 0.6, 1.2)
        side_box(q, am, s, 0.0, 0.4, -0.7, 0.35, 3.4, 0.8)
        for i in range(3):
            q = kid(body, (s * 0.6, -8.6 + i * 1.05, -2.3), (0.05, s * -0.3, s * 0.18))
            side_box(q, sh, s, 0, 0, -0.5, 3.0 - i * 0.4, 0.7, 1.0)
            side_box(q, am, s, 0.2, 0.68, -0.2, 2.2 - i * 0.4, 0.3, 0.5)
        q = kid(body, (s * 0.3, -12.6, 2.2), (-0.06, s * 0.15, 0))                 # back plates
        side_box(q, sh, s, 0, 0, -0.4, 3.6, 4.0, 1.4)
        side_box(q, sh, s, 0.2, 4.2, -0.6, 2.8, 2.2, 1.2)
        A.pauldron(body, s, (s * 4.4, -12.9, 0), 3.6, 5.0, sh, sd, lames=3, tilt=0.3, h=1.3)
        sp = body.add(Part(f"spine_{'l' if s > 0 else 'r'}", (s * 4.8, -13.4, 0), (-0.3, 0, s * 0.7)))
        A.shard(sp, bl_, (0, 0.6, 0), (0, 0, 0), 1.2, 5.2)
        A.shard(sp, bl_, (0, 0.2, 1.4), (-0.4, 0, s * 0.2), 0.9, 3.4)
        A.shard(sp, bl_, (0, 0.2, -1.4), (0.3, 0, s * 0.2), 0.8, 2.6)
    A.scutes(body, sd, -12.6, (3.0, 3.0, 1), 1.6, 1.0)
    for i in range(5):
        A.shard(body, bl_, (0, -11.8 + i * 2.2, 2.8), (-1.2, 0, 0), 0.7, 2.0)
    head = body.add(Part("head", (0, -12, 0)))
    for i in range(4):
        w = 2.8 - i * 0.12
        head.box(un if i % 2 else sd, -w / 2, -0.4 - i * 0.75, -1.4 - i * 0.1, w, 0.85, 2.8)
    hull(head, sh, 4.8, 4.6, 5.6, y=-4.8, z=-3.8)
    head.box(sh, -1.7, -7.6, -2.8, 3.4, 1.0, 5.8)
    kid(head, (0, -7.2, -3.2), (0.42, 0, 0)).box(sh, -1.0, -0.2, -1.4, 2.0, 1.4, 4.6)      # brow keel
    head.box(sh, -1.5, -3.6, -4.9, 3.0, 1.9, 2.4)
    head.box(sd, -1.1, -2.0, -4.6, 2.2, 0.7, 2.2)
    for i in range(4):
        head.box("tooth", -0.9 + i * 0.5, -1.7, -4.95, 0.3, 0.75, 0.3)
    jw = kid(head, (0, -1.6, -1.8), (0.10, 0, 0))
    jw.box(sd, -1.3, 0, -2.8, 2.6, 0.9, 3.0)
    jw.box("socket", -0.9, -0.3, -2.6, 1.8, 0.5, 2.6)
    for i in range(4):
        jw.box("tooth", -0.85 + i * 0.48, -0.75, -2.75, 0.28, 0.8, 0.28)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        A.eye(head, s, (1.35, -4.6, -3.9), 1.9, 0.95, ("socket", am), yaw=0.42, tilt=0.42, brow=sh)     # slanted eyes
        q = kid(head, (s * 2.1, -3.8, -1.6), (0.15, s * -0.2, s * 0.08))            # cheek plates swept back
        q.box(sh, -0.5, -0.8, -2.0, 1.1, 2.4, 3.8, s < 0)
        q.box(sd, -0.35, -0.2, 1.4, 0.9, 1.2, 1.8, s < 0)
        side_box(head, am, s, 0.8, -6.75, -3.4, 0.4, 0.4, 1.4)
        c = head.add(Part(f"ear_{n}", (s * 1.8, -6.8, 0.6), (-1.05, s * 0.25, s * 0.15)))   # crest blades
        c.box(sh, -0.8, -3.6, -0.8, 1.6, 4.2, 1.7, s < 0)
        c.box(sh, -0.6, -7.5, -0.6, 1.2, 4.2, 1.3, s < 0)
        c.box(sd, -0.95, -3.7, -0.95, 1.9, 0.6, 2.0, s < 0)
        q = kid(c, (0, -7.2, 0), (0.22, 0, 0))
        q.box(bl_, -0.4, -3.2, -0.4, 0.8, 3.4, 0.9, s < 0)
        c.box(am, -0.2, -6.6, -0.95, 0.4, 5.0, 0.4, s < 0)
        c2 = kid(head, (s * 2.2, -5.8, 1.4), (-1.25, s * 0.5, s * 0.5))            # a second, shorter pair below
        A.shard(c2, sh, (0, 0.3, 0), (0, 0, 0), 1.2, 6.0, bl_)
        m = head.add(Part(f"claw_{n}", (s * 1.5, -1.6, -4.6), (0.2, s * 0.35, 0)))
        m.box(sd, -0.5, -0.5, -0.8, 1.0, 1.0, 1.4, s < 0)
        m.box(bl_, -0.4, -0.4, -2.0, 0.8, 0.8, 1.6, s < 0)
        q = kid(m, (0, 0, -1.9), (0, s * 0.7, 0))
        q.box(bl_, -0.28, -0.28, -1.5, 0.56, 0.56, 1.7, s < 0)
        an = kid(head, (s * 1.0, -6.8, -3.2), (-0.9, s * -0.4, 0))                 # thin feelers lying back
        for i in range(3):
            an.box(un, -0.16, -0.16, -0.2, 0.32, 0.32, 3.0)
            an = kid(an, (0, 0, 2.8), (0.35, 0, 0))
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        arm = body.add(Part(f"arm_{n}", (s * 4.75, -10.5, 0), (0, 0, 0)))
        A.limb(arm, un, 6.6, 2.2, 1.6, 2.4, 1.8, s, y=-0.6)
        arm.box(sh, -1.4, 0.4, -1.6, 2.8, 4.0, 1.8, s < 0)
        side_box(arm, sh, s, 0.6, 0.0, -1.3, 1.0, 4.6, 2.8)
        side_box(arm, am, s, 1.45, 1.0, -0.2, 0.3, 2.8, 0.4)
        bl = arm.add(Part(f"arm_{n}_blade", (0, 6.6, 0), (-0.75, 0, 0)))
        bl.box(un, -1.0, -1.0, -1.0, 2.0, 1.8, 2.0, s < 0)
        A.limb(bl, sh, 6.0, 2.6, 1.8, 2.7, 1.9, s)
        side_box(bl, sd, s, 0.9, 0.6, -0.9, 0.6, 4.2, 1.8)
        for j, (y, l) in enumerate(((0.2, 5.0), (1.6, 6.4), (3.2, 5.0))):          # elbow blade, stepped and hooked
            q = kid(bl, (0, y, 1.0), (0.32 + j * 0.10, 0, 0))
            q.box(bl_, -0.4 + j * 0.05, 0, 0, 0.8 - j * 0.1, l, 1.3)
        A.hand(bl, s, 2.3, sd, bl_, fingers=3, fl=2.8, curl=0.28, palm=1.4, y=5.8, claw=2.2, splay=0.16)
        low = body.add(Part(f"arm2_{n}", (s * 3.6, -7.4, -1.6), (-0.9, 0, s * -0.5)))       # second pair, folded
        A.limb(low, un, 5.2, 1.7, 1.2, 1.8, 1.3, s, y=-0.4)
        low.box(sh, -1.0, 0.4, -1.15, 2.0, 3.6, 1.0, s < 0)
        l2 = low.add(Part(f"arm2_{n}_fore", (0, 5.0, 0), (-1.2, 0, s * 0.5)))
        A.limb(l2, sh, 4.2, 1.6, 1.1, 1.6, 1.2, s, y=-0.4)
        for i in range(3):
            A.shard(l2, bl_, (0, 0.8 + i * 1.1, 0.6), (-1.9, 0, 0), 0.4, 1.3)
        A.hand(l2, s, 1.3, sd, bl_, fingers=2, fl=1.6, curl=0.3, palm=0.7, y=3.8, claw=1.6, splay=0.2)
        w = body.add(Part(f"wing_{n}", (s * 1.6, -11.8, 3.0), (0.25, -s * 1.05, 0)))
        insect_wing(w, s, 14.6, 5.6, sh, "aj_wing", 1.2)
        w2 = body.add(Part(f"wing_{n}2", (s * 1.4, -9.6, 3.0), (0.4, -s * 1.25, 0)))
        insect_wing(w2, s, 10.8, 4.2, sh, "aj_wing", 1.0)
        p = A.named_leg(root, (f"leg_{n}",), (s * 2.1, 13.2, 0), s, 9.5, [(-0.48, 0.40, 3.6, 2.4, 4.2, 2.6, un), (0.72, 0.36, 2.2, 1.5, 2.6, 1.6, un), (-0.30, 0.24, 1.5, 1.7, 1.6, 1.7, un)])
        p[0].box(sh, -1.95, -1.4, -2.3, 3.9, 5.0, 2.6, s < 0)                     # thigh and shin shells, knee spur, clawed toes
        side_box(p[0], sh, s, 1.0, -1.0, -1.8, 1.1, 5.2, 3.6)
        side_box(p[0], am, s, 2.0, 0.4, -0.4, 0.3, 3.0, 0.5)
        A.shard(p[1], bl_, (0, 0.6, -1.0), (0.5, 0, 0), 1.0, 3.2)
        p[1].box(sh, -1.3, 0.2, -1.6, 2.6, 3.6, 1.6, s < 0)
        A.shard(p[1], bl_, (0, 3.6, 1.0), (-2.2, 0, 0), 0.8, 2.4)
        p[2].box(sh, -0.95, 0.0, -1.15, 1.9, 1.8, 1.0, s < 0)
        A.paw(p[2], s, 2.6, 3.4, sd, sh, bl_, toes=3, h=1.3, cl=1.7)
    seg = pv = None
    prev, pv = body, (0, -1.6, 2.0)
    for k in range(5):                                                        # tail: armoured rings, a barbed blade at the end
        ww = max(0.7, 2.8 - k * 0.36)
        t = prev.add(Part(f"tail{k + 1}", pv, (-0.35 if k == 0 else -0.08, 0, 0)))
        t.box(un, -ww * 0.36, -ww * 0.36, 0, ww * 0.72, ww * 0.72, 4.4)
        for i in range(3):
            z = 0.1 + i * 1.45
            t.box(sh, -ww / 2, -ww * 0.55, z, ww, ww * 0.7, 1.15)
            t.box(sd, -ww * 0.4, ww * 0.12, z + 0.1, ww * 0.8, ww * 0.36, 0.9)
            A.shard(t, bl_, (0, -ww * 0.4, z + 0.6), (-0.9, 0, 0), 0.45, 1.3)
        prev, pv = t, (0, 0, 4.2)
    prev.box(sh, -0.8, -1.0, 4.0, 1.6, 2.0, 1.4)
    prev.box(bl_, -0.4, -1.3, 5.2, 0.8, 2.6, 2.0)
    prev.box(bl_, -0.3, -0.8, 7.0, 0.6, 1.6, 1.8)
    prev.box("tooth", -0.2, -0.35, 8.6, 0.4, 0.7, 1.4)
    for s in (1, -1):
        A.shard(prev, bl_, (0, s * 1.0, 5.6), (-1.57 - s * 2.2, 0, 0), 0.6, 2.2)
    return root


SPOTS8 = (("fl", 1, -1.5, 0.75), ("fr", -1, -1.5, 0.75), ("ml", 1, -0.5, 0.25), ("mr", -1, -0.5, 0.25),
          ("ml2", 1, 0.5, -0.25), ("mr2", -1, 0.5, -0.25), ("bl", 1, 1.5, -0.75), ("br", -1, 1.5, -0.75))


def lamp(head, s, x, y, z, r, rim, glow, yaw=0.0):
    """A round spider eye: raised rim, glowing lens in two steps, a dark pupil and a glint."""
    e = kid(head, (s * x, y, z), (0, s * -yaw, 0))
    e.box(rim, -r * 0.62, -r * 0.5, -0.3, r * 1.24, r, 0.8, s < 0)
    e.box(rim, -r * 0.5, -r * 0.62, -0.3, r, r * 1.24, 0.8, s < 0)
    e.box(glow, -r * 0.5, -r * 0.36, -0.55, r, r * 0.72, 0.6, s < 0)
    e.box(glow, -r * 0.36, -r * 0.5, -0.55, r * 0.72, r, 0.6, s < 0)
    e.box("socket", -r * 0.16, -r * 0.16, -0.68, r * 0.36, r * 0.36, 0.3, s < 0)
    e.box("glint", -r * 0.3, -r * 0.34, -0.7, r * 0.2, r * 0.2, 0.3, s < 0)
    return e


def webstalker():
    """A jumping spider the size of a wolf: a high square face with two lamp eyes, thick front legs."""
    fur, band = "ws_fur", "ws_band"
    dark = W.dk(fur)
    root = Part("root")
    body = root.add(Part("body", (0, 17.5, 0)))
    hull(body, fur, 8, 5.5, 7, y=-1.75, z=-5)
    for r in range(3):                                                        # short thick hair over the back, pale band between
        for i in range(5):
            o = i - 2
            lock(body, band if abs(o) == 1 else (dark if (i + r) % 2 else fur), (o * 1.5, -4.0 + abs(o) * 0.35, -4.4 + r * 2.0), (1.15, 0, -o * 0.12), 1.7, 3.0, 0.7)
    for s in (1, -1):
        for i in range(4):
            lock(body, dark if i % 2 else fur, (s * 3.7, -2.6 + (i % 2) * 1.2, -4.0 + i * 1.7), (0.6, 0, s * -0.35), 1.5, 2.6, 0.6)
    head = body.add(Part("head", (0, -2, -4.8)))
    hull(head, fur, 8.8, 5.6, 4.2, y=-0.8, z=-3.6, cut=0.16)
    for i in range(7):                                                        # moustache and brow fringe
        o = i - 3
        lock(head, band, (o * 1.2, 0.5, -3.7 + abs(o) * 0.15), (-0.18, 0, -o * 0.06), 1.3, 2.0 - abs(o) * 0.12, 0.6)
        lock(head, dark if i % 2 else fur, (o * 1.15, -3.4, -3.0), (0.6, 0, o * 0.10), 1.1, 1.9, 0.5, up=True)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        lamp(head, s, 1.55, -1.5, -3.6, 2.5, dark, "ws_eye")
        lamp(head, s, 3.5, -2.0, -3.3, 1.3, dark, "ws_eye", 0.35)
        lamp(kid(head, (s * 4.1, -2.9, -1.2), (0, s * -1.3, 0)), s, 0, 0, 0, 0.9, dark, "ws_eye")
        lamp(kid(head, (s * 3.6, -3.1, 0.4), (0, s * -1.6, 0)), s, 0, 0, 0, 0.8, dark, "ws_eye")
        for i in range(3):
            lock(head, band if i == 1 else fur, (s * 4.1, -1.6 + i * 1.1, -2.2), (0.5, 0, s * -0.5), 1.3, 2.0, 0.6)
        f = head.add(Part(f"claw_{n}", (s * 1.5, 1.6, -3.4), (0.25, 0, 0)))
        f.box(fur, -1.05, -0.6, -0.9, 2.1, 1.8, 1.9, s < 0)
        f.box("ws_eye", -0.8, 0.5, -1.05, 1.6, 0.5, 0.4, s < 0)                 # iridescent jaw stripe
        for i in range(3):
            lock(f, band, (s * (i - 1) * 0.6, 0.3, -0.9), (-0.15, 0, 0), 0.7, 1.6, 0.4)
        q = kid(f, (0, 1.7, -0.2), (0.2, 0, s * 0.08))
        q.box("vl_fang", -0.45, -0.4, -0.45, 0.9, 1.4, 0.9, s < 0)
        kid(q, (0, 0.8, 0), (0.45, 0, 0)).box("vl_fang", -0.28, 0, -0.28, 0.56, 1.5, 0.56, s < 0)
        e = head.add(Part(f"ear_{n}", (s * 3.0, -3.4, -1), (0, 0, s * 0.35)))    # brow tufts
        for i in range(3):
            lock(e, band if i != 1 else fur, (0, 0.4, (i - 1) * 0.5), (0.25 - i * 0.25, 0, s * 0.1 * (i - 1)), 0.7, 2.8 - abs(i - 1) * 0.6, 0.4, up=True)
        p = head.add(Part(f"arm_{n}", (s * 3.2, 1.2, -3.0), (-0.9, 0, 0)))       # feelers, tufted at the end
        p.box(fur, -0.6, -0.3, -0.6, 1.2, 1.9, 1.2, s < 0)
        q = kid(p, (0, 1.5, 0), (0.6, 0, 0))
        q.box(band, -0.55, 0, -0.55, 1.1, 1.8, 1.1, s < 0)
        for i in range(4):
            a = i * math.pi / 2
            lock(q, band if i % 2 else fur, (math.sin(a) * 0.4, 0.6, math.cos(a) * 0.4), (math.cos(a) * 0.3, 0, -math.sin(a) * 0.3), 0.8, 2.0, 0.4)
    t = body.add(Part("tail1", (0, -2, 2), (0.15, 0, 0)))
    hull(t, dark, 3.0, 3.0, 1.4, z=-0.8)
    hull(t, fur, 8, 6.6, 5, y=-0.4)
    t2 = t.add(Part("tail2", (0, 0, 4.6)))
    hull(t2, fur, 6.8, 5.8, 4.6, y=-0.3)
    for r in range(3):                                                        # the marked, hairy abdomen
        for i in range(5):
            o = i - 2
            m = band if (o == 0 or r == 1 and abs(o) == 1) else (dark if (i + r) % 2 else fur)
            lock(t, m, (o * 1.5, -3.5 + abs(o) * 0.45, 0.4 + r * 1.5), (1.2, 0, -o * 0.12), 1.7, 3.0, 0.6)
            lock(t2, m, (o * 1.3, -3.0 + abs(o) * 0.45, 0.2 + r * 1.2), (1.15, 0, -o * 0.12), 1.5, 2.8, 0.6)
        for s in (1, -1):
            lock(t, dark if r % 2 else fur, (s * 3.8, -1.6 + (r % 2), 0.6 + r * 1.5), (0.8, 0, s * -0.3), 1.6, 3.0, 0.6)
            lock(t2, fur if r % 2 else dark, (s * 3.2, -1.4 + (r % 2), 0.4 + r * 1.2), (0.8, 0, s * -0.3), 1.5, 2.8, 0.6)
    for x, y in ((-0.6, 0.6), (0.6, 0.6), (0, -0.2)):                          # spinnerets with a thread
        kid(t2, (x, y, 4.2), (-0.1, 0, 0)).box(dark, -0.35, -0.35, 0, 0.7, 0.7, 1.4)
    t2.box("vl_silk", -0.12, 0.3, 5.4, 0.24, 0.24, 1.6)
    for name, s, zz, yaw in SPOTS8:
        thick = 2.0 if name[0] == "f" else 1.5
        jointed_leg(root, name, s, (3.4, 17, -1.5 + zz * 1.9), yaw, 5.6, 0.7, 0.2, thick, (fur, band, dark), "vl_fang", hairy=True)
    return root


def velmira():
    """The Pale Weaver: a bone-white spider under a veil of her own silk, sigils burning along her abdomen, front
    legs long enough to rake across the arena."""
    pale, pd, pl, glow, silk = "vl_pale", W.dk("vl_pale"), "vl_plate", "vl_glow", "vl_silk"
    pld = W.dk(pl)
    root = Part("root")
    body = root.add(Part("body", (0, 9, 0)))
    hull(body, pale, 12, 8, 12, y=-1.5, z=-8)
    for i in range(4):                                                        # carapace: plates fanned from the middle
        q = kid(body, (0, -5.6, -7.0 + i * 2.8), (0.10, 0, 0))
        w = (7.0, 9.4, 9.8, 7.6)[i]
        q.box(pl, -w / 2, -1.1, 0, w, 1.6, 3.2)
        q.box(pld, -w / 2 - 0.1, -1.25, 2.2, w + 0.2, 0.9, 0.9)
        for s in (1, -1):
            r = kid(q, (s * w * 0.5, -0.2, 0.2), (0, 0, s * 0.6))
            r.box(pl, -0.4, -0.6, 0, 2.6, 1.0, 2.8, s < 0)
            lock(body, pale if i % 2 else pd, (s * 5.8, -2.6, -6.4 + i * 2.9), (0.4, 0, s * -0.4), 2.2, 4.6, 0.8)
            lock(body, pd if i % 2 else pale, (s * 5.4, -0.2, -5.4 + i * 2.7), (0.4, 0, s * -0.2), 2.0, 4.0, 0.8)
    for k in range(4):
        sp = body.add(Part(f"spine_l{k}", (0, -6.4, -5 + k * 2.8), (-0.55, 0, 0)))
        A.shard(sp, pl, (0, 0.4, 0), (0, 0, 0), 1.6, 5.4 - abs(k - 1))
        for s in (1, -1):
            A.shard(sp, pl, (s * 1.6, 0.8, 0.2), (0.1, 0, s * 0.45), 1.0, 3.4 - abs(k - 1) * 0.5)
    head = body.add(Part("head", (0, -1.4, -7.6), (0.1, 0, 0)))
    hull(head, pale, 9.2, 7.0, 6.2, y=-0.9, z=-5.6, cut=0.18)
    kid(head, (0, -4.4, -5.6), (0.14, 0, 0)).box(pl, -3.6, -0.9, -0.3, 7.2, 1.8, 6.0)
    head.box(pld, -4.0, -4.9, -5.9, 8.0, 1.0, 1.4)
    for (x, y, sz) in ((1.15, -2.4, 1.9), (3.1, -2.8, 1.4), (4.1, -1.7, 1.0), (1.75, -0.6, 1.1)):
        for s in (1, -1):
            lamp(head, s, x, y, -5.7 + (x > 3) * 0.3, sz, pl, glow, 0.25 if x > 3 else 0.05)
    for i in range(7):                                                        # a beard of pale hair over the fangs
        o = i - 3
        lock(head, pd if i % 2 else pale, (o * 1.15, 0.6, -5.7), (-0.2, 0, -o * 0.06), 1.4, 3.0 - abs(o) * 0.25, 0.7)
    for i in range(5):                                                        # a crown of thin spikes, like a widow's comb
        o = i - 2
        A.shard(head, pl, (o * 1.5, -5.2, -4.2 + abs(o) * 0.5), (-0.35, 0, o * 0.2), 0.8, 5.2 - abs(o) * 0.9, glow)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        f = head.add(Part(f"claw_{n}", (s * 2.2, 2.0, -5.0), (0.15, 0, 0)))
        hull(f, pl, 3.2, 3.6, 3.0, y=1.3, z=-1.6)
        f.box(pld, -1.3, 2.4, -1.7, 2.6, 0.7, 2.8, s < 0)
        for i in range(3):
            lock(f, pale, (s * (i - 1) * 0.9, 0.6, -1.5), (-0.12, 0, 0), 1.0, 2.6, 0.4)
        q = kid(f, (0, 2.8, -0.4), (0.12, 0, s * 0.06))
        q.box("vl_fang", -0.75, 0, -0.75, 1.5, 2.4, 1.5, s < 0)
        q = kid(q, (0, 2.2, 0), (0.22, 0, 0))
        q.box("vl_fang", -0.55, 0, -0.55, 1.1, 2.0, 1.1, s < 0)
        q = kid(q, (0, 1.8, 0), (0.28, 0, 0))
        q.box("vl_fang", -0.35, 0, -0.35, 0.7, 1.8, 0.7, s < 0)
        q.box(glow, -0.18, 1.5, -0.18, 0.36, 0.7, 0.36, s < 0)
        v = head.add(Part(f"ear_{n}", (s * 4.2, -4.6, -2.0), (0.2, 0, s * -0.12)))   # silk veil, both sides of the face
        A.drape(v, silk, 6.6, 9.8, 4, at=(0, 0, 1.0), face=math.pi / 2, rx=0.0, alt=W.dk(silk), t=0.35, rag=0.4)
        lock(v, silk, (s * 0.4, 0.2, -2.0), (0, 0, 0), 0.6, 11.5, 0.3)
        p = head.add(Part(f"arm_{n}", (s * 4.0, 1.6, -4.4), (-0.7, 0, s * -0.2)))
        A.limb(p, pale, 3.4, 2.0, 1.7, 2.0, 1.7, s, y=-0.4)
        p.box(pl, -1.15, 2.4, -1.15, 2.3, 1.0, 2.3, s < 0)
        q = kid(p, (0, 3.0, 0), (0.5, 0, 0))
        q.box(pale, -0.85, 0, -0.85, 1.7, 2.8, 1.7, s < 0)
        for i in range(4):
            a = i * math.pi / 2
            lock(q, pd if i % 2 else pale, (math.sin(a) * 0.7, 1.0, math.cos(a) * 0.7), (math.cos(a) * 0.25, 0, -math.sin(a) * 0.25), 1.2, 3.0, 0.6)
    A.drape(head, silk, 9.2, 5.0, 6, at=(0, -5.6, 1.4), rx=0.5, alt=W.dk(silk), t=0.35, rag=0.3)
    ring_ = [(-4.6, -5.0), (-2.4, -5.8), (0, -6.1), (2.4, -5.8), (4.6, -5.0)]
    for x, y in ring_:
        head.box(silk, x - 1.2, y - 0.2, -1.6, 2.4, 0.8, 2.8)
    t = body.add(Part("tail1", (0, -2.4, 4), (0.28, 0, 0)))
    hull(t, pl, 4.8, 4.8, 3.2, z=-0.4)
    t.box(pld, -1.6, -3.0, 0, 3.2, 1.0, 2.2)
    t2 = t.add(Part("tail2", (0, -1, 2.2)))
    t3 = t2.add(Part("tail3", (0, 0, 7.6)))
    for p, w, h, l, y in ((t2, 14, 13, 8, -1.0), (t3, 12.4, 11.4, 7.2, -0.9)):
        hull(p, pale, w, h, l, y=y)
        top = y - h / 2
        for i in range(3):                                                    # overlapping back plates
            q = kid(p, (0, top + 0.2, 0.2 + i * l * 0.31), (0.12, 0, 0))
            k = w * (0.62 - 0.04 * i)
            q.box(pl, -k / 2, -1.2, 0, k, 1.4, l * 0.38)
            q.box(pld, -k / 2 - 0.1, -1.35, l * 0.28, k + 0.2, 0.8, l * 0.1)
            for s in (1, -1):
                r = kid(q, (s * k * 0.5, -0.4, 0.1), (0, 0, s * 0.62))
                r.box(pl, -0.3, -0.5, 0, w * 0.2, 0.9, l * 0.34, s < 0)
        for r in range(3):                                                    # long pale hair on the flanks
            for i in range(4):
                for s in (1, -1):
                    lock(p, pd if (i + r) % 2 else pale, (s * w * 0.49, y - h * 0.22 + r * h * 0.25, 0.6 + i * l * 0.24), (0.7, 0, s * -0.15), 2.0, h * 0.32, 0.8)
    for z, l in ((1.6, 6.4),):                                                # sigils: a spine of light, branching
        t2.box(glow, -0.6, -9.2, z, 1.2, 0.8, l)
        for i in range(3):
            for s in (1, -1):
                kid(t2, (s * 0.4, -8.9, z + 0.8 + i * 2.0), (0, s * -0.7, 0)).box(glow, 0 if s > 0 else -3.2 + i * 0.4, -0.3, -0.35, 3.2 - i * 0.4, 0.6, 0.7)
    t3.box(glow, -0.6, -8.0, 0.4, 1.2, 0.8, 5.6)
    for i in range(6):
        a = i * math.pi / 3
        kid(t3, (math.sin(a) * 2.2, -7.9, 2.6 + math.cos(a) * 2.2), (0, a + math.pi / 2, 0)).box(glow, -0.3, -0.3, -1.1, 0.6, 0.7, 2.2)
    for s in (1, -1):                                                         # runes on both flanks
        for p, x, y, z in ((t2, 7.1, -2.6, 4.2), (t3, 6.3, -2.4, 3.4)):
            d = kid(p, (s * x, y, z), (0.78, 0, 0))
            for k in range(4):
                kid(d, (0, 0, 0), (k * math.pi / 2, 0, 0)).box(glow, -0.25, -2.0, -2.0, 0.5, 0.5, 4.0)
            d.box(glow, -0.3, -0.7, -0.7, 0.6, 1.4, 1.4)
        A.drape(t2, silk, 6.0, 7.2, 3, at=(s * 6.9, 0.6, 3.6), face=math.pi / 2, rx=0.05 * s, alt=W.dk(silk), t=0.35, rag=0.55)     # silk rags
        A.drape(t3, silk, 5.0, 6.0, 3, at=(s * 6.1, 0.8, 2.8), face=math.pi / 2, rx=0.05 * s, alt=W.dk(silk), t=0.35, rag=0.55)
    t4 = t3.add(Part("tail4", (0, 0.4, 6.8)))
    hull(t4, pale, 7.6, 7.4, 4, y=-0.4)
    for i in range(8):
        a = i * math.pi / 4
        lock(t4, pd if i % 2 else pale, (math.sin(a) * 2.8, -0.4 - math.cos(a) * 2.8, 2.6), (1.45 + math.cos(a) * 0.3, 0, -math.sin(a) * 0.3), 1.8, 3.4, 0.8)
    for x, y in ((-0.9, 1.4), (0.9, 1.4), (-0.7, 0), (0.7, 0)):
        q = kid(t4, (x, y, 3.6), (-0.15, x * 0.15, 0))
        q.box(pl, -0.6, -0.6, 0, 1.2, 1.2, 1.6)
        q.box(pld, -0.4, -0.4, 1.4, 0.8, 0.8, 1.6)
    t4.box(silk, -0.2, 0.6, 6.0, 0.4, 0.4, 3.0)
    for name, s, zz, yaw in SPOTS8:
        front = name[0] == "f"
        lg = jointed_leg(root, name, s, (5.4, 9.5, -2.0 + zz * 2.8), yaw, 13 if front else 11, 0.8 if front else 0.7, 0.2,
                         2.6 if front else 2.1, (pale, pl, pld), "vl_fang", hairy=True)
        low = lg.children[-1].children[-1] if lg.children[-1].name.endswith("_up") else None
        if low is not None and front:                                         # a burning thread down the raking legs
            low.box(glow, -0.2, 2.0, -1.4, 0.4, 7.0, 0.5)
    return root


def snake_scales(p, scale, dark, w, h, ln, k, n, spec=None):
    """Rows of raised scales over the back and flanks of one body length."""
    for j in range(n):
        z = ln * (j + 0.5) / n
        for i in range(5):
            o = (i - 2 + (0.5 if j % 2 else 0)) * 0.36
            if abs(o) > 0.95:
                continue
            a = o * 1.45
            x, y = math.sin(a) * w, -math.cos(a) * h
            m = spec if spec and (i + j) % 5 == 0 else (dark if (i + j) % 2 else scale)
            q = kid(p, (x, y, z), (0.16, 0, a))
            q.box(m, -w * 0.24, -0.16 * k, -ln / n * 0.45, w * 0.48, 0.42 * k, ln / n * 0.95)


def snake(k, mats, segs, neck_h, hood=False, frill=False, eye="sy_eye", rings=None):
    """A snake reared up from its own coils: body on the floor, segN trailing behind, neck in an S, a heavy arrow head
    with pit, brow, folded fangs and a forked tongue. Belly plates and rows of raised scales all the way down."""
    scale, belly, mouth = mats
    dark, bdk = W.dk(scale), W.dk(belly)
    r = 2.6 * k
    root = Part("root")
    body = root.add(Part("body", (0, 24 - r, 0)))
    hull(body, scale, 2 * r, 2 * r, 8 * k, z=-4 * k)
    for i in range(4):
        body.box(belly if i % 2 else bdk, -r * 0.72, r - 0.5 * k, (-3.8 + i * 1.95) * k, r * 1.44, 0.5 * k, 1.8 * k)
    snake_scales(kid(body, (0, 0, -4 * k)), scale, dark, r, r, 8 * k, k, 4)
    prev, pv = body, (0, 0, 3.6 * k)
    for i in range(segs):
        w = r * (1.0 + 0.18 * math.sin(math.pi * min(1, i / (segs * 0.5)))) * (1 - max(0, i - segs * 0.45) / (segs * 0.62))
        w = max(0.5 * k, w)
        t = prev.add(Part(f"seg{i + 1}", pv, (0, 0.55 * math.sin(i * 0.9 + 0.4), 0)))
        down = r - w if i == 0 else 0                                        # keeps the belly on the floor
        ln = 5.4 * k
        hull(t, scale, 2 * w, 2 * w, ln + 0.3 * k, y=down, cut=0.18)
        for j in range(3):
            t.box(belly if j % 2 else bdk, -w * 0.7, w - 0.42 * k + down, 0.1 + j * ln / 3, w * 1.4, 0.45 * k, ln / 3 - 0.15 * k)
        snake_scales(kid(t, (0, down, 0)), scale, dark, w, w, ln, k * max(0.5, w / r), 3 if w > r * 0.5 else 2)
        if rings and i % 2 == 0:                                              # a ring of light, broken into plates
            for a in range(9):
                an = -2.1 + a * 0.525
                q = kid(t, (math.sin(an) * w * 1.03, down - math.cos(an) * w * 1.03, ln * 0.5), (0, 0, an))
                q.box(rings, -w * 0.22, -0.3 * k, -0.45 * k, w * 0.44, 0.6 * k, 0.9 * k)
        if frill:
            for j in range(3):                                                # a sail of spines with skin between
                q = kid(t, (0, down - w * 0.9, (0.9 + j * 1.7) * k), (-0.55, 0, 0))
                h = (2.4 - 0.9 * i / segs) * k
                q.box(dark, -0.16 * k, -h, -0.18 * k, 0.32 * k, h, 0.36 * k)
                q.box("sy_frill", -0.09 * k, -h * 0.86, 0, 0.18 * k, h * 0.86, 1.5 * k)
        nxt = r * (1 - max(0, i + 1 - segs * 0.45) / (segs * 0.62))
        prev, pv = t, (0, max(0, (w - nxt) * 0.8) if i > segs * 0.45 else 0, ln - 0.5 * k)
    end = kid(prev, (0, 0, 5.0 * k), (0.05, 0, 0))
    end.box(dark, -0.35 * k, -0.35 * k, 0, 0.7 * k, 0.7 * k, 2.0 * k)
    end.box(dark, -0.2 * k, -0.2 * k, 1.9 * k, 0.4 * k, 0.4 * k, 1.6 * k)
    # neck: two bends of an S. Built standing up, so its "length" runs along -y.
    n1 = body.add(Part("neck", (0, -0.6 * k, -3.0 * k), (-0.35, 0, 0)))
    n2 = None
    for step, (hh, wk) in enumerate(((neck_h * 0.55, 0.92), (neck_h * 0.5, 0.84))):
        if step == 0:
            p = n1
        else:
            n2 = p = n1.add(Part("neck2", (0, -neck_h * 0.55 + 0.6 * k, 0), (0.75, 0, 0)))
        w = r * wk
        up = kid(p, (0, 1.2 * k if step == 0 else 0.6 * k, 0), (math.pi / 2, 0, 0))   # +z now points up along the neck
        up = kid(up, (0, 0, 0), (0, 0, math.pi))                              # and -y to the back
        L = hh + (1.5 if step == 0 else 0.8) * k
        hull(up, scale, 2 * w, 2 * w * 0.98, L, ends=False, cut=0.18)
        nb = max(4, round(L / (1.6 * k)))
        for j in range(nb):                                                   # belly plates up the throat, each lapping the next
            q = kid(up, (0, w * 0.9, (j + 0.1) * L / nb), (-0.10, 0, 0))
            q.box(belly if j % 2 else bdk, -w * 0.74, 0, 0, w * 1.48, 0.55 * k, L / nb * 0.96)
        snake_scales(up, scale, dark, w, w, L, k, max(4, round(L / (1.9 * k))))
        if rings:
            for q_ in (0.25, 0.65):
                for a in range(9):
                    an = -2.0 + a * 0.5
                    q = kid(up, (math.sin(an) * w * 1.04, -math.cos(an) * w * 1.04, L * q_), (0, 0, an))
                    q.box(rings, -w * 0.22, -0.3 * k, -0.5 * k, w * 0.44, 0.6 * k, 1.0 * k)
        if frill:
            for j in range(1 - step, max(3, round(L / (3.2 * k)))):
                q = kid(up, (0, -w * 0.9, (0.8 + j * 3.1) * k), (0.55, 0, 0))
                h = (2.6 + 0.7 * step + 0.1 * j) * k
                q.box(dark, -0.2 * k, -h, -0.22 * k, 0.4 * k, h, 0.44 * k)
                q.box("sy_frill", -0.1 * k, -h * 0.86, -2.8 * k, 0.2 * k, h * 0.86, 2.8 * k)
    head = n2.add(Part("head", (0, -neck_h * 0.5 + 0.4 * k, 0), (-0.42, 0, 0)))
    H = lambda p, m, x, y, z, w, h, d, mir=False: p.box(m, x * k, y * k, z * k, w * k, h * k, d * k, mir)   # noqa: E731
    H(head, scale, -2.3, -2.4, -2.6, 4.6, 2.9, 4.4)
    H(head, scale, -1.9, -2.7, -4.6, 3.8, 1.0, 5.4)
    H(head, scale, -1.9, -2.2, -7.0, 3.8, 2.2, 5.0)
    H(head, scale, -1.4, -1.8, -8.6, 2.8, 1.8, 2.0)
    H(head, dark, -0.9, -2.05, -8.4, 1.8, 0.5, 2.4)
    H(head, mouth, -1.6, -0.15, -7.8, 3.2, 0.4, 8.0)
    for i in range(4):                                                        # head shields
        for s in (1, -1):
            q = kid(head, (s * 0.95 * k, (-2.75 + (i == 0) * 0.35) * k, (-5.6 + i * 1.5) * k), (0.12, s * 0.1, s * 0.12))
            H(q, dark if i % 2 else scale, -0.85, -0.25, -0.7, 1.7, 0.45, 1.5, s < 0)
    for s in (1, -1):
        q = kid(head, (s * 2.1 * k, -1.1 * k, -1.4 * k), (0, s * 0.28, 0))           # venom glands: the arrow shape
        H(q, scale, -1.0, -1.2, -2.6, 2.0, 2.5, 4.4, s < 0)
        H(q, scale, -0.7, -0.9, 1.4, 1.6, 1.8, 1.4, s < 0)
        for i in range(3):
            H(kid(q, (s * 0.9 * k, (-0.7 + i * 0.7) * k, (-1.6 + i * 0.5) * k), (0, 0.1, 0)), dark, -0.2, -0.3, 0, 0.4, 0.6, 2.0)
        A.eye(head, s, (1.55 * k, -1.7 * k, -4.9 * k), 1.35 * k, 0.9 * k, ("socket", eye), yaw=0.75, tilt=0.28, brow=dark, slit="socket", deep=0.6 * k, blink=False)
        H(kid(head, (s * 1.75 * k, -2.35 * k, -4.6 * k), (0.12, s * 0.35, s * 0.2)), dark, -0.7, -0.35, -1.5, 1.4, 0.65, 3.0, s < 0)
        side_box(head, "socket", s, 1.35 * k, -1.0 * k, -6.6 * k, 0.6 * k, 0.5 * k, 0.6 * k)     # heat pit
        side_box(head, "socket", s, 0.45 * k, -1.35 * k, -8.75 * k, 0.45 * k, 0.4 * k, 0.4 * k)
        side_box(head, W.dk(mouth), s, 1.4 * k, -0.25 * k, -7.6 * k, 0.45 * k, 0.4 * k, 6.8 * k)
        f = kid(head, (s * 1.1 * k, 0.0, -7.2 * k), (0.12, 0, s * -0.04))              # fang in its sheath, two joints
        H(f, mouth, -0.4, -0.2, -0.4, 0.8, 0.7, 0.8, s < 0)
        H(f, "ho_bone", -0.26, 0.3, -0.26, 0.52, 1.3, 0.52, s < 0)
        H(kid(f, (0, 1.5 * k, 0), (0.35, 0, 0)), "ho_bone", -0.17, 0, -0.17, 0.34, 1.2, 0.34, s < 0)
        for i in range(4):
            side_box(head, "ho_bone", s, 1.2 * k, 0.15 * k, (-5.6 + i * 1.1) * k, 0.28 * k, 0.65 * k, 0.3 * k)
        if hood or frill:
            f = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 2.4 * k, -1.2 * k, 0.4 * k), (0, s * -0.5, 0)))
            for q_ in range(6):                                               # a fan of spines with torn skin between
                a = -1.05 + q_ * 0.42
                q = kid(f, (0, 0, 0), (0, 0, s * a))
                l = (6.2 - abs(q_ - 1.8) * 0.45) * k
                side_box(q, dark, s, 0, -0.22 * k, -0.22 * k, l, 0.44 * k, 0.44 * k)
                side_box(q, "ho_bone", s, l - 0.2 * k, -0.13 * k, -0.13 * k, 0.9 * k, 0.26 * k, 0.26 * k)
                if q_ < 5:
                    q = kid(f, (0, 0, 0.1 * k), (0, 0, s * (a + 0.21)))
                    side_box(q, "sy_frill", s, 0.3 * k, -0.8 * k, -0.08 * k, l * 0.5, 1.6 * k, 0.18 * k)
                    side_box(q, "sy_frill", s, l * 0.45, -1.2 * k, -0.08 * k, l * 0.38, 2.4 * k, 0.18 * k)
            if rings:
                H(f, rings, -0.5, -0.5, -0.5, 1.0, 1.0, 1.0, s < 0)
    if frill:                                                                 # brow horns for the big one
        for s in (1, -1):
            A.horn(head, s, "ho_bone", (s * 1.5 * k, -2.6 * k, -2.4 * k), (-0.9, 0, s * 0.35), ((2.2 * k, 0.9 * k, 0, 0), (2.0 * k, 0.65 * k, -0.25, 0.05), (1.8 * k, 0.4 * k, -0.25, 0.05)), tip=rings)
    jaw = head.add(Part("jaw", (0, 0.5 * k, 0.4 * k), (0.08, 0, 0)))
    H(jaw, scale, -2.0, 0, -4.4, 4.0, 1.1, 4.8)
    H(jaw, scale, -1.6, 0.05, -6.6, 3.2, 0.95, 2.6)
    H(jaw, scale, -1.15, 0.1, -7.8, 2.3, 0.8, 1.6)
    for i in range(4):
        H(jaw, belly if i % 2 else bdk, -1.3 + i * 0.05, 0.9, -7.2 + i * 1.8, 2.6 + i * 0.2, 0.4, 1.7)
    H(jaw, mouth, -1.4, -0.2, -7.2, 2.8, 0.3, 7.2)
    for s in (1, -1):
        for i in range(4):
            side_box(jaw, "ho_bone", s, 1.05 * k + (i > 1) * 0.3 * k, -0.75 * k, (-7.2 + i * 1.3) * k, 0.28 * k, 0.8 * k, 0.3 * k)
    ton = jaw.add(Part("tongue", (0, -0.3 * k, -6.6 * k), (0.15, 0, 0)))
    H(ton, mouth, -0.28, -0.1, -2.6, 0.56, 0.2, 2.8)
    q = kid(ton, (0, 0, -2.5 * k), (-0.18, 0, 0))
    H(q, mouth, -0.2, -0.08, -2.0, 0.4, 0.17, 2.1)
    for s in (1, -1):
        H(kid(q, (s * 0.1 * k, 0, -1.9 * k), (0.15, s * -0.3, 0)), mouth, -0.12, -0.07, -1.8, 0.24, 0.14, 1.9)
    return root


def mire_adder():
    return snake(0.75, ("ma_scale", "ma_belly", "sy_mouth"), 8, 11.0)


def sythra():
    return snake(1.7, ("sy_scale", "sy_belly", "sy_mouth"), 13, 44.0, frill=True, rings="sy_ring")


def orc(leg, th, tw, td, arm, aw, lean):
    """The orc frame: heavy shoulders, a barrel belly, a low head with tusks, thick bent limbs. Returns the ends of the
    limbs too, to put hands and boots on."""
    sk, sd = "ho_skin", W.dk("ho_skin")
    root, body, head, e = W.person(leg, th, tw, td, arm, aw, sk, sk, lean=lean, lw=tw / 2 - 1.2, stoop=(-0.18, 0.22))
    for s in (1, -1):                                                         # chest, belly folds, shoulder blades
        kid(body, (s * tw * 0.24, -th * 0.94, -td * 0.5), (0.14, s * -0.16, 0)).box(sk, -tw * 0.24, 0, -0.9, tw * 0.48, th * 0.30, 1.8, s < 0)
        for i in range(3):
            kid(body, (s * tw * 0.12, -th * 0.56 + i * th * 0.12, -td * 0.42), (0.05, s * -0.1, 0)).box(sk if i % 2 else sd, -tw * 0.11, 0, -0.6, tw * 0.22, th * 0.1, 1.0, s < 0)
        kid(body, (s * tw * 0.26, -th * 0.9, td * 0.48), (-0.1, s * 0.12, 0)).box(sk, -tw * 0.22, 0, -0.6, tw * 0.44, th * 0.36, 1.4, s < 0)
        kid(body, (s * tw * 0.2, -th - 0.1, 0.4), (0, 0, s * 0.42)).box(sk, -tw * 0.18, -1.2, -td * 0.34, tw * 0.36, 2.2, td * 0.68, s < 0)
    head.box(sk, -1.9, -1.2, -2.6, 3.8, 2.4, 4.4)
    head.box(sk, -2.8, -5.6, -4.2, 5.6, 4.4, 5.0)
    head.box(sk, -2.3, -6.1, -3.4, 4.6, 0.8, 4.0)
    kid(head, (0, -4.9, -4.3), (0.12, 0, 0)).box(sd, -2.7, -0.4, -0.9, 5.4, 1.0, 1.8)      # brow
    head.box(sk, -2.5, -2.2, -5.4, 5.0, 2.4, 4.6)                                 # underbite
    head.box("lip", -2.0, -2.35, -5.55, 4.0, 0.4, 0.6)
    head.box(sk, -1.1, -4.2, -5.2, 2.2, 1.7, 1.4)
    head.box(sk, -0.6, -4.8, -4.9, 1.2, 1.2, 1.2)
    for s in (1, -1):
        sb(head, "socket", s, 0.25, -3.1, -5.35, 0.55, 0.45, 0.4)
        A.eye(head, s, (1.5, -3.9, -4.3), 1.3, 0.8, ("socket", "sy_eye"), yaw=0.25, tilt=0.3, brow=sd)
        kid(head, (s * 2.3, -3.2, -3.4), (0, s * -0.3, 0)).box(sk, -0.7, -0.6, -1.0, 1.4, 1.6, 2.4, s < 0)
        q = kid(head, (s * 1.75, -1.4, -5.3), (0.12, 0, s * 0.14))                # tusks with a worn ring
        q.box("ho_bone", -0.5, -1.5, -0.5, 1.0, 1.9, 1.0, s < 0)
        q.box("ho_iron", -0.6, -0.7, -0.6, 1.2, 0.4, 1.2, s < 0)
        kid(q, (0, -1.3, 0), (0.3, 0, s * -0.1)).box("ho_bone", -0.32, -1.5, -0.32, 0.64, 1.7, 0.64, s < 0)
        for i in range(3):
            sb(head, "tooth", s, 0.1 + i * 0.5, -2.9, -5.5, 0.35, 0.65, 0.35)
        ear = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 2.8, -3.4, -1.6), (0, s * -0.5, s * -0.2)))
        side_box(ear, sk, s, 0, -0.9, 0, 1.8, 1.9, 0.7)
        side_box(ear, sk, s, 1.6, -0.8, 0.05, 1.4, 1.3, 0.55)
        side_box(ear, sk, s, 2.8, -0.7, 0.1, 1.0, 0.7, 0.4)
        side_box(ear, sd, s, 0.3, -0.4, -0.12, 1.8, 0.9, 0.3)
        side_box(ear, "ho_bone", s, 1.7, 0.3, -0.1, 0.4, 0.9, 0.8)
    for side, s in (("l", 1), ("r", -1)):
        a, f = e_arm(body, side), e[f"fore_{side}"]
        kid(a, (0, -0.8, 0), (0, 0, s * -0.1)).box(sk, -aw * 0.66, -1.0, -aw * 0.66, aw * 1.32, aw * 1.1, aw * 1.32, s < 0)
        kid(a, (0, arm * 0.16, -aw * 0.3), (0.12, 0, 0)).box(sk, -aw * 0.42, 0, -aw * 0.35, aw * 0.84, arm * 0.22, aw * 0.6, s < 0)
        A.cuff(f, s, "ho_hide", "ho_iron", arm * 0.10, arm * 0.26, aw * 1.0, aw * 1.05)
        for i in range(3):
            kid(f, (0, arm * (0.13 + i * 0.08), 0), (0.08, 0, s * 0.1 * (-1) ** i)).box("ho_bone", -aw * 0.56, -0.2, -aw * 0.58, aw * 1.12, 0.4, aw * 1.16, s < 0)
        sh = e[f"shin_{side}"]
        A.cuff(sh, s, "ho_hide", "ho_fur", leg * 0.08, leg * 0.3, tw / 2 - 1.4, tw / 2 - 1.2)
        for i in range(5):
            an = (i - 2) * 0.7
            lock(sh, "ho_fur", (math.sin(an) * tw * 0.18, leg * 0.04, -math.cos(an) * tw * 0.19), (-math.cos(an) * 0.2, 0, -math.sin(an) * 0.2), 1.6, 2.8, 0.7)
        A.boot(e[f"leg_{side}"], s, tw / 2 - 1.4, tw / 2 + 0.6, "ho_hide", "ho_fur", h=leg * 0.24)
    return root, body, head, e


def e_arm(body, side):
    return next(c for c in body.children if c.name == f"arm_{side}")


def fur_collar(body, y, w, d, n, l, mats, z=0.0):
    """A mantle of shaggy fur lying over the shoulders."""
    for r in range(2):
        for i in range(n):
            a = i * 2 * math.pi / n + r * math.pi / n
            c, sn_ = math.cos(a), math.sin(a)
            lock(body, mats[(i + r) % len(mats)], (sn_ * w * (0.42 + r * 0.08), y + r * 1.0, z - c * d * (0.42 + r * 0.08)), (-c * 0.45, 0, -sn_ * 0.45), 2.6, l + ((i * 3) % 4) * 0.5 - r * 0.6, 1.1)
    body.box(mats[0], -w * 0.4, y - 0.8, z - d * 0.36, w * 0.8, 1.8, d * 0.72)


def orc_drummer():
    """A broad orc with a war drum strapped to the belly and a bone club in each fist."""
    root, body, head, e = orc(9, 14, 12, 7, 12, 3.8, 0.08)
    A.belt(body, "ho_hide", "ho_iron", 12.6, 7.6, -2.6, 1.6)
    A.skirt(body, "ho_hide", 11.4, 6.6, -1.2, 5.4, 4, rag=0.4, lean=-0.1, alt=W.dk("ho_hide"))
    A.drape(body, "ho_red", 5.4, 7.0, 3, at=(0, -1.0, -4.2), rx=-0.05, alt=W.dk("ho_red"), rag=0.3)
    drum = body.add(Part("sac", (0, -6, -4.2)))                                 # swells when struck
    n = 12
    for i in range(n):                                                        # twelve staves, iron hoops, laced skin
        a = i * 2 * math.pi / n
        q = kid(drum, (0, 0, 0), (0, 0, a))
        q.box("ho_wood" if i % 2 else W.dk("ho_wood"), -1.35, -5.0, -6.0, 2.7, 1.2, 6.0)
        q.box("ho_iron", -1.4, -5.2, -5.6, 2.8, 0.9, 0.8)
        q.box("ho_iron", -1.4, -5.2, -1.2, 2.8, 0.9, 0.8)
        q.box("ho_drumskin", -1.3, -4.95, -6.5, 2.6, 0.8, 0.9)
        kid(q, (0, -5.15, -3.4), (0, 0.45 * (-1) ** i, 0)).box("ho_drumskin", -0.15, -0.2, -2.2, 0.3, 0.4, 4.4)
        if i % 3 == 0:
            A.shard(q, "ho_bone", (0, -4.9, -5.2), (0.5, 0, 0), 0.8, 2.4)
    hull(drum, "ho_drumskin", 8.8, 8.8, 0.8, z=-6.4, cut=0.22, ends=False)
    drum.box("ho_wood", -3.8, -3.8, -5.6, 7.6, 7.6, 5.2)
    for i in range(6):                                                        # a war sign painted on the skin
        kid(drum, (0, 0, -6.5), (0, 0, i * math.pi / 3)).box("ho_red", -0.35, -3.6, -0.1, 0.7, 1.6, 0.3)
    kid(drum, (0, 0, -6.55), (0, 0, 0.78)).box("ho_spirit", -1.1, -1.1, -0.1, 2.2, 2.2, 0.3)
    for s in (1, -1):
        A.straps(body, "ho_hide", "ho_iron", 12.4, 7.6, -14.0, -3.0, s)
        for i in range(2):
            lock(drum, "ho_red", (s * 4.6, 2.4, -5.0 + i * 3.0), (0, 0, s * -0.1), 0.9, 4.4, 0.4)
    fur_collar(body, -14.6, 14.0, 8.4, 12, 4.0, ("ho_fur", W.dk("ho_fur")))
    for i in range(5):                                                        # a string of teeth
        o = i - 2
        q = kid(body, (o * 1.6, -12.6 + abs(o) * -0.7, -4.6), (0.05, 0, -o * 0.1))
        A.shard(q, "ho_bone", (0, 0, 0), (math.pi, 0, 0), 0.7, 2.0)
    A.dome(head, "ho_iron", 6.2, 1.8, 5.6, -5.4, 3, base=0.0)
    head.box("ho_iron", -3.1, -5.8, -4.6, 6.2, 0.9, 5.8)
    for i in range(4):
        A.shard(head, "ho_iron", (0, -7.0, -3.2 + i * 1.3), (-0.3, 0, 0), 0.8, 2.4 - i * 0.2)
    for s in (1, -1):
        A.horn(head, s, "ho_bone", (s * 2.8, -5.6, -1.6), (0.1, 0, s * 1.2), ((1.8, 1.2, 0, 0), (1.8, 0.9, 0.1, -0.4), (1.6, 0.5, 0.1, -0.4)))
    for side, s in (("l", 1), ("r", -1)):
        w = e[f"arm_{side}"]
        A.fist(w, s, 3.0, "ho_skin", W.dk("ho_skin"), y=-0.6, h=2.8)
        c = e_arm(body, side).add(Part(f"hand_{side}", (0, 11.2, -0.6), (-1.25, 0, 0)))
        c.box("ho_wood", -0.6, -2.0, -0.6, 1.2, 9.4, 1.2, s < 0)
        c.box("ho_hide", -0.75, -0.8, -0.75, 1.5, 2.8, 1.5, s < 0)
        c.box("ho_iron", -0.8, -2.4, -0.8, 1.6, 0.7, 1.6, s < 0)
        c.box("ho_bone", -1.2, 6.0, -1.2, 2.4, 1.2, 2.4, s < 0)                 # a knuckle of bone as the head
        for x, z in ((-0.8, 0), (0.8, 0), (0, -0.7), (0, 0.8)):
            c.box("ho_bone", x - 1.05, 7.0, z - 1.05, 2.1, 3.2, 2.1, s < 0)
        kid(c, (0, 6.6, 0), (0, 0, 0.2)).box("ho_red", -1.35, -0.3, -1.35, 2.7, 0.6, 2.7)
        lock(c, "ho_red", (0.9, 6.6, 0.9), (0.2, 0, -0.2), 0.7, 3.0, 0.3)
    return root


def urzhak():
    """The Highcaller: a tall, stooped orc behind a horned beast skull, a mantle of fur and strung bones, and a
    staff topped with a burning spirit cage. Form 2 sets the mantle's charms alight."""
    root, body, head, e = orc(13, 17, 12, 7, 15, 3.4, 0.22)
    red, rd, hide, bone, fire = "ho_red", W.dk("ho_red"), "ho_hide", "ho_bone", "ho_spirit"
    A.belt(body, hide, bone, 12.8, 7.8, -3.4, 1.8)
    for i in range(3):                                                        # little skulls on the belt
        q = kid(body, ((i - 1) * 3.4, -2.0, -4.4), (0.1, 0, (1 - i) * 0.1))
        q.box(bone, -1.0, -1.0, -0.8, 2.0, 1.6, 1.8)
        q.box(bone, -0.7, 0.5, -0.8, 1.4, 0.8, 1.2)
        for s in (1, -1):
            sb(q, "socket", s, 0.2, -0.5, -0.95, 0.55, 0.6, 0.3)
    A.skirt(body, red, 12.4, 7.2, -2.0, 12.0, 5, rag=0.45, lean=-0.08, alt=rd, flare=0.05)      # torn robes over hide
    A.skirt(body, hide, 12.8, 7.8, -2.4, 6.4, 4, rag=0.5, lean=-0.14, alt=W.dk(hide))
    fur_collar(body, -17.6, 18.0, 10.6, 14, 5.4, ("ho_fur", W.dk("ho_fur")))
    A.drape(body, "ho_fur", 14.0, 15.0, 7, at=(0, -16.8, 4.4), rx=0.1, alt=W.dk("ho_fur"), t=0.9, rag=0.4)    # a whole pelt down the back
    for k in range(7):                                                        # strung bones across the chest
        o = k - 3
        q = kid(body, (o * 1.7, -13.4 - abs(o) * 0.8, -5.0 + abs(o) * 0.2), (0.06, 0, -o * 0.08))
        q.box(bone, -0.4, 0, -0.4, 0.8, 2.4 - abs(o) * 0.2, 0.8)
        q.box(bone, -0.6, -0.4, -0.5, 1.2, 0.7, 1.0)
        q.box(bone, -0.55, 2.1 - abs(o) * 0.2, -0.5, 1.1, 0.6, 1.0)
        kid(body, (o * 1.7, -13.8 - abs(o) * 0.8, -4.7), (0, 0, -o * 0.16)).box(hide, -0.95, -0.2, -0.2, 1.9, 0.4, 0.4)
    A.straps(body, hide, bone, 12.4, 7.4, -16.0, -4.0)
    mane = body.add(Part("mane", (0, -18, 3)))
    for k in range(9):                                                        # a fan of feathers behind the head
        o = k - 4
        q = kid(mane, (o * 1.5, 1.6 - abs(o) * 0.1, 0.2 * (k % 2)), (-0.25, 0, o * 0.17))
        l = 8.6 - abs(o) * 0.7
        q.box("ho_wood", -0.14, -l, -0.14, 0.28, l + 0.6, 0.28)
        q.box(red if k % 2 else rd, -0.8, -l * 0.9, -0.1, 1.6, l * 0.62, 0.22)
        q.box("ho_wood", -0.55, -l - 0.9, -0.1, 1.1, 1.8, 0.24)
        q.box(bone, -0.4, -l * 0.26, -0.3, 0.8, 0.8, 0.6)
    sk = kid(head, (0, -0.4, -0.2))                                             # the beast skull worn over the face
    bd = W.dk(bone)
    sk.box(bone, -3.2, -6.9, -5.2, 6.4, 2.8, 6.2)
    sk.box(bone, -2.6, -7.6, -4.4, 5.2, 0.9, 5.0)
    kid(sk, (0, -6.7, -5.0), (0.32, 0, 0)).box(bone, -1.5, 0, -4.6, 3.0, 1.6, 5.0)
    sk.box(bone, -1.9, -5.0, -9.0, 3.8, 1.7, 4.4)
    sk.box("socket", -1.0, -4.8, -9.2, 2.0, 0.9, 0.5)
    sk.box(bone, -0.2, -5.0, -9.3, 0.4, 1.3, 0.5)
    for s in (1, -1):
        A.eye(sk, s, (1.75, -4.9, -5.3), 1.9, 1.5, ("socket", fire), yaw=0.3, tilt=0.3, brow=bone, deep=0.9, blink=False)
        kid(sk, (s * 2.6, -3.9, -4.4), (0.2, s * -0.35, 0)).box(bone, -0.4, -0.5, -2.2, 0.9, 1.0, 5.0, s < 0)     # cheek arch
        for i in range(5):
            h = 2.2 if i == 1 else 1.0
            sb(sk, "tooth", s, 1.3 - (i == 0) * 0.5, -3.4, -8.7 + i * 0.85, 0.5, h, 0.5)
        kid(sk, (s * 1.0, -7.2, -3.0), (0, s * 0.3, 0)).box("socket", -0.1, -0.5, -1.4, 0.2, 0.6, 2.8)            # a crack
        for i in range(2):
            kid(sk, (s * (0.8 + i * 0.9), -7.0 - 0.0, -5.3), (0, 0, s * 0.3)).box(red, -0.25, 0, -0.12, 0.5, 1.8, 0.3)      # painted marks
        n = "l" if s > 0 else "r"
        h1 = head.add(Part(f"horn_{n}", (s * 2.8, -6.4, -2.6), (-0.35, 0, s * 0.85)))
        w_ = W.dk("ho_wood")
        h1.box("ho_wood", -1.15, -2.2, -1.15, 2.3, 2.8, 2.3, s < 0)
        h1.box("ho_wood", -0.95, -6, -0.95, 1.9, 4.2, 1.9, s < 0)
        for i in range(4):
            h1.box(w_, -1.2 + i * 0.03, -1.6 - i * 1.2, -1.2 + i * 0.03, 2.4 - i * 0.06, 0.5, 2.4 - i * 0.06, s < 0)
        h2 = h1.add(Part(f"horn_{n}_tip", (0, -5.8, 0), (0.2, 0, -s * 0.8)))
        h2.box("ho_wood", -0.75, -3.0, -0.75, 1.5, 3.6, 1.5, s < 0)
        h2.box("ho_wood", -0.55, -5.4, -0.55, 1.1, 2.6, 1.1, s < 0)
        for i in range(3):
            h2.box(w_, -0.85 + i * 0.08, -1.0 - i * 1.4, -0.85 + i * 0.08, 1.7 - i * 0.16, 0.45, 1.7 - i * 0.16, s < 0)
        h2.box(bone, -0.4, -7.2, -0.4, 0.8, 1.9, 0.8, s < 0)
        for i, l in enumerate((3.4, 2.4)):                                     # hanging charms
            c = kid(h1, (0, -2.4 - i * 1.8, 0.9), (0.3, 0, -s * 0.85))
            c.box(hide, -0.1, 0, -0.1, 0.2, l, 0.2)
            c.box(bone, -0.45, l - 0.2, -0.45, 0.9, 1.0, 0.9)
            c.box(red, -0.3, l + 0.7, -0.08, 0.6, 1.8, 0.16)
    la, ra = e_arm(body, "l"), e_arm(body, "r")
    ra.rot, la.rot = (-0.95, 0, 0), (-0.35, 0, 0)                               # staff held out in front
    e["fore_r"].rot = (0.02, 0, 0)
    e["arm_r"].rot = (0.0, 0, 0)
    A.fist(e["arm_r"], -1, 2.8, "ho_skin", W.dk("ho_skin"), y=-1.2, h=2.6)
    A.hand(e["arm_l"], 1, 2.9, "ho_skin", bone, fingers=4, fl=2.6, palm=2.0, curl=0.3, claw=1.0, y=-0.6)
    st = ra.add(Part("hand_r", (0, 13.6, -0.8), (0.73, 0, 0)))
    for i in range(8):                                                        # a crooked staff wound with hide
        st.box("ho_wood" if i % 2 else W.dk("ho_wood"), -0.8 + 0.12 * (-1) ** i, -16 + i * 4.1, -0.8 + 0.1 * ((i // 2) % 2), 1.6, 4.3, 1.6)
    for y in (-1.4, -0.4, 0.6, 1.6):
        kid(st, (0, y, 0), (0, 0, 0.12)).box(hide, -1.0, -0.4, -1.0, 2.0, 0.7, 2.0)
    st.box(bone, -1.8, -17.2, -1.8, 3.6, 1.2, 3.6)
    st.box(bone, -1.3, -18.4, -1.3, 2.6, 1.4, 2.6)
    for i in range(6):                                                        # the cage: six ribs bending in to a point
        a = i * math.pi / 3
        q = kid(st, (math.sin(a) * 1.5, -17.4, math.cos(a) * 1.5), (-0.28, a, 0))
        q.box(bone, -0.35, -3.6, -0.35, 0.7, 3.8, 0.7)
        q = kid(q, (0, -3.4, 0), (0.42, 0, 0))
        q.box(bone, -0.3, -3.2, -0.3, 0.6, 3.4, 0.6)
        q = kid(q, (0, -3.0, 0), (0.5, 0, 0))
        q.box(bone, -0.22, -1.8, -0.22, 0.44, 2.0, 0.44)
    kid(st, (0, -20.6, 0), (0, 0.5, 0)).box(bone, -2.3, -0.2, -2.3, 0.5, 0.4, 4.6)
    st.box(bone, -0.7, -25.4, -0.7, 1.4, 1.2, 1.4)
    A.shard(st, bone, (0, -25.0, 0), (0, 0, 0), 0.8, 2.6)
    core = st.add(Part("core", (0, -21, 0)))
    core.box(fire, -1.2, -1.8, -1.2, 2.4, 3.6, 2.4)
    core.box(fire, -0.7, -3.0, -0.7, 1.4, 5.0, 1.4)
    kid(core, (0, 0, 0), (0, 0.78, 0)).box(fire, -1.1, -1.2, -1.1, 2.2, 2.4, 2.2)
    for i in range(4):
        lock(st, red if i % 2 else rd, (math.sin(i * 1.57) * 1.2, -16.6, math.cos(i * 1.57) * 1.2), (0.12, 0, 0.1 * (-1) ** i), 0.8, 5.0 + (i % 3), 0.25)
    for i, a in enumerate((0.4, 2.5, 4.6)):                                     # spirits that circle at half health: burning skulls
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(a) * 12, -12, math.sin(a) * 12)))
        o.box(bone, -1.1, -1.6, -1.1, 2.2, 1.8, 2.2)
        o.box(bone, -0.7, 0.1, -1.1, 1.4, 0.8, 1.4)
        o.box(fire, -0.9, -1.0, -0.9, 1.8, 1.6, 1.8)
        for s in (1, -1):
            sb(o, fire, s, 0.25, -0.9, -1.25, 0.6, 0.6, 0.3)
        for j in range(5):
            lock(o, fire, (math.sin(j * 1.26) * 0.7, -1.2, 0.2 + math.cos(j * 1.26) * 0.7), (-0.5, 0, math.sin(j * 1.26) * 0.3), 0.8, 2.6 + (j % 2), 0.5, up=True)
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
