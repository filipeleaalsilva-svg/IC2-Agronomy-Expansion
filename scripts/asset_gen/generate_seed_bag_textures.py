#!/usr/bin/env python3
"""Generate 16x16 8-bit RGBA seed bag textures and 1.12.2 Forge item JSON models
for all 18 crops in CropRegistry.ALL.
"""

import json
import os
import struct
import zlib

ROOT_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TEX_DIR = os.path.join(
    ROOT_DIR, "src", "main", "resources", "assets", "cropmanager", "textures", "items"
)
MODEL_DIR = os.path.join(
    ROOT_DIR, "src", "main", "resources", "assets", "cropmanager", "models", "item"
)

# 16x16 IC2-compatible seed pouch base silhouette
# Legend:
#   . = transparent
#   O = dark outline
#   H = pouch highlight
#   M = pouch midtone
#   D = pouch shadow
#   # = collar tie/cord
BASE_POUCH = [
    "................",
    "....OOOOOOOO....",
    "...OHMMMMMMDO...",
    "....O######O....",
    "...OHMMMMMMDO...",
    "..OHHMMMMMMMDO..",
    "..OHMMMMMMMMDO..",
    "..OHMMMMMMMMDO..",
    "..OHMMMMMMMDDO..",
    "..OHMMMMMMMDDO..",
    "..OMMMMMMMMDDO..",
    "..OMMMMMMMMDDO..",
    "..ODMMMMMMDDDO..",
    "...ODDDDDDDDO...",
    "....OOOOOOOO....",
    "................",
]

# 16x16 emblem overlays (placed on top of BASE_POUCH)
# Legend:
#   . = keep base pixel
#   E = emblem primary
#   G = emblem highlight / glow
#   S = emblem shadow / dark accent
EMBLEMS = {
    # 1. grinbloom: spore dot / toxic cap cluster
    "grinbloom": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "......GGGG......",
        ".....GEEEEG.....",
        ".....EESSEE.....",
        "....SEEEEEES....",
        "......S..S......",
        "....G......G....",
        "......S..S......",
        "................",
        "................",
        "................",
        "................",
    ],
    # 2. bioreed: reed stalk emblem
    "bioreed": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        "......GEEG......",
        ".....S.EE.G.....",
        ".......EE.......",
        "......GEE.S.....",
        ".......EE.......",
        ".......SS.......",
        "................",
        "................",
        "................",
        "................",
    ],
    # 3. nitrobulb: glowing bulb emblem
    "nitrobulb": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "......GGGG......",
        ".....GEEEEG.....",
        ".....EEGGEE.....",
        ".....EEEEEE.....",
        "......SSSS......",
        "......EEEE......",
        ".......SS.......",
        "................",
        "................",
        "................",
        "................",
    ],
    # 4. lazuli_bloom: crystal petal
    "lazuli_bloom": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        ".....GEEEEG.....",
        "....GEEGGEEG....",
        ".....SEEEES.....",
        "......SEES......",
        ".......SS.......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 5. irid_moss: iridescent diamond
    "irid_moss": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        "......GEEG......",
        ".....GEGGEG.....",
        ".....SEEEES.....",
        "......SEES......",
        ".......SS.......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 6. radbloom: radiation trefoil
    "radbloom": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "....GG....GG....",
        "....EEE..EEE....",
        "......SSSS......",
        "......SGGS......",
        "......EEEE......",
        ".....GEEEEG.....",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 7. glowbloom: sun/star emblem
    "glowbloom": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        "....G..EE..G....",
        ".....GEEEEG.....",
        "....GEEGGEEG....",
        ".....GEEEEG.....",
        "....G..EE..G....",
        ".......SS.......",
        "................",
        "................",
        "................",
        "................",
    ],
    # 8. quartzreed: prism shard
    "quartzreed": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        "......GEEG......",
        "......EGEE......",
        ".....SEEEES.....",
        ".....SEEEES.....",
        "......SSSS......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 9. lithivine: vine/crystal
    "lithivine": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "......GG.G......",
        ".....GEEGEE.....",
        "......SEES......",
        ".....G.EE.S.....",
        "......EEEE......",
        ".......SS.......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 10. sulfurbud: bud/powder
    "sulfurbud": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        "......GEEG......",
        ".....GEEEEG.....",
        ".....SEEEES.....",
        "....S.SSSS.S....",
        "......G..G......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 11. resincane: resin droplet
    "resincane": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        "......GEEG......",
        ".....GEGGEE.....",
        ".....EEEEEE.....",
        ".....SEEEES.....",
        "......SSSS......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 12. cryolotus: snowflake lotus
    "cryolotus": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "....G..GG..G....",
        ".....G.EE.G.....",
        "....GEEGGEEG....",
        ".....S.EE.S.....",
        "....S..SS..S....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 13. cupric_moss: oxidized copper moss clump
    "cupric_moss": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "......G..G......",
        ".....GEEEEG.....",
        "....GEEGGEEG....",
        "....SEEEEEES....",
        ".....SSSSSS.....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 14. stannum_herb: herb leaf
    "stannum_herb": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GGG......",
        "......GEEEG.....",
        ".....GEEGG......",
        ".....SEEES......",
        "......SS........",
        ".....S..........",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 15. voltreed: lightning/red spark
    "voltreed": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GGG......",
        "......GEE.......",
        ".....GEEEEG.....",
        ".......EES......",
        "......EES.......",
        ".....SS.........",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 16. weed_crop: weed sprout
    "weed_crop": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "....GG....GG....",
        ".....EG..GE.....",
        "......EEEE......",
        ".......SS.......",
        "......S..S......",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 17. osmium: metallic ingot/shard
    "osmium": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "......GGGG......",
        ".....GEEEEG.....",
        "....GEEGGEEG....",
        "....SEEEEEES....",
        ".....SSSSSS.....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    # 18. starmetal: 4-point star
    "starmetal": [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......GG.......",
        ".......EE.......",
        "....GEEGGEEG....",
        ".......EE.......",
        ".......SS.......",
        "....S......S....",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
}

# RGBA palettes per crop ID (matching CropRegistry.ALL order)
PALETTES = {
    "grinbloom": {
        "O": (26, 14, 34, 255),
        "H": (148, 72, 184, 255),
        "M": (106, 44, 138, 255),
        "D": (70, 26, 94, 255),
        "#": (176, 232, 62, 255),
        "G": (205, 255, 90, 255),
        "E": (132, 235, 42, 255),
        "S": (58, 128, 22, 255),
    },
    "bioreed": {
        "O": (18, 34, 22, 255),
        "H": (122, 168, 108, 255),
        "M": (86, 132, 76, 255),
        "D": (54, 92, 48, 255),
        "#": (196, 178, 112, 255),
        "G": (186, 240, 144, 255),
        "E": (118, 204, 82, 255),
        "S": (44, 102, 40, 255),
    },
    "nitrobulb": {
        "O": (42, 18, 10, 255),
        "H": (230, 134, 52, 255),
        "M": (188, 88, 28, 255),
        "D": (132, 50, 16, 255),
        "#": (90, 48, 36, 255),
        "G": (255, 244, 138, 255),
        "E": (255, 174, 42, 255),
        "S": (148, 42, 18, 255),
    },
    "lazuli_bloom": {
        "O": (12, 20, 48, 255),
        "H": (72, 118, 214, 255),
        "M": (44, 78, 174, 255),
        "D": (26, 48, 124, 255),
        "#": (212, 184, 96, 255),
        "G": (172, 228, 255, 255),
        "E": (82, 158, 255, 255),
        "S": (24, 56, 148, 255),
    },
    "irid_moss": {
        "O": (42, 44, 56, 255),
        "H": (236, 240, 248, 255),
        "M": (198, 204, 218, 255),
        "D": (144, 152, 172, 255),
        "#": (134, 188, 204, 255),
        "G": (255, 255, 255, 255),
        "E": (164, 236, 224, 255),
        "S": (146, 114, 198, 255),
    },
    "radbloom": {
        "O": (16, 22, 20, 255),
        "H": (72, 84, 88, 255),
        "M": (48, 58, 62, 255),
        "D": (30, 36, 40, 255),
        "#": (124, 236, 68, 255),
        "G": (190, 255, 112, 255),
        "E": (92, 235, 48, 255),
        "S": (22, 30, 24, 255),
    },
    "glowbloom": {
        "O": (48, 30, 12, 255),
        "H": (244, 204, 84, 255),
        "M": (208, 152, 46, 255),
        "D": (152, 98, 24, 255),
        "#": (164, 92, 44, 255),
        "G": (255, 255, 196, 255),
        "E": (255, 224, 82, 255),
        "S": (176, 104, 24, 255),
    },
    "quartzreed": {
        "O": (54, 46, 44, 255),
        "H": (246, 240, 230, 255),
        "M": (220, 208, 194, 255),
        "D": (176, 162, 148, 255),
        "#": (182, 134, 112, 255),
        "G": (255, 255, 255, 255),
        "E": (214, 236, 244, 255),
        "S": (142, 152, 168, 255),
    },
    "lithivine": {
        "O": (38, 18, 36, 255),
        "H": (212, 136, 178, 255),
        "M": (168, 88, 136, 255),
        "D": (118, 52, 94, 255),
        "#": (206, 212, 224, 255),
        "G": (255, 216, 240, 255),
        "E": (236, 122, 184, 255),
        "S": (124, 134, 152, 255),
    },
    "sulfurbud": {
        "O": (44, 38, 12, 255),
        "H": (248, 236, 98, 255),
        "M": (218, 196, 48, 255),
        "D": (164, 138, 24, 255),
        "#": (116, 92, 42, 255),
        "G": (255, 255, 186, 255),
        "E": (250, 224, 52, 255),
        "S": (132, 104, 18, 255),
    },
    "resincane": {
        "O": (44, 24, 10, 255),
        "H": (228, 162, 72, 255),
        "M": (186, 116, 36, 255),
        "D": (134, 76, 18, 255),
        "#": (108, 68, 34, 255),
        "G": (255, 228, 134, 255),
        "E": (236, 148, 34, 255),
        "S": (128, 64, 12, 255),
    },
    "cryolotus": {
        "O": (16, 38, 54, 255),
        "H": (152, 234, 252, 255),
        "M": (88, 192, 228, 255),
        "D": (48, 136, 182, 255),
        "#": (232, 248, 255, 255),
        "G": (255, 255, 255, 255),
        "E": (176, 242, 255, 255),
        "S": (64, 154, 206, 255),
    },
    "cupric_moss": {
        "O": (32, 26, 22, 255),
        "H": (214, 128, 76, 255),
        "M": (172, 92, 52, 255),
        "D": (120, 58, 32, 255),
        "#": (82, 184, 158, 255),
        "G": (146, 236, 204, 255),
        "E": (74, 184, 148, 255),
        "S": (38, 108, 92, 255),
    },
    "stannum_herb": {
        "O": (28, 36, 36, 255),
        "H": (198, 214, 212, 255),
        "M": (152, 170, 170, 255),
        "D": (104, 122, 124, 255),
        "#": (118, 212, 168, 255),
        "G": (194, 255, 222, 255),
        "E": (104, 214, 162, 255),
        "S": (44, 126, 88, 255),
    },
    "voltreed": {
        "O": (40, 12, 14, 255),
        "H": (208, 62, 66, 255),
        "M": (162, 34, 38, 255),
        "D": (108, 18, 22, 255),
        "#": (236, 198, 76, 255),
        "G": (255, 240, 138, 255),
        "E": (255, 76, 62, 255),
        "S": (128, 18, 18, 255),
    },
    "weed_crop": {
        "O": (20, 26, 14, 255),
        "H": (108, 124, 66, 255),
        "M": (78, 92, 44, 255),
        "D": (50, 62, 26, 255),
        "#": (132, 108, 72, 255),
        "G": (158, 188, 78, 255),
        "E": (104, 138, 46, 255),
        "S": (48, 68, 22, 255),
    },
    "osmium": {
        "O": (18, 26, 38, 255),
        "H": (146, 182, 218, 255),
        "M": (102, 138, 178, 255),
        "D": (64, 94, 132, 255),
        "#": (196, 224, 248, 255),
        "G": (232, 246, 255, 255),
        "E": (142, 192, 238, 255),
        "S": (58, 92, 138, 255),
    },
    "starmetal": {
        "O": (10, 10, 26, 255),
        "H": (72, 74, 148, 255),
        "M": (44, 46, 106, 255),
        "D": (24, 26, 68, 255),
        "#": (196, 216, 255, 255),
        "G": (255, 255, 240, 255),
        "E": (168, 206, 255, 255),
        "S": (76, 114, 198, 255),
    },
}

CROP_IDS = list(PALETTES.keys())


def encode_png_rgba(width, height, pixels):
    """Encode raw RGBA pixels (list of rows of (r, g, b, a)) into 8-bit RGBA PNG bytes."""
    def chunk(tag, data):
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    raw_rows = bytearray()
    for row in pixels:
        raw_rows.append(0)  # filter type 0 (None)
        for r, g, b, a in row:
            raw_rows.extend((r, g, b, a))
    idat = zlib.compress(bytes(raw_rows), level=9)
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", idat)
        + chunk(b"IEND", b"")
    )


def render_sprite(crop_id):
    palette = PALETTES[crop_id]
    emblem = EMBLEMS[crop_id]
    pixels = []
    for y in range(16):
        row = []
        for x in range(16):
            ech = emblem[y][x]
            if ech != ".":
                row.append(palette[ech])
            else:
                bch = BASE_POUCH[y][x]
                if bch == ".":
                    row.append((0, 0, 0, 0))
                else:
                    row.append(palette[bch])
        pixels.append(row)
    return pixels


def verify_png_ihdr(path):
    with open(path, "rb") as f:
        data = f.read()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", f"Invalid PNG signature: {path}"
    length = struct.unpack(">I", data[8:12])[0]
    tag = data[12:16]
    assert tag == b"IHDR" and length == 13, f"Invalid IHDR in {path}"
    width, height, bit_depth, color_type, comp, filt, interlace = struct.unpack(
        ">IIBBBBB", data[16:29]
    )
    assert (width, height, bit_depth, color_type) == (16, 16, 8, 6), (
        f"Unexpected PNG format in {path}: "
        f"{width}x{height} bitDepth={bit_depth} colorType={color_type}"
    )
    return width, height, bit_depth, color_type


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    os.makedirs(MODEL_DIR, exist_ok=True)

    assert len(CROP_IDS) == 18, f"Expected 18 crops, found {len(CROP_IDS)}"

    for crop_id in CROP_IDS:
        png_path = os.path.join(TEX_DIR, f"seed_bag_{crop_id}.png")
        pixels = render_sprite(crop_id)
        png_bytes = encode_png_rgba(16, 16, pixels)
        with open(png_path, "wb") as f:
            f.write(png_bytes)

        model_path = os.path.join(MODEL_DIR, f"seed_bag_{crop_id}.json")
        model_data = {
            "parent": "item/generated",
            "textures": {
                "layer0": f"cropmanager:items/seed_bag_{crop_id}",
            },
        }
        with open(model_path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(model_data, f, indent=2)
            f.write("\n")

    # Verify all 18 PNGs and 18 JSONs
    verified_pngs = 0
    verified_jsons = 0
    for crop_id in CROP_IDS:
        png_path = os.path.join(TEX_DIR, f"seed_bag_{crop_id}.png")
        w, h, bd, ct = verify_png_ihdr(png_path)
        verified_pngs += 1

        model_path = os.path.join(MODEL_DIR, f"seed_bag_{crop_id}.json")
        with open(model_path, "r", encoding="utf-8") as f:
            parsed = json.load(f)
        assert parsed["parent"] == "item/generated", f"Bad parent in {model_path}"
        assert parsed["textures"]["layer0"] == f"cropmanager:items/seed_bag_{crop_id}", (
            f"Bad layer0 in {model_path}"
        )
        verified_jsons += 1

    print(
        f"SUCCESS: Generated and verified {verified_pngs} PNGs "
        f"(16x16, bitDepth=8, colorType=6) and {verified_jsons} item JSON models."
    )


if __name__ == "__main__":
    main()
