"""Draws the leaves and blades of the ground cover (DESIGN-DOCUMENT.md §48), textures/misc/foliage.png.

Usage from the repo root:  python tools/textures/foliage.py

8 x 4 pictures of 8 x 16 pixels. Grey pixels take the colour of the grass at their place, coloured ones stay as drawn.
client/foliage/Sprig.java names the pictures in the same order.
"""
import random
from pathlib import Path
from PIL import Image

W, H = 8, 16
sheet = Image.new("RGBA", (W * 8, H * 4), (0, 0, 0, 0))

def grey(v): v = max(0, min(255, int(v))); return (v, v, v, 255)
def hexa(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

class Cell:
    def __init__(self, i):
        self.ox, self.oy, self.r = i % 8 * W, i // 8 * H, random.Random(977 + i)
    def put(self, x, y, c):
        """y counts up from the ground."""
        if 0 <= x < W and 0 <= y < H: sheet.putpixel((self.ox + x, self.oy + H - 1 - y), c)
    def get(self, x, y): return sheet.getpixel((self.ox + x, self.oy + H - 1 - y))
    def blade(self, x, h, lean, lo=104, hi=212, wide=0):
        """One blade: a line of pixels that leaves its root ever faster. Wide ones are two pixels thick low down."""
        for y in range(h):
            t = y / max(1, h - 1)
            px = round(x + lean * t * t)
            v = lo + (hi - lo) * t + self.r.randint(-7, 7)
            self.put(px, y, grey(v))
            if y < h * wide: self.put(px + 1, y, grey(v - 22))

def grass(i, blades, **k):
    c = Cell(i)
    for x, h, lean in blades: c.blade(x, h, lean, **k)

# ---- row 1: grasses
grass(0, [(1, 9, -1), (3, 13, 1), (5, 10, 1), (6, 7, 1)], wide=.5)
grass(1, [(1, 12, 1), (2, 8, -1), (4, 11, -1), (6, 14, 1)], wide=.4)
grass(2, [(0, 7, 1), (2, 14, 2), (5, 12, -2), (6, 9, 1)], wide=.45)
grass(3, [(1, 6, -1), (2, 10, 1), (4, 7, -1), (5, 13, 1), (7, 8, 0)], wide=.3)
grass(4, [(1, 5, 0), (3, 6, 1), (4, 4, -1), (6, 6, 0)], wide=.6)                              # short turf
def sedge(i):
    c = Cell(i)
    for x, h, lean in ((1, 13, -1), (3, 16, 0), (4, 15, 2), (6, 14, 1)): c.blade(x, h, lean, 84, 176, .8)
sedge(5)
def seeds(i):
    c = Cell(i)
    for x, h, lean in ((2, 13, 1), (5, 11, 1), (1, 8, -1), (6, 7, 0)): c.blade(x, h, lean, 112, 200)
    for x, y in ((3, 15), (3, 14), (4, 14), (2, 13), (4, 13), (3, 12), (6, 13), (6, 12), (7, 12), (5, 11), (7, 11), (6, 10)):
        c.put(x, y, hexa("d8c78c") if (x + y) % 2 else hexa("b9a062"))
seeds(6)
def dry(i):
    c = Cell(i)
    for x, h, lean in ((1, 11, -1), (3, 14, 1), (5, 9, 2), (6, 12, 0), (2, 7, 1)):
        for y in range(h):
            t = y / (h - 1); px = round(x + lean * t * t)
            c.put(px, y, hexa(("8f7a45", "a8914f", "c4ad66", "dcc987")[min(3, int(t * 4))]))
dry(7)

# ---- row 2: leaves
def fern(i, n):
    """One frond seen flat: leaflets in pairs, longest a third of the way up."""
    c = Cell(i)
    for y in range(n):
        t = y / (n - 1)
        reach = round(3.6 * min(1, t * 3 + .1) * (1 - t) ** .75) if t > .12 else 0
        if y % 3 != 2:                                      # leaflets point up and out, with gaps between the pairs
            for d in range(1, reach + 1):
                v = 116 + 60 * t + 12 * d - (18 if y % 3 else 0)
                c.put(3 - d, y + d // 2, grey(v)); c.put(3 + d, y + d // 2, grey(v - 10))
        c.put(3, y, grey(100 + 40 * t))
fern(8, 16); fern(9, 13)
def broad(i, rows, lo=96):
    """Broad leaves on short stalks, with a pale vein."""
    c = Cell(i)
    for y, row in enumerate(reversed(rows)):
        for x, k in enumerate(row):
            if k != ".": c.put(x, y, grey({"s": lo - 10, "d": lo + 18, "m": lo + 52, "l": lo + 82, "v": lo + 104}[k]))
broad(10, [".mm.....", "mlvm....", "mvlm.mm.", ".mvmmlvm", "..s.mvlm", "mm.s.vm.", "lvmss...", "mlvms...", ".mmvs...", "...s.mm.", "...smvlm", "...ssvm.", "...ss..."])
broad(11, ["...mm...", "..mlvm..", ".mm.mlm.", "mlvm.s..", "mvlms...", ".m.vsmm.", "...smvlm", "..dsslm.", "...ss..."])
broad(12, [".m....m.", "mlm..mlm", ".vm..mv.", "..s..s..", "mm.ss.mm", "lvmssmvl", ".mm.s.m."], 88)                 # clover
broad(13, ["l......l", "mv....vm", "mlv..vlm", ".mlvvlm.", "..mvvm..", ".l.ss.l.", "mlvssvlm", ".mm.s.m."], 92)     # rosette
broad(14, ["....m...", "...ml...", "..mlvm..", "..mvlm..", ".m.vm.m.", "mlmvmlm.", ".mvvvm..", "...s.m..", ".m.smlm.", "mlmsvm..", ".mvv....", "...s....", "...s...."], 78)  # nettle
def litter(i, pal):
    """Fallen leaves, lies flat."""
    c = Cell(i)
    for _ in range(17):
        x, y, k = c.r.randrange(W), c.r.randrange(H), hexa(c.r.choice(pal))
        c.put(x, y, k); c.put(x + c.r.choice((0, 1)), y + c.r.choice((0, 1)), k)
litter(15, ["8a5a2c", "a06a30", "6f4a26", "b5803c", "7c5e34"])

# ---- row 3 and 4: flowers and coloured sprigs
def flower(i, heads, petals, heart, h):
    c = Cell(i)
    for k, (x, y) in enumerate(heads):
        for q in range(y): c.put(x + (1 if q > y / 2 and k % 2 else 0) - (k % 2), q, grey(96 + 5 * q))
        for dx, dy in ((-1, 0), (1, 0), (0, 1), (0, -1)): c.put(x + dx, y + dy, hexa(petals[(dx + dy + k) % len(petals)]))
        c.put(x, y, hexa(heart))
    for x in (1, 6): c.blade(x, h, 1 if x < 4 else -1)
flower(16, [(2, 10), (5, 7)], ["f4f2ea", "dfe3ea"], "f0c23c", 6)            # daisy
flower(17, [(2, 7), (5, 10)], ["f6d548", "e8b92e"], "b87a1c", 6)            # buttercup
flower(18, [(3, 10), (6, 7), (1, 6)], ["7f9df0", "6480d8"], "e8ecff", 5)    # flax
flower(19, [(3, 11), (5, 8)], ["e85a44", "c43e30"], "3a1a18", 6)            # poppy
flower(20, [(2, 9), (5, 11)], ["e88fc0", "d272ac"], "fbe3a0", 6)            # campion
def spire(i, pal, tops):
    c = Cell(i)
    for x, h in tops:
        for y in range(h):
            c.put(x, y, grey(90 + 6 * y))
            if y > h * .4:
                k = hexa(pal[(x + y) % len(pal)])
                c.put(x, y, k)
                if y % 2 == 0 and y < h - 1: c.put(x - 1, y, hexa(pal[y % len(pal)])); c.put(x + 1, y, k)
spire(21, ["a884d8", "8c66c4", "c8aaf0"], [(2, 11), (5, 14)])               # sage
spire(22, ["c07aa8", "a0588c", "d89cc4"], [(1, 7), (3, 10), (6, 8)])        # heather
def sprig(i, pal):
    """Autumn sprig: a forked twig with pointed leaves."""
    c = Cell(i)
    for x, y in ((3, 0), (3, 1), (3, 2), (4, 3), (4, 4), (3, 5), (3, 6), (4, 7), (4, 8), (4, 9), (2, 4), (1, 5), (5, 6), (6, 7)): c.put(x, y, hexa("5a3a28"))
    for x, y in ((1, 7), (6, 9), (4, 12), (1, 3), (6, 4), (2, 10)):
        for dx, dy, k in ((0, 0, 0), (-1, 0, 1), (1, 0, 1), (0, 1, 2), (0, -1, 1), (0, 2, 2)): c.put(x + dx, y + dy, hexa(pal[k]))
sprig(23, ["b8341e", "d2492a", "f0783c"]); sprig(24, ["c8701c", "e08c2c", "f6b84a"]); sprig(25, ["a87c1c", "cc9c2c", "ecc650"])
def cotton(i):
    c = Cell(i)
    for x, h in ((2, 10), (5, 13), (6, 7)):
        for y in range(h): c.put(x, y, grey(96 + 5 * y))
        for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, 1), (0, -1)): c.put(x + dx, h + dy, hexa("f2f4f6" if dy >= 0 else "cdd6de"))
cotton(26)
def reed(i):
    c = Cell(i)
    for x, h, lean in ((2, 16, 0), (5, 14, 1), (1, 10, -1), (6, 11, 1)): c.blade(x, h, lean, 84, 170, .3)
    for x, y in ((2, 12), (6, 10)):
        for q in range(4): c.put(x, y + q, hexa(("5c3a20", "744a28", "744a28", "8a5c34")[q]))
reed(27)
litter(28, ["c8401e", "e0702a", "a83218", "f0a038", "7a3018"])              # red and gold leaves
litter(29, ["f0b8d0", "e898ba", "f8d4e2"])                                  # petals
litter(30, ["5e6a34", "4a5a2c", "74803e", "3e4a28"])                        # needles and moss
spire(31, ["8fd0c8", "6ab4b0", "c4f0e8"], [(2, 8), (5, 11)])                # pale spirit flower

out = Path("src/main/resources/assets/projectzero/textures/misc/foliage.png")
out.parent.mkdir(parents=True, exist_ok=True)
sheet.save(out)
