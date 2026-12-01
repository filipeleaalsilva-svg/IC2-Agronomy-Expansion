"""Generate the portable crop database texture and preview it alongside the authored pipe textures."""

from __future__ import annotations

import argparse
import struct
import zlib
from pathlib import Path
from typing import List, Tuple

RGBA = Tuple[int, int, int, int]
Grid = List[List[RGBA]]

ROOT = Path(__file__).resolve().parents[2]
ASSETS_TEX = ROOT / "src/main/resources/assets/cropmanager/textures"
DEFAULT_PREVIEW = Path(
    r"C:\Users\Leal\.gemini\antigravity\brain\d7c6a4bd-33fd-4075-a13e-984771844876\scratch\pipe_pda_preview.png"
)


def hex_rgba(h: str, a: int = 255) -> RGBA:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


CLEAR: RGBA = (0, 0, 0, 0)


def save_png(path: Path, grid: Grid) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    height = len(grid)
    width = len(grid[0])
    try:
        from PIL import Image  # type: ignore

        img = Image.new("RGBA", (width, height))
        flat = [px for row in grid for px in row]
        img.putdata(flat)
        img.save(path, format="PNG")
        return
    except ImportError:
        pass

    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in grid)

    def chunk(tag: bytes, data: bytes) -> bytes:
        body = tag + data
        return (
            struct.pack(">I", len(data))
            + body
            + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)
        )

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.write_bytes(png)


def make_portable_crop_database() -> Grid:
    """Sprite 16x16 RGBA do Banco de Dados Portatil (PDA Agronomico):
    - Contorno escuro de 1px em toda a silhueta
    - Antena lateral no topo direito com ponta de latao
    - Carcaca cinza-aco com faixa e ombros de cobre/latao
    - LED de status ambar brilhante no topo esquerdo
    - Tela verde-esmeralda/ciano luminosa com broto estilizado + micro-barras de dados
    - Painel inferior com D-pad metalico e botoes tateis coloridos
    - Base ergonomicamente chanfrada
    """
    out = hex_rgba("#151B22")

    steel_hi = hex_rgba("#8DA2B5")
    steel_lt = hex_rgba("#6A7E91")
    steel_mid = hex_rgba("#4B5B6B")
    steel_dk = hex_rgba("#313D49")
    panel_bg = hex_rgba("#222B35")

    copper_hi = hex_rgba("#E8AB63")
    copper_mid = hex_rgba("#BD7C3E")
    copper_dk = hex_rgba("#855223")

    ant_tip = hex_rgba("#F7D877")
    ant_rod = hex_rgba("#9CB0C2")

    led_on = hex_rgba("#4DFF88")

    scr_dk = hex_rgba("#0A2923")
    scr_bg = hex_rgba("#114238")
    scr_lt = hex_rgba("#1A5C4E")

    leaf_hi = hex_rgba("#90FFD2")
    leaf_mid = hex_rgba("#38E59E")
    leaf_dk = hex_rgba("#1FB878")
    soil_hi = hex_rgba("#F2C464")
    soil_dk = hex_rgba("#C98E38")

    data_hi = hex_rgba("#8CEBFF")
    data_mid = hex_rgba("#38BDF8")

    dpad_hi = hex_rgba("#BDD0E0")
    dpad_mid = hex_rgba("#869CAD")
    btn_amb = hex_rgba("#F5C44E")
    btn_amb_dk = hex_rgba("#9C7524")
    btn_cya = hex_rgba("#45E6E6")
    btn_cya_dk = hex_rgba("#1E8787")

    px: Grid = [[CLEAR for _ in range(16)] for _ in range(16)]

    def put(x: int, y: int, c: RGBA) -> None:
        px[y][x] = c

    # --- Antena lateral superior direita ---
    put(11, 0, out)
    put(10, 1, out)
    put(11, 1, ant_tip)
    put(12, 1, out)

    # --- Linha y=2: topo do contorno + haste da antena ---
    for x in range(3, 11):
        put(x, 2, out)
    put(11, 2, ant_rod)
    put(12, 2, out)

    # --- Linha y=3: ombro superior, LED de status e base da antena ---
    put(2, 3, out)
    put(3, 3, copper_hi)
    put(4, 3, led_on)
    for x in range(5, 10):
        put(x, 3, steel_hi if x < 8 else steel_lt)
    put(10, 3, copper_mid)
    put(11, 3, copper_hi)
    put(12, 3, copper_dk)
    put(13, 3, out)

    # --- Linhas y=4..10: corpo + tela luminosa verde-esmeralda/ciano ---
    for y in range(4, 11):
        put(2, y, out)
        put(3, y, steel_lt if y < 9 else steel_mid)
        put(12, y, steel_dk)
        put(13, y, out)
        for x in range(4, 12):
            if y == 4 or y == 10:
                put(x, y, scr_dk)
            elif x == 4 and y in (5, 6):
                put(x, y, scr_lt)
            elif x == 11:
                put(x, y, scr_dk)
            else:
                put(x, y, scr_bg)

    # Brilho sutil de retroiluminacao no canto superior esquerdo da tela
    put(4, 4, scr_lt)
    put(5, 4, scr_bg)
    put(5, 5, scr_lt)

    # Broto / folha estilizado (x=5..7, y=5..9) com 1px de respiro em x=8
    put(5, 6, leaf_mid)
    put(5, 7, leaf_dk)
    put(6, 6, leaf_hi)
    put(7, 5, leaf_hi)
    put(7, 6, leaf_mid)
    put(6, 7, leaf_mid)
    put(6, 8, leaf_dk)
    put(5, 9, soil_dk)
    put(6, 9, soil_hi)
    put(7, 9, soil_dk)

    # Micro-indicador de dados (3 barras G/G/R em ciano, x=9..10, separadas por x=8)
    put(9, 5, data_mid)
    put(10, 5, data_hi)
    put(9, 7, data_hi)
    put(10, 7, data_mid)
    put(10, 9, data_hi)

    # --- Linha y=11: faixa divisoria em cobre/latao ---
    put(2, 11, out)
    put(3, 11, copper_hi)
    for x in range(4, 7):
        put(x, 11, copper_hi)
    for x in range(7, 10):
        put(x, 11, copper_mid)
    for x in range(10, 13):
        put(x, 11, copper_dk)
    put(13, 11, out)

    # --- Linhas y=12..13: painel de controle com D-pad e botoes tateis ---
    # y=12
    put(2, 12, out)
    put(3, 12, steel_mid)
    put(4, 12, panel_bg)
    put(5, 12, dpad_hi)
    put(6, 12, panel_bg)
    put(7, 12, panel_bg)
    put(8, 12, btn_amb)
    put(9, 12, panel_bg)
    put(10, 12, btn_cya)
    put(11, 12, panel_bg)
    put(12, 12, steel_dk)
    put(13, 12, out)

    # y=13
    put(2, 13, out)
    put(3, 13, steel_dk)
    put(4, 13, dpad_mid)
    put(5, 13, dpad_hi)
    put(6, 13, dpad_mid)
    put(7, 13, panel_bg)
    put(8, 13, btn_amb_dk)
    put(9, 13, panel_bg)
    put(10, 13, btn_cya_dk)
    put(11, 13, panel_bg)
    put(12, 13, steel_dk)
    put(13, 13, out)

    # --- Linha y=14: base ergonomica chanfrada ---
    put(3, 14, out)
    put(4, 14, steel_mid)
    put(5, 14, steel_mid)
    put(6, 14, copper_mid)
    put(7, 14, copper_mid)
    put(8, 14, copper_dk)
    put(9, 14, copper_dk)
    put(10, 14, steel_dk)
    put(11, 14, steel_dk)
    put(12, 14, out)

    # --- Linha y=15: contorno inferior ---
    for x in range(4, 12):
        put(x, 15, out)

    return px


def alpha_over(fg: RGBA, bg: RGBA) -> RGBA:
    fa = fg[3] / 255.0
    if fa >= 1.0:
        return fg
    if fa <= 0.0:
        return bg
    inv = 1.0 - fa
    return (
        int(fg[0] * fa + bg[0] * inv),
        int(fg[1] * fa + bg[1] * inv),
        int(fg[2] * fa + bg[2] * inv),
        255,
    )


def build_preview(
    sprites: List[Grid], scale: int = 8, pad: int = 16
) -> Grid:
    """Monta uma tira horizontal ampliada (nearest-neighbor) sobre fundo
    xadrez neutro, mostrando cada sprite com contorno limpo para inspecao."""
    tile = 16 * scale
    w = pad + len(sprites) * (tile + pad)
    h = tile + 2 * pad
    bg_a = hex_rgba("#2B3038")
    bg_b = hex_rgba("#383E48")
    frame_c = hex_rgba("#14181E")

    canvas: Grid = [[bg_a for _ in range(w)] for _ in range(h)]
    # Fundo xadrez 8x8 para enxergar transparencia e contraste
    for y in range(h):
        for x in range(w):
            if ((x // 8) + (y // 8)) % 2 == 1:
                canvas[y][x] = bg_b

    for idx, sp in enumerate(sprites):
        ox = pad + idx * (tile + pad)
        oy = pad
        # Moldura fina 1px ao redor de cada preview
        for x in range(ox - 1, ox + tile + 1):
            canvas[oy - 1][x] = frame_c
            canvas[oy + tile][x] = frame_c
        for y in range(oy - 1, oy + tile + 1):
            canvas[y][ox - 1] = frame_c
            canvas[y][ox + tile] = frame_c

        for sy in range(16):
            for sx in range(16):
                c = sp[sy][sx]
                for dy in range(scale):
                    for dx in range(scale):
                        cy = oy + sy * scale + dy
                        cx = ox + sx * scale + dx
                        canvas[cy][cx] = alpha_over(c, canvas[cy][cx])

    return canvas


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate portable crop database art")
    parser.add_argument("--preview", type=Path, default=DEFAULT_PREVIEW)
    args = parser.parse_args()

    pda = make_portable_crop_database()
    sprites = []
    try:
        from PIL import Image
    except ImportError:
        pass  # The stdlib-only preview contains the PDA.
    else:
        for name in ("fluid_pipe.png", "fluid_pipe_collar.png"):
            with Image.open(ASSETS_TEX / "blocks" / name) as source:
                pixels = source.convert("RGBA")
                sprites.append([[pixels.getpixel((x, y)) for x in range(16)] for y in range(16)])
    sprites.append(pda)
    out_pda = ASSETS_TEX / "items/portable_crop_database.png"

    save_png(out_pda, pda)

    preview = build_preview(sprites, scale=8, pad=16)
    save_png(args.preview, preview)

    print("Generated:")
    print(f" - {out_pda}")
    print(f" - {args.preview}")


if __name__ == "__main__":
    main()
