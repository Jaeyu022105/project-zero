"""Draw the block textures owned by the fantasy reshape pass.

Run from the repository root. ``--preview`` writes an enlarged sheet and a
three-by-three tile sheet to the ignored tools/textures/preview directory.
"""
from pathlib import Path
import argparse
from PIL import Image, ImageDraw
from pz_art import save as save_png

OUT = Path("src/main/resources/assets/projectzero/textures/block")
PREVIEW = Path("tools/textures/preview")


def canvas(color=(0, 0, 0, 0)):
    return Image.new("RGBA", (16, 16), color)


def save(name, im):
    save_png(im, OUT / f"{name}.png")


def lantern():
    im = canvas(); d = ImageDraw.Draw(im)
    # Spirit-bamboo frame around warm rice paper.
    d.rectangle((4, 3, 11, 12), fill=(255, 206, 112, 255))
    d.rectangle((5, 4, 10, 11), fill=(255, 225, 157, 255))
    d.rectangle((6, 5, 9, 10), fill=(255, 239, 190, 255))
    d.rectangle((3, 2, 12, 3), fill=(69, 103, 72, 255))
    d.rectangle((4, 1, 11, 2), fill=(150, 186, 126, 255))
    d.rectangle((3, 12, 12, 13), fill=(70, 100, 69, 255))
    d.line((4, 3, 4, 12), fill=(63, 89, 63, 255)); d.line((11, 3, 11, 12), fill=(90, 129, 82, 255))
    d.line((7, 3, 7, 12), fill=(191, 145, 78, 255)); d.line((8, 3, 8, 12), fill=(191, 145, 78, 255))
    d.line((5, 5, 5, 10), fill=(255, 246, 205, 255)); d.line((10, 5, 10, 10), fill=(237, 182, 94, 255))
    d.rectangle((6, 13, 9, 14), fill=(67, 94, 64, 255)); d.point((7, 15), fill=(151, 190, 128, 255))
    save("spirit_lantern", im)
    # Material tile: models crop this by each cuboid's bounds instead of squeezing
    # a front-view lantern illustration across every one-pixel frame face.
    frame=Image.new("RGBA",(16,16),(88,132,86,255)); f=ImageDraw.Draw(frame)
    f.rectangle((0,0,3,15),fill=(57,96,66,255)); f.rectangle((1,0,1,15),fill=(133,169,105,255))
    f.rectangle((5,0,7,15),fill=(166,191,127,255)); f.rectangle((6,0,6,15),fill=(205,211,151,255))
    f.rectangle((10,0,11,15),fill=(68,112,73,255)); f.rectangle((14,0,15,15),fill=(47,84,61,255))
    f.line((0,4,15,4),fill=(112,151,91,255)); f.line((0,11,15,11),fill=(72,119,75,255))
    save("spirit_lantern_frame", frame)
    paper=Image.new("RGBA",(16,16),(255,225,166,255)); p=ImageDraw.Draw(paper)
    p.rectangle((0,0,15,15),fill=(255,231,178,255)); p.rectangle((1,0,1,15),fill=(255,244,210,255))
    p.rectangle((8,0,8,15),fill=(255,240,197,255)); p.rectangle((14,0,15,15),fill=(247,208,138,255))
    p.line((0,5,15,5),fill=(255,235,189,255)); p.line((0,12,15,12),fill=(255,223,158,255))
    save("spirit_lantern_paper", paper)


def mana_lamp():
    im=canvas(); d=ImageDraw.Draw(im)
    d.rectangle((2, 11, 13, 14), fill=(73, 65, 88, 255)); d.rectangle((3, 10, 12, 12), fill=(130, 121, 145, 255))
    d.line((3, 11, 12, 11), fill=(191, 184, 192, 255)); d.line((2, 14, 13, 14), fill=(48, 43, 65, 255))
    d.rectangle((6, 8, 9, 11), fill=(91, 77, 112, 255)); d.rectangle((7, 6, 8, 9), fill=(126, 71, 197, 255))
    d.rectangle((7, 3, 8, 5), fill=(186, 117, 255, 255)); d.point((7, 3), fill=(246, 231, 255, 255))
    d.line((6, 6, 6, 9), fill=(116, 76, 175, 255)); d.line((9, 4, 9, 8), fill=(91, 55, 151, 255))
    save("mana_lamp", im)
    frame=Image.new("RGBA",(16,16),(101,91,123,255)); f=ImageDraw.Draw(frame)
    f.rectangle((0,0,3,15),fill=(70,63,91,255)); f.rectangle((1,0,1,15),fill=(168,156,180,255))
    f.rectangle((6,0,7,15),fill=(148,135,166,255)); f.rectangle((12,0,13,15),fill=(82,73,104,255))
    f.rectangle((14,0,15,15),fill=(58,52,78,255)); f.line((0,4,15,4),fill=(179,164,185,255))
    save("mana_lamp_frame", frame)
    base=Image.new("RGBA",(16,16),(92,84,112,255)); b=ImageDraw.Draw(base)
    b.rectangle((0,0,15,3),fill=(139,128,155,255)); b.rectangle((0,4,15,11),fill=(111,101,132,255))
    b.rectangle((0,12,15,15),fill=(74,67,96,255)); b.line((0,3,15,3),fill=(190,178,195,255))
    b.line((2,8,7,8),fill=(133,120,150,255)); b.line((10,11,15,11),fill=(85,77,109,255))
    save("mana_lamp_base", base)
    gem=Image.new("RGBA",(16,16),(107,66,181,255)); g=ImageDraw.Draw(gem)
    g.rectangle((0,0,4,15),fill=(78,47,149,255)); g.rectangle((1,0,1,15),fill=(173,129,232,255))
    g.rectangle((5,0,9,15),fill=(145,99,218,255)); g.rectangle((6,0,7,15),fill=(214,181,250,255))
    g.rectangle((11,0,13,15),fill=(102,65,187,255)); g.rectangle((14,0,15,15),fill=(67,49,139,255))
    g.line((0,5,15,5),fill=(185,145,232,255)); g.line((0,12,15,12),fill=(91,61,168,255))
    save("mana_lamp_crystal", gem)


def basket():
    im=Image.new("RGBA",(16,16),(164,119,63,255)); d=ImageDraw.Draw(im)
    # Woven material tile: alternating bands stay crisp on narrow basket walls.
    for y in range(16):
        if y%2==0: d.line((0,y,15,y),fill=(117,82,48,255))
        for x in range((y%2),16,4): d.rectangle((x,y,x+1,y),fill=(220,177,105,255))
    d.line((0,0,15,0),fill=(238,201,134,255)); d.line((0,15,15,15),fill=(94,69,45,255))
    save("reed_basket", im)
    rim=Image.new("RGBA",(16,16),(177,132,74,255)); r=ImageDraw.Draw(rim)
    r.rectangle((0,0,15,3),fill=(224,186,119,255)); r.rectangle((0,4,15,11),fill=(154,111,61,255))
    r.rectangle((0,12,15,15),fill=(104,76,48,255)); r.line((0,1,15,1),fill=(242,209,144,255))
    save("reed_basket_rim", rim)
    inside=Image.new("RGBA",(16,16),(86,63,43,255)); t=ImageDraw.Draw(inside)
    t.rectangle((0,0,15,3),fill=(132,95,55,255)); t.rectangle((0,4,15,11),fill=(105,75,48,255))
    t.rectangle((0,12,15,15),fill=(68,52,39,255)); t.line((1,1,14,1),fill=(172,130,75,255))
    save("reed_basket_inside", inside)


def lotus_pad():
    im=canvas(); d=ImageDraw.Draw(im)
    d.polygon([(8,2),(12,3),(14,6),(14,10),(11,13),(7,14),(3,12),(1,8),(3,4),(6,2)], fill=(79,143,91,255))
    d.polygon([(8,3),(11,4),(13,7),(12,10),(9,12),(6,12),(3,10),(3,6),(6,4)], fill=(112,183,108,255))
    d.polygon([(8,2),(7,7),(6,12),(8,11),(9,7)], fill=(49,116,73,255))
    d.line((8,3,8,9), fill=(171,215,128,255)); d.line((8,8,4,6), fill=(154,208,119,255)); d.line((8,8,12,6), fill=(154,208,119,255))
    d.polygon([(7,7),(8,7),(9,9),(8,10)], fill=(0,0,0,0))
    save("lotus_pad", im)
    flower=Image.new("RGBA",(16,16),(229,116,164,255)); p=ImageDraw.Draw(flower)
    # Petal material tile with a small warm center reserved for the raised pistil.
    p.rectangle((0,0,15,3),fill=(249,157,190,255)); p.rectangle((0,4,15,11),fill=(231,119,166,255))
    p.rectangle((0,12,15,15),fill=(190,74,132,255)); p.line((0,4,15,4),fill=(255,187,207,255))
    p.rectangle((7,7,8,8),fill=(255,225,142,255)); p.point((6,7),fill=(247,183,101,255))
    p.point((9,8),fill=(247,183,101,255)); p.point((8,9),fill=(247,183,101,255))
    save("flowering_lotus", flower)


def brine_reeds():
    im=canvas(); d=ImageDraw.Draw(im)
    for x,top,col in [(3,7,(99,143,93,255)),(7,2,(143,177,112,255)),(12,5,(81,128,91,255))]:
        d.line((x,15,x,top+2), fill=col); d.line((x+1,15,x+1,top+2), fill=(58,102,75,255))
        d.ellipse((x-1,top-1,x+2,top+3), fill=(133,91,55,255)); d.point((x,top), fill=(200,150,83,255))
        d.point((x-1,top+2), fill=(82,121,79,255))
    d.line((7,11,4,8), fill=(111,160,97,255)); d.line((7,13,10,10), fill=(111,160,97,255))
    d.line((2,15,14,15), fill=(71,107,75,255))
    save("brine_reeds", im)
    stem=Image.new("RGBA",(16,16),(102,151,93,255)); s=ImageDraw.Draw(stem)
    s.rectangle((0,0,3,15),fill=(62,111,77,255)); s.rectangle((4,0,10,15),fill=(139,178,104,255))
    s.rectangle((6,0,7,15),fill=(182,203,125,255)); s.rectangle((12,0,15,15),fill=(77,129,82,255))
    s.line((0,5,15,5),fill=(115,162,91,255)); s.line((0,12,15,12),fill=(89,140,84,255))
    save("brine_reeds_stem",stem)
    # Seedheads are a material tile too: opaque pixels across the tile keep the
    # small cuboids from sampling transparent corners and vanishing at block scale.
    seed=Image.new("RGBA",(16,16),(147,99,58,255)); h=ImageDraw.Draw(seed)
    h.rectangle((0,0,3,15),fill=(112,72,47,255)); h.rectangle((4,0,10,15),fill=(174,119,66,255))
    h.rectangle((6,0,7,15),fill=(218,171,96,255)); h.rectangle((12,0,15,15),fill=(128,82,49,255))
    h.line((0,4,15,4),fill=(195,143,80,255)); h.line((0,11,15,11),fill=(131,85,52,255))
    save("brine_reeds_seed",seed)


def thorns():
    im=canvas(); d=ImageDraw.Draw(im)
    # Crooked crimson stems and unmistakable outward-facing thorns.
    for pts in [[(2,15),(5,11),(4,8),(8,4),(7,1)],[(7,15),(8,11),(12,8),(11,5),(14,2)],[(3,12),(2,9),(5,6)],[(9,12),(12,11),(14,13)]]:
        d.line(pts, fill=(76,35,45,255), width=2); d.line([(x,y-1) for x,y in pts], fill=(135,51,62,255), width=1)
    for pts in [[(5,10),(2,8)],[(5,8),(7,10)],[(8,7),(11,9)],[(11,6),(9,4)],[(12,9),(15,7)],[(4,13),(1,12)]]:
        d.line(pts, fill=(187,67,73,255)); d.point(pts[-1], fill=(230,126,102,255))
    d.point((6,11), fill=(218,102,91,255)); d.point((10,10), fill=(201,77,80,255))
    save("thornwood_thorns", im)
    bark=Image.new("RGBA",(16,16),(91,37,48,255)); b=ImageDraw.Draw(bark)
    b.rectangle((0,0,3,15),fill=(59,29,42,255)); b.rectangle((4,0,9,15),fill=(119,42,55,255))
    b.rectangle((6,0,7,15),fill=(155,55,62,255)); b.rectangle((12,0,15,15),fill=(73,32,45,255))
    b.line((0,4,15,4),fill=(137,48,57,255)); b.line((0,11,15,11),fill=(78,33,46,255))
    save("thornwood_thorns_bark",bark)


def firefly_bush():
    im=canvas(); d=ImageDraw.Draw(im)
    d.rectangle((6,10,9,15), fill=(78,66,48,255)); d.line((7,10,4,14), fill=(96,78,50,255)); d.line((8,10,12,14), fill=(74,66,48,255))
    d.ellipse((2,3,13,12), fill=(48,101,72,255)); d.ellipse((4,2,11,10), fill=(71,139,87,255))
    d.ellipse((5,3,9,8), fill=(102,174,100,255)); d.point((4,6), fill=(131,189,112,255)); d.point((11,8), fill=(42,91,65,255))
    # Bright glints are sparse and clustered, not random noise.
    for x,y in [(6,4),(9,6),(5,8),(10,9)]:
        d.point((x,y), fill=(250,229,143,255)); d.point((x,y+1), fill=(174,209,105,255))
    save("firefly_bush", im)
    leaves=Image.new("RGBA",(16,16),(48,105,73,255)); l=ImageDraw.Draw(leaves)
    l.rectangle((0,0,3,15),fill=(34,80,61,255)); l.rectangle((4,0,10,15),fill=(68,139,85,255))
    l.rectangle((6,0,8,15),fill=(93,165,94,255)); l.rectangle((12,0,15,15),fill=(39,91,67,255))
    l.rectangle((2,2,4,4),fill=(121,180,101,255)); l.rectangle((10,9,12,11),fill=(91,157,83,255))
    l.point((7,5),fill=(255,232,142,255)); l.point((4,12),fill=(250,221,133,255))
    l.point((12,3),fill=(250,230,149,255)); save("firefly_bush_foliage",leaves)


def mana_crystal():
    root=Image.new("RGBA",(16,16),(84,76,117,255)); rd=ImageDraw.Draw(root)
    rd.polygon(((0,2),(6,0),(10,3),(8,7),(2,8)),fill=(110,99,145,255))
    rd.polygon(((5,8),(10,4),(15,7),(13,13),(7,15),(2,12)),fill=(72,67,109,255))
    rd.line((1,3,5,2),fill=(172,158,194,255)); rd.line((8,10,12,7),fill=(64,212,231,255))
    save("mana_crystal_root",root)
    im=Image.new("RGBA",(16,16),(91,75,181,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(5,0),(8,4),(4,8),(0,6)),fill=(126,105,211,255))
    d.polygon(((5,0),(10,0),(8,4),(12,8),(8,12),(4,8),(8,4)),fill=(176,155,236,255))
    d.polygon(((10,0),(15,0),(15,7),(12,8),(8,4)),fill=(100,84,190,255))
    d.polygon(((0,6),(4,8),(3,12),(0,15)),fill=(66,59,147,255))
    d.polygon(((4,8),(8,12),(12,8),(15,11),(13,15),(6,15),(3,12)),fill=(118,99,204,255))
    d.line((2,2,4,1,6,4),fill=(229,222,255,255)); d.line((9,2,11,1,13,3),fill=(210,196,255,255))
    d.line((6,10,8,12,10,10),fill=(66,221,242,255)); d.point((7,11),fill=(246,254,255,255))
    save("mana_crystal", im)


def face(texture, uv=None, cull=None, rotation=None):
    value={"texture":f"#{texture}"}
    if uv is not None:
        value["uv"]=list(uv)
    if cull: value["cullface"]=cull
    if rotation is not None: value["rotation"]=rotation
    return value


def cuboid(frm, to, texture, uv=None, faces=None, rotation=None):
    # Let Minecraft derive UV bounds from the cuboid dimensions. Explicitly mapping
    # every tiny face to all 16 pixels was stretching complete illustrations onto posts.
    faces=faces or {f:face(texture, uv) for f in ("north","south","east","west","up","down")}
    element={"from":frm,"to":to,"faces":faces}
    if rotation: element["rotation"]=rotation
    return element


def write_models():
    models=Path("src/main/resources/assets/projectzero/models/block")
    items=Path("src/main/resources/assets/projectzero/models/item")
    def write(path, obj):
        import json
        path.write_text(json.dumps(obj, indent=2)+"\n", encoding="utf-8")
    # Shared cutout render type is declared in model JSON as required by 1.21.
    lamp_tex={"paper":"projectzero:block/spirit_lantern_paper","frame":"projectzero:block/spirit_lantern_frame","particle":"projectzero:block/spirit_lantern_paper"}
    lantern_elements=[
        cuboid([5,5,5],[11,11,11],"paper"),
        cuboid([4,3,4],[12,5,12],"frame"), cuboid([4,11,4],[12,13,12],"frame"),
        cuboid([4,5,4],[5,11,5],"frame"), cuboid([11,5,4],[12,11,5],"frame"),
        cuboid([4,5,11],[5,11,12],"frame"), cuboid([11,5,11],[12,11,12],"frame"),
        cuboid([7,1,7],[9,3,9],"frame"), cuboid([6,13,6],[10,14,10],"frame")]
    for n in ("spirit_lantern","spirit_lantern_hanging"):
        els=list(lantern_elements)
        if n.endswith("hanging"):
            els.append(cuboid([7,14,7],[9,16,9],"frame"))
        write(models/f"{n}.json",{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":lamp_tex,"elements":els})
    write(items/"spirit_lantern.json",{"parent":"projectzero:block/spirit_lantern","display":{"gui":{"rotation":[25,225,0],"scale":[0.85,0.85,0.85]},"ground":{"translation":[0,2,0],"scale":[0.8,0.8,0.8]},"fixed":{"scale":[0.75,0.75,0.75]}}})
    # Mana lamp: stone plinth, narrow crystal and an open cage so it reads as an object.
    lfaces={"all":"projectzero:block/mana_lamp_base","particle":"projectzero:block/mana_lamp_base"}
    els=[cuboid([2,0,2],[14,3,14],"all"), cuboid([5,3,5],[11,5,11],"all"),
         cuboid([6,5,6],[10,12,10],"crystal"), cuboid([4,5,4],[5,12,5],"frame"),
         cuboid([11,5,4],[12,12,5],"frame"), cuboid([4,5,11],[5,12,12],"frame"),
         cuboid([11,5,11],[12,12,12],"frame"), cuboid([5,11,4],[11,12,5],"frame"),
         cuboid([5,11,11],[11,12,12],"frame"), cuboid([4,11,5],[5,12,11],"frame"),
         cuboid([11,11,5],[12,12,11],"frame")]
    write(models/"mana_lamp.json",{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{**lfaces,"crystal":"projectzero:block/mana_lamp_crystal","frame":"projectzero:block/mana_lamp_frame"},"elements":els})
    write(items/"mana_lamp.json",{"parent":"projectzero:block/mana_lamp","display":{"gui":{"rotation":[25,225,0],"scale":[0.9,0.9,0.9]},"ground":{"translation":[0,2,0],"scale":[0.8,0.8,0.8]}}})
    # Open-top basket ring with non-overlapping wall and rim sections.
    write(models/"reed_basket.json",{"parent":"minecraft:block/block","textures":{"side":"projectzero:block/reed_basket","rim":"projectzero:block/reed_basket_rim","inside":"projectzero:block/reed_basket_inside","particle":"projectzero:block/reed_basket"},"elements":[
        cuboid([3,0,3],[13,2,13],"side"),
        cuboid([5,2,3],[11,12,5],"side"),cuboid([5,2,11],[11,12,13],"side"),
        cuboid([3,2,5],[5,12,11],"side"),cuboid([11,2,5],[13,12,11],"side"),
        cuboid([4,12,2],[12,14,4],"rim"),cuboid([4,12,12],[12,14,14],"rim"),
        cuboid([2,12,4],[4,14,12],"rim"),cuboid([12,12,4],[14,14,12],"rim"),
        cuboid([5,2,5],[11,3,11],"inside")
    ]})
    write(items/"reed_basket.json",{"parent":"projectzero:block/reed_basket","display":{"gui":{"rotation":[25,225,0],"scale":[0.9,0.9,0.9]},"ground":{"translation":[0,2,0],"scale":[0.85,0.85,0.85]}}})
    # Thin notched pads; bloom petals are crossed, independently raised planes.
    pad_faces={"up":face("pad"),"down":face("pad"),"north":face("pad"),"south":face("pad"),"east":face("pad"),"west":face("pad")}
    pad={"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"pad":"projectzero:block/lotus_pad","flower":"projectzero:block/flowering_lotus","particle":"projectzero:block/lotus_pad"},"elements":[
        cuboid([1,0,1],[15,1,15],"pad",faces=pad_faces)]}
    write(models/"lotus_pad.json",pad)
    flower=dict(pad); petal_faces={f:face("flower") for f in ("north","south","east","west","up")}
    flower["elements"]=[*pad["elements"],
        cuboid([6,1,3],[10,4,7],"flower",faces=petal_faces),
        cuboid([6,1,9],[10,4,13],"flower",faces=petal_faces),
        cuboid([3,1,6],[7,4,10],"flower",faces=petal_faces),
        cuboid([9,1,6],[13,4,10],"flower",faces=petal_faces),
        cuboid([7,1,7],[9,4,9],"flower",faces=petal_faces),
        cuboid([7,4,7],[9,5,9],"flower",uv=(7,7,9,9))]
    write(models/"flowering_lotus.json",flower)
    for n in ("lotus_pad","flowering_lotus"):
        write(items/f"{n}.json",{"parent":f"projectzero:block/{n}","display":{"gui":{"rotation":[30,225,0],"scale":[0.9,0.9,0.9]},"ground":{"translation":[0,2,0],"scale":[0.85,0.85,0.85]}}})
    # Separate axis-aligned stalks and seed heads stay rooted and remain readable from above.
    reed_textures={"stem":"projectzero:block/brine_reeds_stem","seed":"projectzero:block/brine_reeds_seed","particle":"projectzero:block/brine_reeds_stem"}
    lower={"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":reed_textures,"elements":[
        cuboid([3,0,4],[5,16,6],"stem"),
        cuboid([7,0,9],[9,16,11],"stem"),
        cuboid([11,0,3],[13,16,5],"stem"),
        cuboid([4,5,4],[7,7,5],"stem"),cuboid([8,8,10],[11,10,11],"stem"),
        cuboid([10,6,3],[12,8,4],"stem")]}
    upper={"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":reed_textures,"elements":[
        cuboid([3,0,4],[5,7,6],"stem"),cuboid([2,7,4],[6,10,6],"seed"),
        cuboid([7,0,9],[9,12,11],"stem"),cuboid([6,12,9],[10,16,11],"seed"),
        cuboid([11,0,3],[13,9,5],"stem"),cuboid([10,9,3],[14,13,5],"seed"),
        cuboid([4,3,4],[7,5,5],"stem"),cuboid([8,6,10],[11,8,11],"stem"),
        cuboid([10,4,3],[12,6,4],"stem")]}
    write(models/"brine_reeds_lower.json",lower)
    write(models/"brine_reeds_upper.json",upper)
    write(items/"brine_reeds.json",{"parent":"projectzero:block/brine_reeds_lower","display":{"gui":{"rotation":[0,0,0],"scale":[0.7,0.7,0.7]},"ground":{"translation":[0,2,0],"scale":[0.65,0.65,0.65]}}})
    # Every crooked branch touches the central stem; no rotated rods float at corners.
    thorn={"parent":"minecraft:block/block","textures":{"thorn":"projectzero:block/thornwood_thorns_bark","particle":"projectzero:block/thornwood_thorns_bark"},"elements":[
        cuboid([7,0,7],[9,14,9],"thorn"),
        cuboid([3,6,7],[7,8,9],"thorn"),cuboid([9,8,7],[13,10,9],"thorn"),
        cuboid([5,10,7],[7,12,9],"thorn"),cuboid([9,11,7],[11,13,9],"thorn"),
        cuboid([4,8,7],[6,10,9],"thorn"),cuboid([10,6,7],[12,8,9],"thorn"),
        cuboid([5,12,7],[7,14,9],"thorn"),cuboid([9,13,7],[11,15,9],"thorn") ]}
    write(models/"thornwood_thorns.json",thorn)
    write(items/"thornwood_thorns.json",{"parent":"projectzero:block/thornwood_thorns","display":{"gui":{"rotation":[0,0,0],"scale":[0.75,0.75,0.75]},"ground":{"translation":[0,2,0],"scale":[0.7,0.7,0.7]}}})
    write(models/"firefly_bush.json",{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"leaf":"projectzero:block/firefly_bush_foliage","wood":"projectzero:block/firefly_bush","particle":"projectzero:block/firefly_bush_foliage"},"elements":[
        cuboid([7,0,7],[9,4,9],"wood"),
        cuboid([4,4,4],[12,10,12],"leaf"),
        cuboid([2,5,5],[4,10,11],"leaf"),cuboid([12,5,5],[14,10,11],"leaf"),
        cuboid([5,10,5],[11,13,11],"leaf"),
        cuboid([5,5,2],[11,9,4],"leaf"),cuboid([5,5,12],[11,9,14],"leaf") ]})
    write(items/"firefly_bush.json",{"parent":"minecraft:item/generated","textures":{"layer0":"projectzero:block/firefly_bush"}})
    # A shared grounded vein with squat, sharply tapered shards: facets read as crystal, not foliage.
    crystal_tex={"crystal":"projectzero:block/mana_crystal","root":"projectzero:block/mana_crystal_root","particle":"projectzero:block/mana_crystal"}
    crystals=[cuboid([2,0,2],[14,2,14],"root"),cuboid([4,2,4],[12,3,12],"root")]
    for x,z,height in ((6,6,13),(2,7,8),(10,7,9),(6,2,7),(7,10,6)):
        cx,cz=x+2,z+2
        crystals += [cuboid([cx-2,3,cz-2],[cx+2,5,cz+2],"crystal"),
                     cuboid([cx-1,5,cz-1],[cx+1, height-3, cz+1],"crystal"),
                     cuboid([cx-1, height-3, cz-1],[cx, height-1, cz],"crystal"),
                     cuboid([cx-1, height-1, cz],[cx, height, cz+1],"crystal")]
    write(models/"mana_crystal.json",{"parent":"minecraft:block/block","ambientocclusion":False,"render_type":"minecraft:cutout","textures":crystal_tex,"elements":crystals})
    write(items/"mana_crystal.json",{"parent":"projectzero:block/mana_crystal","display":{"gui":{"rotation":[30,225,0],"scale":[0.65,0.65,0.65]},"ground":{"translation":[0,2,0],"scale":[0.6,0.6,0.6]}}})


def preview():
    PREVIEW.mkdir(parents=True, exist_ok=True)
    paths=sorted(OUT.glob("*.png"))
    sheet=Image.new("RGBA", (4*160, ((len(paths)+3)//4)*176), (37,35,46,255)); d=ImageDraw.Draw(sheet)
    for i,path in enumerate(paths):
        im=Image.open(path).convert("RGBA"); im=im.resize((128,128), Image.Resampling.NEAREST)
        x=(i%4)*160+16; y=(i//4)*176+4; sheet.alpha_composite(im,(x,y)); d.text((x,y+132),path.stem,fill=(245,239,223,255))
    sheet.save(PREVIEW/"art4-shaped.png")
    tiles=[]
    for name in ("reed_basket", "mana_lamp", "spirit_lantern"):
        im=Image.open(OUT/f"{name}.png").convert("RGBA").resize((32,32),Image.Resampling.NEAREST)
        tile=Image.new("RGBA",(96,96),(35,35,43,255))
        for y in range(0,96,32):
            for x in range(0,96,32): tile.alpha_composite(im,(x,y))
        tiles.append(tile)
    row=Image.new("RGBA",(len(tiles)*96,96),(35,35,43,255))
    for i,tile in enumerate(tiles): row.alpha_composite(tile,(i*96,0))
    row.save(PREVIEW/"art4-shaped-tiling.png")


def generate():
    OUT.mkdir(parents=True, exist_ok=True)
    for draw in (lantern,mana_lamp,basket,lotus_pad,brine_reeds,thorns,firefly_bush,mana_crystal): draw()
    write_models()


if __name__ == "__main__":
    generate()
    if "--preview" in __import__("sys").argv: preview()
