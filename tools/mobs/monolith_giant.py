"""Quarry-Gaze, the Monolith Giant: 3D model and textures (DESIGN-DOCUMENT §25a).

Run from repo root: python tools/mobs/monolith_giant.py

Original quarry colossus (not a scaled human cyclops): hunched banded pillar-stone body, moss shelves,
hollow stone brow framing a cracked amethyst-and-amber mana geode lantern eye, asymmetric slate ridge
shoulder, and a chained standing-stone menhir dragged in the right hand.
Texture polished by Claude 2026-12-12 (kin.paint).
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, face_regions, java_layer  # noqa: E402

TEX_W, TEX_H = 256, 128
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/MonolithGiantModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/monolith_giant.png"
GLOW = ROOT / "src/main/resources/assets/projectzero/textures/entity/monolith_giant_glow.png"


def build() -> Part:
    root = Part("root")

    # Ground y = 24. Base model ~52 px tall (~3.25 blocks), scaled x2.77 in renderer -> ~9.0 blocks.
    hips = root.add(Part("hips", (0.0, 5.0, 1.0), (0.0, 0.0, 0.0)))
    hips.box("stone", -7.0, -4.5, -5.0, 14.0, 8.0, 10.0)
    hips.box("moss", -7.4, -4.8, -5.3, 14.8, 2.2, 10.6)
    hips.box("iron", -7.5, -1.5, -5.4, 15.0, 1.8, 10.8)  # quarry iron belt

    hips.add(Part("moss_strap_l", (5.5, 2.5, -3.0), (0.12, 0.0, -0.08))).box("moss", -1.6, 0.0, -1.0, 3.2, 7.0, 1.6)
    hips.add(Part("moss_strap_r", (-5.5, 2.5, -3.0), (0.12, 0.0, 0.08))).box("moss", -1.6, 0.0, -1.0, 3.2, 7.0, 1.6, True)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        thigh = hips.add(Part(f"{side}_thigh", (s * 4.8, 2.5, 0.0), (-0.25, 0.0, s * -0.06)))
        thigh.box("stone", -3.2, -1.0, -3.4, 6.4, 9.5, 6.8, m)
        thigh.box("slate", -3.6, 2.0, -3.8, 7.2, 4.0, 2.2, m)  # knee ridge
        shin = thigh.add(Part(f"{side}_shin", (0.0, 8.0, 0.5), (0.45, 0.0, 0.0)))
        shin.box("stone", -2.8, 0.0, -3.0, 5.6, 9.5, 6.0, m)
        shin.box("calcite", -3.2, 1.5, -3.4, 6.4, 3.5, 1.8, m)
        foot = shin.add(Part(f"{side}_foot", (0.0, 8.5, 0.0), (-0.2, 0.0, 0.0)))
        foot.box("slate", -3.4, 0.0, -5.5, 6.8, 2.8, 8.8, m)
        foot.box("moss", -3.5, -0.6, -2.5, 7.0, 1.2, 4.5, m)

    # Hunched quarry torso & broad barrel chest
    torso = hips.add(Part("torso", (0.0, -4.0, 0.0), (0.28, 0.0, 0.0)))
    torso.box("stone", -7.5, -9.5, -5.5, 15.0, 10.0, 11.0)
    torso.box("calcite", -5.5, -8.5, -6.1, 11.0, 7.5, 1.2)
    chest = torso.add(Part("chest", (0.0, -9.0, -0.5), (0.08, 0.0, 0.0)))
    chest.box("stone", -10.5, -12.0, -6.8, 21.0, 12.5, 13.6)
    chest.box("slate", -8.0, -14.5, -2.5, 16.0, 3.5, 9.0)  # hunched quarry back ridge
    chest.box("moss", -7.5, -15.3, -1.8, 15.0, 1.6, 7.6)
    # Iron quarry chains diagonally across chest
    chest.box("iron", -10.8, -8.5, -7.2, 21.6, 1.8, 1.0)
    # Asymmetric slate crag ridge on the right shoulder, moss shelf on the left
    r_crag = chest.add(Part("right_shoulder_crag", (-9.5, -13.0, -0.5), (-0.1, 0.0, -0.35)))
    r_crag.box("slate", -3.8, -5.5, -4.2, 7.6, 6.5, 8.4, True)
    r_crag.box("calcite", -2.2, -8.5, -2.4, 4.4, 3.6, 4.8, True)
    l_shelf = chest.add(Part("left_shoulder_shelf", (9.5, -12.2, -0.5), (0.08, 0.0, 0.25)))
    l_shelf.box("stone", -3.2, -3.2, -4.0, 6.4, 4.2, 8.0)
    l_shelf.box("moss", -3.4, -4.2, -4.2, 6.8, 1.6, 8.4)

    # Hollow brow-frame head housing a cracked amethyst-and-amber mana geode lantern eye
    head = chest.add(Part("head", (0.0, -11.5, -5.8), (-0.32, 0.0, 0.0)))
    head.box("stone", -5.2, -8.8, -5.2, 10.4, 9.0, 9.6)       # cranium block
    head.box("slate", -5.8, -9.6, -6.2, 11.6, 2.6, 4.0)       # heavy overhanging brow ledge
    head.box("moss", -5.4, -10.4, -5.0, 10.8, 1.4, 7.6)       # mossy scalp cap
    head.box("geode_rim", -3.2, -7.0, -5.9, 6.4, 4.6, 1.4)    # jagged amethyst socket rim
    head.box("geode_eye", -2.1, -6.0, -6.25, 4.2, 2.8, 0.8)   # glowing amber-cyan geode lantern core
    jaw = head.add(Part("jaw", (0.0, -1.2, -3.6), (0.08, 0.0, 0.0)))
    jaw.box("slate", -4.4, 0.0, -3.4, 8.8, 2.8, 5.8)
    jaw.box("calcite", -3.2, -1.0, -3.2, 1.4, 1.4, 1.0)
    jaw.box("calcite", 1.8, -1.0, -3.2, 1.4, 1.4, 1.0, True)

    # Colossal quarry arms: right arm drags a chained hexagonal standing-stone menhir
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 11.2, -9.8, -0.8), (-0.28, 0.0, s * -0.14)))
        arm.box("stone", -3.2, -2.0, -3.4, 6.4, 13.5, 6.8, m)
        arm.box("slate", -3.6, 1.0, -3.8, 7.2, 5.0, 7.6, m)
        fore = arm.add(Part(f"{side}_forearm", (0.0, 11.0, 0.0), (-0.35, 0.0, 0.0)))
        fore.box("stone", -3.6, 0.0, -3.6, 7.2, 13.5, 7.2, m)
        fore.box("iron", -3.9, 8.5, -3.9, 7.8, 2.4, 7.8, m)    # iron wrist shackle
        fore.box("slate", -4.0, 12.2, -4.0, 8.0, 4.2, 8.0, m)  # boulder-knuckle fist
        if side == "right":
            menhir = fore.add(Part("menhir", (0.0, 14.2, -1.0), (1.35, 0.0, 0.0)))
            menhir.box("iron", -1.6, -4.0, -1.6, 3.2, 8.0, 3.2)         # bound shaft grip
            menhir.box("slate", -3.4, -22.0, -3.4, 6.8, 19.0, 6.8)      # massive standing stone menhir
            menhir.box("calcite", -3.7, -17.0, -3.7, 7.4, 2.4, 7.4)     # pale calcite band
            menhir.box("iron", -3.8, -11.0, -3.8, 7.6, 1.8, 7.6)        # iron binding ring
            menhir.box("slate", -2.4, -26.0, -2.4, 4.8, 4.5, 4.8)       # chipped tapered apex
            menhir.box("geode_eye", -1.4, -18.8, -3.9, 2.8, 1.8, 0.6)   # glowing quarry rune vein

    return root


PAL = {
    "stone":     ((112, 114, 118), (138, 140, 144), (76, 78, 84)),
    "slate":     ((74, 78, 86),    (98, 102, 110),  (48, 52, 58)),
    "calcite":   ((194, 190, 180), (222, 218, 208), (144, 140, 132)),
    "moss":      ((74, 106, 56),   (104, 138, 76),  (46, 68, 36)),
    "iron":      ((64, 68, 74),    (94, 98, 106),   (36, 38, 44)),
    "geode_rim": ((98, 66, 132),   (142, 104, 178), (58, 36, 86)),
    "geode_eye": ((255, 190, 74),  (255, 238, 170), (218, 116, 26)),
}


KIN_PAL = {   # Claude polish 2026-12-12: kin.paint (chipped, cracked stone, moss, rusted iron) instead of flat bands
    "stone": ("stone", (112, 112, 108), (142, 140, 134), (74, 74, 72)),
    "slate": ("stone", (72, 76, 86), (98, 102, 112), (44, 46, 54)),
    "calcite": ("marble", (198, 192, 178), (224, 218, 204), (146, 140, 128)),
    "moss": ("moss", (74, 108, 54), (104, 140, 74), (44, 68, 34)),
    "iron": ("metal", (70, 64, 60), (104, 96, 88), (40, 36, 34)),
    "geode_rim": ("crystal", (118, 72, 168), (176, 132, 222), (64, 34, 100)),
    "geode_eye": ("glow", (255, 176, 60), (255, 236, 168), (210, 110, 24)),
}


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def paint(root: Part):
    rng = random.Random(2401)
    img = np.zeros((TEX_H, TEX_W, 4), dtype=np.uint8)
    glow = np.zeros((TEX_H, TEX_W, 4), dtype=np.uint8)

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = PAL[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0, iu1, iv1 = int(u0), int(v0), max(int(u0) + 1, int(round(u1))), max(int(v0) + 1, int(round(v1)))
                fh = max(1, iv1 - iv0)
                for y in range(iv0, min(TEX_H, iv1)):
                    fy = (y - iv0) / fh
                    for x in range(iu0, min(TEX_W, iu1)):
                        if b.mat in ("stone", "slate", "calcite"):
                            band = (y - iv0) % 5
                            c = hi if band == 0 else lo if band == 4 else base
                            if rng.random() < 0.1:
                                c = lerp(c, lo, 0.55)
                        elif b.mat == "moss":
                            c = hi if (x + y * 2) % 3 == 0 else lo if (x * 2 + y) % 4 == 0 else base
                        elif b.mat == "geode_eye":
                            cx = (iu0 + iu1 - 1) * 0.5
                            cy = (iv0 + iv1 - 1) * 0.5
                            dist = abs(x - cx) / max(1.0, (iu1 - iu0) * 0.5) + abs(y - cy) / max(1.0, fh * 0.5)
                            c = hi if dist < 0.55 else base if dist < 1.1 else lo
                            glow[y, x] = (*c, 255)
                        else:
                            c = lerp(hi, lo, fy * 0.75)
                        c = tuple(max(0, min(255, v + rng.randint(-5, 5))) for v in c)
                        img[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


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
