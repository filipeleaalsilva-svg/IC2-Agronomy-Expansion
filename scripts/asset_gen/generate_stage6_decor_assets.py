#!/usr/bin/env python3
"""Generate Stage 6 decorative greenhouse & girder assets for Crop Manager (MC 1.12.2)."""

import json
import os
import struct
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager"
TEX_BLOCKS = ASSETS / "textures" / "blocks"
BLOCKSTATES = ASSETS / "blockstates"
MODELS_BLOCK = ASSETS / "models" / "block"
MODELS_ITEM = ASSETS / "models" / "item"


def hex_rgba(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def save_rgba_16(path: Path, pixels):
    """Save a 16x16 pixel grid (list of 16 rows of 16 RGBA tuples) as 8-bit RGBA PNG."""
    path.parent.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGBA", (16, 16))
    flat = []
    for y in range(16):
        for x in range(16):
            r, g, b, a = pixels[y][x]
            flat.append((r, g, b, a))
    img.putdata(flat)
    img.convert("RGBA").save(path, format="PNG")


def save_json(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


# ---------------------------------------------------------------------------
# 1. Textures
# ---------------------------------------------------------------------------

def gen_steel_girder_textures():
    # Dark forged steel palette: #1D2125 .. #484F56
    c_darkest = hex_rgba("#1D2125")
    c_dark = hex_rgba("#252A2F")
    c_mid = hex_rgba("#31373E")
    c_light = hex_rgba("#3E454D")
    c_bevel = hex_rgba("#484F56")
    c_rivet_hi = hex_rgba("#525A63")
    c_rivet_lo = hex_rgba("#16191C")

    # Side texture: vertical forged-steel channel with horizontal collar bands & crisp rivets
    side = [[c_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            # Vertical bevels
            if x in (0, 15):
                side[y][x] = c_darkest
            elif x == 1:
                side[y][x] = c_bevel
            elif x == 14:
                side[y][x] = c_dark
            elif x in (4, 11):
                side[y][x] = c_dark
            elif x in (5, 10):
                side[y][x] = c_light
            else:
                # Subtle forged grain
                side[y][x] = c_mid if (x + y * 3) % 5 != 0 else c_dark

            # Horizontal collar bands at y=0..1, 7..8, 14..15
            if y in (0, 7, 14):
                side[y][x] = c_bevel if x not in (0, 15) else c_darkest
            elif y in (1, 8, 15):
                side[y][x] = c_dark if x not in (0, 15) else c_darkest

    # Crisp rivets on collar bands and vertical flanges
    for ry in (0, 7, 14):
        for rx in (2, 6, 9, 13):
            side[ry][rx] = c_rivet_hi
            side[ry + 1][rx] = c_rivet_lo

    for ry in (3, 5, 10, 12):
        for rx in (2, 13):
            side[ry][rx] = c_rivet_hi

    save_rgba_16(TEX_BLOCKS / "steel_girder.png", side)

    # Top texture: dark forged steel cap with beveled rim and 4 corner rivets
    top = [[c_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                top[y][x] = c_darkest
            elif x == 1 or y == 1:
                top[y][x] = c_bevel
            elif x == 14 or y == 14:
                top[y][x] = c_dark
            elif 4 <= x <= 11 and 4 <= y <= 11:
                top[y][x] = c_dark if (x + y) % 2 == 0 else c_mid
                if x in (4, 11) or y in (4, 11):
                    top[y][x] = c_darkest
            else:
                top[y][x] = c_light if (x + y) % 4 == 0 else c_mid

    for ry in (2, 13):
        for rx in (2, 13):
            top[ry][rx] = c_rivet_hi
            top[ry][rx + (1 if rx == 2 else -1)] = c_rivet_lo

    save_rgba_16(TEX_BLOCKS / "steel_girder_top.png", top)


def gen_timber_steel_girder_textures():
    # Brushed steel: #6E767E .. #98A0A8
    s_dark = hex_rgba("#6E767E")
    s_mid = hex_rgba("#828A92")
    s_light = hex_rgba("#98A0A8")
    s_hi = hex_rgba("#ABB3BB")
    s_rivet = hex_rgba("#4E555C")

    steel = [[s_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                steel[y][x] = s_dark
            elif x == 1 or y == 1:
                steel[y][x] = s_hi
            elif x == 14 or y == 14:
                steel[y][x] = s_dark
            else:
                # Vertical brushed metal streaks
                steel[y][x] = s_light if (x * 7 + y) % 5 == 0 else (s_dark if (x + y * 2) % 7 == 0 else s_mid)
    for ry in (2, 7, 8, 13):
        for rx in (2, 13):
            steel[ry][rx] = s_rivet
    save_rgba_16(TEX_BLOCKS / "timber_steel_girder_steel.png", steel)

    # Warm treated oak: #4A3422 .. #7A583B
    w_darkest = hex_rgba("#3B2819")
    w_dark = hex_rgba("#4A3422")
    w_mid = hex_rgba("#62462E")
    w_light = hex_rgba("#7A583B")

    wood = [[w_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if y in (0, 7, 8, 15):
                wood[y][x] = w_darkest
            elif x in (0, 15):
                wood[y][x] = w_dark
            else:
                # Wood grain pattern
                g = (x * 3 + y * 5) % 9
                if g in (0, 1):
                    wood[y][x] = w_light
                elif g in (2, 3):
                    wood[y][x] = w_dark
                else:
                    wood[y][x] = w_mid
    save_rgba_16(TEX_BLOCKS / "timber_steel_girder_wood.png", wood)


def gen_greenhouse_wall_textures():
    # 1) timber_greenhouse_wall.png: warm treated oak + copper trim
    w_darkest = hex_rgba("#3A2718")
    w_dark = hex_rgba("#4D3522")
    w_mid = hex_rgba("#65472E")
    w_light = hex_rgba("#7D5A3C")
    c_dark = hex_rgba("#8A4526")
    c_mid = hex_rgba("#B56037")
    c_light = hex_rgba("#D67E4E")

    timber_wall = [[w_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            # Top and bottom hammered copper trim bands
            if y in (0, 15):
                timber_wall[y][x] = c_dark
            elif y == 1:
                timber_wall[y][x] = c_light if x % 4 != 0 else c_mid
            elif y == 14:
                timber_wall[y][x] = c_mid if x % 4 != 0 else c_dark
            # Vertical timber plank seams
            elif x in (0, 5, 10, 15):
                timber_wall[y][x] = w_darkest
            elif x in (1, 6, 11):
                timber_wall[y][x] = w_light
            else:
                timber_wall[y][x] = w_dark if (x + y * 2) % 5 == 0 else w_mid

    # Copper rivets along top & bottom trim
    for rx in (2, 7, 13):
        timber_wall[1][rx] = c_dark
        timber_wall[14][rx] = c_light
    save_rgba_16(TEX_BLOCKS / "timber_greenhouse_wall.png", timber_wall)

    # 2) reinforced_greenhouse_wall.png: dark riveted IC2 blast-alloy plates
    a_darkest = hex_rgba("#16191D")
    a_dark = hex_rgba("#22272D")
    a_mid = hex_rgba("#2F353D")
    a_light = hex_rgba("#3D454F")
    a_bevel = hex_rgba("#4D5662")
    a_rivet = hex_rgba("#6A7482")

    reinf_wall = [[a_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if y in (0, 8, 15) or x in (0, 8, 15):
                reinf_wall[y][x] = a_darkest
            elif y in (1, 9) or x in (1, 9):
                reinf_wall[y][x] = a_bevel
            elif y in (7, 14) or x in (7, 14):
                reinf_wall[y][x] = a_dark
            else:
                reinf_wall[y][x] = a_light if (x + y) % 6 == 0 else a_mid

    # Corner rivets on all 4 armor plates
    for py in (2, 6, 10, 13):
        for px in (2, 6, 10, 13):
            reinf_wall[py][px] = a_rivet
    save_rgba_16(TEX_BLOCKS / "reinforced_greenhouse_wall.png", reinf_wall)


def gen_greenhouse_frame_textures():
    """Retexture all 3 greenhouse_frame PNGs with crisp 2px borders, corner gussets/rivets,
    clean 2px horizontal/vertical cross-muntins (no jagged diagonals), and alpha=0 cutouts.
    """
    transparent = (0, 0, 0, 0)

    def build_frame(c_outer, c_hi, c_mid, c_lo, c_gusset, c_rivet, c_muntin_hi, c_muntin_lo):
        grid = [[transparent for _ in range(16)] for _ in range(16)]
        for y in range(16):
            for x in range(16):
                on_outer_edge = x in (0, 15) or y in (0, 15)
                on_inner_border = x in (1, 14) or y in (1, 14)
                in_border = on_outer_edge or on_inner_border
                on_muntin = x in (7, 8) or y in (7, 8)

                if on_outer_edge:
                    if x == 0 or y == 0:
                        grid[y][x] = c_hi
                    else:
                        grid[y][x] = c_outer
                elif on_inner_border:
                    if x == 1 or y == 1:
                        grid[y][x] = c_mid
                    else:
                        grid[y][x] = c_lo
                elif on_muntin:
                    if x == 7 or y == 7:
                        grid[y][x] = c_muntin_hi
                    else:
                        grid[y][x] = c_muntin_lo

                # Sharp 3x3 corner gussets (clean orthogonal L-brackets, no noisy stairs)
                if not in_border:
                    in_tl = x in (2, 3) and y in (2, 3) and not (x == 3 and y == 3)
                    in_tr = x in (12, 13) and y in (2, 3) and not (x == 12 and y == 3)
                    in_bl = x in (2, 3) and y in (12, 13) and not (x == 3 and y == 12)
                    in_br = x in (12, 13) and y in (12, 13) and not (x == 12 and y == 12)
                    if in_tl or in_tr or in_bl or in_br:
                        grid[y][x] = c_gusset

        # Crisp corner rivets & center cross-muntin rivets
        for ry in (1, 14):
            for rx in (1, 14):
                grid[ry][rx] = c_rivet
        for ry in (7, 8):
            for rx in (7, 8):
                grid[ry][rx] = c_rivet if (rx == 7 and ry == 7) else c_muntin_lo

        return grid

    # 1) Standard greenhouse_frame.png (clean brushed steel)
    save_rgba_16(
        TEX_BLOCKS / "greenhouse_frame.png",
        build_frame(
            c_outer=hex_rgba("#4E565E"),
            c_hi=hex_rgba("#9AA4AE"),
            c_mid=hex_rgba("#7B848E"),
            c_lo=hex_rgba("#5E6770"),
            c_gusset=hex_rgba("#68717A"),
            c_rivet=hex_rgba("#BCC5CE"),
            c_muntin_hi=hex_rgba("#87909A"),
            c_muntin_lo=hex_rgba("#5B646D"),
        ),
    )

    # 2) timber_greenhouse_frame.png (warm treated oak + hammered copper gussets/rivets)
    save_rgba_16(
        TEX_BLOCKS / "timber_greenhouse_frame.png",
        build_frame(
            c_outer=hex_rgba("#3D2A1A"),
            c_hi=hex_rgba("#7D5B3E"),
            c_mid=hex_rgba("#64472F"),
            c_lo=hex_rgba("#4B3422"),
            c_gusset=hex_rgba("#B56037"),
            c_rivet=hex_rgba("#D88454"),
            c_muntin_hi=hex_rgba("#735338"),
            c_muntin_lo=hex_rgba("#4C3523"),
        ),
    )

    # 3) reinforced_greenhouse_frame.png (dark IC2 blast-alloy + bright alloy rivets)
    save_rgba_16(
        TEX_BLOCKS / "reinforced_greenhouse_frame.png",
        build_frame(
            c_outer=hex_rgba("#16191D"),
            c_hi=hex_rgba("#48515C"),
            c_mid=hex_rgba("#323941"),
            c_lo=hex_rgba("#23282E"),
            c_gusset=hex_rgba("#3B434D"),
            c_rivet=hex_rgba("#7A8594"),
            c_muntin_hi=hex_rgba("#3E4650"),
            c_muntin_lo=hex_rgba("#22272D"),
        ),
    )


# ---------------------------------------------------------------------------
# 2. Models & Blockstates
# ---------------------------------------------------------------------------

def box(frm, to, faces):
    return {"from": frm, "to": to, "faces": faces}


def all_faces(tex, cull=False):
    f = {}
    for d in ("north", "south", "east", "west", "up", "down"):
        entry = {"texture": tex}
        if cull:
            entry["cullface"] = d
        f[d] = entry
    return f


def gen_steel_girder_model():
    # True 3D open lattice column inside [4..12, 0..16, 4..12] with collar bands [3.5..12.5]
    elements = [
        # 4 solid 2x16x2 corner posts
        box([4, 0, 4], [6, 16, 6], all_faces("#side")),
        box([10, 0, 4], [12, 16, 6], all_faces("#side")),
        box([4, 0, 10], [6, 16, 12], all_faces("#side")),
        box([10, 0, 10], [12, 16, 12], all_faces("#side")),
        # 3 riveted horizontal collar bands ([3.5..12.5])
        box([3.5, 0, 3.5], [12.5, 1.5, 12.5], {
            "north": {"texture": "#side"}, "south": {"texture": "#side"},
            "east": {"texture": "#side"}, "west": {"texture": "#side"},
            "up": {"texture": "#cap"}, "down": {"texture": "#cap", "cullface": "down"},
        }),
        box([3.5, 7.25, 3.5], [12.5, 8.75, 12.5], {
            "north": {"texture": "#side"}, "south": {"texture": "#side"},
            "east": {"texture": "#side"}, "west": {"texture": "#side"},
            "up": {"texture": "#cap"}, "down": {"texture": "#cap"},
        }),
        box([3.5, 14.5, 3.5], [12.5, 16, 12.5], {
            "north": {"texture": "#side"}, "south": {"texture": "#side"},
            "east": {"texture": "#side"}, "west": {"texture": "#side"},
            "up": {"texture": "#cap", "cullface": "up"}, "down": {"texture": "#cap"},
        }),
        # Recessed 3D inner steel cross-ties (horizontal & stepped lattice braces inside [5.0..11.0])
        box([5.5, 3.75, 4.75], [10.5, 4.75, 5.5], all_faces("#side")),
        box([5.5, 3.75, 10.5], [10.5, 4.75, 11.25], all_faces("#side")),
        box([4.75, 3.75, 5.5], [5.5, 4.75, 10.5], all_faces("#side")),
        box([10.5, 3.75, 5.5], [11.25, 4.75, 10.5], all_faces("#side")),
        box([5.5, 11.25, 4.75], [10.5, 12.25, 5.5], all_faces("#side")),
        box([5.5, 11.25, 10.5], [10.5, 12.25, 11.25], all_faces("#side")),
        box([4.75, 11.25, 5.5], [5.5, 12.25, 10.5], all_faces("#side")),
        box([10.5, 11.25, 5.5], [11.25, 12.25, 10.5], all_faces("#side")),
        # Inner vertical core tie
        box([7.25, 1.5, 7.25], [8.75, 14.5, 8.75], all_faces("#side")),
    ]
    model = {
        "parent": "block/block",
        "ambientocclusion": False,
        "textures": {
            "particle": "cropmanager:blocks/steel_girder",
            "side": "cropmanager:blocks/steel_girder",
            "cap": "cropmanager:blocks/steel_girder_top",
        },
        "elements": elements,
    }
    save_json(MODELS_BLOCK / "steel_girder.json", model)


def gen_timber_steel_girder_assets():
    save_json(BLOCKSTATES / "timber_steel_girder.json", {
        "variants": {"normal": {"model": "cropmanager:timber_steel_girder"}}
    })

    elements = [
        # 4 brushed-steel corner posts
        box([4, 0, 4], [6, 16, 6], all_faces("#steel")),
        box([10, 0, 4], [12, 16, 6], all_faces("#steel")),
        box([4, 0, 10], [6, 16, 12], all_faces("#steel")),
        box([10, 0, 10], [12, 16, 12], all_faces("#steel")),
        # Treated-wood horizontal crossbars inside [5.5..10.5]
        box([5.5, 0.5, 5.5], [10.5, 2.0, 10.5], all_faces("#wood")),
        box([5.5, 7.25, 5.5], [10.5, 8.75, 10.5], all_faces("#wood")),
        box([5.5, 14.0, 5.5], [10.5, 15.5, 10.5], all_faces("#wood")),
        # 3D stepped inner treated-wood struts inside [5.5..10.5]
        box([6.75, 2.0, 6.75], [9.25, 14.0, 9.25], all_faces("#wood")),
        box([5.5, 3.5, 6.5], [10.5, 4.75, 9.5], all_faces("#wood")),
        box([6.5, 3.5, 5.5], [9.5, 4.75, 10.5], all_faces("#wood")),
        box([5.5, 11.25, 6.5], [10.5, 12.5, 9.5], all_faces("#wood")),
        box([6.5, 11.25, 5.5], [9.5, 12.5, 10.5], all_faces("#wood")),
    ]
    save_json(MODELS_BLOCK / "timber_steel_girder.json", {
        "parent": "block/block",
        "ambientocclusion": False,
        "textures": {
            "particle": "cropmanager:blocks/timber_steel_girder_steel",
            "steel": "cropmanager:blocks/timber_steel_girder_steel",
            "wood": "cropmanager:blocks/timber_steel_girder_wood",
        },
        "elements": elements,
    })
    save_json(MODELS_ITEM / "timber_steel_girder.json", {
        "parent": "cropmanager:block/timber_steel_girder"
    })


def gen_greenhouse_wall_variant(name: str):
    tex = f"cropmanager:blocks/{name}"
    save_json(BLOCKSTATES / f"{name}.json", {
        "multipart": [
            {"when": {"up": "true"}, "apply": {"model": f"cropmanager:{name}_post"}},
            {"when": {"north": "true"}, "apply": {"model": f"cropmanager:{name}_side", "uvlock": True}},
            {"when": {"east": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 90, "uvlock": True}},
            {"when": {"south": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 180, "uvlock": True}},
            {"when": {"west": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 270, "uvlock": True}},
        ]
    })

    textures = {"side": tex, "top": tex, "particle": tex}

    save_json(MODELS_BLOCK / f"{name}_post.json", {
        "parent": "block/block",
        "textures": textures,
        "elements": [
            {
                "from": [4, 0, 4],
                "to": [12, 16, 12],
                "faces": {
                    "down": {"texture": "#top", "cullface": "down"},
                    "up": {"texture": "#top", "cullface": "up"},
                    "north": {"texture": "#side"},
                    "south": {"texture": "#side"},
                    "west": {"texture": "#side"},
                    "east": {"texture": "#side"},
                },
            }
        ],
    })

    save_json(MODELS_BLOCK / f"{name}_side.json", {
        "parent": "block/block",
        "textures": textures,
        "elements": [
            {
                "from": [5, 0, 0],
                "to": [11, 14, 8],
                "faces": {
                    "down": {"texture": "#top", "cullface": "down"},
                    "up": {"texture": "#top"},
                    "north": {"texture": "#side", "cullface": "north"},
                    "west": {"texture": "#side"},
                    "east": {"texture": "#side"},
                },
            }
        ],
    })

    save_json(MODELS_BLOCK / f"{name}_inventory.json", {
        "parent": "block/block",
        "textures": textures,
        "display": {
            "gui": {"rotation": [30, 135, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
        },
        "elements": [
            {
                "from": [4, 0, 4],
                "to": [12, 16, 12],
                "faces": {
                    "down": {"texture": "#top"}, "up": {"texture": "#top"},
                    "north": {"texture": "#side"}, "south": {"texture": "#side"},
                    "west": {"texture": "#side"}, "east": {"texture": "#side"},
                },
            },
            {
                "from": [5, 0, 0],
                "to": [11, 13, 16],
                "faces": {
                    "down": {"texture": "#top"}, "up": {"texture": "#top"},
                    "north": {"texture": "#side"}, "south": {"texture": "#side"},
                    "west": {"texture": "#side"}, "east": {"texture": "#side"},
                },
            },
        ],
    })

    save_json(MODELS_ITEM / f"{name}.json", {
        "parent": f"cropmanager:block/{name}_inventory"
    })


# ---------------------------------------------------------------------------
# 3. Verification
# ---------------------------------------------------------------------------

def verify_png_ihdr(path: Path):
    with open(path, "rb") as f:
        sig = f.read(8)
        assert sig == b"\x89PNG\r\n\x1a\n", f"Invalid PNG signature: {path}"
        length, chunk_type = struct.unpack(">I4s", f.read(8))
        assert chunk_type == b"IHDR" and length == 13, f"Invalid IHDR: {path}"
        w, h, bit_depth, color_type = struct.unpack(">IIBB", f.read(10))
    assert (w, h, bit_depth, color_type) == (16, 16, 8, 6), (
        f"{path.name}: expected 16x16 bitDepth=8 colorType=6, got {w}x{h} bitDepth={bit_depth} colorType={color_type}"
    )
    return w, h, bit_depth, color_type


def verify_model_bounds(path: Path):
    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)
    for elem in data.get("elements", []):
        for key in ("from", "to"):
            for coord in elem[key]:
                assert 0 <= coord <= 16, f"{path.name}: coordinate {coord} out of [0..16]"


def main():
    gen_steel_girder_textures()
    gen_timber_steel_girder_textures()
    gen_greenhouse_wall_textures()
    gen_greenhouse_frame_textures()

    gen_steel_girder_model()
    gen_timber_steel_girder_assets()
    gen_greenhouse_wall_variant("timber_greenhouse_wall")
    gen_greenhouse_wall_variant("reinforced_greenhouse_wall")

    pngs = [
        TEX_BLOCKS / "steel_girder.png",
        TEX_BLOCKS / "steel_girder_top.png",
        TEX_BLOCKS / "timber_steel_girder_steel.png",
        TEX_BLOCKS / "timber_steel_girder_wood.png",
        TEX_BLOCKS / "timber_greenhouse_wall.png",
        TEX_BLOCKS / "reinforced_greenhouse_wall.png",
        TEX_BLOCKS / "greenhouse_frame.png",
        TEX_BLOCKS / "timber_greenhouse_frame.png",
        TEX_BLOCKS / "reinforced_greenhouse_frame.png",
    ]
    for p in pngs:
        w, h, bd, ct = verify_png_ihdr(p)
        print(f"PNG OK: {p.relative_to(ROOT)} -> {w}x{h} bitDepth={bd} colorType={ct}")

    models = [
        MODELS_BLOCK / "steel_girder.json",
        MODELS_BLOCK / "timber_steel_girder.json",
        MODELS_BLOCK / "timber_greenhouse_wall_post.json",
        MODELS_BLOCK / "timber_greenhouse_wall_side.json",
        MODELS_BLOCK / "timber_greenhouse_wall_inventory.json",
        MODELS_BLOCK / "reinforced_greenhouse_wall_post.json",
        MODELS_BLOCK / "reinforced_greenhouse_wall_side.json",
        MODELS_BLOCK / "reinforced_greenhouse_wall_inventory.json",
    ]
    for m in models:
        verify_model_bounds(m)
        print(f"MODEL OK: {m.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
