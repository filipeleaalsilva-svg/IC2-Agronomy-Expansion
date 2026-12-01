"""Generate the combined authentic 64x64 pixel-art CurseForge logo for
IC2: Agronomy Expansion (nearest-neighbor upscaled to 512x512 and 1024x1024):
- Outer pixel-art industrial gear + left Water/EU flask + right Weed-Ex flask (from Option 3)
- Center glowing glass-cloche Hydroponic Chamber with Crop Sticks & OLED pedestal (from Option 1)
"""
from __future__ import annotations

from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
LOGO_DIR = ROOT / "docs" / "artwork" / "curseforge" / "logo"
CF_DIR = ROOT / "docs" / "curseforge"

OUTLINE = (12, 15, 20, 255)
STEEL_DARK = (46, 55, 66, 255)
STEEL_MID = (86, 98, 112, 255)
STEEL_LIGHT = (146, 160, 176, 255)


def px_rect(px, x0: int, y0: int, x1: int, y1: int, color: tuple[int, int, int, int]) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < 64 and 0 <= y < 64:
                px[x, y] = color


def px_box_outline(px, x0: int, y0: int, x1: int, y1: int,
                   border: tuple[int, int, int, int],
                   fill: tuple[int, int, int, int] | None = None) -> None:
    if fill is not None:
        px_rect(px, x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill)
    for x in range(x0, x1 + 1):
        px[x, y0] = border
        px[x, y1] = border
    for y in range(y0, y1 + 1):
        px[x0, y] = border
        px[x1, y] = border


def build_combined_logo_64() -> Image.Image:
    img = Image.new("RGBA", (64, 64), (18, 22, 28, 255))
    px = img.load()

    # 1. Subtle circuit grid background
    for y in range(64):
        for x in range(64):
            if x % 8 == 0 or y % 8 == 0:
                px[x, y] = (24, 30, 38, 255)

    # 2. Outer Pixel-Art Industrial Gear Ring (from Option 3)
    for y in range(64):
        for x in range(64):
            dx = x - 31.5
            dy = y - 31.5
            r2 = dx * dx + dy * dy
            in_ring = (20.5 ** 2) <= r2 <= (27.0 ** 2)
            tooth = (27.0 ** 2) < r2 <= (30.8 ** 2) and (
                abs(dx) < 3.6 or abs(dy) < 3.6 or abs(abs(dx) - abs(dy)) < 4.5
            )
            if in_ring or tooth:
                if r2 > (29.6 ** 2) or r2 < (21.6 ** 2):
                    px[x, y] = OUTLINE
                elif dy < -8 or dx < -8:
                    px[x, y] = STEEL_LIGHT
                elif dy > 10 or dx > 10:
                    px[x, y] = STEEL_DARK
                else:
                    px[x, y] = STEEL_MID

    # Inner dark core
    for y in range(64):
        for x in range(64):
            dx = x - 31.5
            dy = y - 31.5
            if dx * dx + dy * dy < (20.6 ** 2):
                px[x, y] = (15, 20, 26, 255)

    # 3. Left Flask: Water + EU spark (x=13..18, y=26..40) + pipe stub to machine
    px_box_outline(px, 13, 27, 18, 40, OUTLINE, (24, 34, 44, 255))
    px_rect(px, 15, 24, 16, 27, STEEL_LIGHT)
    px_rect(px, 14, 32, 17, 39, (36, 148, 242, 255))
    px_rect(px, 14, 32, 17, 32, (156, 224, 255, 255))
    for bx, by in ((15, 29), (14, 30), (15, 30), (16, 30), (15, 31)):
        px[bx, by] = (255, 214, 48, 255)
    px_rect(px, 19, 36, 20, 38, STEEL_MID)
    px_rect(px, 19, 36, 20, 36, STEEL_LIGHT)

    # 4. Right Flask: Weed-Ex purple (x=45..50, y=26..40) + pipe stub to machine
    px_box_outline(px, 45, 27, 50, 40, OUTLINE, (32, 22, 42, 255))
    px_rect(px, 47, 24, 48, 27, STEEL_LIGHT)
    px_rect(px, 46, 31, 49, 39, (172, 52, 236, 255))
    px_rect(px, 46, 31, 49, 31, (238, 176, 255, 255))
    px_rect(px, 43, 36, 44, 38, STEEL_MID)
    px_rect(px, 43, 36, 44, 36, STEEL_LIGHT)

    # 5. Center Hero Machine: Hydroponic Chamber Cloche + Pedestal (x=20..43, y=14..48)
    GLASS_EDGE = (182, 226, 246, 255)
    GLASS_SHINE = (232, 248, 255, 255)
    GLASS_BG = (26, 42, 56, 255)

    # Stepped glass cloche dome (y=14..34)
    px_rect(px, 25, 14, 38, 16, GLASS_BG)
    px_rect(px, 22, 17, 41, 19, GLASS_BG)
    px_rect(px, 21, 20, 42, 34, GLASS_BG)
    # Glass outline
    for x in range(25, 39):
        px[x, 14] = GLASS_EDGE
    px_rect(px, 23, 15, 24, 15, GLASS_EDGE)
    px_rect(px, 39, 15, 40, 15, GLASS_EDGE)
    px_rect(px, 22, 16, 22, 18, GLASS_EDGE)
    px_rect(px, 41, 16, 41, 18, GLASS_EDGE)
    for y in range(19, 35):
        px[21, y] = GLASS_EDGE
        px[42, y] = GLASS_EDGE
    # Glass glint pixels
    for sx, sy in ((23, 18), (23, 19), (23, 21), (39, 30), (40, 29)):
        px[sx, sy] = GLASS_SHINE

    # Internal hanging amber grow-lantern (x=29..34, y=16..21)
    px_rect(px, 31, 15, 32, 16, STEEL_DARK)
    px_box_outline(px, 29, 17, 34, 21, OUTLINE, (255, 168, 36, 255))
    px_rect(px, 31, 18, 32, 20, (255, 242, 178, 255))

    # Internal wet farmland bed (x=22..41, y=31..34)
    px_rect(px, 22, 31, 41, 34, (54, 34, 20, 255))
    px_rect(px, 22, 31, 41, 32, (78, 50, 28, 255))
    for x in range(22, 42):
        if x % 3 != 0:
            px[x, 31] = (98, 66, 36, 255)

    # IC2 Crop Sticks inside cloche
    STICK_LIGHT = (138, 96, 52, 255)
    STICK_DARK = (92, 60, 30, 255)
    for sx in (24, 39):
        px_rect(px, sx, 24, sx, 31, STICK_DARK)
    px_rect(px, 24, 26, 39, 26, STICK_DARK)
    px_rect(px, 24, 29, 39, 29, STICK_LIGHT)

    # Lush IC2 Crop stems + golden buds
    LEAF_DARK = (22, 134, 48, 255)
    LEAF_MID = (44, 196, 72, 255)
    LEAF_LIGHT = (102, 236, 98, 255)
    BUD_GOLD = (255, 210, 54, 255)
    BUD_HIGH = (255, 244, 148, 255)

    for stem_x, top_y in ((26, 24), (31, 22), (36, 24)):
        px_rect(px, stem_x, top_y + 2, stem_x + 1, 31, LEAF_DARK)
        px[stem_x, top_y + 2] = LEAF_MID
        px[stem_x - 1, top_y + 4] = LEAF_MID
        px[stem_x + 2, top_y + 3] = LEAF_LIGHT
        px_rect(px, stem_x, top_y, stem_x + 1, top_y + 2, BUD_GOLD)
        px[stem_x, top_y] = BUD_HIGH

    # Lower Industrial Machine Pedestal + OLED (x=20..43, y=35..48)
    px_box_outline(px, 20, 35, 43, 48, OUTLINE, STEEL_MID)
    px_rect(px, 21, 36, 42, 37, STEEL_LIGHT)
    px_rect(px, 21, 46, 42, 47, STEEL_DARK)

    # OLED display (left)
    px_box_outline(px, 22, 39, 34, 45, OUTLINE, (14, 26, 24, 255))
    px_rect(px, 27, 40, 28, 44, (32, 235, 112, 255))
    px[26, 41] = (98, 255, 156, 255)
    px[29, 42] = (98, 255, 156, 255)
    px[27, 40] = (255, 224, 92, 255)

    # Status LEDs (right: Green EU, Cyan Water, Purple Weed-Ex)
    px_box_outline(px, 36, 39, 41, 45, OUTLINE, (24, 30, 38, 255))
    px_rect(px, 37, 40, 40, 40, (32, 245, 128, 255))
    px_rect(px, 37, 42, 40, 42, (48, 224, 255, 255))
    px_rect(px, 37, 44, 40, 44, (192, 72, 255, 255))

    return img


def main() -> None:
    LOGO_DIR.mkdir(parents=True, exist_ok=True)
    CF_DIR.mkdir(parents=True, exist_ok=True)

    base = build_combined_logo_64()
    base.save(LOGO_DIR / "preview_alpha12_64x64.png", "PNG")
    base.resize((512, 512), Image.Resampling.NEAREST).save(
        LOGO_DIR / "curseforge_avatar_alpha12_512.png", "PNG"
    )
    base.resize((512, 512), Image.Resampling.NEAREST).save(
        CF_DIR / "curseforge-logo-512.png", "PNG"
    )
    base.resize((1024, 1024), Image.Resampling.NEAREST).save(
        LOGO_DIR / "curseforge_avatar_alpha12_1024.png", "PNG"
    )
    print("Generated combined authentic pixel-art CurseForge logos (64, 512, 1024).")


if __name__ == "__main__":
    main()
