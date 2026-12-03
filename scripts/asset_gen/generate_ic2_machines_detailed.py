#!/usr/bin/env python3
"""
Unified, detailed 16x16 8-bit RGBA IC2-style pixel art generator for
Crop Database Chest, Crop Manager, Advanced Crop Manager, and all
industrial machines in IC2: Agronomy Expansion.
"""

from __future__ import annotations

import os
import struct
import zlib
from pathlib import Path
from typing import List, Optional, Tuple

RGBA = Tuple[int, int, int, int]
ROOT = Path(__file__).resolve().parents[2]
TEX = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"


def hx(code: str, a: int = 255) -> RGBA:
    code = code.lstrip("#")
    return (int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), a)


def shift(c: RGBA, d: int) -> RGBA:
    return (
        max(0, min(255, c[0] + d)),
        max(0, min(255, c[1] + d)),
        max(0, min(255, c[2] + d)),
        c[3],
    )


# ---------------------------------------------------------------------------
# Unified IC2 Machine Palette
# ---------------------------------------------------------------------------
# Standard IC2 iron/steel machine casing
M_OUTLINE   = hx("#4A5158")
M_DARK      = hx("#68717A")
M_SHADE     = hx("#88929B")
M_MID       = hx("#A8B2BA")
M_BASE      = hx("#BCC5CC")
M_LIGHT     = hx("#D0D8DE")
M_HI        = hx("#E2E8EC")

# Advanced tier corner reinforcements / dark graphite trim
A_DARK      = hx("#32383E")
A_MID       = hx("#4A525B")
A_LIGHT     = hx("#65707B")

# Recessed panels / screens / vents
P_BLACK     = hx("#181D20")
P_DARK      = hx("#252C30")
P_MID       = hx("#384148")
P_LIGHT     = hx("#505B63")

# Industrial metallic accents (copper / brass / steel)
CU_DARK     = hx("#7A4C2B")
CU_MID      = hx("#AD7042")
CU_LIGHT    = hx("#D49560")

BR_DARK     = hx("#7D6334")
BR_MID      = hx("#B3904C")
BR_LIGHT    = hx("#D9B86C")

# Functional screen & LED colors (crisp, industrial, never garish neon)
SCR_BG      = hx("#182822")
SCR_GRID    = hx("#223830")
SCR_GREEN   = hx("#3DA368")
SCR_BRIGHT  = hx("#6AE096")
SCR_CYAN    = hx("#48A8B8")
SCR_CYAN_HI = hx("#82DAE6")

LED_GREEN   = hx("#4BC76E")
LED_AMBER   = hx("#D99B3B")
LED_RED     = hx("#C94A4A")
LED_BLUE    = hx("#4B94C7")
LED_OFF     = hx("#3B444A")

# Organic / chemical accents
ORG_DARK    = hx("#4F3722")
ORG_MID     = hx("#755233")
ORG_LIGHT   = hx("#946B43")
CHEM_DARK   = hx("#2A6B36")
CHEM_MID    = hx("#46A34F")
CHEM_HI     = hx("#7AD674")

# Deterministic subtle brushed-metal grain
GRAIN = (
    ( 0, -2,  1,  0,  2, -1,  0,  1, -1,  2,  0, -1,  1, -2,  0, -1),
    ( 1,  0, -1,  2,  0,  1, -2,  1,  0, -1,  1,  0, -1,  1, -2,  0),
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


class Canvas:
    def __init__(self, w: int = 16, h: int = 16, fill: RGBA = M_BASE) -> None:
        self.w = w
        self.h = h
        self.px: List[List[RGBA]] = [[fill for _ in range(w)] for _ in range(h)]

    def copy(self) -> "Canvas":
        c = Canvas(self.w, self.h)
        c.px = [row[:] for row in self.px]
        return c

    def set(self, x: int, y: int, c: RGBA) -> None:
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y][x] = c

    def rect(self, x0: int, y0: int, x1: int, y1: int, c: RGBA) -> None:
        for y in range(max(0, y0), min(self.h, y1 + 1)):
            for x in range(max(0, x0), min(self.w, x1 + 1)):
                self.px[y][x] = c

    def hline(self, x0: int, x1: int, y: int, c: RGBA) -> None:
        if 0 <= y < self.h:
            for x in range(max(0, x0), min(self.w, x1 + 1)):
                self.px[y][x] = c

    def vline(self, x: int, y0: int, y1: int, c: RGBA) -> None:
        if 0 <= x < self.w:
            for y in range(max(0, y0), min(self.h, y1 + 1)):
                self.px[y][x] = c

    def box(self, x0: int, y0: int, x1: int, y1: int, c: RGBA) -> None:
        self.hline(x0, x1, y0, c)
        self.hline(x0, x1, y1, c)
        self.vline(x0, y0, y1, c)
        self.vline(x1, y0, y1, c)

    def bevel(self, x0: int, y0: int, x1: int, y1: int, tl: RGBA, br: RGBA) -> None:
        self.hline(x0, x1, y0, tl)
        self.vline(x0, y0, y1, tl)
        self.hline(x0, x1, y1, br)
        self.vline(x1, y0, y1, br)

    def save_png(self, path: Path) -> None:
        path.parent.mkdir(parents=True, exist_ok=True)
        def chunk(tag: bytes, data: bytes) -> bytes:
            return (
                struct.pack("!I", len(data))
                + tag
                + data
                + struct.pack("!I", zlib.crc32(tag + data) & 0xFFFFFFFF)
            )

        ihdr = struct.pack("!IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0)
        raw = bytearray()
        for row in self.px:
            raw.append(0)
            for r, g, b, a in row:
                raw.extend((r, g, b, a))
        idat = zlib.compress(bytes(raw), level=9)
        png = (
            b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", ihdr)
            + chunk(b"IDAT", idat)
            + chunk(b"IEND", b"")
        )
        path.write_bytes(png)


def stack_frames(frames: List[Canvas]) -> Canvas:
    out = Canvas(16, 16 * len(frames))
    for i, f in enumerate(frames):
        for y in range(16):
            out.px[i * 16 + y] = f.px[y][:]
    return out


# ---------------------------------------------------------------------------
# Shared Detailed IC2 Casing Primitives
# ---------------------------------------------------------------------------
def make_ic2_casing(advanced: bool = False, darker: bool = False) -> Canvas:
    """Detailed 16x16 IC2 brushed metal casing with crisp bevel, seam, and 4 corner rivets."""
    c = Canvas(16, 16, M_BASE)
    base_col = M_MID if darker else M_BASE
    for y in range(16):
        for x in range(16):
            g = GRAIN[y][x] * 2
            c.set(x, y, shift(base_col, g))

    # Outer industrial bevel
    c.bevel(0, 0, 15, 15, M_LIGHT, M_DARK)
    c.set(0, 0, M_HI)
    c.set(15, 15, M_OUTLINE)
    c.set(15, 0, M_SHADE)
    c.set(0, 15, M_SHADE)

    # Inner recessed plate seam
    c.bevel(1, 1, 14, 14, M_SHADE, M_LIGHT)

    # Corner reinforcements for advanced tier
    if advanced:
        for (cx, cy) in ((0, 0), (14, 0), (0, 14), (14, 14)):
            c.rect(cx, cy, cx + 1, cy + 1, A_MID)
        c.set(0, 0, A_LIGHT)
        c.set(15, 0, A_DARK)
        c.set(0, 15, A_DARK)
        c.set(15, 15, A_DARK)
        # Subtle inner dark frame ticks
        c.hline(2, 3, 1, A_MID)
        c.hline(12, 13, 1, A_MID)
        c.hline(2, 3, 14, A_DARK)
        c.hline(12, 13, 14, A_DARK)

    # Crisp corner rivets
    for (rx, ry) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.set(rx, ry, A_MID if advanced else M_DARK)
        # Micro specular next to rivet
        if rx == 2:
            c.set(rx + 1, ry, M_LIGHT)
        else:
            c.set(rx - 1, ry, M_LIGHT)
    return c


def draw_vent_bars(c: Canvas, x0: int, y0: int, x1: int, y1: int, horizontal: bool = True) -> None:
    """Recessed industrial cooling vent with alternating dark louvers."""
    c.bevel(x0 - 1, y0 - 1, x1 + 1, y1 + 1, M_DARK, M_HI)
    c.rect(x0, y0, x1, y1, P_DARK)
    if horizontal:
        for y in range(y0, y1 + 1, 2):
            c.hline(x0, x1, y, P_LIGHT)
    else:
        for x in range(x0, x1 + 1, 2):
            c.vline(x, y0, y1, P_LIGHT)


def draw_port_socket(c: Canvas, cx: int, cy: int, ring: RGBA = CU_MID, core: RGBA = P_BLACK) -> None:
    """3x3 or 4x4 IC2 cable/fluid port socket."""
    c.bevel(cx - 2, cy - 2, cx + 2, cy + 2, M_DARK, M_HI)
    c.rect(cx - 1, cy - 1, cx + 1, cy + 1, ring)
    c.set(cx, cy, core)


def make_detailed_bottom(advanced: bool = False) -> Canvas:
    c = make_ic2_casing(advanced=advanced, darker=True)
    # Cross structural ribs + recessed inspection plate
    c.bevel(4, 4, 11, 11, M_DARK, M_LIGHT)
    c.rect(5, 5, 10, 10, M_SHADE)
    c.hline(5, 10, 7, M_DARK)
    c.hline(5, 10, 8, M_MID)
    return c


def make_detailed_back(advanced: bool = False, fluid_port: bool = False, eu_port: bool = True) -> Canvas:
    c = make_ic2_casing(advanced=advanced)
    # Service plate
    c.bevel(3, 3, 12, 12, M_SHADE, M_HI)
    if eu_port and fluid_port:
        # Left: EU cable socket (brass), Right: fluid socket (copper)
        c.bevel(4, 5, 7, 10, M_DARK, M_LIGHT)
        c.rect(5, 6, 6, 9, P_DARK)
        c.set(5, 7, BR_MID)
        c.set(6, 7, BR_LIGHT)
        c.set(5, 8, P_BLACK)
        c.set(6, 8, P_BLACK)

        c.bevel(9, 5, 12, 10, M_DARK, M_LIGHT)
        c.rect(10, 6, 11, 9, CU_DARK)
        c.set(10, 7, CU_LIGHT)
        c.set(11, 8, P_BLACK)
    elif eu_port:
        # Centered EU power port + vents above/below
        c.hline(5, 10, 4, P_DARK)
        c.bevel(5, 6, 10, 11, M_DARK, M_HI)
        c.rect(6, 7, 9, 10, P_DARK)
        c.box(6, 7, 9, 10, BR_MID)
        c.rect(7, 8, 8, 9, P_BLACK)
    else:
        draw_vent_bars(c, 5, 5, 10, 10, horizontal=True)
    return c


# ---------------------------------------------------------------------------
# 1. CROP DATABASE CHEST (Aligned 100% to IC2 Machine Standard!)
# ---------------------------------------------------------------------------
def build_crop_database_chest() -> None:
    # FRONT: IC2 metallic seed archive cabinet with compact emerald terminal + 3 labeled drawers
    front = make_ic2_casing(advanced=False)
    # Top compact database readout bar (y=2..5)
    front.bevel(3, 2, 12, 5, M_DARK, M_HI)
    front.rect(4, 3, 11, 4, SCR_BG)
    front.hline(5, 9, 3, SCR_GREEN)
    front.set(5, 3, SCR_BRIGHT)
    front.hline(5, 7, 4, SCR_CYAN)
    # Status LEDs on right of readout
    front.set(11, 3, LED_GREEN)
    front.set(11, 4, LED_AMBER)

    # 3 metallic seed-storage drawers (y=7..13) with brass handles
    for dy in (7, 9, 11):
        front.rect(3, dy, 12, dy + 1, P_MID)
        front.hline(3, 12, dy, M_SHADE)
        front.hline(3, 12, dy + 1, P_DARK)
        # Drawer brass handle centered
        front.hline(7, 8, dy, BR_LIGHT)
        front.hline(7, 8, dy + 1, BR_DARK)
        # Tiny index tab on left
        front.set(4, dy, M_HI)
    front.hline(3, 12, 13, M_HI)
    front.save_png(TEX / "crop_database_chest_front.png")

    # TOP: IC2 hatch lid with central brass latch & cooling slots
    top = make_ic2_casing(advanced=False)
    top.bevel(3, 3, 12, 12, M_SHADE, M_HI)
    draw_vent_bars(top, 5, 4, 10, 8, horizontal=True)
    # Front latch plate
    top.rect(6, 10, 9, 11, P_MID)
    top.hline(7, 8, 10, BR_LIGHT)
    top.save_png(TEX / "crop_database_chest_top.png")

    # LEFT & RIGHT: Industrial side panel with recessed grip & data-bus port
    for side_name in ("crop_database_chest_left.png", "crop_database_chest_right.png"):
        side = make_ic2_casing(advanced=False)
        side.bevel(3, 3, 12, 12, M_SHADE, M_HI)
        # Recessed handle bar near top
        side.hline(5, 10, 4, P_DARK)
        side.hline(5, 10, 5, M_LIGHT)
        # Compact data connector in lower half
        side.bevel(5, 7, 10, 11, M_DARK, M_HI)
        side.rect(6, 8, 9, 10, P_DARK)
        side.set(7, 9, SCR_GREEN)
        side.set(8, 9, SCR_CYAN)
        side.save_png(TEX / side_name)

    # BACK & BOTTOM
    make_detailed_back(advanced=False, fluid_port=False, eu_port=False).save_png(
        TEX / "crop_database_chest_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "crop_database_chest_bottom.png")


# ---------------------------------------------------------------------------
# 2. CROP MANAGER (Basic Tier — Rich IC2 Details)
# ---------------------------------------------------------------------------
def build_crop_manager() -> None:
    def make_front(active_frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=False)
        # Upper recessed agronomic viewport (x=3..12, y=2..9)
        c.bevel(3, 2, 12, 9, M_DARK, M_HI)
        c.rect(4, 3, 11, 8, SCR_BG)
        # Subtle glass reflection in top-left corner
        c.set(4, 3, SCR_GRID)
        c.set(5, 3, SCR_GRID)
        c.set(4, 4, SCR_GRID)

        # Detailed sprout/crop icon inside screen
        leaf_main = SCR_BRIGHT if active_frame is not None else SCR_GREEN
        leaf_tip  = hx("#9BF5BA") if active_frame == 1 else SCR_BRIGHT
        # Soil base
        c.hline(5, 10, 8, ORG_MID)
        c.hline(6, 9, 8, ORG_LIGHT)
        # Stem & leaves
        c.vline(7, 5, 7, leaf_main)
        c.set(8, 6, leaf_main)
        c.set(6, 5, leaf_tip)
        c.set(9, 5, leaf_tip)
        c.set(8, 4, leaf_tip)
        if active_frame == 0:
            c.hline(4, 11, 4, SCR_CYAN)
        elif active_frame == 1:
            c.hline(4, 11, 7, SCR_CYAN)

        # Lower control console strip (y=11..13)
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        # Status LEDs: Power (amber), Water (blue), Active (green)
        c.set(4, 12, LED_AMBER if active_frame is not None else BR_DARK)
        c.set(6, 12, LED_BLUE)
        c.set(8, 12, LED_GREEN if active_frame is not None else LED_OFF)
        # Micro vent slots on right of control strip
        c.set(10, 12, P_LIGHT)
        c.set(11, 12, P_MID)
        return c

    make_front(None).save_png(TEX / "crop_manager_front.png")
    stack_frames([make_front(0), make_front(1)]).save_png(TEX / "crop_manager_front_active.png")

    # SIDE: Industrial panel with cooling vents + copper irrigation port + tool access hatch
    side = make_ic2_casing(advanced=False)
    side.bevel(3, 3, 12, 12, M_SHADE, M_HI)
    draw_vent_bars(side, 4, 4, 7, 10, horizontal=True)
    # Right side: copper fluid coupling + brass bolt
    side.bevel(9, 5, 12, 9, M_DARK, M_HI)
    side.rect(10, 6, 11, 8, CU_MID)
    side.set(10, 6, CU_LIGHT)
    side.set(11, 8, CU_DARK)
    side.set(10, 7, P_BLACK)
    side.hline(9, 11, 11, M_DARK)
    side.save_png(TEX / "crop_manager_side.png")

    # TOP: Detailed 3x3 sensor/irrigation grid with center brass nozzle
    top = make_ic2_casing(advanced=False)
    top.bevel(3, 3, 12, 12, M_DARK, M_HI)
    top.rect(4, 4, 11, 11, P_MID)
    for gy in (4, 7, 10):
        for gx in (4, 7, 10):
            top.rect(gx, gy, gx + 1, gy + 1, P_DARK)
            top.set(gx, gy, M_SHADE)
    # Center nozzle highlight
    top.rect(7, 7, 8, 8, BR_MID)
    top.set(7, 7, BR_LIGHT)
    top.save_png(TEX / "crop_manager_top.png")

    make_detailed_back(advanced=False, fluid_port=True, eu_port=True).save_png(
        TEX / "crop_manager_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "crop_manager_bottom.png")


# ---------------------------------------------------------------------------
# 3. ADVANCED CROP MANAGER (Advanced Tier — Reinforced & High-Detail)
# ---------------------------------------------------------------------------
def build_advanced_crop_manager() -> None:
    def make_front(active_frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=True)
        # Main panoramic telemetry frame (x=3..12, y=2..10)
        c.bevel(3, 2, 12, 10, A_DARK, M_HI)
        c.rect(4, 3, 11, 9, P_DARK)

        # Left vertical mini-tank gauge (Water - blue) at x=4, y=4..8
        c.vline(4, 4, 8, P_BLACK)
        c.vline(4, 6, 8, LED_BLUE)
        if active_frame == 1:
            c.set(4, 5, SCR_CYAN_HI)

        # Right vertical mini-tank gauge (Weed-Ex/Fluid - green) at x=11, y=4..8
        c.vline(11, 4, 8, P_BLACK)
        c.vline(11, 6, 8, SCR_GREEN)
        if active_frame == 0:
            c.set(11, 5, SCR_BRIGHT)

        # Center 2x2 crop-field quadrant display (x=6..9, y=4..8)
        c.rect(6, 4, 9, 8, SCR_BG)
        q_on = SCR_BRIGHT if active_frame is not None else SCR_GREEN
        q_alt = SCR_CYAN_HI if active_frame == 1 else SCR_CYAN
        # 4 crisp quadrant pads separated by subtle crosshairs
        c.rect(6, 4, 7, 5, q_on if active_frame != 1 else q_alt)
        c.rect(8, 4, 9, 5, q_alt if active_frame != 1 else q_on)
        c.rect(6, 7, 7, 8, q_alt if active_frame == 0 else q_on)
        c.rect(8, 7, 9, 8, q_on if active_frame == 0 else q_alt)
        c.hline(6, 9, 6, SCR_BG)  # horizontal divider

        # Lower reinforced control console (y=11..13)
        c.bevel(3, 11, 12, 13, A_DARK, M_HI)
        c.rect(4, 12, 11, 12, A_MID)
        c.set(4, 12, LED_GREEN if active_frame is not None else LED_OFF)
        c.set(6, 12, LED_AMBER if active_frame is not None else BR_DARK)
        c.set(8, 12, SCR_CYAN)
        c.hline(10, 11, 12, P_BLACK)
        return c

    make_front(None).save_png(TEX / "advanced_crop_manager_front.png")
    stack_frames([make_front(0), make_front(1)]).save_png(
        TEX / "advanced_crop_manager_front_active.png"
    )

    # SIDE: Dual fluid manifolds + heavy cooling fins
    side = make_ic2_casing(advanced=True)
    side.bevel(3, 3, 12, 12, A_DARK, M_HI)
    draw_vent_bars(side, 4, 4, 11, 7, horizontal=True)
    # Dual bottom fluid ports (Water + Weed-Ex)
    side.rect(4, 9, 6, 11, CU_DARK)
    side.set(5, 10, LED_BLUE)
    side.rect(9, 9, 11, 11, CU_DARK)
    side.set(10, 10, SCR_GREEN)
    side.save_png(TEX / "advanced_crop_manager_side.png")

    # TOP: Reinforced 3x3 array with dark steel bezel and cyan corner sensors
    top = make_ic2_casing(advanced=True)
    top.bevel(3, 3, 12, 12, A_DARK, M_HI)
    top.rect(4, 4, 11, 11, A_MID)
    for gy in (4, 7, 10):
        for gx in (4, 7, 10):
            top.rect(gx, gy, gx + 1, gy + 1, P_DARK)
            top.set(gx, gy, P_LIGHT)
    # Cyan sensor pips on inner corners + bright center emitter
    for (sx, sy) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        top.set(sx, sy, SCR_CYAN)
    top.rect(7, 7, 8, 8, SCR_GREEN)
    top.set(7, 7, SCR_BRIGHT)
    top.save_png(TEX / "advanced_crop_manager_top.png")

    make_detailed_back(advanced=True, fluid_port=True, eu_port=True).save_png(
        TEX / "advanced_crop_manager_back.png"
    )
    make_detailed_bottom(advanced=True).save_png(TEX / "advanced_crop_manager_bottom.png")


# ---------------------------------------------------------------------------
# 4. AGRICULTURAL MONITOR
# ---------------------------------------------------------------------------
def build_agricultural_monitor() -> None:
    def make_front(active: bool) -> Canvas:
        c = make_ic2_casing(advanced=False)
        c.bevel(2, 2, 13, 10, M_DARK, M_HI)
        c.rect(3, 3, 12, 9, SCR_BG)
        # Telemetry bar chart / waveform
        bar_col = SCR_BRIGHT if active else SCR_GREEN
        c.vline(4, 6, 8, bar_col)
        c.vline(6, 4, 8, SCR_CYAN_HI if active else SCR_CYAN)
        c.vline(8, 5, 8, bar_col)
        c.vline(10, 4, 8, LED_AMBER if active else BR_MID)
        c.set(11, 4, LED_GREEN if active else LED_OFF)
        # Bottom instrument knobs
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(5, 12, BR_LIGHT)
        c.set(7, 12, M_LIGHT)
        c.set(10, 12, LED_GREEN if active else LED_RED)
        return c

    make_front(False).save_png(TEX / "agricultural_monitor_front.png")
    make_front(True).save_png(TEX / "agricultural_monitor_front_active.png")

    side = make_ic2_casing(advanced=False)
    draw_vent_bars(side, 5, 4, 10, 11, horizontal=True)
    side.save_png(TEX / "agricultural_monitor_side.png")

    top = make_ic2_casing(advanced=False)
    top.bevel(4, 4, 11, 11, M_DARK, M_HI)
    draw_vent_bars(top, 5, 5, 10, 10, horizontal=True)
    top.save_png(TEX / "agricultural_monitor_top.png")

    make_detailed_back(advanced=False, fluid_port=False, eu_port=True).save_png(
        TEX / "agricultural_monitor_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "agricultural_monitor_bottom.png")


# ---------------------------------------------------------------------------
# 5. ELECTRIC COMPOSTER
# ---------------------------------------------------------------------------
def build_electric_composter() -> None:
    def make_front(active_frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=False)
        # Heavy copper-rimmed compost hatch
        c.bevel(3, 2, 12, 10, CU_DARK, CU_LIGHT)
        c.box(4, 3, 11, 9, CU_MID)
        c.rect(5, 4, 10, 8, ORG_DARK)
        # Organic compost texture inside hatch
        c.rect(6, 5, 9, 7, ORG_MID)
        c.set(6, 5, ORG_LIGHT)
        c.set(8, 6, ORG_LIGHT)
        c.set(7, 7, SCR_GREEN if active_frame == 0 else ORG_LIGHT)
        c.set(9, 5, SCR_BRIGHT if active_frame == 1 else SCR_GREEN)
        # Lower indicator bar + heat vent
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(5, 12, LED_AMBER if active_frame is not None else LED_OFF)
        c.set(7, 12, LED_GREEN if active_frame == 1 else SCR_GREEN)
        c.hline(9, 11, 12, CU_MID)
        return c

    make_front(None).save_png(TEX / "electric_composter_front.png")
    stack_frames([make_front(0), make_front(1)]).save_png(
        TEX / "electric_composter_front_active.png"
    )

    side = make_ic2_casing(advanced=False)
    draw_vent_bars(side, 4, 4, 6, 11, horizontal=True)
    draw_vent_bars(side, 9, 4, 11, 11, horizontal=True)
    side.save_png(TEX / "electric_composter_side.png")

    top = make_ic2_casing(advanced=False)
    top.bevel(3, 3, 12, 12, CU_DARK, CU_LIGHT)
    top.rect(4, 4, 11, 11, P_MID)
    top.rect(5, 5, 10, 10, ORG_DARK)
    top.rect(6, 6, 9, 9, ORG_MID)
    top.save_png(TEX / "electric_composter_top.png")

    make_detailed_back(advanced=False, fluid_port=False, eu_port=True).save_png(
        TEX / "electric_composter_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "electric_composter_bottom.png")


# ---------------------------------------------------------------------------
# 6. BIOGAS WEEDER
# ---------------------------------------------------------------------------
def build_biogas_weeder() -> None:
    def make_front(active: bool) -> Canvas:
        c = make_ic2_casing(advanced=False)
        # Circular spray/burner nozzle chamber
        c.bevel(3, 2, 12, 10, M_DARK, M_HI)
        c.rect(4, 3, 11, 9, P_DARK)
        # Brass nozzle ring
        c.box(5, 4, 10, 8, BR_MID)
        c.rect(6, 5, 9, 7, P_BLACK)
        if active:
            c.rect(6, 5, 9, 7, LED_BLUE)
            c.rect(7, 6, 8, 6, SCR_CYAN_HI)
        else:
            c.set(7, 6, P_LIGHT)
            c.set(8, 6, P_MID)
        # Bottom gauge bar
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(5, 12, LED_GREEN if active else LED_OFF)
        c.hline(7, 10, 12, BR_LIGHT if active else BR_DARK)
        return c

    make_front(False).save_png(TEX / "biogas_weeder_front.png")
    make_front(True).save_png(TEX / "biogas_weeder_front_active.png")

    side = make_ic2_casing(advanced=False)
    draw_vent_bars(side, 4, 4, 7, 11, horizontal=True)
    draw_port_socket(side, 10, 8, ring=BR_MID, core=P_BLACK)
    side.save_png(TEX / "biogas_weeder_side.png")

    top = make_ic2_casing(advanced=False)
    draw_port_socket(top, 8, 8, ring=BR_MID, core=P_BLACK)
    top.save_png(TEX / "biogas_weeder_top.png")


# ---------------------------------------------------------------------------
# 7. GRIN GRINDER (active = 16x64, 4 frames)
# ---------------------------------------------------------------------------
def build_grin_grinder() -> None:
    def make_front(frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=False)
        # Heavy steel grinding window (x=3..12, y=2..10)
        c.bevel(3, 2, 12, 10, A_DARK, M_HI)
        c.rect(4, 3, 11, 9, P_BLACK)
        # Twin rotating gear/blade drums
        c.rect(4, 4, 11, 8, P_DARK)
        tooth_col = BR_LIGHT if frame is not None else M_MID
        tooth_alt = BR_MID if frame is not None else M_SHADE
        phase = 0 if frame is None else (frame % 4)
        for x in range(5, 11):
            if (x + phase) % 2 == 0:
                c.set(x, 5, tooth_col)
                c.set(x, 7, tooth_alt)
            else:
                c.set(x, 6, tooth_alt)
        # Bottom discharge chute + power LED
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(4, 12, LED_AMBER if frame is not None else LED_OFF)
        c.hline(6, 10, 12, P_MID)
        return c

    make_front(None).save_png(TEX / "grin_grinder_front.png")
    stack_frames([make_front(i) for i in range(4)]).save_png(TEX / "grin_grinder_front_active.png")

    side = make_ic2_casing(advanced=False)
    draw_vent_bars(side, 4, 4, 11, 11, horizontal=True)
    side.save_png(TEX / "grin_grinder_side.png")

    top = make_ic2_casing(advanced=False)
    # Recessed dark hopper intake
    top.bevel(3, 3, 12, 12, A_DARK, M_HI)
    top.rect(4, 4, 11, 11, P_MID)
    top.rect(5, 5, 10, 10, P_DARK)
    top.rect(6, 6, 9, 9, P_BLACK)
    top.save_png(TEX / "grin_grinder_top.png")

    make_detailed_back(advanced=False, fluid_port=False, eu_port=True).save_png(
        TEX / "grin_grinder_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "grin_grinder_bottom.png")


# ---------------------------------------------------------------------------
# 8. GRIN EXTRACTOR (active = 16x64, 4 frames)
# ---------------------------------------------------------------------------
def build_grin_extractor() -> None:
    def make_front(frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=False)
        # Extraction press chamber (x=3..12, y=2..10)
        c.bevel(3, 2, 12, 10, M_DARK, M_HI)
        c.rect(4, 3, 11, 9, P_DARK)
        # Piston shaft + copper press head
        piston_y = 4 if frame is None else (4 + (frame % 2))
        c.vline(7, 3, piston_y, M_LIGHT)
        c.vline(8, 3, piston_y, M_MID)
        c.hline(5, 10, piston_y + 1, CU_LIGHT)
        c.hline(5, 10, piston_y + 2, CU_DARK)
        # Fluid vial at bottom of chamber
        c.rect(5, 8, 10, 9, SCR_BG)
        if frame is not None:
            fill_c = CHEM_HI if (frame % 2 == 0) else CHEM_MID
            c.hline(6, 9, 8, fill_c)
            c.hline(6, 9, 9, CHEM_DARK)
        else:
            c.hline(6, 9, 9, CHEM_DARK)
        # Control strip
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(5, 12, LED_GREEN if frame is not None else LED_OFF)
        c.hline(7, 10, 12, CU_MID)
        return c

    make_front(None).save_png(TEX / "grin_extractor_front.png")
    stack_frames([make_front(i) for i in range(4)]).save_png(TEX / "grin_extractor_front_active.png")

    side = make_ic2_casing(advanced=False)
    draw_vent_bars(side, 4, 4, 7, 11, horizontal=True)
    draw_port_socket(side, 10, 8, ring=CU_MID, core=P_BLACK)
    side.save_png(TEX / "grin_extractor_side.png")

    top = make_ic2_casing(advanced=False)
    draw_port_socket(top, 8, 8, ring=CU_MID, core=P_BLACK)
    top.save_png(TEX / "grin_extractor_top.png")

    make_detailed_back(advanced=False, fluid_port=True, eu_port=True).save_png(
        TEX / "grin_extractor_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "grin_extractor_bottom.png")


# ---------------------------------------------------------------------------
# 9. SEED ANALYZER (active = 16x64, 4 frames)
# ---------------------------------------------------------------------------
def build_seed_analyzer() -> None:
    def make_front(frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=False)
        # Optical scanner screen
        c.bevel(3, 2, 12, 10, M_DARK, M_HI)
        c.rect(4, 3, 11, 9, SCR_BG)
        # Seed silhouette in center
        c.set(7, 5, SCR_GREEN)
        c.set(8, 5, SCR_BRIGHT)
        c.set(7, 6, SCR_BRIGHT)
        c.set(8, 6, SCR_GREEN)
        c.set(7, 7, SCR_GREEN)
        if frame is not None:
            scan_y = 4 + (frame % 4)
            c.hline(4, 11, scan_y, SCR_CYAN_HI)
        # Lower slot + status LEDs
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(4, 12, LED_GREEN if frame is not None else LED_OFF)
        c.set(6, 12, LED_AMBER)
        c.hline(8, 11, 12, P_BLACK)
        return c

    make_front(None).save_png(TEX / "seed_analyzer_front.png")
    stack_frames([make_front(i) for i in range(4)]).save_png(TEX / "seed_analyzer_front_active.png")

    side = make_ic2_casing(advanced=False)
    side.bevel(3, 3, 12, 12, M_SHADE, M_HI)
    draw_vent_bars(side, 5, 4, 10, 8, horizontal=True)
    side.set(6, 10, LED_GREEN)
    side.set(8, 10, LED_AMBER)
    side.set(10, 10, SCR_CYAN)
    side.save_png(TEX / "seed_analyzer_side.png")

    top = make_ic2_casing(advanced=False)
    top.bevel(4, 4, 11, 11, M_DARK, M_HI)
    top.rect(5, 5, 10, 10, SCR_BG)
    top.box(6, 6, 9, 9, SCR_GRID)
    top.set(7, 7, SCR_CYAN)
    top.set(8, 8, SCR_GREEN)
    top.save_png(TEX / "seed_analyzer_top.png")

    make_detailed_back(advanced=False, fluid_port=False, eu_port=True).save_png(
        TEX / "seed_analyzer_back.png"
    )
    make_detailed_bottom(advanced=False).save_png(TEX / "seed_analyzer_bottom.png")


# ---------------------------------------------------------------------------
# 10. GENE TRANSPOSER (active = 16x64, 4 frames) & MACHINE MANAGER
# ---------------------------------------------------------------------------
def build_gene_transposer_and_machine_manager() -> None:
    def make_gene(frame: Optional[int] = None) -> Canvas:
        c = make_ic2_casing(advanced=True)
        c.bevel(3, 2, 12, 10, A_DARK, M_HI)
        c.rect(4, 3, 11, 9, SCR_BG)
        # Double helix pattern
        pts_a = [(5, 4), (6, 5), (7, 6), (8, 6), (9, 7), (10, 8)]
        pts_b = [(10, 4), (9, 5), (8, 6), (7, 6), (6, 7), (5, 8)]
        c1 = SCR_CYAN_HI if (frame in (0, 2)) else SCR_CYAN
        c2 = SCR_BRIGHT if (frame in (1, 3)) else SCR_GREEN
        for (px, py) in pts_a:
            c.set(px, py, c1)
        for (px, py) in pts_b:
            c.set(px, py, c2)
        c.bevel(3, 11, 12, 13, A_DARK, M_HI)
        c.rect(4, 12, 11, 12, A_MID)
        c.set(5, 12, SCR_CYAN_HI if frame is not None else LED_OFF)
        c.set(7, 12, LED_GREEN if frame is not None else LED_OFF)
        c.set(10, 12, LED_AMBER)
        return c

    make_gene(None).save_png(TEX / "gene_transposer_front.png")
    stack_frames([make_gene(i) for i in range(4)]).save_png(TEX / "gene_transposer_front_active.png")

    # MACHINE MANAGER: Advanced IC2 central control unit
    mm = make_ic2_casing(advanced=True)
    mm.bevel(3, 2, 12, 9, A_DARK, M_HI)
    mm.rect(4, 3, 11, 8, P_DARK)
    # 3 distinct machine-channel indicators
    mm.rect(5, 4, 6, 5, LED_GREEN)
    mm.rect(7, 4, 8, 5, LED_AMBER)
    mm.rect(9, 4, 10, 5, SCR_CYAN)
    mm.hline(5, 10, 7, P_LIGHT)
    # Bottom vent & power switch
    mm.bevel(3, 11, 12, 13, A_DARK, M_HI)
    mm.rect(4, 12, 11, 12, P_BLACK)
    mm.set(11, 12, LED_RED)
    mm.hline(4, 9, 12, P_MID)
    mm.save_png(TEX / "machine_manager_front.png")


# ---------------------------------------------------------------------------
# 11. WEED-EX FABRICATOR (subfolder weed_ex_fabricator/)
# ---------------------------------------------------------------------------
def build_weed_ex_fabricator() -> None:
    sub = TEX / "weed_ex_fabricator"

    def make_front(active: bool) -> Canvas:
        c = make_ic2_casing(advanced=False)
        c.bevel(3, 2, 12, 10, M_DARK, M_HI)
        c.rect(4, 3, 11, 9, P_DARK)
        # Chemical glass tank window
        c.rect(5, 4, 10, 8, SCR_BG)
        c.rect(5, 6, 10, 8, CHEM_MID if active else CHEM_DARK)
        if active:
            c.hline(5, 10, 5, CHEM_HI)
            c.set(7, 7, CHEM_HI)
            c.set(9, 6, SCR_BRIGHT)
        # Glass specular streak
        c.vline(5, 4, 7, M_LIGHT)
        # Bottom manifold strip
        c.bevel(3, 11, 12, 13, M_DARK, M_HI)
        c.rect(4, 12, 11, 12, P_DARK)
        c.set(5, 12, LED_GREEN if active else LED_OFF)
        c.hline(7, 10, 12, BR_MID)
        return c

    make_front(False).save_png(sub / "front.png")
    make_front(True).save_png(sub / "front_active.png")

    side = make_ic2_casing(advanced=False)
    draw_vent_bars(side, 4, 4, 7, 11, horizontal=True)
    draw_port_socket(side, 10, 8, ring=CU_MID, core=CHEM_DARK)
    side.save_png(sub / "side.png")

    top = make_ic2_casing(advanced=False)
    draw_port_socket(top, 8, 8, ring=BR_MID, core=CHEM_DARK)
    top.save_png(sub / "top.png")

    make_detailed_back(advanced=False, fluid_port=True, eu_port=True).save_png(sub / "back.png")
    make_detailed_bottom(advanced=False).save_png(sub / "bottom.png")


def main() -> None:
    build_crop_database_chest()
    build_crop_manager()
    build_advanced_crop_manager()
    build_agricultural_monitor()
    build_electric_composter()
    build_biogas_weeder()
    build_grin_grinder()
    build_grin_extractor()
    build_seed_analyzer()
    build_gene_transposer_and_machine_manager()
    build_weed_ex_fabricator()
    print("Generated all detailed IC2 machine textures successfully.")


if __name__ == "__main__":
    main()
