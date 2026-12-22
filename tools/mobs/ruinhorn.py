"""Ruinhorn, the Gatebreaker: the A/S gate boss. Model, texture, glow layer and previews.

Run from the repo root:  python tools/mobs/ruinhorn.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/RuinhornModel.java (between the GENERATED markers),
textures/entity/ruinhorn.png and textures/entity/ruinhorn_glow.png (lit parts only, RenderType.eyes).

Our own design (AGENTS.md §3): a four-legged rift beast that shoulders gates open from the inside.
Front-heavy like a bull gorilla: thick forelegs that knuckle-walk, short hind legs. Its back and brow are
plated with slabs of broken gate stone (basalt grey, pale edges) cracked by glowing violet rift seams.
The head is a battering ram: a stone brow plate with two forward-swept horns and a crystal crown horn.
A three-segment tail ends in a stone club bound by a rift ring. Eyes burn violet.
Drawn at 3.4x in RuinhornRenderer: about 6.6 blocks at the shoulder hump, the horn crown to ~8.
"""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the beast painter)
from mobmodel import Part, pack, java_layer, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/RuinhornModel.java"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

beasts.MATS.update({
    "rh_hide": ((58, 52, 60), (84, 76, 86), (34, 30, 38), "skin", False),
    "rh_stone": ((92, 90, 100), (128, 126, 138), (54, 52, 62), "plate", False),
    "rh_stone_dark": ((66, 63, 74), (92, 88, 100), (40, 38, 46), "plate", False),
    "rh_seam": ((170, 96, 255), (232, 200, 255), (104, 46, 190), "rift", True),
    "rh_crystal": ((182, 92, 236), (236, 186, 255), (110, 50, 170), "crystal", True),
    "rh_horn": ((196, 188, 172), (226, 220, 204), (138, 130, 116), "bands", False),
    "rh_knuckle": ((42, 38, 44), (68, 62, 70), (24, 22, 26), "smooth", False),
    "rh_eye": ((240, 176, 255), (255, 236, 255), (150, 80, 210), "eye", True),
    "rh_mouth": ((96, 40, 52), (126, 60, 70), (60, 22, 30), "skin", False),
})


def build() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 3.0, 0), (-0.05, 0, 0)))
    body.box("rh_hide", -8.5, -6, -12, 17, 12, 22)                    # barrel
    body.box("rh_stone", -10.5, -11.5, -14.5, 21, 10.5, 12)            # gate-stone shoulder hump
    body.box("rh_stone_dark", -8, -8.2, -3, 16, 3, 8)                  # mid-back slabs
    body.box("rh_stone", -8.5, -7.5, 5, 17, 4.5, 5.5)                  # haunch slab
    body.box("rh_seam", -0.8, -12.2, -14, 1.6, 0.8, 10.5)               # rift crack over the hump
    body.box("rh_seam", -0.6, -8.9, -3, 1.2, 0.8, 13)                  # ...running down the spine
    for s, m in ((1, False), (-1, True)):
        x = -10.25 if s < 0 else 9.95
        body.box("rh_seam", x, -8, -12.5, 0.3, 1.0, 6, m)              # flank seams breaking the slabs
        body.box("rh_seam", x, -5, -7.5, 0.3, 3.0, 1.0, m)
        body.box("rh_seam", x + (0.0 if s < 0 else -1.4), -3, 2, 0.3, 1.0, 5, m)
    for i, (z, h) in enumerate(((-12.5, 6.5), (-8.5, 8.0), (-4.5, 5.5))):
        sp = body.add(Part(f"spine{i}", (0, -11.5 if i < 2 else -8.5, z), (-0.45 - i * 0.05, 0, 0)))
        sp.box("rh_crystal", -1.2, -h, -1.2, 2.4, h, 2.4)

    head = body.add(Part("head", (0, -2.0, -14.0), (0.15, 0, 0)))
    head.box("rh_hide", -6.5, -5.5, -11, 13, 11, 11)                    # skull
    head.box("rh_stone", -7.5, -8, -13.5, 15, 7.5, 9)                   # battering-ram brow plate
    head.box("rh_seam", -3, -8.1, -13.6, 0.8, 5.5, 0.3)                  # cracks across the brow
    head.box("rh_seam", 1.6, -6.9, -13.6, 0.8, 4, 0.3)
    head.box("rh_hide", -4.5, -1, -14.5, 9, 6, 4)                      # muzzle
    head.box("rh_knuckle", -3.2, 0.2, -14.7, 1.6, 1.2, 0.3)            # nostrils
    head.box("rh_knuckle", 1.6, 0.2, -14.7, 1.6, 1.2, 0.3, True)
    head.box("rh_eye", -6.6, -2.4, -8.8, 0.3, 1.4, 2.2)
    head.box("rh_eye", 6.3, -2.4, -8.8, 0.3, 1.4, 2.2, True)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        hn = head.add(Part(f"{side}_horn", (s * 5.2, -6.5, -9.0), (0.95, s * -0.35, s * 0.3)))
        hn.box("rh_horn", -2.1, -10, -2.1, 4.2, 10.2, 4.2, m)
        tip = hn.add(Part(f"{side}_horn_tip", (0, -9.6, 0), (0.55, 0, s * 0.1)))
        tip.box("rh_horn", -1.4, -8, -1.4, 2.8, 8.2, 2.8, m)
    crown = head.add(Part("crown_horn", (0, -7.2, -7.0), (0.45, 0, 0)))
    crown.box("rh_stone_dark", -1.5, -5, -1.5, 3, 5.2, 3)
    ct = crown.add(Part("crown_tip", (0, -4.8, 0), (0.25, 0, 0)))
    ct.box("rh_crystal", -1.0, -4.5, -1.0, 2.0, 4.6, 2.0)
    jaw = head.add(Part("jaw", (0, 4.6, -4.0), (0, 0, 0)))
    jaw.box("rh_hide", -4.2, 0, -10.2, 8.4, 2.6, 10)
    jaw.box("rh_mouth", -3.6, -0.3, -9.8, 7.2, 0.4, 8.5)
    jaw.box("rh_horn", -3.8, -1.4, -10.0, 1.2, 1.4, 1.2)               # lower tusks
    jaw.box("rh_horn", 2.6, -1.4, -10.0, 1.2, 1.4, 1.2, True)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = body.add(Part(f"{side}_arm", (s * 9.0, 1.0, -9.0), (0, 0, 0)))
        arm.box("rh_hide", -4, -2, -4, 8, 12.5, 8, m)
        arm.box("rh_stone", -4.8, -3.5, -4.8, 9.6, 6, 9.6, m)        # shoulder slab
        arm.box("rh_seam", s * 4.75 - 0.15, -3.0, -1.0, 0.3, 4.0, 1.0, m)
        fore = arm.add(Part(f"{side}_forearm", (0, 10.0, 0), (0, 0, 0)))
        fore.box("rh_hide", -3.5, -0.5, -3.5, 7, 9, 7, m)
        fore.box("rh_stone_dark", -3.9, 1.0, -4.1, 7.8, 3.0, 1.2, m)   # shin guard
        fore.box("rh_knuckle", -4.2, 8.0, -5.0, 8.4, 2.0, 8.4, m)      # knuckles it walks on
        thigh = body.add(Part(f"{side}_leg", (s * 7.5, 3.0, 7.0), (0, 0, 0)))
        thigh.box("rh_hide", -3.0, -1, -3.0, 6, 9.5, 6, m)
        thigh.box("rh_stone_dark", -3.5, -1.8, -3.5, 7, 3.6, 7, m)
        shin = thigh.add(Part(f"{side}_shin", (0, 8.0, 0), (0, 0, 0)))
        shin.box("rh_hide", -2.5, -0.5, -2.5, 5, 9.5, 5, m)
        shin.box("rh_knuckle", -3.0, 8.5, -3.8, 6, 1.5, 6.6, m)

    t1 = body.add(Part("tail1", (0, -3.0, 10.0), (-0.45, 0, 0)))
    t1.box("rh_hide", -2.6, -2.6, 0, 5.2, 5.2, 6.2)
    t1.box("rh_stone_dark", -2.2, -3.2, 0.6, 4.4, 0.8, 4.8)
    t2 = t1.add(Part("tail2", (0, 0, 5.6), (-0.25, 0, 0)))
    t2.box("rh_hide", -2.0, -2.0, 0, 4.0, 4.0, 6.0)
    t2.box("rh_seam", -0.5, -2.4, 1, 1.0, 0.5, 4)
    t3 = t2.add(Part("tail3", (0, 0, 5.6), (-0.15, 0, 0)))
    t3.box("rh_hide", -1.6, -1.6, 0, 3.2, 3.2, 5.0)
    club = t3.add(Part("tail_club", (0, 0, 4.6), (0, 0, 0)))
    club.box("rh_stone", -3.2, -3.2, 0, 6.4, 6.4, 5.6)
    club.box("rh_seam", -3.45, -3.45, 2.2, 6.9, 6.9, 1.0)              # rift ring binding the club
    club.box("rh_stone_dark", -1.0, -4.4, 1.0, 2.0, 1.4, 3.0)          # knob
    return root


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 256, 128
    used = pack(root, tw, th)
    tex, glow = beasts.paint(root, tw, th, 7301)
    tex.save(TEX_DIR / "ruinhorn.png")
    glow.save(TEX_DIR / "ruinhorn_glow.png")
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/ruinhorn.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")
    print(f"ruinhorn: uv rows {used}/{th}")
    if preview:
        for name, view in (("front", (35, 15)), ("side", (90, 5)), ("back", (215, 20)), ("top", (60, 50))):
            render(root, tex, {}, view=view, size=(800, 640), scale=9.0,
                   center=np.array([0, 6, 0], float)).save(preview / f"ruinhorn_{name}.png")


if __name__ == "__main__":
    main()
