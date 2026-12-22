"""Checks that paired horns, antlers, tusks, ears and crown spikes spread away from the middle of the head.

Run from the repo root:  python tools/mobs/check_horns.py [-v]

Reads the generated model code in src/main/java/com/projectzero/client, so it covers every mob whichever
generator wrote it. For each part on one side of the head it compares the x of the root with the x of the tip.
Lists the parts that lean inward and exits with 1 if there are any; -v prints every part it measured.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

import numpy as np

from mobmodel import rot_matrix

CLIENT = Path(__file__).resolve().parents[2] / "src/main/java/com/projectzero/client"
NAMES = re.compile(r"(?:^|_)(?:horns?\d?|antler|tusk|tine|ear|spike)(?:_|$)")
# Not a pair on a head: a horned staff held in one hand (its own middle is the staff), seed burrs all round.
SKIP = {("OrcModel", "staff_left_horn"), ("OrcModel", "staff_right_horn"), ("PoisonSeedModel", None)}
PART = re.compile(r'(?:PartDefinition (\w+) = )?([\w.()"]+?)\.addOrReplaceChild\(\s*"([^"]+)",\s*'
                  r'(CubeListBuilder.*?),\s*PartPose\.(\w+)(?:\(([^;]*?)\))?\);', re.S)


def floats(text):
    return [float(x.strip().rstrip("F")) for x in text.split(",") if x.strip()]


def measure(path):
    """Yields (layer method, part name, root x, tip x, length) for every matching part of one Java file."""
    src = path.read_text(encoding="utf-8")
    starts = [m.start() for m in re.finditer(r"MeshDefinition \w+ = ", src)] + [len(src)]
    for a, b in zip(starts, starts[1:]):
        layer = (re.findall(r"LayerDefinition (\w+)\(", src[:a]) or ["?"])[-1]
        world = {"root": (np.eye(3), np.zeros(3))}
        for var, parent, name, cubes, kind, args in PART.findall(src[a:b]):
            got = re.search(r'getChild\("(\w+)"\)$', parent)
            key = '"' + got[1] if got else parent
            if key not in world:
                world[key] = world["root"]      # a vanilla humanoid part: only the x offset of its children matters
            R, t = world[key]
            try:
                v = floats(args) if args else []
            except ValueError:                  # hand-written code with computed positions
                continue
            pivot = np.array(v[:3] if kind.startswith("offset") else (0, 0, 0), float)
            rot = v[3:6] if kind == "offsetAndRotation" else v if kind == "rotation" else (0, 0, 0)
            Rw, tw = R @ rot_matrix(*rot), t + R @ pivot
            world['"' + name] = (Rw, tw)
            if var:
                world[var] = (Rw, tw)
            boxes = [floats(x)[:6] for x in re.findall(r"addBox\(([-\d.F, ]+)", cubes)]
            if not boxes or not NAMES.search(name):
                continue
            box = np.array(max(boxes, key=lambda q: max(q[3:6])))
            lo, size = box[:3], box[3:]
            axis = int(np.argmax(np.maximum(abs(lo), abs(lo + size))))     # the way it reaches from its pivot
            near, far = lo + size / 2, lo + size / 2
            near[axis], far[axis] = sorted((lo[axis], lo[axis] + size[axis]), key=abs)
            yield layer, name, (tw + Rw @ near)[0], (tw + Rw @ far)[0], size[axis]


def main():
    bad = seen = 0
    for path in sorted(CLIENT.rglob("*.java")):
        for layer, name, x0, x1, length in measure(path):
            if abs(x0) < 0.3 or (path.stem, name) in SKIP or (path.stem, None) in SKIP:
                continue
            seen += 1
            inward = (x0 - x1) * np.sign(x0) > 0.12 * length
            bad += inward
            if inward or "-v" in sys.argv:
                print(f"{'INWARD' if inward else 'ok    '} {path.stem}.{layer} {name}: x {x0:.1f} -> {x1:.1f}")
    print(f"{seen} parts checked, {bad} lean inward")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
