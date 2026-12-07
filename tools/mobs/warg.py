"""Bloodmoon Warg: model, texture and previews (DESIGN-DOCUMENT §22f, §23e).

Run from the repo root:  python tools/mobs/warg.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/WargModel.java (between the GENERATED markers) and
textures/entity/warg.png + warg_eyes.png. Uses the fur/skin painter from houzhan.py with its own palette.

Our own wolf-beast of the Bloodmoon Steppe: bigger than a wolf (about 1.05 blocks at the shoulder and two
blocks long), built heavy in front and lower behind, so the back slopes down to the tail. Rust-brown fur
with a charcoal saddle and a bristling black mane over the neck and shoulders, a long scarred muzzle with
bone-pale fangs that show even with the mouth shut, ears laid back, ember-red eyes, thick forelegs with
pale claws, and a heavy brush tail. Nothing here comes from another game's wolves.
"""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, java_layer, render, world_transforms, point  # noqa: E402
import houzhan  # noqa: E402

TEX_W, TEX_H = 128, 128
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/WargModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/warg.png"
EYES = ROOT / "src/main/resources/assets/projectzero/textures/entity/warg_eyes.png"

TAIL_SEGMENTS = 4

PALETTE = {
    "fur": ((128, 74, 48), (160, 98, 62), (86, 46, 30)),          # rust brown
    "fur_light": ((170, 128, 94), (198, 156, 118), (120, 86, 60)),  # tan throat and belly
    "fur_dark": ((48, 42, 42), (70, 62, 60), (28, 24, 24)),         # charcoal saddle
    "fur_streak": ((34, 28, 30), (58, 46, 46), (18, 14, 16)),       # black mane
    "skin": ((52, 40, 40), (74, 58, 56), (30, 22, 22)),             # nose, lips, pads
    "skin_dark": ((22, 16, 16), (36, 28, 28), (10, 8, 8)),
    "tooth": ((216, 206, 182), (238, 230, 210), (164, 154, 130)),
    "nail": ((196, 186, 160), (226, 218, 196), (128, 118, 98)),     # pale claws
    "eye": ((236, 70, 34), (255, 150, 90), (40, 6, 4)),
}


def build() -> Part:
    root = Part("root")
    chest = root.add(Part("chest", (0, 8.5, -4.0), (-0.08, 0, 0)))
    chest.box("fur", -5.0, -5.5, -6.5, 10, 11, 12)                  # deep chest and shoulders
    chest.box("fur_light", -3.5, 4.0, -6.0, 7, 2.2, 9)              # tan underside
    chest.box("fur_dark", -4.5, -6.2, -4.0, 9, 2, 10)               # charcoal saddle over the withers
    for i, (z, h) in enumerate(((-6.0, 4.5), (-3.0, 4.0), (0.0, 3.2), (3.0, 2.4))):
        mn = chest.add(Part(f"mane_{i}", (0, -5.8, z), (-0.45, 0, 0)))
        mn.box("fur_streak", -3.5 + i * 0.4, -h, -1.2, 7 - i * 0.8, h, 2.6)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        sc = chest.add(Part(f"{side}_ruff", (s * 5.0, -2.0, -5.0), (0, s * -0.3, s * -0.35)))
        sc.box("fur_streak", -0.8, -2.5, -1.2, 1.6, 4.5, 3.6, m)

    loins = chest.add(Part("loins", (0, -1.0, 5.0), (0.16, 0, 0)))
    loins.box("fur", -4.0, -4.0, 0.0, 8, 8.5, 10)
    loins.box("fur_dark", -3.5, -4.6, 0.5, 7, 1.5, 8.5)
    loins.box("fur_light", -2.8, 3.8, 0.5, 5.6, 1.2, 8)

    # forelegs: heavy, straight, big paws
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        up = chest.add(Part(f"{side}_front_leg", (s * 3.6, 2.4, -3.0), (0.08, 0, 0)))
        up.box("fur", -2.1, -1.0, -2.4, 4.2, 7.5, 4.8, m)
        lo = up.add(Part(f"{side}_front_shin", (0, 6.3, 0), (-0.06, 0, 0)))
        lo.box("fur_dark", -1.7, 0, -1.7, 3.4, 5.5, 3.4, m)
        paw = lo.add(Part(f"{side}_front_paw", (0, 5.4, 0), (0, 0, 0)))
        paw.box("fur_dark", -1.9, 0, -2.6, 3.8, 1.7, 4.0, m)
        paw.box("skin", -1.7, 1.2, -2.4, 3.4, 0.5, 3.6, m)
        for c, x in enumerate((-1.6, -0.5, 0.6)):
            paw.box("nail", x, 0.7, -3.4, 0.8, 0.8, 1.0)

    # hind legs: digitigrade, thigh forward, shank back, a long hock
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = loins.add(Part(f"{side}_thigh", (s * 3.2, 1.0, 7.0), (0.35, 0, 0)))
        th.box("fur", -1.8, -1.5, -2.6, 3.6, 7.0, 5.2, m)
        sh = th.add(Part(f"{side}_shank", (0, 5.3, 0.6), (-0.9, 0, 0)))
        sh.box("fur", -1.5, 0, -1.6, 3.0, 5.0, 3.2, m)
        hk = sh.add(Part(f"{side}_hock", (0, 4.6, 0.0), (0.68, 0, 0)))
        hk.box("fur_dark", -1.1, 0, -1.1, 2.2, 5.6, 2.2, m)
        paw = hk.add(Part(f"{side}_hind_paw", (0, 5.4, 0), (-0.12, 0, 0)))
        paw.box("fur_dark", -1.6, 0, -2.6, 3.2, 1.5, 3.6, m)
        for x in (-1.3, -0.4, 0.5):
            paw.box("nail", x, 0.6, -3.3, 0.7, 0.7, 0.9)

    # neck and head, carried low and forward
    neck = chest.add(Part("neck", (0, -2.0, -6.0), (0.35, 0, 0)))
    neck.box("fur", -3.4, -3.4, -6.0, 6.8, 6.8, 7.0)
    neck.box("fur_light", -2.6, 2.6, -5.6, 5.2, 1.6, 6.0)
    neck.add(Part("neck_mane", (0, -3.2, -2.5), (-0.5, 0, 0))).box("fur_streak", -2.6, -3.4, -2.5, 5.2, 3.4, 5.0)
    head = neck.add(Part("head", (0, 0.0, -5.5), (-0.32, 0, 0)))
    head.box("fur", -3.4, -3.2, -5.6, 6.8, 6.0, 6.2)                # skull
    head.box("fur_dark", -3.6, -3.8, -5.9, 7.2, 1.4, 3.0)          # heavy brow
    head.box("fur", -1.9, -1.6, -11.4, 3.8, 3.0, 6.0)               # long muzzle
    head.box("fur_dark", -1.6, -1.9, -11.0, 3.2, 0.6, 5.0)          # dark bridge of the nose
    head.box("skin_dark", -1.2, -1.8, -12.1, 2.4, 1.6, 1.0)         # nose
    head.box("skin", -2.0, 1.0, -11.3, 4.0, 0.6, 5.6)               # upper lip
    head.box("tooth", -1.8, 1.2, -10.9, 0.6, 1.4, 0.6)              # fangs showing past the lip
    head.box("tooth", 1.2, 1.2, -10.9, 0.6, 1.4, 0.6, True)
    head.box("eye", -3.45, -2.4, -5.2, 0.2, 0.9, 1.4)
    head.box("eye", 3.25, -2.4, -5.2, 0.2, 0.9, 1.4, True)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        ear = head.add(Part(f"{side}_ear", (s * 2.2, -3.0, -1.6), (0.75, 0, s * 0.25)))   # laid back
        ear.box("fur_dark", -1.0, -3.2, -0.6, 2.0, 3.2, 1.2, m)
        ck = head.add(Part(f"{side}_cheek", (s * 3.2, 0.0, -2.2), (0, s * -0.4, 0)))
        ck.box("fur_streak", -0.6, -1.4, -0.8, 1.2, 3.0, 2.8, m)
    jaw = head.add(Part("jaw", (0, 1.6, -5.0), (0.0, 0, 0)))
    jaw.box("fur", -1.7, 0, -6.0, 3.4, 1.4, 6.0)
    jaw.box("fur_light", -2.2, 1.0, -4.0, 4.4, 1.2, 4.6)
    jaw.box("tooth", -1.5, -0.6, -5.8, 0.5, 0.7, 0.5)
    jaw.box("tooth", 1.0, -0.6, -5.8, 0.5, 0.7, 0.5, True)

    seg, pivot = loins, (0, -2.6, 9.6)
    rest = (-0.65, -0.25, -0.15, -0.10)
    dims = ((2.8, 6.0), (3.4, 5.5), (3.6, 5.0), (3.0, 4.5))
    for k in range(TAIL_SEGMENTS):
        w, ln = dims[k]
        t = seg.add(Part(f"tail{k + 1}", pivot, (rest[k], 0, 0)))
        t.box("fur_dark" if k < 3 else "fur_streak", -w / 2, -w / 2, 0, w, w, ln)
        seg, pivot = t, (0, 0, ln - 0.4)
    return root


def write_java(root):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/warg.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src)


def main():
    root = build()
    print("uv rows used", pack(root, TEX_W, TEX_H))
    houzhan.TEX_W, houzhan.TEX_H = TEX_W, TEX_H
    houzhan.PAL.update(PALETTE)
    houzhan.MOSS = (36, 28, 28)            # the painter's odd-streak tint: near-black flecks instead of moss
    tex, eyes = houzhan.paint(root)
    tex.save(TEX)
    eyes.save(EYES)
    write_java(root)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, {})
        for nm, loc in (("left_front_paw", (0, 1.7, 0)), ("left_hind_paw", (0, 1.5, 0)), ("chest", (0, -6.2, 0))):
            print(nm, "y =", round(point(tr, nm, loc)[1], 2))
        for name, view in (("front", (35, 12)), ("side", (90, 4)), ("back", (215, 15))):
            render(root, tex, {}, view=view, size=(800, 700), scale=13.0,
                   center=np.array([0, 14, 2], float)).save(out / f"warg_{name}.png")


if __name__ == "__main__":
    main()
