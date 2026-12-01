"""Gera as texturas 16x16 RGBA (8-bit) do bloco steel_girder (coluna de aco trelicada)."""
import struct
import zlib
from pathlib import Path

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/cropmanager/textures/blocks"

DEEP = (0x1C, 0x22, 0x26, 255)
EDGE = (0x46, 0x50, 0x56, 255)
STEEL = (0x70, 0x7A, 0x80, 255)
MID = (0x5B, 0x65, 0x6B, 255)
LIGHT = (0xB0, 0xB8, 0xBC, 255)
CLEAR = (0, 0, 0, 0)


def write_png(path, pixels):
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in pixels)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.write_bytes(png)


def side():
    px = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        # montantes verticais de 3px nas bordas
        for x, c in zip((0, 1, 2), (DEEP, LIGHT, STEEL)):
            px[y][x] = c
        for x, c in zip((13, 14, 15), (STEEL, EDGE, DEEP)):
            px[y][15 - (15 - x)] = c
        # diagonais cruzadas (X) entre os montantes
        d = 3 + round(y * 9 / 15)
        for x in (d, d + 1):
            if 3 <= x <= 12:
                px[y][x] = MID
        m = 12 - round(y * 9 / 15)
        for x in (m, m - 1):
            if 3 <= x <= 12 and px[y][x] == CLEAR:
                px[y][x] = EDGE
    # travessas de topo e base (encaixam ao empilhar)
    for x in range(3, 13):
        px[0][x] = STEEL
        px[1][x] = EDGE
        px[14][x] = STEEL
        px[15][x] = DEEP
    return px


def cap():
    px = [[CLEAR] * 16 for _ in range(16)]
    for i in range(16):
        for y, x in ((0, i), (15, i), (i, 0), (i, 15)):
            px[y][x] = DEEP
        for y, x in ((1, i), (14, i), (i, 1), (i, 14)):
            if 1 <= i <= 14:
                px[y][x] = STEEL
    return px


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    write_png(OUT / "steel_girder.png", side())
    write_png(OUT / "steel_girder_top.png", cap())
    print("ok")
