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

import math
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, java_layer, render, world_transforms, point  # noqa: E402
import beasts  # noqa: E402  (reuses the beast painter)
import anatomy as A  # noqa: E402
from anatomy import kid, sb, lock  # noqa: E402

TEX_W, TEX_H = 128, 128
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/MistMacaqueModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/mist_macaque.png"
EYES = ROOT / "src/main/resources/assets/projectzero/textures/entity/mist_macaque_eyes.png"

BODY_PITCH = 1.15     # the torso is nearly level on all fours (MistMacaqueModel.BODY_PITCH)
TAIL_SEGMENTS = 5


beasts.MATS.update({
    "mq_fur": ((142, 146, 146), (188, 192, 190), (92, 97, 100), "pelt", False),
    "mq_dark": ((96, 101, 105), (134, 140, 142), (62, 67, 72), "pelt", False),
    "mq_light": ((206, 206, 196), (236, 236, 228), (156, 157, 150), "pelt", False),
    "mq_moss": ((92, 110, 74), (130, 148, 102), (58, 74, 50), "pelt", False),
    "mq_skin": ((112, 88, 92), (150, 122, 122), (72, 54, 60), "skin", False),
    "mq_skin_dark": ((66, 50, 56), (96, 76, 82), (40, 30, 35), "skin", False),
    "mq_eye": ((255, 176, 64), (255, 230, 160), (170, 96, 20), "eye", True),
})


def build() -> Part:
    fur, dark, light, moss, skin = "mq_fur", "mq_dark", "mq_light", "mq_moss", "mq_skin"
    root = Part("root")
    hips = root.add(Part("hips", (0, 14.0, 3.5), (0, 0, 0)))
    hips.box(dark, -2.2, -2.2, -2.2, 4.4, 4.0, 3.8)
    hips.box(fur, -1.8, -2.6, -1.4, 3.6, 0.9, 3.0)
    for s in (1, -1):
        sb(hips, skin, s, 0.2, -0.4, 1.3, 1.4, 1.5, 0.6)                       # bare seat pads
        for i in range(2):
            lock(hips, dark, (s * (1.0 + i * 0.9), -1.4 + i * 0.5, 1.4), (0.7, 0, s * -0.3), 1.2, 2.0, 0.6)
    for side, s in A.sides():
        p = A.named_leg(hips, (f"{side}_thigh", f"{side}_shin"), (s * 1.8, 0.6, 0.0), s, 8.6,
                        [(-0.68, 0.5, 2.5, 1.8, 3.0, 2.0, fur), (0.62, 0.5, 1.7, 1.2, 1.8, 1.2, fur)])
        lock(p[0], dark, (0, 1.4, 1.1), (0.8, 0, 0), 1.6, 2.6, 0.7)
        lock(p[1], fur, (0, 1.2, 0.6), (0.5, 0, 0), 1.2, 2.2, 0.5, tip=dark)
        f = p[-1]                                                              # a grasping foot: long toes and a thumb
        f.box(skin, -0.8, -0.1, -1.5, 1.6, 0.9, 2.4, s < 0)
        for i in range(4):
            q = kid(f, (-0.75 + i * 0.5, 0.2, -1.4), (0, 0.16 - i * 0.11, 0))
            q.box(skin, -0.2, -0.1, -1.7, 0.4, 0.62, 1.9)
            q.box("mq_skin_dark", -0.14, 0.05, -2.05, 0.28, 0.4, 0.5)
        q = kid(f, (s * -0.7, 0.3, -0.4), (0, s * 0.75, 0))
        q.box(skin, -0.24, -0.1, -1.3, 0.48, 0.55, 1.4, s < 0)

    torso = hips.add(Part("torso", (0, -1.0, -1.0), (BODY_PITCH, 0, 0)))
    torso.box(dark, -2.1, -4.6, -2.0, 4.2, 4.8, 4.0)
    torso.box(dark, -2.7, -9.0, -2.4, 5.4, 5.0, 4.8)
    torso.box(light, -1.8, -8.4, -2.8, 3.6, 7.6, 0.7)                          # pale belly
    torso.box(moss, -1.6, -8.8, 2.0, 3.2, 7.8, 0.8)                           # a mossy stripe down the back
    for r in range(4):                                                        # shaggy flanks and back, lying towards the tail
        y = -8.4 + r * 2.0
        for s in (1, -1):
            lock(torso, fur if r % 2 else dark, (s * (2.5 - r * 0.12), y, -0.6), (-0.12, 0, s * -0.26), 0.7, 3.2, 1.8)
            lock(torso, fur, (s * (2.4 - r * 0.12), y + 0.8, 1.0), (0.18, 0, s * -0.22), 0.8, 3.0, 1.7, tip=dark)
        lock(torso, moss, (0.7 * (-1) ** r, y, 2.5), (0.25, 0, 0.1 * (-1) ** r), 1.7, 3.0, 0.7)
    for side, s in A.sides():
        arm = torso.add(Part(f"{side}_arm", (s * 2.5, -7.9, 0.0), (-BODY_PITCH + 0.32, 0, 0)))
        arm.box(fur, -1.2, -0.9, -1.4, 2.4, 3.6, 2.8, s < 0)
        arm.box(fur, -0.95, 2.4, -1.0, 1.9, 4.8, 2.0, s < 0)
        lock(arm, dark, (s * 0.7, -0.6, 0), (0.15, 0, s * -0.25), 0.8, 3.0, 2.0)
        lock(arm, fur, (0, 3.4, 0.9), (0.4, 0, 0), 1.5, 3.4, 0.6, tip=dark)
        fa = arm.add(Part(f"{side}_forearm", (0, 6.9, 0), (-0.50, 0, 0)))
        fa.box(fur, -0.95, -0.5, -1.0, 1.9, 3.4, 2.0, s < 0)
        fa.box(fur, -0.7, 2.6, -0.75, 1.4, 4.1, 1.5, s < 0)
        for i in range(2):
            lock(fa, dark if i else fur, (0, 0.6 + i * 1.7, 0.8), (0.42, 0, 0), 1.3, 2.5, 0.6)
        hd = fa.add(Part(f"{side}_hand", (0, 6.5, 0), (0.18, 0, 0)))           # knuckles down, thumb inside
        hd.box(skin, -0.8, -0.2, -1.0, 1.6, 0.9, 1.9, s < 0)
        for i in range(4):
            q = kid(hd, (-0.72 + i * 0.48, 0.1, -0.9), (0.15, 0.14 - i * 0.09, 0))
            q.box(skin, -0.2, -0.1, -1.3, 0.4, 0.6, 1.4)
            r = kid(q, (0, 0, -1.2), (0.5, 0, 0))
            r.box("mq_skin_dark", -0.18, -0.05, -0.8, 0.36, 0.45, 0.9)
        q = kid(hd, (s * -0.7, 0.2, 0.0), (0.1, s * 0.7, 0))
        q.box(skin, -0.2, -0.1, -1.0, 0.4, 0.5, 1.1, s < 0)

    neck = torso.add(Part("neck", (0, -8.9, -0.5), (-BODY_PITCH * 0.6, 0, 0)))
    neck.box(dark, -1.5, -1.4, -1.2, 3.0, 2.4, 2.6)
    head = neck.add(Part("head", (0, -0.8, -0.8), (-BODY_PITCH * 0.4, 0, 0)))
    head.box(fur, -2.1, -4.2, -2.2, 4.2, 4.2, 3.9)                             # round skull
    head.box(fur, -1.6, -4.7, -1.7, 3.2, 0.8, 2.9)
    head.box(skin, -1.7, -3.5, -2.7, 3.4, 3.1, 0.7)                            # bare heart-shaped face
    head.box(skin, -1.2, -1.75, -3.9, 2.4, 1.7, 1.6)                           # short muzzle
    head.box(skin, -0.9, -1.5, -4.4, 1.8, 1.3, 0.7)
    head.box(skin, -0.4, -2.7, -3.2, 0.8, 1.2, 0.7)
    head.box("mq_skin_dark", -0.65, -1.85, -4.35, 1.3, 0.6, 0.6)
    head.box("lip", -1.05, -0.35, -4.45, 2.1, 0.3, 1.6)
    for s in (1, -1):
        sb(head, "socket", s, 0.12, -1.6, -4.5, 0.36, 0.32, 0.3)
        A.eye(head, s, (0.86, -2.65, -2.7), 0.95, 0.72, ("socket", "mq_eye"), yaw=0.12, tilt=0.12, brow="mq_skin_dark", slit="socket")
        A.fang(head, "ivory", (s * 0.8, -0.25, -4.2), 0.9, 0.4)
        for i in range(3):                                                     # crest of hair swept back over the skull
            lock(head, dark if i % 2 else fur, (s * (0.5 + i * 0.65), -4.3 + i * 0.35, -1.4 + i * 0.5), (-1.0, 0, s * (0.15 + i * 0.25)), 1.1, 2.2, 0.7, up=True)
        c = kid(head, (s * 1.2, -1.6, -2.9), (0, s * -0.4, s * 0.15))
        c.box(skin, -0.5, -0.4, -0.4, 1.0, 1.0, 0.8, s < 0)
    ruff = head.add(Part("ruff", (0, -1.8, -1.0), (0, 0, 0)))
    for i in range(9):                                                         # pale ruff framing the face, open at the top
        a = math.pi - 1.75 + i * 1.75 / 4
        lock(ruff, light, (2.0 * math.sin(a), -1.75 * math.cos(a) - 0.2, -0.7), (-0.35, 0, a), 1.2, 1.9 if i % 2 else 2.4, 0.8, up=True)
        lock(ruff, light, (1.9 * math.sin(a), -1.65 * math.cos(a) - 0.2, 0.5), (-0.6, 0, a), 1.2, 1.9, 0.8, up=True)
    for side, s in A.sides():
        e = head.add(Part(f"{side}_ear", (s * 2.1, -3.0, -0.4), (0, s * -0.4, s * 0.1)))
        sb(e, skin, s, 0, -0.9, -0.5, 0.9, 1.7, 0.6)
        sb(e, "mq_skin_dark", s, 0.2, -0.55, -0.6, 0.5, 1.0, 0.3)
    jaw = head.add(Part("jaw", (0, -0.2, -2.4), (0, 0, 0)))
    jaw.box(skin, -1.0, 0, -1.7, 2.0, 0.8, 1.9)
    jaw.box("mouth", -0.7, -0.15, -1.6, 1.4, 0.3, 1.6)
    A.beard(jaw, light, (0, 0.6, -1.4), 3, 1.7, 0.6, 0.8, 0.6, 0.35)

    seg, pivot = hips, (0, -1.0, 1.8)
    rest = (0.55, 0.25, 0.15, -0.20, -0.55)
    for k in range(TAIL_SEGMENTS):
        w = 1.4 - k * 0.12
        t = seg.add(Part(f"tail{k + 1}", pivot, (rest[k], 0, 0)))
        A.bushy(t, dark if k % 2 == 0 else fur, w, 4.2, n=4, k=1.1, lean=0.22)
        seg, pivot = t, (0, 0, 4.0)
    A.bushy(seg.add(Part("tail_tip", (0, 0, 3.8), (-0.4, 0, 0))), light, 1.7, 2.4, n=5, lean=0.35)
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
    tex, eyes = beasts.paint(root, TEX_W, TEX_H, 42)
    tex.save(TEX)
    eyes.save(EYES)
    write_java(root)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, {})
        for nm, loc in (("left_hand", (0, 1.0, 0)), ("head", (0, -4.2, 0))):
            print(nm, "y =", round(point(tr, nm, loc)[1], 2))
        for name, view in (("front", (30, 10)), ("side", (90, 4))):
            render(root, tex, {}, view=view, size=(700, 700), scale=22.0,
                   center=np.array([0, 16, 0], float)).save(out / f"macaque_{name}.png")


if __name__ == "__main__":
    main()
