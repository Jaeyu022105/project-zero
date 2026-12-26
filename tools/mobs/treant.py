"""Rootwalker, Old Mossback and the root boulder: models, textures and previews (DESIGN-DOCUMENT §22f, §22d, §23e).

Run from the repo root:  python tools/mobs/treant.py [--preview DIR]

Writes the createBodyLayer() bodies into client/mob/RootwalkerModel.java, OldMossbackModel.java and
RootBoulderModel.java (between the GENERATED markers), and textures/entity/rootwalker.png (+ _eyes),
old_mossback.png (+ _eyes) and root_boulder.png.

Our own tree giants of the Cloud Forest:
  Rootwalker   2.75 blocks. A straight grey-brown trunk that walks on two bundles of roots, splayed root toes,
               long branch arms ending in five twig fingers, a crown of leaf clumps, moss hanging from the
               arms. Its face is only bark: a heavy knot brow over two deep hollows, a long knot nose and a
               split for a mouth. Asleep it stands like a tree with its arms up as branches and the hollows
               dark; awake, a pale sap-green light wells up in them.
  Old Mossback 3.2 blocks and much wider. Ancient and hunched far forward, with short root legs and huge
               arms whose fists are bound round boulders. His back is a hill of moss with grey stones, a
               sapling, and shelf fungus growing on it; two gnarled branch horns sweep back from his brow,
               and a long moss beard hangs from his jaw. His eyes are amber.
  Root boulder a mossy stone torn from the ground, roots still trailing from it.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
MOB = ROOT / "src/main/java/com/projectzero/client/mob"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

PAL = {
    "bark": ((92, 80, 66), (120, 106, 88), (56, 48, 40)),             # grey-brown bark
    "bark_dark": ((58, 48, 40), (78, 66, 54), (34, 28, 24)),
    "root": ((112, 88, 62), (140, 114, 84), (72, 56, 40)),             # paler, sandier roots
    "heart": ((176, 142, 96), (200, 168, 120), (130, 102, 68)),       # cut heartwood, twig tips
    "hollow": ((20, 16, 14), (34, 28, 24), (8, 6, 6)),                 # eye hollows, mouth split
    "moss": ((76, 112, 52), (104, 142, 70), (46, 74, 32)),
    "moss_dark": ((48, 78, 40), (66, 100, 52), (28, 48, 24)),
    "lichen": ((150, 160, 128), (176, 186, 152), (112, 122, 96)),
    "leaf": ((70, 120, 60), (98, 150, 78), (40, 80, 36)),
    "leaf_dark": ((46, 92, 50), (64, 116, 64), (26, 58, 30)),
    "stone": ((118, 118, 112), (146, 146, 138), (80, 80, 76)),
    "stone_dark": ((84, 84, 80), (104, 104, 100), (54, 54, 52)),
    "fungus": ((156, 96, 52), (188, 128, 76), (104, 60, 30)),          # shelf fungus
    "eye": ((150, 220, 110), (210, 255, 170), (30, 60, 20)),          # sap-green glow
    "eye_amber": ((230, 160, 50), (255, 214, 120), (60, 30, 6)),
}


# ------------------------------------------------------------------ Rootwalker

def rootwalker() -> Part:
    root = Part("root")
    hips = root.add(Part("hips", (0, 7.0, 0.5), (0, 0, 0)))
    hips.box("root", -5.5, -3.0, -4.0, 11, 6, 8)                       # knot of roots where the legs meet
    hips.box("moss_dark", -6.0, -3.4, -4.4, 7, 2.0, 8.8)                # moss pooled where the roots meet
    hips.box("root", -6.6, 0.8, -3.0, 1.6, 4.0, 5.0)                   # roots flaring over the hips
    hips.box("root", 5.0, 0.8, -2.0, 1.6, 4.0, 4.0, True)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = hips.add(Part(f"{side}_thigh", (s * 3.4, 2.0, 0), (-0.12, 0, s * -0.06)))
        th.box("root", -2.6, -1.0, -2.6, 5.2, 8.6, 5.2, m)
        th.box("bark", -2.9, 0.5, 1.0, 5.8, 6.0, 2.0, m)                # a second root twisted round the back
        sh = th.add(Part(f"{side}_shin", (0, 7.8, 0), (0.18, 0, 0)))
        sh.box("root", -2.2, 0, -2.2, 4.4, 7.4, 4.4, m)
        sh.box("moss", -2.5, 0.2, -2.5, 5.0, 1.6, 5.0, m)               # mossy knee
        ft = sh.add(Part(f"{side}_foot", (0, 6.8, 0), (-0.06, 0, 0)))
        ft.box("root", -2.6, 0, -2.6, 5.2, 2.4, 5.2, m)
        # splayed root toes, each pointing a different way and dipping into the ground
        for i, (yr, ln) in enumerate(((0.0, 5.0), (0.7, 4.0), (-0.7, 4.0), (3.14, 3.4))):
            toe = ft.add(Part(f"{side}_toe_{i}", (0, 1.2, 0), (0.12, yr * s if i != 3 else yr, 0)))
            toe.box("root", -0.9, -0.4, -2.4 - ln, 1.8, 1.6, ln, m)
            toe.box("heart", -0.6, 0.2, -2.8 - ln, 1.2, 1.0, 0.6, m)

    trunk = hips.add(Part("torso", (0, -2.6, 0), (0.08, 0, 0)))
    trunk.box("bark", -5.0, -12.0, -4.0, 10, 12, 8)
    trunk.box("bark_dark", -5.3, -11.0, -1.0, 0.6, 10.0, 2.0)          # ridges
    trunk.box("bark_dark", 4.7, -9.0, -2.0, 0.6, 8.0, 2.0, True)
    trunk.box("moss", -5.3, -4.0, -4.3, 4.0, 3.0, 2.0)
    chest = trunk.add(Part("chest", (0, -11.5, 0), (0.06, 0, 0)))
    chest.box("bark", -6.5, -11.0, -4.8, 13, 11, 9.6)                  # upper trunk, broader
    chest.box("bark_dark", -6.8, -9.5, -2.2, 0.6, 9.0, 2.4)
    chest.box("bark_dark", 6.2, -10.5, 0.6, 0.6, 9.0, 2.4, True)
    chest.box("bark_dark", -2.0, -2.0, 4.6, 4.0, 2.0, 0.6)
    # the face: no separate head, just bark that moves
    face = chest.add(Part("head", (0, -6.0, -4.8), (0, 0, 0)))
    face.box("bark_dark", -5.0, -3.2, -1.4, 10.0, 1.8, 1.6)            # knot brow
    face.box("hollow", -4.0, -1.6, -0.6, 2.8, 2.2, 0.8)                # eye hollows
    face.box("hollow", 1.2, -1.6, -0.6, 2.8, 2.2, 0.8, True)
    face.box("eye", -3.4, -1.1, -0.7, 1.6, 1.2, 0.2)                   # the glow, deep in each hollow
    face.box("eye", 1.8, -1.1, -0.7, 1.6, 1.2, 0.2, True)
    face.box("bark", -0.9, -2.0, -2.2, 1.8, 4.2, 1.8)                  # long knot nose
    face.box("bark_dark", -1.1, 1.8, -2.6, 2.2, 1.0, 1.2)
    jaw = face.add(Part("jaw", (0, 3.6, -0.2), (0, 0, 0)))
    jaw.box("hollow", -2.6, 0, -0.5, 5.2, 1.0, 0.6)                    # mouth split
    jaw.box("bark", -3.2, 1.0, -1.0, 6.4, 2.6, 1.4)                    # bark lip that drops when it roars
    # crown: forked branch stubs with clumps of leaves
    crown = chest.add(Part("crown", (0, -11.0, 0), (0, 0, 0)))
    crown.box("bark", -4.4, -2.0, -3.6, 8.8, 2.0, 7.2)
    crown.box("heart", -4.0, -2.05, -3.2, 8.0, 0.1, 6.4)               # old broken top, heartwood rings
    # four limbs fork out of the broken top, each ending in a wide flat clump of leaves
    for i, (x, z, rz, rx, h, leaf) in enumerate(((-3.0, -1.0, -1.05, 0.1, 11, 8), (3.2, 0.5, 1.0, -0.15, 12, 9),
                                                  (0.4, 2.6, 0.2, -0.85, 9, 7), (-0.8, -2.0, -0.25, 0.35, 7, 7))):
        br = crown.add(Part(f"branch_{i}", (x, -1.5, z), (rx, 0, rz)))
        br.box("bark", -1.1, -h, -1.1, 2.2, h, 2.2)
        tw = br.add(Part(f"twig_{i}", (0, -h * 0.6, 0), (0, 0, -rz * 0.9)))   # a side twig
        tw.box("bark_dark", -0.5, -3.5, -0.5, 1.0, 3.5, 1.0)
        lf = br.add(Part(f"leaves_{i}", (0, -h, 0), (-rx * 0.8, 0.5 * i, -rz * 0.8)))
        lf.box("leaf" if i % 2 == 0 else "leaf_dark", -leaf / 2, -leaf * 0.35, -leaf / 2, leaf, leaf * 0.45, leaf)
        lf.box("leaf_dark" if i % 2 == 0 else "leaf", -leaf / 2 + 1.5, -leaf * 0.35 - 2.0, -leaf / 2 + 1.5,
               leaf - 3, 2.0, leaf - 3)
        lf.box("leaf_dark", -leaf / 2 + 1, leaf * 0.1, -leaf / 2 + 1, leaf - 2, 1.4, leaf - 2)
    # broken branch stubs on the shoulders and flank
    for i, (x, y, z, rx, rz, ln) in enumerate(((-6.0, -9.0, 1.0, -0.3, -1.1, 4.0), (6.0, -7.0, -1.5, 0.4, 1.2, 3.0),
                                               (-4.5, -3.0, 4.5, -1.2, -0.4, 3.0))):
        st = chest.add(Part(f"stub_{i}", (x, y, z), (rx, 0, rz)))
        st.box("bark", -0.8, -ln, -0.8, 1.6, ln, 1.6)
        st.box("heart", -0.7, -ln - 0.1, -0.7, 1.4, 0.1, 1.4)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 7.4, -9.0, 0), (-0.06, 0, s * -0.22)))
        arm.box("bark", -2.3, -1.6, -2.3, 4.6, 12.5, 4.6, m)
        arm.box("bark_dark", -2.6, -2.0, -2.6, 5.2, 3.0, 5.2, m)        # the shoulder knot
        arm.box("lichen", -2.5, 4.0, -2.5 if s > 0 else 0.5, 2.0, 2.0, 2.0, m)
        sp = arm.add(Part(f"{side}_sprig", (s * 2.0, 6.0, 0), (0, 0, s * 0.9)))  # a leafy shoot off the elbow
        sp.box("bark", -0.5, -4.0, -0.5, 1.0, 4.0, 1.0, m)
        sp.box("leaf", -2.0, -6.4, -2.0, 4.0, 3.0, 4.0, m)
        for k, z in enumerate((-1.0, 1.2)):
            ms = arm.add(Part(f"{side}_moss_{k}", (s * 1.2, 10.5, z), (0, 0, 0)))  # hanging moss
            ms.box("moss_dark" if k else "moss", -0.8, 0, -0.5, 1.6, 5.0 - k, 1.0, m)
        fore = arm.add(Part(f"{side}_forearm", (0, 11.5, 0), (-0.22, 0, 0)))
        fore.box("bark", -2.0, 0, -2.0, 4.0, 12.0, 4.0, m)
        fore.box("moss", -2.3, 8.0, -2.3, 4.6, 2.0, 4.6, m)
        hand = fore.add(Part(f"{side}_hand", (0, 11.5, 0), (0, 0, 0)))
        hand.box("bark_dark", -2.2, 0, -2.2, 4.4, 2.4, 4.4, m)
        for f, (x, z, rx, rz) in enumerate(((-1.4, -1.2, 0.35, 0.15), (0.0, -1.5, 0.45, 0), (1.4, -1.2, 0.35, -0.15),
                                             (s * -1.8, 0.8, -0.2, s * 0.5), (0.4, 1.4, -0.35, 0))):
            fg = hand.add(Part(f"{side}_finger_{f}", (x, 2.0, z), (rx, 0, rz)))
            fg.box("bark", -0.55, 0, -0.55, 1.1, 5.0, 1.1, m)
            fg.box("heart", -0.4, 5.0, -0.4, 0.8, 1.0, 0.8, m)
    return root


# ------------------------------------------------------------------ Old Mossback

MOSSBACK_LEAN = 0.55


def mossback() -> Part:
    root = Part("root")
    hips = root.add(Part("hips", (0, 6.0, 5.0), (0, 0, 0)))
    hips.box("root", -9.0, -4.0, -6.0, 18, 8, 12)
    hips.box("moss", -9.4, -4.6, -4.0, 18.8, 2.0, 10.0)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = hips.add(Part(f"{side}_thigh", (s * 5.6, 2.5, 0), (-0.25, 0, s * -0.14)))
        th.box("root", -3.6, -1.5, -3.6, 7.2, 9.0, 7.2, m)
        th.box("bark", -4.0, 0.0, 1.6, 8.0, 7.0, 2.4, m)
        sh = th.add(Part(f"{side}_shin", (0, 7.4, 0), (0.3, 0, 0)))
        sh.box("root", -3.2, 0, -3.2, 6.4, 6.4, 6.4, m)
        sh.box("moss_dark", -3.5, 0, -3.5, 7.0, 2.0, 7.0, m)
        ft = sh.add(Part(f"{side}_foot", (0, 5.8, 0.4), (-0.05, 0, 0)))
        ft.box("root", -3.6, 0, -3.8, 7.2, 3.0, 7.2, m)
        for i, (yr, ln) in enumerate(((0.0, 5.5), (0.75, 4.6), (-0.75, 4.6), (3.14, 4.0), (1.6 * s, 3.4))):
            toe = ft.add(Part(f"{side}_toe_{i}", (0, 1.6, 0), (0.14, yr if i in (3, 4) else yr * s, 0)))
            toe.box("root", -1.2, -0.6, -3.0 - ln, 2.4, 2.2, ln, m)
            toe.box("heart", -0.8, 0.0, -3.5 - ln, 1.6, 1.4, 0.6, m)

    torso = hips.add(Part("torso", (0, -3.0, 0), (MOSSBACK_LEAN, 0, 0)))
    torso.box("bark", -9.0, -14.0, -6.5, 18, 14, 13)
    torso.box("bark_dark", -6.0, -12.0, -7.0, 12, 10, 0.8)             # the belly bark, deeper ridges
    torso.box("lichen", 3.0, -9.0, -7.2, 3.0, 3.0, 0.6)
    chest = torso.add(Part("chest", (0, -13.0, 0), (0.12, 0, 0)))
    chest.box("bark", -11.0, -12.0, -7.5, 22, 12, 15)
    chest.box("bark_dark", -8.0, -10.0, -8.1, 16, 7, 0.8)
    # the mossy hill on his back, grown over everything
    back = chest.add(Part("back", (0, -6.0, 3.0), (0, 0, 0)))
    back.box("moss", -11.6, -8.0, -6.0, 23.2, 5.0, 12.0)               # over the shoulders
    back.box("moss_dark", -10.0, -10.5, -4.0, 20.0, 3.0, 9.0)
    back.box("moss", -7.0, -12.5, -2.0, 14.0, 2.5, 6.0)
    back.box("stone", -8.0, -11.5, -1.0, 5.0, 4.0, 5.0)                # stones caught in the moss
    back.box("stone_dark", 4.0, -10.0, 2.0, 4.0, 3.0, 4.0)
    back.box("moss", -10.4, -4.0, 4.0, 20.8, 6.0, 1.6)                 # over the shoulder blades
    for i, (y, x) in enumerate(((-5.0, -11.8), (-2.0, -11.8), (-3.5, 10.0))):
        back.box("fungus", x, y, -1.0 + i, 1.8, 1.0, 4.0, x > 0)   # shelf fungus on the flanks
    sap = back.add(Part("sapling", (2.5, -12.5, 0.5), (-0.15, 0, -0.2)))
    sap.box("bark", -0.7, -8.0, -0.7, 1.4, 8.0, 1.4)
    sl = sap.add(Part("sapling_leaves", (0, -8.0, 0), (0, 0.6, 0)))
    sl.box("leaf", -3.5, -4.0, -3.5, 7.0, 4.5, 7.0)
    sl.box("leaf_dark", -2.5, -6.0, -2.5, 5.0, 2.2, 5.0)
    torso.box("moss", -8.6, -13.5, 6.0, 17.2, 12.0, 1.6)                # moss down the back
    torso.box("stone", 3.0, -10.0, 7.0, 3.6, 3.2, 2.0)
    torso.box("moss_dark", -6.0, -4.0, 6.4, 12.0, 4.0, 1.4)
    for k, x in enumerate((-7.0, -2.5, 2.5, 7.0)):
        ms = torso.add(Part(f"back_moss_{k}", (x, -1.0, 7.0), (-0.4, 0, 0)))  # moss trailing off the rump
        ms.box("moss_dark" if k % 2 else "moss", -1.4, 0, -0.6, 2.8, 5.0 + (k % 2) * 2, 1.2)

    # head: low and pushed forward from the hunched shoulders
    neck = chest.add(Part("neck", (0, -8.0, -7.0), (-MOSSBACK_LEAN * 0.6, 0, 0)))
    neck.box("bark", -4.5, -4.0, -4.0, 9, 7, 5)
    head = neck.add(Part("head", (0, -1.0, -3.6), (-MOSSBACK_LEAN * 0.45, 0, 0)))
    head.box("bark", -5.5, -9.0, -6.0, 11, 10, 9)
    head.box("bark_dark", -6.2, -7.6, -7.4, 12.4, 2.6, 2.4)            # massive brow
    head.box("hollow", -4.6, -5.4, -6.4, 3.4, 2.4, 0.6)
    head.box("hollow", 1.2, -5.4, -6.4, 3.4, 2.4, 0.6, True)
    head.box("eye", -4.0, -5.0, -6.5, 2.2, 1.4, 0.2)
    head.box("eye", 1.8, -5.0, -6.5, 2.2, 1.4, 0.2, True)
    A.eyelid(head, "bark_dark", (-4.0, -5.0, -6.5, 2.2, 1.4, 0.2))
    A.eyelid(head, "bark_dark", (1.8, -5.0, -6.5, 2.2, 1.4, 0.2))
    head.box("bark", -1.4, -5.6, -9.0, 2.8, 5.0, 3.0)                  # gnarled nose
    head.box("lichen", -5.6, -9.4, -4.0, 4.0, 1.0, 4.0)
    head.box("moss", -5.0, -10.0, -2.0, 10.0, 1.4, 7.0)                # moss cap
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        hn = head.add(Part(f"{side}_horn", (s * 4.6, -8.0, -3.0), (-0.7, s * 0.3, s * 0.5)))
        hn.box("bark", -1.2, -6.0, -1.2, 2.4, 6.0, 2.4, m)
        hn2 = hn.add(Part(f"{side}_horn_2", (0, -5.6, 0), (-0.8, 0, s * -0.3)))
        hn2.box("bark", -0.9, -5.0, -0.9, 1.8, 5.0, 1.8, m)
        hn3 = hn2.add(Part(f"{side}_horn_3", (0, -4.6, 0), (-0.6, 0, s * 0.4)))
        hn3.box("bark_dark", -0.6, -4.0, -0.6, 1.2, 4.0, 1.2, m)
        hn2.add(Part(f"{side}_horn_fork", (0, -2.0, 0), (0.6, 0, s * 0.9))).box("bark", -0.5, -3.0, -0.5, 1.0, 3.0, 1.0, m)
    jaw = head.add(Part("jaw", (0, 0.6, -2.0), (0, 0, 0)))
    jaw.box("bark", -4.8, 0, -6.4, 9.6, 3.0, 7.0)
    jaw.box("hollow", -3.6, -0.2, -6.5, 7.2, 0.8, 0.4)
    seg, piv = jaw, (0, 3.0, -4.5)
    for i, (w, h) in enumerate(((8.0, 4.0), (6.4, 4.0), (4.4, 3.6))):  # the long moss beard
        b = seg.add(Part("beard" if i == 0 else f"beard_{i + 1}", piv, (0.12 if i == 0 else 0.08, 0, 0)))
        b.box("moss" if i != 1 else "moss_dark", -w / 2, 0, -1.2, w, h, 2.4)
        seg, piv = b, (0, h - 0.4, 0)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 12.0, -9.0, -1.0), (-MOSSBACK_LEAN - 0.05, 0, s * -0.14)))
        arm.box("bark", -4.0, -3.0, -4.0, 8.0, 15.0, 8.0, m)
        arm.box("moss", -4.4, -3.6, -4.4, 8.8, 4.0, 8.8, m)             # moss over the shoulder
        arm.box("bark_dark", -4.3, 5.0, -2.0, 0.6, 8.0, 3.0, m)
        for k, z in enumerate((-2.0, 2.0)):
            ms = arm.add(Part(f"{side}_moss_{k}", (s * 3.0, 12.0, z), (0, 0, 0)))
            ms.box("moss_dark" if k else "moss", -1.0, 0, -0.6, 2.0, 6.0 - k, 1.2, m)
        fore = arm.add(Part(f"{side}_forearm", (0, 13.6, 0), (-0.25, 0, 0)))
        fore.box("bark", -3.4, 0, -3.4, 6.8, 13.0, 6.8, m)
        fore.box("root", -3.8, 6.0, -3.8, 7.6, 2.4, 7.6, m)             # roots bound round the wrist
        hand = fore.add(Part(f"{side}_hand", (0, 12.6, 0), (0, 0, 0)))
        hand.box("stone", -4.2, 0, -4.2, 8.4, 6.0, 8.4, m)              # fist grown round a boulder
        hand.box("stone_dark", -3.4, 5.6, -3.6, 6.8, 1.6, 6.8, m)
        hand.box("root", -4.6, 1.0, -1.0, 9.2, 1.6, 2.0, m)
        hand.box("moss", -3.0, -0.6, -3.0, 6.0, 1.2, 6.0, m)
        for f, x in enumerate((-2.8, -0.9, 1.0, 2.9)):
            fg = hand.add(Part(f"{side}_finger_{f}", (x, 1.0, -4.0), (0.6, 0, 0)))  # root fingers over the stone
            fg.box("root", -0.7, 0, -0.9, 1.4, 4.6, 1.4, m)
    return root


# ------------------------------------------------------------------ root boulder

def boulder() -> Part:
    root = Part("root")
    b = root.add(Part("boulder", (0, 19.0, 0), (0, 0, 0)))
    A.rock(b, "stone", -4.8, -4.8, -4.8, 9.6, 9.6, 9.6, 0.1)
    A.rubble(b, ("stone", "stone_dark"), (-4.6, -4.6, -4.6, 9.2, 9.2, 9.2), 24, 4, (1.6, 3.0), 1.0)
    for i in range(9):                                                     # moss over the top, hanging at the edges
        a = i * 0.7
        q = A.kid(b, (math.sin(a) * 2.6, -4.8, math.cos(a) * 2.6), (0.1, a, 0.1))
        q.box("moss" if i % 2 else "moss_dark", -1.4, -0.7, -1.2, 2.8, 1.0, 2.8)
        A.lock(b, "moss_dark" if i % 2 else "moss", (math.sin(a) * 4.8, -4.2, math.cos(a) * 4.8), (0.1, a, 0), 1.4, 2.4 + i % 3, 0.6)
    for i, (x, z, ry) in enumerate(((-2.0, 4.4, 0.3), (2.4, 4.0, -0.4), (0.0, -4.4, 3.0))):   # torn roots trailing off it
        r = b.add(Part(f"root_{i}", (x, 2.0, z), (0.6, ry, 0)))
        r.box("root", -0.7, -0.7, 0, 1.4, 1.4, 4.0)
        A.kid(r, (0.3, 0, 2.0), (0.3, 0.8, 0)).box("root", -0.35, -0.35, 0, 0.7, 0.7, 2.6)
        t = r.add(Part(f"root_{i}_tip", (0, 0, 3.8), (0.5, 0, 0)))
        t.box("root", -0.45, -0.45, 0, 0.9, 0.9, 2.4)
        for s in (1, -1):
            A.kid(t, (0, 0, 2.2), (0.3, s * 0.5, 0)).box("root", -0.25, -0.25, 0, 0.5, 0.5, 2.0)
    return root


# ------------------------------------------------------------------ painter

def paint(root: Part, tw: int, th: int, seed: int, eye_mat="eye"):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    eyes = np.zeros((th, tw, 4), np.uint8)
    groove = {u: rng.random() for u in range(tw)}

    def put(x, y, c):
        if 0 <= x < tw and 0 <= y < th:
            img[y, x] = (*[int(max(0, min(255, q))) for q in c], 255)

    def jit(c, a):
        k = rng.uniform(-a, a)
        return tuple(q + k for q in c)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            mat = eye_mat if b.mat == "eye" else b.mat
            base, hi, lo = PAL[mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                cx, cy = (iu0 + iu1 - 1) / 2, (iv0 + iv1 - 1) / 2
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fy = (y - iv0) / max(1, fh - 1)
                        if mat in ("bark", "bark_dark", "root"):
                            if side:
                                # vertical bark plates split by dark grooves that wander a little
                                g = groove[(x + (y // 5) * (1 if groove[x] > 0.5 else 0)) % tw]
                                c = lo if g < 0.22 else hi if g > 0.85 else base
                                if (y * 3 + x) % 13 == 0:
                                    c = lerp(c, lo, 0.5)                         # cross-cracks
                                c = lerp(c, lo, fy * 0.25)
                            else:
                                # end grain: rings round the middle
                                r = math.hypot(x - cx, y - cy)
                                c = lerp(PAL["heart"][0], PAL["heart"][2], 0.3) if int(r) % 2 == 0 else PAL["heart"][2]
                                if r > min(fw, fh) / 2 - 1:
                                    c = base
                            c = jit(c, 4)
                        elif mat in ("moss", "moss_dark", "leaf", "leaf_dark", "lichen"):
                            q = rng.random()
                            c = hi if q > 0.7 else lo if q < 0.22 else base
                            if mat.startswith("leaf") and (x + 2 * y) % 5 == 0:
                                c = lerp(c, hi, 0.6)                             # leaves catching light
                            if side and fy > 0.7:
                                c = lerp(c, lo, 0.4)
                            c = jit(c, 5)
                        elif mat in ("stone", "stone_dark"):
                            c = base if rng.random() > 0.25 else (hi if rng.random() > 0.5 else lo)
                            if side and y == iv0:
                                c = lerp(c, PAL["moss"][0], 0.5)                 # moss creeping over the top edge
                            if (x * 7 + y * 5) % 17 == 0:
                                c = lerp(c, PAL["lichen"][1], 0.6)               # lichen spots
                            c = jit(c, 4)
                        elif mat == "fungus":
                            c = hi if (y - iv0) % 2 == 0 else base
                            c = jit(c, 4)
                        elif mat in ("eye", "eye_amber"):
                            c = hi if abs(x - cx) < 0.6 else base
                            eyes[y, x] = (*[int(v) for v in hi], 255)
                        elif mat == "hollow":
                            c = jit(lerp(base, lo, fy), 2)
                        else:   # heart
                            c = jit(lerp(hi, lo, fy * 0.6), 4)
                        put(x, y, c)
    return Image.fromarray(img, "RGBA"), Image.fromarray(eyes, "RGBA")


# ------------------------------------------------------------------ Briarhold (Thornkeep crown boss)

# Briarhold is drawn on the Rootwalker skeleton (same part names, so TreantModel and the boss's own poses in
# BriarholdRenderer drive it) but it is a different creature: a hunched knot of black-green thornwood and
# braided vine, thorns standing off every limb, bramble clumps instead of leaves, and a cracked seed core in
# its chest that glows green-gold (brighter when the core is exposed). Shown at TowerRules.BRIARHOLD_SCALE.
BRIAR_PAL = {
    "bark": ((52, 62, 44), (74, 86, 60), (30, 36, 26)),               # black-green thornwood
    "bark_dark": ((32, 38, 28), (46, 54, 38), (18, 22, 16)),
    "root": ((70, 84, 48), (96, 112, 64), (42, 52, 30)),              # braided vine
    "heart": ((196, 188, 140), (222, 214, 170), (140, 130, 92)),      # pale thorn tips
    "moss": ((86, 104, 52), (112, 134, 70), (56, 70, 34)),
    "moss_dark": ((54, 70, 36), (72, 92, 48), (32, 44, 22)),
    "lichen": ((150, 70, 96), (182, 98, 124), (104, 44, 66)),          # wine-red bramble flowers
    "leaf": ((48, 72, 40), (68, 96, 54), (28, 44, 24)),
    "leaf_dark": ((34, 52, 32), (48, 70, 44), (18, 30, 18)),
    "eye": ((200, 210, 90), (246, 250, 160), (90, 100, 20)),          # green-gold seed light
}


def briarhold() -> Part:
    root = rootwalker()
    parts = {p.name: p for p in root.walk()}
    chest, torso = parts["chest"], parts["torso"]
    # the seed core, cracked open in the chest
    chest.box("bark_dark", -3.6, -9.2, -5.6, 7.2, 7.2, 1.0)
    chest.box("eye", -2.6, -8.2, -6.0, 5.2, 5.2, 0.8)
    chest.box("eye", -0.5, -10.6, -5.3, 1.0, 2.6, 0.4)                 # veins of light running out of it
    chest.box("eye", 2.4, -6.4, -5.3, 2.4, 0.8, 0.4)
    chest.box("eye", -4.8, -5.2, -5.3, 2.4, 0.8, 0.4)
    torso.box("eye", -0.4, -11.0, -4.3, 0.8, 4.0, 0.4)
    # bramble instead of leaves: smaller dark clumps with flowers
    for i in range(4):
        lf = parts[f"leaves_{i}"]
        for b in lf.boxes:
            b.x, b.z, b.w, b.d = b.x * 0.7, b.z * 0.7, b.w * 0.7, b.d * 0.7
            b.mat = "leaf_dark" if b.mat == "leaf" else "leaf"
        lf.box("lichen", -1.2, -3.4, -1.2, 2.4, 1.2, 2.4)
    # thorns standing off the limbs and trunk, every one pointing outward
    rng = random.Random(23)
    for name, n, half, length in (("chest", 7, 6.5, 11), ("torso", 5, 5.0, 12), ("left_arm", 4, 2.3, 12),
                                  ("right_arm", 4, 2.3, 12), ("left_forearm", 4, 2.0, 12), ("right_forearm", 4, 2.0, 12),
                                  ("left_thigh", 3, 2.6, 8), ("right_thigh", 3, 2.6, 8), ("left_shin", 2, 2.2, 7),
                                  ("right_shin", 2, 2.2, 7)):
        par = parts[name]
        for k in range(n):
            ang = rng.uniform(0, 2 * math.pi)
            y = (-rng.uniform(1, length - 1)) if name in ("chest", "torso") else rng.uniform(1, length - 1)
            x, z = math.cos(ang) * half, math.sin(ang) * half
            th = par.add(Part(f"{name}_thorn_{k}", (x, y, z), (math.sin(ang) * 1.2, 0, -math.cos(ang) * 1.2)))
            ln = rng.uniform(1.6, 3.0)
            th.box("heart", -0.4, -ln, -0.4, 0.8, ln, 0.8)
    # vines hanging from the shoulders and chest
    for k, (x, z, ln) in enumerate(((-5.0, -4.0, 9.0), (4.6, -3.6, 7.0), (-1.4, 4.8, 8.0), (6.0, 2.0, 6.0))):
        v = chest.add(Part(f"vine_{k}", (x, -2.0, z), (0.05 * k, 0, 0)))
        v.box("root", -0.5, 0, -0.5, 1.0, ln, 1.0)
        v.box("lichen", -0.8, ln - 1.0, -0.8, 1.6, 1.4, 1.6)
    return root


# ------------------------------------------------------------------ output

def write_java(path: Path, root: Part, tw: int, th: int):
    layer = java_layer(root, tw, th)
    src = path.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/treant.py)\n" + layer + "\n        " + src[b:]
    path.write_text(src)


MODELS = {
    # name: (builder, java, tex size, eye material, seed)
    "rootwalker": (rootwalker, "RootwalkerModel.java", (256, 128), "eye", 5),
    "old_mossback": (mossback, "OldMossbackModel.java", (256, 256), "eye_amber", 6),
    "root_boulder": (boulder, "RootBoulderModel.java", (128, 64), "eye", 7),
    "briarhold": (briarhold, "BriarholdModel.java", (256, 128), "eye", 8),
}


def main():
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    built = {}
    for name, (fn, java, (tw, th), eye_mat, seed) in MODELS.items():
        root = fn()
        rows = pack(root, tw, th)
        saved = dict(PAL)
        if name == "briarhold":
            PAL.update(BRIAR_PAL)
        tex, eyes = paint(root, tw, th, seed, eye_mat)
        PAL.clear()
        PAL.update(saved)
        tex.save(TEXDIR / f"{name}.png")
        if name != "root_boulder":
            eyes.save(TEXDIR / f"{name}_eyes.png")
        write_java(MOB / java, root, tw, th)
        tr = world_transforms(root, {})
        top = min(point(tr, p.name, (bx.x, bx.y, bx.z))[1] for p in root.walk() if p.name in tr for bx in p.boxes)
        print(f"{name}: uv rows {rows}/{th}, height {(24 - top) / 16:.2f} blocks")
        built[name] = (root, tex)
        if out and name != "root_boulder":
            for vname, view in (("front", (30, 8)), ("side", (90, 4)), ("back", (210, 12))):
                render(root, tex, {}, view=view, size=(760, 860), scale=11.0 if name == "rootwalker" else 9.5,
                       center=np.array([0, -3, 0], float)).save(out / f"{name}_{vname}.png")
        if out and name == "root_boulder":
            render(root, tex, {}, view=(30, 20), size=(300, 300), scale=18.0,
                   center=np.array([0, 19, 0], float)).save(out / "root_boulder.png")
    return built


if __name__ == "__main__":
    main()
