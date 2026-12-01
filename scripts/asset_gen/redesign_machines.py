#!/usr/bin/env python3
"""Redesign visual completo (16x16 RGBA pixel art) das 6 máquinas do Crop Manager.

Gera identidades visuais únicas e imediatamente diferenciáveis para:
  1. advanced_crop_manager  -> Aço Escovado Claro + Ciano/Esmeralda Tech (active 16x32, 2 frames)
  2. agricultural_monitor   -> Ardósia Escura + Latão/Âmbar de Instrumentação (active 16x16)
  3. electric_composter     -> Madeira Tratada + Cobre + Musgo Orgânico (active 16x32, 2 frames)
  4. biogas_weeder          -> Aço Verde-Oliva Industrial + Bronze/Amarelo-Alerta (active 16x16)
  5. weed_ex_fabricator     -> Branco-Gelo Laboratorial + Verde-Tóxico Químico (active 16x16, subpasta)
  6. grin_grinder           -> Ferro Fundido Escuro + Aço Forjado + Ouro/Âmbar (active 16x64, 4 frames)

Compatível com Pillow (PIL) quando instalado, com fallback nativo em zlib/struct
para gerar PNG 8-bit RGBA (color type 6) sem dependências externas.
"""

from __future__ import annotations

import os
import struct
import zlib
from pathlib import Path
from typing import Dict, List, Optional, Tuple

try:
    from PIL import Image as PILImage  # type: ignore

    HAS_PIL = True
except ImportError:
    PILImage = None
    HAS_PIL = False

RGBA = Tuple[int, int, int, int]

ROOT = Path(__file__).resolve().parents[2]
TEX_BLOCKS = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
PREVIEW_PATH = Path(
    r"C:\Users\Leal\.gemini\antigravity\brain\620a8b74-e767-41dc-a7a7-3a2ce852ab79\scratch\machines_preview.png"
)


def hx(code: str, alpha: int = 255) -> RGBA:
    code = code.lstrip("#")
    return (int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), alpha)


def blend(c1: RGBA, c2: RGBA, t: float) -> RGBA:
    return (
        int(round(c1[0] * (1 - t) + c2[0] * t)),
        int(round(c1[1] * (1 - t) + c2[1] * t)),
        int(round(c1[2] * (1 - t) + c2[2] * t)),
        int(round(c1[3] * (1 - t) + c2[3] * t)),
    )


class Canvas:
    """Mini buffer RGBA 8-bit com primitives nítidas de pixel art e exportação PNG."""

    def __init__(self, width: int, height: int, fill: RGBA = (0, 0, 0, 255)) -> None:
        self.w = width
        self.h = height
        self.px: List[List[RGBA]] = [[fill for _ in range(width)] for _ in range(height)]

    def copy(self) -> "Canvas":
        c = Canvas(self.w, self.h)
        c.px = [row[:] for row in self.px]
        return c

    def set(self, x: int, y: int, color: RGBA) -> None:
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y][x] = color

    def get(self, x: int, y: int) -> RGBA:
        return self.px[y][x]

    def rect(self, x0: int, y0: int, x1: int, y1: int, color: RGBA) -> None:
        for y in range(max(0, y0), min(self.h, y1 + 1)):
            row = self.px[y]
            for x in range(max(0, x0), min(self.w, x1 + 1)):
                row[x] = color

    def box(self, x0: int, y0: int, x1: int, y1: int, color: RGBA) -> None:
        self.hline(x0, x1, y0, color)
        self.hline(x0, x1, y1, color)
        self.vline(x0, y0, y1, color)
        self.vline(x1, y0, y1, color)

    def hline(self, x0: int, x1: int, y: int, color: RGBA) -> None:
        if 0 <= y < self.h:
            for x in range(max(0, x0), min(self.w, x1 + 1)):
                self.px[y][x] = color

    def vline(self, x: int, y0: int, y1: int, color: RGBA) -> None:
        if 0 <= x < self.w:
            for y in range(max(0, y0), min(self.h, y1 + 1)):
                self.px[y][x] = color

    def bevel_box(
        self,
        x0: int,
        y0: int,
        x1: int,
        y1: int,
        light: RGBA,
        dark: RGBA,
        corner_tl: Optional[RGBA] = None,
        corner_br: Optional[RGBA] = None,
    ) -> None:
        self.hline(x0, x1, y0, light)
        self.vline(x0, y0, y1, light)
        self.hline(x0, x1, y1, dark)
        self.vline(x1, y0, y1, dark)
        if corner_tl is not None:
            self.set(x0, y0, corner_tl)
        if corner_br is not None:
            self.set(x1, y1, corner_br)

    def paste(self, other: "Canvas", ox: int, oy: int) -> None:
        for y in range(other.h):
            ty = oy + y
            if 0 <= ty < self.h:
                for x in range(other.w):
                    tx = ox + x
                    if 0 <= tx < self.w:
                        c = other.px[y][x]
                        if c[3] > 0:
                            self.px[ty][tx] = c

    def scale_nearest(self, factor: int) -> "Canvas":
        out = Canvas(self.w * factor, self.h * factor, (0, 0, 0, 255))
        for y in range(self.h):
            for x in range(self.w):
                c = self.px[y][x]
                by = y * factor
                bx = x * factor
                for dy in range(factor):
                    row = out.px[by + dy]
                    for dx in range(factor):
                        row[bx + dx] = c
        return out

    def save_png(self, path: Path) -> None:
        path.parent.mkdir(parents=True, exist_ok=True)
        if HAS_PIL:
            im = PILImage.new("RGBA", (self.w, self.h))
            flat = [c for row in self.px for c in row]
            im.putdata(flat)
            im.save(path, format="PNG")
            return

        # Fallback PNG 8-bit RGBA (color type 6) puro em stdlib
        def chunk(ctype: bytes, data: bytes) -> bytes:
            return (
                struct.pack(">I", len(data))
                + ctype
                + data
                + struct.pack(">I", zlib.crc32(ctype + data) & 0xFFFFFFFF)
            )

        raw = bytearray()
        for row in self.px:
            raw.append(0)  # filter type 0 (None)
            for r, g, b, a in row:
                raw.extend((r, g, b, a))

        ihdr = struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0)
        idat = zlib.compress(bytes(raw), level=9)
        png_bytes = (
            b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", ihdr)
            + chunk(b"IDAT", idat)
            + chunk(b"IEND", b"")
        )
        path.write_bytes(png_bytes)


def stack_frames(frames: List[Canvas]) -> Canvas:
    assert frames
    w = frames[0].w
    h = sum(f.h for f in frames)
    out = Canvas(w, h)
    y = 0
    for f in frames:
        out.paste(f, 0, y)
        y += f.h
    return out


# ============================================================================
# 1. ADVANCED CROP MANAGER — Aço Escovado Prateado-Azulado + Ciano/Esmeralda Tech
# ============================================================================
def build_advanced_crop_manager() -> Dict[str, Canvas]:
    S_HI = hx("#D6E4ED")
    S_LT = hx("#AEC2CF")
    S_MD = hx("#8CA3B2")
    S_SH = hx("#697F8F")
    S_DK = hx("#435563")
    S_LN = hx("#222E36")

    CY_BR = hx("#58F7FF")
    CY_MD = hx("#16B8D4")
    CY_DK = hx("#0C6B80")

    EM_BG = hx("#08201B")
    EM_GR = hx("#113A30")
    EM_MD = hx("#19B86B")
    EM_BR = hx("#47FF9E")
    EM_HI = hx("#C2FFE0")

    CU_LT = hx("#E8925A")
    CU_MD = hx("#B86532")
    CU_DK = hx("#783D1B")

    AM_BR = hx("#FFD24C")
    AM_DK = hx("#8C6919")

    def base_steel() -> Canvas:
        c = Canvas(16, 16, S_LT)
        # Escovado horizontal sutil
        for y in range(16):
            for x in range(16):
                if (y % 3 == 0 and (x + y) % 4 == 0):
                    c.set(x, y, S_HI)
                elif (y % 2 == 1 and (x * 3 + y) % 5 == 0):
                    c.set(x, y, S_MD)
        # Moldura externa chanfrada clara
        c.box(0, 0, 15, 15, S_DK)
        c.bevel_box(1, 1, 14, 14, S_HI, S_SH, S_HI, S_DK)
        # Parafusos discretos nos cantos
        for px, py in ((1, 1), (14, 1), (1, 14), (14, 14)):
            c.set(px, py, S_DK)
        return c

    def make_front(active_frame: Optional[int]) -> Canvas:
        c = base_steel()
        # Faixa ciano de telemetria no topo (y=2)
        c.hline(2, 13, 2, CY_MD if active_frame is None else CY_BR)
        c.set(2, 2, CY_DK)
        c.set(13, 2, CY_DK)
        if active_frame == 0:
            c.hline(4, 7, 2, hx("#C8FFFF"))
        elif active_frame == 1:
            c.hline(8, 11, 2, hx("#C8FFFF"))

        # Moldura da tela esmeralda (x=2..13, y=4..11)
        c.bevel_box(2, 4, 13, 11, S_DK, S_HI, S_LN, S_HI)
        c.rect(3, 5, 12, 10, EM_BG)
        # Grade sutil na tela
        for gx in (5, 8, 11):
            c.vline(gx, 5, 10, EM_GR)
        c.hline(3, 12, 7, EM_GR)

        if active_frame is None:
            # Linha standby calma
            c.hline(3, 12, 8, EM_MD)
            c.set(6, 7, EM_MD)
            c.set(7, 6, EM_MD)
            c.set(8, 8, EM_MD)
            c.set(9, 7, EM_MD)
        elif active_frame == 0:
            # Onda continua ECG/radar pulso esquerda
            pts = [
                (3, 8), (4, 8), (5, 7), (5, 6), (6, 5), (6, 6), (7, 7), (7, 8),
                (7, 9), (8, 8), (9, 8), (10, 7), (11, 8), (12, 8),
            ]
            for x, y in pts:
                c.set(x, y, EM_BR)
            c.set(6, 5, EM_HI)
            c.set(5, 6, EM_HI)
            c.set(11, 6, CY_BR)
        else:
            # Onda continua ECG/radar pulso direita
            pts = [
                (3, 8), (4, 7), (5, 8), (6, 8), (7, 8), (8, 7), (8, 6), (9, 5),
                (9, 6), (10, 7), (10, 8), (10, 9), (11, 8), (12, 8),
            ]
            for x, y in pts:
                c.set(x, y, EM_BR)
            c.set(9, 5, EM_HI)
            c.set(8, 6, EM_HI)
            c.set(4, 6, CY_BR)

        # Painel inferior de controles (y=13)
        c.hline(2, 13, 12, S_MD)
        c.set(3, 13, CY_BR if active_frame is not None else CY_DK)
        c.set(5, 13, EM_BR if active_frame == 0 else (EM_MD if active_frame == 1 else EM_GR))
        c.set(7, 13, AM_BR if active_frame == 1 else AM_DK)
        # Fenda de cartao de dados
        c.hline(10, 13, 13, S_LN)
        c.hline(10, 13, 12, S_SH)
        return c

    # TOP: Grade de antena / sensor em cobre + ciano
    top = base_steel()
    top.bevel_box(2, 2, 13, 13, S_DK, S_HI)
    top.rect(3, 3, 12, 12, S_LN)
    # 4 quadrantes sensores ciano
    for qx in (4, 9):
        for qy in (4, 9):
            top.rect(qx, qy, qx + 2, qy + 2, CY_DK)
            top.set(qx + 1, qy + 1, CY_BR)
            top.set(qx, qy, CY_MD)
    # Cruz da antena em cobre polido
    top.hline(3, 12, 7, CU_MD)
    top.hline(3, 12, 8, CU_DK)
    top.vline(7, 3, 12, CU_MD)
    top.vline(8, 3, 12, CU_DK)
    # Nucleo da antena
    top.rect(6, 6, 9, 9, CU_LT)
    top.rect(7, 7, 8, 8, CY_BR)
    top.set(6, 6, S_HI)

    # SIDE: Aco claro + faixa ciano continua + conectores de dados coloridos
    side = base_steel()
    side.hline(2, 13, 2, CY_MD)
    side.set(2, 2, CY_DK)
    side.set(13, 2, CY_DK)
    # Painel de conectores
    side.bevel_box(3, 5, 12, 11, S_DK, S_HI)
    side.rect(4, 6, 11, 10, S_MD)
    # 3 portas de dados (ciano, esmeralda, cobre)
    for px, col_hi, col_dk in (
        (5, CY_BR, CY_DK),
        (7, EM_BR, EM_MD),
        (9, CU_LT, CU_DK),
    ):
        side.rect(px, 7, px + 1, 9, S_LN)
        side.set(px, 7, col_hi)
        side.set(px + 1, 8, col_dk)
    # Grade de ventilacao inferior
    for gx in range(3, 13, 2):
        side.set(gx, 13, S_LN)
        side.set(gx + 1, 13, S_SH)

    # BACK: Barramento EU + dissipador + portas ciano
    back = base_steel()
    back.hline(2, 13, 2, CY_DK)
    back.bevel_box(3, 4, 12, 11, S_DK, S_HI)
    back.rect(4, 5, 11, 10, S_SH)
    for gy in (5, 7, 9):
        back.hline(5, 10, gy, S_LN)
    # Soquete EU discreto no centro-baixo
    back.rect(6, 12, 9, 13, S_LN)
    back.set(7, 12, AM_BR)
    back.set(8, 12, CY_BR)

    # BOTTOM: Base reforcada com pes de borracha
    bottom = base_steel()
    bottom.rect(2, 2, 13, 13, S_MD)
    bottom.bevel_box(4, 4, 11, 11, S_SH, S_HI)
    for rx, ry in ((2, 2), (12, 2), (2, 12), (12, 12)):
        bottom.rect(rx, ry, rx + 1, ry + 1, S_LN)

    return {
        "advanced_crop_manager_front.png": make_front(None),
        "advanced_crop_manager_front_active.png": stack_frames([make_front(0), make_front(1)]),
        "advanced_crop_manager_top.png": top,
        "advanced_crop_manager_side.png": side,
        "advanced_crop_manager_back.png": back,
        "advanced_crop_manager_bottom.png": bottom,
    }


# ============================================================================
# 2. AGRICULTURAL MONITOR — Ardósia Escura (Charcoal) + Latão/Âmbar
# ============================================================================
def build_agricultural_monitor() -> Dict[str, Canvas]:
    C_HI = hx("#5C646E")
    C_LT = hx("#454C54")
    C_MD = hx("#333940")
    C_SH = hx("#23282D")
    C_DK = hx("#14171B")

    BR_HI = hx("#F5DA84")
    BR_MD = hx("#C9A044")
    BR_DK = hx("#856422")

    SC_BG = hx("#0B141D")
    SC_GR = hx("#152636")

    BL_BR = hx("#45C4FF")
    BL_DK = hx("#1C5B80")
    GR_BR = hx("#52F07D")
    GR_DK = hx("#206E3A")
    AM_BR = hx("#FFC23D")
    AM_DK = hx("#8C6214")
    RD_BR = hx("#FF4A4A")
    RD_DK = hx("#6E1D1D")

    def base_slate() -> Canvas:
        c = Canvas(16, 16, C_MD)
        # Textura leve de ardosia/grafite fosco
        for y in range(16):
            for x in range(16):
                if (x * 7 + y * 11) % 13 == 0:
                    c.set(x, y, C_LT)
                elif (x * 5 + y * 3) % 11 == 0:
                    c.set(x, y, C_SH)
        c.box(0, 0, 15, 15, C_DK)
        # Moldura fina de latao dourado
        c.bevel_box(1, 1, 14, 14, BR_HI, BR_DK, BR_HI, BR_DK)
        c.set(1, 14, BR_MD)
        c.set(14, 1, BR_MD)
        return c

    def make_front(active: bool) -> Canvas:
        c = base_slate()
        # Moldura da tela panoramica larga (x=2..13, y=2..10)
        c.bevel_box(2, 2, 13, 10, C_DK, C_HI)
        c.rect(3, 3, 12, 9, SC_BG)
        # Grade horizontal sutil
        c.hline(3, 12, 5, SC_GR)
        c.hline(3, 12, 7, SC_GR)

        # Grafico de barras verticais (5 barras de 1px com 1px de espaco: x=4,6,8,10,12)
        bars = [
            (4, 3 if not active else 4, BL_BR if active else BL_DK),
            (6, 4 if not active else 6, GR_BR if active else GR_DK),
            (8, 2 if not active else 5, AM_BR if active else AM_DK),
            (10, 3 if not active else 4, BL_BR if active else BL_DK),
            (12, 2 if not active else 5, GR_BR if active else GR_DK),
        ]
        for bx, h, col in bars:
            for dy in range(h):
                c.set(bx, 9 - dy, col)
            if active and h >= 5:
                c.set(bx, 9 - h + 1, hx("#FFF6CC"))

        # Painel inferior de instrumentacao (y=12..13)
        c.hline(2, 13, 11, C_SH)
        # LED de alerta grande a esquerda
        c.rect(3, 12, 4, 13, C_DK)
        c.set(3, 12, RD_BR if active else RD_DK)
        c.set(4, 12, AM_BR if active else RD_DK)
        # Botoes de latao ao centro
        for bx in (6, 8, 10):
            c.set(bx, 12, BR_HI if active else BR_MD)
            c.set(bx, 13, BR_DK)
        # LED de energia a direita
        c.set(12, 12, GR_BR if active else GR_DK)
        c.set(12, 13, C_DK)
        return c

    # TOP: Barra de sensores / status
    top = base_slate()
    top.bevel_box(3, 3, 12, 12, C_SH, C_LT)
    # Barra horizontal de 3 cupulas de sensor
    top.rect(3, 4, 12, 7, C_DK)
    top.rect(4, 5, 5, 6, BL_BR)
    top.set(4, 5, hx("#B8ECFF"))
    top.rect(7, 5, 8, 6, GR_BR)
    top.set(7, 5, hx("#C8FFD8"))
    top.rect(10, 5, 11, 6, AM_BR)
    top.set(10, 5, hx("#FFF0B8"))
    # Grade de umidade / sonda em latao abaixo
    top.rect(4, 9, 11, 11, C_SH)
    for gx in (5, 7, 9, 11):
        top.vline(gx, 9, 11, BR_MD)
        top.set(gx, 9, BR_HI)

    # SIDE: Aletas de ventilacao inclinadas
    side = base_slate()
    side.bevel_box(3, 3, 12, 12, C_DK, C_LT)
    side.rect(4, 4, 11, 11, C_SH)
    # Aletas inclinadas (efeito louver)
    for ly in (5, 7, 9, 11):
        for lx in range(4, 12):
            off = 1 if lx >= 8 else 0
            if 4 <= ly - off <= 11:
                side.set(lx, ly - off, C_HI)
            if 4 <= ly - off + 1 <= 11:
                side.set(lx, ly - off + 1, C_DK)
    # Pino de latao lateral
    side.set(2, 7, BR_HI)
    side.set(2, 8, BR_DK)
    side.set(13, 7, BR_HI)
    side.set(13, 8, BR_DK)

    # BACK: Terminais de sonda em latao + placa
    back = base_slate()
    back.bevel_box(3, 3, 12, 8, C_DK, C_LT)
    back.rect(4, 4, 11, 7, C_SH)
    back.rect(5, 5, 10, 6, BR_MD)
    back.hline(5, 10, 5, BR_HI)
    # 2 conectores coaxiais de latao
    for cx in (5, 10):
        back.rect(cx, 10, cx + 1, 12, BR_MD)
        back.set(cx, 10, BR_HI)
        back.set(cx + 1, 11, C_DK)

    # BOTTOM: Base ardosia com cantoneiras de latao
    bottom = base_slate()
    bottom.rect(3, 3, 12, 12, C_SH)
    bottom.bevel_box(5, 5, 10, 10, C_DK, C_LT)

    return {
        "agricultural_monitor_front.png": make_front(False),
        "agricultural_monitor_front_active.png": make_front(True),
        "agricultural_monitor_top.png": top,
        "agricultural_monitor_side.png": side,
        "agricultural_monitor_back.png": back,
        "agricultural_monitor_bottom.png": bottom,
    }


# ============================================================================
# 3. ELECTRIC COMPOSTER — Madeira Tratada + Cobre + Musgo Orgânico
# ============================================================================
def build_electric_composter() -> Dict[str, Canvas]:
    W_HI = hx("#C28A52")
    W_LT = hx("#A16C38")
    W_MD = hx("#825327")
    W_SH = hx("#613B1A")
    W_DK = hx("#3E230E")

    CU_HI = hx("#F2A066")
    CU_MD = hx("#C7703C")
    CU_DK = hx("#80401C")
    CU_OX = hx("#4FA385")

    SO_DK = hx("#3B2818")
    SO_MD = hx("#5C3F26")
    SO_LT = hx("#7D5936")
    MS_DK = hx("#3E7824")
    MS_MD = hx("#5EA834")
    MS_BR = hx("#8ED64F")
    ST_YL = hx("#CCA84B")

    GL_HI = hx("#D6F4FA")
    GL_MD = hx("#84BAC4")
    IR_HI = hx("#B8C0C4")
    IR_DK = hx("#4A5257")

    def base_wood(vertical: bool = True) -> Canvas:
        c = Canvas(16, 16, W_LT)
        for y in range(16):
            for x in range(16):
                if vertical:
                    if x in (4, 8, 12):
                        c.set(x, y, W_SH)
                    elif (x + y * 2) % 7 == 0:
                        c.set(x, y, W_HI)
                    elif (x * 3 + y) % 5 == 0:
                        c.set(x, y, W_MD)
                else:
                    if y in (4, 8, 12):
                        c.set(x, y, W_SH)
                    elif (x * 2 + y) % 7 == 0:
                        c.set(x, y, W_HI)
                    elif (x + y * 3) % 5 == 0:
                        c.set(x, y, W_MD)
        c.box(0, 0, 15, 15, W_DK)
        # Cantoneiras/cintas de cobre nos 4 cantos
        for cx, cy in ((0, 0), (13, 0), (0, 13), (13, 13)):
            c.rect(cx, cy, cx + 2, cy + 2, CU_MD)
            c.set(cx, cy, CU_HI)
            c.set(cx + 2, cy + 2, CU_DK)
            c.set(cx + 1, cy + 1, CU_HI if cx == 0 else CU_DK)
        return c

    def make_front(active_frame: Optional[int]) -> Canvas:
        c = base_wood(vertical=True)
        # Moldura de cobre do visor (x=2..13, y=2..11)
        c.bevel_box(2, 2, 13, 11, CU_HI, CU_DK, CU_HI, CU_DK)
        c.rect(3, 3, 12, 10, SO_DK)

        # Camadas de composto dentro do visor
        # Base: terra escura (y=8..10)
        c.rect(3, 8, 12, 10, SO_DK)
        for x in (4, 6, 9, 11):
            c.set(x, 9, SO_MD)
        # Meio: composto organico marrom + palha (y=6..7)
        c.rect(3, 6, 12, 7, SO_MD)
        for x in (4, 8, 11):
            c.set(x, 6, SO_LT)
        c.set(5, 7, ST_YL)
        c.set(10, 6, ST_YL)
        # Topo: musgo e folhas verdes (y=4..5)
        c.rect(3, 4, 12, 5, MS_DK)
        for x in (4, 6, 9, 11):
            c.set(x, 4, MS_MD)
        c.set(5, 4, MS_BR)
        c.set(10, 5, MS_BR)
        # Espaco de ar/vidro no topo (y=3)
        c.hline(3, 12, 3, hx("#2A3B36"))

        # Rosca/misturador helicoidal central (x=7..8)
        c.vline(7, 3, 10, IR_DK)
        c.vline(8, 3, 10, IR_HI)
        phase = 0 if active_frame is None else (1 if active_frame == 0 else 2)
        for ry in range(3, 11):
            if (ry + phase) % 3 == 0:
                c.hline(5, 10, ry, IR_HI)
                c.set(5, ry, IR_DK)
            elif (ry + phase) % 3 == 1 and active_frame is not None:
                c.set(6, ry, MS_BR if active_frame == 0 else ST_YL)
                c.set(9, ry, ST_YL if active_frame == 0 else MS_BR)

        # Reflexo diagonal de vidro sutil
        c.set(4, 3, GL_HI)
        c.set(3, 4, GL_MD)
        c.set(11, 3, GL_MD)

        # Gaveta / bica inferior de composto (y=13..14)
        c.rect(4, 13, 11, 14, W_SH)
        c.hline(4, 11, 13, W_MD)
        c.hline(6, 9, 13, CU_HI)
        c.hline(6, 9, 14, CU_DK)
        # LED de atividade na moldura superior direita
        c.set(12, 2, MS_BR if active_frame is not None else CU_OX)
        return c

    # TOP: Tremonha / grade aberta mostrando materia organica verde-marrom
    top = base_wood(vertical=False)
    top.bevel_box(2, 2, 13, 13, CU_HI, CU_DK)
    top.rect(3, 3, 12, 12, SO_DK)
    # Conteudo organico variado (terra, musgo, folhas, palha)
    org_map = [
        (4, 4, MS_MD), (5, 4, MS_BR), (6, 5, SO_LT), (8, 4, MS_DK), (10, 4, MS_MD), (11, 5, ST_YL),
        (4, 6, SO_MD), (5, 7, MS_MD), (7, 6, MS_BR), (9, 7, SO_LT), (11, 6, MS_MD),
        (4, 9, MS_DK), (6, 9, ST_YL), (8, 9, MS_MD), (10, 9, MS_BR), (11, 10, SO_MD),
        (5, 11, SO_LT), (7, 11, MS_MD), (9, 11, MS_DK), (10, 11, ST_YL),
    ]
    for ox, oy, col in org_map:
        top.set(ox, oy, col)
    # Grade aberta (2 barras de ferro/cobre cruzando a tremonha)
    top.hline(3, 12, 6, IR_HI)
    top.hline(3, 12, 7, IR_DK)
    top.hline(3, 12, 10, IR_HI)
    top.hline(3, 12, 11, IR_DK)
    top.vline(7, 3, 12, CU_MD)
    top.vline(8, 3, 12, CU_DK)

    # SIDE: Ripas reforcadas + cintas de cobre + escotilha + toque de musgo
    side = base_wood(vertical=False)
    # Cintas verticais de cobre
    side.vline(2, 1, 14, CU_MD)
    side.vline(13, 1, 14, CU_MD)
    side.set(2, 4, CU_HI)
    side.set(2, 11, CU_HI)
    side.set(13, 4, CU_DK)
    side.set(13, 11, CU_DK)
    # Escotilha de inspecao central
    side.bevel_box(5, 5, 10, 10, CU_HI, CU_DK)
    side.rect(6, 6, 9, 9, W_MD)
    side.hline(6, 9, 8, W_SH)
    side.set(9, 7, CU_HI)  # trinco
    # Toque organico de musgo na base
    side.set(4, 13, MS_MD)
    side.set(5, 14, MS_DK)
    side.set(11, 14, CU_OX)

    # BACK: Tabuas + cinta cruzada + caixa eletrica de cobre
    back = base_wood(vertical=True)
    back.bevel_box(5, 5, 10, 10, CU_HI, CU_DK)
    back.rect(6, 6, 9, 9, CU_MD)
    back.rect(7, 7, 8, 8, W_DK)
    back.set(7, 7, CU_OX)

    # BOTTOM: Base madeira com sapatas de cobre
    bottom = base_wood(vertical=False)
    bottom.rect(3, 3, 12, 12, W_SH)
    bottom.box(4, 4, 11, 11, W_DK)

    return {
        "electric_composter_front.png": make_front(None),
        "electric_composter_front_active.png": stack_frames([make_front(0), make_front(1)]),
        "electric_composter_top.png": top,
        "electric_composter_side.png": side,
        "electric_composter_back.png": back,
        "electric_composter_bottom.png": bottom,
    }


# ============================================================================
# 4. BIOGAS WEEDER — Aço Verde-Oliva Industrial + Bronze + Alerta + Chama
# ============================================================================
def build_biogas_weeder() -> Dict[str, Canvas]:
    OL_HI = hx("#8D9E72")
    OL_LT = hx("#6E7D56")
    OL_MD = hx("#546141")
    OL_SH = hx("#3B452D")
    OL_DK = hx("#22291A")

    BZ_HI = hx("#E8B968")
    BZ_MD = hx("#B58238")
    BZ_DK = hx("#734E1D")

    YL_BR = hx("#F7C92C")
    BK_DK = hx("#1C1E1A")

    FL_WH = hx("#FFF6B3")
    FL_OR = hx("#FF911C")
    FL_RD = hx("#D93E14")

    GA_BG = hx("#F0EFE6")
    GA_RD = hx("#D92B2B")

    def base_olive() -> Canvas:
        c = Canvas(16, 16, OL_LT)
        for y in range(16):
            for x in range(16):
                if (x * 5 + y * 9) % 11 == 0:
                    c.set(x, y, OL_MD)
                elif (x * 3 + y * 7) % 17 == 0:
                    c.set(x, y, OL_HI)
        c.box(0, 0, 15, 15, OL_DK)
        c.bevel_box(1, 1, 14, 14, OL_HI, OL_SH, OL_HI, OL_DK)
        # Rebites de bronze nos 4 cantos
        for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(rx, ry, BZ_HI)
        return c

    def make_front(active: bool) -> Canvas:
        c = base_olive()
        # Faixa de seguranca amarelo/preto na base (y=13..14)
        for x in range(2, 14):
            c.set(x, 13, YL_BR if (x // 2) % 2 == 0 else BK_DK)
            c.set(x, 14, YL_BR if ((x + 1) // 2) % 2 == 0 else BK_DK)

        # Camara do queimador / bocal a esquerda (x=2..9, y=3..11)
        c.bevel_box(2, 3, 9, 11, BZ_HI, BZ_DK)
        c.rect(3, 4, 8, 10, BK_DK)

        if not active:
            # Grade do queimador apagada
            for gy in (5, 7, 9):
                c.hline(3, 8, gy, OL_SH)
            c.vline(5, 4, 10, BZ_DK)
            c.vline(6, 4, 10, BZ_DK)
        else:
            # Chama ambar/laranja brilhante atras da grade!
            c.rect(3, 5, 8, 10, FL_RD)
            c.rect(4, 5, 7, 9, FL_OR)
            c.rect(5, 6, 6, 9, FL_WH)
            c.set(4, 4, FL_OR)
            c.set(6, 4, FL_OR)
            # Barras da grade silhuetadas sobre a chama
            c.hline(3, 8, 7, BZ_DK)
            c.vline(5, 4, 10, BZ_DK)
            # Brilho quente na borda interna
            c.hline(3, 8, 3, FL_OR)

        # Manometro circular a direita (x=11..13, y=4..6)
        c.rect(11, 4, 13, 6, BZ_MD)
        c.set(12, 5, GA_BG)
        c.set(11, 5, GA_BG)
        c.set(12, 4, GA_BG)
        c.set(13, 5, GA_RD if active else BK_DK)  # ponteiro
        c.set(12, 5, GA_RD if active else OL_DK)

        # Tubo e valvula de bronze abaixo do manometro
        c.vline(12, 7, 11, BZ_MD)
        c.hline(11, 13, 9, BZ_HI)
        c.set(13, 9, BZ_DK)
        # Piloto luminoso
        c.set(12, 11, FL_WH if active else OL_SH)
        return c

    # TOP: Valvula / chamine de exaustao circular em bronze
    top = base_olive()
    # Anel externo de bronze (circulo 10x10 centrado)
    top.rect(4, 3, 11, 12, BZ_MD)
    top.rect(3, 4, 12, 11, BZ_MD)
    top.hline(4, 11, 3, BZ_HI)
    top.vline(3, 4, 11, BZ_HI)
    top.hline(4, 11, 12, BZ_DK)
    top.vline(12, 4, 11, BZ_DK)
    # Interior escuro da chamine
    top.rect(5, 5, 10, 10, BK_DK)
    top.rect(6, 4, 9, 11, BK_DK)
    top.rect(4, 6, 11, 9, BK_DK)
    # Cruz da valvula interna em bronze
    top.hline(5, 10, 7, BZ_MD)
    top.vline(7, 5, 10, BZ_MD)
    top.rect(7, 7, 8, 8, BZ_HI)

    # SIDE (tambem usado em down/south): Cilindro/tanque de biogas acoplado
    side = base_olive()
    # Faixa discreta de seguranca na base
    for x in range(2, 14):
        side.set(x, 13, YL_BR if (x // 2) % 2 == 0 else BK_DK)
    # Cilindro horizontal de biogas (x=3..12, y=4..10)
    side.rect(3, 4, 12, 10, OL_SH)
    side.hline(4, 11, 4, OL_HI)
    side.hline(3, 12, 5, OL_HI)
    side.hline(3, 12, 6, OL_LT)
    side.hline(3, 12, 7, OL_MD)
    side.hline(3, 12, 8, OL_SH)
    side.hline(3, 12, 9, OL_DK)
    side.hline(4, 11, 10, BK_DK)
    # Duas cintas de bronze segurando o cilindro
    for cx in (5, 10):
        side.vline(cx, 4, 10, BZ_MD)
        side.set(cx, 4, BZ_HI)
        side.set(cx, 5, BZ_HI)
        side.set(cx, 9, BZ_DK)
    # Etiqueta amarela no centro do tanque
    side.rect(7, 6, 8, 7, YL_BR)
    # Tubulacao de bronze conectando ao chassi
    side.hline(1, 2, 7, BZ_MD)
    side.hline(13, 14, 7, BZ_MD)

    return {
        "biogas_weeder_front.png": make_front(False),
        "biogas_weeder_front_active.png": make_front(True),
        "biogas_weeder_top.png": top,
        "biogas_weeder_side.png": side,
    }


# ============================================================================
# 5. WEED-EX FABRICATOR — Branco-Gelo Laboratorial + Verde-Tóxico Químico
# ============================================================================
def build_weed_ex_fabricator() -> Dict[str, Canvas]:
    LB_HI = hx("#F7FCFF")
    LB_LT = hx("#E1EDF2")
    LB_MD = hx("#C2D4DD")
    LB_SH = hx("#92A8B5")
    LB_DK = hx("#586B78")
    LB_LN = hx("#2C3942")

    TX_HI = hx("#D6FF6E")
    TX_BR = hx("#7BFF26")
    TX_MD = hx("#3EC414")
    TX_DK = hx("#1D6E0A")

    GL_BG = hx("#142621")
    GL_RF = hx("#E8FAFF")

    CU_HI = hx("#ED9358")
    CU_MD = hx("#BD622C")
    CU_DK = hx("#7A3A16")

    RD_HI = hx("#FF5252")
    RD_DK = hx("#9E1C1C")

    def base_lab() -> Canvas:
        c = Canvas(16, 16, LB_LT)
        for y in range(16):
            for x in range(16):
                if (x + y) % 9 == 0:
                    c.set(x, y, LB_HI)
                elif (x * 2 + y * 5) % 13 == 0:
                    c.set(x, y, LB_MD)
        c.box(0, 0, 15, 15, LB_DK)
        c.bevel_box(1, 1, 14, 14, LB_HI, LB_SH, LB_HI, LB_DK)
        return c

    def make_front(active: bool) -> Canvas:
        c = base_lab()
        # Tanque cilindrico de vidro grande a esquerda-centro (x=2..9, y=2..13)
        # Tampas metalicas superior e inferior do cilindro
        c.hline(3, 8, 2, LB_DK)
        c.hline(3, 8, 13, LB_DK)
        c.set(4, 2, LB_SH)
        c.set(5, 2, LB_HI)
        # Corpo do vidro
        c.rect(2, 3, 9, 12, GL_BG)
        c.vline(2, 3, 12, LB_DK)
        c.vline(9, 3, 12, LB_DK)

        # Liquido verde-toxico no tanque
        liq_top = 4 if active else 7
        for y in range(liq_top, 13):
            for x in range(3, 9):
                if y == liq_top:
                    c.set(x, y, TX_HI if active else TX_BR)
                elif x in (3, 8):
                    c.set(x, y, TX_MD if active else TX_DK)
                else:
                    c.set(x, y, TX_BR if active else TX_MD)

        if active:
            # Bolhas brilhantes subindo + leve reflexo esverdeado na borda interna
            for bx, by in ((5, 6), (7, 8), (4, 10), (6, 5), (7, 11)):
                c.set(bx, by, TX_HI)
            c.set(5, 3, TX_BR)
            c.set(7, 3, TX_MD)

        # Reflexo vertical branco no vidro
        c.vline(4, 3, 12, GL_RF)
        c.set(4, 12, TX_HI if active else TX_BR)

        # Tubulacao de cobre a direita (x=12) + conexao ao tanque
        c.hline(10, 12, 3, CU_MD)
        c.hline(10, 12, 12, CU_MD)
        c.vline(12, 3, 12, CU_MD)
        c.vline(13, 3, 12, CU_DK)
        c.set(12, 3, CU_HI)
        c.set(12, 12, CU_HI)

        # Manometro vermelho destacado a direita (x=11..14, y=5..8)
        c.rect(11, 5, 14, 8, RD_DK)
        c.hline(11, 14, 5, RD_HI)
        c.vline(11, 5, 8, RD_HI)
        c.rect(12, 6, 13, 7, LB_HI)
        c.set(13, 6, RD_HI if active else LB_LN)
        # Valvula inferior
        c.hline(11, 13, 10, CU_HI)
        return c

    # TOP: Bocal de abastecimento quimico + anel verde-toxico + tubos de cobre
    top = base_lab()
    # Anel externo verde-toxico (circulo 8x8 no centro)
    top.rect(4, 4, 11, 11, TX_MD)
    top.hline(5, 10, 3, TX_BR)
    top.hline(5, 10, 12, TX_DK)
    top.vline(3, 5, 10, TX_BR)
    top.vline(12, 5, 10, TX_DK)
    # Bocal metalico central
    top.rect(5, 5, 10, 10, LB_DK)
    top.rect(6, 6, 9, 9, GL_BG)
    top.set(7, 7, TX_BR)
    top.set(8, 8, TX_HI)
    # 2 tubos de cobre saindo para a direita
    top.hline(11, 14, 5, CU_HI)
    top.hline(11, 14, 6, CU_DK)
    top.hline(11, 14, 10, CU_HI)
    top.hline(11, 14, 11, CU_DK)

    # SIDE: Visor secundario vertical + dutos de cobre
    side = base_lab()
    # Visor estreito vertical a esquerda (x=4..6, y=3..12)
    side.bevel_box(3, 2, 7, 13, LB_DK, LB_HI)
    side.rect(4, 3, 6, 12, GL_BG)
    side.rect(4, 6, 6, 12, TX_MD)
    side.hline(4, 6, 6, TX_HI)
    side.vline(5, 6, 12, TX_BR)
    side.vline(4, 3, 5, GL_RF)
    # Dutos horizontais de cobre a direita
    for dy in (4, 8, 11):
        side.hline(8, 14, dy, CU_HI)
        side.hline(8, 14, dy + 1, CU_DK)
        side.vline(11, dy, dy + 1, LB_LN)

    # BACK: Grade de exaustao quimica + duto de retorno
    back = base_lab()
    back.bevel_box(3, 3, 12, 9, LB_DK, LB_HI)
    back.rect(4, 4, 11, 8, LB_SH)
    for gy in (5, 7):
        back.hline(5, 10, gy, LB_LN)
    back.hline(3, 12, 12, CU_MD)
    back.hline(3, 12, 11, CU_HI)
    back.set(7, 11, TX_BR)
    back.set(8, 11, TX_BR)

    # BOTTOM: Base gelo com ranhuras de drenagem
    bottom = base_lab()
    bottom.rect(3, 3, 12, 12, LB_MD)
    for gx in (5, 8, 11):
        bottom.vline(gx, 4, 11, LB_DK)

    return {
        "weed_ex_fabricator/front.png": make_front(False),
        "weed_ex_fabricator/front_active.png": make_front(True),
        "weed_ex_fabricator/top.png": top,
        "weed_ex_fabricator/side.png": side,
        "weed_ex_fabricator/back.png": back,
        "weed_ex_fabricator/bottom.png": bottom,
    }


# ============================================================================
# 6. GRIN GRINDER — Ferro Fundido Escuro + Aço Forjado + Ouro/Âmbar Pesado
# ============================================================================
def build_grin_grinder() -> Dict[str, Canvas]:
    FE_HI = hx("#52575E")
    FE_LT = hx("#393D43")
    FE_MD = hx("#282B30")
    FE_SH = hx("#1B1D21")
    FE_DK = hx("#0D0F12")

    ST_HI = hx("#9DA5B0")
    ST_MD = hx("#6E7580")
    ST_DK = hx("#444952")

    AU_HI = hx("#FFE578")
    AU_MD = hx("#D99C24")
    AU_SH = hx("#996512")
    AU_DK = hx("#5C3908")

    def base_cast_iron() -> Canvas:
        c = Canvas(16, 16, FE_MD)
        # Textura granulada pesada de ferro fundido
        for y in range(16):
            for x in range(16):
                if (x * 7 + y * 13) % 9 == 0:
                    c.set(x, y, FE_LT)
                elif (x * 5 + y * 11) % 7 == 0:
                    c.set(x, y, FE_SH)
        c.box(0, 0, 15, 15, FE_DK)
        # Cantoneiras chanfradas grossas em aco forjado nos 4 cantos
        for cx, cy in ((0, 0), (13, 0), (0, 13), (13, 13)):
            c.rect(cx, cy, cx + 2, cy + 2, ST_MD)
            c.set(cx, cy, ST_HI)
            c.set(cx + 2, cy + 2, ST_DK)
            c.set(cx + 1, cy + 1, FE_DK)  # parafuso pesado rebaixado
        # Bevel interno pesado
        c.hline(3, 12, 1, FE_HI)
        c.vline(1, 3, 12, FE_HI)
        c.hline(3, 12, 14, FE_DK)
        c.vline(14, 3, 12, FE_DK)
        return c

    def make_front(frame: Optional[int]) -> Canvas:
        c = base_cast_iron()
        # Faixa ambar/ouro pesada no topo (y=2)
        c.hline(3, 12, 2, AU_MD)
        c.hline(4, 11, 2, AU_HI if frame is not None else AU_MD)
        c.set(3, 2, AU_SH)
        c.set(12, 2, AU_SH)

        # Grande cavidade de moagem (x=2..13, y=4..11)
        c.bevel_box(2, 4, 13, 11, FE_DK, ST_MD)
        c.rect(3, 5, 12, 10, FE_DK)

        # Dois rolos dentados metalicos/dourados giratorios (superior y=5..7, inferior y=8..10)
        shift = 0 if frame is None else frame
        for x in range(3, 13):
            # Rolo superior (move para a direita com shift)
            p_top = (x + shift) % 4
            if p_top == 0:
                c.set(x, 5, AU_HI)
                c.set(x, 6, AU_MD)
                c.set(x, 7, AU_HI)  # dente saliente para baixo
            elif p_top == 1:
                c.set(x, 5, ST_HI)
                c.set(x, 6, ST_MD)
                c.set(x, 7, FE_DK)
            elif p_top == 2:
                c.set(x, 5, AU_MD)
                c.set(x, 6, AU_SH)
                c.set(x, 7, AU_MD)  # dente
            else:
                c.set(x, 5, ST_DK)
                c.set(x, 6, FE_LT)
                c.set(x, 7, FE_DK)

            # Rolo inferior (move para a esquerda com shift -> efeito convergente!)
            p_bot = (x - shift) % 4
            if p_bot == 0:
                c.set(x, 8, AU_HI)  # dente saliente para cima
                c.set(x, 9, AU_MD)
                c.set(x, 10, AU_SH)
            elif p_bot == 1:
                c.set(x, 8, FE_DK)
                c.set(x, 9, ST_MD)
                c.set(x, 10, ST_DK)
            elif p_bot == 2:
                c.set(x, 8, AU_MD)
                c.set(x, 9, AU_SH)
                c.set(x, 10, AU_DK)
            else:
                c.set(x, 8, FE_DK)
                c.set(x, 9, FE_LT)
                c.set(x, 10, FE_SH)

        # Faiscas/po dourado sendo moido no centro quando ativo
        if frame is not None:
            spark_x = 4 + (frame * 3) % 8
            c.set(spark_x, 7, hx("#FFF8C4"))
            c.set(12 - (spark_x - 3), 8, AU_HI)

        # Calha de descarga de aco forjado embaixo (y=13..14)
        c.rect(4, 13, 11, 14, ST_DK)
        c.hline(4, 11, 13, ST_HI)
        c.hline(5, 10, 14, FE_DK)
        # Luz piloto ambar
        c.set(13, 12, AU_HI if frame is not None else AU_DK)
        return c

    # TOP: Funil / calha metalica escura afunilada com filete ouro
    top = base_cast_iron()
    top.bevel_box(2, 2, 13, 13, AU_MD, AU_DK)
    top.bevel_box(3, 3, 12, 12, ST_DK, ST_HI)
    top.rect(4, 4, 11, 11, FE_SH)
    top.bevel_box(5, 5, 10, 10, FE_DK, FE_LT)
    top.rect(6, 6, 9, 9, FE_DK)
    # Brilho sutil dos dentes la no fundo do funil
    top.set(7, 7, AU_SH)
    top.set(8, 8, AU_SH)

    # SIDE: Grande engrenagem / volante mecanico pesado
    side = base_cast_iron()
    # Dentes externos da engrenagem
    for tx, ty in (
        (7, 2), (8, 2), (7, 13), (8, 13),
        (2, 7), (2, 8), (13, 7), (13, 8),
        (4, 4), (11, 4), (4, 11), (11, 11),
    ):
        side.set(tx, ty, ST_HI)
    # Aro da engrenagem em aco forjado
    side.rect(4, 4, 11, 11, ST_MD)
    side.hline(5, 10, 3, ST_HI)
    side.hline(5, 10, 12, ST_DK)
    side.vline(3, 5, 10, ST_HI)
    side.vline(12, 5, 10, ST_DK)
    # Recorte interno escuro + raios
    side.rect(5, 5, 10, 10, FE_DK)
    side.hline(5, 10, 7, ST_MD)
    side.hline(5, 10, 8, ST_DK)
    side.vline(7, 5, 10, ST_MD)
    side.vline(8, 5, 10, ST_DK)
    # Eixo central dourado pesado
    side.rect(6, 6, 9, 9, AU_MD)
    side.set(6, 6, AU_HI)
    side.set(9, 9, AU_DK)
    side.rect(7, 7, 8, 8, FE_DK)
    side.set(7, 7, AU_HI)

    # BACK: Placa blindada com nervuras verticais pesadas
    back = base_cast_iron()
    for gx in (4, 7, 10):
        back.vline(gx, 3, 12, ST_MD)
        back.vline(gx + 1, 3, 12, FE_DK)
    back.rect(6, 6, 9, 9, AU_SH)
    back.hline(6, 9, 6, AU_HI)

    # BOTTOM: Base macica de ferro fundido
    bottom = base_cast_iron()
    bottom.rect(3, 3, 12, 12, FE_SH)
    bottom.bevel_box(5, 5, 10, 10, FE_DK, FE_HI)

    return {
        "grin_grinder_front.png": make_front(None),
        "grin_grinder_front_active.png": stack_frames([make_front(0), make_front(1), make_front(2), make_front(3)]),
        "grin_grinder_top.png": top,
        "grin_grinder_side.png": side,
        "grin_grinder_back.png": back,
        "grin_grinder_bottom.png": bottom,
    }


# ============================================================================
# CONTACT SHEET 8x NEAREST-NEIGHBOR (PREVIEW COMPARATIVO)
# ============================================================================
FONT_3X5: Dict[str, List[str]] = {
    "A": [".#.", "#.#", "###", "#.#", "#.#"],
    "B": ["##.", "#.#", "##.", "#.#", "##."],
    "C": [".##", "#..", "#..", "#..", ".##"],
    "D": ["##.", "#.#", "#.#", "#.#", "##."],
    "E": ["###", "#..", "##.", "#..", "###"],
    "F": ["###", "#..", "##.", "#..", "#.."],
    "G": [".##", "#..", "#.#", "#.#", ".##"],
    "H": ["#.#", "#.#", "###", "#.#", "#.#"],
    "I": ["###", ".#.", ".#.", ".#.", "###"],
    "K": ["#.#", "#.#", "##.", "#.#", "#.#"],
    "L": ["#..", "#..", "#..", "#..", "###"],
    "M": ["#.#", "###", "###", "#.#", "#.#"],
    "N": ["###", "#.#", "#.#", "#.#", "#.#"],
    "O": [".#.", "#.#", "#.#", "#.#", ".#."],
    "P": ["##.", "#.#", "##.", "#..", "#.."],
    "R": ["##.", "#.#", "##.", "#.#", "#.#"],
    "S": [".##", "#..", ".#.", "..#", "##."],
    "T": ["###", ".#.", ".#.", ".#.", ".#."],
    "U": ["#.#", "#.#", "#.#", "#.#", "###"],
    "V": ["#.#", "#.#", "#.#", "#.#", ".#."],
    "W": ["#.#", "#.#", "###", "###", "#.#"],
    "X": ["#.#", "#.#", ".#.", "#.#", "#.#"],
    "Y": ["#.#", "#.#", ".#.", ".#.", ".#."],
    "0": ["###", "#.#", "#.#", "#.#", "###"],
    "1": [".#.", "##.", ".#.", ".#.", "###"],
    "2": ["##.", "..#", ".#.", "#..", "###"],
    "3": ["##.", "..#", ".#.", "..#", "##."],
    "4": ["#.#", "#.#", "###", "..#", "..#"],
    "-": ["...", "...", "###", "...", "..."],
    "_": ["...", "...", "...", "...", "###"],
    " ": ["...", "...", "...", "...", "..."],
}


def draw_text(canvas: Canvas, x: int, y: int, text: str, color: RGBA, scale: int = 2) -> None:
    cx = x
    for ch in text.upper():
        glyph = FONT_3X5.get(ch, FONT_3X5[" "])
        for gy, row in enumerate(glyph):
            for gx, bit in enumerate(row):
                if bit == "#":
                    canvas.rect(cx + gx * scale, y + gy * scale, cx + (gx + 1) * scale - 1, y + (gy + 1) * scale - 1, color)
        cx += 4 * scale


def crop_frame(img: Canvas, frame_idx: int) -> Canvas:
    out = Canvas(16, 16)
    y0 = frame_idx * 16
    for y in range(16):
        out.px[y] = img.px[y0 + y][:]
    return out


def generate_contact_sheet(all_machines: List[Tuple[str, Dict[str, Canvas], str]]) -> Path:
    scale = 8
    tile = 16 * scale  # 128
    pad = 16
    label_h = 24
    col_header_h = 26
    cols = ["FRONT", "ACTIVE", "TOP", "SIDE", "BACK", "BOTTOM"]

    width = pad + 210 + len(cols) * (tile + pad)
    height = pad + col_header_h + len(all_machines) * (tile + pad + 8)

    sheet = Canvas(width, height, hx("#181B20"))

    # Cabecalhos de coluna
    for ci, cname in enumerate(cols):
        cx = pad + 210 + ci * (tile + pad)
        draw_text(sheet, cx + 8, pad + 4, cname, hx("#D8E2EC"), scale=2)

    # Linhas por maquina
    for ri, (title, tex_map, prefix) in enumerate(all_machines):
        ry = pad + col_header_h + ri * (tile + pad + 8)
        sheet.hline(pad, width - pad, ry - 6, hx("#2B313B"))
        draw_text(sheet, pad, ry + 52, title, hx("#F2F6FA"), scale=2)

        keys = [
            f"{prefix}front.png",
            f"{prefix}front_active.png",
            f"{prefix}top.png",
            f"{prefix}side.png",
            f"{prefix}back.png",
            f"{prefix}bottom.png",
        ]
        for ci, k in enumerate(keys):
            cx = pad + 210 + ci * (tile + pad)
            if k in tex_map:
                src = tex_map[k]
                frame0 = crop_frame(src, 0) if src.h > 16 else src
                scaled = frame0.scale_nearest(scale)
                sheet.box(cx - 1, ry - 1, cx + tile, ry + tile, hx("#4A5362"))
                sheet.paste(scaled, cx, ry)
                if src.h > 16:
                    nframes = src.h // 16
                    draw_text(sheet, cx + 4, ry + tile - 14, f"{nframes}F", hx("#FFE578"), scale=2)
            else:
                sheet.rect(cx, ry, cx + tile - 1, ry + tile - 1, hx("#22262E"))
                draw_text(sheet, cx + 22, ry + 56, "USES SIDE", hx("#707A8A"), scale=2)

    sheet.save_png(PREVIEW_PATH)
    return PREVIEW_PATH


def main() -> None:
    builders = [
        ("ADV CROP MGR", build_advanced_crop_manager(), "advanced_crop_manager_"),
        ("AGRI MONITOR", build_agricultural_monitor(), "agricultural_monitor_"),
        ("COMPOSTER", build_electric_composter(), "electric_composter_"),
        ("BIOGAS WEED", build_biogas_weeder(), "biogas_weeder_"),
        ("WEED-EX FAB", build_weed_ex_fabricator(), "weed_ex_fabricator/"),
        ("GRIN GRINDER", build_grin_grinder(), "grin_grinder_"),
    ]

    written: List[Tuple[Path, int, int]] = []
    for _, tex_map, _ in builders:
        for rel_name, canvas in tex_map.items():
            out_path = TEX_BLOCKS / rel_name
            canvas.save_png(out_path)
            written.append((out_path, canvas.w, canvas.h))

    preview = generate_contact_sheet(builders)

    print(f"Backend PNG: {'Pillow (PIL)' if HAS_PIL else 'Stdlib zlib/struct RGBA 8-bit'}")
    print(f"Total de texturas geradas: {len(written)}")
    for p, w, h in written:
        print(f"  OK {p.relative_to(ROOT)} ({w}x{h})")
    print(f"Contact sheet salvo em: {preview}")


if __name__ == "__main__":
    main()
