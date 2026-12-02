from pathlib import Path

from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/projectzero/textures/item/regional_map.png"


def make() -> Image.Image:
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = ImageDraw.Draw(image)

    # Rolled paper silhouette with a folded corner and small cyan System seal.
    p.polygon([(2, 1), (11, 1), (14, 4), (14, 14), (3, 15), (1, 13), (1, 3)], fill=(104, 62, 38, 255))
    p.polygon([(3, 2), (11, 2), (13, 4), (13, 13), (4, 14), (2, 12), (2, 4)], fill=(184, 137, 79, 255))
    p.polygon([(4, 3), (10, 3), (12, 5), (12, 12), (4, 13), (3, 11), (3, 4)], fill=(220, 181, 117, 255))
    p.line([(3, 3), (10, 3), (11, 4)], fill=(246, 220, 160, 255))
    p.line([(3, 4), (3, 10)], fill=(234, 198, 132, 255))
    p.polygon([(11, 2), (14, 4), (12, 5), (11, 4)], fill=(142, 103, 64, 255))
    p.point((12, 3), fill=(250, 222, 157, 255))

    # Broad cyan edge and cartographer's mark identify it as a System chart.
    p.line([(4, 1), (10, 1)], fill=(35, 139, 164, 255))
    p.line([(14, 6), (14, 12)], fill=(35, 139, 164, 255))
    p.rectangle((7, 7, 9, 9), fill=(34, 162, 192, 255))
    p.point((8, 6), fill=(119, 235, 250, 255))
    p.point((8, 10), fill=(119, 235, 250, 255))
    p.point((6, 8), fill=(119, 235, 250, 255))
    p.point((10, 8), fill=(119, 235, 250, 255))
    p.line([(5, 10), (6, 9)], fill=(126, 96, 60, 255))
    p.line([(10, 11), (11, 10)], fill=(126, 96, 60, 255))
    return image


if __name__ == "__main__":
    OUT.parent.mkdir(parents=True, exist_ok=True)
    make().save(OUT)
    print(OUT)
