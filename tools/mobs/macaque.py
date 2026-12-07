"""Mist Macaque: model, texture and previews (DESIGN-DOCUMENT §22c, §23e).

Run from the repo root:  python tools/mobs/macaque.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/MistMacaqueModel.java (between the GENERATED markers) and
textures/entity/mist_macaque.png. Shares the painter with houzhan.py so the troop reads as the Ape King's kin.

A small grey monkey of the Sky Pillars, about 0.6 blocks at the shoulder on all fours and 0.95 when it
rises up: a slate-grey back fading to pale grey, a bare dusky face with a short muzzle and big amber eyes,
a pale ruff round the face, long thin limbs, and a tail longer than its body that it holds in a hook.
No stone and no circlet: those belong to Houzhan alone.
"""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, java_layer, render, world_transforms, point  # noqa: E402
import houzhan  # noqa: E402

TEX_W, TEX_H = 128, 64
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/MistMacaqueModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/mist_macaque.png"
EYES = ROOT / "src/main/resources/assets/projectzero/textures/entity/mist_macaque_eyes.png"

BODY_PITCH = 1.15     # the torso is nearly level on all fours (MistMacaqueModel.BODY_PITCH)
TAIL_SEGMENTS = 5


def build() -> Part:
    root = Part("root")
    hips = root.add(Part("hips", (0, 14.0, 3.5), (0, 0, 0)))
    hips.box("fur_dark", -2.2, -2.0, -2.0, 4.4, 4.0, 4.0)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = hips.add(Part(f"{side}_thigh", (s * 1.8, 0.8, 0.0), (-0.45, 0, 0)))
        th.box("fur", -1.1, -0.6, -1.2, 2.2, 5.2, 2.4, m)
        sh = th.add(Part(f"{side}_shin", (0, 4.6, 0.2), (0.95, 0, 0)))
        sh.box("fur", -0.9, 0, -0.9, 1.8, 4.6, 1.8, m)
        ft = sh.add(Part(f"{side}_foot", (0, 4.4, 0), (-0.5, 0, 0)))
        ft.box("skin", -1.0, 0, -3.2, 2.0, 1.0, 3.8, m)

    torso = hips.add(Part("torso", (0, -1.0, -1.0), (BODY_PITCH, 0, 0)))
    torso.box("fur_dark", -2.6, -9.0, -2.2, 5.2, 9.0, 4.6)
    torso.box("fur_light", -2.0, -8.5, -2.6, 4.0, 8.0, 0.6)          # pale belly
    torso.box("fur_streak", -2.0, -9.1, 2.0, 4.0, 7.5, 0.8)          # a mossy stripe down the back
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = torso.add(Part(f"{side}_arm", (s * 2.5, -7.9, 0.0), (-BODY_PITCH + 0.05, 0, 0)))
        arm.box("fur", -1.0, -0.5, -1.1, 2.0, 6.6, 2.2, m)
        fa = arm.add(Part(f"{side}_forearm", (0, 6.2, 0), (-0.1, 0, 0)))
        fa.box("fur", -0.85, 0, -0.9, 1.7, 6.0, 1.8, m)
        hd = fa.add(Part(f"{side}_hand", (0, 5.8, 0), (0.1, 0, 0)))
        hd.box("skin", -0.9, 0, -1.6, 1.8, 1.0, 2.6, m)

    neck = torso.add(Part("neck", (0, -8.9, -0.5), (-BODY_PITCH * 0.6, 0, 0)))
    head = neck.add(Part("head", (0, -0.8, -0.8), (-BODY_PITCH * 0.4, 0, 0)))
    head.box("fur", -2.2, -4.2, -2.4, 4.4, 4.2, 4.0)                 # round skull
    head.box("skin", -1.7, -3.4, -2.8, 3.4, 2.8, 0.5)                # bare face
    head.box("skin", -1.2, -1.6, -4.2, 2.4, 1.6, 1.5)                # short muzzle
    head.box("skin_dark", -0.7, -1.6, -4.3, 1.4, 0.5, 0.2)
    head.box("eye", -1.5, -3.0, -2.9, 1.1, 0.8, 0.2)
    head.box("eye", 0.4, -3.0, -2.9, 1.1, 0.8, 0.2, True)
    head.box("skin_dark", -2.0, -3.6, -3.0, 4.0, 0.6, 0.8)           # brow
    ruff = head.add(Part("ruff", (0, -1.8, -1.0), (0, 0, 0)))
    ruff.box("fur_light", -3.0, -2.6, -1.4, 0.9, 3.6, 2.4)          # pale cheek tufts framing the face
    ruff.box("fur_light", 2.1, -2.6, -1.4, 0.9, 3.6, 2.4, True)
    ruff.box("fur_light", -1.6, 0.0, -2.0, 3.2, 1.2, 2.0)           # chin tuft
    for side, s in (("left", 1), ("right", -1)):
        head.add(Part(f"{side}_ear", (s * 2.3, -2.8, 0.0), (0, s * 0.3, 0))).box(
            "skin", -0.3, -0.8, -0.6, 0.6, 1.4, 1.2, side == "right")
    jaw = head.add(Part("jaw", (0, -0.2, -2.4), (0, 0, 0)))
    jaw.box("skin", -1.0, 0, -1.6, 2.0, 0.7, 1.8)

    seg, pivot = hips, (0, -1.0, 1.8)
    rest = (0.55, 0.25, 0.15, -0.20, -0.55)
    for k in range(TAIL_SEGMENTS):
        w = 1.2 - k * 0.12
        t = seg.add(Part(f"tail{k + 1}", pivot, (rest[k], 0, 0)))
        t.box("fur_dark" if k % 2 == 0 else "fur", -w / 2, -w / 2, 0, w, w, 4.2)
        seg, pivot = t, (0, 0, 4.0)
    seg.add(Part("tail_tip", (0, 0, 3.8), (-0.4, 0, 0))).box("fur_light", -0.6, -0.6, 0, 1.2, 1.2, 2.2)
    return root


def write_java(root):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/macaque.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src)


def main():
    root = build()
    print("uv rows used", pack(root, TEX_W, TEX_H))
    houzhan.TEX_W, houzhan.TEX_H = TEX_W, TEX_H        # the painter sizes its canvas from these
    houzhan.PAL["fur_dark"] = ((104, 108, 110), (132, 136, 138), (72, 76, 80))
    houzhan.PAL["skin"] = ((96, 82, 86), (122, 106, 108), (64, 54, 58))
    tex, eyes = houzhan.paint(root)
    tex.save(TEX)
    eyes.save(EYES)
    write_java(root)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, {})
        for nm, loc in (("left_foot", (0, 1.0, -1)), ("left_hand", (0, 1.0, 0)), ("head", (0, -4.2, 0))):
            print(nm, "y =", round(point(tr, nm, loc)[1], 2))
        for name, view in (("front", (30, 10)), ("side", (90, 4))):
            render(root, tex, {}, view=view, size=(700, 700), scale=22.0,
                   center=np.array([0, 16, 0], float)).save(out / f"macaque_{name}.png")


if __name__ == "__main__":
    main()
