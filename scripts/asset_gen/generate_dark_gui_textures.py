#!/usr/bin/env python3
"""Generate #1C1C1D dark GUI textures from light GUI textures in Crop Manager."""

from pathlib import Path
import struct
import sys
from PIL import Image

GUI_FILES = [
    "agricultural_reservoir.png",
    "agricultural_silo.png",
    "crop_database_chest.png",
    "crop_database_drawer.png",
    "equipment_analyzer.png",
    "equipment_composter.png",
    "equipment_extractor.png",
    "equipment_grinder.png",
    "equipment_hydroponic.png",
    "equipment_mixer.png",
    "equipment_monitor.png",
    "equipment_monitor_compact.png",
    "equipment_transposer.png",
    "equipment_weeder_compact.png",
    "equipment_weeder_expanded.png",
    "fluid_tank.png",
    "fuel_tank.png",
    "guide_book.png",
    "manager_advanced.png",
    "manager_advanced_compact.png",
    "manager_basic.png",
]


def to_dark_1c1c1d(src: Image.Image, is_guide_book: bool) -> Image.Image:
    rgba = src.convert("RGBA")
    w, h = rgba.size
    src_pixels = rgba.load()
    out = Image.new("RGBA", (w, h))
    out_pixels = out.load()

    for y in range(h):
        for x in range(w):
            r, g, b, a = src_pixels[x, y]
            if a == 0:
                out_pixels[x, y] = (0, 0, 0, 0)
                continue

            max_c = max(r, g, b)
            min_c = min(r, g, b)
            spread = max_c - min_c

            if spread <= 10 or (is_guide_book and spread <= 48 and r >= g >= b and max_c >= 140):
                lum = (r + g + b) // 3
                if lum >= 230:
                    mr, mg, mb = 0x4E, 0x4E, 0x52  # highlight bevel
                elif lum >= 186:
                    mr, mg, mb = 0x1C, 0x1C, 0x1D  # main GUI body (#1C1C1D)
                elif lum >= 165:
                    mr, mg, mb = 0x18, 0x18, 0x19  # subpanel / mid-dark panel
                elif lum >= 132:
                    mr, mg, mb = 0x12, 0x12, 0x13  # slot / seam recess (#8B8B8B)
                elif lum >= 100:
                    mr, mg, mb = 0x26, 0x26, 0x28  # inner slot glyph / upgrade arrow (#777777)
                elif lum >= 70:
                    mr, mg, mb = 0x36, 0x36, 0x3A  # slot icon outline (#555555)
                elif lum >= 30:
                    mr, mg, mb = 0x08, 0x08, 0x09  # deep shadow / rivet (#373737)
                else:
                    mr, mg, mb = 0x05, 0x05, 0x06  # outer border (#000000)
                out_pixels[x, y] = (mr, mg, mb, a)
            else:
                out_pixels[x, y] = (r, g, b, a)

    return out


def read_png_ihdr(path: Path) -> tuple[int, int, int, int]:
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n" or data[12:16] != b"IHDR":
        raise ValueError(f"Invalid PNG header: {path}")
    width, height, bit_depth, color_type = struct.unpack(">IIBB", data[16:26])
    return width, height, bit_depth, color_type


def main() -> int:
    repo_root = Path(__file__).resolve().parents[2]
    gui_dir = repo_root / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "gui"
    dark_dir = gui_dir / "dark"
    dark_dir.mkdir(parents=True, exist_ok=True)

    for name in GUI_FILES:
        src_path = gui_dir / name
        if not src_path.is_file():
            print(f"ERROR: Missing source GUI texture: {src_path}", file=sys.stderr)
            return 1

        with Image.open(src_path) as src_img:
            dark_img = to_dark_1c1c1d(src_img, is_guide_book=(name == "guide_book.png"))
            out_path = dark_dir / name
            dark_img.save(out_path, format="PNG")

    all_ok = True
    for name in GUI_FILES:
        src_path = gui_dir / name
        out_path = dark_dir / name
        if not out_path.is_file():
            print(f"FAIL: {name} missing in dark/")
            all_ok = False
            continue

        with Image.open(src_path) as src_img:
            sw, sh = src_img.size

        dw, dh, bit_depth, color_type = read_png_ihdr(out_path)
        dim_match = (sw == dw and sh == dh)
        rgba_ok = (bit_depth == 8 and color_type == 6)
        status = "OK" if (dim_match and rgba_ok) else "FAIL"
        if status != "OK":
            all_ok = False
        print(f"{status}: {name} light=({sw}x{sh}) dark=({dw}x{dh}) bitDepth={bit_depth} colorType={color_type}")

    monitor_path = dark_dir / "equipment_monitor.png"
    with Image.open(monitor_path) as mon_img:
        px = mon_img.convert("RGBA").getpixel((10, 10))
        hex_rgb = f"#{px[0]:02X}{px[1]:02X}{px[2]:02X}"
        print(f"PIXEL_CHECK: equipment_monitor.png @(10,10) = {px} ({hex_rgb})")
        if hex_rgb != "#1C1C1D":
            print("FAIL: equipment_monitor.png @(10,10) is not #1C1C1D", file=sys.stderr)
            all_ok = False

    return 0 if all_ok else 1


if __name__ == "__main__":
    sys.exit(main())
