#!/usr/bin/env python3
"""
Generate 16x16 8-bit RGBA minimalist brushed industrial steel textures
for Crop Manager fluid pipes.
"""

import os
import struct
import zlib

OUT_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),
    "src",
    "main",
    "resources",
    "assets",
    "cropmanager",
    "textures",
    "blocks",
)


def hex_rgba(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


# Industrial brushed steel palette (no pale bluish tint)
C_BORDER_OUTER = hex_rgba("#14171A")
C_BORDER_INNER = hex_rgba("#1D2124")
C_SHADE = hex_rgba("#494E54")
C_BASE = hex_rgba("#686E74")
C_HIGHLIGHT = hex_rgba("#8A9198")

# Minimalist variant accents
C_CYAN = hex_rgba("#3AA6B9")
C_LIGHT_STEEL = hex_rgba("#D0D6DC")
C_GREEN = hex_rgba("#3CA352")
C_RED = hex_rgba("#B83A3A")
C_AMBER = hex_rgba("#C98A2C")


def write_png_rgba(path, width, height, pixels):
    """Write an 8-bit RGBA PNG (bitDepth=8, colorType=6) using stdlib only."""
    def chunk(tag, data):
        return (
            struct.pack("!I", len(data))
            + tag
            + data
            + struct.pack("!I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    ihdr = struct.pack("!IIBBBBB", width, height, 8, 6, 0, 0, 0)
    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter type 0 (None)
        for x in range(width):
            r, g, b, a = pixels[y][x]
            raw.extend((r, g, b, a))

    idat = zlib.compress(bytes(raw), level=9)
    png_bytes = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", idat)
        + chunk(b"IEND", b"")
    )
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png_bytes)


def new_canvas(fill=C_BASE):
    return [[fill for _ in range(16)] for _ in range(16)]


def make_pipe_body():
    """Base fluid_pipe.png: brushed steel along Y, dark borders on X and ends."""
    img = new_canvas(C_BASE)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img[y][x] = C_BORDER_OUTER
            elif x in (1, 14):
                img[y][x] = C_BORDER_INNER
            elif x in (2, 13):
                img[y][x] = C_SHADE
            elif x in (5, 6):
                # Subtle longitudinal brushed highlight
                img[y][x] = C_HIGHLIGHT if (y % 3 != 0) else C_BASE
            elif x == 9:
                img[y][x] = C_HIGHLIGHT if (y % 4 == 1) else C_BASE
            elif x in (3, 12):
                img[y][x] = C_SHADE if (y % 2 == 0) else C_BASE
            else:
                img[y][x] = C_BASE
    return img


def make_collar():
    """fluid_pipe_collar.png: crisp dark-rimmed steel flange."""
    img = new_canvas(C_BASE)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img[y][x] = C_BORDER_OUTER
            elif x in (1, 14) or y in (1, 14):
                img[y][x] = C_BORDER_INNER
            elif x in (2, 13) or y in (2, 13):
                img[y][x] = C_SHADE
            elif 4 <= x <= 11 and 4 <= y <= 11:
                if x in (4, 11) or y in (4, 11):
                    img[y][x] = C_BORDER_INNER
                else:
                    img[y][x] = C_SHADE
            elif y in (3, 12) and 3 <= x <= 12:
                img[y][x] = C_HIGHLIGHT if (x % 2 == 1) else C_BASE
            elif x in (3, 12) and 3 <= y <= 12:
                img[y][x] = C_HIGHLIGHT if (y % 2 == 1) else C_BASE
            else:
                img[y][x] = C_BASE
    return img


def make_core_base():
    """Framed 16x16 brushed industrial steel base for variant pipe cores."""
    img = new_canvas(C_BASE)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img[y][x] = C_BORDER_OUTER
            elif x in (1, 14) or y in (1, 14):
                img[y][x] = C_BORDER_INNER
            elif x in (2, 13) or y in (2, 13):
                img[y][x] = C_SHADE
            elif x in (5, 6) and 3 <= y <= 12:
                img[y][x] = C_HIGHLIGHT if (y % 3 != 0) else C_BASE
            elif x == 10 and 3 <= y <= 12:
                img[y][x] = C_HIGHLIGHT if (y % 4 == 2) else C_BASE
            else:
                img[y][x] = C_BASE
    return img


def make_advanced():
    """advanced_fluid_pipe.png: 1px #3AA6B9 cyan ring/ticks."""
    img = make_core_base()
    for i in range(2, 14):
        img[2][i] = C_CYAN
        img[13][i] = C_CYAN
        img[i][2] = C_CYAN
        img[i][13] = C_CYAN
    # Crisp 1px inner ticks on cardinal midpoints
    img[3][7] = C_CYAN
    img[3][8] = C_CYAN
    img[12][7] = C_CYAN
    img[12][8] = C_CYAN
    return img


def make_valve(slit_color):
    """fluid_pipe_valve_on/off.png: crisp 2x4 px indicator slit."""
    img = make_core_base()
    for y in range(5, 11):
        for x in range(6, 10):
            img[y][x] = C_BORDER_OUTER
    for y in range(6, 10):
        for x in (7, 8):
            img[y][x] = slit_color
    return img


def make_check():
    """fluid_pipe_check.png: minimal 3x3 directional chevron (#D0D6DC / #3AA6B9)."""
    img = make_core_base()
    for y in range(5, 11):
        for x in range(5, 11):
            if (x in (5, 10)) or (y in (5, 10)):
                img[y][x] = C_BORDER_INNER
            else:
                img[y][x] = C_SHADE
    # 3x3 chevron centered at (7, 7)
    img[6][7] = C_CYAN
    img[7][6] = C_LIGHT_STEEL
    img[7][7] = C_CYAN
    img[7][8] = C_LIGHT_STEEL
    img[8][6] = C_LIGHT_STEEL
    img[8][8] = C_LIGHT_STEEL
    return img


def make_router():
    """fluid_pipe_router.png: clean 2x2 center node with 1px cardinal ticks."""
    img = make_core_base()
    for y in range(6, 10):
        for x in range(6, 10):
            img[y][x] = C_BORDER_INNER
    # 2x2 center node
    for y in (7, 8):
        for x in (7, 8):
            img[y][x] = C_CYAN
    # 1px cardinal ticks (#D0D6DC)
    img[4][7] = C_LIGHT_STEEL
    img[4][8] = C_LIGHT_STEEL
    img[11][7] = C_LIGHT_STEEL
    img[11][8] = C_LIGHT_STEEL
    img[7][4] = C_LIGHT_STEEL
    img[8][4] = C_LIGHT_STEEL
    img[7][11] = C_LIGHT_STEEL
    img[8][11] = C_LIGHT_STEEL
    return img


def make_overflow():
    """fluid_pipe_overflow.png: minimal 1x4 px #C98A2C amber pressure slit."""
    img = make_core_base()
    for y in range(5, 11):
        for x in range(6, 9):
            img[y][x] = C_BORDER_OUTER
    for y in range(6, 10):
        img[y][7] = C_AMBER
    return img


def main():
    targets = {
        "fluid_pipe.png": make_pipe_body(),
        "fluid_pipe_collar.png": make_collar(),
        "advanced_fluid_pipe.png": make_advanced(),
        "fluid_pipe_valve_on.png": make_valve(C_GREEN),
        "fluid_pipe_valve_off.png": make_valve(C_RED),
        "fluid_pipe_check.png": make_check(),
        "fluid_pipe_router.png": make_router(),
        "fluid_pipe_overflow.png": make_overflow(),
    }
    for name, pixels in targets.items():
        out_path = os.path.join(OUT_DIR, name)
        write_png_rgba(out_path, 16, 16, pixels)
        print(f"Wrote {out_path}")


if __name__ == "__main__":
    main()
