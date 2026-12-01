#!/usr/bin/env python3
"""
Generate Stage 1 Industrial Mixer (2x3x3) textures, blockstates, and models.

Outputs:
- src/main/resources/assets/cropmanager/textures/blocks/industrial_mixer_atlas.png (128x128 RGBA, if source is accessible)
- src/main/resources/assets/cropmanager/textures/blocks/industrial_mixer_casing.png (16x16 RGBA)
- src/main/resources/assets/cropmanager/blockstates/industrial_mixer_casing.json
- src/main/resources/assets/cropmanager/models/block/industrial_mixer_casing.json
- src/main/resources/assets/cropmanager/models/block/industrial_mixer_casing_formed.json
- src/main/resources/assets/cropmanager/models/item/industrial_mixer_casing.json
"""

from __future__ import annotations

import argparse
import colorsys
import json
import struct
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS_ROOT = ROOT / "src/main/resources/assets/cropmanager"
DEFAULT_ATLAS_SRC = Path(
    "C:/Users/Leal/.gemini/antigravity/brain/9119c108-7297-4aa1-8b08-5dc8765fc6a1/scratch/mixer_zip/ic2_industrial_mixer_16x.png"
)


def verify_png_ihdr(path: Path, expected_w: int, expected_h: int) -> tuple[int, int, int, int]:
    """Verify PNG IHDR dimensions, bitDepth=8, and colorType=6 (RGBA)."""
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError(f"{path} is not a valid PNG file")
    length, chunk_type = struct.unpack(">I4s", data[8:16])
    if chunk_type != b"IHDR" or length != 13:
        raise ValueError(f"{path} has invalid IHDR chunk")
    w, h, bit_depth, color_type = struct.unpack(">IIBB", data[16:26])
    if (w, h) != (expected_w, expected_h):
        raise ValueError(f"{path} size {w}x{h} != expected {expected_w}x{expected_h}")
    if bit_depth != 8 or color_type != 6:
        raise ValueError(f"{path} has bitDepth={bit_depth}, colorType={color_type}; expected 8-bit RGBA (8, 6)")
    return w, h, bit_depth, color_type


def lerp_rgb(c0: tuple[int, int, int], c1: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (
        int(round(c0[0] + (c1[0] - c0[0]) * t)),
        int(round(c0[1] + (c1[1] - c0[1]) * t)),
        int(round(c0[2] + (c1[2] - c0[2]) * t)),
    )


def repalette_pixel(r: int, g: int, b: int, a: int) -> tuple[int, int, int, int]:
    """Shift slate grays to IC2 Experimental brushed steel and construction-orange to IC2 copper/chemical-green."""
    if a == 0:
        return (0, 0, 0, 0)

    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    deg = h * 360.0

    # Replace heavy construction-orange stripes (hue ~8..46 deg, saturated) with IC2 copper / chemical-green
    if s > 0.35 and 6.0 <= deg <= 48.0:
        if deg >= 28.0 or v > 0.72:
            # Chemical-green accent for bright warning stripes
            nr, ng, nb = lerp_rgb((0x34, 0x84, 0x3A), (0x76, 0xCC, 0x68), (v - 0.35) / 0.65)
        else:
            # IC2 copper accent for deeper orange-amber tones
            nr, ng, nb = lerp_rgb((0x8F, 0x4E, 0x28), (0xDC, 0x8E, 0x52), (v - 0.25) / 0.75)
        return (nr, ng, nb, a)

    # Shift slate grays / low-saturation neutrals to IC2 Experimental brushed steel
    if s <= 0.25:
        if v < 0.16:
            # Vents: #1D2125
            nr, ng, nb = lerp_rgb((0x15, 0x18, 0x1B), (0x24, 0x29, 0x2E), v / 0.16)
        elif v < 0.32:
            # Dark bevels: #373B40
            nr, ng, nb = lerp_rgb((0x2C, 0x30, 0x35), (0x46, 0x4B, 0x52), (v - 0.16) / 0.16)
        elif v < 0.62:
            # Mid steel / recessed frame: #6E747B .. #9EA5AC
            nr, ng, nb = lerp_rgb((0x62, 0x68, 0x6F), (0xA8, 0xAE, 0xB5), (v - 0.32) / 0.30)
        else:
            # Brushed steel panels: #B8BEC4 .. #D6DADE
            nr, ng, nb = lerp_rgb((0xB8, 0xBE, 0xC4), (0xD6, 0xDA, 0xDE), (v - 0.62) / 0.38)
        return (nr, ng, nb, a)

    return (r, g, b, a)


def generate_atlas(src_path: Path, dst_path: Path) -> bool:
    """Re-palette source atlas into 128x128 8-bit RGBA PNG. Returns True if generated."""
    try:
        im = Image.open(src_path).convert("RGBA")
    except (PermissionError, FileNotFoundError) as exc:
        print(f"[WARN] Skipping atlas re-palette ({exc}): {src_path}")
        return False

    if im.size != (128, 128):
        im = im.resize((128, 128), Image.NEAREST)

    out = Image.new("RGBA", (128, 128))
    src_px = im.load()
    dst_px = out.load()
    for y in range(128):
        for x in range(128):
            dst_px[x, y] = repalette_pixel(*src_px[x, y])

    dst_path.parent.mkdir(parents=True, exist_ok=True)
    out.save(dst_path, format="PNG")
    w, h, bd, ct = verify_png_ihdr(dst_path, 128, 128)
    print(f"[OK] {dst_path} ({w}x{h}, bitDepth={bd}, colorType={ct})")
    return True


def generate_casing_texture(dst_path: Path) -> None:
    """Generate 16x16 IC2 riveted steel casing matching #C6C6C6 / #8B8B8B / #373737."""
    im = Image.new("RGBA", (16, 16), (0xC6, 0xC6, 0xC6, 255))
    px = im.load()

    dark = (0x37, 0x37, 0x37, 255)
    mid = (0x8B, 0x8B, 0x8B, 255)
    light = (0xC6, 0xC6, 0xC6, 255)
    hi = (0xDC, 0xDC, 0xDC, 255)
    panel_a = (0xB8, 0xB8, 0xB8, 255)
    panel_b = (0xAE, 0xAE, 0xAE, 255)

    # Subtle brushed steel interior
    for y in range(1, 15):
        for x in range(1, 15):
            if (x + y * 3) % 5 == 0:
                px[x, y] = panel_b
            elif (x * 2 + y) % 4 == 0:
                px[x, y] = panel_a
            else:
                px[x, y] = light

    # Outer 1px IC2 bevel border
    for i in range(16):
        px[i, 0] = hi
        px[0, i] = hi
        px[i, 15] = dark
        px[15, i] = dark
    px[0, 15] = mid
    px[15, 0] = mid

    # Inner 1px recessed seam
    for i in range(1, 15):
        px[i, 1] = mid
        px[1, i] = mid
        px[i, 14] = mid
        px[14, i] = mid

    # Corner rivets (2x2 highlight + shadow)
    for rx, ry in ((2, 2), (12, 2), (2, 12), (12, 12)):
        px[rx, ry] = hi
        px[rx + 1, ry] = light
        px[rx, ry + 1] = mid
        px[rx + 1, ry + 1] = dark

    dst_path.parent.mkdir(parents=True, exist_ok=True)
    im.save(dst_path, format="PNG")
    w, h, bd, ct = verify_png_ihdr(dst_path, 16, 16)
    print(f"[OK] {dst_path} ({w}x{h}, bitDepth={bd}, colorType={ct})")


def write_json(path: Path, payload: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
    print(f"[OK] {path}")


def generate_jsons() -> None:
    write_json(
        ASSETS_ROOT / "blockstates/industrial_mixer_casing.json",
        {
            "variants": {
                "formed=false": {"model": "cropmanager:industrial_mixer_casing"},
                "formed=true": {"model": "cropmanager:industrial_mixer_casing_formed"},
            }
        },
    )
    write_json(
        ASSETS_ROOT / "models/block/industrial_mixer_casing.json",
        {
            "parent": "block/cube_all",
            "textures": {"all": "cropmanager:blocks/industrial_mixer_casing"},
        },
    )
    write_json(
        ASSETS_ROOT / "models/block/industrial_mixer_casing_formed.json",
        {
            "textures": {"particle": "cropmanager:blocks/industrial_mixer_casing"},
            "elements": [],
        },
    )
    write_json(
        ASSETS_ROOT / "models/item/industrial_mixer_casing.json",
        {"parent": "cropmanager:block/industrial_mixer_casing"},
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate Industrial Mixer Stage 1 assets")
    parser.add_argument("--atlas-src", type=Path, default=DEFAULT_ATLAS_SRC)
    args = parser.parse_args()

    generate_atlas(args.atlas_src, ASSETS_ROOT / "textures/blocks/industrial_mixer_atlas.png")
    generate_casing_texture(ASSETS_ROOT / "textures/blocks/industrial_mixer_casing.png")
    generate_jsons()


if __name__ == "__main__":
    main()
