#!/usr/bin/env python3
"""
Generate 16x16 8-bit RGBA industrial steel textures for Crop Manager fluid pipes,
using a neutral iron palette
with subtle, minimalist variant markings.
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


def shift_rgb(rgba, delta):
    r, g, b, a = rgba
    return (
        max(0, min(255, r + delta)),
        max(0, min(255, g + delta)),
        max(0, min(255, b + delta)),
        a,
    )


# Neutral iron tones for the cylindrical body and beveled edges.
C_EDGE_OUTER = hex_rgba("#5A5D60")   # Soft cylindrical edge
C_EDGE_INNER = hex_rgba("#707376")   # Outer bevel
C_MID_LOW    = hex_rgba("#898C8F")   # Mid-low steel
C_MID_HIGH   = hex_rgba("#A2A5A8")   # Mid-high steel
C_HIGHLIGHT  = hex_rgba("#BDBFC2")   # Smooth central specular ridge

# Subtle seam / flange tones derived from the IE steel border
C_COLLAR_RIM   = hex_rgba("#424549")
C_COLLAR_DARK  = hex_rgba("#55585B")
C_COLLAR_MID   = hex_rgba("#696C70")
C_COLLAR_LIGHT = hex_rgba("#83868A")
C_COLLAR_HI    = hex_rgba("#A0A3A7")

# Subtle core frame / recessed engraving tones
C_CORE_EDGE   = hex_rgba("#505356")
C_CORE_RECESS = hex_rgba("#4C4F52")
C_CORE_DARK   = hex_rgba("#393C40")

# Soft, desaturated minimalist accents harmonized with neutral iron
C_ACCENT_CYAN  = hex_rgba("#6B8F96")  # Subtle muted teal-steel (Advanced / Router / Check tip)
C_ACCENT_CYAN2 = hex_rgba("#788B8E")  # Softer corner/blend teal-steel
C_ACCENT_GREEN = hex_rgba("#678F6B")  # Muted sage green (Valve ON)
C_ACCENT_RED   = hex_rgba("#9E5E57")  # Muted terracotta red (Valve OFF)
C_ACCENT_AMBER = hex_rgba("#A88654")  # Muted industrial ochre/amber (Overflow)
C_ACCENT_LIGHT = hex_rgba("#D1D3D5")  # Soft iron highlight for subtle engraved ticks

# Cylindrical horizontal profile across x = 0..15 matching IE's smooth pipe shading
BODY_PROFILE = [
    C_EDGE_OUTER,  # 0
    C_EDGE_INNER,  # 1
    C_MID_LOW,     # 2
    C_MID_LOW,     # 3
    C_MID_HIGH,    # 4
    C_MID_HIGH,    # 5
    C_HIGHLIGHT,   # 6
    C_HIGHLIGHT,   # 7
    C_HIGHLIGHT,   # 8
    C_HIGHLIGHT,   # 9
    C_MID_HIGH,    # 10
    C_MID_HIGH,    # 11
    C_MID_LOW,     # 12
    C_MID_LOW,     # 13
    C_EDGE_INNER,  # 14
    C_EDGE_OUTER,  # 15
]

# Deterministic subtle brushed-metal micro-grain (-3..+3) so surfaces feel organic like IE
MICRO_GRAIN = (
    ( 0, -2,  1,  0,  2, -1,  1,  0, -1,  2,  0, -1,  1, -2,  0, -1),
    ( 1,  0, -1,  2,  0,  1, -1,  2,  0, -1,  1,  0, -1,  1, -2,  0),
    (-1,  1,  0, -1,  1,  0,  2, -1,  1,  0, -2,  1,  0, -1,  1,  0),
    ( 0, -1,  2,  0, -1,  1,  0,  1, -1,  1,  0, -1,  2,  0, -1,  1),
    ( 1,  0, -1,  1,  0, -2,  1,  0,  2, -1,  1,  0, -1,  1,  0, -1),
    (-1,  2,  0, -1,  1,  0, -1,  1,  0,  1, -1,  2,  0, -1,  1,  0),
    ( 0, -1,  1,  0, -1,  2,  0, -1,  1,  0, -1,  0,  1, -2,  0,  1),
    ( 1,  0, -2,  1,  0,  1, -1,  2,  0, -1,  1, -1,  0,  1, -1,  0),
    ( 0,  1, -1,  0,  2, -1,  1,  0, -1,  2,  0,  1, -1,  0,  1, -1),
    (-1,  0,  1, -1,  0,  1,  0, -1,  2,  0, -1,  1,  0, -1,  0,  1),
    ( 1, -1,  0,  2, -1,  0,  1,  0, -1,  1,  0, -2,  1,  0, -1,  0),
    ( 0,  1, -1,  0,  1, -1,  2, -1,  0, -1,  1,  0, -1,  2,  0, -1),
    (-1,  0,  2, -1,  0,  1, -1,  1,  0,  1, -1,  0,  1, -1,  1,  0),
    ( 1, -2,  0,  1, -1,  0,  1,  0,  2, -1,  0,  1, -1,  0, -1,  1),
    ( 0,  1, -1,  0,  1,  0, -2,  1,  0, -1,  2,  0, -1,  1,  0, -1),
    (-1,  0,  1, -1,  0,  2, -1,  0,  1,  0, -1,  1,  0, -1,  1,  0),
)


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


def new_canvas(fill=C_MID_HIGH):
    return [[fill for _ in range(16)] for _ in range(16)]


def make_pipe_body():
    """Base fluid_pipe.png: seamless IE-style warm galvanized steel cylinder (+8% contrast)."""
    img = new_canvas(C_MID_HIGH)
    for y in range(16):
        for x in range(16):
            base = BODY_PROFILE[x]
            img[y][x] = shift_rgb(base, MICRO_GRAIN[y][x])
    return img


def make_collar(accent=None):
    """fluid_pipe_collar.png: subtle IE-style steel flange/coupling."""
    img = new_canvas(C_COLLAR_MID)
    for y in range(16):
        for x in range(16):
            grain = MICRO_GRAIN[y][x]
            if x in (0, 15) or y in (0, 15):
                img[y][x] = shift_rgb(C_COLLAR_RIM, grain // 2)
            elif x in (1, 14) or y in (1, 14):
                img[y][x] = shift_rgb(C_COLLAR_DARK, grain)
            elif 4 <= x <= 11 and 4 <= y <= 11:
                if x in (4, 11) or y in (4, 11):
                    img[y][x] = shift_rgb(C_COLLAR_RIM, grain // 2)
                else:
                    img[y][x] = shift_rgb(C_COLLAR_DARK, grain)
            elif x in (2, 13) or y in (2, 13):
                img[y][x] = shift_rgb(C_COLLAR_HI, grain)
            else:
                img[y][x] = shift_rgb(C_COLLAR_LIGHT, grain)
    if accent is not None:
        # Ultra-subtle 1px corner pips on advanced collar
        for (px, py) in ((3, 3), (12, 3), (3, 12), (12, 12)):
            img[py][px] = accent
    return img


def make_core_base():
    """Softly beveled 16x16 IE-style warm steel junction cube for variant pipe cores."""
    img = new_canvas(C_MID_HIGH)
    for y in range(16):
        for x in range(16):
            grain = MICRO_GRAIN[y][x]
            dist = min(x, 15 - x, y, 15 - y)
            if dist == 0:
                c = C_CORE_EDGE
            elif dist == 1:
                c = C_EDGE_INNER
            elif dist == 2:
                c = C_MID_LOW
            elif dist == 3:
                c = C_MID_HIGH
            else:
                # Slight smooth dome highlight toward center
                c = C_HIGHLIGHT if (4 <= x <= 11 and 4 <= y <= 11) else C_MID_HIGH
            img[y][x] = shift_rgb(c, grain)
    return img


def make_advanced():
    """advanced_fluid_pipe.png: subtle, minimalist muted-teal 1px hairline inlay."""
    img = make_core_base()
    # Delicate 1px hairline border inset at 2px with softened corners
    for i in range(3, 13):
        img[2][i] = C_ACCENT_CYAN
        img[13][i] = C_ACCENT_CYAN
        img[i][2] = C_ACCENT_CYAN
        img[i][13] = C_ACCENT_CYAN
    for (cx, cy) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img[cy][cx] = C_ACCENT_CYAN2
    return img


def make_valve(slit_color):
    """fluid_pipe_valve_on/off.png: clean, minimal recessed 2x4 indicator slit."""
    img = make_core_base()
    # Soft 1px metallic recess frame (no heavy black box)
    for y in range(5, 11):
        for x in range(6, 10):
            img[y][x] = C_CORE_RECESS
    # Minimalist muted status bar
    for y in range(6, 10):
        for x in (7, 8):
            img[y][x] = slit_color
    return img


def make_check():
    """fluid_pipe_check.png: subtle compact directional chevron without dark box."""
    img = make_core_base()
    # Compact engraved chevron pointing up (north), rotated by blockstate/model
    img[6][7] = C_ACCENT_CYAN
    img[6][8] = C_ACCENT_CYAN
    img[7][6] = C_CORE_DARK
    img[7][7] = C_ACCENT_CYAN
    img[7][8] = C_ACCENT_CYAN
    img[7][9] = C_CORE_DARK
    img[8][6] = C_CORE_RECESS
    img[8][9] = C_CORE_RECESS
    # Subtle highlight beneath chevron for clean engraved depth
    img[8][7] = C_ACCENT_LIGHT
    img[8][8] = C_ACCENT_LIGHT
    return img


def make_router():
    """fluid_pipe_router.png: minimalist 2x2 soft-teal center node with 1px engraved ticks."""
    img = make_core_base()
    # Soft 1px recessed halo around center node
    for y in range(6, 10):
        for x in range(6, 10):
            img[y][x] = C_CORE_RECESS
    # Muted 2x2 center node
    for y in (7, 8):
        for x in (7, 8):
            img[y][x] = C_ACCENT_CYAN
    # Subtle 1px cardinal ticks (single-pixel engraved marks)
    img[4][7] = C_CORE_DARK
    img[4][8] = C_CORE_DARK
    img[11][7] = C_CORE_DARK
    img[11][8] = C_CORE_DARK
    img[7][4] = C_CORE_DARK
    img[8][4] = C_CORE_DARK
    img[7][11] = C_CORE_DARK
    img[8][11] = C_CORE_DARK
    return img


def make_overflow():
    """fluid_pipe_overflow.png: minimalist 2x4 soft-amber pressure indicator slit."""
    img = make_core_base()
    for y in range(5, 11):
        for x in range(6, 10):
            img[y][x] = C_CORE_RECESS
    for y in range(6, 10):
        for x in (7, 8):
            img[y][x] = C_ACCENT_AMBER
    return img


def main():
    targets = {
        "fluid_pipe.png": make_pipe_body(),
        "fluid_pipe_collar.png": make_collar(),
        "advanced_fluid_pipe.png": make_advanced(),
        "advanced_fluid_pipe_collar.png": make_collar(accent=C_ACCENT_CYAN2),
        "fluid_pipe_valve_on.png": make_valve(C_ACCENT_GREEN),
        "fluid_pipe_valve_off.png": make_valve(C_ACCENT_RED),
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
