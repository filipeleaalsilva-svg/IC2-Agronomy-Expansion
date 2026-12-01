"""Gera texturas, modelos e blockstate do Steel-Framed Greenhouse Glass (vidro conectado).

Mascara de borda omitida: L=1, R=2, U=4, D=8 (omite o quadro onde ha vizinho conectado).
Faces laterais usam um modelo "north" girado por y; a face superior usa o mesmo conjunto de texturas.
"""
import json
import struct
import zlib
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/cropmanager"
NAME = "steel_framed_greenhouse_glass"

DEEP = (0x1C, 0x22, 0x26, 255)
MID = (0x5B, 0x65, 0x6B, 255)
GLASS = (0xB8, 0xE0, 0xEC, 56)
SHINE = (0xFF, 0xFF, 0xFF, 110)
CLEAR = (0, 0, 0, 0)
L, R, U, D = 1, 2, 4, 8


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


def texture(mask):
    px = [[GLASS] * 16 for _ in range(16)]
    # brilho diagonal discreto no vidro
    for i in range(4, 9):
        px[i + 1][i + 3] = SHINE
    for y in range(16):
        for x in range(16):
            outer = ((mask & U) == 0 and y == 0) or ((mask & D) == 0 and y == 15) \
                or ((mask & L) == 0 and x == 0) or ((mask & R) == 0 and x == 15)
            inner = ((mask & U) == 0 and y == 1) or ((mask & D) == 0 and y == 14) \
                or ((mask & L) == 0 and x == 1) or ((mask & R) == 0 and x == 14)
            if outer:
                px[y][x] = DEEP
            elif inner:
                px[y][x] = MID
    return px


def model(face, tex):
    return {
        "parent": "block/block",
        "textures": {"particle": f"cropmanager:blocks/{NAME}_0", "t": f"cropmanager:blocks/{tex}"},
        "elements": [{
            "from": [0, 0, 0], "to": [16, 16, 16],
            "faces": {face: {"uv": [0, 0, 16, 16], "texture": "#t", "cullface": face}},
        }],
    }


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def main():
    tex_dir = ASSETS / "textures/blocks"
    tex_dir.mkdir(parents=True, exist_ok=True)
    multipart = []
    for m in range(16):
        write_png(tex_dir / f"{NAME}_{m}.png", texture(m))
        dump(ASSETS / f"models/block/{NAME}_side_{m}.json", model("north", f"{NAME}_{m}"))
        dump(ASSETS / f"models/block/{NAME}_top_{m}.json", model("up", f"{NAME}_{m}"))

    # (rotacao y, vizinho a esquerda, vizinho a direita) vistos de fora da face
    sides = [(0, "east", "west"), (90, "south", "north"), (180, "west", "east"), (270, "north", "south")]
    for rot, left, right in sides:
        for m in range(16):
            when = {
                "up": str(bool(m & U)).lower(), "down": str(bool(m & D)).lower(),
                left: str(bool(m & L)).lower(), right: str(bool(m & R)).lower(),
            }
            apply = {"model": f"cropmanager:{NAME}_side_{m}"}
            if rot:
                apply["y"] = rot
            multipart.append({"when": when, "apply": apply})
    # face superior: topo da textura = norte, esquerda = oeste
    for m in range(16):
        when = {
            "north": str(bool(m & U)).lower(), "south": str(bool(m & D)).lower(),
            "west": str(bool(m & L)).lower(), "east": str(bool(m & R)).lower(),
        }
        multipart.append({"when": when, "apply": {"model": f"cropmanager:{NAME}_top_{m}"}})
    # face inferior: quadro completo
    dump(ASSETS / f"models/block/{NAME}_bottom.json", model("down", f"{NAME}_0"))
    multipart.append({"apply": {"model": f"cropmanager:{NAME}_bottom"}})

    dump(ASSETS / f"blockstates/{NAME}.json", {"multipart": multipart})
    dump(ASSETS / f"models/item/{NAME}.json",
         {"parent": "block/cube_all", "textures": {"all": f"cropmanager:blocks/{NAME}_0"}})
    print("ok")



def clone_pane_and_stairs():
    """Clona modelos/blockstates do painel e escada reforçados para a variante steel_framed."""
    old, new = "reinforced_greenhouse_glass", NAME
    for sub in ("models/block", "models/item", "blockstates"):
        for src in (ASSETS / sub).glob(f"{old}_*.json"):
            if not any(k in src.name for k in ("pane", "stairs")):
                continue
            text = src.read_text(encoding="utf-8").replace(old, new)
            (ASSETS / sub / src.name.replace(old, new)).write_text(text, encoding="utf-8")
    tex = ASSETS / "textures/blocks"
    write_png(tex / f"{NAME}.png", texture(0))
    write_png(tex / f"{NAME}_pane.png", texture(0))
    edge = [[MID] * 16 for _ in range(16)]
    for i in range(16):
        edge[i][0] = edge[i][15] = DEEP
    write_png(tex / f"{NAME}_pane_top.png", edge)



if __name__ == "__main__":
    main()
    clone_pane_and_stairs()
    print("pane/stairs ok")
