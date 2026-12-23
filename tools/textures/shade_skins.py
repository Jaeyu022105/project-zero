#!/usr/bin/env python3
"""Shade skins of the den bosses (DESIGN-DOCUMENT 9g): the living skin drained to near black with a violet edge light, and
its eyes and seams burning blue-violet. Made from textures/entity/wave/<boss>.png; run again after changing one of those.

    python3 tools/textures/shade_skins.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/wave"
MOBS = ROOT / "src/main/java/com/projectzero/den/mob"


def main():
    bosses = sorted(p.stem[:-6].lower() for p in MOBS.glob("*Entity.java") if "extends DenBossEntity" in p.read_text(encoding="utf-8"))
    for b in bosses:
        im = np.asarray(Image.open(TEX / f"{b}.png").convert("RGBA")).astype(np.float32)
        a = im[..., 3:]
        l = (im[..., :3] * (0.3, 0.59, 0.11)).sum(-1) / 255
        solid = a[..., 0] > 0
        lo, hi = np.percentile(l[solid], (4, 97))
        l = np.clip((l - lo) / max(hi - lo, 0.05), 0, 1)[..., None]
        out = np.array((9, 8, 18)) + l ** 1.3 * np.array((62, 52, 118)) + np.clip(l - 0.86, 0, 1) * np.array((330, 260, 560))
        Image.fromarray(np.concatenate([out.clip(0, 255), a], -1).astype(np.uint8), "RGBA").save(TEX / f"{b}_shade.png")
        g = np.asarray(Image.open(TEX / f"{b}_glow.png").convert("RGBA")).astype(np.float32)
        gl = (g[..., :3].max(-1) / 255 * (g[..., 3] > 0))[..., None]
        glow = gl * np.array((120, 96, 255)) + np.clip(gl - 0.7, 0, 1) * np.array((260, 320, 0))
        # the folds of the body smoulder too, faintly
        edge = np.abs(np.diff(l[..., 0], axis=1, prepend=l[:, :1, 0])) > 0.45
        glow = np.maximum(glow, (edge & solid)[..., None] * np.array((34, 24, 84)))
        on = glow.max(-1) > 6
        Image.fromarray(np.dstack([glow.clip(0, 255), on * 255]).astype(np.uint8), "RGBA").save(TEX / f"{b}_shade_glow.png")
    print(len(bosses), "shade skins")


if __name__ == "__main__":
    main()
