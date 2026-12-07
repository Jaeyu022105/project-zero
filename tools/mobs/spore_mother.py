"""The Spore Mother: model, texture and previews (DESIGN-DOCUMENT §22d Capwood lord, §23e).

Run from the repo root:  python tools/mobs/spore_mother.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/SporeMotherModel.java (between the GENERATED markers) and
textures/entity/spore_mother.png + spore_mother_glow.png.

Our own fungal matriarch, about 2.85 blocks tall: she creeps on a skirt of six root legs. A thick pale
stalk veined in violet rises from them, split down the front by a vertical maw ringed with fleshy hooks.
Over it hangs a wide three-tier cap, deep umber and violet, dusted with pale scales and pocked with
pores that glow sickly teal when she breathes out spores; cream gills fringe its underside. Four long
jointed tendrils hang from under the cap and writhe; four bud sacs swell on the stalk and hatch Snapjaws.
Not a vanilla mushroom recoloured: the silhouette is a hunched, lop-sided cap on a walking root mass.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

TEX_W, TEX_H = 256, 128
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/SporeMotherModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/spore_mother.png"
GLOW = ROOT / "src/main/resources/assets/projectzero/textures/entity/spore_mother_glow.png"

TENDRILS = 4
TENDRIL_SEGMENTS = 5
ROOT_LEGS = 6


def build() -> Part:
    root = Part("root")
    base = root.add(Part("base", (0, 21.0, 0), (0, 0, 0)))
    base.box("root", -8.0, -3.0, -8.0, 16, 4, 16)                 # the root mass she sits in
    base.box("root_dark", -6.0, 1.0, -6.0, 12, 1.5, 12)
    for i in range(ROOT_LEGS):
        a = (i + 0.5) / ROOT_LEGS * 2 * math.pi
        x, z = math.sin(a) * 7.0, math.cos(a) * 7.0
        leg = base.add(Part(f"root_leg_{i}", (x, -0.5, z), (0.0, a, 0.0)))
        up = leg.add(Part(f"root_leg_{i}_upper", (0, 0, 0), (-0.22, 0, 0)))   # splays outward (+z local) and down
        up.box("root", -1.6, -1.2, 0, 3.2, 2.6, 6.0)
        lo = up.add(Part(f"root_leg_{i}_lower", (0, 0, 5.6), (-0.35, 0, 0)))
        lo.box("root_dark", -1.1, -0.9, 0, 2.2, 2.0, 4.5)
        lo.box("root", -0.6, -0.5, 4.3, 1.2, 1.2, 1.6)

    stalk = base.add(Part("stalk", (0, -2.5, 0.5), (0.08, 0, 0.04)))
    stalk.box("stalk", -6.0, -14.0, -6.0, 12, 14, 12)
    stalk.box("stalk_vein", -6.4, -10.0, 3.0, 12.8, 8.0, 3.2)        # veined back
    # the maw: a vertical slit down the front, lips and hooks
    stalk.box("flesh", -1.6, -12.5, -6.3, 3.2, 10.0, 0.6)
    for y in (-11.5, -9.0, -6.5, -4.0):
        stalk.box("tooth", -2.6, y, -6.6, 1.0, 0.8, 0.8)
        stalk.box("tooth", 1.6, y + 1.2, -6.6, 1.0, 0.8, 0.8, True)
    stalk.box("stalk", -3.2, -13.0, -6.9, 1.6, 11.0, 1.0)           # lips
    stalk.box("stalk", 1.6, -13.0, -6.9, 1.6, 11.0, 1.0, True)
    neck = stalk.add(Part("upper_stalk", (0, -13.5, 0), (-0.06, 0, -0.07)))
    neck.box("stalk", -5.0, -12.0, -5.0, 10, 12, 10)
    neck.box("stalk_vein", -5.3, -11.0, -5.3, 3.0, 9.0, 3.0)
    neck.box("stalk_vein", 2.3, -8.0, 2.3, 3.0, 7.0, 3.0, True)
    neck.box("gill", -6.2, -11.6, -6.2, 12.4, 1.4, 12.4)            # the ring where the cap meets the stalk

    # bud sacs on the lower stalk
    for i, (x, y, z, r) in enumerate(((-6.2, -9.0, -2.5, 0.0), (6.2, -6.0, 1.0, math.pi),
                                       (-4.0, -4.0, 5.8, 0.0), (4.5, -11.0, 5.2, math.pi))):
        bud = stalk.add(Part(f"bud_{i}", (x, y, z), (0, r, 0)))
        bud.box("bud", -2.4, -2.2, -2.2, 3.0, 4.4, 4.4)
        bud.box("bud_dark", -2.8, -0.8, -0.8, 1.0, 1.6, 1.6)
        bud.box("pore", -3.0, -0.4, -0.4, 0.4, 0.8, 0.8)

    # the cap: three tiers, tilted lop-sided over the front
    cap = neck.add(Part("cap", (0, -12.0, 0), (0.18, 0, -0.10)))
    cap.box("gill", -13.0, -0.4, -13.0, 26, 1.2, 26)                # gills underneath
    cap.box("cap_dark", -14.5, -2.4, -14.5, 29, 2.2, 29)            # brim
    cap.box("cap", -12.0, -7.4, -12.0, 24, 5.2, 24)                 # dome
    cap.box("cap", -8.0, -11.0, -8.0, 16, 3.8, 16)                  # crown
    cap.box("cap_dark", -4.5, -12.6, -3.0, 8, 1.8, 7)               # knob, off centre
    for i, (x, z, w) in enumerate(((-9.5, -6.0, 2.0), (6.5, -8.5, 2.4), (8.5, 5.0, 1.8), (-6.0, 8.0, 2.2),
                                   (0.5, -10.5, 1.6), (-10.5, 3.0, 1.8), (3.5, 9.5, 2.0))):
        cap.box("scale", x, -7.9, z, w, 0.6, w)                     # pale scales on the dome
    for i, (x, z) in enumerate(((-5.0, -4.0), (4.0, -2.0), (-1.0, 4.5), (5.5, 4.0), (-6.5, 2.0))):
        cap.box("pore", x, -11.3, z, 1.4, 0.4, 1.4)                 # glowing pores on the crown
    for i, (x, z) in enumerate(((-11.0, -11.0), (10.0, -10.5), (-10.5, 10.0), (11.0, 9.5), (0, -13.6), (0, 12.6))):
        cap.box("pore", x, -2.6, z, 1.0, 0.3, 1.0)
    # gill fringe hanging off the brim
    for i in range(8):
        a = i / 8 * 2 * math.pi
        fr = cap.add(Part(f"fringe_{i}", (math.sin(a) * 12.5, 0.6, math.cos(a) * 12.5), (0, a, 0)))
        fr.box("gill", -3.0, 0, -0.4, 6.0, 3.0 + (i % 3), 0.8)

    # tendrils hang from under the cap
    for k in range(TENDRILS):
        a = (k + 0.25) / TENDRILS * 2 * math.pi
        seg = cap.add(Part(f"tendril_{k}", (math.sin(a) * 7.5, 0.8, math.cos(a) * 7.5), (0.15, a, 0)))
        seg.box("tendril", -1.1, 0, -1.1, 2.2, 5.0, 2.2)
        for j in range(1, TENDRIL_SEGMENTS):
            w = 2.0 - j * 0.28
            seg = seg.add(Part(f"tendril_{k}_{j}", (0, 4.6, 0), (0.12, 0, 0)))
            seg.box("tendril" if j % 2 else "tendril_dark", -w / 2, 0, -w / 2, w, 4.8, w)
        seg.box("pore", -0.4, 4.4, -0.4, 0.8, 0.8, 0.8)               # a glowing tip
    return root


PAL = {
    "root": ((92, 70, 54), (118, 92, 70), (60, 44, 34)),
    "root_dark": ((60, 46, 38), (82, 62, 50), (38, 28, 22)),
    "stalk": ((206, 196, 184), (228, 220, 208), (156, 144, 136)),
    "stalk_vein": ((176, 150, 176), (204, 180, 204), (118, 92, 126)),
    "flesh": ((96, 30, 52), (130, 48, 72), (54, 14, 28)),
    "tooth": ((222, 210, 188), (240, 232, 214), (170, 156, 136)),
    "bud": ((140, 96, 150), (176, 130, 184), (92, 58, 104)),
    "bud_dark": ((90, 54, 98), (118, 76, 126), (56, 30, 64)),
    "cap": ((96, 52, 74), (128, 76, 98), (62, 30, 48)),
    "cap_dark": ((66, 34, 52), (92, 52, 72), (40, 18, 32)),
    "scale": ((214, 196, 176), (234, 220, 200), (170, 150, 132)),
    "gill": ((222, 206, 168), (240, 228, 196), (170, 152, 118)),
    "tendril": ((148, 120, 150), (180, 152, 180), (100, 76, 104)),
    "tendril_dark": ((112, 84, 116), (140, 110, 144), (74, 52, 80)),
    "pore": ((80, 220, 190), (170, 255, 230), (30, 120, 100)),
}
GLOWING = {"pore"}


def paint(root: Part):
    rng = random.Random(5)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    glow = np.zeros((TEX_H, TEX_W, 4), np.uint8)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = PAL[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fy = (y - iv0) / max(1, fh - 1)
                        fx = (x - iu0) / max(1, fw - 1)
                        m = b.mat
                        if m in ("cap", "cap_dark"):
                            # mottled cap: dark rim on the sides, blotches and fine speckle on top
                            n = math.sin(x * 0.9 + y * 0.4) + math.sin(x * 0.3 - y * 1.1)
                            c = hi if n > 1.1 else lo if n < -1.1 else base
                            if side:
                                c = lerp(c, lo, fy * 0.6)
                            if rng.random() < 0.05:
                                c = lerp(c, PAL["scale"][0], 0.4)
                        elif m == "gill":
                            c = hi if (x - iu0) % 2 == 0 else lo     # radial gill lines
                            c = lerp(c, base, 0.4)
                            if fname == "bottom" and (y - iv0) % 2 == 0:
                                c = lerp(c, lo, 0.3)
                        elif m in ("stalk", "stalk_vein"):
                            c = lerp(hi, lo, fy * 0.5) if side else base
                            if m == "stalk" and side and (x * 5 + y * 3) % 13 == 0:
                                c = lerp(c, PAL["stalk_vein"][2], 0.6)   # thin veins
                            if m == "stalk_vein" and (x + y) % 3 == 0:
                                c = lo
                        elif m in ("root", "root_dark"):
                            c = hi if (y * 3 + x) % 7 == 0 else lo if (x + y * 5) % 6 == 0 else base
                            c = lerp(c, lo, fy * 0.4) if side else c
                        elif m in ("tendril", "tendril_dark"):
                            ring = (y - iv0) % 3
                            c = hi if ring == 0 else lo if ring == 2 else base
                        elif m in ("bud", "bud_dark"):
                            r = math.hypot(fx - 0.35, fy - 0.35)
                            c = lerp(hi, lo, r * 1.3)                  # glossy bulb
                        elif m == "pore":
                            c = hi if (x + y) % 2 == 0 else base
                            glow[y, x] = (*[int(v) for v in c], 255)
                        elif m == "flesh":
                            c = lerp(hi, lo, abs(fx - 0.5) * 2)
                        else:
                            c = lerp(hi, lo, fy * 0.7)
                        k = rng.uniform(-4, 4)
                        img[y, x] = (*[int(max(0, min(255, v + k))) for v in c], 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def write_java(root):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/spore_mother.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src)


def main():
    root = build()
    print("uv rows used", pack(root, TEX_W, TEX_H))
    tex, glow = paint(root)
    tex.save(TEX)
    glow.save(GLOW)
    write_java(root)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, {})
        print("cap top y =", round(point(tr, "cap", (0, -12.6, 0))[1], 2))
        print("leg tip y =", round(point(tr, "root_leg_0_lower", (0, 1.0, 5.0))[1], 2))
        grab = {"tendril_2": (1.35, 0, 0)}
        for j in range(1, TENDRIL_SEGMENTS):
            grab[f"tendril_2_{j}"] = (-0.12, 0, 0)
        for name, pose, view in (("front", {}, (25, 12)), ("side", {}, (90, 5)), ("grab", grab, (60, 15))):
            render(root, tex, pose, view=view, size=(800, 800), scale=9.0,
                   center=np.array([0, 2, 0], float)).save(out / f"spore_mother_{name}.png")


if __name__ == "__main__":
    main()
