"""Draw the block textures owned by the fantasy reshape pass.

Run from the repository root. ``--preview`` writes an enlarged sheet and a
three-by-three tile sheet to the ignored tools/textures/preview directory.
"""
from pathlib import Path
import argparse
from PIL import Image, ImageDraw

OUT = Path("src/main/resources/assets/projectzero/textures/block")
PREVIEW = Path("tools/textures/preview")


def canvas(color=(0, 0, 0, 0)):
    return Image.new("RGBA", (16, 16), color)


def save(name, im):
    im.save(OUT / f"{name}.png", format="PNG", optimize=True)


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
    frame=canvas(); f=ImageDraw.Draw(frame)
    f.rectangle((3, 2, 12, 3), fill=(72, 111, 76, 255)); f.rectangle((4, 1, 11, 2), fill=(161, 195, 131, 255))
    f.rectangle((3, 12, 12, 13), fill=(58, 91, 63, 255)); f.rectangle((4, 3, 5, 12), fill=(80, 126, 82, 255))
    f.rectangle((10, 3, 11, 12), fill=(53, 87, 61, 255)); f.rectangle((7, 3, 8, 12), fill=(163, 184, 119, 255))
    f.rectangle((6, 13, 9, 14), fill=(66, 98, 65, 255)); f.line((7, 0, 8, 1), fill=(108, 145, 98, 255))
    save("spirit_lantern_frame", frame)
    paper=canvas((255, 218, 148, 255)); p=ImageDraw.Draw(paper)
    p.rectangle((1, 1, 14, 14), fill=(255, 226, 164, 255)); p.rectangle((2, 2, 13, 13), fill=(255, 239, 194, 255))
    p.line((3, 3, 3, 12), fill=(255, 248, 211, 255)); p.line((12, 3, 12, 12), fill=(244, 199, 120, 255))
    p.point((7, 5), fill=(255, 250, 222, 255)); p.point((9, 9), fill=(255, 249, 215, 255))
    save("spirit_lantern_paper", paper)


def mana_lamp():
    im=canvas(); d=ImageDraw.Draw(im)
    d.rectangle((2, 11, 13, 14), fill=(73, 65, 88, 255)); d.rectangle((3, 10, 12, 12), fill=(130, 121, 145, 255))
    d.line((3, 11, 12, 11), fill=(191, 184, 192, 255)); d.line((2, 14, 13, 14), fill=(48, 43, 65, 255))
    d.rectangle((6, 8, 9, 11), fill=(91, 77, 112, 255)); d.rectangle((7, 6, 8, 9), fill=(126, 71, 197, 255))
    d.rectangle((7, 3, 8, 5), fill=(186, 117, 255, 255)); d.point((7, 3), fill=(246, 231, 255, 255))
    d.line((6, 6, 6, 9), fill=(116, 76, 175, 255)); d.line((9, 4, 9, 8), fill=(91, 55, 151, 255))
    save("mana_lamp", im)
    frame=canvas(); f=ImageDraw.Draw(frame)
    f.rectangle((3, 5, 4, 9), fill=(139, 129, 151, 255)); f.rectangle((11, 5, 12, 9), fill=(93, 86, 112, 255))
    f.line((4, 5, 7, 3), fill=(177, 167, 182, 255)); f.line((8, 3, 11, 5), fill=(116, 106, 137, 255))
    f.line((4, 9, 7, 11), fill=(132, 120, 150, 255)); f.line((8, 11, 11, 9), fill=(89, 78, 111, 255))
    save("mana_lamp_frame", frame)
    base=canvas((0,0,0,0)); b=ImageDraw.Draw(base)
    b.rectangle((1, 2, 14, 13), fill=(82, 76, 95, 255)); b.rectangle((2, 3, 13, 12), fill=(123, 115, 135, 255))
    b.line((2, 3, 13, 3), fill=(190, 181, 193, 255)); b.line((2, 12, 13, 12), fill=(72, 66, 89, 255))
    b.line((4, 5, 11, 5), fill=(149, 140, 157, 255)); b.point((3, 4), fill=(207, 198, 207, 255))
    save("mana_lamp_base", base)
    gem=canvas((0,0,0,0)); g=ImageDraw.Draw(gem)
    g.polygon([(7,1),(10,5),(10,11),(8,14),(5,11),(5,5)], fill=(112,67,188,255))
    g.polygon([(7,1),(8,7),(5,5)], fill=(235,194,255,255)); g.polygon([(8,2),(10,5),(9,10),(8,12)], fill=(166,108,240,255))
    g.line((6,5,7,2), fill=(255,242,255,255)); g.line((6,6,6,10), fill=(153,226,255,255))
    g.point((8,7), fill=(249,229,255,255)); save("mana_lamp_crystal", gem)


def basket():
    im=canvas(); d=ImageDraw.Draw(im)
    # Dense, broad reed bands with alternating light and shadow.
    for y in range(4, 14):
        d.line((3, y, 12, y), fill=((189, 148, 84, 255) if y%2 else (123, 91, 56, 255)))
        for x in range(3+(y%2), 13, 3): d.point((x, y), fill=(222, 188, 119, 255))
    d.rectangle((2, 3, 13, 4), fill=(94, 73, 51, 255)); d.line((3, 3, 12, 3), fill=(220, 185, 126, 255))
    d.line((3, 13, 12, 13), fill=(74, 59, 46, 255)); d.rectangle((3, 5, 3, 12), fill=(228, 188, 116, 255))
    d.rectangle((12, 5, 12, 12), fill=(89, 66, 45, 255)); d.line((4, 14, 11, 14), fill=(107, 81, 52, 255))
    save("reed_basket", im)
    rim=canvas(); r=ImageDraw.Draw(rim)
    r.rectangle((2, 3, 13, 4), fill=(102, 75, 45, 255)); r.line((3, 3, 12, 3), fill=(231, 193, 124, 255))
    r.rectangle((3, 4, 12, 5), fill=(167, 127, 73, 255))
    save("reed_basket_rim", rim)
    inside=canvas(); t=ImageDraw.Draw(inside)
    t.rectangle((2, 2, 13, 13), fill=(77, 61, 46, 255)); t.rectangle((4, 4, 11, 11), fill=(118, 91, 59, 255))
    t.line((4, 4, 11, 4), fill=(186, 146, 87, 255)); t.line((4, 5, 4, 11), fill=(148, 113, 69, 255))
    save("reed_basket_inside", inside)


def lotus_pad():
    im=canvas(); d=ImageDraw.Draw(im)
    d.polygon([(8,2),(12,3),(14,6),(14,10),(11,13),(7,14),(3,12),(1,8),(3,4),(6,2)], fill=(79,143,91,255))
    d.polygon([(8,3),(11,4),(13,7),(12,10),(9,12),(6,12),(3,10),(3,6),(6,4)], fill=(112,183,108,255))
    d.polygon([(8,2),(7,7),(6,12),(8,11),(9,7)], fill=(49,116,73,255))
    d.line((8,3,8,9), fill=(171,215,128,255)); d.line((8,8,4,6), fill=(154,208,119,255)); d.line((8,8,12,6), fill=(154,208,119,255))
    d.polygon([(7,7),(8,7),(9,9),(8,10)], fill=(0,0,0,0))
    save("lotus_pad", im)
    flower=canvas(); p=ImageDraw.Draw(flower)
    # Layered petals, distinct from the pad below.
    p.polygon([(7,10),(3,7),(3,4),(5,3),(8,7)], fill=(218,105,153,255))
    p.polygon([(8,9),(6,4),(7,1),(9,1),(10,5)], fill=(249,162,192,255))
    p.polygon([(9,9),(10,4),(13,3),(14,5),(12,8)], fill=(202,76,139,255))
    p.polygon([(6,9),(4,7),(2,8),(4,10)], fill=(236,133,170,255)); p.polygon([(9,9),(12,7),(14,8),(12,10)], fill=(238,130,171,255))
    p.rectangle((6,8,10,11), fill=(244,202,105,255)); p.rectangle((7,8,9,9), fill=(255,239,164,255))
    save("flowering_lotus", im)


def brine_reeds():
    im=canvas(); d=ImageDraw.Draw(im)
    for x,top,col in [(3,7,(99,143,93,255)),(7,2,(143,177,112,255)),(12,5,(81,128,91,255))]:
        d.line((x,15,x,top+2), fill=col); d.line((x+1,15,x+1,top+2), fill=(58,102,75,255))
        d.ellipse((x-1,top-1,x+2,top+3), fill=(133,91,55,255)); d.point((x,top), fill=(200,150,83,255))
        d.point((x-1,top+2), fill=(82,121,79,255))
    d.line((7,11,4,8), fill=(111,160,97,255)); d.line((7,13,10,10), fill=(111,160,97,255))
    d.line((2,15,14,15), fill=(71,107,75,255))
    save("brine_reeds", im)


def thorns():
    im=canvas(); d=ImageDraw.Draw(im)
    # Crooked crimson stems and unmistakable outward-facing thorns.
    for pts in [[(2,15),(5,11),(4,8),(8,4),(7,1)],[(7,15),(8,11),(12,8),(11,5),(14,2)],[(3,12),(2,9),(5,6)],[(9,12),(12,11),(14,13)]]:
        d.line(pts, fill=(76,35,45,255), width=2); d.line([(x,y-1) for x,y in pts], fill=(135,51,62,255), width=1)
    for pts in [[(5,10),(2,8)],[(5,8),(7,10)],[(8,7),(11,9)],[(11,6),(9,4)],[(12,9),(15,7)],[(4,13),(1,12)]]:
        d.line(pts, fill=(187,67,73,255)); d.point(pts[-1], fill=(230,126,102,255))
    d.point((6,11), fill=(218,102,91,255)); d.point((10,10), fill=(201,77,80,255))
    save("thornwood_thorns", im)


def firefly_bush():
    im=canvas(); d=ImageDraw.Draw(im)
    d.rectangle((6,10,9,15), fill=(78,66,48,255)); d.line((7,10,4,14), fill=(96,78,50,255)); d.line((8,10,12,14), fill=(74,66,48,255))
    d.ellipse((2,3,13,12), fill=(48,101,72,255)); d.ellipse((4,2,11,10), fill=(71,139,87,255))
    d.ellipse((5,3,9,8), fill=(102,174,100,255)); d.point((4,6), fill=(131,189,112,255)); d.point((11,8), fill=(42,91,65,255))
    # Bright glints are sparse and clustered, not random noise.
    for x,y in [(6,4),(9,6),(5,8),(10,9)]:
        d.point((x,y), fill=(250,229,143,255)); d.point((x,y+1), fill=(174,209,105,255))
    save("firefly_bush", im)


def mana_crystal():
    im=canvas(); d=ImageDraw.Draw(im)
    d.polygon([(3,15),(3,6),(6,1),(9,6),(9,15)], fill=(89,73,179,255))
    d.polygon([(3,6),(6,1),(7,7),(6,14)], fill=(195,170,255,255))
    d.polygon([(7,7),(9,6),(9,15),(6,15)], fill=(116,92,224,255))
    d.line((4,6,6,2), fill=(245,236,255,255)); d.line((4,7,4,13), fill=(154,221,255,255))
    d.polygon([(10,15),(10,9),(12,5),(14,9),(14,15)], fill=(83,69,173,255))
    d.polygon([(10,9),(12,5),(13,10),(12,14)], fill=(173,151,246,255)); d.line((11,9,12,6), fill=(238,232,255,255))
    save("mana_crystal", im)


def face(texture, uv=(0, 0, 16, 16), cull=None, rotation=None):
    value={"uv":list(uv),"texture":f"#{texture}"}
    if cull: value["cullface"]=cull
    if rotation is not None: value["rotation"]=rotation
    return value


def cuboid(frm, to, texture, uv=(0, 0, 16, 16), faces=None, rotation=None):
    faces=faces or {f:face(texture, uv, f) for f in ("north","south","east","west","up","down")}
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
        cuboid([5,3,5],[11,13,11],"paper"),
        cuboid([4,2,4],[12,4,12],"frame"), cuboid([4,12,4],[12,14,12],"frame"),
        cuboid([4,4,4],[5,12,5],"frame"), cuboid([11,4,4],[12,12,5],"frame"),
        cuboid([4,4,11],[5,12,12],"frame"), cuboid([11,4,11],[12,12,12],"frame"),
        cuboid([7,0,7],[9,2,9],"frame"), cuboid([7,14,7],[9,16,9],"frame")]
    for n, cord_y in (("spirit_lantern",0),("spirit_lantern_hanging",-2)):
        els=list(lantern_elements)
        if n.endswith("hanging"):
            els[7]=cuboid([7,0,7],[9,4,9],"frame")
        write(models/f"{n}.json",{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":lamp_tex,"elements":els})
    write(items/"spirit_lantern.json",{"parent":"projectzero:block/spirit_lantern","display":{"gui":{"rotation":[25,225,0],"scale":[0.85,0.85,0.85]},"ground":{"translation":[0,2,0],"scale":[0.8,0.8,0.8]},"fixed":{"scale":[0.75,0.75,0.75]}}})
    # Mana lamp: stone plinth, narrow crystal and an open cage so it reads as an object.
    lfaces={"all":"projectzero:block/mana_lamp_base","particle":"projectzero:block/mana_lamp_base"}
    els=[cuboid([2,0,2],[14,3,14],"all"), cuboid([5,3,5],[11,5,11],"all"),
         cuboid([6,5,6],[10,12,10],"crystal"), cuboid([4,5,4],[5,12,5],"frame"),
         cuboid([11,5,4],[12,12,5],"frame"), cuboid([4,5,11],[5,12,12],"frame"),
         cuboid([11,5,11],[12,12,12],"frame"), cuboid([4,11,4],[12,12,5],"frame"),
         cuboid([4,11,11],[12,12,12],"frame")]
    write(models/"mana_lamp.json",{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{**lfaces,"crystal":"projectzero:block/mana_lamp_crystal","frame":"projectzero:block/mana_lamp_frame"},"elements":els})
    write(items/"mana_lamp.json",{"parent":"projectzero:block/mana_lamp","display":{"gui":{"rotation":[25,225,0],"scale":[0.9,0.9,0.9]},"ground":{"translation":[0,2,0],"scale":[0.8,0.8,0.8]}}})
    # Open-top basket ring with a visible woven inner floor.
    write(models/"reed_basket.json",{"parent":"minecraft:block/block","textures":{"side":"projectzero:block/reed_basket","rim":"projectzero:block/reed_basket_rim","inside":"projectzero:block/reed_basket_inside","particle":"projectzero:block/reed_basket"},"elements":[
        cuboid([3,0,3],[13,2,13],"side"),
        cuboid([3,2,3],[13,13,5],"side"),cuboid([3,2,11],[13,13,13],"side"),
        cuboid([3,2,5],[5,13,11],"side"),cuboid([11,2,5],[13,13,11],"side"),
        cuboid([2,12,2],[14,14,14],"rim"), cuboid([5,2,5],[11,3,11],"inside")
    ]})
    write(items/"reed_basket.json",{"parent":"projectzero:block/reed_basket","display":{"gui":{"rotation":[25,225,0],"scale":[0.9,0.9,0.9]},"ground":{"translation":[0,2,0],"scale":[0.85,0.85,0.85]}}})
    # Thin notched pads; bloom petals are crossed, independently raised planes.
    pad_faces={"up":face("pad"),"down":face("pad"),"north":face("pad"),"south":face("pad"),"east":face("pad"),"west":face("pad")}
    pad={"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"pad":"projectzero:block/lotus_pad","flower":"projectzero:block/flowering_lotus","particle":"projectzero:block/lotus_pad"},"elements":[
        cuboid([1,0,1],[15,1,15],"pad",faces=pad_faces)]}
    write(models/"lotus_pad.json",pad)
    flower=dict(pad); flower["elements"]=[*pad["elements"],
        cuboid([5,1,7],[8,6,9],"flower",uv=(2,1,6,7),rotation={"origin":[8,1,8],"axis":"y","angle":22.5}),
        cuboid([8,1,7],[11,6,9],"flower",uv=(7,1,11,7),rotation={"origin":[8,1,8],"axis":"y","angle":-22.5}),
        cuboid([6,1,5],[10,6,8],"flower",uv=(3,1,7,7),rotation={"origin":[8,1,8],"axis":"x","angle":22.5}),
        cuboid([7,5,7],[9,7,9],"flower",uv=(7,8,9,10))]
    write(models/"flowering_lotus.json",flower)
    for n in ("lotus_pad","flowering_lotus"):
        write(items/f"{n}.json",{"parent":f"projectzero:block/{n}","display":{"gui":{"rotation":[30,225,0],"scale":[0.9,0.9,0.9]},"ground":{"translation":[0,2,0],"scale":[0.85,0.85,0.85]}}})
    # Three reed clumps as crossed narrow panels; the two double-plant halves share one silhouette.
    reeds={"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"reed":"projectzero:block/brine_reeds","particle":"projectzero:block/brine_reeds"},"elements":[
        cuboid([1,0,7.5],[15,16,8.5],"reed",rotation={"origin":[8,8,8],"axis":"y","angle":45}),
        cuboid([1,0,7.5],[15,16,8.5],"reed",rotation={"origin":[8,8,8],"axis":"y","angle":-45}),
        cuboid([7.5,0,1],[8.5,16,15],"reed",rotation={"origin":[8,8,8],"axis":"y","angle":22.5})]}
    write(models/"brine_reeds.json",reeds)
    write(items/"brine_reeds.json",{"parent":"projectzero:block/brine_reeds","display":{"gui":{"rotation":[0,0,0],"scale":[0.7,0.7,0.7]},"ground":{"translation":[0,2,0],"scale":[0.65,0.65,0.65]}}})
    # Crooked thorn branches are solid narrow rods, not a flat X cutout.
    thorn={"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"thorn":"projectzero:block/thornwood_thorns","particle":"projectzero:block/thornwood_thorns"},"elements":[
        cuboid([7,0,7],[9,15,9],"thorn",rotation={"origin":[8,8,8],"axis":"z","angle":-22.5}),
        cuboid([3,5,7],[8,7,9],"thorn",rotation={"origin":[7,6,8],"axis":"z","angle":-45}),
        cuboid([8,8,7],[13,10,9],"thorn",rotation={"origin":[9,9,8],"axis":"z","angle":45}),
        cuboid([5,10,7],[8,12,9],"thorn",rotation={"origin":[6,11,8],"axis":"z","angle":-22.5}),
        cuboid([7,4,3],[9,6,8],"thorn",rotation={"origin":[8,5,7],"axis":"x","angle":22.5}),
        cuboid([7,11,8],[9,13,13],"thorn",rotation={"origin":[8,12,9],"axis":"x","angle":-22.5})]}
    write(models/"thornwood_thorns.json",thorn)
    write(items/"thornwood_thorns.json",{"parent":"projectzero:block/thornwood_thorns","display":{"gui":{"rotation":[0,0,0],"scale":[0.75,0.75,0.75]},"ground":{"translation":[0,2,0],"scale":[0.7,0.7,0.7]}}})
    write(models/"firefly_bush.json",{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"leaf":"projectzero:block/firefly_bush","particle":"projectzero:block/firefly_bush"},"elements":[
        cuboid([1,1,7.5],[15,15,8.5],"leaf",rotation={"origin":[8,8,8],"axis":"y","angle":45}),
        cuboid([1,1,7.5],[15,15,8.5],"leaf",rotation={"origin":[8,8,8],"axis":"y","angle":-45}),
        cuboid([7.5,1,1],[8.5,15,15],"leaf",rotation={"origin":[8,8,8],"axis":"y","angle":22.5})]})
    write(items/"firefly_bush.json",{"parent":"minecraft:item/generated","textures":{"layer0":"projectzero:block/firefly_bush"}})
    # Five different-height shard spires. Per-facing variants continue to use the blockstate's rotations.
    crystal_tex={"crystal":"projectzero:block/mana_crystal","particle":"projectzero:block/mana_crystal"}
    crystals=[]
    for cx,cz,w,h in ((7,7,3,14),(3,7,2,9),(12,5,2,10),(5,12,2,7),(11,11,2,6)):
        x0=cx-w/2; x1=cx+w/2; z0=cz-w/2; z1=cz+w/2
        # A narrow base, tapered shoulder and lit point make each cuboid read as a faceted shard.
        crystals += [cuboid([x0,0,z0],[x1,h-4,z1],"crystal",uv=(5,1,5+w,15)),
                     cuboid([cx-w/2+0.5,h-4,cz-w/2+0.5],[cx+w/2-0.5,h-1,cz+w/2-0.5],"crystal",uv=(5,1,5+w,15)),
                     cuboid([cx-0.5,h-1,cz-0.5],[cx+0.5,h,cz+0.5],"crystal",uv=(6,0,8,2))]
    # Thin veins at the foot tie the spires into one outcrop.
    crystals.append(cuboid([3,0,3],[13,1,13],"crystal",uv=(0,14,10,15)))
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


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for draw in (lantern,mana_lamp,basket,lotus_pad,brine_reeds,thorns,firefly_bush,mana_crystal): draw()
    write_models()
    if "--preview" in __import__("sys").argv: preview()
