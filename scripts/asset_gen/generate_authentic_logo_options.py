"""Generate 2 additional authentic 64x64 pixel-art CurseForge logo options
(Option 2: Greenhouse & Silo Panorama; Option 3: Industrial Gear & Genetics Emblem)
upscaled with NEAREST to 512x512 + 64x64 readability previews.
"""
from __future__ import annotations

from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
LOGO_DIR = ROOT / "docs" / "artwork" / "curseforge" / "logo"

OUTLINE = (12, 15, 20, 255)
STEEL_DARK = (46, 55, 66, 255)
STEEL_MID = (86, 98, 112, 255)
STEEL_LIGHT = (146, 160, 176, 255)
STEEL_SPEC = (196, 208, 220, 255)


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


def build_option2_greenhouse_silo() -> Image.Image:
    """Option 2: Industrial Greenhouse + Cylindrical Silo + Overhead Sprinkler."""
    img = Image.new("RGBA", (64, 64), (24, 34, 52, 255))
    px = img.load()

    # Twilight gradient sky in crisp pixel bands
    sky_bands = [
        (0, 16, (22, 32, 54, 255)),
        (17, 26, (34, 48, 76, 255)),
        (27, 34, (64, 70, 94, 255)),
        (35, 42, (124, 92, 82, 255)),
        (43, 50, (176, 122, 74, 255)),
    ]
    for y0, y1, col in sky_bands:
        px_rect(px, 4, y0, 59, y1, col)

    # Greenhouse glass grid behind scene
    for y in range(5, 46):
        for x in range(5, 59):
            if x in (16, 32, 48) or y in (16, 30):
                px[x, y] = (72, 92, 114, 255)

    # Right background: 3D Cylindrical Agricultural Silo (x=37..55, y=10..48)
    COPPER = (176, 98, 48, 255)
    COPPER_HI = (218, 134, 72, 255)
    SILO_L = (164, 174, 186, 255)
    SILO_M = (118, 128, 140, 255)
    SILO_D = (74, 82, 94, 255)
    # Conical roof
    px_rect(px, 44, 10, 48, 11, STEEL_DARK)
    px_rect(px, 41, 12, 51, 13, STEEL_DARK)
    px_rect(px, 38, 14, 54, 16, STEEL_MID)
    px_rect(px, 37, 17, 55, 17, COPPER)
    # Corrugated body
    for y in range(18, 46):
        for x in range(37, 56):
            if x in (37, 55):
                px[x, y] = OUTLINE
            elif x <= 42:
                px[x, y] = SILO_L if x % 2 == 0 else SILO_M
            elif x <= 49:
                px[x, y] = SILO_M if x % 2 == 0 else SILO_D
            else:
                px[x, y] = SILO_D
    # Copper bands & ladder
    for by in (25, 34, 43):
        px_rect(px, 38, by, 54, by, COPPER)
        px_rect(px, 39, by, 44, by, COPPER_HI)
    for ly in range(18, 45, 2):
        px[41, ly] = STEEL_SPEC
        px[42, ly] = STEEL_SPEC
    # Silo legs
    px_rect(px, 38, 46, 40, 50, STEEL_DARK)
    px_rect(px, 52, 46, 54, 50, STEEL_DARK)

    # Overhead Irrigation Rail & 2 Hanging Sprinklers (y=9..17)
    px_rect(px, 5, 9, 42, 11, STEEL_MID)
    px_rect(px, 5, 9, 42, 9, STEEL_LIGHT)
    for sx in (13, 27):
        px_box_outline(px, sx - 2, 8, sx + 2, 12, OUTLINE, STEEL_DARK)
        px_rect(px, sx - 1, 9, sx + 1, 10, (48, 224, 255, 255))
        px_rect(px, sx, 13, sx, 14, STEEL_LIGHT)
        px_box_outline(px, sx - 1, 15, sx + 1, 17, OUTLINE, STEEL_MID)
        px[sx, 18] = (196, 112, 58, 255)
        # Spray droplets
        for dx, dy in ((-2, 19), (2, 19), (-3, 22), (0, 21), (3, 22), (-1, 25), (2, 25)):
            px[sx + dx, dy] = (132, 224, 255, 255)

    # Left foreground: Glowing Hydroponic Cloche (x=7..21, y=28..50)
    px_box_outline(px, 8, 29, 20, 41, (182, 226, 246, 255), (26, 46, 60, 255))
    px_rect(px, 10, 27, 18, 29, (182, 226, 246, 255))
    px_rect(px, 11, 28, 17, 29, (28, 46, 60, 255))
    px_rect(px, 13, 30, 15, 32, (255, 196, 54, 255))
    px_rect(px, 10, 38, 18, 40, (74, 46, 26, 255))
    px_rect(px, 11, 34, 12, 38, (40, 196, 72, 255))
    px_rect(px, 14, 33, 15, 38, (64, 224, 92, 255))
    px_rect(px, 17, 35, 17, 38, (40, 196, 72, 255))
    px_box_outline(px, 7, 41, 21, 50, OUTLINE, STEEL_MID)
    px_rect(px, 11, 43, 17, 47, (24, 236, 112, 255))

    # Center-right foreground: Raised Planter Bed + IC2 Crops (x=22..56, y=43..54)
    px_rect(px, 5, 50, 58, 59, (34, 40, 48, 255))
    px_box_outline(px, 22, 44, 56, 54, OUTLINE, (78, 50, 28, 255))
    px_rect(px, 23, 45, 55, 46, (98, 66, 38, 255))
    for cx in range(25, 54, 5):
        px_rect(px, cx, 38, cx, 44, (112, 76, 40, 255))
        px_rect(px, cx + 1, 36, cx + 2, 44, (40, 196, 72, 255))
        px[cx + 1, 35] = (255, 212, 64, 255)
        px[cx + 3, 39] = (102, 236, 98, 255)

    # Outer industrial steel frame (with bevel & green corner accents)
    px_box_outline(px, 0, 0, 63, 63, OUTLINE)
    px_box_outline(px, 1, 1, 62, 62, STEEL_LIGHT)
    px_box_outline(px, 2, 2, 61, 61, STEEL_MID)
    px_box_outline(px, 3, 3, 60, 60, STEEL_DARK)
    px_box_outline(px, 4, 4, 59, 59, OUTLINE)
    for cx, cy in ((2, 2), (59, 2), (2, 59), (59, 59)):
        px_rect(px, cx - 1, cy - 1, cx + 2, cy + 2, STEEL_MID)
        px[cx, cy] = (48, 224, 132, 255)

    return img


def build_option3_gear_emblem() -> Image.Image:
    """Option 3: Pixel-Art Industrial Gear + IC2 Crop Sticks + EU/Weed-Ex Flasks."""
    img = Image.new("RGBA", (64, 64), (18, 22, 28, 255))
    px = img.load()

    # Subtle circuit grid
    for y in range(64):
        for x in range(64):
            if x % 8 == 0 or y % 8 == 0:
                px[x, y] = (24, 30, 38, 255)

    # Pixel-art Gear Ring centered at (31.5, 31.5)
    for y in range(64):
        for x in range(64):
            dx = x - 31.5
            dy = y - 31.5
            r2 = dx * dx + dy * dy
            in_ring = (19.0 ** 2) <= r2 <= (26.5 ** 2)
            # 8 crisp cardinal + diagonal gear teeth
            tooth = (26.5 ** 2) < r2 <= (30.5 ** 2) and (
                abs(dx) < 3.6 or abs(dy) < 3.6 or abs(abs(dx) - abs(dy)) < 4.5
            )
            if in_ring or tooth:
                if r2 > (29.2 ** 2) or r2 < (20.2 ** 2):
                    px[x, y] = OUTLINE
                elif dy < -8 or dx < -8:
                    px[x, y] = STEEL_LIGHT
                elif dy > 10 or dx > 10:
                    px[x, y] = STEEL_DARK
                else:
                    px[x, y] = STEEL_MID

    # Inner dark octagon/circle core
    for y in range(64):
        for x in range(64):
            dx = x - 31.5
            dy = y - 31.5
            if dx * dx + dy * dy < (19.2 ** 2):
                px[x, y] = (16, 22, 28, 255)

    # Left Flask: Blue Water + Cyan EU spark (x=14..21, y=25..41)
    px_box_outline(px, 15, 27, 21, 41, OUTLINE, (24, 34, 44, 255))
    px_rect(px, 17, 24, 19, 27, STEEL_LIGHT)
    px_rect(px, 16, 32, 20, 40, (36, 148, 242, 255))
    px_rect(px, 16, 32, 20, 32, (156, 224, 255, 255))
    # Tiny yellow EU bolt beside water flask
    for bx, by in ((18, 29), (17, 30), (18, 30), (19, 30), (18, 31)):
        px[bx, by] = (255, 214, 48, 255)

    # Right Flask: Purple Weed-Ex (x=42..49, y=25..41)
    px_box_outline(px, 42, 27, 48, 41, OUTLINE, (32, 22, 42, 255))
    px_rect(px, 44, 24, 46, 27, STEEL_LIGHT)
    px_rect(px, 43, 31, 47, 40, (172, 52, 236, 255))
    px_rect(px, 43, 31, 47, 31, (238, 176, 255, 255))

    # Center Hero: IC2 Crop Sticks + Lush Mutated Plant (x=22..41, y=15..46)
    # Wet soil block base
    px_box_outline(px, 23, 39, 40, 45, OUTLINE, (74, 46, 26, 255))
    px_rect(px, 24, 40, 39, 41, (104, 68, 38, 255))
    # Wooden Crop Sticks
    STICK_L = (146, 102, 54, 255)
    STICK_D = (96, 62, 30, 255)
    px_rect(px, 25, 23, 26, 39, STICK_D)
    px_rect(px, 25, 23, 25, 38, STICK_L)
    px_rect(px, 37, 23, 38, 39, STICK_D)
    px_rect(px, 37, 23, 37, 38, STICK_L)
    px_rect(px, 24, 26, 39, 27, STICK_D)
    px_rect(px, 24, 26, 39, 26, STICK_L)
    px_rect(px, 24, 33, 39, 34, STICK_D)
    px_rect(px, 24, 33, 39, 33, STICK_L)

    # Vibrant IC2 Plant (emerald + glowing cyan/gold fruit)
    LEAF_D = (20, 134, 48, 255)
    LEAF_M = (44, 202, 76, 255)
    LEAF_L = (112, 244, 104, 255)
    px_rect(px, 30, 19, 33, 39, LEAF_D)
    px_rect(px, 31, 18, 32, 38, LEAF_M)
    # Leaves
    px_rect(px, 27, 28, 30, 30, LEAF_M)
    px_rect(px, 26, 27, 28, 28, LEAF_L)
    px_rect(px, 33, 25, 36, 27, LEAF_M)
    px_rect(px, 35, 24, 37, 25, LEAF_L)
    px_rect(px, 27, 21, 30, 23, LEAF_L)
    # Glowing crystal-gold apex flower
    px_rect(px, 29, 14, 34, 18, (255, 196, 38, 255))
    px_rect(px, 30, 15, 33, 17, (255, 244, 152, 255))
    px[31, 13] = (92, 242, 255, 255)
    px[32, 13] = (92, 242, 255, 255)

    # Bottom status badge on lower gear rim (x=23..40, y=47..53)
    px_box_outline(px, 23, 47, 40, 53, OUTLINE, (24, 30, 38, 255))
    px_rect(px, 25, 49, 28, 51, (32, 245, 128, 255))
    px_rect(px, 30, 49, 33, 51, (48, 224, 255, 255))
    px_rect(px, 35, 49, 38, 51, (192, 72, 255, 255))

    return img


def main() -> None:
    LOGO_DIR.mkdir(parents=True, exist_ok=True)
    for idx, builder in ((2, build_option2_greenhouse_silo), (3, build_option3_gear_emblem)):
        base = builder()
        base.save(LOGO_DIR / f"preview_alpha12_opt{idx}_64x64.png", "PNG")
        base.resize((512, 512), Image.Resampling.NEAREST).save(
            LOGO_DIR / f"curseforge_avatar_alpha12_opt{idx}_512.png", "PNG"
        )
        base.resize((1024, 1024), Image.Resampling.NEAREST).save(
            LOGO_DIR / f"curseforge_avatar_alpha12_opt{idx}_1024.png", "PNG"
        )
    print("Generated Option 2 and Option 3 pixel-art CurseForge logos.")


if __name__ == "__main__":
    main()
