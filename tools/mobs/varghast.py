"""Varghast, the Unchained Wolf: the Bloodmoon Steppe world boss (DESIGN-DOCUMENT.md §22c, §17d).

Run from the repo root:  python tools/mobs/varghast.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/VarghastModel.java (between the GENERATED markers),
textures/entity/varghast.png and textures/entity/varghast_glow.png (lit parts only, RenderType.eyes),
and textures/entity/varghast_chain.png (the giant chain links drawn by VarghastRenderer).

Our own design (AGENTS.md §3): a colossal wolf corrupted by an old dungeon break. Black-red fur with a
blood-red ruff, thornwood spikes growing out through its back and flanks with glowing red tips, red rift
veins under the fur, iron cuffs still locked on its forelegs and an iron collar. The left eye burns
moon-white; the right is a healed scar. Long legs and a deep chest, a heavy tail.
Drawn at 5.5x in VarghastRenderer: about 10 blocks at the shoulder, ~20 blocks nose to tail.
"""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the beast painter)
from mobmodel import Part, pack, java_layer, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/VarghastModel.java"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

beasts.MATS.update({
    "vg_fur": ((40, 26, 28), (68, 42, 42), (20, 12, 14), "fur", False),
    "vg_fur_red": ((104, 26, 28), (146, 48, 42), (60, 14, 18), "fur", False),
    "vg_belly": ((56, 36, 36), (80, 52, 50), (32, 20, 22), "fur", False),
    "vg_thorn": ((46, 32, 26), (72, 52, 38), (24, 16, 12), "grain", False),
    "vg_thorn_tip": ((206, 42, 40), (255, 128, 104), (128, 18, 22), "rift", True),
    "vg_vein": ((196, 34, 38), (255, 110, 96), (120, 14, 20), "rift", True),
    "vg_iron": ((76, 76, 82), (112, 112, 120), (42, 42, 48), "plate", False),
    "vg_rust": ((112, 62, 40), (146, 88, 56), (70, 36, 22), "plate", False),
    "vg_bone": ((218, 208, 184), (240, 234, 216), (150, 140, 118), "smooth", False),
    "vg_eye": ((226, 234, 255), (255, 255, 255), (168, 178, 210), "eye", True),
    "vg_ember": ((255, 74, 44), (255, 156, 96), (150, 24, 20), "eye", True),
    "vg_socket": ((14, 8, 10), (24, 14, 16), (8, 5, 6), "smooth", False),
    "vg_scar": ((92, 44, 46), (118, 64, 62), (60, 26, 30), "skin", False),
    "vg_nose": ((22, 16, 18), (40, 32, 34), (10, 8, 8), "smooth", False),
    "vg_mouth": ((92, 30, 36), (124, 52, 56), (58, 16, 22), "skin", False),
})


def thorn(parent: Part, name: str, pivot, rot, h: float, w: float = 1.6):
    t = parent.add(Part(name, pivot, rot))
    t.box("vg_thorn", -w / 2, -h, -w / 2, w, h, w)
    t.box("vg_thorn_tip", -w * 0.3, -h - 1.6, -w * 0.3, w * 0.6, 1.8, w * 0.6)
    return t


def build() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 1.0, 0), (0, 0, 0)))
    body.box("vg_fur", -7, -6, -16, 14, 13, 16)                         # deep chest
    body.box("vg_belly", -5.5, -4, -1, 11, 10, 9)                       # waist
    body.box("vg_fur", -6.5, -5, 7, 13, 11, 11)                         # haunch
    body.box("vg_fur_red", -8.5, -9.5, -18, 17, 8, 13)                  # blood-red ruff over the shoulders
    body.box("vg_fur_red", -6, -7.5, -6, 12, 3, 8)                      # ruff running down the back
    body.box("vg_belly", -6.2, 5.0, -15.5, 12.4, 3, 12)                 # chest underside
    body.box("vg_vein", -7.15, -3, -12, 0.3, 1.0, 9)                    # rift veins under the fur
    body.box("vg_vein", 6.85, -1, -10, 0.3, 1.0, 7, True)
    body.box("vg_vein", -6.65, -2, 9, 0.3, 1.0, 6)
    body.box("vg_vein", 6.35, 0, 10, 0.3, 1.0, 5, True)
    body.box("vg_scar", 6.9, -4, -6, 0.3, 5.5, 1.0, True)               # old claw scars
    body.box("vg_scar", 6.9, -3, -4, 0.3, 5.5, 1.0, True)
    # thornwood growing out through the back and flanks
    for i, (z, h, rx) in enumerate(((-14, 7.5, -0.35), (-10, 9.0, -0.5), (-6, 6.5, -0.6), (0, 5.0, -0.7), (6, 4.0, -0.8))):
        thorn(body, f"spine{i}", (0, -9.0 if z < -4 else -6.0, z), (rx, 0, 0), h, 2.0 if i < 3 else 1.6)
    for s, side in ((1, "left"), (-1, "right")):
        thorn(body, f"{side}_flank_thorn0", (s * 6.8, -3, -9), (0, 0, s * 1.15), 4.5)
        thorn(body, f"{side}_flank_thorn1", (s * 6.2, -2, 11), (-0.3, 0, s * 1.25), 3.5, 1.4)

    neck = body.add(Part("neck", (0, -2.5, -15.0), (-0.35, 0, 0)))
    neck.box("vg_fur", -5, -5, -8, 10, 10, 9)
    neck.box("vg_fur_red", -6.5, -6.5, -6, 13, 7, 7)                     # ruff round the neck
    neck.box("vg_iron", -5.6, -5.4, -4.8, 11.2, 11.2, 2.4)              # iron collar
    neck.box("vg_rust", -1.5, 5.6, -5.0, 3, 2.4, 2.8)                   # collar ring
    head = neck.add(Part("head", (0, -0.5, -7.0), (0.35, 0, 0)))
    head.box("vg_fur", -6, -5.5, -10, 12, 10, 10)                       # skull
    head.box("vg_fur", -3.6, -2.0, -18.5, 7.2, 5.5, 9)                   # long muzzle
    head.box("vg_nose", -1.6, -2.4, -19.0, 3.2, 2.0, 1.4)               # nose
    head.box("vg_bone", -3.3, 3.2, -18.0, 1.0, 1.6, 1.0)                # upper fangs
    head.box("vg_bone", 2.3, 3.2, -18.0, 1.0, 1.6, 1.0, True)
    head.box("vg_bone", -3.2, 3.2, -15.0, 6.4, 0.8, 4.5)               # upper teeth row
    head.box("vg_eye", -6.05, -3.6, -9.6, 0.3, 1.4, 2.6)                # moon-white left eye
    head.box("vg_scar", 5.75, -4.2, -10.2, 0.3, 2.6, 0.9, True)          # scarred right eye
    head.box("vg_scar", 5.75, -3.4, -9.4, 0.3, 0.8, 2.6, True)
    # eyes on the front of the skull, above the muzzle, under slanting brows
    for s, side in ((1, "left"), (-1, "right")):
        eye = head.add(Part(f"{side}_eye", (s * 3.7, -2.9, -10.0), (0, s * -0.30, s * -0.28)))
        eye.box("vg_socket", -1.8, -1.0, -0.4, 3.6, 2.2, 0.8, s > 0)
        if s < 0:
            eye.box("vg_eye", -1.35, -0.5, -0.7, 2.7, 1.3, 0.5)
            eye.box("vg_socket", -0.1, -0.5, -0.8, 0.4, 1.3, 0.3)
        else:
            eye.box("vg_ember", -1.25, -0.1, -0.65, 2.5, 0.7, 0.4)
        brow = head.add(Part(f"{side}_brow", (s * 3.4, -4.3, -10.4), (0.1, s * -0.2, s * -0.34)))
        brow.box("vg_fur", -2.8, -0.9, -1.0, 5.2, 1.5, 2.2, s > 0)
    head.box("vg_vein", -0.4, -5.65, -10, 0.8, 0.3, 8)                  # rift vein over the skull
    for side, s in (("left", 1), ("right", -1)):
        ear = head.add(Part(f"{side}_ear", (s * 3.6, -5.0, -3.0), (-0.15, 0, s * 0.2)))
        ear.box("vg_fur", -1.8, -6, -1.2, 3.6, 6, 2.4, side == "right")
        ear.box("vg_fur_red", -1.0, -5, -1.35, 2.0, 4, 0.3, side == "right")
    jaw = head.add(Part("jaw", (0, 3.4, -9.5), (0, 0, 0)))
    jaw.box("vg_fur", -3.2, 0, -8.8, 6.4, 2.6, 9)
    jaw.box("vg_mouth", -2.7, -0.3, -8.4, 5.4, 0.4, 8)
    jaw.box("vg_bone", -2.9, -1.5, -8.4, 1.0, 1.5, 1.0)                 # lower fangs
    jaw.box("vg_bone", 1.9, -1.5, -8.4, 1.0, 1.5, 1.0, True)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = body.add(Part(f"{side}_arm", (s * 5.0, 1.0, -10.0), (0.38, 0, 0)))
        arm.box("vg_fur", -2.8, -2, -3.2, 5.6, 12.5, 6.4, m)
        fore = arm.add(Part(f"{side}_forearm", (0, 10.0, 0.3), (-0.62, 0, 0)))
        fore.box("vg_fur", -2.2, -0.5, -2.2, 4.4, 10, 4.4, m)
        fore.box("vg_iron", -2.8, 2.2, -2.8, 5.6, 3.0, 5.6, m)          # iron cuff
        fore.box("vg_rust", -0.7, 3.0, -3.3, 1.4, 1.4, 0.6, m)
        paw = fore.add(Part(f"{side}_paw", (0, 9.5, 0), (0.24, 0, 0)))
        paw.box("vg_fur", -2.8, 0, -4.2, 5.6, 2.5, 6, m)
        paw.box("vg_bone", -2.4, 1.4, -5.0, 1.0, 1.1, 1.0, m)          # claws
        paw.box("vg_bone", -0.5, 1.4, -5.0, 1.0, 1.1, 1.0, m)
        paw.box("vg_bone", 1.4, 1.4, -5.0, 1.0, 1.1, 1.0, m)
        stub = fore.add(Part(f"{side}_chain_stub", (0, 5.2, -2.8), (0.2, 0, 0)))
        stub.box("vg_iron", -0.8, 0, -0.8, 1.6, 2.6, 1.6, m)             # broken links hanging off the cuff
        stub.box("vg_rust", -0.6, 2.4, -0.6, 1.2, 2.2, 1.2, m)
        thigh = body.add(Part(f"{side}_leg", (s * 4.8, 1.0, 12.0), (-0.42, 0, 0)))
        thigh.box("vg_fur", -3, -2, -3.5, 6, 11, 7, m)
        shank = thigh.add(Part(f"{side}_shank", (0, 8.6, 0), (0.95, 0, 0)))
        shank.box("vg_fur", -2, -0.5, -2, 4, 9, 4, m)
        foot = shank.add(Part(f"{side}_foot", (0, 7.6, 0), (-0.53, 0, 0)))
        foot.box("vg_fur", -1.7, -1, -1.4, 3.4, 5.6, 2.8, m)
        foot.box("vg_fur", -2.6, 4.2, -3.8, 5.2, 2.8, 5.5, m)
        foot.box("vg_bone", -2.2, 6.0, -4.5, 1.0, 1.0, 1.0, m)
        foot.box("vg_bone", 1.2, 6.0, -4.5, 1.0, 1.0, 1.0, m)

    t1 = body.add(Part("tail1", (0, -3.0, 17.5), (-0.75, 0, 0)))
    t1.box("vg_fur", -2.6, -2.6, 0, 5.2, 5.2, 8)
    thorn(t1, "tail_thorn", (0, -2.4, 4), (1.0, 0, 0), 2.8, 1.2)
    t2 = t1.add(Part("tail2", (0, 0, 7.5), (-0.3, 0, 0)))
    t2.box("vg_fur", -2.3, -2.3, 0, 4.6, 4.6, 8)
    t3 = t2.add(Part("tail3", (0, 0, 7.5), (0.15, 0, 0)))
    t3.box("vg_fur_red", -1.9, -1.9, 0, 3.8, 3.8, 6.5)
    return root


def chain_texture() -> Image.Image:
    """16x32 tile: two giant forged links (one face-on, one edge-on), tiled along each chain."""
    w, h = 16, 32
    img = np.zeros((h, w, 4), np.uint8)
    iron, hi, lo, rust = (78, 78, 86), (132, 132, 140), (36, 36, 42), (118, 66, 40)
    for y in range(h):
        for x in range(w):
            c = None
            if y < 18:      # face-on link: an oval ring
                dx, dy = (x - 7.5) / 6.5, (y - 8.5) / 8.0
                r = dx * dx + dy * dy
                if 0.45 <= r <= 1.0:
                    c = hi if (dy < -0.3 and r < 0.75) else iron if r < 0.85 else lo
            else:           # edge-on link: a thick bar
                if 5 <= x <= 10 and 16 <= y <= 31:
                    c = hi if x == 6 else lo if x == 10 else iron
            if c is not None:
                if (x * 7 + y * 3) % 11 == 0:
                    c = rust
                img[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 256, 128
    used = pack(root, tw, th)
    tex, glow = beasts.paint(root, tw, th, 9113)
    tex.save(TEX_DIR / "varghast.png")
    glow.save(TEX_DIR / "varghast_glow.png")
    chain_texture().save(TEX_DIR / "varghast_chain.png")
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/varghast.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")
    print(f"varghast: uv rows {used}/{th}")
    if preview:
        for name, view in (("front", (35, 15)), ("side", (90, 5)), ("back", (215, 20)), ("top", (60, 50))):
            render(root, tex, {}, view=view, size=(900, 640), scale=7.0,
                   center=np.array([0, 4, 0], float)).save(preview / f"varghast_{name}.png")
        for name, view in (("face", (0, 4)), ("face34", (38, 8))):
            render(root, tex, {}, view=view, size=(900, 640), scale=17.0,
                   center=np.array([0, -3, -26], float), ground=False).save(preview / f"varghast_{name}.png")


if __name__ == "__main__":
    main()
