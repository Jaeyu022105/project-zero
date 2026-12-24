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
import beasts  # noqa: E402  (reuses the beast painter)
import anatomy as A  # noqa: E402
from anatomy import kid, sb, lock  # noqa: E402

TEX_W, TEX_H = 256, 128
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/WargModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/warg.png"
EYES = ROOT / "src/main/resources/assets/projectzero/textures/entity/warg_eyes.png"

TAIL_SEGMENTS = 4

beasts.MATS.update({
    "wg_fur": ((122, 70, 46), (168, 106, 68), (74, 40, 27), "pelt", False),        # rust brown
    "wg_light": ((168, 126, 92), (204, 164, 126), (114, 82, 58), "pelt", False),   # tan throat and belly
    "wg_dark": ((52, 45, 45), (86, 76, 72), (28, 24, 25), "pelt", False),          # charcoal saddle
    "wg_mane": ((36, 30, 32), (68, 56, 56), (18, 14, 17), "pelt", False),          # black mane
    "wg_eye": ((236, 70, 34), (255, 176, 110), (150, 26, 12), "eye", True),
})
FACE = {**beasts.SOFT, "fur": "wg_fur", "dark": "wg_dark"}


def build() -> Part:
    fur, light, dark, mane = "wg_fur", "wg_light", "wg_dark", "wg_mane"
    root = Part("root")
    chest = root.add(Part("chest", (0, 8.5, -4.0), (-0.08, 0, 0)))
    chest.box(fur, -4.8, -5.6, -6.5, 9.6, 9.6, 7.0)                             # deep keeled chest
    chest.box(fur, -4.2, -5.2, -0.5, 8.4, 9.0, 6.4)
    chest.box(light, -3.4, 3.6, -6.4, 6.8, 2.4, 6.6)
    chest.box(light, -2.6, 3.4, 0.0, 5.2, 1.6, 5.6)
    chest.box(dark, -4.2, -6.4, -5.0, 8.4, 1.8, 10.6)                          # charcoal saddle over the withers
    A.coat(chest, fur, 4.7, (-2.6, 0.4), (-5.0, 4.4, 5), 4.0, 2.4, 0.8, lean=0.8, out=0.18, tip=dark)
    for x, h in ((-2.6, 4.6), (0, 6.0), (2.6, 4.6)):                           # chest hair hanging between the forelegs
        lock(chest, light, (x, 1.6, -6.6), (0.3, 0, -x * 0.05), 2.8, h, 1.3, tip=fur)
    for i, (z, h) in enumerate(((-6.0, 5.4), (-3.0, 5.0), (0.0, 4.2), (3.0, 3.2))):
        mn = chest.add(Part(f"mane_{i}", (0, -5.8, z), (-0.45, 0, 0)))
        for x, rz, k in ((-2.4, -0.45, 0.8), (-0.9, -0.14, 1.0), (0.9, 0.14, 0.94), (2.4, 0.45, 0.8)):
            lock(mn, mane, (x, 0.4 + abs(x) * 0.2, 0), (-0.42, 0, rz), 2.0, h * k, 1.3, up=True)
    for side, s in A.sides():
        blade = kid(chest, (s * 3.9, -3.6, -3.4), (0.2, 0, s * -0.1))           # shoulder blade
        blade.box(fur, -1.2, -1.8, -2.4, 2.4, 6.6, 5.0, s < 0)
        sc = chest.add(Part(f"{side}_ruff", (s * 4.4, -2.6, -5.4), (0, s * -0.2, s * -0.2)))
        for i in range(3):
            lock(sc, mane, (0, -1.4 + i * 1.7, 0.5 * i), (0.75, 0, s * -0.4), 1.2, 4.6, 2.2)

    loins = chest.add(Part("loins", (0, -1.0, 5.0), (0.16, 0, 0)))
    loins.box(fur, -3.5, -3.8, 0.0, 7.0, 7.4, 5.0)                             # tucked waist, rounded haunch
    loins.box(fur, -4.1, -4.2, 4.0, 8.2, 7.8, 5.4)
    loins.box(fur, -3.2, -3.4, 9.0, 6.4, 5.6, 1.6)
    loins.box(dark, -3.2, -4.9, 0.2, 6.4, 1.4, 9.0)
    loins.box(light, -2.6, 3.2, 0.2, 5.2, 1.0, 6.0)
    A.coat(loins, fur, 3.6, (-2.0, 0.8), (0.4, 4.0, 3), 3.8, 2.4, 0.8, lean=0.8, out=0.2, tip=dark)
    A.ridge(loins, mane, -4.4, (0.6, 8.4, 5), 2.6, 1.8, 1.2, lean=-1.1, fan=0.3, cols=2)

    for side, s in A.sides():
        up = A.named_leg(chest, (f"{side}_front_leg", f"{side}_front_shin"), (s * 3.6, 1.2, -3.2), s, 13.0,
                         [(0.42, 0.44, 4.2, 3.2, 5.0, 3.6, fur), (-0.34, 0.40, 3.0, 2.3, 3.2, 2.4, fur), (0.14, 0.14, 2.3, 2.5, 2.4, 2.6, dark)], base=-0.08)
        lock(up[0], dark, (0, 4.0, 1.6), (0.7, 0, 0), 2.0, 3.4, 1.0)
        for i in range(2):
            lock(up[1], fur, (0, 0.8 + i * 1.7, 1.2), (0.5, 0, 0), 1.6, 2.4, 0.7, tip=dark)
        A.paw(up[-1], s, 4.0, 4.2, dark, dark, "ivory", toes=4, h=1.7, cl=1.3)
        th = A.named_leg(loins, (f"{side}_thigh", f"{side}_shank"), (s * 3.2, 0.4, 6.6), s, 14.2,
                         [(-0.44, 0.40, 4.2, 3.2, 6.0, 4.0, fur), (0.72, 0.36, 2.9, 2.1, 3.4, 2.2, fur), (-0.16, 0.28, 2.0, 2.0, 2.2, 2.0, dark)], base=0.08)
        lock(th[0], dark, (0, 2.0, 2.4), (0.75, 0, 0), 2.2, 4.4, 1.1)
        lock(th[1], fur, (0, 1.8, 1.0), (0.4, 0, 0), 1.6, 2.8, 0.7, tip=dark)
        A.paw(th[-1], s, 3.5, 3.8, dark, dark, "ivory", toes=4, h=1.5, cl=1.1)

    neck = chest.add(Part("neck", (0, -2.0, -6.0), (0.35, 0, 0)))
    neck.box(fur, -3.2, -3.4, -6.0, 6.4, 6.6, 7.0)
    neck.box(light, -2.4, 2.4, -5.6, 4.8, 1.6, 6.0)
    nm = neck.add(Part("neck_mane", (0, 0, -1.6), (0, 0, 0)))
    A.ruff(nm, mane, 3.3, 0.0, 9, 4.2, -2.3, 2.3, lean=-0.7, w=2.5, t=1.2, alt=fur)
    A.ruff(nm, fur, 3.0, -3.0, 7, 3.4, -2.0, 2.0, lean=-0.85, w=2.3, t=1.0, alt=mane)
    head = neck.add(Part("head", (0, 0.0, -5.5), (-0.32, 0, 0)))
    head.box(fur, -3.3, -3.4, -5.4, 6.6, 6.0, 6.0)                              # skull
    head.box(fur, -2.4, -4.1, -4.4, 4.8, 1.0, 4.2)
    head.box(dark, -2.9, 2.0, -4.8, 5.8, 1.2, 4.8)
    fh = kid(head, (0, -3.9, -3.6), (0.5, 0, 0))
    fh.box(fur, -1.9, 0, -3.9, 3.8, 1.8, 4.0)
    A.muzzle(head, FACE, -5.0, 6.6, 4.8, 3.2, 3.7, 2.7, -1.5, nose=1.1, steps=3, tooth_n=4, fang_h=1.9, snarl=3)
    for side, s in A.sides():
        A.eye(head, s, (2.05, -1.95, -5.6), 1.75, 1.2, ("socket", "wg_eye"), yaw=0.3, tilt=0.3, brow=dark, slit="socket")
        for i, (y, l, rz) in enumerate(((-1.6, 3.8, -0.25), (0.2, 4.4, 0.05), (1.8, 3.6, 0.4))):
            c = kid(head, (s * 3.0, y, -3.8), (-rz * 0.9, s * 0.42, 0))
            c.box(mane if i == 1 else fur, -0.6, -1.1, -0.4, 1.2, 2.2, l * 0.66, s < 0)
            c.box(dark, -0.4, -0.7, l * 0.6, 0.8, 1.4, l * 0.4, s < 0)
        ear = head.add(Part(f"{side}_ear", (s * 2.2, -3.4, -1.8), (-0.35, s * -0.3, s * 0.32)))
        A.ear(ear, s, dark, "skin_pink", 2.4, 4.0, 1.1, tuft=light, notch=side == "right")
    jaw = head.add(Part("jaw", (0, 1.5, -4.6), (0.06, 0, 0)))
    A.lower_jaw(jaw, FACE, 6.4, 3.8, 2.8, h=1.4, tooth_n=3, fang_h=1.4)
    A.beard(jaw, dark, (0, 1.0, -3.6), 3, 2.6, 0.9, 1.1, 0.8, 0.5)

    seg, pivot = loins, (0, -2.6, 9.6)
    rest = (-0.65, -0.25, -0.15, -0.10)
    dims = ((2.8, 6.0), (3.6, 5.5), (4.0, 5.0), (3.4, 4.5))
    for k in range(TAIL_SEGMENTS):
        w, ln = dims[k]
        t = seg.add(Part(f"tail{k + 1}", pivot, (rest[k], 0, 0)))
        A.bushy(t, dark if k < 3 else mane, w, ln, tip=mane, n=6)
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
    tex, eyes = beasts.paint(root, TEX_W, TEX_H, 41)
    tex.save(TEX)
    eyes.save(EYES)
    write_java(root)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, {})
        for nm, loc in (("left_front_shin", (0, 0, 0)), ("chest", (0, -6.2, 0))):
            print(nm, "y =", round(point(tr, nm, loc)[1], 2))
        for name, view in (("front", (35, 12)), ("side", (90, 4)), ("back", (215, 15))):
            render(root, tex, {}, view=view, size=(800, 700), scale=13.0,
                   center=np.array([0, 14, 2], float)).save(out / f"warg_{name}.png")


if __name__ == "__main__":
    main()
