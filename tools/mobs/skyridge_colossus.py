"""Skyridge Colossus: 3D model and textures (DESIGN-DOCUMENT §25b).

Run from repo root: python tools/mobs/skyridge_colossus.py

Original ~19.5-block mountain titan (not a scaled human golem): ridge-backed basalt and granite body
crowned with terraced alpine moss plateaus and jagged back crags, overhanging cliff-brow shielding
three vertical glowing ice-cyan rune slits, pillar-trunk legs with stepped knee buttresses, and
colossal slab-hands carrying glowing fracture sigils.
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

TEX_W, TEX_H = 256, 256
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/SkyridgeColossusModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/skyridge_colossus.png"
GLOW = ROOT / "src/main/resources/assets/projectzero/textures/entity/skyridge_colossus_glow.png"


def build() -> Part:
    root = Part("root")

    # Ground y = 24. Base model ~64 px tall (~4.0 blocks), scaled x4.88 in renderer -> ~19.5 blocks.
    hips = root.add(Part("hips", (0.0, 2.0, 1.0), (0.0, 0.0, 0.0)))
    hips.box("basalt", -9.0, -5.0, -6.5, 18.0, 9.0, 13.0)
    hips.box("limestone", -9.5, -2.0, -7.0, 19.0, 2.5, 14.0)

    # Pillar-trunk legs with stepped knee buttresses
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        thigh = hips.add(Part(f"{side}_thigh", (s * 6.2, 3.0, 0.0), (-0.12, 0.0, s * -0.04)))
        thigh.box("basalt", -4.2, -1.0, -4.4, 8.4, 11.0, 8.8, m)
        thigh.box("granite", -4.8, 3.5, -5.0, 9.6, 4.5, 3.2, m)  # knee buttress
        shin = thigh.add(Part(f"{side}_shin", (0.0, 9.5, 0.4), (0.18, 0.0, 0.0)))
        shin.box("granite", -4.4, 0.0, -4.6, 8.8, 10.5, 9.2, m)
        shin.box("basalt", -5.2, 7.2, -6.4, 10.4, 3.6, 12.2, m)  # foundation foot
        shin.box("moss", -5.0, 6.4, -5.6, 10.0, 1.2, 9.2, m)

    # Ridge-backed mountain torso + terraced crag shelves + cyan heart-stone fracture
    torso = hips.add(Part("torso", (0.0, -4.5, 0.0), (0.20, 0.0, 0.0)))
    torso.box("basalt", -10.0, -11.0, -7.0, 20.0, 11.5, 14.0)
    torso.box("rune_cyan", -2.2, -8.5, -7.4, 4.4, 5.5, 0.8)  # glowing core fissure
    torso.add(Part("back_chain_l", (6.0, -2.0, 7.0), (0.15, 0.0, 0.0))).box("basalt", -1.6, 0.0, -1.0, 3.2, 9.0, 2.0)
    torso.add(Part("back_chain_r", (-6.0, -2.0, 7.0), (0.15, 0.0, 0.0))).box("basalt", -1.6, 0.0, -1.0, 3.2, 9.0, 2.0, True)

    chest = torso.add(Part("chest", (0.0, -10.5, -0.5), (0.06, 0.0, 0.0)))
    chest.box("granite", -14.0, -14.5, -8.5, 28.0, 15.0, 17.0)
    chest.box("limestone", -12.0, -12.0, -9.2, 24.0, 6.0, 1.4)
    chest.box("rune_cyan", -1.6, -11.0, -9.6, 3.2, 7.0, 0.8)
    # Terraced mountain ridge & jagged crag spires across the hunched back
    chest.box("basalt", -12.5, -18.5, -3.5, 25.0, 4.5, 12.0)
    chest.box("moss", -12.8, -19.6, -3.8, 25.6, 1.5, 12.6)
    chest.add(Part("ridge_spire_c", (0.0, -19.0, 2.5), (-0.18, 0.0, 0.0))).box("granite", -3.2, -9.0, -3.0, 6.4, 9.5, 6.0)
    chest.add(Part("ridge_spire_l", (8.5, -17.5, 1.5), (-0.12, 0.0, 0.28))).box("basalt", -2.8, -7.5, -2.8, 5.6, 8.0, 5.6)
    chest.add(Part("ridge_spire_r", (-8.5, -17.5, 1.5), (-0.12, 0.0, -0.28))).box("basalt", -2.8, -7.5, -2.8, 5.6, 8.0, 5.6, True)

    # Overhanging cliff-brow head with split monolith crown & 3 vertical glowing cyan rune slits
    head = chest.add(Part("head", (0.0, -14.0, -7.2), (-0.24, 0.0, 0.0)))
    head.box("basalt", -5.8, -9.5, -5.8, 11.6, 10.0, 10.6)
    head.box("granite", -6.6, -10.8, -7.0, 13.2, 2.8, 4.4)       # cliff brow overhang
    head.box("moss", -6.2, -11.8, -6.0, 12.4, 1.4, 8.6)
    head.box("limestone", -1.4, -15.5, -3.2, 2.8, 5.0, 3.4)      # central crown monolith
    head.box("granite", -5.4, -14.0, -2.4, 2.4, 3.8, 2.8)        # left crown horn
    head.box("granite", 3.0, -14.0, -2.4, 2.4, 3.8, 2.8, True)   # right crown horn
    # Three vertical glowing ice-cyan lantern slits (no human face)
    head.box("rune_cyan", -3.2, -7.4, -6.1, 1.2, 4.2, 0.6)
    head.box("rune_cyan", -0.6, -7.8, -6.1, 1.2, 5.0, 0.6)
    head.box("rune_cyan", 2.0, -7.4, -6.1, 1.2, 4.2, 0.6)

    # Colossal slab-arms and glowing-palm boulder hands
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 15.2, -11.5, -0.5), (-0.18, 0.0, s * -0.10)))
        arm.box("basalt", -4.4, -2.5, -4.6, 8.8, 15.5, 9.2, m)
        arm.box("moss", -4.6, -3.5, -4.8, 9.2, 1.6, 9.6, m)
        fore = arm.add(Part(f"{side}_forearm", (0.0, 13.0, 0.0), (-0.28, 0.0, 0.0)))
        fore.box("granite", -4.8, 0.0, -4.8, 9.6, 15.5, 9.6, m)
        fore.box("limestone", -5.2, 5.5, -5.2, 10.4, 3.2, 10.4, m)
        hand = fore.add(Part(f"{side}_hand", (0.0, 15.0, 0.0), (0.15, 0.0, 0.0)))
        hand.box("basalt", -5.4, 0.0, -5.4, 10.8, 6.2, 10.8, m)
        hand.box("rune_cyan", -2.6, 1.5, -5.7, 5.2, 3.0, 0.7, m)  # glowing palm/knuckle weak-point sigil

    return root


PAL = {
    "basalt":    ((58, 62, 70),    (82, 86, 96),    (36, 38, 44)),
    "granite":   ((106, 108, 114), (134, 136, 142), (72, 74, 80)),
    "limestone": ((176, 174, 166), (206, 204, 196), (132, 130, 122)),
    "moss":      ((64, 98, 54),    (94, 130, 74),   (40, 62, 34)),
    "rune_cyan": ((96, 224, 255),  (196, 248, 255), (42, 148, 196)),
}


KIN_PAL = {   # Claude polish 2026-12-12: kin.paint (layered basalt, granite, moss terraces) instead of flat bands
    "basalt": ("stone", (56, 60, 70), (80, 84, 96), (32, 34, 42)),
    "granite": ("stone", (110, 108, 104), (138, 136, 130), (72, 72, 70)),
    "limestone": ("marble", (182, 178, 166), (210, 206, 194), (134, 130, 120)),
    "moss": ("moss", (66, 100, 54), (96, 132, 74), (40, 62, 34)),
    "rune_cyan": ("glow", (90, 220, 255), (200, 250, 255), (40, 140, 190)),
}


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def paint(root: Part):
    rng = random.Random(2402)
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
                        if b.mat in ("basalt", "granite", "limestone"):
                            band = (y - iv0) % 6
                            c = hi if band == 0 else lo if band == 5 else base
                            if rng.random() < 0.12:
                                c = lerp(c, lo, 0.55)
                        elif b.mat == "moss":
                            c = hi if (x + y * 3) % 3 == 0 else lo if (x * 2 + y) % 5 == 0 else base
                        elif b.mat == "rune_cyan":
                            c = hi if fy < 0.35 else base
                            glow[y, x] = (*c, 255)
                        else:
                            c = lerp(hi, lo, fy * 0.7)
                        c = tuple(max(0, min(255, v + rng.randint(-5, 5))) for v in c)
                        img[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def write_java(root: Part):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/skyridge_colossus.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")


def main():
    root = build()
    used = pack(root, TEX_W, TEX_H)
    print(f"skyridge_colossus uv rows used: {used}/{TEX_H}")
    import kin
    tex, glow = kin.paint(root, KIN_PAL, TEX_W, TEX_H, 1902)
    TEX.parent.mkdir(parents=True, exist_ok=True)
    tex.save(TEX)
    glow.save(GLOW)
    write_java(root)


if __name__ == "__main__":
    main()
