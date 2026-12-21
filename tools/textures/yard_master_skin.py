"""Skin for Daghan Rook, the Yard Master of the spawn town's training yard (64x64, wide arms).

Run from the repo root:  python tools/textures/yard_master_skin.py [--preview out.png]

Our own look: a retired hunter gone grey at the temples, a scar through one brow and a short beard; a quilted
oxblood gambeson over a linen shirt, one steel pauldron, leather bracers, a broad belt with a practice-sword
frog, dark trousers tucked into worn boots. Built from the townsfolk part kit (townsfolk_skins.py).
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from townsfolk_skins import (Npc, SKIN_TONES, belt, gloves, head, hexc, person, preview,  # noqa: E402
                             ramp3, shirt, tone, trousers, vest)
from pz_art import save  # noqa: E402

OUT = Path("src/main/resources/assets/projectzero/textures/entity/training/yard_master.png")


def build():
    rnd, slim, skin, hair, iris, look = person(7311, slim=False, age=2)
    look.update(style="crop", beard="full", mouth="flat", brow="heavy", scar=True)
    s = Npc(False, 7311)
    sk = tone(SKIN_TONES[4])
    shirt(s, hexc("cdbf9f"), "full", sk)
    vest(s, hexc("6a2a26"), trim=hexc("3a1a18"), buttons=hexc("b08a3c"))       # quilted gambeson
    for row in (2, 4, 6):                                                         # quilting lines
        s.bands("jacket", row, row, hexc("561f1c"), faces=("front", "back"))
    for a in ("rarm", "larm"):
        s.bands(a, 7, 10, hexc("5a3a24"))                                         # leather bracers
        s.bands(a, 8, 8, hexc("3e2818"))
    s.bands("rarm", 0, 2, hexc("8a9098"))                                         # one steel pauldron
    s.bands("rarm", 0, 0, hexc("b8bcc2"))
    belt(s, hexc("3a2a1e"), row=8, buckle=hexc("8a8f96"))
    s.rect("jacket", "left", 1, 7, 1, 11, hexc("6e4a2c"))                          # practice-sword frog
    gloves(s, hexc("4a3424"), 11)
    trousers(s, hexc("33302c"), hexc("2a1e16"), 8)
    head(s, sk, ramp3(hexc("8b8780")), hexc("3b2a1c"), look)
    return s


def main():
    s = build()
    img = s.finish()
    save(img, OUT)
    if "--preview" in sys.argv:
        preview({"yard_master": (img, False)}, sys.argv[sys.argv.index("--preview") + 1])
    print("wrote", OUT)


if __name__ == "__main__":
    main()
