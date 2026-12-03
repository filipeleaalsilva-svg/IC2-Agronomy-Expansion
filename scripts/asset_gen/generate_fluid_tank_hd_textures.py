#!/usr/bin/env python3
"""
Deterministic generator for crisp 32x32 fluid_tank textures (and matching 16x16 block textures)
matching the exact 32px-per-panel industrial metal scale, palette, brushed grain, and specular
rivets of the Agricultural Silo (generate_agricultural_silo.py).
"""
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
BLOCKS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
MODELS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"


def save_rgba_png(path: Path, img: Image.Image) -> None:
    import io
    path.parent.mkdir(parents=True, exist_ok=True)
    buf = io.BytesIO()
    img.convert("RGBA").save(buf, "PNG")
    raw = buf.getvalue()
    path.write_bytes(raw)
    w, h, bd, ct = struct.unpack(">IIBB", raw[16:26])
    assert (bd, ct) == (8, 6), f"Invalid PNG header for {path}: bitDepth={bd}, colorType={ct}"


def build_32_shell() -> Image.Image:
    """32x32 Galvanized Bolted Steel Tank Sheet — matches Silo 32px panel scale."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            rib = y % 4
            base = 152 if rib == 0 else 174 if rib == 1 else 164 if rib == 2 else 142
            grain = ((x * 13 + y * 7) % 5) - 2
            val = max(110, min(205, base + grain))
            r, g, b = val - 4, val, val + 6

            # Outer panel lap seams
            if x in (0, 31) or y in (0, 31):
                r, g, b = 76, 82, 90
            elif x == 1 or y == 1:
                r, g, b = 198, 206, 214
            elif x == 30 or y == 30:
                r, g, b = 116, 124, 132
            px[x, y] = (r, g, b, 255)

    # Crisp specular-lit rivets along panel edges
    for rx in (3, 27):
        for ry in (4, 11, 19, 26):
            px[rx, ry] = (224, 232, 240, 255)
            px[rx + 1, ry + 1] = (64, 70, 78, 255)
    for rx in (10, 20):
        for ry in (3, 27):
            px[rx, ry] = (224, 232, 240, 255)
            px[rx + 1, ry + 1] = (64, 70, 78, 255)
    return im


def build_32_steel() -> Image.Image:
    """32x32 Tileable Structural Dark Gunmetal Steel."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            lx = x % 8
            grain = ((x * 11 + y * 5) % 5) - 2
            if lx == 0:
                c = (28, 32, 38, 255)
            elif lx == 1:
                c = (78, 86, 96, 255)
            elif y % 16 == 0:
                c = (26, 30, 36, 255)
            elif y % 16 == 1:
                c = (74, 82, 92, 255)
            else:
                v = 50 + grain
                c = (v - 2, v + 2, v + 7, 255)
            px[x, y] = c

    for sx in (0, 8, 16, 24):
        for sy in (3, 13, 19, 29):
            px[(sx + 3) % 32, sy] = (112, 120, 130, 255)
    return im


def build_32_band() -> Image.Image:
    """32x32 Tileable Heavy Bolted Steel Hoop Band."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        ly = y % 8
        for x in range(32):
            grain = ((x * 7 + y * 9) % 5) - 2
            if ly in (0, 7):
                c = (24, 28, 34, 255)
            elif ly == 1:
                c = (94, 104, 114, 255)
            elif 3 <= ly <= 5:
                v = (70 if ly == 3 else 62) + grain
                c = (v - 2, v + 2, v + 8, 255)
            else:
                v = 48 + grain
                c = (v - 2, v + 2, v + 7, 255)
            if x % 16 == 0:
                c = (28, 32, 38, 255)
            elif x % 16 == 1:
                c = (86, 94, 104, 255)
            px[x, y] = c

    for by in range(0, 32, 8):
        for bx in (3, 9, 19, 25):
            px[bx, by + 2] = (132, 142, 152, 255)
            px[bx, by + 6] = (132, 142, 152, 255)
    return im


def build_32_copper() -> Image.Image:
    """32x32 Tileable Brushed Industrial Copper."""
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

    for rx in (2, 10, 18, 26):
        for ry in (3, 13, 19, 29):
            px[rx, ry] = (236, 174, 124, 255)
    return im


def build_32_deck() -> Image.Image:
    """32x32 Industrial Catwalk Steel Grating."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            gx, gy = x % 4, y % 4
            if x % 16 == 0 or y % 16 == 0:
                px[x, y] = (92, 100, 110, 255)
            elif gx == 0 or gy == 0:
                px[x, y] = (72, 78, 86, 255)
            elif gx == 1 and gy == 1:
                px[x, y] = (22, 25, 29, 255)
            else:
                px[x, y] = (40, 45, 50, 255)
    return im


def build_32_controller() -> Image.Image:
    """32x32 Crisp IC2 Fluid Tank Controller Faceplate."""
    im = Image.new("RGBA", (32, 32), (154, 162, 170, 255))
    px = im.load()
    for y in range(32):
        for x in range(32):
            g = ((x * 9 + y * 5) % 5) - 2
            px[x, y] = (150 + g, 158 + g, 166 + g, 255)

    d = ImageDraw.Draw(im)
    # Outer metallic bevel + corner rivets
    d.rectangle([0, 0, 31, 31], outline=(40, 46, 52, 255))
    d.rectangle([1, 1, 30, 30], outline=(198, 206, 214, 255))
    for rx, ry in ((2, 2), (29, 2), (2, 29), (29, 29)):
        px[rx, ry] = (224, 232, 240, 255)

    # Dark recessed instrument bay
    d.rectangle([3, 3, 28, 28], fill=(38, 44, 50, 255), outline=(22, 26, 30, 255))
    d.line([3, 28, 28, 28], fill=(78, 86, 96, 255))
    d.line([28, 3, 28, 28], fill=(78, 86, 96, 255))

    # Left: Digital fluid level telemetry screen
    d.rectangle([5, 5, 18, 23], fill=(14, 24, 28, 255), outline=(64, 72, 80, 255))
    for by, col in (
        (20, (42, 138, 196, 255)),
        (17, (48, 156, 212, 255)),
        (14, (56, 176, 224, 255)),
        (11, (72, 196, 236, 255)),
        (8,  (28, 56, 68, 255)),
    ):
        d.rectangle([7, by, 14, by + 1], fill=col)
        px[16, by] = (116, 136, 148, 255)

    # Right top: Brushed copper pressure plaque + mini gauge
    d.rectangle([20, 5, 26, 14], fill=(176, 102, 56, 255), outline=(92, 48, 24, 255))
    d.rectangle([21, 6, 25, 10], fill=(22, 26, 30, 255))
    px[23, 8] = (236, 92, 76, 255)
    px[24, 7] = (236, 92, 76, 255)

    # Right middle: 3 status LEDs (green, amber, cyan)
    d.rectangle([20, 17, 21, 19], fill=(66, 204, 96, 255))
    d.rectangle([23, 17, 24, 19], fill=(224, 168, 56, 255))
    d.rectangle([26, 17, 26, 19], fill=(56, 182, 220, 255))

    # Bottom louver vents
    d.line([5, 25, 26, 25], fill=(22, 26, 30, 255))
    d.line([5, 27, 26, 27], fill=(22, 26, 30, 255))
    return im


def build_16x16_block_textures() -> None:
    """Matching 16x16 textures for unformed/item blocks."""
    ir = Image.new("RGBA", (16, 16))
    px = ir.load()
    for y in range(16):
        for x in range(16):
            rib = y % 4
            v = 150 if rib == 0 else 180 if rib == 1 else 166 if rib == 2 else 138
            if x in (0, 15) or y in (0, 15):
                v = 92
            elif x == 1 or y == 1:
                v = 198
            px[x, y] = (v - 4, v, v + 6, 255)
    for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[rx, ry] = (220, 228, 236, 255)
    save_rgba_png(BLOCKS_DIR / "fluid_tank_iron.png", ir)

    bd = Image.new("RGBA", (16, 16), (48, 54, 62, 255))
    d = ImageDraw.Draw(bd)
    d.rectangle([0, 0, 15, 15], outline=(24, 28, 34, 255))
    d.line([1, 1, 14, 1], fill=(88, 96, 106, 255))
    d.rectangle([1, 5, 14, 10], fill=(64, 72, 82, 255))
    for bx in (3, 7, 12):
        bd.putpixel((bx, 3), (126, 136, 146, 255))
        bd.putpixel((bx, 12), (126, 136, 146, 255))
    save_rgba_png(BLOCKS_DIR / "fluid_tank_band.png", bd)

    cas = Image.new("RGBA", (16, 16), (158, 166, 174, 255))
    d = ImageDraw.Draw(cas)
    d.rectangle([0, 0, 15, 15], outline=(40, 46, 52, 255))
    d.rectangle([1, 1, 14, 14], outline=(198, 206, 214, 255))
    for y in (4, 8, 12):
        d.line([2, y, 13, y], fill=(122, 130, 138, 255))
    for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
        cas.putpixel((rx, ry), (196, 114, 62, 255))
    save_rgba_png(BLOCKS_DIR / "fluid_tank_casing.png", cas)

    ctrl = Image.new("RGBA", (16, 16), (154, 162, 170, 255))
    d = ImageDraw.Draw(ctrl)
    d.rectangle([0, 0, 15, 15], outline=(38, 44, 50, 255))
    d.rectangle([2, 2, 13, 13], fill=(32, 38, 44, 255), outline=(20, 24, 28, 255))
    d.rectangle([4, 4, 9, 10], fill=(14, 24, 28, 255))
    d.line([5, 8, 8, 8], fill=(48, 164, 218, 255))
    d.line([5, 6, 8, 6], fill=(72, 196, 236, 255))
    d.rectangle([10, 4, 11, 7], fill=(186, 104, 54, 255))
    ctrl.putpixel((10, 9), (66, 204, 96, 255))
    ctrl.putpixel((11, 9), (224, 168, 56, 255))
    d.line([4, 12, 11, 12], fill=(186, 104, 54, 255))
    save_rgba_png(BLOCKS_DIR / "fluid_tank_controller.png", ctrl)


def write_mtl() -> None:
    (MODELS_DIR / "fluid_tank.mtl").write_text(
        "# IC2: Agronomy Expansion - Industrial Fluid Tank 32x32 Material Library\n"
        "newmtl steel\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/fluid_tank_hd_steel\n\n"
        "newmtl iron_plate\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/fluid_tank_hd_shell\n\n"
        "newmtl iron_band\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/fluid_tank_hd_band\n\n"
        "newmtl copper\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/fluid_tank_hd_copper\n\n"
        "newmtl wood\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/fluid_tank_hd_deck\n\n"
        "newmtl controller\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/fluid_tank_hd_controller\n",
        encoding="utf-8",
    )


def main() -> None:
    targets = {
        "fluid_tank_hd_shell.png": build_32_shell(),
        "fluid_tank_hd_steel.png": build_32_steel(),
        "fluid_tank_hd_band.png": build_32_band(),
        "fluid_tank_hd_copper.png": build_32_copper(),
        "fluid_tank_hd_deck.png": build_32_deck(),
        "fluid_tank_hd_controller.png": build_32_controller(),
    }
    for name, img in targets.items():
        save_rgba_png(BLOCKS_DIR / name, img)
        print(f"OK: {name} ({img.width}x{img.height} bitDepth=8 colorType=6)")

    build_16x16_block_textures()
    write_mtl()
    print("OK: fluid_tank 16x16 block PNGs and fluid_tank.mtl updated.")


if __name__ == "__main__":
    main()
