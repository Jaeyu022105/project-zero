"""Contact sheet of every mob model, read from the generated Java, so it shows what the game will load.

Run from the repo root:
  python tools/mobs/sheet.py OUT_DIR [--only name,name] [--big] [--stats]

Covers every LayerDefinition under src/main/java/com/projectzero/client that has a texture. Each mob gets a front
three-quarter, a face-on and a side view at rest. --big writes one large picture per mob; --stats prints box counts and where the feet end (24 is the floor).
"""
from __future__ import annotations

import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Box, Part, face_regions, rot_matrix, world_transforms  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
CLIENT = ROOT / "src/main/java/com/projectzero/client"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity"

PART = re.compile(r'(?:PartDefinition (\w+) = )?(\w+)\.addOrReplaceChild\(\s*"([^"]+)",\s*(CubeListBuilder.*?),\s*'
                  r'PartPose\.(\w+)(?:\(([^;]*?)\))?\);', re.S)
CUBE = re.compile(r'\.texOffs\((\d+), (\d+)\)|\.mirror\((\w*)\)|\.addBox\(([-\d.F, ]+)\)')
SHUT = "--shut" in sys.argv          # draw the eyelids closed
SKIP_FILES = {"AnimatedPlayerModel", "JointedArmorModel", "WyvernhideArmorModel", "MageRobeModel", "NpcHumanoidModel"}


def floats(text):
    return [float(x.strip().rstrip("F")) for x in text.split(",") if x.strip()]


def layers(path: Path):
    """Yields (method name, root Part, texture width, texture height) for each LayerDefinition in a Java file."""
    src = path.read_text(encoding="utf-8")
    marks = [m.start() for m in re.finditer(r"MeshDefinition \w+ = ", src)] + [len(src)]
    for a, b in zip(marks, marks[1:]):
        size = re.search(r"LayerDefinition\.create\(\w+, (\d+), (\d+)\)", src[a:b])
        if not size:
            continue
        name = (re.findall(r"LayerDefinition (\w+)\(", src[:a]) or ["?"])[-1]
        root = Part("root")
        known = {"root": root}
        for var, parent, pname, cubes, kind, args in PART.findall(src[a:b]):
            try:
                v = floats(args) if args else []
            except ValueError:
                continue
            piv = tuple(v[:3]) if kind.startswith("offset") else (0, 0, 0)
            rot = tuple(v[3:6]) if kind == "offsetAndRotation" else tuple(v) if kind == "rotation" else (0, 0, 0)
            p = Part(pname, piv, rot)
            u = w = 0
            mir = False
            for tu, tv, m, box in CUBE.findall(cubes):
                if tu:
                    u, w = int(tu), int(tv)
                elif box:
                    f = floats(box)
                    p.boxes.append(Box("", *f[:6], mir, u, w))
                else:
                    mir = m != "false"
            known.get(parent, root).add(p)
            if var:
                known[var] = p
        yield name, root, int(size[1]), int(size[2])


def draw(root: Part, tex: np.ndarray, uvsize, view, size, fit=0.9, bg=(150, 170, 190), pose=None, focus=None, scale=None):
    """Orthographic render, one affine texture lookup per face. focus = part name to centre on."""
    W, H = size
    img = np.empty((H, W, 3), np.uint8)
    img[:] = bg
    zbuf = np.full((H, W), np.inf, np.float32)
    tr = world_transforms(root, pose or {})
    C = rot_matrix(math.radians(view[1]), 0, 0) @ rot_matrix(0, math.radians(view[0]), 0)
    light = np.array([0.3, -1.0, -0.5]); light /= np.linalg.norm(light)
    ky, kx = tex.shape[0] / uvsize[1], tex.shape[1] / uvsize[0]
    quads = []
    for p in root.walk():
        if p.name not in tr or p is root or p.name.startswith("blink") and not SHUT:
            continue
        R, t = tr[p.name]
        for b in p.boxes:
            x0, y0, z0, x1, y1, z1 = b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d
            regs = face_regions(b)
            for f, o, du, dv, n in (("top", (x0, y0, z1), (b.w, 0, 0), (0, 0, -b.d), (0, -1, 0)),
                                    ("bottom", (x0, y1, z1), (b.w, 0, 0), (0, 0, -b.d), (0, 1, 0)),
                                    ("west", (x0, y0, z1), (0, 0, -b.d), (0, b.h, 0), (-1, 0, 0)),
                                    ("north", (x0, y0, z0), (b.w, 0, 0), (0, b.h, 0), (0, 0, -1)),
                                    ("east", (x1, y0, z0), (0, 0, b.d), (0, b.h, 0), (1, 0, 0)),
                                    ("south", (x1, y0, z1), (-b.w, 0, 0), (0, b.h, 0), (0, 0, 1))):
                reg = regs[f]
                if b.mirror and f in ("west", "east"):
                    reg = regs["east" if f == "west" else "west"]
                quads.append((C @ (R @ np.array(o, float) + t), C @ R @ np.array(du, float), C @ R @ np.array(dv, float),
                              0.55 + 0.45 * abs(float(R @ np.array(n, float) @ -light)), reg, b.mirror, p.name))
    if not quads:
        return Image.fromarray(img)
    pts = np.array([q[0] + a * q[1] + c * q[2] for q in quads for a in (0, 1) for c in (0, 1)])[:, :2]
    if focus:
        lo = hi = np.array([(C @ tr[focus][1])[:2]])[0]
        sc = scale
        mid = lo
    else:
        lo, hi = np.percentile(pts, 0.5, 0), np.percentile(pts, 99.5, 0)
        sc = scale or fit * min(W / max(hi[0] - lo[0], 1), H / max(hi[1] - lo[1], 1))
        mid = (lo + hi) / 2
    for o, du, dv, shade, reg, mir, _ in quads:
        M = np.array([[du[0], dv[0]], [du[1], dv[1]]]) * sc
        det = M[0, 0] * M[1, 1] - M[0, 1] * M[1, 0]
        if abs(det) < 1e-3:
            continue
        ox, oy = (o[0] - mid[0]) * sc + W / 2, (o[1] - mid[1]) * sc + H / 2
        xs = [ox, ox + M[0, 0], ox + M[0, 1], ox + M[0, 0] + M[0, 1]]
        ys = [oy, oy + M[1, 0], oy + M[1, 1], oy + M[1, 0] + M[1, 1]]
        ax, bx = max(0, int(min(xs))), min(W, int(max(xs)) + 2)
        ay, by = max(0, int(min(ys))), min(H, int(max(ys)) + 2)
        if ax >= bx or ay >= by:
            continue
        px, py = np.arange(ax, bx)[None, :] + 0.5 - ox, np.arange(ay, by)[:, None] + 0.5 - oy
        a = (M[1, 1] * px - M[0, 1] * py) / det
        c = (-M[1, 0] * px + M[0, 0] * py) / det
        inside = (a >= 0) & (a < 1) & (c >= 0) & (c < 1)
        z = o[2] + a * du[2] + c * dv[2]
        inside &= z < zbuf[ay:by, ax:bx]
        if not inside.any():
            continue
        yy, xx = np.nonzero(inside)
        aa, cc = a[yy, xx], c[yy, xx]
        if mir:
            aa = 1 - aa
        tu = np.clip(((reg[0] + aa * (reg[2] - reg[0])) * kx).astype(int), 0, tex.shape[1] - 1)
        tv = np.clip(((reg[1] + cc * (reg[3] - reg[1])) * ky).astype(int), 0, tex.shape[0] - 1)
        col = tex[tv, tu]
        k = col[:, 3] > 25
        yy, xx, col = yy[k] + ay, xx[k] + ax, col[k]
        img[yy, xx] = (col[:, :3] * shade).astype(np.uint8)
        zbuf[yy, xx] = z[yy - ay, xx - ax]
    return Image.fromarray(img)


def snake(s):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", s).lower()


ALIASES = {"create_brute_layer": "orc_brute", "create_ravager_layer": "orc_ravager", "create_rider_layer": "warg_rider",
           "create_bonecaller_layer": "orc_bonecaller", "create_warboss_layer": "orc_warboss",
           "create_blade_layer": "dusk_blade", "create_archer_layer": "dusk_archer", "create_warden_layer": "dusk_warden",
           "create_hexweaver_layer": "hexweaver", "create_spellblade_layer": "duskborn_spellblade",
           "create_serpent_head": "stormthread_serpent", "create_serpent_segment": "stormthread_segment"}


def find_texture(stem: str, method: str):
    short = snake(method).removeprefix("create_").removesuffix("_layer")
    names = [ALIASES.get(snake(method), ""), short + "_slime", snake(method), snake(method).removesuffix("_layer"), snake(method).removeprefix("create_"),
             snake(stem).removesuffix("_model"), snake(stem).removesuffix("_rig")]
    for n in names:
        for d in ("kin/", "") if stem == "KinLayers" else ("", "wave/", "kin/", "wyrm/", "sea/"):
            f = TEX / f"{d}{n}.png"
            if f.exists():
                return n, f
    return names[0], None


def mobs():
    for path in sorted(CLIENT.rglob("*.java")):
        if path.stem in SKIP_FILES or "addOrReplaceChild" not in path.read_text(encoding="utf-8"):
            continue
        for method, root, tw, th in layers(path):
            name, tex = find_texture(path.stem, method)
            yield path.stem, method, name, root, tw, th, tex


def ground(root: Part):
    """Lowest point of the front half and of the back half at rest: y = 24 is the floor."""
    tr, pts = world_transforms(root, {}), []
    for p in root.walk():
        if p.name in tr:
            R, t = tr[p.name]
            pts += [R @ np.array((b.x + i * b.w, b.y + j * b.h, b.z + k * b.d)) + t for b in p.boxes for i in (0, 1) for j in (0, 1) for k in (0, 1)]
    pts = np.array(pts)
    mid = (pts[:, 2].min() + pts[:, 2].max()) / 2
    return pts[pts[:, 2] <= mid, 1].max(), pts[pts[:, 2] > mid, 1].max()


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    only = set(sys.argv[sys.argv.index("--only") + 1].split(",")) if "--only" in sys.argv else None
    tiles = []
    for stem, method, name, root, tw, th, tex in mobs():
        n = sum(len(p.boxes) for p in root.walk())
        if only and name not in only and method not in only:
            continue
        if "--stats" in sys.argv:
            print(f"{n:5d} {name:26s} {stem}.{method} {tw}x{th} {'' if tex else 'NO TEXTURE'}"
                  + (" low %.1f / %.1f" % ground(root) if n else ""))
        if tex is None or n == 0:
            continue
        t = np.asarray(Image.open(tex).convert("RGBA"))
        big = "--big" in sys.argv
        s = 700 if big else 300
        tile = Image.new("RGB", (s * 3, s))
        for i, v in enumerate(((35, 14), (0, 4), (90, 5))):
            tile.paste(draw(root, t, (tw, th), v, (s, s)), (i * s, 0))
        ImageDraw.Draw(tile).text((6, 4), f"{name}  {n} boxes", fill=(20, 20, 30))
        if big:
            tile.save(out / f"{name if stem != 'NithrakRig' and stem != 'RainmaneRig' else name + '_' + method}.png")
        else:
            tiles.append(tile)
    for k in range(0, len(tiles), 10):
        sheet = Image.new("RGB", (1800, (len(tiles[k:k + 10]) + 1) // 2 * 300))
        for i, t in enumerate(tiles[k:k + 10]):
            sheet.paste(t, (i % 2 * 900, i // 2 * 300))
        sheet.save(out / f"sheet_{k // 10:02d}.png")


if __name__ == "__main__":
    main()
