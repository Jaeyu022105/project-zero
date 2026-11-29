"""Generate original carved-stone and rune textures for the shaped waypoint block."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path("src/main/resources/assets/projectzero/textures/block")
OUT.mkdir(parents=True, exist_ok=True)


def main():
    stone = Image.new("RGBA", (16, 16), (78, 91, 105, 255))
    d = ImageDraw.Draw(stone)
    # Broad, calm planes keep the stone readable; highlights stay top-left.
    d.polygon([(2,0),(13,0),(10,3),(5,4),(1,3)], fill=(133,148,157,255))
    d.rectangle((2,4,13,11), fill=(101,117,130,255))
    d.polygon([(2,4),(5,4),(5,11),(2,12)], fill=(124,139,149,255))
    d.polygon([(11,4),(13,3),(14,12),(11,11)], fill=(64,77,91,255))
    d.line((3,5,5,4), fill=(173,182,184,255)); d.line((3,5,3,10), fill=(140,154,158,255))
    # Weathered chips and shallow carved seam, clustered rather than noisy.
    d.line((6,5,9,5), fill=(77,91,105,255)); d.line((9,5,8,7), fill=(77,91,105,255))
    d.point((5,8), fill=(157,166,168,255)); d.point((4,9), fill=(122,138,147,255))
    d.polygon([(2,12),(14,12),(13,14),(4,15),(1,14)], fill=(83,96,108,255))
    d.line((4,13,12,13), fill=(150,160,164,255)); d.point((12,11), fill=(53,67,80,255))
    stone.save(OUT / "waypoint_stone.png", format="PNG", optimize=True)

    rune = Image.new("RGBA", (16, 16), (0,0,0,0))
    r = ImageDraw.Draw(rune)
    shadow=(34,111,145,255); cyan=(73,217,246,255); hot=(219,251,255,255)
    # Original wayfinding mark: a broken crown over a branching path.
    r.line([(4,5),(7,2),(10,2),(13,5)], fill=shadow, width=3)
    r.line([(5,5),(8,3),(11,5)], fill=cyan, width=1)
    r.line([(8,4),(8,12)], fill=cyan, width=2)
    r.line([(8,8),(5,11)], fill=cyan, width=1); r.line([(8,8),(11,11)], fill=cyan, width=1)
    r.rectangle((7,12,9,14), fill=cyan)
    r.point((8,3), fill=hot); r.point((5,11), fill=hot); r.point((11,11), fill=hot); r.point((8,14), fill=hot)
    rune.save(OUT / "waypoint_stone_rune.png", format="PNG", optimize=True)

    import json
    models=Path("src/main/resources/assets/projectzero/models/block")
    model={"parent":"minecraft:block/block","render_type":"minecraft:cutout",
      "textures":{"particle":"projectzero:block/waypoint_stone","stone":"projectzero:block/waypoint_stone","rune":"projectzero:block/waypoint_stone_rune"},
      "elements":[
        {"from":[2,0,0],"to":[14,3,16],"faces":{"down":{"texture":"#stone","cullface":"down"},"up":{"texture":"#stone"},"north":{"texture":"#stone"},"south":{"texture":"#stone"},"west":{"texture":"#stone"},"east":{"texture":"#stone"}}},
        {"from":[3,3,2],"to":[13,11,14],"faces":{"down":{"texture":"#stone"},"up":{"texture":"#stone"},"north":{"texture":"#stone"},"south":{"texture":"#stone"},"west":{"texture":"#stone"},"east":{"texture":"#stone"}}},
        {"from":[4,11,3],"to":[12,14,13],"faces":{"down":{"texture":"#stone"},"up":{"texture":"#stone"},"north":{"texture":"#stone"},"south":{"texture":"#stone"},"west":{"texture":"#stone"},"east":{"texture":"#stone"}}},
        # Keep the rune entirely in front of the north face (z=2) so the two
        # surfaces never share depth and flicker when viewed from above/at angles.
        {"from":[4,4,1.98],"to":[12,11,1.99],"faces":{"north":{"uv":[0,0,16,16],"texture":"#rune"}}}
      ]}
    (models/"waypoint_stone.json").write_text(json.dumps(model,indent=2)+"\n",encoding="utf-8")


if __name__ == "__main__":
    main()
