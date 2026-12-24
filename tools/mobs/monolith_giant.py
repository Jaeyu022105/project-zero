"""Quarry-Gaze, the Monolith Giant: 3D model and textures (DESIGN-DOCUMENT §25a).

Run from repo root: python tools/mobs/monolith_giant.py

Original quarry colossus (not a scaled human cyclops): hunched banded pillar-stone body, moss shelves,
hollow stone brow framing a cracked amethyst-and-amber mana geode lantern eye, asymmetric slate ridge
shoulder, and a chained standing-stone menhir dragged in the right hand.
Texture polished by Claude 2026-12-12 (kin.paint).
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
from anatomy import kid, lock, rock  # noqa: E402
from mobmodel import Part, pack, java_layer  # noqa: E402

TEX_W, TEX_H = 512, 256
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/MonolithGiantModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/monolith_giant.png"
GLOW = ROOT / "src/main/resources/assets/projectzero/textures/entity/monolith_giant_glow.png"


def build() -> Part:
    ST, SL, CA, MO, IR, RIM, EYE = "stone", "slate", "calcite", "moss", "iron", "geode_rim", "geode_eye"
    MS = (MO, "moss_dark")
    root = Part("root")

    # Ground y = 24. Base model ~52 px tall (~3.25 blocks), scaled x2.77 in renderer -> ~9.0 blocks.
    hips = root.add(Part("hips", (0.0, 5.0, 1.0), (0.0, 0.0, 0.0)))
    rock(hips, ST, -7.0, -4.5, -5.0, 14.0, 8.0, 10.0, lay=SL, seed=1)
    A.rubble(hips, (ST, SL, CA), (-7.0, -4.0, -5.0, 14.0, 7.0, 10.0), 16, 2, (1.6, 3.2), 1.0)
    for i in range(16):                                                       # a belt of forged quarry links
        a = i * math.pi / 8
        q = kid(hips, (math.sin(a) * 7.4, -0.6, math.cos(a) * 5.5), (0, a, 0))
        q.box(IR, -1.3, -1.0 if i % 2 else -0.5, -0.4, 2.6, 2.0 if i % 2 else 1.0, 0.9 if i % 2 else 1.3)
    q = kid(hips, (0, -0.6, -5.9), (0.05, 0, 0.785))                           # its clasp: a split wedge
    q.box(IR, -1.9, -1.9, -0.5, 3.8, 3.8, 1.0)
    q.box(CA, -1.0, -1.0, -0.8, 2.0, 2.0, 0.6)
    for i, (x, l) in enumerate(((-3.2, 5.0), (0.0, 6.5), (3.2, 4.6))):          # an apron of hung slabs
        q = kid(hips, (x, 1.6, -5.2), (0.08, 0, -x * 0.02))
        q.box(SL, -1.5, 0, -0.5, 3.0, l * 0.65, 0.9)
        q.box(CA if i == 1 else SL, -1.1, l * 0.6, -0.35, 2.2, l * 0.4, 0.7)
        q.box(IR, -0.4, -0.5, -0.7, 0.8, 1.2, 1.2)
    A.moss_fall(hips, MS, -6.4, 6.4, -4.2, 5.0, 9, 5.0, 3, rx=-0.08)

    for nm, s in (("moss_strap_l", 1), ("moss_strap_r", -1)):
        st = hips.add(Part(nm, (s * 5.5, 2.5, -3.0), (0.12, 0.0, s * -0.08)))
        for i in range(4):
            lock(st, MS[i % 2], (-1.5 + i, -0.4, -0.6 + 0.4 * (i % 2)), (0.03 * i, 0, 0.05 * (i - 1.5)), 1.3, 5.4 + 2.0 * (i * 3 % 4) / 2, 0.7)
        st.box(IR, -1.9, -0.6, -1.0, 3.8, 0.8, 1.6)

    for side, s in (("left", 1), ("right", -1)):
        thigh = hips.add(Part(f"{side}_thigh", (s * 4.8, 2.5, 0.0), (-0.25, 0.0, s * -0.06)))
        rock(thigh, ST, -3.2, -1.0, -3.4, 6.4, 9.5, 6.8, lay=SL, seed=4 + s)
        A.rubble(thigh, (ST, SL), (-3.2, -0.5, -3.4, 6.4, 6.0, 6.8), 10, 6 + s, (1.4, 2.6), 0.9, ("n", "s", "w", "e"))
        knee = kid(thigh, (0, 6.4, -3.2), (-0.12, 0, 0))                          # a broken kneecap in three plates
        rock(knee, SL, -2.6, -2.2, -1.6, 5.2, 4.4, 2.2)
        knee.box(CA, -1.4, -1.2, -2.0, 2.8, 2.4, 0.8)
        kid(knee, (0, -2.0, -0.6), (0.4, 0, 0)).box(SL, -2.0, -1.4, -0.7, 4.0, 1.8, 1.4)
        shin = thigh.add(Part(f"{side}_shin", (0.0, 8.0, 0.5), (0.45, 0.0, 0.0)))
        rock(shin, ST, -2.8, 0.0, -3.0, 5.6, 9.5, 6.0, lay=SL, seed=9 + s)
        for i in range(3):                                                        # shin plates lapping down
            q = kid(shin, (0, 1.6 + i * 2.5, -3.1), (-0.14, 0, 0.05 * (-1) ** i))
            q.box(CA if i == 1 else SL, -2.4 + i * 0.2, -0.6, -0.6, 4.8 - i * 0.4, 3.0, 1.1)
        A.rubble(shin, (ST, SL), (-2.8, 1.0, -3.0, 5.6, 7.0, 6.0), 9, 12 + s, (1.2, 2.4), 0.8, ("s", "w", "e"))
        foot = shin.add(Part(f"{side}_foot", (0.0, 8.5, 0.0), (-0.2, 0.0, 0.0)))
        rock(foot, SL, -3.3, -0.2, -3.6, 6.6, 3.0, 6.8)
        for i in range(4):                                                        # squared stone toes with pale nails
            q = kid(foot, (-2.4 + i * 1.6, 0.6, -3.2), (0.06, (i - 1.5) * -0.1, 0))
            rock(q, SL if i % 2 else ST, -0.8, -0.3 - 0.2 * (i % 2), -2.4, 1.55, 2.4 + 0.2 * (i % 2), 2.8, 0.12)
            q.box(CA, -0.5, -0.4, -2.7, 1.0, 1.0, 0.8)
        rock(foot, ST, -2.2, 0.2, 2.6, 4.4, 2.6, 1.8)
        for i in range(5):
            q = kid(foot, (-2.8 + i * 1.4, -0.3, -1.6 + (i % 3) * 1.6), (0.1 * i, i, 0))
            q.box(MS[i % 2], -1.0, -0.5, -0.9, 2.0, 0.8, 1.8)
        A.moss_fall(foot, MS, -3.0, 3.0, 0.0, -3.7, 5, 1.6, 14 + s)

    # Hunched quarry torso & broad barrel chest
    torso = hips.add(Part("torso", (0.0, -4.0, 0.0), (0.28, 0.0, 0.0)))
    rock(torso, ST, -7.5, -9.5, -5.5, 15.0, 10.0, 11.0, lay=SL, seed=20)
    for r in range(3):                                                          # belly courses, calcite between the joints
        for c in range(3):
            w = 3.9 - 0.2 * r
            q = kid(torso, ((c - 1) * (w + 0.1) + (0.5 if r % 2 else -0.3), -6.9 + r * 2.7, -5.7), (0.05 * (c - 1), 0, 0.03 * (r - 1)))
            q.box(CA if (r + c) % 2 else "calcite_dark", -w / 2, -1.15, -0.7, w, 2.3, 1.2)
    A.rubble(torso, (ST, SL), (-7.5, -9.0, -5.5, 15.0, 9.0, 11.0), 12, 22, (1.8, 3.4), 1.0, ("w", "e", "s"))
    chest = torso.add(Part("chest", (0.0, -9.0, -0.5), (0.08, 0.0, 0.0)))
    rock(chest, ST, -10.5, -12.0, -6.8, 21.0, 12.5, 13.6, 0.12, lay=SL, seed=30)
    A.rubble(chest, (ST, SL, ST, CA), (-10.5, -11.5, -6.8, 21.0, 11.5, 13.6), 26, 31, (2.2, 4.2), 1.2, ("w", "e", "s", "n"))
    for s in (1, -1):                                                           # two great pectoral slabs, split and set at an angle
        q = kid(chest, (s * 4.6, -7.6, -6.9), (0.10, s * -0.14, s * 0.07))
        rock(q, SL if s > 0 else ST, -4.2, -3.2, -1.2, 8.4, 6.0, 2.2)
        q.box(CA, -3.2, -2.4 if s > 0 else 1.2, -1.5, 6.4, 0.6, 0.8)
        for i in range(3):                                                      # ribs of slate under them
            kid(chest, (s * 3.0, -3.4 + i * 1.5, -7.0), (0, s * -0.12, s * 0.16)).box(SL, -2.8 + 0.3 * i, -0.5, -0.6, 5.6 - 0.6 * i, 1.0, 1.2)
    for i in range(6):                                                          # the hunched back: standing slabs of slate
        x = -7.0 + i * 2.8
        q = kid(chest, (x, -11.4, 1.6 + (i % 2) * 1.4), (-0.18 - 0.06 * (i % 3), 0.1 * (-1) ** i, x * 0.035))
        h = (4.0, 5.6, 6.6, 6.2, 5.2, 3.8)[i]
        rock(q, SL if i % 2 else ST, -1.8, -h, -3.2, 3.6, h + 1.0, 6.4, 0.12)
        q.box(MO, -1.6, -h - 0.5, -2.6, 3.2, 0.9, 4.6)
        q.box("moss_dark", -1.0, -h - 0.9, -1.2, 2.0, 0.7, 2.8)
        for k in range(2):
            lock(q, MS[k], (-0.8 + 1.6 * k, -h, -3.1), (-0.05, 0, 0), 1.3, 2.6 + k, 0.6)
            lock(q, MS[1 - k], (-0.8 + 1.6 * k, -h + 0.2, 3.2), (0.1, 0, 0), 1.4, 3.6 + i % 3, 0.6)
    for i in range(9):                                                          # a quarry chain slung across the chest
        f = i / 8
        q = kid(chest, (-9.6 + 19.2 * f, -10.4 + 7.4 * f + math.sin(f * math.pi) * 1.0, -8.5), (0.0, 0, 0.37 + 0.5 * math.cos(f * math.pi) * 0.3))
        if i % 2:
            q.box(IR, -1.4, -0.35, -0.8, 2.8, 0.7, 1.6)
        else:
            for y in (-0.95, 0.35):
                q.box(IR, -1.5, y, -0.35, 3.0, 0.6, 0.7)
            for x in (-1.5, 0.9):
                q.box(IR, x, -0.9, -0.35, 0.6, 1.8, 0.7)
    # Asymmetric slate crag ridge on the right shoulder, moss shelf on the left
    r_crag = chest.add(Part("right_shoulder_crag", (-9.5, -13.0, -0.5), (-0.1, 0.0, -0.35)))
    rock(r_crag, SL, -3.8, -4.5, -4.2, 7.6, 5.5, 8.4)
    for i, (x, z, h, rx, rz) in enumerate(((0, 0, 7.5, 0, 0), (-2.2, 1.8, 5.4, -0.2, -0.3), (2.0, -1.6, 5.0, 0.2, 0.25), (-1.4, -2.6, 4.2, 0.35, -0.2), (1.8, 2.4, 4.4, -0.3, 0.3))):
        A.shard(r_crag, SL if i % 2 else ST, (x, -3.8, z), (rx, 0.4 * i, rz), 3.2 - 0.25 * i, h, CA)
    A.rubble(r_crag, (SL, CA, ST), (-3.8, -4.0, -4.2, 7.6, 4.5, 8.4), 10, 41, (1.2, 2.4), 0.9)
    l_shelf = chest.add(Part("left_shoulder_shelf", (9.5, -12.2, -0.5), (0.08, 0.0, 0.25)))
    for i in range(3):                                                           # three ledges, moss on each, a sapling on top
        rock(l_shelf, ST if i % 2 == 0 else SL, -3.8 + i * 0.7, -1.2 - i * 1.8, -4.4 + i * 0.7, 7.4 - i * 1.3, 2.0, 8.8 - i * 1.4, 0.1)
        l_shelf.box(MS[i % 2], -3.6 + i * 0.7, -1.6 - i * 1.8, -4.2 + i * 0.7, 7.0 - i * 1.3, 0.6, 8.4 - i * 1.4)
    A.moss_fall(l_shelf, MS, -3.4, 3.4, -1.2, -4.4, 6, 3.4, 43)
    A.moss_fall(l_shelf, MS, -4.0, 4.0, -1.2, 3.6, 7, 3.6, 44, axis="z")
    tree = kid(l_shelf, (0.4, -5.4, 0.8), (-0.12, 0, 0.14))
    tree.box("wood", -0.4, -3.4, -0.4, 0.8, 3.8, 0.8)
    kid(tree, (0, -2.0, 0), (0, 0.5, 0.9)).box("wood", -0.25, -2.0, -0.25, 0.5, 2.0, 0.5)
    for x, y, z, r in ((0, -4.4, 0, 1.6), (1.5, -3.6, 0.8, 1.1), (-1.0, -3.6, -0.8, 1.1)):
        A.blob(tree, MO, x, y, z, r, 0.8)

    # Hollow brow-frame head housing a cracked amethyst-and-amber mana geode lantern eye
    head = chest.add(Part("head", (0.0, -11.5, -5.8), (-0.32, 0.0, 0.0)))
    rock(head, ST, -5.2, -8.8, -4.4, 10.4, 9.0, 8.8, 0.12, lay=SL, seed=50)
    A.rubble(head, (ST, SL), (-5.2, -8.0, -4.4, 10.4, 7.0, 8.8), 12, 51, (1.4, 2.8), 0.9, ("w", "e", "s"))
    head.box("hollow", -3.4, -7.2, -5.0, 6.8, 5.0, 1.2)                            # the socket
    for i in range(12):                                                          # amethyst teeth ringing it
        a = i * math.pi / 6
        x, y = math.sin(a) * 3.3, -4.7 - math.cos(a) * 2.5
        A.shard(head, RIM, (x, y, -4.7), (1.25, 0, 0), 1.3 if i % 2 else 1.7, 2.0 + 0.6 * (i % 3), "geode_tip")
    for w, h, z in ((2.1, 1.1, -5.5), (1.1, 2.0, -5.5), (1.7, 1.6, -5.9), (1.0, 0.9, -6.2)):
        head.box(EYE, -w, -4.7 - h, z, 2 * w, 2 * h, 1.0)
    head.box("hollow", -0.35, -6.2, -6.35, 0.7, 3.0, 0.4)                           # its slit
    for s in (1, -1):                                                            # brow of two heavy slabs meeting over the eye
        q = kid(head, (s * 2.9, -7.9, -5.4), (0.10, s * -0.12, s * -0.20))
        rock(q, SL, -3.2, -1.4, -2.0, 6.4, 2.6, 4.0)
        q.box(ST, -2.4, -2.2, -1.2, 4.8, 1.2, 3.2)
        q = kid(head, (s * 4.4, -3.4, -4.6), (0.05, s * -0.35, s * 0.12))              # cheek blocks
        rock(q, ST, -1.4, -2.2, -1.2, 2.8, 4.4, 2.2)
        q = kid(head, (s * 5.3, -4.4, 0.2), (0, s * 0.2, s * 0.12))                    # worn ears like chisel stumps
        rock(q, SL, -0.8, -2.0, -1.4, 1.6, 3.8, 2.8)
        for i in range(3):
            lock(head, MS[i % 2], (s * (4.8 + 0.2 * i), -8.4, -2.4 + 2.2 * i), (0, 0, s * -0.12), 1.8, 4.0 - i * 0.5 + (i % 2), 1.0)
    A.rubble(head, (MO, "moss_dark"), (-5.2, -9.0, -4.8, 10.4, 1.0, 8.8), 14, 52, (2.0, 3.8), 1.6, ("u",))
    kid(head, (0, -2.4, -5.0), (-0.2, 0, 0)).box(SL, -1.1, 0, -1.2, 2.2, 1.6, 1.6)       # blunt nose ridge
    for i in range(6):                                                           # upper teeth: chipped calcite blocks
        q = kid(head, (-3.0 + i * 1.2, -0.7, -4.6), (0, 0, 0.06 * (-1) ** i))
        q.box(CA, -0.5, 0, -0.5, 1.0, 1.3 + 0.5 * (i in (0, 5)), 1.0)
    jaw = head.add(Part("jaw", (0.0, -1.2, -3.6), (0.08, 0.0, 0.0)))
    rock(jaw, SL, -4.4, 0.6, -3.0, 8.8, 2.6, 6.0)
    kid(jaw, (0, 1.6, -3.0), (-0.12, 0, 0)).box(ST, -2.0, -0.8, -0.8, 4.0, 2.4, 1.4)
    jaw.box("hollow", -3.6, 0.3, -2.4, 7.2, 0.5, 4.0)
    for i in range(6):
        h = (2.0, 0.9, 1.1, 0.8, 1.2, 1.6)[i]
        kid(jaw, (-3.1 + i * 1.24, 0.8, -2.5), (0, 0, 0.05 * (-1) ** i)).box(CA, -0.5, -h, -0.5, 1.0, h, 1.0)
    for i in range(7):                                                           # a beard of moss
        lock(jaw, MS[i % 2], (-3.3 + i * 1.1, 2.8, -1.8 + 0.3 * abs(i - 3)), (0.18, 0, (3 - i) * -0.03), 1.3, 3.2 + 2.2 * (1 - abs(i - 3) / 3) + (i % 2), 0.8)

    # Colossal quarry arms: right arm drags a chained hexagonal standing-stone menhir
    for side, s in (("left", 1), ("right", -1)):
        arm = chest.add(Part(f"{side}_arm", (s * 11.2, -9.8, -0.8), (-0.28, 0.0, s * -0.14)))
        rock(arm, ST, -3.2, -2.0, -3.4, 6.4, 13.5, 6.8, lay=SL, seed=60 + s)
        for i in range(3):                                                        # lapped shoulder slabs
            q = kid(arm, (s * (0.4 + 0.3 * i), -1.6 + i * 2.4, 0), (0, 0, s * -0.14))
            rock(q, SL if i % 2 == 0 else ST, -3.7, -1.3, -3.9 + 0.2 * i, 7.4, 2.8, 7.8 - 0.4 * i, 0.12)
        A.rubble(arm, (ST, SL, CA), (-3.2, 5.0, -3.4, 6.4, 5.0, 6.8), 8, 62 + s, (1.4, 2.6), 0.9, ("n", "s", "w", "e"))
        fore = arm.add(Part(f"{side}_forearm", (0.0, 11.0, 0.0), (-0.35, 0.0, 0.0)))
        A.blob(fore, SL, 0, 0.2, 0.6, 3.4)                                          # elbow boulder
        rock(fore, ST, -3.4, 0.0, -3.4, 6.8, 9.0, 6.8, lay=SL, seed=66 + s)
        rock(fore, ST, -3.8, 3.0, -3.8, 7.6, 5.4, 7.6, 0.16)
        A.rubble(fore, (ST, SL, CA), (-3.8, 2.4, -3.8, 7.6, 5.4, 7.6), 12, 68 + s, (1.6, 2.8), 0.9, ("n", "s", "w", "e"))
        for w, d in ((4.1, 2.9), (2.9, 4.1), (3.6, 3.6)):                            # iron wrist shackle with a broken link
            fore.box(IR, -w, 8.6, -d, 2 * w, 2.2, 2 * d)
        A.rivets(fore, IR, [(x, 9.7, -4.1) for x in (-2.0, 0.0, 2.0)], 1.0)
        for i in range(2):
            q = kid(fore, (s * 4.2, 10.0 + i * 1.8, 0), (0, 0.785 * i, s * -0.15))
            q.box(IR, -0.35, -0.4, -0.9, 0.7, 2.4, 0.5)
            q.box(IR, -0.35, -0.4, 0.4, 0.7, 2.4, 0.5)
            q.box(IR, -0.35, 1.6, -0.9, 0.7, 0.5, 1.8)
        rock(fore, SL, -3.7, 11.0, -3.5, 7.4, 4.0, 7.0)                               # the hand: palm, knuckles, blocky fingers
        for i in range(4):
            q = kid(fore, (-2.6 + i * 1.75, 13.6, -3.0), (-0.35, 0, 0))
            A.stone_finger(q, SL if i % 2 else ST, (0, 0, 0), (0, 0, 0), ((2.3, 1.7), (2.0, 1.5), (1.4, 1.3)), 0.85, CA)
        A.stone_finger(fore, ST, (s * -3.4, 12.4, -1.6), (-0.5, 0, s * 0.45), ((2.2, 1.8), (1.8, 1.5)), 0.5, CA)
        if side == "right":
            menhir = fore.add(Part("menhir", (0.0, 14.2, -1.0), (1.35, 0.0, 0.0)))
            A.drum(menhir, "wood", 1.4, -4.2, 9.0, IR, 6)                               # bound shaft grip
            for i in range(4):
                menhir.box(IR, -1.7, -3.4 + i * 2.0, -1.7, 3.4, 0.5, 3.4)
            for i, (w, y, h) in enumerate(((3.5, -9.0, 5.4), (3.7, -14.6, 6.0), (3.4, -20.0, 5.8), (2.7, -23.4, 3.8), (1.7, -26.2, 3.2))):   # a six-sided standing stone
                for r in range(3):
                    kid(menhir, (0, y, 0), (0, r * 1.047, 0)).box(SL if (i + r) % 3 else ST, -w * 0.56, 0, -w, 2 * w * 0.56, h, 2 * w)
            A.rubble(menhir, (SL, ST, CA), (-3.4, -21.0, -3.4, 6.8, 14.0, 6.8), 14, 71, (1.2, 2.4), 0.8, ("n", "s", "w", "e"))
            for y in (-6.6, -12.4):                                                     # iron bands and a wound chain
                for r in range(3):
                    kid(menhir, (0, y, 0), (0, r * 1.047, 0)).box(IR, -2.35, -0.8, -4.1, 4.7, 1.6, 8.2)
            for i in range(10):
                a = i * 0.75
                q = kid(menhir, (math.sin(a) * 4.0, -7.4 - i * 0.55, math.cos(a) * 4.0), (0, a, 0.25))
                q.box(IR, -1.1, -0.5 if i % 2 else -0.3, -0.35, 2.2, 1.0 if i % 2 else 0.6, 0.7)
            for y, w, h in ((-19.4, 0.9, 3.6), (-18.4, 2.4, 0.8), (-16.6, 1.8, 0.8)):          # the rune cut into it
                menhir.box(EYE, -w / 2, y, -3.95, w, h, 0.5)
            A.moss_fall(menhir, MS, -2.6, 2.6, -21.6, 3.5, 4, 3.4, 73)
    return root


KIN_PAL = {   # Claude polish 2026-12-12: kin.paint (chipped, cracked stone, moss, rusted iron) instead of flat bands
    "stone": ("stone", (112, 112, 108), (142, 140, 134), (74, 74, 72)),
    "slate": ("stone", (72, 76, 86), (98, 102, 112), (44, 46, 54)),
    "calcite": ("marble", (198, 192, 178), (224, 218, 204), (146, 140, 128)),
    "moss": ("moss", (74, 108, 54), (104, 140, 74), (44, 68, 34)),
    "iron": ("metal", (70, 64, 60), (104, 96, 88), (40, 36, 34)),
    "moss_dark": ("moss", (54, 84, 42), (78, 112, 58), (32, 52, 26)),
    "calcite_dark": ("marble", (164, 158, 144), (192, 186, 170), (118, 112, 102)),
    "geode_tip": ("crystal", (184, 140, 230), (228, 200, 255), (122, 80, 176)),
    "hollow": ("stone", (22, 20, 26), (34, 32, 40), (10, 9, 12)),
    "wood": ("leather", (96, 74, 52), (124, 98, 70), (62, 46, 32)),
    "geode_rim": ("crystal", (118, 72, 168), (176, 132, 222), (64, 34, 100)),
    "geode_eye": ("glow", (255, 176, 60), (255, 236, 168), (210, 110, 24)),
}


def write_java(root: Part):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/monolith_giant.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")


def main():
    root = build()
    used = pack(root, TEX_W, TEX_H)
    print(f"monolith_giant uv rows used: {used}/{TEX_H}")
    import kin
    tex, glow = kin.paint(root, KIN_PAL, TEX_W, TEX_H, 2401)
    TEX.parent.mkdir(parents=True, exist_ok=True)
    tex.save(TEX)
    glow.save(GLOW)
    write_java(root)


if __name__ == "__main__":
    main()
