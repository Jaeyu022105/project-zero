"""Body pieces shared by the full-detail mob models (the owner's "option C" level of detail, HANDOFF 2026-12-24).

Every piece adds boxes and unnamed child parts to a part that the Java animator already moves, so a model can gain
fur, faces, fingers, joints and plates without any change to its pose code. Unnamed parts are called "?" here and
get short names (d0, d1, ...) in mobmodel.pack(); the animators never look those up.

Coordinates as in mobmodel.py: y down, front is -z, +x is the mob's left. s is +1 for the left side and -1 for the
right; x positions are given for the left side and flipped for the right.
Rotation reminders: a lock hanging down (+y) swings its tip backwards with +rx and outwards with rz = s * -angle.
A spike standing up (-y) leans backwards with -rx and outwards with rz = s * +angle.
"""
from __future__ import annotations

import math
import random

from mobmodel import Part


def kid(parent: Part, pivot=(0, 0, 0), rot=(0, 0, 0)) -> Part:
    return parent.add(Part("?", tuple(pivot), tuple(rot)))


def sb(p: Part, mat, s, x, y, z, w, h, d):
    """A box given for the left side; s = -1 flips it to the right."""
    p.box(mat, x if s > 0 else -x - w, y, z, w, h, d, s < 0)
    return p


def sides():
    return (("left", 1), ("right", -1))


# ------------------------------------------------------------------------------------------------ hair and fur

def lock(parent, mat, at, rot, w, l, t=1.0, tip=None, up=False):
    """One tapering lock of hair hanging from `at` (standing up from it when up=True)."""
    p = kid(parent, at, rot)
    a, b = l * 0.64, l * 0.46
    if up:
        p.box(mat, -w / 2, -a, -t / 2, w, a, t)
        p.box(tip or mat, -w * 0.29, -l, -t * 0.32, w * 0.58, b, t * 0.64)
    else:
        p.box(mat, -w / 2, 0, -t / 2, w, a, t)
        p.box(tip or mat, -w * 0.29, l - b, -t * 0.32, w * 0.58, b, t * 0.64)
    return p


def coat(p, mat, half_w, ys, zs, l, w=2.2, t=0.9, lean=0.6, out=0.22, tip=None, half_at=None):
    """Rows of locks lying over both flanks. ys: row heights, zs: (first, last, count) along the body.
    half_at(y, z) may give the half width of the body at a point."""
    z0, z1, n = zs
    for r, y in enumerate(ys):
        for i in range(n):
            z = z0 + (z1 - z0) * (i + (0.5 if r % 2 else 0.0)) / max(1, n - 0.5)
            hw = half_at(y, z) if half_at else half_w
            k = 0.86 + 0.28 * ((i * 7 + r * 5) % 4) / 3
            for s in (1, -1):
                q = lock(p, mat, (s * (hw - t * 0.15), y, z), (lean, 0, s * -out), t, l * k, w, tip)
                del q


def ridge(p, mat, y, zs, h, w=1.8, t=1.2, lean=-0.9, fan=0.0, cols=1, tip=None, grow=None):
    """A crest of locks standing along the spine and lying back. cols > 1 spreads them sideways."""
    z0, z1, n = zs
    for i in range(n):
        f = i / max(1, n - 1)
        k = grow(f) if grow else 1.0
        for c in range(cols):
            o = c - (cols - 1) / 2
            lock(p, mat, (o * w * 0.9, y + abs(o) * w * 0.22, z0 + (z1 - z0) * f), (lean, 0, o * fan),
                 w, h * k * (1.0 - 0.12 * abs(o)), t, tip, up=True)


def ruff(p, mat, r, z, n, l, a0=-2.4, a1=2.4, lean=-0.75, w=2.4, t=1.2, alt=None, y=0.0, squash=1.0):
    """A wreath of locks around a neck, each pointing out and swept back. Angle 0 is straight up."""
    for i in range(n):
        a = a0 + (a1 - a0) * i / max(1, n - 1)
        lock(p, alt if alt and i % 2 else mat, (r * math.sin(a), y - r * squash * math.cos(a), z), (lean, 0, a), w,
             l * (1.0 if i % 2 else 0.84), t, up=True)


def beard(p, mat, at, n, l, spread=0.9, w=1.1, t=0.9, lean=0.3, tip=None):
    for i in range(n):
        o = i - (n - 1) / 2
        lock(p, mat, (at[0] + o * spread, at[1], at[2] + abs(o) * 0.5), (lean, 0, -o * 0.08), w, l * (1 - 0.16 * abs(o)), t, tip)


# ------------------------------------------------------------------------------------------------ faces

# Eyes that are a light and not an eye (ghosts, golems, the dead, dolls, stars), and fish: these never blink.
LIDLESS = {"spirit_glow", "berry_glow", "soul_flame", "glass_glow", "rune_glow", "fungus_glow", "leech_glow", "fin_glow", "ray_light",
           "glint", "sw_eye", "mw_gaze", "rt_soul", "lp_mask", "lp_eye", "ll_black", "ll_ghost", "ll_spark", "cf_white", "lc_wisp",
           "ws_star", "hc_eye", "rune", "glow", "void", "eye_salt", "eye_blue"}


def eyelid(part, mat, box, grow=0.14, front=0.0):
    """An upper eyelid over an eye box (x, y, z, w, h, d): a cover hinged at its top edge. The game hides it, and rolls it
    down over the eye to blink, squint, wince and sleep (client/life/CreatureLife)."""
    x, y, z, w, h, d = box
    p = part.add(Part("?lid", (x + w / 2, y - grow, z + d / 2)))
    p.box(mat, -w / 2 - grow, 0, -d / 2 - grow - front, w + 2 * grow, h + 2 * grow, d + 2 * grow + front)
    return p


def eye(head, s, at, w, h, mats, yaw=0.28, tilt=0.2, brow=None, slit=None, deep=0.6, lid=0.0, lift=1.0, blink=None):
    """An eye that is seen from the front: a dark socket turned a little outward, the eyeball standing in it, an
    optional slit pupil and a heavy brow slanting down to the nose. mats = (socket, eye). blink: the eyelid's material,
    False for none; by default the first material of the head, unless the eye is one of LIDLESS."""
    e = kid(head, (s * at[0], at[1], at[2]), (0, s * -yaw, s * -tilt))
    e.box(mats[0], -w / 2 - 0.4, -h / 2 - 0.35, -deep * 0.5, w + 0.8, h + 0.8, 1.0, s < 0)
    e.box(mats[1], -w / 2, -h / 2 + lid, -deep * 0.5 - 0.35, w, h - lid, 0.6, s < 0)
    if slit:
        e.box(slit, -w * 0.12, -h / 2 + lid, -deep * 0.5 - 0.45, w * 0.24, h - lid, 0.3, s < 0)
    if brow:
        b = kid(head, (s * at[0], at[1] - h / 2 - 0.35 * lift, at[2] - 0.1), (0.12, s * -yaw, s * -(tilt + 0.1)))
        b.box(brow, -w / 2 - 0.7, -0.75, -0.95, w + 1.4, 1.0, 1.9, s < 0)
        b.box(brow, -w / 2 - 0.1, -1.25, -0.4, w + 0.4, 0.7, 1.5, s < 0)
    if blink is None:
        blink = mats[1] not in LIDLESS and (head.boxes[0].mat if head.boxes else brow or mats[0])
    if blink:
        eyelid(e, blink, (-w / 2, -h / 2, -deep * 0.5 - 0.35, w, h, 0.6), front=0.2)
    return e


def teeth(p, mat, s, x, y, zs, h, up=False, w=0.5, d=0.6, dx=0.0):
    """A row of pointed teeth along one side of a jaw. Upper teeth hang from y, lower ones stand on it (up)."""
    z0, z1, n = zs
    for i in range(n):
        f = i / max(1, n - 1)
        hh = h * (1.0 - 0.3 * (i % 2)) * (1.0 - 0.25 * f)
        sb(p, mat, s, x + dx * f, y - hh if up else y, z0 + (z1 - z0) * f, w, hh, d)


def fang(p, mat, at, h, w=0.8, rot=(0, 0, 0), up=False):
    f = kid(p, at, rot)
    d = -1 if up else 1
    f.box(mat, -w / 2, min(0, d * h * 0.6), -w / 2, w, h * 0.6, w)
    f.box(mat, -w * 0.3, min(d * h * 0.5, d * h), -w * 0.3, w * 0.6, h * 0.5, w * 0.6)
    return f


def muzzle(head, m, z0, l, w0, w1, h0, h1, y, nose=1.0, steps=3, tooth_n=4, fang_h=2.0, whisk=None, snarl=2):
    """A stepped, tapering upper muzzle from z0 forward: bridge, nose with nostrils, black lips, teeth, wrinkles.
    m: dict with fur, dark, nose, socket, lip, tooth. Returns the z of the tip."""
    for i in range(steps):
        f = i / max(1, steps - 1)
        w, h, sl = w0 + (w1 - w0) * f, h0 + (h1 - h0) * f, l / steps
        head.box(m["fur"], -w / 2, y + (h0 - h) * 0.35, z0 - sl * (i + 1), w, h, sl + 0.6)
    tip, top = z0 - l, y + (h0 - h1) * 0.35
    b = kid(head, (0, y - 0.25, z0 + 0.4), (math.atan2((h0 - h1) * 0.35, l), 0, 0))
    b.box(m["dark"], -w1 * 0.32, -0.35, -l - 0.1, w1 * 0.64, 0.9, l + 0.4)
    for i in range(snarl):
        k = kid(head, (0, y + 0.05 + i * 0.2, z0 - 0.8 - i * 1.3), (0.5, 0, 0))
        ww = w0 + (w1 - w0) * (0.2 + 0.25 * i) - 0.5
        k.box(m["dark"], -ww / 2, -0.5, -0.35, ww, 0.9, 0.7)
    n = nose
    head.box(m["nose"], -n * 0.95, top - 0.35 * n, tip - 0.75 * n, n * 1.9, n * 1.2, n * 1.2)
    for s in (1, -1):
        sb(head, m["socket"], s, n * 0.22, top + 0.1 * n, tip - 0.85 * n, n * 0.5, n * 0.42, 0.3)
    bot = y + (h0 - h1) * 0.35 + h1
    head.box(m["lip"], -0.22, top + n * 0.8, tip - 0.2, 0.44, max(0.3, bot - top - n * 0.8), 0.4)
    for s in (1, -1):
        sb(head, m["lip"], s, w1 / 2 - 0.35, bot - 0.75, tip + 0.1, 0.5, 0.95, l * 0.92)
        if fang_h:
            fang(head, m["tooth"], (s * (w1 / 2 - 0.5), bot - 0.2, tip + 0.7), fang_h, 0.75)
            sb(head, m["tooth"], s, 0.15, bot - 0.1, tip + 0.05, 0.45, 0.7, 0.45)
            sb(head, m["tooth"], s, 0.75, bot - 0.1, tip + 0.05, 0.4, 0.6, 0.45)
        if tooth_n:
            teeth(head, m["tooth"], s, w1 / 2 - 0.55, bot - 0.1, (tip + 1.7, z0 - 0.8, tooth_n), 0.95, dx=(w0 - w1) * 0.35)
        if whisk:
            for i in range(3):
                h = kid(head, (s * (w1 / 2), y + h0 * 0.5 + i * 0.4, tip + 1.2 + i * 0.4), (0, s * (0.5 + i * 0.12), s * (0.15 - i * 0.16)))
                sb(h, whisk, s, 0, -0.08, -0.08, l * 0.9, 0.16, 0.16)
    return tip


def lower_jaw(jaw, m, l, w0, w1, h=1.6, tooth_n=3, fang_h=1.6, tongue=True, z=0.0):
    """The lower jaw, reaching forward (-z) from its pivot: lips, gum, tongue, teeth standing up."""
    jaw.box(m["fur"], -w0 / 2, 0, z - l * 0.55, w0, h, l * 0.55 + 0.6)
    jaw.box(m["fur"], -w1 / 2, 0.1, z - l, w1, h * 0.82, l * 0.5)
    jaw.box(m["dark"], -w1 * 0.3, h * 0.7, z - l * 0.9, w1 * 0.6, h * 0.45, l * 0.6)
    if "mouth" in m:
        jaw.box(m["mouth"], -w1 / 2 + 0.3, -0.25, z - l + 0.3, w1 - 0.6, 0.5, l)
        if tongue:
            jaw.box(m["tongue"], -w1 * 0.27, -0.6, z - l * 0.86, w1 * 0.54, 0.5, l * 0.78)
    for s in (1, -1):
        sb(jaw, m["lip"], s, w1 / 2 - 0.3, -0.3, z - l + 0.2, 0.45, 0.7, l * 0.9)
        if fang_h:
            fang(jaw, m["tooth"], (s * (w1 / 2 - 0.55), 0.1, z - l + 0.5), fang_h, 0.7, up=True)
        if tooth_n:
            teeth(jaw, m["tooth"], s, w1 / 2 - 0.55, 0.1, (z - l + 1.6, z - l * 0.35, tooth_n), 0.85, up=True)


def ear(e, s, mat, inner, w, h, d=0.9, tip=None, tuft=None, notch=False):
    """A pointed ear standing on part e, cupped open to the front."""
    e.box(mat, -w / 2, -h * 0.55, -d / 2, w, h * 0.55 + 0.4, d, s < 0)
    e.box(mat, -w * 0.36, -h * 0.84, -d * 0.42, w * 0.72, h * 0.36, d * 0.84, s < 0)
    e.box(tip or mat, -w * 0.18, -h, -d * 0.32, w * 0.36, h * 0.24, d * 0.64, s < 0)
    e.box(inner, -w * 0.28, -h * 0.66, -d / 2 - 0.12, w * 0.56, h * 0.62, 0.3, s < 0)
    if notch:
        sb(e, inner, s, w * 0.3, -h * 0.42, -d * 0.3, w * 0.24, 0.7, d * 0.7)
    if tuft:
        for i in range(2):
            lock(e, tuft, (s * (i - 0.5) * w * 0.4, 0.2, -d * 0.5), (-0.35, 0, s * (i - 0.5) * 0.5), w * 0.3, h * 0.4, 0.5, up=True)


def human_face(head, m, w, h, d, z=None, eye_y=0.56, eye_w=1.25, eye_h=0.75, nose=1.0, gaunt=False, mouth=True, ears=0.0,
               slit=None, tilt=0.12, brow=True):
    """A face on a skull box of w x h x d (pivot at the neck, skull above it): brow, eyes in sockets, nose, cheekbones,
    lips, chin, ears. m: skin, dark, socket, eye, lip, tooth(optional), brow(optional)."""
    z = -d / 2 if z is None else z
    ey = -h * eye_y
    for s in (1, -1):
        eye(head, s, (w * 0.24, ey, z), eye_w, eye_h, (m["socket"], m["eye"]), yaw=0.12, tilt=tilt, deep=0.5,
            brow=m.get("brow", m["dark"]) if brow else None, slit=slit, blink=m.get("blink"))
        c = kid(head, (s * w * 0.30, ey + h * 0.17, z), (0.1, s * -0.35, s * 0.2))
        c.box(m["skin"], -w * 0.15, -0.4, -0.45, w * 0.30, 0.9, 1.2, s < 0)                   # cheekbone
        if gaunt:
            sb(head, m["dark"], s, w * 0.28, ey + h * 0.24, z - 0.12, w * 0.16, h * 0.2, 0.4)  # hollow cheek
        sb(head, m["skin"], s, w * 0.36, -h * 0.26, z + 0.1, w * 0.17, h * 0.26, d * 0.5)      # jaw corner
        if ears:
            e = kid(head, (s * w / 2, ey + 0.2, z + d * 0.55), (0, s * -0.35, 0))
            sb(e, m["skin"], s, -0.2, -0.9 * ears, -0.5 * ears, 0.6 * ears + 0.2, 2.0 * ears, 1.3 * ears)
            sb(e, m["dark"], s, 0.6 * ears - 0.1, -0.5 * ears, -0.3 * ears, 0.2, 1.1 * ears, 0.7 * ears)
    n = kid(head, (0, ey - 0.2, z), (-0.22, 0, 0))
    n.box(m["skin"], -0.45 * nose, 0, -0.75 * nose, 0.9 * nose, h * 0.22, 1.0 * nose)
    n.box(m["skin"], -0.7 * nose, h * 0.15, -1.0 * nose, 1.4 * nose, h * 0.10, 1.2 * nose)
    if mouth:
        my = -h * 0.17
        head.box(m["lip"], -w * 0.22, my - 0.1, z - 0.35, w * 0.44, 0.45, 0.5)
        head.box(m["socket"], -w * 0.19, my + 0.3, z - 0.22, w * 0.38, 0.35, 0.4)
        head.box(m["lip"], -w * 0.17, my + 0.6, z - 0.32, w * 0.34, 0.4, 0.5)
        if "tooth" in m:
            for i in range(4):
                head.box(m["tooth"], -w * 0.16 + i * w * 0.085, my + 0.28, z - 0.3, w * 0.06, 0.35, 0.3)
        head.box(m["skin"], -w * 0.16, -h * 0.07, z - 0.35, w * 0.32, h * 0.10, 0.8)           # chin


# ------------------------------------------------------------------------------------------------ limbs

def limb(p, mat, l, w0, w1, d0=None, d1=None, s=1, z=0.0, cuts=2, y=0.0):
    """A tapering limb hanging from y: `cuts` overlapping sections instead of one straight post."""
    d0, d1 = d0 or w0, d1 or w1
    for i in range(cuts):
        f = i / max(1, cuts - 1) if cuts > 1 else 0
        w, d, sl = w0 + (w1 - w0) * f, d0 + (d1 - d0) * f, l / cuts
        p.box(mat, -w / 2, y + sl * i - (0.3 if i else 0.0), z - d / 2, w, sl + 0.5, d, s < 0)


def leg(hip, s, height, segs, joints=None):
    """A bent leg under `hip`, solved so that the last joint ends `height` below the hip.
    segs: list of (lean, share, w0, w1, d0, d1, mat); lean is the angle of that bone against the vertical in the
    model at rest (+ = its lower end goes back). Returns the parts, one per bone, plus a foot part standing upright."""
    drop = sum(math.cos(a) * n for a, n, *_ in segs)
    parts, prev, prev_a, at = [], hip, 0.0, (0, 0, 0)
    for i, (a, n, w0, w1, d0, d1, mat) in enumerate(segs):
        l = n * height / drop
        q = kid(prev, at, (a - prev_a, 0, 0))
        limb(q, mat, l, w0, w1, d0, d1, s)
        if joints and i:
            q.box(joints, -w0 * 0.42, -0.9, -d0 * 0.55 if segs[i - 1][0] < a else d0 * 0.1, w0 * 0.84, 1.8, d0 * 0.45, s < 0)
        parts.append(q)
        prev, prev_a, at = q, a, (0, l, 0)
    foot = kid(prev, at, (-prev_a, 0, 0))
    parts.append(foot)
    return parts


def paw(f, s, w, l, mat, dark, claw, toes=4, h=1.6, cl=1.0, y=0.0):
    """A paw whose sole is `h` below part f: wrist, knuckles, separate toes with claws. f stands upright."""
    y += h
    f.box(mat, -w * 0.42, y - h, -l * 0.45, w * 0.84, h, l * 0.75, s < 0)
    tw = w / toes
    for i in range(toes):
        mid = 1.0 - abs(i - (toes - 1) / 2) / toes
        x, z = -w / 2 + i * tw, -l * (0.55 + 0.18 * mid)
        f.box(dark, x + 0.06, y - h * 0.72, z, tw - 0.12, h * 0.72, l * 0.5, s < 0)
        f.box(claw, x + tw * 0.28, y - h * 0.42, z - cl * 0.8, tw * 0.44, h * 0.42, cl, s < 0)


def hoof(f, s, w, mat, dark, h=2.0, cloven=True, feather=None, y=0.0):
    """A hoof whose sole is `h` below part f."""
    y += h
    if cloven:
        for x in (-w / 2, 0.08):
            f.box(mat, x, y - h * 0.7, -w * 0.62, w / 2 - 0.08, h * 0.7, w * 1.1, s < 0)
            f.box(mat, x + w * 0.08, y - h * 0.4, -w * 0.82, w * 0.3, h * 0.4, w * 0.3, s < 0)
        f.box(dark, -w * 0.35, y - h * 0.55, w * 0.42, w * 0.7, h * 0.35, w * 0.25, s < 0)      # dew claws
    else:
        f.box(mat, -w / 2, y - h * 0.6, -w * 0.62, w, h * 0.6, w * 1.12, s < 0)
        f.box(mat, -w * 0.42, y - h * 0.95, -w * 0.48, w * 0.84, h * 0.4, w * 0.9, s < 0)
    if feather:
        for i in range(5):
            a = -2.2 + i * 1.1 + math.pi
            lock(f, feather, (math.sin(a) * w * 0.42, y - h * 1.15, -math.cos(a) * w * 0.42),
                 (math.cos(a) * -0.35, 0, math.sin(a) * -0.35), w * 0.5, h * 0.95, 0.6)


def bird_foot(f, s, l, mat, claw, w=0.7, back=True, y=0.0):
    """Three toes forward and one back, each with a knuckle and a claw. The sole is at y."""
    for a in (-0.5, 0.0, 0.5):
        t = kid(f, (0, y - w * 0.5, 0), (0, a, 0))
        t.box(mat, -w / 2, -w * 0.5, -l * 0.62, w, w, l * 0.7)
        t.box(mat, -w * 0.4, -w * 0.35, -l * 0.95, w * 0.8, w * 0.8, l * 0.4)
        t.box(claw, -w * 0.25, -w * 0.1, -l * 1.2, w * 0.5, w * 0.6, l * 0.3)
    if back:
        t = kid(f, (0, y - w * 0.5, 0), (0, math.pi, 0))
        t.box(mat, -w / 2, -w * 0.4, -l * 0.45, w, w * 0.9, l * 0.5)
        t.box(claw, -w * 0.25, -w * 0.1, -l * 0.68, w * 0.5, w * 0.6, l * 0.28)


def hand(p, s, w, mat, nail=None, fingers=4, fl=2.2, curl=0.35, thumb=True, palm=1.9, y=0.0, splay=0.08, claw=0.7, d=None):
    """A hand hanging down from y: palm, knuckles, two-jointed fingers side by side front to back, a thumb in front."""
    d = d or w * 1.05
    p.box(mat, -w * 0.32, y, -d / 2, w * 0.64, palm, d, s < 0)
    fw = d / fingers
    for i in range(fingers):
        o = i - (fingers - 1) / 2
        f = kid(p, (s * w * 0.06, y + palm - 0.1, o * fw), (o * splay, 0, s * curl * 0.55))
        k = 1.0 - 0.13 * abs(o)
        f.box(mat, -fw * 0.42, 0, -fw * 0.42, fw * 0.84, fl * 0.55 * k, fw * 0.84, s < 0)
        g = kid(f, (0, fl * 0.5 * k, 0), (0, 0, s * curl))
        g.box(mat, -fw * 0.36, 0, -fw * 0.36, fw * 0.72, fl * 0.5 * k, fw * 0.72, s < 0)
        if nail:
            g.box(nail, -fw * 0.22, fl * 0.46 * k, -fw * 0.22, fw * 0.44, claw, fw * 0.44, s < 0)
    if thumb:
        t = kid(p, (s * -w * 0.1, y + palm * 0.35, -d / 2 + 0.2), (-0.55, 0, s * 0.15))
        t.box(mat, -fw * 0.45, 0, -fw * 0.45, fw * 0.9, fl * 0.62, fw * 0.9, s < 0)
        if nail:
            t.box(nail, -fw * 0.25, fl * 0.58, -fw * 0.25, fw * 0.5, claw * 0.8, fw * 0.5, s < 0)


def fist(p, s, w, mat, dark, y=0.0, h=2.4):
    """A closed hand around a grip: four curled fingers in front, the thumb across them."""
    p.box(mat, -w * 0.45, y, -w * 0.4, w * 0.9, h, w * 0.85, s < 0)
    for i in range(4):
        p.box(mat if i % 2 else dark, -w * 0.5, y + 0.15 + i * h * 0.235, -w * 0.62, w, h * 0.2, w * 0.34, s < 0)
    t = kid(p, (s * -w * 0.42, y + h * 0.2, -w * 0.3), (0.5, 0, 0))
    t.box(mat, -w * 0.13, 0, -w * 0.42, w * 0.26, h * 0.3, w * 0.62, s < 0)


def boot(f, s, w, l, mat, trim, h=2.6, y=0.0, sole=None, toe=True):
    """A boot whose sole is at y: shaft, stitched cuff, instep, toe cap, heel."""
    f.box(mat, -w * 0.46, y - h, -w * 0.46, w * 0.92, h, w * 0.95, s < 0)
    f.box(trim, -w * 0.53, y - h - 0.2, -w * 0.53, w * 1.06, 0.8, w * 1.08, s < 0)
    f.box(mat, -w * 0.5, y - h * 0.5, -l * 0.62, w, h * 0.5, l, s < 0)
    if toe:
        f.box(trim, -w * 0.42, y - h * 0.42, -l * 0.78, w * 0.84, h * 0.4, l * 0.24, s < 0)
    f.box(sole or trim, -w * 0.53, y - 0.45, -l * 0.7, w * 1.06, 0.45, l * 1.1, s < 0)


# ------------------------------------------------------------------------------------------------ armour and cloth

def rivets(p, mat, pts, r=0.5):
    for x, y, z in pts:
        p.box(mat, x - r / 2, y - r / 2, z - r / 2, r, r, r)


def pauldron(parent, s, at, w, d, mat, trim, lames=3, tilt=0.32, h=1.5):
    """A layered shoulder: overlapping plates that step down the arm, each with a lit rim."""
    p = kid(parent, (s * at[0], at[1], at[2]), (0, 0, s * tilt))
    p.box(mat, -w * 0.38, -h * 1.1, -d * 0.42, w * 0.76, h * 0.7, d * 0.84, s < 0)
    for i in range(lames):
        q = kid(p, (s * i * 0.35, i * h * 0.72, 0), (0, 0, s * (0.12 * i - 0.05)))
        ww, dd = w * (1.0 - 0.06 * i), d * (1.0 - 0.05 * i)
        sb(q, mat, s, -ww / 2, -h * 0.55, -dd / 2, ww, h, dd)
        sb(q, trim, s, -ww / 2 - 0.12, h * 0.38, -dd / 2 - 0.15, ww + 0.3, 0.4, dd + 0.3)
    return p


def lames(p, mat, trim, w, d, y, h, n, flare=0.3, z=0.0):
    """Stacked horizontal plates (a fauld, a gorget, a segmented belly), each one wider than the one above."""
    for i in range(n):
        ww, dd = w + i * flare * 2, d + i * flare * 2
        p.box(mat, -ww / 2, y + i * h, z - dd / 2, ww, h + 0.25, dd)
        if trim:
            p.box(trim, -ww / 2 - 0.1, y + (i + 1) * h - 0.1, z - dd / 2 - 0.1, ww + 0.2, 0.35, dd + 0.2)


def cuff(p, s, mat, trim, y, h, w, d=None, ridge_=True):
    """A bracer or greave: a plate wrapped round a limb with raised rims and a ridge."""
    d = d or w
    p.box(mat, -w / 2, y, -d / 2, w, h, d, s < 0)
    p.box(trim, -w / 2 - 0.2, y - 0.1, -d / 2 - 0.2, w + 0.4, 0.55, d + 0.4, s < 0)
    p.box(trim, -w / 2 - 0.2, y + h - 0.45, -d / 2 - 0.2, w + 0.4, 0.55, d + 0.4, s < 0)
    if ridge_:
        p.box(mat, -w * 0.16, y + 0.4, -d / 2 - 0.5, w * 0.32, h - 0.8, 0.7, s < 0)


def belt(p, mat, metal, w, d, y, h=1.2, pouch=None, z=0.0):
    p.box(mat, -w / 2, y, z - d / 2, w, h, d)
    p.box(metal, -h * 0.75, y - 0.2, z - d / 2 - 0.35, h * 1.5, h + 0.4, 0.5)
    p.box(mat, -h * 0.35, y + 0.15, z - d / 2 - 0.5, h * 0.7, h - 0.3, 0.3)
    for x in (-0.36, -0.22, 0.24, 0.38):
        p.box(metal, x * w - 0.2, y + h * 0.35, z - d / 2 - 0.15, 0.4, 0.4, 0.3)
    if pouch:
        for x, ww in ((0.33, 2.0), (-0.44, 1.7)):
            p.box(pouch, x * w - ww / 2, y + h * 0.5, z - d / 2 - 1.1, ww, 2.2, 1.3)
            p.box(mat, x * w - ww / 2 - 0.1, y + h * 0.4, z - d / 2 - 1.25, ww + 0.2, 0.9, 1.45)
            p.box(metal, x * w - 0.2, y + h * 0.5 + 0.7, z - d / 2 - 1.4, 0.4, 0.45, 0.3)


def drape(p, mat, w, l, n, at=(0, 0, 0), rx=0.05, t=0.45, hem=None, rag=0.0, seed=1, flare=0.0, face=0.0, fold=0.35, alt=None):
    """Hanging cloth in `n` pleats of slightly different depth; rag > 0 gives a torn hem. face turns it about y."""
    rng = random.Random(seed)
    root = kid(p, at, (0, face, 0)) if face else kid(p, at)
    sw = w / n
    for i in range(n):
        o = i - (n - 1) / 2
        q = kid(root, (o * sw, 0, (i % 2) * fold - fold / 2), (rx, 0, -o / max(1, n) * flare))
        ll = l * (1.0 - rag * rng.random())
        m = alt if alt and i % 2 else mat
        q.box(m, -sw * 0.55, 0, -t / 2, sw * 1.1, ll * 0.7, t)
        q.box(m, -sw * (0.55 + flare * 0.2), ll * 0.68, -t * 0.65, sw * (1.1 + flare * 0.4), ll * 0.32, t * 1.3)
        if hem:
            q.box(hem, -sw * (0.55 + flare * 0.2) - 0.03, ll - 0.6, -t * 0.65 - 0.08, sw * (1.1 + flare * 0.4) + 0.06, 0.6, t * 1.3 + 0.16)
        elif rag:
            for k in range(2):
                q.box(m, -sw * 0.45 + k * sw * 0.5, ll - 0.1, -t * 0.4, sw * 0.32, l * rag * (0.25 + 0.5 * rng.random()), t * 0.8)
    return root


def skirt(p, mat, w, d, y, l, n=4, **kw):
    """Pleated cloth all the way round a hip of w x d."""
    for face, ww, off in ((0, w, d / 2), (math.pi, w, d / 2), (math.pi / 2, d, w / 2), (-math.pi / 2, d, w / 2)):
        drape(p, mat, ww, l, max(2, round(n * ww / w)), at=(-math.sin(face) * off, y, -math.cos(face) * off), face=face,
              rx=kw.get("lean", -0.10), seed=int(face * 10) + 7, **{k: v for k, v in kw.items() if k != "lean"})


def straps(p, mat, metal, w, d, y0, y1, s=1):
    """A bandolier across the chest and down the back, with a buckle."""
    n = 5
    for face in (-1, 1):
        for i in range(n):
            f = (i + 0.5) / n
            x = s * face * (0.5 - f) * w * -0.9
            p.box(mat, x - w * 0.13, y0 + (y1 - y0) * f - (y1 - y0) / n * 0.6, face * d / 2 - 0.25, w * 0.26, (y1 - y0) / n * 1.15, 0.5)
    p.box(metal, -0.7, (y0 + y1) / 2 - 0.7, -d / 2 - 0.45, 1.4, 1.4, 0.4)


# ------------------------------------------------------------------------------------------------ scales, stone, wood, crystals

def shard(parent, mat, at, rot, w, h, tip=None):
    p = kid(parent, at, rot)
    p.box(mat, -w / 2, -h * 0.62, -w / 2, w, h * 0.66, w)
    p.box(mat, -w * 0.36, -h * 0.86, -w * 0.36, w * 0.72, h * 0.3, w * 0.72)
    p.box(tip or mat, -w * 0.18, -h, -w * 0.18, w * 0.36, h * 0.2, w * 0.36)
    return p


def horn(parent, s, mat, at, rot, segs, tip=None, bands=None):
    """A curved horn from (length, width, bend x, bend z) sections, each hinged on the one before. Up is -y."""
    p, pv, r = parent, (s * at[0], at[1], at[2]), (rot[0], s * rot[1], s * rot[2])
    for i, (l, w, bxr, bzr) in enumerate(segs):
        q = kid(p, pv, r if i == 0 else (bxr, 0, s * bzr))
        last = i == len(segs) - 1
        q.box(tip if last and tip else mat, -w / 2, -l, -w / 2, w, l + 0.3, w, s < 0)
        if bands and not last:
            q.box(bands, -w / 2 - 0.15, -l * 0.55, -w / 2 - 0.15, w + 0.3, 0.5, w + 0.3, s < 0)
        p, pv = q, (0, -l + 0.15, 0)
    return p


def scutes(p, mat, y, zs, w, h, l=None, rows=1, lean=-0.25, edge=None, spike=0.0, tipmat=None):
    """Overlapping plates down a back; spike > 0 raises a point on each."""
    z0, z1, n = zs
    l = l or abs(z1 - z0) / n * 1.35
    for i in range(n):
        f = i / max(1, n - 1)
        for c in range(rows):
            o = c - (rows - 1) / 2
            q = kid(p, (o * w * 0.92, y + abs(o) * h * 0.5, z0 + (z1 - z0) * f), (lean, 0, o * 0.28))
            q.box(mat, -w / 2, -h, -l * 0.3, w, h * 1.2, l)
            q.box(edge or mat, -w * 0.38, -h * 1.35, 0, w * 0.76, h * 0.5, l * 0.72)
            if spike and abs(o) < 0.6:
                q.box(tipmat or edge or mat, -w * 0.14, -h * 1.2 - spike, l * 0.05, w * 0.28, spike, l * 0.4)


def scale_side(p, mat, half_w, ys, zs, size=1.6, t=0.5, out=0.18):
    """Raised scales in staggered rows on both flanks."""
    z0, z1, n = zs
    for r, y in enumerate(ys):
        for i in range(n):
            z = z0 + (z1 - z0) * (i + (0.5 if r % 2 else 0)) / max(1, n)
            for s in (1, -1):
                q = kid(p, (s * half_w, y, z), (0, 0, s * -out))
                sb(q, mat, s, -t * 0.4, 0, 0, t, size, size * 1.15)


def rubble(p, mats, box, n, seed=1, size=(1.2, 2.6), t=0.7, faces=("n", "s", "w", "e", "u")):
    """Irregular slabs sitting on the faces of a box (x, y, z, w, h, d): broken stone, bark plates, crusts."""
    rng = random.Random(seed)
    x, y, z, w, h, d = box
    for i in range(n):
        f = faces[i % len(faces)]
        a, b = rng.uniform(*size), rng.uniform(*size)
        m = mats[rng.randrange(len(mats))]
        tt = t * rng.uniform(0.6, 1.2)
        tilt = rng.uniform(-0.16, 0.16)
        u, v = rng.uniform(0.12, 0.88), rng.uniform(0.1, 0.9)
        if f in "ns":
            q = kid(p, (x + w * u, y + h * v, z if f == "n" else z + d), (tilt, 0, tilt * 2))
            q.box(m, -a / 2, -b / 2, -tt * 0.7 if f == "n" else -tt * 0.3, a, b, tt)
        elif f in "we":
            q = kid(p, (x if f == "w" else x + w, y + h * v, z + d * u), (tilt * 2, 0, tilt))
            q.box(m, -tt * 0.7 if f == "w" else -tt * 0.3, -b / 2, -a / 2, tt, b, a)
        else:
            q = kid(p, (x + w * u, y, z + d * v), (tilt, tilt * 2, 0))
            q.box(m, -a / 2, -tt * 0.7, -b / 2, a, tt, b)


def bark(p, mat, w, h, d, n=7, y=0.0, seed=3, dark=None, z=0.0):
    """Upright ridges of bark round a trunk of w x h x d whose top is at y."""
    rng = random.Random(seed)
    for f, span, off in (("n", w, -d / 2), ("s", w, d / 2), ("w", d, -w / 2), ("e", d, w / 2)):
        k = max(2, round(n * span / (w + d)))
        for i in range(k):
            u = (i + 0.5) / k * span - span / 2 + rng.uniform(-0.3, 0.3)
            hh, y0 = h * rng.uniform(0.45, 0.95), y + h * rng.uniform(0, 0.15)
            ww = span / k * rng.uniform(0.45, 0.75)
            m = dark if dark and rng.random() < 0.4 else mat
            if f in "ns":
                p.box(m, u - ww / 2, y0, z + off - 0.3, ww, hh, 0.6)
            else:
                p.box(m, off - 0.3, y0, z + u - ww / 2, 0.6, hh, ww)


def dome(p, mat, w, h, d, y, steps=4, rim=None, base=0.0):
    """A rounded cap built from stacked steps, base at y, rising to y - h."""
    for i in range(steps):
        f0 = i / steps
        k = math.sqrt(max(0.05, 1 - (f0 + 0.4 / steps) ** 2))
        m = rim if rim and i == 0 else mat
        p.box(m, -w * k / 2, y - h * (i + 1) / steps, -d * k / 2, w * k, h / steps + 0.15, d * k)
        p.box(m, -w * k * 0.36, y - h * (i + 1) / steps, -d * k / 2 - 0.5, w * k * 0.72, h / steps, d * k + 1.0)
        p.box(m, -w * k / 2 - 0.5, y - h * (i + 1) / steps, -d * k * 0.36, w * k + 1.0, h / steps, d * k * 0.72)


def drum(p, mat, r, y, h, dark=None, flutes=0):
    """A column drum: round (three crossed blocks) with an optional ring of flutes."""
    for a, b in ((1.0, 0.45), (0.45, 1.0), (0.76, 0.76)):
        p.box(mat, -r * a, y, -r * b, 2 * r * a, h, 2 * r * b)
    for i in range(flutes):
        a = i * 2 * math.pi / flutes
        kid(p, (math.sin(a) * r * 0.97, y + h * 0.12, math.cos(a) * r * 0.97), (0, a, 0)).box(dark or mat, -r * 0.13, 0, -0.2, r * 0.26, h * 0.76, 0.5)


def blob(p, mat, x, y, z, r, k=1.0):
    """A soft round lump: three crossed blocks."""
    for a, b, c in ((1, 0.66, 0.66), (0.66, 1, 0.66), (0.66, 0.66, 1)):
        p.box(mat, x - r * a, y - r * b * k, z - r * c, 2 * r * a, 2 * r * b * k, 2 * r * c)


def barrel(p, mat, w, h, d, x=0.0, y=0.0, z=0.0):
    """A rounded barrel section centred on x, y and running from z to z + d."""
    for a, c, e in ((1, 0.62, 0.08), (0.62, 1, 0.08), (0.84, 0.84, 0.0)):
        p.box(mat, x - w * a / 2, y - h * c / 2, z + d * e, w * a, h * c, d * (1 - 2 * e))


def around(p, n, r, y=0.0, rx=0.0, a0=0.0, squash=1.0, z=0.0):
    """n holders on a ring, each turned so that its own +z looks outwards. rx > 0 swings a hanging part's end out,
    rx < 0 leans a standing one out."""
    for i in range(n):
        a = a0 + i * 2 * math.pi / n
        yield i, kid(p, (math.sin(a) * r, y, z + math.cos(a) * r * squash), (rx, a, 0))


def rock(p, mat, x, y, z, w, h, d, c=0.14, lay=None, seed=0):
    """A block of stone with its edges knocked off: three crossed blocks filling x, y, z, w, h, d. lay: a second stone
    for uneven courses standing out round it."""
    a, b, e = w * c, h * c, d * c
    p.box(mat, x, y + b, z + e, w, h - 2 * b, d - 2 * e)
    p.box(mat, x + a, y, z + e, w - 2 * a, h, d - 2 * e)
    p.box(mat, x + a, y + b, z, w - 2 * a, h - 2 * b, d)
    if lay:
        rng = random.Random(seed)
        n = max(2, round(h / 3.4))
        for i in range(n):
            f = (i + 0.5 + rng.uniform(-0.2, 0.2)) / n
            g = rng.uniform(0.2, 0.5)
            p.box(lay if i % 2 else mat, x + a * 0.6 - g, y + h * f - 0.5, z + e * 0.6 - g, w - 1.2 * a + 2 * g, rng.uniform(0.7, 1.3), d - 1.2 * e + 2 * g)


def moss_fall(p, mats, x0, x1, y, z, n, l, seed=1, axis="x", rx=0.08, w=1.6):
    """A fringe of hanging moss along an edge, uneven in length. axis z runs the edge front to back."""
    rng = random.Random(seed)
    for i in range(n):
        v = x0 + (x1 - x0) * (i + 0.5) / n
        at = (v, y, z) if axis == "x" else (z, y, v)
        q = lock(p, mats[i % len(mats)], at, (rx, 0, 0) if axis == "x" else (0, 0, rx), w * rng.uniform(0.7, 1.2), l * rng.uniform(0.45, 1.1), 0.6)
        if axis == "z":
            q.rot = (0, 1.5708, 0)


def stone_finger(p, mat, at, rot, segs, bend, tip=None):
    """A finger or toe built of blocks, each hinged on the last; hangs down (+y)."""
    q, pv, r = p, at, rot
    for i, (l, w) in enumerate(segs):
        q = kid(q, pv, r)
        m = tip if tip and i == len(segs) - 1 else mat
        q.box(m, -w / 2, -0.2, -w / 2, w, l, w)
        q.box(m, -w * 0.38, 0.2, -w * 0.62, w * 0.76, l * 0.7, w * 1.24)
        pv, r = (0, l - 0.2, 0), (bend, 0, 0)
    return q


# ------------------------------------------------------------------------------------------------ wings, fins, tails

def feathered_wing(p, s, span, chord, mats, n=7, thick=0.5, z=0.0, droop=0.0, flat=True, tips=None):
    """A wing reaching out along x: arm, small coverts, then a fan of long flight feathers. mats: arm, covert, flight."""
    arm, covert, flight = mats
    sb(p, arm, s, 0, -thick * 1.4, z - thick * 1.4, span * 0.55, thick * 2.6, thick * 2.8)
    sb(p, arm, s, span * 0.5, -thick * 1.1, z - thick * 1.1, span * 0.32, thick * 2.0, thick * 2.2)
    for i in range(n):
        f = i / (n - 1)
        q = kid(p, (s * span * (0.06 + 0.72 * f), 0.0 + 0.06 * (i % 2), z + 0.2), (droop, s * (0.08 + 1.05 * f ** 2.2), 0))
        w, l = span / n * 1.25, chord * (0.78 + 0.5 * math.sin(math.pi * min(1.0, 0.25 + f * 0.6)))
        q.box(flight, -w / 2, -thick * 0.25, 0, w, thick * 0.5, l * 0.72, s < 0)
        q.box(tips or flight, -w * 0.32, -thick * 0.2, l * 0.7, w * 0.64, thick * 0.4, l * 0.3, s < 0)
    m = max(3, n - 2)
    for i in range(m):
        f = i / (m - 1)
        q = kid(p, (s * span * (0.08 + 0.66 * f), -thick * 0.75, z + 0.1), (-0.05 + droop, s * (0.05 + 0.7 * f ** 2), 0))
        w = span / m * 1.05
        q.box(covert, -w / 2, -thick * 0.25, 0, w, thick * 0.5, chord * 0.42, s < 0)


def fan(p, mat, ray, at, n, l, w, a0, a1, axis="x", t=0.3, rot=(0, 0, 0)):
    """Spines spread like a fan with membrane between them, pointing up (-y) at angle 0, turned about `axis`."""
    root = kid(p, at, rot)
    for i in range(n):
        a = a0 + (a1 - a0) * i / max(1, n - 1)
        q = kid(root, (0, 0, 0), (a, 0, 0) if axis == "x" else (0, 0, a))
        k = 1.0 - 0.10 * abs(i - (n - 1) / 2)
        if axis == "x":
            q.box(mat, -t / 2, -l * k * 0.86, -w / 2, t, l * k * 0.86, w)
        else:
            q.box(mat, -w / 2, -l * k * 0.86, -t / 2, w, l * k * 0.86, t)
        q.box(ray, -t * 0.8, -l * k, -t * 0.8, t * 1.6, l * k, t * 1.6)
    return root


def bushy(seg, mat, w, l, tip=None, n=5, k=1.25, lean=0.42):
    """Hair round one tail segment that runs along +z from its pivot."""
    seg.box(mat, -w * 0.38, -w * 0.38, 0, w * 0.76, w * 0.76, l)
    for i in range(n):
        a = i * 2 * math.pi / n
        q = kid(seg, (math.sin(a) * w * 0.3, -math.cos(a) * w * 0.3, l * 0.15), (math.cos(a) * lean, math.sin(a) * lean, 0))
        ll = l * k * (0.85 + 0.15 * (i % 2))
        q.box(mat, -w * 0.2, -w * 0.2, 0, w * 0.4, w * 0.4, ll * 0.7)
        q.box(tip or mat, -w * 0.11, -w * 0.11, ll * 0.66, w * 0.22, w * 0.22, ll * 0.34)


# ------------------------------------------------------------------------------------------------ whole limbs under named parts

def named_leg(parent, names, at, s, height, segs, joints=None, base=0.0):
    """leg() whose first bones carry the names the Java animator moves. base is the lean the parent already has."""
    p = leg(parent, s, height, segs, joints)
    p[0].pivot = tuple(at)
    p[0].rot = (p[0].rot[0] - base, 0, 0)
    for q, n in zip(p, names):
        q.name = n
    return p


def insect_leg(parent, names, at, s, yaw, segs, spines=None, claw=None):
    """A jointed leg reaching out along x. segs: (length, thickness, bend, mat); bend is the turn about z at the start
    of that section (+ = down), the first one measured from level. Hair or spines on top, two claws at the end."""
    p, pv = parent, tuple(at)
    parts = []
    for i, (l, t, bend, mat) in enumerate(segs):
        q = kid(p, pv, (0, s * yaw if i == 0 else 0, s * bend))
        if i < len(names):
            q.name = names[i]
        sb(q, mat, s, -t * 0.25, -t / 2, -t / 2, l * 0.62, t, t)
        sb(q, mat, s, l * 0.5, -t * 0.38, -t * 0.38, l * 0.55, t * 0.76, t * 0.76)
        if spines:
            for k in range(2):
                h = kid(q, (s * l * (0.35 + 0.4 * k), -t * 0.35, (k - 0.5) * t * 0.5), ((k - 0.5) * 0.5, 0, s * 0.7))
                h.box(spines, -t * 0.12, -t * 1.1, -t * 0.12, t * 0.24, t * 1.1, t * 0.24)
        parts.append(q)
        p, pv = q, (s * l, 0, 0)
    if claw:
        t = segs[-1][1]
        for a in (-0.4, 0.4):
            c = kid(p, pv, (0, a, s * 0.35))
            sb(c, claw, s, -0.1, -t * 0.22, -t * 0.22, t * 1.3, t * 0.44, t * 0.44)
    return parts
