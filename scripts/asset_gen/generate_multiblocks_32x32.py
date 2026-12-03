#!/usr/bin/env python3
"""
Standardizes all non-Silo 3D multiblock textures to crisp 32x32 pixel-art resolution:
  1. Agricultural Reservoir -> 8 dedicated 32x32 PNGs + agricultural_reservoir.mtl
  2. Biogas Generator       -> 64x64 atlas (four exact 32x32 quadrants: base, tank, copper, steel)
  3. Fuel Tank              -> sharpens blurred regions in fuel_tank_atlas.png (preserving 32px/unit UV layout)
"""
import io
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
BLOCKS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
MODELS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"


def save_rgba_png(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    buf = io.BytesIO()
    img.convert("RGBA").save(buf, "PNG")
    raw = buf.getvalue()
    path.write_bytes(raw)
    w, h, bd, ct = struct.unpack(">IIBB", raw[16:26])
    assert (bd, ct) == (8, 6), f"Invalid PNG header for {path}: bitDepth={bd}, colorType={ct}"


# ---------------------------------------------------------------------------
# 1. AGRICULTURAL RESERVOIR (8 dedicated 32x32 textures)
# ---------------------------------------------------------------------------
def make_res_steel() -> Image.Image:
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            lx = x % 8
            g = ((x * 11 + y * 5) % 5) - 2
            if lx == 0:
                c = (28, 32, 38, 255)
            elif lx == 1:
                c = (78, 86, 96, 255)
            elif y % 16 == 0:
                c = (26, 30, 36, 255)
            elif y % 16 == 1:
                c = (74, 82, 92, 255)
            else:
                v = 50 + g
                c = (v - 2, v + 2, v + 7, 255)
            px[x, y] = c
    for sx in (3, 11, 19, 27):
        for sy in (3, 13, 19, 29):
            px[sx, sy] = (114, 122, 132, 255)
    return im


def make_res_iron_plate() -> Image.Image:
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            rib = y % 4
            base = 152 if rib == 0 else 174 if rib == 1 else 164 if rib == 2 else 142
            g = ((x * 13 + y * 7) % 5) - 2
            val = max(110, min(205, base + g))
            r, gr, b = val - 4, val, val + 6
            if x in (0, 31) or y in (0, 31):
                r, gr, b = 76, 82, 90
            elif x == 1 or y == 1:
                r, gr, b = 198, 206, 214
            px[x, y] = (r, gr, b, 255)
    for rx in (3, 27):
        for ry in (4, 11, 19, 26):
            px[rx, ry] = (224, 232, 240, 255)
            px[rx + 1, ry + 1] = (64, 70, 78, 255)
    return im


def make_res_wood() -> Image.Image:
    """32x32 Treated dark cedar/oak staves (#533423 palette) with crisp grain & iron nails."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            plank = x % 8
            g = ((x * 7 + y * 13) % 7) - 3
            if plank == 0:
                c = (44, 26, 16, 255)
            elif plank == 1:
                c = (104, 68, 46, 255)
            elif y % 16 == 0 and (x // 8) % 2 == 0:
                c = (48, 29, 18, 255)
            elif y % 16 == 8 and (x // 8) % 2 == 1:
                c = (48, 29, 18, 255)
            else:
                r = max(52, min(116, 86 + g))
                gr = max(32, min(78, 54 + int(g * 0.7)))
                b = max(20, min(54, 36 + int(g * 0.5)))
                c = (r, gr, b, 255)
            px[x, y] = c
    for sx in range(4, 32, 8):
        px[sx, 2] = (128, 134, 140, 255)
        px[sx, 18] = (128, 134, 140, 255)
    return im


def make_res_sheetmetal_copper() -> Image.Image:
    """32x32 Corrugated riveted bright industrial copper sheet (#E09258)."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        rib = y % 4
        base_r = 212 if rib == 0 else 236 if rib == 1 else 222 if rib == 2 else 192
        base_g = 132 if rib == 0 else 158 if rib == 1 else 144 if rib == 2 else 116
        base_b = 78  if rib == 0 else 102 if rib == 1 else 88  if rib == 2 else 66
        for x in range(32):
            g = ((x * 9 + y * 5) % 5) - 2
            if x % 16 == 0:
                c = (118, 64, 36, 255)
            elif x % 16 == 1:
                c = (246, 184, 132, 255)
            else:
                c = (
                    max(100, min(250, base_r + g)),
                    max(60, min(195, base_g + g)),
                    max(35, min(140, base_b + g)),
                    255,
                )
            px[x, y] = c
    for rx in (3, 13, 19, 29):
        for ry in (3, 11, 19, 27):
            px[rx, ry] = (250, 202, 156, 255)
    return im


def make_res_storage_copper() -> Image.Image:
    """32x32 Patinated/oxidized verdigris copper trim (#67BC97) matching original Reservoir accent."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            g = ((x * 7 + y * 11) % 7) - 3
            if x in (0, 31) or y in (0, 31):
                c = (52, 108, 86, 255)
            elif x == 1 or y == 1:
                c = (138, 218, 184, 255)
            elif x == 16 or y == 16:
                c = (66, 132, 106, 255)
            else:
                c = (98 + g, 184 + g, 148 + g, 255)
            px[x, y] = c
    for rx, ry in ((3, 3), (13, 3), (19, 3), (28, 3), (3, 28), (13, 28), (19, 28), (28, 28)):
        px[rx, ry] = (164, 234, 204, 255)
    return im


def make_res_copper() -> Image.Image:
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            lx = x % 8
            spec = 26 if lx == 2 else 12 if lx in (1, 3) else -14 if lx in (0, 7) else 0
            g = ((x * 5 + y * 11) % 5) - 2
            r = max(90, min(238, 178 + spec + g))
            gr = max(45, min(170, 102 + int(spec * 0.7) + g))
            b = max(25, min(115, 58 + int(spec * 0.45) + g))
            if y % 16 == 0:
                r, gr, b = 96, 48, 26
            elif y % 16 == 1:
                r, gr, b = 226, 156, 104
            px[x, y] = (r, gr, b, 255)
    return im


def make_res_brass() -> Image.Image:
    """32x32 Brushed Industrial Brass (#AE8439) with rivets and bevel."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            lx = x % 8
            spec = 22 if lx in (2, 3) else -14 if lx in (0, 7) else 0
            g = ((x * 9 + y * 7) % 5) - 2
            if x in (0, 31) or y in (0, 31):
                c = (98, 72, 28, 255)
            elif x == 1 or y == 1:
                c = (224, 184, 96, 255)
            else:
                c = (
                    max(100, min(238, 178 + spec + g)),
                    max(75, min(195, 136 + int(spec * 0.8) + g)),
                    max(30, min(120, 58 + int(spec * 0.5) + g)),
                    255,
                )
            px[x, y] = c
    for rx, ry in ((3, 3), (28, 3), (3, 28), (28, 28)):
        px[rx, ry] = (238, 204, 122, 255)
    return im


def make_res_controller() -> Image.Image:
    """32x32 Dual-Fluid Reservoir Controller (Water + Weed-Ex telemetry + brass gauge)."""
    im = Image.new("RGBA", (32, 32), (146, 154, 160, 255))
    px = im.load()
    for y in range(32):
        for x in range(32):
            g = ((x * 9 + y * 5) % 5) - 2
            px[x, y] = (144 + g, 152 + g, 158 + g, 255)

    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 31, 31], outline=(38, 44, 48, 255))
    d.rectangle([1, 1, 30, 30], outline=(194, 202, 208, 255))
    for rx, ry in ((2, 2), (29, 2), (2, 29), (29, 29)):
        px[rx, ry] = (224, 232, 238, 255)

    d.rectangle([3, 3, 28, 28], fill=(36, 42, 46, 255), outline=(20, 24, 28, 255))
    # Dual tank screen (Water column blue + Weed-Ex column green)
    d.rectangle([5, 5, 19, 23], fill=(14, 24, 24, 255), outline=(62, 72, 76, 255))
    # Tank A (Water)
    d.rectangle([7, 9, 11, 21], fill=(24, 52, 68, 255))
    d.rectangle([7, 13, 11, 21], fill=(52, 168, 224, 255))
    d.line([7, 13, 11, 13], fill=(116, 214, 248, 255))
    # Tank B (Weed-Ex)
    d.rectangle([13, 9, 17, 21], fill=(26, 54, 36, 255))
    d.rectangle([13, 15, 17, 21], fill=(72, 188, 96, 255))
    d.line([13, 15, 17, 15], fill=(134, 232, 148, 255))

    # Brass valve plaque + LEDs on right
    d.rectangle([21, 5, 26, 14], fill=(182, 140, 62, 255), outline=(96, 70, 26, 255))
    d.rectangle([22, 7, 25, 10], fill=(22, 26, 30, 255))
    px[23, 8] = (236, 96, 76, 255)
    d.rectangle([21, 17, 22, 19], fill=(66, 204, 96, 255))
    d.rectangle([25, 17, 26, 19], fill=(56, 182, 220, 255))
    d.line([5, 25, 26, 25], fill=(22, 26, 30, 255))
    d.line([5, 27, 26, 27], fill=(22, 26, 30, 255))
    return im


def build_reservoir_32x32() -> None:
    targets = {
        "reservoir_32_steel.png": make_res_steel(),
        "reservoir_32_iron_plate.png": make_res_iron_plate(),
        "reservoir_32_wood.png": make_res_wood(),
        "reservoir_32_sheetmetal_copper.png": make_res_sheetmetal_copper(),
        "reservoir_32_storage_copper.png": make_res_storage_copper(),
        "reservoir_32_copper.png": make_res_copper(),
        "reservoir_32_brass.png": make_res_brass(),
        "reservoir_32_controller.png": make_res_controller(),
    }
    for name, img in targets.items():
        save_rgba_png(BLOCKS_DIR / name, img)
        print(f"OK: {name} (32x32)")

    (MODELS_DIR / "agricultural_reservoir.mtl").write_text(
        "# IC2: Agronomy Expansion - Agricultural Reservoir 32x32 Material Library\n"
        "newmtl steel\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_steel\n\n"
        "newmtl iron_plate\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_iron_plate\n\n"
        "newmtl wood\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_wood\n\n"
        "newmtl sheetmetal_copper\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_sheetmetal_copper\n\n"
        "newmtl storage_copper\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_storage_copper\n\n"
        "newmtl glass\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/water_tower_glass\n\n"
        "newmtl copper\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_copper\n\n"
        "newmtl controller\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_controller\n\n"
        "newmtl brass\nKa 1.000 1.000 1.000\nKd 1.000 1.000 1.000\nd 1.0\n"
        "map_Kd cropmanager:blocks/reservoir_32_brass\n",
        encoding="utf-8",
    )


# ---------------------------------------------------------------------------
# 2. BIOGAS GENERATOR (64x64 atlas = four exact 32x32 quadrants)
# ---------------------------------------------------------------------------
def build_biogas_generator_32x32_quadrants() -> None:
    """
    biogas_generator.obj maps 4 quadrants:
      TL (0..31, 0..31):  base   (heavy IC2 bolted iron/steel base)
      TR (32..63, 0..31): tank   (olive-green riveted biogas digester drum)
      BL (0..31, 32..63): copper (brushed industrial copper coils/pipes)
      BR (32..63, 32..63): steel (louvred generator steel housing)
    """
    im = Image.new("RGBA", (64, 64))
    px = im.load()
    d = ImageDraw.Draw(im)

    # TL (0..31, 0..31): Heavy bolted machine base
    for y in range(32):
        for x in range(32):
            g = ((x * 9 + y * 7) % 5) - 2
            v = 112 + g
            px[x, y] = (v - 3, v, v + 4, 255)
    d.rectangle([0, 0, 31, 31], outline=(48, 54, 60, 255))
    d.rectangle([1, 1, 30, 30], outline=(148, 156, 164, 255))
    d.line([0, 16, 31, 16], fill=(64, 70, 78, 255))
    d.line([16, 0, 16, 31], fill=(64, 70, 78, 255))
    for rx in (3, 13, 19, 28):
        for ry in (3, 13, 19, 28):
            px[rx, ry] = (176, 184, 192, 255)

    # TR (32..63, 0..31): Olive-green riveted biogas tank sheet
    for y in range(32):
        for x in range(32, 64):
            lx = (x - 32) % 4
            rib = 6 if lx == 1 else -5 if lx == 0 else 0
            g = ((x * 7 + y * 5) % 5) - 2
            r = 96 + rib + g
            gr = 112 + rib + g
            b = 94 + rib + g
            if y in (0, 15, 16, 31):
                r, gr, b = 62, 74, 60
            elif y in (1, 17):
                r, gr, b = 128, 146, 124
            px[x, y] = (r, gr, b, 255)
    for rx in range(35, 64, 6):
        px[rx, 2] = (168, 186, 164, 255)
        px[rx, 18] = (168, 186, 164, 255)

    # BL (0..31, 32..63): Brushed industrial copper
    cu = make_res_copper()
    im.paste(cu, (0, 32))

    # BR (32..63, 32..63): Brushed steel generator housing with cooling louvers
    for y in range(32, 64):
        for x in range(32, 64):
            g = ((x * 11 + y * 5) % 5) - 2
            v = 148 + g
            px[x, y] = (v - 3, v + 1, v + 5, 255)
    d.rectangle([32, 32, 63, 63], outline=(52, 58, 66, 255))
    d.rectangle([33, 33, 62, 62], outline=(188, 196, 204, 255))
    for ly in range(40, 58, 3):
        d.line([37, ly, 58, ly], fill=(42, 48, 54, 255))
        d.line([37, ly + 1, 58, ly + 1], fill=(108, 116, 124, 255))
    for rx, ry in ((35, 35), (60, 35), (35, 60), (60, 60)):
        px[rx, ry] = (214, 222, 230, 255)

    save_rgba_png(BLOCKS_DIR / "biogas_generator_obj.png", im)
    print("OK: biogas_generator_obj.png (64x64 = 4x 32x32 quadrants)")


# ---------------------------------------------------------------------------
# 3. FUEL TANK ATLAS (256x256 with crisp 32px/unit sub-regions)
# ---------------------------------------------------------------------------
def sharpen_fuel_tank_atlas() -> None:
    atlas_path = BLOCKS_DIR / "fuel_tank_atlas.png"
    im = Image.open(atlas_path).convert("RGBA")
    px = im.load()
    d = ImageDraw.Draw(im)

    # Crisp ribbed/molded white-grey IBC polymer & galvanized shell in (0, 0..128, 48) and (0, 48..48, 128)
    for y in range(0, 12):
        for x in range(0, 128):
            g = ((x * 7 + y * 5) % 5) - 2
            v = (162 if y in (0, 11) else 186 if y == 1 else 176) + g
            px[x, y] = (v - 3, v, v + 5, 255)

    for y in range(12, 48):
        for x in range(0, 128):
            g = ((x * 11 + y * 7) % 5) - 2
            rib = 6 if (x % 8 == 1) else -6 if (x % 8 == 0) else 0
            v = 204 + rib + g
            if x % 32 == 0 or y in (12, 47):
                v = 156
            elif x % 32 == 1 or y == 13:
                v = 228
            px[x, y] = (v - 4, v, min(255, v + 6), 255)

    for y in range(48, 128):
        for x in range(0, 48):
            g = ((x * 9 + y * 7) % 5) - 2
            v = 198 + g
            if x in (0, 16, 32, 47) or y in (48, 64, 80, 96, 112, 127):
                v = 160
            elif x in (1, 17, 33) or y in (49, 65, 81, 97, 113):
                v = 224
            px[x, y] = (v - 4, v, min(255, v + 6), 255)

    # Crisp 32x32 dark steel at (128, 64..160, 96) & 32x32 copper at (160, 64..192, 96)
    im.paste(make_res_steel(), (128, 64))
    im.paste(make_res_copper(), (160, 64))

    # Crisp 32x32 red valve cap at (192, 64..224, 96)
    cap = Image.new("RGBA", (32, 32))
    cpx = cap.load()
    for y in range(32):
        for x in range(32):
            g = ((x * 7 + y * 5) % 5) - 2
            if x in (0, 31) or y in (0, 31):
                cpx[x, y] = (108, 24, 22, 255)
            elif x in (1, 2) or y in (1, 2):
                cpx[x, y] = (222, 74, 66, 255)
            else:
                cpx[x, y] = (178 + g, 46 + g, 40 + g, 255)
    im.paste(cap, (192, 64))

    save_rgba_png(atlas_path, im)
    print("OK: fuel_tank_atlas.png sharpened at 32px/unit scale")


def main() -> None:
    build_reservoir_32x32()
    build_biogas_generator_32x32_quadrants()
    sharpen_fuel_tank_atlas()


if __name__ == "__main__":
    main()
