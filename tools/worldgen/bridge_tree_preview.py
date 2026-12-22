"""Preview of the settlement bridges and planted trees (DESIGN-DOCUMENT §16a).

Mirrors the column logic of SettlementTerrainBuilder.placeBridgeColumn and placePlantedTree closely enough to
judge the look: a stone bridge (main road), a timber trestle (lane), a footbridge, and the four planted-tree
species. Run: python tools/worldgen/bridge_tree_preview.py out.png
"""
import math
import random
import sys

from PIL import Image, ImageDraw

COL = {
    'water': (52, 92, 200), 'grass': (96, 160, 64), 'dirt': (134, 96, 67), 'path': (160, 140, 90),
    'stone_bricks': (122, 122, 122), 'mossy_bricks': (104, 122, 92), 'cracked': (110, 110, 110),
    'chiseled': (140, 140, 140), 'brick_wall': (128, 128, 128), 'brick_slab': (126, 126, 126),
    'planks': (104, 78, 47), 'plank_slab': (110, 82, 50), 'log': (72, 54, 33), 'fence': (90, 68, 40),
    'lantern': (250, 200, 90), 'cobble': (110, 110, 110), 'rooted': (150, 110, 80), 'moss': (90, 120, 50),
    'cherry_log': (60, 35, 40), 'cherry_leaves': (240, 170, 200), 'oak_log': (100, 80, 50),
    'azalea': (100, 130, 50), 'flowering': (170, 130, 180), 'birch_log': (220, 220, 210),
    'birch_leaves': (128, 168, 85), 'dark_log': (60, 45, 30), 'oak_leaves': (70, 130, 40),
    'rim': (120, 120, 120),
}
HALF = {'brick_slab', 'plank_slab', 'rim'}
THIN = {'fence', 'brick_wall', 'lantern'}

world = {}


def put(x, y, z, k):
    world[(x, y, z)] = k


def get(x, y, z):
    return world.get((x, y, z))


def ground(x0, x1, z0, z1, h, river=None):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if river and river(x, z):
                for y in range(58, 63):
                    put(x, y, z, 'water')
                put(x, 57, z, 'dirt')
            else:
                gy = h(x, z)
                for y in range(57, gy):
                    put(x, y, z, 'dirt')
                put(x, gy, z, 'grass')


def fill_down(x, y, z, k, mx):
    for dy in range(mx):
        cur = get(x, y - dy, z)
        if cur not in (None, 'water'):
            break
        put(x, y - dy, z, k)


def bridge(ax, ay, az, bx, by, bz, hw, stone, seed=7):
    dx, dz = bx - ax, bz - az
    ln = max(1.0, math.hypot(dx, dz))
    ux, uz = dx / ln, dz / ln
    band = abs(ux) + abs(uz)
    for x in range(min(ax, bx) - hw - 3, max(ax, bx) + hw + 4):
        for z in range(min(az, bz) - hw - 3, max(az, bz) + hw + 4):
            along = (x - ax) * ux + (z - az) * uz
            lat = abs((x - ax) * uz - (z - az) * ux)
            if along < -1 or along > ln + 1 or lat > hw + 1.5:
                continue
            deck = lat <= hw + 0.5
            rail = not deck and lat <= hw + 0.5 + band
            if not deck and not rail:
                continue
            on_span = -0.5 <= along <= ln + 0.5
            if rail and not on_span:
                continue
            t = max(0.0, min(1.0, along / ln))
            arch = min(3.0, max(1.0, ln / 10.0))
            bump = max(arch, 65.5 - min(ay, by))
            bump = min(bump, max(0.0, (ln / 2.0 - abs(by - ay)) / math.pi))  # half a block a row, as BridgeSpan.deckHalf
            yf = ay + (by - ay) * t + bump * math.sin(math.pi * t)
            h2 = round(yf * 2)
            yb = h2 // 2
            half = h2 % 2 == 1
            top = yb + 1 if half else yb
            step = math.floor(along)
            h = (x * 734287) ^ (z * 912931) ^ seed
            r = (h >> 7) & 15
            sdeck = 'cracked' if r == 0 else 'mossy_bricks' if r <= 2 else 'stone_bricks'
            if deck:
                put(x, yb, z, sdeck if stone else 'planks')
                if half:
                    put(x, yb + 1, z, 'brick_slab' if stone else 'plank_slab')
            else:
                put(x, top, z, 'stone_bricks' if stone else 'log')
                if half and not stone:
                    put(x, yb, z, 'planks')
                post = step % (5 if stone else 4) == 0 or along < 0.6 or along > ln - 0.6
                lamp = post and (abs(along) < 0.5 or abs(along - ln) < 0.5 or (ln >= 14 and abs(along - round(ln / 2)) < 0.5))
                if post:
                    put(x, top + 1, z, 'chiseled' if stone else 'log')
                    if lamp:
                        put(x, top + 2, z, 'lantern')
                    elif stone:
                        put(x, top + 2, z, 'brick_slab')
                else:
                    put(x, top + 1, z, 'brick_wall' if stone else 'fence')
            near_end = along < 2.5 or along > ln - 2.5
            pier_row = on_span and not near_end and step % (6 if stone else 5) == (3 if stone else 2)
            corbel = stone and on_span and not near_end and step % 6 in (2, 4)
            under = yb - 1
            if near_end:
                fill_down(x, under, z, 'stone_bricks' if stone else 'cobble', 12)
            elif pier_row:
                if stone:
                    fill_down(x, under, z, 'mossy_bricks' if (h & 7) == 0 else 'stone_bricks', 24)
                else:
                    put(x, under, z, 'log')
                    if rail or lat < 0.5:
                        fill_down(x, under - 1, z, 'log', 24)
            elif corbel:
                put(x, under, z, 'stone_bricks')
            elif rail and not stone:
                put(x, under, z, 'log')


SPECIES = [('cherry_log', 'cherry_leaves'), ('oak_log', 'flowering'), ('birch_log', 'birch_leaves'),
           ('dark_log', 'oak_leaves')]


def leaf(x, y, z, sp):
    if get(x, y, z) is None:
        k = SPECIES[sp][1]
        if sp == 1 and ((x * 31) ^ (y * 17) ^ (z * 7)) & 3 == 0:
            k = 'azalea'
        put(x, y, z, k)


def tree(x, y, z, sp, kind, seed):
    rng = random.Random(seed ^ (x * 49157) ^ (z * 1572869))
    trunk = 4 + rng.randrange(2) if kind == 'yard' else 5
    if sp == 2:
        trunk += 1
    put(x, y, z, 'rooted')
    if kind == 'square':
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if dx or dz:
                    put(x + dx, y + 1, z + dz, 'rim')
    for dy in range(1, trunk + 1):
        put(x, y + dy, z, SPECIES[sp][0])
    c = y + trunk
    if sp == 2:
        for dy in range(-2, 3):
            for dz in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    if dx == 0 and dz == 0 and dy <= 0:
                        continue
                    corner = dx and dz
                    if corner and (abs(dy) == 2 or rng.randrange(3) == 0):
                        continue
                    leaf(x + dx, c + dy, z + dz, sp)
        leaf(x, c + 3, z, sp)
        return
    wide = 3 if sp == 0 else 2
    for dy in range(-1, 3):
        r = wide if dy <= 0 else (2 if dy == 1 else 1)
        if sp == 0 and dy == -1:
            r = 2
        for dz in range(-r, r + 1):
            for dx in range(-r, r + 1):
                if dx == 0 and dz == 0 and dy <= 0:
                    continue
                d = math.hypot(dx, dz)
                if d > r + 0.35:
                    continue
                if d > r - 0.5 and rng.randrange(4) == 0:
                    continue
                if dy == 2 and d > 0.5 and rng.randrange(2) == 0:
                    continue
                leaf(x + dx, c + dy, z + dz, sp)
    if sp == 0:
        for _ in range(6):
            a = rng.random() * math.pi * 2
            leaf(x + round(math.cos(a) * 3), c - 1, z + round(math.sin(a) * 3), sp)


def render(path, scale=7):
    keys = sorted(world, key=lambda p: (p[1], p[0] + p[2]))
    xs = [p[0] - p[2] for p in world]
    ys = [(p[0] + p[2]) * 0.5 - p[1] for p in world]
    w = int((max(xs) - min(xs) + 4) * scale)
    h = int((max(ys) - min(ys) + 6) * scale)
    img = Image.new('RGB', (w, h), (185, 215, 240))
    d = ImageDraw.Draw(img)
    ox = -min(xs) * scale + 2 * scale
    oy = -min(ys) * scale + 3 * scale
    for p in sorted(world, key=lambda p: (p[0] + p[2], p[1])):
        k = world[p]
        x, y, z = p
        if k == 'water' and get(x, y + 1, z) == 'water':
            continue
        cx = ox + (x - z) * scale
        cy = oy + ((x + z) * 0.5 - y) * scale
        c = COL[k]
        hgt = 0.5 if k in HALF else 1.0
        inset = 0.35 if k in THIN else 0.0
        s = scale
        top_y = cy + (1 - hgt) * s
        L = cx - s + inset * s
        R = cx + s - inset * s
        top = [(cx, top_y - 0.5 * s + inset * 0.5 * s), (R, top_y), (cx, top_y + 0.5 * s - inset * 0.5 * s), (L, top_y)]
        left = [(L, top_y), (cx, top_y + 0.5 * s), (cx, cy + 1.5 * s), (L, cy + s)]
        right = [(R, top_y), (cx, top_y + 0.5 * s), (cx, cy + 1.5 * s), (R, cy + s)]
        shade = lambda f: tuple(int(v * f) for v in c)
        d.polygon(left, fill=shade(0.72))
        d.polygon(right, fill=shade(0.85))
        d.polygon(top, fill=c)
    img.save(path)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else 'bridges_trees.png'
    river = lambda x, z: abs(x - 0.35 * z - 20) < 7
    hfun = lambda x, z: 64 + (1 if abs(x - 0.35 * z - 20) > 11 else 0)
    ground(-6, 52, -6, 66, hfun, river)
    # Stone bridge on the main road (5 wide), a timber lane bridge, and a footbridge.
    bridge(6, 65, 6, 34, 65, 12, 2, True)
    bridge(19, 65, 34, 45, 65, 38, 1, False)
    bridge(28, 65, 54, 50, 65, 58, 0, False)
    # Planted trees on the east bank.
    for i, sp in enumerate(range(4)):
        tree(-2 + (i % 2) * 7, 65, 14 + i * 12, sp, ['square', 'street', 'yard', 'street'][i], 99)
    render(out)
    print('wrote', out)


if __name__ == '__main__':
    main()
