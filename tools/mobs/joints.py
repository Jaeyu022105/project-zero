"""Finds the knees, elbows, wrists and ankles of a finished body so that the game can bend them.

The builders draw a limb as a named part (leg_l, arm_r, ...) with the shin, the forearm and the foot hung under it as detail
parts. `rig(root)` follows each limb out to its far end, names every joint on the way (leg_l_j1, leg_l_j2, ...) and moves
what sits beyond a joint but was hung on the limb itself (greaves, cuffs, the weapon in the hand) under that joint, so it
bends along. Nothing moves at rest: every box keeps its place.
"""
from __future__ import annotations

import math
import re

import numpy as np

from mobmodel import Part, name_details, rot_matrix, world_transforms

LIMB = re.compile(r"(?:leg|arm\d?)_(?:[lr]|[fbm][lr]\d?)|(?:left|right)_(?:arm|leg)")
WORN = re.compile(r"(?:pauldron|spike|mantle|f\d_|sway).*")            # sits on the shoulder or swings by itself, whatever it reaches


def euler(R):
    """The (rx, ry, rz) that rot_matrix turns into R."""
    s = max(-1.0, min(1.0, -R[2][0]))
    ry = math.asin(s)
    if abs(s) > 0.99999:
        return math.atan2(-R[1][2], R[1][1]), ry, 0.0
    return math.atan2(R[2][1], R[2][2]), ry, math.atan2(R[1][0], R[0][0])


def corners(p, tr):
    for q in p.walk():
        R, t = tr[q.name]
        for b in q.boxes:
            for cx in (b.x, b.x + b.w):
                for cy in (b.y, b.y + b.h):
                    for cz in (b.z, b.z + b.d):
                        yield R @ np.array([cx, cy, cz], float) + t


def far(p, tr, origin):
    return max((float(np.linalg.norm(c - origin)) for c in corners(p, tr)), default=0.0)


def lean(p, tr, origin):
    return max(corners(p, tr), key=lambda c: float(np.linalg.norm(c - origin)), default=origin) - origin


def chain(limb, tr):
    """The joints of a limb in order. A weapon is not part of the limb: only detail parts and named bones count."""
    o = tr[limb.name][1]
    bones = [q for q in limb.walk() if not re.match(r"(hand|weapon|fist|staff|sceptre|line|shackle|pauldron|f\d_|knife|club|sling|sword|shield|spear|axe|greatblade|scale|seal|sway|wisp|\w+_wingtip)", q.name)]
    reach = 0.0
    for q in bones:
        for c in corners(Part(q.name, boxes=q.boxes), tr):
            reach = max(reach, float(np.linalg.norm(c - o)))
    out, q = [], limb
    while True:
        best, best_far = None, 0.0
        for c in q.children:
            if c not in bones:
                continue
            f = far(c, tr, o)
            if f > best_far and (np.linalg.norm(c.pivot) > 0.17 * reach or not out and np.linalg.norm(c.pivot) < 0.6):
                best, best_far = c, f
        if best is None or best_far < 0.72 * reach:
            return out
        if np.linalg.norm(best.pivot) > 0.17 * reach:
            out.append(best)
        q = best


def under(tr, parent, child_R, child_t):
    """Pivot and rotation that put a part at (child_R, child_t) when it hangs on `parent`."""
    R, t = tr[parent.name]
    return tuple(R.T @ (child_t - t)), euler(R.T @ child_R)


def rig(root: Part):
    """Names the joints and returns ["leg_l:leg_l_j1,leg_l_j2", ...]; a limb reaching out sideways is marked "leg_l~:"."""
    name_details(root)
    tr = world_transforms(root, {})
    out = []
    limbs = [p for p in root.walk() if LIMB.fullmatch(p.name)]
    for limb in limbs:
        js = chain(limb, tr)[:3]
        if not js:
            continue
        o = tr[limb.name][1]
        v = lean(limb, tr, o)
        sideways = limb.name.startswith("leg") and (abs(v[0]) > max(abs(v[1]) * 0.8, abs(v[2])) or any(c.name.endswith("_up") for c in limb.children))
        down = tr[js[0].name][1] - o
        bone = float(np.linalg.norm(down))
        axis = down / max(bone, 1e-6)
        R0, t0 = tr[limb.name]
        # what belongs beyond the first joint, but hangs on the limb itself
        if not sideways:
            stray = Part("?", (0, 0, 0))
            for b in list(limb.boxes):
                cs = [R0 @ np.array(c, float) + t0 - o for c in ((b.x, b.y, b.z), (b.x + b.w, b.y + b.h, b.z + b.d))]
                if min(float(c @ axis) for c in cs) > bone - 0.4:
                    limb.boxes.remove(b)
                    stray.boxes.append(b)
            if stray.boxes:
                stray.pivot, stray.rot = under(tr, js[0], R0, t0)
                js[0].children.append(stray)
            for c in list(limb.children):
                if c is js[0] or c.name.endswith("_up") or WORN.fullmatch(c.name):
                    continue
                Rc, tc = tr[c.name]
                d = float((tc - o) @ axis)
                if d < bone + 0.3:
                    continue
                to = js[0]
                if len(js) > 1:
                    a2 = tr[js[1].name][1] - tr[js[0].name][1]
                    if float((tc - tr[js[0].name][1]) @ a2) / max(float(np.linalg.norm(a2)), 1e-6) > np.linalg.norm(a2) - 0.8:
                        to = js[1]
                limb.children.remove(c)
                c.pivot, c.rot = under(tr, to, Rc, tc)
                to.children.append(c)
        for i, j in enumerate(js, 1):
            if re.fullmatch(r"d\d+", j.name):
                old = j.name
                j.name = f"{limb.name}_j{i}"
                tr[j.name] = tr.pop(old)
        name_details(root)
        tr = world_transforms(root, {})
        out.append(f"{limb.name}{'~' if sideways else ''}:" + ",".join(j.name for j in js))
    return out
