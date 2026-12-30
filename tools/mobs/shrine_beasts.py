"""The creatures of the shrines and of the Wardwright Dominion (DESIGN-DOCUMENT §28 and §32f): the three hidden
guardians (Moss-Shell Sleeper, Lanternwhale with its calf, Hoarfang), Aurieth, the wardens of the Warden Legions, the
Index of the Spilled Stacks and the Crown's general at the top of the Ascending Stair.

Not run on its own: tools/mobs/wave.py imports this last and appends MOBS. Part names are the ones WaveModel animates.
"""
from __future__ import annotations

import math
import random

import wave as W
import anatomy as A
from anatomy import kid, lock, sb
from den_beasts import hull, side_box
from den_beasts_2 import LR, arm_of, drum, leg_of
from mobmodel import Part
from myth_beasts import ring

W.MATS.update({
    # the Moss-Shell Sleeper: basalt, moss and old rune light
    "ms_rock": ((92, 98, 94), (134, 140, 130), (54, 60, 60), "rock", False),
    "ms_plate": ((72, 82, 76), (112, 124, 108), (40, 48, 48), "shell_plate", False),
    "ms_moss": ((84, 122, 56), (132, 168, 82), (48, 78, 38), "moss", False),
    "ms_skin": ((104, 112, 92), (146, 154, 126), (64, 72, 60), "scale", False),
    "ms_belly": ((156, 152, 122), (194, 190, 158), (108, 104, 82), "bands", False),
    "ms_rune": ((112, 232, 190), (224, 255, 240), (52, 170, 134), "flame", True),
    "ms_leaf": ((72, 118, 52), (116, 164, 76), (40, 74, 34), "leaf", False),
    "ms_trunk": ((96, 72, 52), (128, 100, 74), (60, 44, 34), "bark", False),
    # the Lanternwhale: pale hide, teal light under the skin
    "lw_hide": ((158, 186, 196), (214, 232, 236), (96, 126, 144), "skin", False),
    "lw_back": ((92, 124, 142), (140, 172, 186), (54, 80, 100), "speck", False),
    "lw_belly": ((222, 230, 226), (246, 250, 246), (168, 184, 186), "bands", False),
    "lw_glow": ((116, 240, 226), (232, 255, 250), (50, 178, 176), "flame", True),
    "lw_barn": ((186, 182, 162), (220, 216, 198), (130, 128, 114), "rock", False),
    "lw_weed": ((62, 116, 98), (100, 158, 130), (36, 74, 66), "leaf", False),
    # Hoarfang: white fur, seams of dark rock, a mane of storm
    "hf_fur": ((224, 228, 234), (250, 252, 255), (164, 174, 192), "fur", False),
    "hf_seam": ((62, 68, 86), (98, 106, 128), (36, 40, 54), "rock", False),
    "hf_belly": ((238, 238, 236), (255, 255, 253), (190, 194, 200), "fur", False),
    "hf_storm": ((134, 148, 176), (196, 208, 228), (84, 96, 126), "fur", False),
    "hf_cloud": ((206, 216, 232), (246, 250, 255), (150, 164, 192), "fur", False),
    "hf_bolt": ((150, 214, 255), (240, 252, 255), (70, 146, 236), "flame", True),
    "hf_claw": ((72, 78, 96), (128, 136, 158), (40, 44, 58), "bone", False),
    # Aurieth: a Veilkeeper of beaten gold
    "au_robe": ((214, 204, 186), (244, 238, 224), (158, 146, 128), "cloth", False),
    "au_under": ((112, 92, 98), (154, 130, 132), (70, 56, 66), "cloth", False),
    "au_gold": ((206, 162, 74), (252, 224, 140), (136, 96, 38), "metal", False),
    "au_edge": ((246, 226, 160), (255, 250, 222), (196, 158, 84), "metal", False),
    "au_light": ((255, 226, 132), (255, 253, 226), (232, 158, 56), "flame", True),
    "au_marble": ((206, 202, 194), (238, 236, 230), (150, 146, 142), "rock", False),
    "au_iron": ((88, 84, 92), (142, 138, 148), (50, 48, 56), "metal", False),
    # the Warden Legions: sandstone soldiers, brass and a banked light
    "wl_stone": ((186, 142, 100), (222, 184, 140), (128, 92, 64), "rock", False),
    "wl_dark": ((132, 92, 66), (170, 126, 94), (84, 58, 44), "rock", False),
    "wl_brass": ((168, 126, 62), (222, 184, 108), (104, 76, 38), "metal", False),
    "wl_core": ((92, 218, 214), (220, 255, 250), (36, 150, 158), "flame", True),
    "wl_sash": ((44, 104, 112), (76, 146, 150), (26, 66, 76), "cloth", False),
    "wl_pale": ((224, 208, 178), (246, 236, 214), (174, 156, 126), "rock", False),
    # the Index: covers, pages and a ribbon that reads you back
    "ix_red": ((118, 44, 44), (164, 78, 70), (72, 24, 28), "leather", False),
    "ix_blue": ((44, 62, 96), (80, 104, 144), (24, 36, 60), "leather", False),
    "ix_green": ((52, 82, 62), (88, 124, 94), (30, 50, 40), "leather", False),
    "ix_brown": ((108, 78, 52), (150, 116, 82), (66, 46, 32), "leather", False),
    "ix_page": ((224, 212, 182), (248, 240, 216), (176, 160, 128), "paper", False),
    "ix_brass": ((172, 136, 70), (226, 194, 120), (108, 80, 40), "metal", False),
    "ix_hex": ((184, 96, 236), (240, 206, 255), (114, 44, 176), "flame", True),
    "ix_ink": ((30, 24, 40), (64, 52, 84), (12, 10, 18), "ink", False),
    # the general of the Ascending Stair: a cloud court's black lacquer and red cord
    "gs_lacq": ((40, 44, 58), (84, 92, 112), (20, 22, 32), "metal", False),
    "gs_cord": ((166, 44, 48), (216, 92, 84), (102, 22, 30), "bands", False),
    "gs_silk": ((186, 194, 212), (230, 236, 246), (130, 138, 160), "cloth", False),
    "gs_jade": ((92, 160, 134), (152, 208, 182), (52, 106, 90), "smooth", False),
    "gs_face": ((222, 216, 206), (246, 242, 236), (166, 158, 150), "smooth", False),
    "gs_void": ((168, 128, 255), (236, 222, 255), (96, 54, 208), "flame", True),
    "gs_steel": ((172, 182, 198), (232, 240, 250), (106, 116, 134), "metal", False),
})


# ---------------------------------------------------------------- the three hidden guardians

def plate(p, mat, edge, at, rot, w, h, t=1.6):
    """One plate of the shell: a stepped slab with a lighter rim."""
    q = kid(p, at, rot)
    q.box(edge, -w / 2, -t * 0.4, -h / 2, w, t * 0.7, h)
    q.box(mat, -w * 0.42, -t * 0.8, -h * 0.42, w * 0.84, t * 0.6, h * 0.84)
    q.box(mat, -w * 0.24, -t * 1.15, -h * 0.26, w * 0.5, t * 0.5, h * 0.52)
    return q


def tiny_tree(p, at, h, seed):
    r = random.Random(seed)
    q = kid(p, at, (r.uniform(-0.12, 0.12), r.uniform(0, 3), r.uniform(-0.14, 0.14)))
    q.box("ms_trunk", -0.35, -h * 0.55, -0.35, 0.7, h * 0.6, 0.7)
    for i in range(3):
        k = 1.0 - i * 0.24
        kid(q, (r.uniform(-0.3, 0.3), -h * (0.48 + 0.2 * i), r.uniform(-0.3, 0.3)), (0, r.uniform(0, 1.5), 0)).box(
            "ms_leaf" if i % 2 else "ms_moss", -h * 0.3 * k, -h * 0.13, -h * 0.3 * k, h * 0.6 * k, h * 0.24, h * 0.6 * k)


def moss_shell_sleeper():
    """A tortoise that has slept so long that a wood grew on it. Plates of basalt, a ridge of tiny trees, one rune."""
    rk, pl, ms, sk, be, ru = "ms_rock", "ms_plate", "ms_moss", "ms_skin", "ms_belly", "ms_rune"
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    # the box of the body under the shell
    body.box(sk, -14, -4, -21, 28, 9, 42)
    body.box(be, -12, 4, -19, 24, 2.4, 38)
    # the dome, laid in courses so that it stays blocky
    for y, w, d, m in ((-4.5, 40, 54, rk), (-8.5, 38, 51, pl), (-12.5, 33, 45, rk), (-16.2, 26, 37, pl), (-19.4, 18, 27, rk), (-21.6, 10, 17, pl)):
        cut = w * 0.14
        body.box(m, -w / 2, y, -d / 2 + cut, w, 4.6, d - 2 * cut)
        body.box(m, -w / 2 + cut, y, -d / 2, w - 2 * cut, 4.6, d)
    # rim plates hanging over the edge, a second row of great plates, a keel
    for i in range(9):
        z = -21.5 + i * 5.4
        for s in (1, -1):
            plate(body, pl, rk, (s * (20.0 - 0.09 * (z * z) / 12), -2.6 + 0.3 * (i % 2), z), (0, 0, s * 1.08), 6.4, 5.6)
    for i in range(6):
        z = -17 + i * 6.8
        for s in (1, -1):
            plate(body, rk if i % 2 else pl, ms if i % 3 == 0 else rk, (s * (15.6 - z * z * 0.011), -11.6 + z * z * 0.004, z), (0, 0, s * 0.72), 9.0, 7.2, 2.0)
    for i in range(5):
        z = -14 + i * 7
        plate(body, pl, rk, (0, -20.9 + z * z * 0.028, z), (z * 0.022, 0, 0), 9.6, 7.4, 2.4)
    for i, x in enumerate((-8, 0, 8)):
        plate(body, rk, pl, (x, -5, -26.4 + abs(x) * 0.16), (-1.1, 0, 0), 8, 5)
        plate(body, rk, pl, (x, -5, 26.4 - abs(x) * 0.16), (1.1, 0, 0), 8, 5)
    # moss in the joints and hanging from the rim
    r = random.Random(7)
    for i in range(22):
        a = i * 2 * math.pi / 22
        x, z = math.sin(a) * 19.8, math.cos(a) * 25.6
        lock(body, ms, (x, -1.0, z), (math.cos(a) * 0.2, 0, -math.sin(a) * 0.2), 3.0, 3.0 + r.random() * 3.4, 0.8)
    for x, z, w in ((9, -13, 7), (-11, -4, 8), (10, 8, 8), (-8, 14, 7), (3, -3, 6), (-3, 6, 6)):
        y = -21.8 + (x * x) * 0.062 + (z * z) * 0.019
        kid(body, (x, y, z), (z * 0.02, 0.3, x * 0.045)).box(ms, -w / 2, -0.9, -w / 2, w, 1.6, w)
    for i, (x, z) in enumerate(((0, -11), (-3, -4), (3.4, 1), (-1.5, 6), (2.6, 12), (-9, -9), (9.5, -5), (-10, 5), (9, 13))):
        tiny_tree(body, (x, -22.4 + x * x * 0.06 + z * z * 0.02, z), 7.5 + (i * 5 % 4), i + 3)
    # the System's sigil, cut in the front of the shell: a circle, a bar and three drops of light
    g = kid(body, (0, -13.8, -21.2), (-0.70, 0, 0))
    g.box(pl, -7, -7, -0.4, 14, 14, 1.4)
    ring(g, ru, 5.4, 16, (2.0, 0.8, 0.8), z=-0.5)
    g.box(ru, -0.45, -4.2, -0.9, 0.9, 8.4, 0.8)
    for s in (1, -1):
        kid(g, (s * 2.2, 0, -0.5), (0, 0, s * 0.78)).box(ru, -0.45, -2.6, -0.4, 0.9, 5.2, 0.8)
    # neck and head: a heavy hooked beak, a brow of stone, old kind eyes
    neck = body.add(Part("neck", (0, -1, -20), (-0.12, 0, 0)))
    hull(neck, sk, 10, 9, 13, y=0, z=-12)
    for i in range(4):
        kid(neck, (0, 0, -2 - i * 3), (0.05, 0, 0)).box(be if i % 2 else sk, -5.3, -4.4, -0.7, 10.6, 9, 1.3)
    A.beard(neck, ms, (0, 4.2, -5), 5, 5.0, 1.7, 1.8, 0.8, 0.2)
    head = neck.add(Part("head", (0, -0.6, -11.5), (0.12, 0, 0)))
    hull(head, sk, 12, 9.6, 9.5, y=-1, z=-9)
    head.box(rk, -5.6, -7.0, -8.0, 11.2, 2.4, 8)
    head.box(sk, -4.6, -3.6, -13.0, 9.2, 5.4, 5)
    head.box("ms_belly", -3.4, -2.8, -14.8, 6.8, 4.4, 2.6)
    kid(head, (0, 1.2, -14.2), (0.3, 0, 0)).box(be, -1.6, -0.6, -1.0, 3.2, 3.4, 1.6)
    for s in (1, -1):
        A.eye(head, s, (5.0, -3.4, -8.0), 2.4, 1.9, ("socket", "ms_rune"), yaw=0.9, tilt=0.05, brow=rk, deep=0.8)
        kid(head, (s * 4.6, -6.6, -6), (0, 0, s * 0.35)).box(rk, -1.6, -1.8, -2.6, 3.2, 2.6, 5.4)
        kid(head, (s * 5.8, 1.6, -4.6), (0.2, 0, s * 0.2)).box(ms, -0.6, 0, -2, 1.0, 4.4, 3.6)
        head.box("nose", s * 1.8 - 0.5, -2.4, -15.0, 1.0, 0.8, 0.5)
    for i in range(3):
        plate(head, rk, pl, (0, -7.0, -6.6 + i * 2.8), (0.05, 0, 0), 4.6 - i * 0.5, 2.6, 1.2)
    jaw = head.add(Part("jaw", (0, 2.6, -2.4)))
    jaw.box(sk, -4.6, 0, -10.0, 9.2, 2.2, 10.4)
    jaw.box(be, -3.2, 0.2, -12.0, 6.4, 2.0, 2.6)
    jaw.box("mouth", -3.6, -0.3, -11, 7.2, 0.5, 9)
    A.beard(jaw, ms, (0, 2.0, -8.5), 5, 5.5, 1.5, 1.4, 0.8, 0.12)
    # four pillars of legs, turned out
    for n, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        p = A.named_leg(root, (f"leg_{n}",), (sx * 14.5, 14, sz * 15), sx, 7.6,
                        [(0.12 if sz < 0 else -0.12, 0.5, 9.5, 8.6, 10, 9, sk), (-0.16 if sz < 0 else 0.16, 0.5, 9.0, 9.2, 9.4, 9.6, sk)])
        f = p[-1]
        A.paw(f, sx, 10.4, 11.0, sk, sk, "ms_plate", toes=4, h=2.4, cl=2.6)
        for i in range(3):
            plate(p[0], rk, pl, (sx * 4.8, 0.6 + i * 2.6, 0.4 * (i % 2)), (0, 0, sx * 1.45), 3.0, 6.4 - i, 1.4)
    W.scale_tail(body, sk, rk, be, 4, 5.0, 6.0, (0, 0.6, 20), (-0.30, -0.10, 0.06), hw=0.8)
    return root


def whale(calf=False):
    """A pale whale that swims through the air. Light runs under its skin in rows of spots, and its throat glows when it
    sings. The calf is rounder, with a bigger head and no growth on it."""
    hd, bk, be, gl = "lw_hide", "lw_back", "lw_belly", "lw_glow"
    root = Part("root")
    body = root.add(Part("body", (0, 8, 0)))
    k = 1.18 if calf else 1.0
    # the trunk in long steps from the head to the root of the tail
    secs = ((-18, 11, 21, 17.0), (-8, 13, 23, 18.6), (4, 12, 20.6, 16.6), (15, 9, 16.6, 13.4)) if not calf else ((-9, 9, 20, 16.4), (-1, 9, 20.4, 16.6), (7, 7, 16.4, 13.4))
    for z, d, w, h in secs:
        hull(body, hd, w * k, h * k, d + 1.2, y=0, z=z, cut=0.22, ends=False)
        body.box(bk, -w * 0.33 * k, -h * 0.54 * k, z, w * 0.66 * k, h * 0.16 * k, d + 1.0)
        body.box(be, -w * 0.35 * k, h * 0.42 * k, z, w * 0.7 * k, h * 0.13 * k, d + 1.0)
        for i in range(5):                                                    # the pleats of the throat and belly
            x = (i - 2) * w * 0.155 * k
            body.box(be, x - 0.7, h * 0.5 * k, z, 1.4, h * 0.075 * k, d + 0.8)
        for s in (1, -1):                                                     # lantern spots, two rows
            for j in range(2 if calf else 3):
                zz = z + (j + 0.5) * d / (2 if calf else 3)
                q = kid(body, (s * w * 0.5 * k, -h * 0.05 + (j % 2) * 2.0, zz))
                q.box(gl, -0.5, -0.9, -0.9, 1.0, 1.8, 1.8)
                q.box(hd, -0.35, -1.3, -1.3, 0.7, 2.6, 2.6)
                kid(body, (s * w * 0.41 * k, h * 0.30 * k, zz + 1.4), (0, 0, s * 0.8)).box(gl, -0.4, -0.55, -0.55, 0.9, 1.1, 1.1)
    if not calf:
        r = random.Random(11)
        for i in range(16):                                                   # barnacles and weed: it is very old
            x, z = r.uniform(-7, 7), r.uniform(-14, 18)
            y = -10.0 + abs(x) * 0.22 + max(0, z - 6) * 0.13
            q = kid(body, (x, y, z), (0, r.uniform(0, 3), x * 0.06))
            q.box("lw_barn", -1.0, -0.9, -1.0, 2.0, 1.4, 2.0)
            q.box("socket", -0.4, -1.0, -0.4, 0.8, 0.3, 0.8)
        for i in range(9):
            lock(body, "lw_weed", ((i - 4) * 2.4, 9.0, -4 + (i * 5 % 9) * 2.4), (0.25, 0, 0), 1.0, 5.0 + (i * 3 % 5), 0.5)
    fin = body.add(Part("mane", (0, -(8.0 if not calf else 8.8), 14 if not calf else 6), (-0.55, 0, 0)))
    fin.box(bk, -1.0, -6.5, -2.2, 2.0, 7.5, 5.0)
    fin.box(bk, -0.7, -9.0, -0.4, 1.4, 3.4, 3.4)
    fin.box(gl, -0.3, -9.6, 0.6, 0.6, 1.6, 1.8)
    # head: a long blunt bow, the mouth line rising to a small kind eye
    hz = secs[0][0]
    head = body.add(Part("head", (0, 0, hz + 1)))
    L = 24 if not calf else 14
    for i in range(4):
        f = i / 3
        w, h = (20.4 - 5.4 * f) * k, (12.4 - 4.4 * f) * k
        head.box(hd, -w / 2, -7.6 * k + 1.4 * f, -L * (i + 1) / 4, w, h, L / 4 + 0.8)
        head.box(bk, -w * 0.34, -8.6 * k + 1.7 * f, -L * (i + 1) / 4, w * 0.68, 1.6, L / 4 + 0.7)
    for i in range(6 if not calf else 0):                                     # knobs along the brow
        for s in (1, -1):
            q = kid(head, (s * (5.4 - i * 0.55), -7.6 + i * 0.3, -4 - i * 3.6))
            q.box("lw_barn" if i % 2 else hd, -0.9, -1.2, -0.9, 1.8, 1.6, 1.8)
            q.box(gl, -0.35, -1.5, -0.35, 0.7, 0.5, 0.7)
    for s in (1, -1):
        A.eye(head, s, (9.9 * k, 0.6, -3.2), 2.2, 1.8, ("socket", gl), yaw=1.5, tilt=0.0, brow=bk, deep=0.7)
        head.box(gl, s * 9.0 * k - 0.4, -3.4, -L * 0.62, 0.8, 1.4, 1.4)
    jaw = head.add(Part("jaw", (0, 4.4 * k, -0.5)))
    for i in range(4):
        f = i / 3
        w = (20.8 - 5.0 * f) * k
        jaw.box(be, -w / 2, -1.2, -(L + 0.8) * (i + 1) / 4, w, (6.4 - 3.0 * f) * k, L / 4 + 1.0)
        for j in range(5):
            jaw.box(be, (j - 2) * w * 0.18 - 0.7, (4.9 - 2.8 * f) * k, -(L + 0.5) * (i + 1) / 4, 1.4, 1.2, L / 4 + 0.8)
    sac = jaw.add(Part("sac", (0, 4.4 * k, -L * 0.34)))
    sac.box(gl, -4.6, -0.4, -4.4, 9.2, 1.4, 8.8)
    # flippers with glowing edges
    for n, s in LR:
        fl = body.add(Part(f"wing_{n}", (s * 9.6 * k, 4.6, -10 if not calf else -3), (0.0, s * 0.35, s * 0.32)))
        n_s = 5 if not calf else 3
        for i in range(n_s):
            f = i / (n_s - 1)
            side_box(fl, hd, s, i * 4.6 - 0.4, -0.9 + 0.2 * i, -4.0 + 0.7 * i, 5.0, 1.8 - 0.24 * i, 8.4 - 1.2 * i)
            side_box(fl, bk, s, i * 4.6 - 0.4, -1.15 + 0.2 * i, -3.0 + 0.8 * i, 5.0, 0.5, 6.0 - 0.9 * i)
            side_box(fl, gl, s, i * 4.6 + 0.6, -0.3 + 0.1 * i, 4.2 - 0.5 * i, 3.2, 0.7, 0.8)
    # the tail as a chain, flukes at the end
    seg, pv, w0 = body, (0, -0.6, secs[-1][0] + secs[-1][1]), 13.6 if not calf else 13.0
    n_t = 4 if not calf else 3
    for i in range(n_t):
        f = i / n_t
        w, h, l = w0 * (1 - 0.72 * f), 11.0 * (1 - 0.66 * f), 6.4 if not calf else 4.4
        t = seg.add(Part(f"seg{i + 1}", pv))
        hull(t, hd, w, h, l + 0.8, z=-0.4, ends=False)
        t.box(bk, -w * 0.3, -h * 0.56, -0.2, w * 0.6, h * 0.16, l + 0.3)
        t.box(be, -w * 0.3, h * 0.42, -0.2, w * 0.6, h * 0.12, l + 0.3)
        for s in (1, -1):
            t.box(gl, s * w * 0.5 - 0.45, -0.8, l * 0.35, 0.9, 1.5, 1.5)
        seg, pv = t, (0, 0, l)
    fk = seg.add(Part("tail1", pv))
    fk.box(hd, -2.2, -1.4, -0.6, 4.4, 2.8, 4)
    for s in (1, -1):
        q = kid(fk, (s * 1.4, 0, 1.4), (0, s * -0.45, 0))
        for i in range(4):
            side_box(q, hd, s, i * 3.0 - 0.3, -0.8 + 0.12 * i, -1.6 + i * 0.9, 3.4, 1.6 - 0.25 * i, 5.4 - 0.9 * i)
            side_box(q, gl, s, i * 3.0 + 0.4, -0.3, 3.6 - 0.05 * i, 2.0, 0.6, 0.7)
    return root


def lanternwhale():
    return whale()


def lanternwhale_calf():
    root = whale(True)
    return root


def hoarfang():
    """The white tiger of the cloud sea. His stripes are seams of dark rock, his mane is a storm that has not broken yet
    and there is lightning at the back of his mouth."""
    fu, sm, be, st, cl, bo, cw = "hf_fur", "hf_seam", "hf_belly", "hf_storm", "hf_cloud", "hf_bolt", "hf_claw"
    root, body = W.beast(15, 13.5, 34, 17, 5.4, fu, cl, be, fu, style="paw", coat=(2, 9, 4.6), claw=cw, lower=fu, thigh=1.1, toes=4)
    # stripes: broken seams of rock over the back and down the flanks
    for i in range(8):
        z = -12.5 + i * 3.7
        body.box(sm, -4.6 + (i % 2), -14.35, z, 9.2 - 2 * (i % 2), 0.9, 1.5)
        for s in (1, -1):
            for j, (y, h) in enumerate(((-13.2, 4.0), (-8.6, 3.6), (-4.6, 2.6))):
                if (i + j) % 4 == 3:
                    continue
                kid(body, (s * (7.7 - 0.18 * j), y, z + 0.7 * j), (0.24 * (-1) ** (i + j), 0, s * -0.1)).box(sm, -0.55, 0, -0.7, 1.1, h, 1.4 - 0.2 * j)
        if i % 2 == 0:
            A.shard(body, sm, (0, -14.4, z + 0.8), (-0.7, 0, 0), 1.5, 2.8)
    # neck in the storm
    neck = body.add(Part("neck", (0, -10.0, -14.6), (0.02, 0, 0)))
    hull(neck, fu, 12, 12, 10, z=-9)
    for r, (z, rad, l, m, a) in enumerate(((1.5, 6.0, 9.5, st, cl), (-2.0, 6.0, 8.0, cl, st), (-5.2, 5.4, 6.0, st, cl))):
        A.ruff(neck, m, rad, z, 15, l, -2.9, 2.9, lean=-0.95 + 0.1 * r, w=3.4 - 0.3 * r, t=1.6, alt=a)
    mane = neck.add(Part("mane", (0, -6.4, -1)))
    for i in range(9):
        x = (i - 4) * 1.5
        lock(mane, cl if i % 2 else st, (x, 0.4 + abs(x) * 0.16, 1.0 - (i % 3)), (-1.05, 0, x * 0.14), 2.6, 9.0 - abs(x) * 0.5, 1.8, bo if i % 3 == 1 else None, up=True)
    # head: broad, short muzzle, heavy cheeks
    head = neck.add(Part("head", (0, -2.2, -8.6), (0.06, 0, 0)))
    hull(head, fu, 12.4, 10.4, 9.4, y=-1.0, z=-8.6)
    head.box(fu, -5.2, -7.4, -7.4, 10.4, 2.0, 6.6)
    m = dict(fur=be, dark=cl, nose="nose", socket="socket", lip="lip", tooth="tooth", mouth="mouth", tongue="tongue_pink")
    A.muzzle(head, m, -8.0, 5.6, 7.6, 6.2, 4.6, 3.8, -2.6, nose=1.7, steps=3, tooth_n=4, fang_h=3.4, whisk=cl)
    head.box(fu, -1.8, -5.2, -12.4, 3.6, 2.8, 5.0)
    for s in (1, -1):
        A.eye(head, s, (3.6, -3.7, -8.8), 2.3, 1.5, ("socket", bo), yaw=0.35, tilt=0.30, brow=sm, deep=0.8)
        for i in range(3):                                                    # cheeks: stripes over long hair
            lock(head, be if i % 2 else fu, (s * 5.8, -1.4 + i * 1.4, -4.6 + i * 0.6), (0.25, 0, s * -0.65), 2.4, 5.6 - i * 0.6, 1.4, sm)
            kid(head, (s * 5.9, -4.6 + i * 1.7, -6.4 + i * 0.5), (0, 0, s * 0.5)).box(sm, -0.6, -0.5, -1.8, 1.1, 0.9, 3.8 - 0.5 * i)
            kid(head, (s * (1.3 + i * 1.5), -7.4 + 0.1 * i, -6.0 + i * 0.8), (0, s * 0.25, 0)).box(sm, -0.35, -0.2, -1.2, 0.7, 0.5, 2.6 - 0.5 * i)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 4.6, -6.6, -1.8), (0.05, s * -0.25, s * 0.35)))
        A.ear(e, s, fu, "lip", 4.0, 4.4, 1.3, tip=sm, tuft=cl)
    head.box(sm, -0.45, -7.65, -6.6, 0.9, 0.5, 2.6)
    jaw = head.add(Part("jaw", (0, 2.0, -3.6)))
    A.lower_jaw(jaw, m, 9.0, 6.8, 5.0, h=2.0, tooth_n=3, fang_h=2.6)
    A.beard(jaw, cl, (0, 1.8, -6.0), 5, 5.0, 1.2, 1.4, 0.9, 0.25, bo)
    # legs: bands of rock, cloud round the ankles
    for n, s in (("fl", 1), ("fr", -1), ("bl", 1), ("br", -1)):
        lg = next(c for c in root.children if c.name == f"leg_{n}")
        for i in range(3):
            lg.box(sm, s * 2.2 - 1.3, 1.6 + i * 2.6, -3.6, 2.8, 0.9, 6.6 - i, s < 0)
        low = lg.children[0] if lg.children else lg
        for i in range(8):
            a = i * math.pi / 4
            lock(low, cl if i % 2 else st, (math.sin(a) * 2.6, 3.4, math.cos(a) * 2.6), (math.cos(a) * 0.5, 0, -math.sin(a) * 0.5), 1.8, 3.4, 1.0)

    seg, pv, rot = body, (0, -10.5, 16.0), (-0.85, 0.16, 0.18, 0.2, 0.22, 0.2)
    for i in range(6):
        t = seg.add(Part(f"tail{i + 1}", pv, (rot[i], 0, 0)))
        w = 3.8 - i * 0.18
        t.box(fu, -w / 2, -w / 2, -0.3, w, w, 6.6)
        t.box(sm, -w * 0.54, -w * 0.54, 3.4, w * 1.08, w * 1.08, 1.5)
        if i >= 4:
            for j in range(6):
                a = j * math.pi / 3
                lock(t, cl if j % 2 else st, (math.sin(a) * 1.5, -math.cos(a) * 1.5, 3.0), (1.35, 0, a), 2.0, 5.0, 1.2, bo if i == 5 else None)
        seg, pv = t, (0, 0, 6.2)
    return root


# ---------------------------------------------------------------- Aurieth

def blade_wing(body, name, s, at, rot, span, n, l0, l1, a0, a1):
    """A wing whose feathers are swords: a jointed arm of iron, three rows of beaten-gold blades fanned from it."""
    w = body.add(Part(name, (s * at[0], at[1], at[2]), (rot[0], s * rot[1], s * rot[2])))
    side_box(w, "au_iron", s, -0.6, -0.9, -0.8, span * 0.42, 1.8, 1.6)
    side_box(w, "au_gold", s, span * 0.36, -1.2, -1.0, span * 0.16, 2.4, 2.0)
    side_box(w, "au_iron", s, span * 0.48, -0.7, -0.65, span * 0.44, 1.4, 1.3)
    side_box(w, "au_edge", s, span * 0.9, -0.9, -0.5, span * 0.1, 1.2, 1.0)
    for i in range(n):
        f = i / (n - 1)
        a = a0 + (a1 - a0) * f
        l = l0 + (l1 - l0) * math.sin(f * math.pi * 0.62)
        b = kid(w, (s * span * (0.06 + 0.92 * f), 0.3, 0.25 * (i % 2)), (0.02, 0, -s * a))
        b.box("au_gold", -0.95, 0, -0.18, 1.9, l * 0.74, 0.36, s < 0)
        b.box("au_edge", -1.15 if s > 0 else 0.75, 0.6, -0.1, 0.4, l * 0.76, 0.2, s < 0)
        b.box("au_gold", -0.7, l * 0.72, -0.15, 1.4, l * 0.18, 0.3, s < 0)
        b.box("au_edge", -0.36, l * 0.88, -0.1, 0.72, l * 0.14, 0.2, s < 0)
        if i % 2 == 0:                                                        # short coverts over the roots
            c = kid(w, (s * span * (0.1 + 0.84 * f), -0.2, -0.75), (-0.08, 0, -s * (a * 0.9 + 0.05)))
            c.box("au_edge", -1.0, 0, -0.18, 2.0, l * 0.3, 0.34, s < 0)
            c.box("au_gold", -0.6, l * 0.28, -0.14, 1.2, l * 0.1, 0.28, s < 0)
    return w


def giant_hand(root, name, s, at, blade=False):
    """One of the stone hands that rise in the second half; the right one holds the Unclaimed Blade itself."""
    mb, gd = "au_marble", "au_gold"
    h = root.add(Part(name, at))
    h.box(mb, -4.2, -5.0, -2.4, 8.4, 9.0, 4.8)
    h.box(mb, -4.8, -4.4, -2.0, 9.6, 5.0, 4.0)
    drum(h, mb, 3.0, 3.6, 5.0)
    drum(h, gd, 3.5, 5.0, 1.4)
    drum(h, "au_light", 3.2, 6.8, 0.5)
    for i in range(4):
        x = -3.5 + i * 2.35
        f = kid(h, (x, -4.6, -0.6), (1.0 if blade else 0.35, 0, (i - 1.5) * 0.05))
        f.box(mb, -1.05, -4.2 + 0.3 * abs(i - 1.5), -1.1, 2.1, 4.6, 2.2)
        g = kid(f, (0, -4.0, 0), (1.35 if blade else 0.5, 0, 0))
        g.box(mb, -0.95, -3.6, -1.0, 1.9, 4.0, 2.0)
        g.box("au_iron", -0.5, -2.2, -1.12, 0.3, 1.6, 0.3)
    t = kid(h, (-s * 4.4, -0.6, -0.8), (0.7, 0, -s * -0.7 if blade else s * 0.7))
    t.box(mb, -1.2, -4.4, -1.2, 2.4, 5.0, 2.4)
    if blade:
        b = h.add(Part(name + "_blade", (0, -6.4, -5.2), (0, 0, math.pi / 2)))
        b.box("au_iron", -0.9, -7.0, -0.9, 1.8, 14.0, 1.8)
        b.box(gd, -1.6, 6.4, -1.5, 3.2, 2.6, 3.0)
        b.box(gd, -5.4, -9.0, -1.0, 10.8, 2.0, 2.0)
        for q in (1, -1):
            kid(b, (q * 5.4, -8.0, 0), (0, 0, q * 0.5)).box(gd, -0.8, -3.2, -0.8, 1.6, 3.6, 1.6)
        b.box("au_iron", -2.0, -42.0, -0.35, 4.0, 33.4, 0.7)
        b.box("au_edge", -2.7, -41.0, -0.14, 0.9, 32.4, 0.28)
        b.box("au_edge", 1.8, -41.0, -0.14, 0.9, 32.4, 0.28)
        b.box("au_light", -0.4, -38.0, -0.45, 0.8, 28.0, 0.9)
        b.box("au_iron", -1.3, -45.0, -0.3, 2.6, 3.4, 0.6)
        b.box("au_edge", -0.6, -47.0, -0.2, 1.2, 2.4, 0.4)
    return h


def aurieth():
    """The Winged Betrayer. A Veilkeeper without a face: a gold mask with nothing cut into it, a broken halo, six wings
    made of swords. In the second half two hands of stone rise and one of them has his sword."""
    rb, un, gd, ed, li, ir = "au_robe", "au_under", "au_gold", "au_edge", "au_light", "au_iron"
    root, body, head, e = W.person(13, 14, 8.4, 4.8, 13.5, 2.3, un, un, lean=0.0)
    # breastplate and collar
    body.box(rb, -4.4, -14.3, -2.7, 8.8, 7.4, 5.4)
    for i in range(4):
        body.box(gd if i % 2 else ed, -3.9 + i * 0.35, -13.6 + i * 1.5, -3.1, 7.8 - i * 0.7, 1.3, 0.7)
    body.box(li, -0.55, -13.0, -3.35, 1.1, 5.6, 0.5)
    A.belt(body, ir, gd, 8.0, 5.0, -5.6, 1.4)
    ring(body, gd, 3.6, 12, (2.0, 1.4, 1.0), y=-14.0, z=0, axis="y", tilt=0.35, alt=ed)
    # robe: overlapping skirts, longest behind; torn hem
    for ang, n, w, l, z in ((0, 5, 8.6, 17.0, -2.7), (math.pi, 6, 9.4, 19.0, -2.9)):
        q = body.add(Part("skirt_f" if ang == 0 else "skirt_b", (0, -5.0, 0), (0.0, ang, 0)))
        A.drape(q, rb, w, l, n, (0, 0, z), rx=-0.12, t=0.6, hem=gd, seed=3 + int(ang), flare=0.22, alt=W.dk(rb))
    for n, s in LR:
        q = body.add(Part(f"skirt_{n}", (s * 4.0, -5.0, 0), (0, 0, s * -0.10)))
        A.drape(q, rb, 5.4, 17.5, 4, (s * 0.4, 0, 0), rx=-0.02, t=0.6, hem=gd, seed=9 + s, flare=0.2, face=-s * math.pi / 2, alt=W.dk(rb))
        t = body.add(Part(f"tabard_{n}", (s * 1.6, -5.6, -3.2), (-0.10, 0, s * -0.03)))
        t.box(gd, -1.1, 0, -0.2, 2.2, 15.0, 0.4, s < 0)
        t.box(li, -0.35, 1.0, -0.36, 0.7, 12.0, 0.3)
        kid(t, (0, 15.0, 0), (0, 0, 0.785)).box(ed, -0.85, -0.85, -0.18, 1.7, 1.7, 0.36)
    # head: a smooth mask, a seam of light where a face would open, a hood
    head.box(un, -1.2, -1.6, -1.2, 2.4, 2.2, 2.4)
    head.box(gd, -2.4, -7.4, -2.6, 4.8, 6.0, 4.6)
    head.box(ed, -1.9, -7.0, -3.0, 3.8, 5.0, 0.8)
    head.box(ed, -1.2, -2.6, -2.9, 2.4, 1.6, 0.9)
    head.box(li, -0.18, -6.8, -3.12, 0.36, 5.2, 0.3)
    head.box(ir, -2.7, -5.4, -2.2, 0.5, 2.8, 3.4)
    head.box(ir, 2.2, -5.4, -2.2, 0.5, 2.8, 3.4)
    head.box(rb, -2.9, -8.4, -1.8, 5.8, 2.2, 4.6)
    head.box(rb, -2.9, -7.4, 1.2, 5.8, 7.6, 1.8)
    for s in (1, -1):
        head.box(rb, s * 2.75 - 0.4, -7.8, -2.0, 0.8, 7.6, 4.2)
        lock(head, W.dk(rb), (s * 2.0, -0.6, 2.0), (0.25, 0, s * -0.1), 2.2, 5.0, 0.8)
    halo = head.add(Part("halo", (0, -5.6, 3.4), (0.10, 0, 0.16)))
    for i in range(18):                                                       # the halo is broken: four pieces are gone
        if i in (3, 4, 11, 16):
            continue
        a = i * 2 * math.pi / 18
        q = kid(halo, (math.sin(a) * 7.4, -math.cos(a) * 7.4, 0.3 if i in (2, 5, 12) else 0), (0, 0, a + (0.3 if i in (2, 5) else 0)))
        q.box(gd, -1.5, -0.6, -0.4, 3.0, 1.2, 0.8)
        if i % 3 == 0:
            q.box(ed, -0.4, -3.2, -0.25, 0.8, 2.8, 0.5)
        if i % 3 == 1:
            q.box(li, -0.6, -0.3, -0.5, 1.2, 0.6, 1.0)
    # arms in bands of cloth and gold, long thin hands
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        a.box(gd, -1.7, -1.6, -1.8, 3.4, 2.0, 3.6, s < 0)
        kid(a, (s * 1.4, -1.0, 0), (0, 0, s * 0.6)).box(ed, -1.4, -0.4, -1.6, 2.8, 0.8, 3.2)
        sl = f.add(Part(f"sleeve_{side}", (0, 1.0, 0.4)))
        A.drape(sl, rb, 3.4, 7.0, 3, (0, 0, 0.8), rx=0.3, t=0.5, hem=gd, flare=0.15, seed=4)
        for i in range(3):
            f.box(gd if i % 2 else ir, -1.2, 0.8 + i * 1.5, -1.2, 2.4, 0.8, 2.4, s < 0)
        A.hand(w, s, 2.2, un, ed, fingers=4, fl=3.0, palm=2.0, curl=0.3, claw=1.0, y=-0.3)
        A.boot(e[f"leg_{side}"], s, 2.6, 3.6, gd, ed, h=2.4)
    # six wings
    for n, s in LR:
        blade_wing(body, f"wing_{n}", s, (2.0, -12.4, 3.0), (0.06, -0.24, -0.62), 24, 13, 9, 20, 0.05, 1.52)
        blade_wing(body, f"wing_{n}2", s, (2.2, -9.6, 3.4), (0.08, -0.34, -0.10), 19, 10, 8, 16, 0.05, 1.45)
        blade_wing(body, f"wing_{n}3", s, (2.0, -6.8, 3.2), (0.10, -0.42, 0.42), 14, 8, 6, 13, 0.02, 1.2)
    # the stone hands
    giant_hand(root, "f2_grasp_l", 1, (24, -2, -8))
    giant_hand(root, "f2_grasp_r", -1, (-24, -2, -8), blade=True)
    return root


# ---------------------------------------------------------------- the Warden Legions

def warden(rank):
    """A soldier carved out of the mesa. rank 0 a line warden, 1 a captain, 2 the marshal. The stone is cut in slabs with
    shadow gaps between them; a banked light sits in the chest."""
    st, dk, br, co, sa, pa = "wl_stone", "wl_dark", "wl_brass", "wl_core", "wl_sash", "wl_pale"
    big = (0, 0.6, 1.6)[rank]
    root, body, head, e = W.person(14, 14 + big, 11 + big * 1.4, 6.4 + big * 0.5, 13, 3.8 + big * 0.3, dk, dk, lean=0.02, lw=4.2 + big * 0.2, stoop=(-0.05, 0.08))
    tw, th = 11 + big * 1.4, 14 + big
    # breast slabs
    body.box(st, -tw * 0.52, -th * 1.02, -3.9, tw * 1.04, 5.6, 7.8)
    body.box(st, -tw * 0.44, -th + 5.2, -3.6, tw * 0.88, 3.0, 7.2)
    body.box(pa, -tw * 0.36, -th + 8.0, -3.4, tw * 0.72, 2.6, 6.8)
    for s in (1, -1):
        kid(body, (s * tw * 0.27, -th + 2.6, -3.9), (0.06, 0, s * 0.05)).box(st, -tw * 0.22, -2.0, -0.7, tw * 0.44, 4.4, 1.2)
        kid(body, (s * tw * 0.27, -th + 2.6, 3.9), (-0.06, 0, 0)).box(st, -tw * 0.22, -2.0, -0.5, tw * 0.44, 4.8, 1.0)
        body.box(br, s * tw * 0.40 - 0.5, -th + 0.6, -4.9, 1.0, 3.4, 0.6)
    c = body.add(Part("core", (0, -th + 4.8, -4.4)))
    kid(c, (0, 0, 0), (0, 0, 0.785)).box(br, -1.7, -1.7, -0.5, 3.4, 3.4, 1.0)
    kid(c, (0, 0, 0), (0, 0, 0.785)).box(co, -1.0, -1.0, -0.9, 2.0, 2.0, 1.2)
    for i in range(3):                                                        # chisel lines down the back
        body.box(dk, -tw * 0.3 + i * tw * 0.28, -th + 1.4, 4.3, 0.5, 9.0, 0.4)
    A.belt(body, dk, br, tw * 0.94, 7.2, -4.4, 1.8)
    # skirt of stone tassets over cloth
    for a, w in ((0, tw * 0.9), (math.pi, tw * 0.9)):
        q = body.add(Part("tasset_f" if a == 0 else "tasset_b", (0, -2.8, 0), (0, a, 0)))
        A.drape(q, sa, w * 0.5, 9.5 + rank, 3, (0, 0, -3.6), rx=-0.05, t=0.5, hem=br, rag=0.0 if rank else 0.2, seed=2)
        for s in (1, -1):
            kid(q, (s * w * 0.36, 0, -3.7), (-0.10, 0, s * -0.06)).box(st, -w * 0.16, 0, -0.6, w * 0.32, 5.6, 1.2)
    # head: a cut block with a crest, a slit for the light
    head.box(dk, -2.0, -1.2, -2.0, 4.0, 1.8, 4.0)
    head.box(st, -3.3, -7.6, -3.3, 6.6, 6.6, 6.6)
    head.box(pa, -2.6, -4.2, -3.9, 5.2, 3.4, 1.2)
    head.box(st, -3.7, -6.6, -4.0, 7.4, 1.6, 7.6)
    head.box("socket", -2.7, -5.2, -3.7, 5.4, 1.2, 0.6)
    for s in (1, -1):
        A.eye(head, s, (1.4, -4.6, -3.8), 1.5, 0.6, ("socket", co), yaw=0.05, tilt=0.1, brow=st, deep=0.4)
        head.box(st, s * 3.4 - 0.5, -5.4, -2.6, 1.0, 5.0, 4.4)
        head.box(dk, s * 1.1 - 0.2, -3.0, -4.05, 0.4, 1.8, 0.4)
    head.box(br, -0.9, -8.6, -4.3, 1.8, 3.4, 1.0)
    if rank == 0:
        head.box(st, -1.0, -8.8, -3.2, 2.0, 1.6, 6.4)
    else:
        for i in range(7):                                                    # a comb of stone blades
            kid(head, (0, -7.4, -3.4 + i * 1.3), (-0.35 + i * 0.12, 0, 0)).box(br if i % 2 else sa, -0.6, -4.2 - math.sin(i * 0.52) * 1.6, -0.6, 1.2, 4.8, 1.3)
    if rank == 2:
        for s in (1, -1):
            A.horn(head, s, pa, (3.2, -6.4, -1.0), (0.1, 0, 1.2), [(3.0, 1.8, 0, 0), (3.0, 1.5, 0, -0.6), (2.8, 1.0, 0, -0.5)], br, bands=br)
    # limbs in blocks with joints of brass
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        k = 1 + 0.1 * rank
        a.box(st, -3.0 * k, -3.0, -3.2 * k, 6.0 * k, 4.4, 6.4 * k, s < 0)
        a.box(pa, -2.4 * k, -3.8, -2.6 * k, 4.8 * k, 1.2, 5.2 * k, s < 0)
        a.box(st, -2.3, 1.8, -2.4, 4.6, 3.6, 4.8, s < 0)
        if rank:
            kid(a, (s * 2.6, -2.8, 0), (0, 0, s * 0.5)).box(br, -1.6, -0.8, -3.0, 4.4, 1.2, 6.0, s < 0)
            for i in range(3 if rank == 2 else 1):
                A.shard(a, br, (s * (1.4 + i * 1.1), -3.6 + i * 0.7, -1.4 + 1.4 * i), (0, 0, s * (0.4 + 0.25 * i)), 1.3, 3.4)
        drum(f, br, 1.7, -0.6, 1.3)
        f.box(st, -2.3, 0.8, -2.5, 4.6, 4.0, 5.0, s < 0)
        f.box(co, s * 2.2 - 0.3, 1.6, -0.4, 0.6, 2.4, 0.8)
        A.fist(w, s, 4.4, st, dk, y=-0.4, h=3.6)
        lg, sh, ft = leg_of(root, side), e[f"shin_{side}"], e[f"leg_{side}"]
        lg.box(st, -2.6, 0.6, -2.9, 5.2, 4.6, 5.8, s < 0)
        drum(sh, br, 2.0, -0.7, 1.4)
        sh.box(st, -2.4, 0.8, -3.0, 4.8, 4.2, 5.4, s < 0)
        sh.box(pa, -1.2, -1.2, -3.6, 2.4, 3.4, 1.0, s < 0)
        ft.box(st, -2.8, -2.2, -4.6, 5.6, 2.2, 8.0, s < 0)
        ft.box(dk, -2.2, -3.0, -3.0, 4.4, 1.2, 5.6, s < 0)
    # weapons: line wardens a halberd, captains a long glaive and tower shield, the marshal a maul
    ra, la = e["arm_r"], e["arm_l"]
    h = ra.add(Part("hand_r", (0, 1.4, -0.4), (1.45, 0, 0)))
    if rank < 2:
        h.box(dk, -0.6, -20, -0.6, 1.2, 32, 1.2)
        for y in (-18, -8, 2, 9):
            h.box(br, -0.85, y, -0.85, 1.7, 1.0, 1.7)
        if rank == 0:
            h.box(pa, -0.35, -25.0, -5.6, 0.7, 7.0, 5.4)
            h.box(st, -0.22, -26.0, -7.0, 0.44, 9.0, 1.6)
            h.box(pa, -0.4, -30.0, -0.8, 0.8, 10.4, 1.6)
            h.box(pa, -0.3, -23.4, 0.6, 0.6, 2.2, 3.0)
        else:
            for i in range(5):
                kid(h, (0, -19 - i * 2.6, -0.4 - i * i * 0.10), (0.05 * i, 0, 0)).box(pa, -0.35, -3.0, -2.6 + 0.3 * i, 0.7, 3.4, 4.0 - 0.6 * i)
            h.box(co, -0.45, -28, -0.6, 0.9, 7.0, 0.5)
            A.drape(h, sa, 1.6, 6.0, 2, (0, -17.0, 0.9), rx=0.2, t=0.4, hem=br)
    else:
        h.box(dk, -0.8, -20, -0.8, 1.6, 32, 1.6)
        for y in (-14, -4, 6, 11):
            h.box(br, -1.1, y, -1.1, 2.2, 1.2, 2.2)
        h.box(st, -3.4, -27, -6.4, 6.8, 7.4, 12.8)
        h.box(pa, -2.8, -26.4, -7.6, 5.6, 6.2, 15.2)
        h.box(br, -3.8, -24.6, -2.0, 7.6, 2.4, 4.0)
        h.box(co, -3.6, -25.4, -4.6, 7.2, 1.0, 1.4)
        h.box(co, -3.6, -22.4, 3.0, 7.2, 1.0, 1.4)
    if rank == 1:
        sh = la.add(Part("shield", (2.6, 1.4, -1.0), (0, 0, 0)))
        sh.box(st, -0.4, -9.5, -5.0, 1.6, 19.0, 10.0)
        sh.box(pa, 0.8, -8.0, -3.6, 1.0, 16.0, 7.2)
        sh.box(br, 1.2, -9.0, -0.6, 1.2, 18.0, 1.2)
        sh.box(br, 1.2, -1.0, -4.4, 1.2, 2.0, 8.8)
        sh.box(co, 1.8, -1.2, -1.2, 1.0, 2.4, 2.4)
    if rank == 2:                                                             # two banners on the back and a stone cloak
        for n, s in LR:
            b = body.add(Part(f"mantle_{n}", (s * 4.6, -th - 0.4, 4.4), (0.12, 0, s * 0.18)))
            b.box(dk, -0.5, -17, -0.5, 1.0, 20, 1.0)
            b.box(br, -0.7 if s > 0 else -5.3, -17.4, -0.4, 6.0, 0.9, 0.8)
            fl = b.add(Part(f"flag_{n}", (s * 2.6, -16.6, 0)))
            A.drape(fl, sa, 5.0, 13.0, 4, (0, 0, 0), rx=0.05, t=0.35, hem=br, rag=0.25, seed=5 + s)
            fl.box(co, -0.8, 4.0, -0.45, 1.6, 1.6, 0.3)
        cl = body.add(Part("cloak", (0, -th + 0.8, 4.6), (0.08, 0, 0)))
        A.drape(cl, sa, tw * 1.1, 19, 6, (0, 0, 0), t=0.6, hem=br, rag=0.18, seed=8, flare=0.18, alt=W.dk(sa))
    return root


def legion_warden():
    return warden(0)


def legion_captain():
    return warden(1)


def legion_marshal():
    return warden(2)


# ---------------------------------------------------------------- the Index

COVERS = ("ix_red", "ix_blue", "ix_green", "ix_brown")


def book(p, mat, at, rot, w=3.4, h=4.6, t=1.3, name=None, clasp=True):
    q = p.add(Part(name, at, rot)) if name else kid(p, at, rot)
    q.box("ix_page", -w * 0.44, -h * 0.45, -t * 0.36, w * 0.9, h * 0.9, t * 0.72)
    q.box(mat, -w / 2, -h / 2, -t / 2, w, h, t * 0.2)
    q.box(mat, -w / 2, -h / 2, t * 0.3, w, h, t * 0.2)
    q.box(mat, -w / 2 - 0.12, -h / 2, -t / 2, 0.4, h, t)
    if clasp:
        q.box("ix_brass", w * 0.28, -h * 0.12, -t * 0.62, w * 0.26, h * 0.2, t * 1.24)
        q.box("ix_brass", -w * 0.52, -h * 0.36, -t * 0.58, w * 0.14, h * 0.1, t * 1.16)
    return q


def index():
    """The catalogue of a library nobody returned. Books hold hands to make a body; the head is one great open volume and
    what looks out of it is written, not drawn. Loose books circle it."""
    r = random.Random(17)
    pg, br, hx, ink = "ix_page", "ix_brass", "ix_hex", "ix_ink"
    root = Part("root")
    body = root.add(Part("body", (0, 4, 0)))
    # spine of stacked volumes from the chest to a tail of loose pages
    for i in range(9):
        w = 8.0 - abs(i - 2.5) * 0.9
        q = kid(body, (r.uniform(-0.6, 0.6), -13 + i * 2.5, r.uniform(-0.5, 0.5)), (0, r.uniform(-0.6, 0.6), r.uniform(-0.09, 0.09)))
        m = COVERS[i % 4]
        q.box(pg, -w * 0.46, -0.8, -w * 0.36, w * 0.92, 1.7, w * 0.74)
        q.box(m, -w / 2, -1.2, -w * 0.4, w, 0.5, w * 0.8)
        q.box(m, -w / 2, 0.8, -w * 0.4, w, 0.5, w * 0.8)
        q.box(m, -w / 2, -1.2, w * 0.3, w, 2.4, 0.6)
        q.box(br, -w * 0.12, -0.5, -w * 0.44, w * 0.24, 1.2, 0.5)
    for i in range(10):                                                       # ribs: thin volumes standing out of the stack
        s = 1 if i % 2 else -1
        book(body, COVERS[(i + 1) % 4], (s * (4.0 + (i % 3) * 0.7), -12.0 + (i // 2) * 2.7, 0.6 - (i % 3) * 0.9), (0.1, s * 0.5, s * (0.4 + 0.1 * (i % 3))), 2.6, 5.4, 1.1)
    c = body.add(Part("core", (0, -8.6, -3.6)))
    kid(c, (0, 0, 0), (0, 0, 0.785)).box(br, -1.9, -1.9, -0.5, 3.8, 3.8, 0.9)
    kid(c, (0, 0, 0), (0, 0, 0.785)).box(hx, -1.1, -1.1, -0.9, 2.2, 2.2, 0.9)
    for i in range(4):                                                        # tail: pages in a spiral
        t = body.add(Part("tail1", (0, 9.0, 0))) if i == 0 else t.add(Part(f"tail{i + 1}", (0, 3.4, 0.2)))
        for j in range(5 - i):
            a = j * 1.3 + i * 0.8
            kid(t, (math.sin(a) * (2.6 - 0.5 * i), 0.6 + 0.5 * j, math.cos(a) * (2.6 - 0.5 * i)), (0.5, a, 0.35)).box(pg, -1.3, -0.1, -1.7, 2.6, 0.2, 3.4)
    # chains and ribbon that used to hold the shelf shut
    for s in (1, -1):
        W_chain = kid(body, (s * 3.8, -14.4, -2.4), (0.0, 0, s * 0.75))
        for i in range(7):
            kid(W_chain, (0, i * 1.6, 0), (0, (i % 2) * 1.57, 0)).box(br, -0.45, -0.2, -0.16, 0.9, 1.7, 0.32)
        rb = body.add(Part(f"ribbon_{'l' if s > 0 else 'r'}", (s * 2.0, 6.0, -2.2), (0.2, 0, s * -0.25)))
        rb.box("ix_red", -0.6, 0, -0.12, 1.2, 9.0, 0.24)
        kid(rb, (0, 9.0, 0), (0, 0, 0.785)).box("ix_red", -0.6, -0.6, -0.12, 1.2, 1.2, 0.24)
    # head: an open book, face down over a skull of darkness
    neck = body.add(Part("neck", (0, -14.2, 0)))
    for i in range(3):
        kid(neck, (0, -0.8 - i * 1.3, 0), (0, 0.4 * i, 0)).box(COVERS[i], -1.6, -0.6, -1.4, 3.2, 1.1, 2.8)
    head = neck.add(Part("head", (0, -4.0, -0.6), (0.05, 0, 0)))
    head.box(ink, -2.6, -4.8, -2.6, 5.2, 5.0, 4.4)
    for s in (1, -1):
        A.eye(head, s, (1.3, -2.9, -2.8), 1.5, 0.7, ("socket", hx), yaw=0.1, tilt=0.35, brow=ink, deep=0.4)
        cv = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 0.4, -5.2, -0.4), (0.25, 0, s * 0.42)))
        side_box(cv, "ix_red", s, 0, -0.5, -4.8, 7.6, 0.7, 9.0)
        side_box(cv, pg, s, 0.2, 0.1, -4.3, 6.9, 1.3, 8.0)
        side_box(cv, br, s, 6.4, -0.7, -5.0, 1.4, 1.1, 1.6)
        side_box(cv, br, s, 6.4, -0.7, 2.8, 1.4, 1.1, 1.6)
        for i in range(4):
            side_box(cv, ink, s, 1.0, 1.35, -3.4 + i * 1.8, 5.0 - (i % 2), 0.15, 0.4)
    kid(head, (0, -5.6, 0), (0.25, 0, 0)).box("ix_red", -0.8, -0.8, -5.0, 1.6, 1.2, 9.4)
    jaw = head.add(Part("jaw", (0, -0.2, 0.4)))
    jaw.box(ink, -2.2, 0, -3.0, 4.4, 1.2, 4.0)
    for i in range(6):
        jaw.box(pg, -2.0 + i * 0.7, -0.9, -3.1, 0.5, 1.2, 0.3)
    # arms: strings of books, a hand of quills
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 5.2, -12.4, 0), (0.15, 0, s * -0.35)))
        for i in range(3):
            book(a, COVERS[(i + (s > 0)) % 4], (r.uniform(-0.4, 0.4), 1.4 + i * 3.0, 0), (0.1, s * 1.1 + 0.3 * i, 0.12 * (-1) ** i), 3.4, 3.9, 2.4)
        f = a.add(Part(f"fore_{side}", (0, 9.6, 0), (-0.5, 0, 0)))
        for i in range(3):
            book(f, COVERS[(i + 2) % 4], (r.uniform(-0.3, 0.3), 1.2 + i * 2.8, 0), (0, s * 0.8 - 0.3 * i, 0.14 * (-1) ** i), 3.0, 3.6, 2.0)
        for i in range(4):
            q = kid(f, ((i - 1.5) * 0.9, 9.0, -0.3), (-0.25, 0, (1.5 - i) * 0.16))
            q.box(pg, -0.3, 0, -0.3, 0.6, 3.2, 0.6)
            q.box(br, -0.22, 3.0, -0.22, 0.44, 1.8, 0.44)
            q.box(hx, -0.14, 4.6, -0.14, 0.28, 0.7, 0.28)
    # the swarm
    for i in range(12):
        a = i * 2 * math.pi / 12
        d = 12.0 + (i % 3) * 2.2
        o = root.add(Part(f"orb{i + 1}", (math.sin(a) * d, -10 + (i * 5 % 7) * 3.2, math.cos(a) * d), (0, a, 0)))
        m = COVERS[i % 4]
        if i % 3 == 0:                                                        # open, flying like a bird
            for s in (1, -1):
                q = kid(o, (0, 0, 0), (0, 0, s * -0.45))
                side_box(q, m, s, 0, 0.2, -1.9, 3.2, 0.35, 3.8)
                side_box(q, pg, s, 0.1, -0.5, -1.7, 2.8, 0.8, 3.4)
        else:
            book(o, m, (0, 0, 0), (0.3 * (i % 2), 0, 0.4), 3.2, 4.2, 1.3)
    return root


# ---------------------------------------------------------------- the general of the Ascending Stair

def stair_general():
    """Ysmarane, who holds the last ring for a Crown. Black lacquer laced with red cord, a white mask, eight ribbons of
    silk that never touch the floor and a long horse-cutter with a bite of void in it."""
    lq, cd, sk, jd, fc, vo, sl = "gs_lacq", "gs_cord", "gs_silk", "gs_jade", "gs_face", "gs_void", "gs_steel"
    root, body, head, e = W.person(15, 13, 7.4, 4.2, 13, 2.2, lq, sk, lean=0.02)
    for i in range(5):                                                        # laced plates of the breast
        body.box(lq, -4.1 + 0.12 * i, -13.2 + i * 1.75, -2.5, 8.2 - 0.24 * i, 1.4, 5.0)
        body.box(cd, -3.9 + 0.12 * i, -12.0 + i * 1.75, -2.6, 7.8 - 0.24 * i, 0.5, 5.2)
    A.belt(body, cd, jd, 7.4, 4.8, -4.6, 1.4)
    c = body.add(Part("core", (0, -9.8, -2.8)))
    ring(c, jd, 1.5, 8, (1.2, 0.6, 0.6))
    c.box(vo, -0.7, -0.7, -0.3, 1.4, 1.4, 0.6)
    for ang, n in ((0, "f"), (math.pi, "b"), (math.pi / 2, "l"), (-math.pi / 2, "r")):
        q = body.add(Part(f"tasset_{n}", (0, -3.6, 0), (0, ang if n in "fb" else -ang, 0)))
        z = -2.7 if n in "fb" else -3.9
        for i in range(4):
            q2 = kid(q, (0, i * 1.9, z - 0.3 * i), (-0.12, 0, 0))
            q2.box(lq, -2.6, 0, -0.35, 5.2, 1.7, 0.7)
            q2.box(cd, -2.4, 1.5, -0.4, 4.8, 0.45, 0.6)
    for n, s in LR:
        q = body.add(Part(f"skirt_{n}", (s * 2.0, -3.0, 0.4), (0, 0, s * -0.05)))
        A.drape(q, sk, 4.4, 14.5, 3, (0, 0, 2.6), rx=0.10, t=0.45, hem=jd, seed=6 + s, flare=0.15)
        A.drape(q, sk, 3.4, 13.0, 3, (s * 1.8, 0, 0), rx=0, t=0.45, hem=jd, seed=12 + s, face=-s * math.pi / 2)
        for i in range(4):                                                    # ribbons of silk, in chains so that they swing
            p, pv = body, (s * (1.2 + i * 0.9), -12.2 + i * 1.2, 2.6)
            for j in range(3):
                t = p.add(Part(f"ribbon_{n}{i}{j}", pv, ((0.9 - 0.12 * i) if j == 0 else -0.28, 0, s * (-0.35 - 0.12 * i) if j == 0 else 0)))
                t.box(sk if j < 2 else vo, -0.6, 0, -0.12, 1.2, 5.4 if j < 2 else 2.0, 0.24)
                p, pv = t, (0, 5.2, 0)
    # head: a white mask, a helm with a crescent, long black horsehair
    head.box(lq, -1.2, -1.4, -1.2, 2.4, 2.0, 2.4)
    head.box(fc, -2.2, -6.2, -2.6, 4.4, 4.8, 3.8)
    head.box(fc, -1.4, -1.8, -2.4, 2.8, 0.9, 2.6)
    kid(head, (0, -4.2, -2.6), (-0.15, 0, 0)).box(fc, -0.35, 0, -0.5, 0.7, 1.6, 0.8)
    head.box(cd, -0.6, -2.4, -2.75, 1.2, 0.35, 0.3)
    for s in (1, -1):
        A.eye(head, s, (1.05, -4.3, -2.65), 1.2, 0.45, ("socket", vo), yaw=0.1, tilt=0.3, brow=lq, deep=0.4)
        kid(head, (s * 1.3, -3.0, -2.65), (0, 0, s * 0.2)).box(cd, -0.25, 0, -0.1, 0.5, 1.4, 0.2)
        for i in range(3):
            kid(head, (s * (2.6 + 0.4 * i), -5.0 + i * 1.2, 0.2), (0, 0, s * -0.35)).box(lq if i % 2 == 0 else cd, -0.4, 0, -2.2, 0.8, 1.4, 4.4)
        A.horn(head, s, "au_edge", (0.8, -7.4, -2.6), (0.1, 0, 0.9), [(2.2, 0.9, 0, -0.3), (2.4, 0.75, 0, -0.45), (2.2, 0.5, 0, -0.4)])
    head.box(lq, -2.8, -7.4, -2.7, 5.6, 2.0, 5.4)
    head.box(lq, -2.2, -8.4, -2.0, 4.4, 1.2, 4.2)
    head.box(jd, -0.7, -7.6, -3.1, 1.4, 1.4, 0.6)
    m = head.add(Part("mane", (0, -8.2, 1.2), (-0.35, 0, 0)))
    for i in range(6):
        lock(m, lq if i % 2 else cd, ((i - 2.5) * 0.5, 0, 0.4), (0.75 + 0.04 * i, 0, (i - 2.5) * -0.05), 1.0, 11.0 + (i * 3 % 4), 0.8)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        for i in range(4):
            q = kid(a, (s * (0.5 + i * 0.35), -1.4 + i * 1.3, 0), (0, 0, s * -0.22))
            q.box(lq, -1.6, 0, -2.2, 3.2, 1.2, 4.4, s < 0)
            q.box(cd, -1.5, 1.0, -2.3, 3.0, 0.4, 4.6, s < 0)
        for i in range(3):
            f.box(lq if i % 2 == 0 else jd, -1.35, 0.6 + i * 1.5, -1.4, 2.7, 1.3, 2.8, s < 0)
        A.fist(w, s, 2.5, lq, cd, y=-0.4, h=2.4)
        sh = e[f"shin_{side}"]
        sh.box(lq, -1.6, 0, -1.9, 3.2, 5.4, 3.4, s < 0)
        sh.box(cd, -1.7, 1.4, -2.0, 3.4, 0.6, 3.6, s < 0)
        A.boot(e[f"leg_{side}"], s, 2.8, 4.4, lq, cd, h=2.6)
    h = e["arm_r"].add(Part("hand_r", (0, 1.0, -0.3), (1.4, 0, 0)))
    h.box(cd, -0.5, -14, -0.5, 1.0, 28, 1.0)
    for y in (-12, -5, 3, 12):
        h.box(jd, -0.7, y, -0.7, 1.4, 0.9, 1.4)
    h.box("au_edge", -0.6, -15.4, -1.8, 1.2, 1.6, 3.6)
    for i in range(7):
        q = kid(h, (0, -15 - i * 2.5, -0.1 + i * i * 0.075), (-0.055 * i, 0, 0))
        q.box(sl, -0.28, -2.9, -1.5 + 0.1 * i, 0.56, 3.1, 2.6 - 0.22 * i)
        q.box(vo, -0.18, -2.9, -1.85 + 0.1 * i, 0.36, 3.1, 0.45)
    return root


MOBS = [
    ("moss_shell_sleeper", moss_shell_sleeper, (256, 256), False, 5.2, 0),
    ("lanternwhale", lanternwhale, (256, 256), False, 4.0, 4),
    ("lanternwhale_calf", lanternwhale_calf, (256, 128), False, 6.5, 4),
    ("hoarfang", hoarfang, (256, 256), False, 5.6, 0),
    ("aurieth", aurieth, (256, 256), False, 5.0, -2),
    ("legion_warden", legion_warden, (256, 128), False, 8, 4),
    ("legion_captain", legion_captain, (256, 128), False, 8, 4),
    ("legion_marshal", legion_marshal, (256, 256), False, 7, 0),
    ("index", index, (256, 128), False, 7, -2),
    ("stair_general", stair_general, (256, 128), False, 8, 2),
]
