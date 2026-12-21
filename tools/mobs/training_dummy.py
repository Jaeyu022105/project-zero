"""Training yard dummies: the straw dummy and the sparring post (training grounds, the game's tutorial).

Run from the repo root:  python tools/mobs/training_dummy.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/TrainingDummyModel.java (between the GENERATED markers)
and textures/entity/training_dummy.png.

Our own design: a burlap sack man stuffed with straw, tied with rope onto a post that stands in a crossed
plank foot. The straw dummy has a crossbar through its shoulders with stuffed sleeves that flop when hit and
a red target ring painted on its chest. The sparring post has no crossbar: an iron-banded collar at its
shoulders carries a long swinging arm with a padded club on one end and a round practice board on the
other, so it can sweep at a hunter learning to guard, parry and roll. Both are about two blocks tall.
TrainingDummyModel shows the parts of one variant and hides the other's.
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the painter)
from mobmodel import Part, face_regions, java_layer, pack, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/TrainingDummyModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/training_dummy.png"

beasts.MATS.update({
    "td_wood": ((124, 92, 60), (156, 120, 82), (82, 58, 36), "grain", False),
    "td_wood_dark": ((86, 62, 42), (112, 84, 58), (52, 36, 24), "grain", False),
    "td_burlap": ((176, 146, 98), (204, 178, 128), (122, 96, 60), "bands", False),
    "td_patch": ((150, 112, 72), (178, 140, 96), (104, 74, 46), "bands", False),
    "td_straw": ((214, 184, 96), (240, 214, 132), (160, 128, 56), "fur", False),
    "td_rope": ((158, 128, 82), (190, 160, 110), (104, 82, 48), "bands", False),
    "td_pad": ((112, 62, 44), (146, 90, 64), (70, 36, 24), "skin", False),
    "td_iron": ((86, 86, 92), (128, 128, 136), (48, 48, 54), "plate", False),
})


def build():
    root = Part("root")
    stand = root.add(Part("stand", (0, 24.0, 0), (0, 0, 0)))
    stand.box("td_wood_dark", -8, -2, -1.5, 16, 2, 3)
    stand.box("td_wood_dark", -1.5, -2, -8, 3, 2, 16)
    stand.box("td_wood_dark", -2.5, -3.5, -2.5, 5, 1.5, 5)                  # socket block

    post = root.add(Part("post", (0, 22.0, 0), (0, 0, 0)))                  # sway pivot just above the foot
    post.box("td_wood", -1.5, -22, -1.5, 3, 22, 3)

    torso = post.add(Part("torso", (0, -11.0, 0), (0, 0, 0)))               # waist, abs y 11
    torso.box("td_burlap", -4.5, -11, -2.5, 9, 12, 5)
    torso.box("td_rope", -4.8, -8.5, -2.8, 9.6, 1, 5.6)
    torso.box("td_rope", -4.8, -2.5, -2.8, 9.6, 1, 5.6)
    torso.box("td_patch", -4.0, -7.5, -2.7, 2.5, 3, 0.3)                      # sewn patch
    torso.box("td_straw", -2.5, -12, -1.5, 5, 1.2, 3)                        # straw at the neck
    skirt = torso.add(Part("skirt", (0, 1.0, 0), (0, 0, 0)))
    skirt.box("td_straw", -4.2, 0, -2.3, 8.4, 3.2, 4.6)

    head = torso.add(Part("head", (0, -11.0, 0), (0, 0, 0)))                 # neck, abs y 0
    head.box("td_burlap", -3.5, -7, -3.5, 7, 7, 7)
    head.box("td_rope", -2.3, -0.9, -2.3, 4.6, 1, 4.6)
    head.box("td_straw", -2, -8, -2, 4, 1.2, 4)

    # straw dummy: crossbar with floppy stuffed sleeves
    arms = torso.add(Part("arms", (0, -9.0, 0), (0, 0, 0)))
    arms.box("td_wood", -10, -0.75, -0.75, 20, 1.5, 1.5)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        a = arms.add(Part(f"{side}_arm", (s * 4.5, 0, 0), (0, 0, 0)))
        x0 = 0 if s > 0 else -5.5
        a.box("td_burlap", x0, -1.8, -1.8, 5.5, 3.6, 3.6, m)
        a.box("td_rope", x0 + (4.2 if s > 0 else 0.3), -2.0, -2.0, 1, 4.0, 4.0, m)
        a.box("td_straw", 5.5 if s > 0 else -7.0, -1.3, -1.3, 1.5, 2.6, 2.6, m)

    # sparring post: banded collar and a swinging arm (club on the right, practice board on the left)
    collar = post.add(Part("collar", (0, -20.0, 0), (0, 0, 0)))              # abs y 2
    collar.box("td_iron", -2.5, -1.5, -2.5, 5, 3, 5)
    swing = collar.add(Part("swing", (0, 0, 0), (0, 0, 0)))
    swing.box("td_wood", -15, -1, -1, 13, 2, 2)
    swing.box("td_iron", -9, -1.3, -1.3, 1, 2.6, 2.6)
    club = swing.add(Part("club", (-15.0, 0, 0), (0, 0, 0)))
    club.box("td_pad", -5, -2.5, -2.5, 5, 5, 5)
    club.box("td_rope", -2.8, -2.8, -2.8, 1, 5.6, 5.6)
    board = swing.add(Part("board", (2.5, 0, 0), (0, 0, 0)))
    board.box("td_wood", 0, -1, -1, 4, 2, 2)
    board.box("td_wood_dark", 4, -4.5, -4.5, 1.5, 9, 9)
    board.box("td_iron", 3.6, -1.5, -1.5, 0.5, 3, 3)
    return root


def paint_details(root, img):
    """Stitched face on the head, a red target ring on the straw dummy's chest, nails on the board."""
    a = np.asarray(img).copy()

    def region(part_name, box_index, face):
        part = next(p for p in root.walk() if p.name == part_name)
        u0, v0, u1, v1 = face_regions(part.boxes[box_index])[face]
        return int(math.floor(u0)), int(math.floor(v0)), int(math.ceil(u1)), int(math.ceil(v1))

    stitch, dark = (54, 38, 26, 255), (88, 64, 40, 255)
    u0, v0, u1, v1 = region("head", 0, "north")                               # 7x7 face
    for (x, y) in ((1, 2), (3, 2), (2, 3), (1, 4), (3, 4)):                   # one eye an X of stitches
        a[v0 + y, u0 + x] = stitch
    for (x, y) in ((4, 2), (5, 2), (4, 3), (5, 3)):                           # the other a sewn-on button
        a[v0 + y, u0 + x] = (40, 30, 24, 255)
    a[v0 + 2, u0 + 4] = (120, 104, 88, 255)
    for x in range(1, 6):                                                     # sewn mouth
        a[v0 + 5, u0 + x] = stitch if x % 2 else dark
    u0, v0, u1, v1 = region("torso", 0, "north")                              # 9x12 chest
    cx, cy = u0 + 4, v0 + 6
    for y in range(v0, v1):
        for x in range(u0, u1):
            r = math.hypot(x - cx, y - cy)
            if 2.6 <= r <= 3.5:
                a[y, x] = (168, 40, 34, 255)
            elif r < 1.2:
                a[y, x] = (186, 48, 40, 255)
    u0, v0, u1, v1 = region("board", 1, "west")                               # board face toward the arm
    for y in range(v0, v1):
        for x in range(u0, u1):
            if (x - u0) in (1, u1 - u0 - 2) and (y - v0) in (1, v1 - v0 - 2):
                a[y, x] = (60, 60, 66, 255)
    from PIL import Image
    return Image.fromarray(a, "RGBA")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 128, 128
    used = pack(root, tw, th)
    tex, _ = beasts.paint(root, tw, th, 4471)
    tex = paint_details(root, tex)
    tex.save(TEX)
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/training_dummy.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")
    print(f"training_dummy: uv rows {used}/{th}")
    if preview:
        import copy
        for variant, hide in (("straw", "collar"), ("sparring", "arms")):
            r = copy.deepcopy(root)
            for p in r.walk():
                p.children = [c for c in p.children if c.name != hide]
            pose = {"swing": (0, -1.6, 0)} if variant == "sparring" else {}
            for name, view in (("front", (25, 10)), ("back", (200, 15))):
                render(r, tex, pose, view=view, size=(600, 600), scale=10.0,
                       center=np.array([0, 8, 0], float)).save(preview / f"{variant}_{name}.png")


if __name__ == "__main__":
    main()
