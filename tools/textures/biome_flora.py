"""Art and data for the plants and minerals that belong to one biome each (DESIGN-DOCUMENT.md §15, unique blocks).

Usage from the repo root:  python tools/textures/biome_flora.py
Writes textures, block and item models, blockstates, loot tables, recipes, tags, lang names and the worldgen
patches, and appends each patch to the end of its biome's vegetation step (unique features go last, see ours.py).
"""
import json, math, random
from pathlib import Path
from PIL import Image, ImageDraw

A = Path("src/main/resources/assets/projectzero"); D = Path("src/main/resources/data")
P = "projectzero:"

def rgba(h, a=255): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)
def canvas(c=(0, 0, 0, 0)): return Image.new("RGBA", (16, 16), c)
def save(name, im, item=False):
    f = A / "textures" / ("item" if item else "block") / f"{name}.png"; im.save(f)
def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + "\n")
def grid(rows, pal):
    """Pixel art from 16 strings; '.' is empty."""
    im = canvas()
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".": im.putpixel((x, y), rgba(pal[c]))
    return im

# ---------------------------------------------------------------- textures

def elfbell():
    save("elfbell", grid([
        "................",
        ".......gg.......",
        ".....gg..gg.....",
        "....g......g....",
        "...sbs....sbs...",
        "..sbwws..sbwws..",
        "..bwwwb..bwwwb..",
        "..bw.wb..bwywb..",
        "...y.g....yg....",
        ".....gg..gg.....",
        "...L..gG.g..L...",
        "...LL..Gg..LL...",
        "....lL.Gg.Ll....",
        ".l...lLGgLl..l..",
        ".lLl..lGgl.lLl..",
        "..lLLllGgllLl...",
    ], dict(g="5f8f78", G="3f6b5c", s="a9d8e6", b="7fb6dc", w="e8f8ff", y="ffe9a0", l="3a6a4e", L="5c9a6c")))

def cragroot():
    save("cragroot", grid([
        "................",
        "................",
        "................",
        "......rr..rr....",
        ".....rRr.rRr....",
        "..LL..r...r.LL..",
        ".LhhL.g..g.LhhL.",
        "lLhLLlg..glLLhLl",
        ".llLLLlgglLLLll.",
        "...lll.gg.lll...",
        "......bggb......",
        ".....bBcBbb.....",
        "....bBccBBb.b...",
        ".b.bbBcBBbbb....",
        "..bb.bBBb..bb...",
        ".b....bb.....b..",
    ], dict(r="b8323c", R="ee6a5c", L="5f8f3f", h="8fbf5c", l="3d6630", g="7a8a44", b="7a5636", B="b08a58", c="d8bd88")))
    save("cragroot_item", grid([
        "................",
        "......LL..rr....",
        "....LLhL.rRr....",
        "....lLLlgr......",
        "......lgg.......",
        ".....bggBb......",
        "....bBccBBb.....",
        "....bccBBBb.....",
        ".b..bBcBcBb.b...",
        "..bbbBBBBbbb....",
        "....bBcBBb......",
        "....bBBb.b......",
        "...bBb...b......",
        "..bb.b....b.....",
        ".b...b..........",
        "................",
    ], dict(r="b8323c", R="ee6a5c", L="5f8f3f", h="8fbf5c", l="3d6630", g="7a8a44", b="7a5636", B="b08a58", c="d8bd88")), True)

def dewcup():
    save("dewcup", grid([
        "................",
        "......vv........",
        ".....vVVv...v...",
        "....vVpVv..vVv..",
        "....rrrr...vpVv.",
        "....rwwrr..rrrr.",
        "....gbwgg..rwwr.",
        "....gGggv..gbgg.",
        "....gGgpv..gGgv.",
        "....gGggv..gGpv.",
        "....vGgpv...gGv.",
        ".....gGv....gv..",
        ".....vgv...sv...",
        "..ll..vs..ss.ll.",
        ".lLLl..ssslLLl..",
        "..lLLll.sllLl...",
    ], dict(v="3f6b38", V="6fa04c", p="a8455a", r="c86a70", w="d6f4ff", b="7cc4e0", g="78a850", G="a4cc6c", s="567a3c", l="35602f", L="5c8f42")))

def blade_aloe():
    im = canvas()
    for y in range(16):
        for x in range(16):
            u = x / 15.0
            c = (92, 138, 104) if u < .2 else (124, 172, 128) if u < .42 else (158, 202, 150) if u < .6 else (112, 160, 122) if u < .84 else (78, 118, 92)
            im.putpixel((x, y), c + (255,))
    rnd = random.Random(4)
    for y in range(1, 16, 3):                      # pale flecks and toothed edges
        im.putpixel((rnd.randrange(4, 12), y), (206, 230, 196, 255)); im.putpixel((0, y), (214, 198, 146, 255)); im.putpixel((15, y), (214, 198, 146, 255))
    for x in range(16): im.putpixel((x, 0), (196, 124, 96, 255))
    save("blade_aloe_leaf", im)
    save("blade_aloe_item", grid([
        "................",
        ".......o........",
        "......gLg.......",
        ".o....gLg....o..",
        ".gL...gLg...Lg..",
        "..gL..gHg..Lg...",
        "..gHL.gHg.LHg...",
        "...gHLgHgLHg....",
        "o..dgHLHLHgd..o.",
        "gL..dgHLHgd..Lg.",
        ".gHL.dgLgd.LHg..",
        "..dgHLgLgLHgd...",
        "...ddgHLHgdd....",
        ".....dgLgd......",
        "......ddd.......",
        "................",
    ], dict(o="c47c60", g="5c8a68", L="9eca96", H="7cac80", d="3f6450")), True)

def tidebulb():
    im = canvas(rgba("2fb8b0"))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 2), fill=rgba("8ff4dc")); d.rectangle((0, 12, 15, 15), fill=rgba("1c7f8c"))
    d.ellipse((3, 3, 12, 12), fill=rgba("6fe6d0")); d.ellipse((5, 4, 10, 9), fill=rgba("d4fff0"))
    d.line((1, 4, 1, 11), fill=rgba("48cabc")); d.line((14, 4, 14, 11), fill=rgba("1f9498")); d.point((6, 5), fill=rgba("ffffff"))
    save("tidebulb_glow", im)
    st = canvas(rgba("2a5c58")); d = ImageDraw.Draw(st)
    for x in (2, 7, 11): d.line((x, 0, x - 1, 15), fill=rgba("3f8274"))
    for y in (3, 8, 13): d.line((0, y, 15, y), fill=rgba("1d4446"))
    save("tidebulb_stem", st)
    save("tidebulb_item", grid([
        "................",
        "......aaaa......",
        "....aabbbbaa....",
        "...abbwwbbbca...",
        "...abwwbbbbca...",
        "...abbbbbbcca...",
        "....abbbbcca....",
        ".....ddccd...aa.",
        "..aa..dsd...abba",
        ".abwa..s....abca",
        ".abca..ss.sss.d.",
        "..dd.s..sss.....",
        "...s..s.s.......",
        "....ssss........",
        "......tss.......",
        ".....tttt.......",
    ], dict(a="1c7f8c", b="6fe6d0", w="e4fff6", c="2fb8b0", d="1d5f68", s="3f8274", t="2a4c4c")), True)

def sulfur_spikes():
    im = canvas(rgba("e0c838")); d = ImageDraw.Draw(im)
    d.polygon([(0, 0), (6, 0), (3, 9), (0, 12)], fill=rgba("f6ea7c")); d.polygon([(6, 0), (11, 0), (9, 15), (4, 15), (3, 9)], fill=rgba("ecd94e"))
    d.polygon([(11, 0), (15, 0), (15, 15), (9, 15)], fill=rgba("c0a020")); d.line((6, 0, 3, 9), fill=rgba("fffbc4")); d.line((11, 0, 9, 14), fill=rgba("a68414"))
    d.line((1, 13, 5, 11), fill=rgba("b89a24")); d.point((8, 4), fill=rgba("fffde0")); d.point((13, 9), fill=rgba("dcc040"))
    save("sulfur_spike", im)
    cr = canvas(rgba("d9c9a0")); d = ImageDraw.Draw(cr)
    for b, c in (((0, 0, 5, 4), "e8dcb8"), ((8, 2, 14, 7), "cdb27a"), ((3, 8, 9, 13), "e4d060"), ((11, 11, 15, 15), "b99a5c")): d.ellipse(b, fill=rgba(c))
    save("sulfur_crust", cr)
    save("sulfur_spikes_item", grid([
        "................",
        ".........w......",
        "........wyo.....",
        "....w...wyo.....",
        "....wy.wyyo.....",
        "....wyowyyo..w..",
        "....wyowyyo.wy..",
        "...wyyowyyo.wyo.",
        "...wyyowyyowyyo.",
        ".w.wyyowyyowyyo.",
        ".wywyyowyyowyo..",
        ".wyoyyoyyyoyyo..",
        "..coyoyycoyyoc..",
        ".ckcccockcccckc.",
        "..ckkcccckkccc..",
        "....cc..cccc....",
    ], dict(w="fffbc4", y="ecd94e", o="b8961c", c="cdb27a", k="e8dcb8")), True)

def rimebloom():
    im = canvas(); c = (8, 6)
    d = ImageDraw.Draw(im)
    d.line((8, 7, 8, 15), fill=rgba("7fa8c4")); d.line((7, 11, 7, 15), fill=rgba("5c86a8"))
    d.line((8, 13, 11, 11), fill=rgba("9cc4da")); d.line((7, 13, 4, 11), fill=rgba("88b4d0"))
    for k in range(6):                              # six petals with side barbs, like a snowflake
        a = math.pi / 3 * k + math.pi / 6; dx, dy = math.cos(a), math.sin(a)
        for r in range(1, 7):
            x, y = round(c[0] + dx * r), round(c[1] + dy * r)
            if 0 <= y < 12: im.putpixel((x, y), rgba("ffffff" if r < 3 else "c4ecfa" if r < 5 else "86c8ea"))
            if r in (3, 4):
                for s in (-1, 1):
                    bx, by = round(x + math.cos(a + s * 1.05) * (r - 2)), round(y + math.sin(a + s * 1.05) * (r - 2))
                    if 0 <= bx < 16 and 0 <= by < 12: im.putpixel((bx, by), rgba("a4daf2"))
    im.putpixel(c, rgba("bfa8f0")); im.putpixel((7, 6), rgba("e4d8ff")); im.putpixel((8, 5), rgba("e4d8ff"))
    save("rimebloom", im)

def snowcotton():
    save("snowcotton", grid([
        "................",
        "....ww..........",
        "...wwWw....ww...",
        "..wWWwwg..wWww..",
        "..wwwggw.wWWwwg.",
        "...gbbg..wwwwgg.",
        "....bs....gbbg..",
        "...w.s.....sb...",
        "..wWws.ww..s....",
        ".wWwwgwWwg.s....",
        ".wwggbwwgg.s....",
        "..bb.s.bb.s.....",
        "...s.ss.s.s.....",
        "....s.s.sss.....",
        ".d...sssss...d..",
        "..dd.dssd..dd...",
    ], dict(w="eef4fa", W="ffffff", g="c2d0e0", b="8a6a52", s="6f5a4a", d="7c8c74")))

def marshlight():
    im = canvas(rgba("f0a030")); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 3), fill=rgba("c86a1c")); d.rectangle((0, 13, 15, 15), fill=rgba("b85a1c")); d.ellipse((2, 2, 13, 13), fill=rgba("ffc24a"))
    d.ellipse((4, 4, 11, 11), fill=rgba("ffe48c")); d.ellipse((6, 5, 9, 9), fill=rgba("fffbe0"))
    for x in (1, 5, 10, 14): d.line((x, 0, x, 15), fill=rgba("d88428"))
    save("marshlight_bladder", im)
    st = canvas(rgba("4a5a34")); d = ImageDraw.Draw(st)
    for x in (3, 9, 13): d.line((x, 0, x, 15), fill=rgba("6b7c46"))
    for y in (1, 6, 12): d.point([(x, y) for x in range(0, 16, 2)], fill=rgba("33412a"))
    save("marshlight_stalk", st)
    save("marshlight_item", grid([
        "................",
        "......sss.......",
        ".....s...ss.....",
        "....s.....s.....",
        "....s....ooo....",
        "...s....oyyyo...",
        "...s...oywwyyo..",
        "...s...oywwyyo..",
        "...s...oyyyyoo..",
        "...S....oyyoo...",
        "...S.....ooo....",
        "..tS......o.....",
        "..tS.tt.........",
        ".ttStt..........",
        "..tSt...........",
        "...S............",
    ], dict(s="6b7c46", S="4a5a34", t="5a7a3c", o="c8701c", y="ffc24a", w="fff6cc")), True)

def windplume():
    top, low = canvas(), canvas(); dt, dl = ImageDraw.Draw(top), ImageDraw.Draw(low)
    blades = [(3, 1, "9aa88c"), (6, 5, "b4c09c"), (9, 10, "a4b094"), (12, 14, "8c9a80"), (8, 8, "c0caa8")]
    for x0, x1, c in blades:
        dl.line((x0 + (x0 - 8) // 4, 15, (x0 + x1) // 2, 0), fill=rgba(c))
    for x0, x1, c in ((2, 0, "7c8c6c"), (13, 15, "7c8c6c"), (5, 3, "8c9c78"), (10, 12, "8c9c78")): dl.line((x0, 15, x1, 6), fill=rgba(c))
    for (x0, x1, c), tip in zip(blades, (4, 0, 5, 2, 9)):   # staggered tips, so the heads do not line up as a fence
        s = (x0 + x1) // 2
        dt.line((s, 15, x1, 10), fill=rgba(c))
        for y in range(tip, min(15, tip + 9)):                    # feathered head: light core, darker barbs
            w = 0 if y == tip else 1; bend = (x1 - 8) * (11 - y) // 30
            for k in range(-w, w + 1):
                x = x1 + bend + k
                if 0 <= x < 16 and (k == 0 or (y + k) % 2 == 0): top.putpixel((x, y), rgba("fbf8ee" if k == 0 else "dcdccc" if abs(k) == 1 else "b8bcae"))
    save("windplume_top", top); save("windplume_bottom", low)

def terrace_rice():
    """Tufts of rice: bright upright blades, a few bent over with a pale ear."""
    im = canvas(); d = ImageDraw.Draw(im); r = random.Random(4)
    for x in (2, 5, 8, 11, 13):
        for k in range(3):
            tip = x + r.randint(-2, 2)
            d.line((x, 15, tip, r.randint(4, 8)), fill=rgba(r.choice(("6fae3a", "8cc84a", "a8d860", "5a9632"))))
    for x, y in ((3, 4), (9, 3), (12, 5)):                        # ears, nodding to one side
        for k, c in enumerate(("e8dc8a", "d8c468", "e8dc8a", "c8b058")): im.putpixel((min(15, x + k // 2), y + k), rgba(c))
    for x in range(1, 15):
        if im.getpixel((x, 15))[3]: im.putpixel((x, 15), rgba("4a7e30"))
    save("terrace_rice", im)

def glowcap_shelf():
    im = canvas(rgba("6a4a86")); d = ImageDraw.Draw(im)          # cap: growth rings, pale rim
    for r, c in ((8, "7e589c"), (6, "946cb0"), (4, "a884c4"), (2, "8a62a8")): d.ellipse((8 - r, 13 - r, 7 + r, 12 + r), outline=rgba(c))
    d.rectangle((0, 0, 15, 1), fill=rgba("d8c0e8")); 
    for x, y in ((3, 6), (11, 5), (6, 9), (13, 11), (2, 12)): d.point((x, y), fill=rgba("e6d4f4"))
    save("glowcap_shelf_top", im)
    g = canvas(rgba("2f9a9c")); d = ImageDraw.Draw(g)           # underside: glowing gills
    for x in range(0, 16, 2): d.line((x, 0, 8 + (x - 8) // 2, 15), fill=rgba("7cf0e0" if x % 4 else "4cc8c4"))
    save("glowcap_shelf_gills", g)
    save("glowcap_shelf_item", grid([
        "................",
        "................",
        "...vvvvvvvv.....",
        ".vvVVpVVVVVvvv..",
        "vVVpVVVVpVVVVVv.",
        "vVVVVVVVVVVpVVVv",
        "rrrrrrrrrrrrrrrr",
        ".gGgGgGgGgGgGg..",
        "..gGgGgGgGgGg...",
        "................",
        "....vvvvvv......",
        "..vvVVpVVVvv....",
        "..rrrrrrrrrr....",
        "...gGgGgGgG.....",
        "....gGgGg.......",
        "................",
    ], dict(v="6a4a86", V="946cb0", p="e6d4f4", r="d8c0e8", g="2f9a9c", G="7cf0e0")), True)

# ---------------------------------------------------------------- models

def box(a, b, tex, rot=None, faces=None):
    e = {"from": a, "to": b, "faces": {f: {"texture": "#" + (faces or {}).get(f, tex)} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot: e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e

def model(name, tex, elements):
    dump(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
         "textures": {k: P + "block/" + v for k, v in tex.items()}, "elements": elements})

def models():
    for n in ("elfbell", "cragroot", "dewcup", "rimebloom", "snowcotton", "terrace_rice"):
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{P}block/{n}"}})
    for h in ("top", "bottom"):
        dump(A / f"models/block/windplume_{h}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{P}block/windplume_{h}"}})
    # Aloe: a rosette of flat thick leaves leaning out, low ones wide open, inner ones upright.
    leaves = [box([7, 0, 7], [9, 8, 9], "leaf")]
    for (a, b, axis, ang) in (([6.5, 0, 9], [9.5, 9, 10.2], "x", 22.5), ([6.5, 0, 5.8], [9.5, 9, 7], "x", -22.5), ([9, 0, 6.5], [10.2, 9, 9.5], "z", -22.5), ([5.8, 0, 6.5], [7, 9, 9.5], "z", 22.5),
                              ([5, 0, 10], [7.6, 8, 11], "x", 45), ([8.4, 0, 5], [11, 8, 6], "x", -45), ([10, 0, 8.4], [11, 8, 11], "z", -45), ([5, 0, 5], [6, 8, 7.6], "z", 45)):
        leaves.append(box(a, b, "leaf", ([8, 0, 8], axis, ang)))
    model("blade_aloe", {"leaf": "blade_aloe_leaf", "particle": "blade_aloe_leaf"}, leaves)
    # Sulfur: leaning spikes with stepped tips on a crust.
    sp = [box([3, 0, 4], [13, 1, 12], "crust"), box([5, 0, 2], [11, 1.4, 14], "crust")]
    for x, z, w, h, axis, ang in ((8, 8, 3, 9, "x", 0), (5, 6, 2, 6, "z", 22.5), (11, 9, 2.4, 7, "z", -22.5), (7, 12, 2, 5, "x", 22.5), (10, 4.5, 2, 5, "x", -22.5)):
        r = ([x, 0, z], axis, ang) if ang else None
        sp.append(box([x - w / 2, 0, z - w / 2], [x + w / 2, h * .7, z + w / 2], "spike", r)); sp.append(box([x - w / 4, h * .7, z - w / 4], [x + w / 4, h, z + w / 4], "spike", r))
    model("sulfur_spikes", {"spike": "sulfur_spike", "crust": "sulfur_crust", "particle": "sulfur_spike"}, sp)
    # Tidebulb: one big bulb and two small ones on curving stems.
    model("tidebulb", {"glow": "tidebulb_glow", "stem": "tidebulb_stem", "particle": "tidebulb_glow"}, [
        box([6, 0, 6], [10, 1, 10], "stem"), box([7.5, 1, 7.5], [8.5, 7, 8.5], "stem"), box([5.5, 7, 5.5], [10.5, 12, 10.5], "glow"), box([6.5, 12, 6.5], [9.5, 13, 9.5], "glow"), box([6.5, 6.2, 6.5], [9.5, 7, 9.5], "stem"),
        box([4.6, 0, 9.6], [5.4, 4, 10.4], "stem", ([5, 0, 10], "z", 22.5)), box([2, 3.6, 8.7], [4.8, 6.4, 11.3], "glow"),
        box([10.6, 0, 5], [11.4, 3, 5.8], "stem", ([11, 0, 5], "z", -22.5)), box([11, 2.6, 4], [13.4, 5, 6.4], "glow")])
    # Marshlight: bent stalk, lamp hanging from its tip, two mud leaves.
    model("marshlight", {"lamp": "marshlight_bladder", "stalk": "marshlight_stalk", "particle": "marshlight_stalk"}, [
        box([4, 0, 7.4], [5.2, 9, 8.6], "stalk"), box([4, 8.4, 7.4], [5.2, 14.4, 8.6], "stalk", ([4.6, 9, 8], "z", -22.5)), box([6.4, 13.6, 7.5], [11, 14.6, 8.5], "stalk"),
        box([10, 11.6, 7.6], [10.8, 14, 8.4], "stalk"), box([8.4, 10.8, 6], [12.4, 11.8, 10], "stalk"), box([7.9, 5.8, 5.5], [12.9, 10.8, 10.5], "lamp"), box([9, 4.9, 6.6], [11.8, 5.8, 9.4], "lamp"),
        box([4.4, 0, 8], [5, 7, 11], "stalk", ([4.6, 0, 8], "x", 22.5)), box([4.4, 0, 5], [5, 6, 8], "stalk", ([4.6, 0, 8], "x", -22.5))])
    # Shelf: two stacked brackets, narrower toward the lip, gills under each. Model faces north (grows toward -z).
    f = {"up": "top", "down": "gills"}
    model("glowcap_shelf", {"top": "glowcap_shelf_top", "gills": "glowcap_shelf_gills", "particle": "glowcap_shelf_top"}, [
        box([1, 9, 9], [15, 11, 16], "top", None, f), box([2, 9, 6], [14, 10.6, 9], "top", None, f), box([4, 9, 3], [12, 10, 6], "top", None, f), box([2, 8, 7], [14, 9, 16], "gills"),
        box([3, 4, 12], [12, 5.2, 16], "top", None, f), box([4, 4, 10], [11, 4.8, 12], "top", None, f), box([4, 3, 11], [11, 4, 16], "gills")])

# ---------------------------------------------------------------- data

ING = lambda i: {"item": i}
def shapeless(name, items, result, count=1, comps=None):
    r = {"id": result, "count": count}
    if comps: r["components"] = comps
    dump(D / f"projectzero/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [ING(i) for i in items], "result": r})

# name: (display name, biome, patch count per chunk, tries, spread)
PLANTS = {
    "elfbell": ("Elfbell", "elderwood", 2, 24, 5), "cragroot": ("Cragroot", "sky_pillars", 1, 10, 6), "dewcup": ("Dewcup", "cloud_forest", 2, 18, 5),
    "blade_aloe": ("Blade Aloe", "tsingy", 2, 14, 6), "tidebulb": ("Tidebulb", "karst_bay", 3, 24, 6), "sulfur_spikes": ("Sulfur Spikes", "geyser_basin", 2, 16, 4),
    "rimebloom": ("Rimebloom", "ice_cathedral", 2, 16, 5), "snowcotton": ("Snowcotton", "crystal_tundra", 2, 22, 5), "marshlight": ("Marshlight", "sunken_marsh", 2, 12, 6),
    "windplume": ("Windplume", "shattered_plateau", 3, 40, 6), "glowcap_shelf": ("Glowcap Shelf", None, 0, 0, 0),
    "terrace_rice": ("Terrace Rice", None, 0, 0, 0),
}
FLAT = ("elfbell", "dewcup", "rimebloom", "snowcotton", "terrace_rice")   # these show their plant drawing; the rest have an icon of their own

def data():
    lang_f = A / "lang/en_us.json"; lang = json.loads(lang_f.read_text()); before = dict(lang)
    for n, (label, biome, count, tries, spread) in PLANTS.items():
        lang.setdefault(f"block.projectzero.{n}", label)
        icon = f"{P}block/{n}" if n in FLAT else f"{P}block/windplume_top" if n == "windplume" else f"{P}item/{n}_item"
        dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": icon}})
        if n == "windplume":
            dump(A / f"blockstates/{n}.json", {"variants": {"half=lower": {"model": f"{P}block/{n}_bottom"}, "half=upper": {"model": f"{P}block/{n}_top"}}})
        elif n == "glowcap_shelf":
            dump(A / f"blockstates/{n}.json", {"variants": {f"facing={f}": {"model": f"{P}block/{n}", **({"y": y} if y else {})} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        elif n in FLAT or n == "cragroot":
            dump(A / f"blockstates/{n}.json", {"variants": {"": {"model": f"{P}block/{n}"}}})
        else:                                            # solid models turn at random so patches do not repeat
            dump(A / f"blockstates/{n}.json", {"variants": {"": [{"model": f"{P}block/{n}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
        cond = [{"condition": "minecraft:survives_explosion"}]
        if n == "windplume": cond.append({"condition": "minecraft:block_state_property", "block": P + n, "properties": {"half": "lower"}})
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": cond}]})
        if not biome: continue
        water = n == "tidebulb"
        state = {"Name": P + n}
        if water: state["Properties"] = {"waterlogged": "true"}
        if n == "windplume": state["Properties"] = {"half": "lower"}
        dump(D / f"projectzero/worldgen/configured_feature/{n}_patch.json", {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": spread, "y_spread": 3, "feature": {
            "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": state}}},
            "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:water" if water else "minecraft:air"}}]}}})
        place = [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"}]
        if not water: place.append({"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0})
        place += [{"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR_WG" if water else "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]
        dump(D / f"projectzero/worldgen/placed_feature/{n}_patch.json", {"feature": f"{P}{n}_patch", "placement": place})
        bf = D / f"projectzero/worldgen/biome/{biome}.json"; b = json.loads(bf.read_text())
        if f"{P}{n}_patch" not in b["features"][9]:
            b["features"][9].append(f"{P}{n}_patch"); dump(bf, b)
    if lang != before: lang_f.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    shapeless("shroomlight_from_glowcap_shelf", [P + "glowcap_shelf"] * 4, "minecraft:shroomlight")
    shapeless("elfbell_night_draught", [P + "elfbell", P + "elfbell", "minecraft:sugar", "minecraft:glass_bottle"], "minecraft:potion", 1, {"minecraft:potion_contents": {"potion": "minecraft:night_vision"}})
    shapeless("slime_ball_from_dewcup", [P + "dewcup"] * 2, "minecraft:slime_ball")
    shapeless("prismarine_crystals_from_tidebulb", [P + "tidebulb"] * 2, "minecraft:prismarine_crystals")
    shapeless("gunpowder_from_sulfur_spikes", [P + "sulfur_spikes", P + "sulfur_spikes", "minecraft:charcoal"], "minecraft:gunpowder", 2)
    shapeless("white_wool_from_snowcotton", [P + "snowcotton"] * 4, "minecraft:white_wool")
    shapeless("feather_from_windplume", [P + "windplume"] * 2, "minecraft:feather")
    shapeless("bread_from_terrace_rice", [P + "terrace_rice"] * 4, "minecraft:bread")
    shapeless("frost_arrows_from_rimebloom", [P + "rimebloom"] + ["minecraft:arrow"] * 4, "minecraft:tipped_arrow", 4, {"minecraft:potion_contents": {"potion": "minecraft:slowness"}})
    dump(D / "projectzero/recipe/lantern_from_marshlight.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["NNN", "NMN", "NNN"],
         "key": {"N": ING("minecraft:iron_nugget"), "M": ING(P + "marshlight")}, "result": {"id": "minecraft:lantern", "count": 2}})
    tag = D / "minecraft/tags/block/mineable/pickaxe.json"; t = json.loads(tag.read_text())
    if P + "sulfur_spikes" not in t["values"]: t["values"].append(P + "sulfur_spikes"); dump(tag, t)

if __name__ == "__main__":
    for f in (elfbell, cragroot, dewcup, blade_aloe, tidebulb, sulfur_spikes, rimebloom, snowcotton, marshlight, windplume, glowcap_shelf, terrace_rice): f()
    models(); data()
