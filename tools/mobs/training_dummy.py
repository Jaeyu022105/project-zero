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
import anatomy as A  # noqa: E402
from anatomy import kid, lock  # noqa: E402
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
    collar.box("td_iron", -2.7, -1.5, -2.7, 5.4, 3, 5.4)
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
    straw_and_iron({p.name: p for p in root.walk()})
    return root


def straw_and_iron(at):
    """Everything that makes it look used: straw bursting out of the seams, bolts, wedges, rope knots, dents and stitches."""
    stand, post, torso, skirt, head = at["stand"], at["post"], at["torso"], at["skirt"], at["head"]
    for i in range(4):                                                         # struts and pegs in the foot, weighed down with stones
        a = i * math.pi / 2
        q = kid(stand, (math.sin(a) * 6.4, -2.0, math.cos(a) * 6.4), (0.75, a, 0))
        q.box("td_wood", -0.6, -8.0, -0.6, 1.2, 8.4, 1.2)
        kid(stand, (math.sin(a) * 7.0, 0, math.cos(a) * 7.0), (0, a + 0.3, 0)).box("td_iron", -0.5, -2.3, -0.5, 1.0, 0.6, 1.0)
        A.rock(kid(stand, (math.sin(a + 0.78) * 4.6, 0, math.cos(a + 0.78) * 4.6), (0, a, 0)), "td_iron", -1.5, -1.8, -1.2, 3.0, 1.8, 2.4, 0.2)
    for y in (-16.5, -5.0):                                                    # splits and an iron band on the post
        post.box("td_iron", -1.75, y, -1.75, 3.5, 0.9, 3.5)
    torso.box("td_burlap", -4.75, -7.2, -1.85, 9.5, 4.4, 3.7)                   # the sack bulges where it is full, not over the
    torso.box("td_burlap", -4.0, -7.2, 0, 8.0, 4.4, 2.75)                       # target painted on its chest
    for i in range(18):                                                        # straw skirt and tufts at the seams
        a = i * math.pi / 9
        lock(skirt, "td_straw", (math.sin(a) * 4.0, -0.4, math.cos(a) * 2.2), (0.22, a, 0), 1.1, 3.4 + (i * 5 % 4) * 0.5, 0.6)
    for i in range(12):
        a = i * math.pi / 6
        lock(torso, "td_straw", (math.sin(a) * 2.2, -11.0, math.cos(a) * 1.5), (-0.5, a, 0), 0.8, 2.0 + (i % 3) * 0.4, 0.5, up=True)
        lock(head, "td_straw", (math.sin(a) * 1.6, -6.8, math.cos(a) * 1.6), (-0.35, a, 0), 0.9, 2.4 + (i * 5 % 3) * 0.6, 0.5, up=True)
        lock(head, "td_straw", (math.sin(a) * 2.2, -0.6, math.cos(a) * 2.2), (0.6, a, 0), 0.8, 1.8, 0.5)
    for x, y, s in ((-3.9, -6.6, -1), (4.2, -4.4, 1), (3.2, 0.2, 1)):            # split seams
        for k in range(3):
            lock(torso, "td_straw", (x, y + k * 0.7, -2.2), (-0.7, 0, s * -0.6), 0.5, 1.8, 0.4)
    for x in (-1.0, 0.8):                                                       # rope tails and knots
        for y in (-8.0, -2.0):
            lock(torso, "td_rope", (x + 3.0, y, -3.0), (0.05, 0, x * 0.2), 0.6, 2.8, 0.5)
    kid(torso, (3.0, -8.0, -3.0), (0, 0, 0.4)).box("td_rope", -0.9, -0.8, -0.5, 1.8, 1.6, 1.0)
    kid(torso, (3.0, -2.0, -3.0), (0, 0, -0.3)).box("td_rope", -0.9, -0.8, -0.5, 1.8, 1.6, 1.0)
    for s in (1, -1):                                                           # sack corners tied off like ears
        kid(head, (s * 3.2, -6.6, 0), (0, 0, s * 0.7)).box("td_burlap", -0.9, -1.8, -0.9, 1.8, 2.2, 1.8)
    kid(head, (0, -3.0, -3.5), (0.1, 0, 0)).box("td_patch", -0.6, -0.7, -0.6, 1.2, 1.6, 0.8)           # a stuffed nose
    for side, s in (("left", 1), ("right", -1)):                                # straw hands
        a = at[f"{side}_arm"]
        for i in range(6):
            q = kid(a, (s * 5.4, 0, 0), (i * 1.047, 0, 0))
            q.box("td_straw", 0 if s > 0 else -2.8 - 0.3 * (i % 2), -1.4, -0.4, 2.8 + 0.3 * (i % 2), 0.7, 0.8)
        kid(a, (s * 2.4, 0, -1.8), (0, 0, 0.3)).box("td_patch", -0.9, -1.0, -0.2, 1.8, 2.0, 0.4)
    collar, swing, club, board = at["collar"], at["swing"], at["club"], at["board"]
    for i in range(8):                                                          # studs on collar and club, planks and rim on the board
        a = i * math.pi / 4
        kid(collar, (math.sin(a) * 2.6, 0, math.cos(a) * 2.6), (0, a, 0)).box("td_iron", -0.4, -0.4, -0.2, 0.8, 0.8, 0.7)
        kid(club, (-2.4, math.sin(a) * 2.6, math.cos(a) * 2.6), (-a, 0, 0)).box("td_iron", -1.6, -0.35, -0.2, 0.7, 0.7, 0.6)
        q = kid(board, (4.7, math.sin(a) * 4.7, math.cos(a) * 4.7), (-a, 0, 0))
        q.box("td_iron", -0.9, -2.0, -0.35, 1.9, 4.0, 0.7)
    for w, h in ((5.4, 4.0), (4.0, 5.4)):
        club.box("td_pad", -5.4, -w / 2, -h / 2, 4.6, w, h)
    for x in (-13.0, -5.0):
        swing.box("td_rope", x, -1.25, -1.25, 1.6, 2.5, 2.5)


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
