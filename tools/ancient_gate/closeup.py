"""Close-up of an ancient gate ring with the real generated models (3D stones, tilted chunks, runes).

Run from the repo root: python tools/ancient_gate/closeup.py out.png [SIZE] [material] [rank] [seed]
Vanilla stone textures aren't in the repo, so stone faces use flat noisy stand-ins; runes are tinted
to the rank color; the rift is drawn as the ancient-gate dark face (0.97 R) and its thin lip.
"""
import math
import random
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE.parent / "textures"))
import render_model as R  # noqa: E402
from ring import ring, SIZES  # noqa: E402

RANK = {"E": (76, 168, 255), "D": (85, 224, 117), "C": (255, 224, 77), "B": (255, 154, 60),
        "A": (192, 96, 255), "S": (255, 69, 69)}
STONE = {"stone_bricks": (124, 123, 124), "cracked_stone_bricks": (104, 103, 104),
         "mossy_stone_bricks": (100, 114, 92), "chiseled_stone_bricks": (138, 137, 138),
         "cut_sandstone": (214, 200, 150), "sandstone": (206, 192, 140), "chiseled_sandstone": (200, 184, 130),
         "deepslate_bricks": (72, 72, 78), "cracked_deepslate_bricks": (62, 62, 68), "chiseled_deepslate": (56, 56, 62)}


def stone_tex(name):
    rgb = STONE.get(name, (120, 120, 120))
    rng = np.random.default_rng(abs(hash(name)) % 2**32)
    t = np.zeros((16, 16, 4), np.float32)
    t[..., :3] = np.array(rgb) + (rng.random((16, 16, 1)) - 0.5) * 22
    # mortar lines so blocks read as masonry
    t[[3, 11], :, :3] *= 0.75
    t[:4, 7, :3] *= 0.75
    t[4:12, 15, :3] *= 0.75
    t[12:, 7, :3] *= 0.75
    t[..., 3] = 255
    return np.clip(t, 0, 255).astype(np.uint8)


def main():
    out = sys.argv[1]
    size = sys.argv[2] if len(sys.argv) > 2 else "MEDIUM"
    mat = sys.argv[3] if len(sys.argv) > 3 else "stone"
    rank = sys.argv[4] if len(sys.argv) > 4 else "E"
    seed = int(sys.argv[5]) if len(sys.argv) > 5 else 3
    tint = np.array(RANK[rank], np.float32) / 255

    orig = R.load_texture

    def load_texture(ref, textures):
        r = ref
        while r.startswith("#"):
            r = textures.get(r[1:], "")
        if r.startswith("minecraft:"):
            return stone_tex(r.split("/")[-1])
        arr = orig(ref, textures)
        if "runes" in r or "sigil" in r:
            arr = arr.copy().astype(np.float32)
            arr[..., :3] = arr[..., :3] * tint
            arr = arr.astype(np.uint8)
        return arr
    R.load_texture = load_texture

    pw, ph = SIZES[size]
    cells = ring(pw, ph)
    rng = random.Random(seed)
    broken = {i for i, (u, h, m, k) in enumerate(cells) if h > 0 and not k and 25 < math.degrees(
        math.atan2(h + 0.5 - ph / 2, u + 0.5 - pw / 2)) < 50}
    places = []
    for i, (u, h, m, k) in enumerate(cells):
        if i in broken:
            continue
        name = ("k_" if k else "m_") + format(m, "04x")
        places.append((f"projectzero:block/ancient_gate_stone/{name}_{mat}_lit", (u, h, 0)))

    Rr0 = max(pw, ph) * 0.62 + 0.35
    cam = R.Camera(yaw=50, pitch=18, scale=900 / (2 * (Rr0 + 1.2) * 16), size=(1100, 1000),
                   center=(pw / 2, ph / 2 + 0.3, 0.5))
    quads = []
    for mid, pos in places:
        model = R.load_model(mid)
        textures = model.get("textures", {})
        for el in model.get("elements", []):
            a, b = el["from"], el["to"]
            rot = el.get("rotation")
            for face, fd in el["faces"].items():
                tex = R.load_texture(fd["texture"], textures)
                uv = fd.get("uv") or R.default_uv(face, a, b)
                corners = [R.rotate(c, rot) for c in R.face_quad(face, a, b)]
                corners = [(c[0] + pos[0] * 16, c[1] + pos[1] * 16, c[2] + pos[2] * 16) for c in corners]
                quads.append((corners, tex, uv, fd.get("rotation", 0), face, fd.get("texture") != "#runes"))
    # The rift: dark face out to 0.97 R and a thin rank lip at 0.98 R, in the portal plane.
    Rr = max(pw, ph) * 0.62 + 0.35
    cx, cy, z = pw / 2 * 16, ph / 2 * 16, 8.0
    dark = np.zeros((1, 1, 4), np.uint8)
    dark[0, 0] = (12, 12, 24, 255)
    lip = np.zeros((1, 1, 4), np.uint8)
    lip[0, 0] = (*RANK[rank], 255)
    for rad, tex_, rad_in in ((Rr * 0.98 + 0.2, lip, Rr * 0.98 - 0.2), (Rr * 0.97, dark, 0)):
        steps = 120
        for k in range(steps):
            y0 = -rad + 2 * rad * k / steps
            y1 = -rad + 2 * rad * (k + 1) / steps
            ym = (y0 + y1) / 2
            hw = math.sqrt(max(0.0, rad * rad - ym * ym)) * 16
            if hw <= 0:
                continue
            if rad_in:
                iw = math.sqrt(max(0.0, rad_in * rad_in - ym * ym)) * 16
                spans = [(-hw, -iw), (iw, hw)] if iw > 0 else [(-hw, hw)]
            else:
                spans = [(-hw, hw)]
            for xa, xb in spans:
                for zz, face in ((z + 0.3, "south"), (z - 0.3, "north")):
                    if face == "south":
                        c = ((cx + xa, cy + y1 * 16, zz), (cx + xb, cy + y1 * 16, zz), (cx + xa, cy + y0 * 16, zz))
                    else:
                        c = ((cx + xb, cy + y1 * 16, zz), (cx + xa, cy + y1 * 16, zz), (cx + xb, cy + y0 * 16, zz))
                    quads.append((c, tex_, [0, 0, 1, 1], 0, face, False))
    R.render_quads(quads, out, cam, bg=(150, 182, 214))
    print("wrote", out)


if __name__ == "__main__":
    main()
