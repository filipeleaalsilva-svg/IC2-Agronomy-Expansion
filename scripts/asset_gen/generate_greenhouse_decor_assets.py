#!/usr/bin/env python3
"""Generate authentic 16x16 RGBA 8-bit pixel-art textures, blockstates, and models
for Greenhouse & Decorative Architecture blocks in Crop Manager (MC 1.12.2 / IC2).

Zero third-party dependencies (pure Python stdlib struct + zlib) so it runs anywhere
and always writes canonical 8-bit RGBA (bitDepth=8, colorType=6) PNGs per docs/TEXTURE_GUIDELINES.md.
"""

import json
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager"
TEX_BLOCKS = ASSETS / "textures" / "blocks"
BLOCKSTATES = ASSETS / "blockstates"
MODELS_BLOCK = ASSETS / "models" / "block"
MODELS_ITEM = ASSETS / "models" / "item"

for d in (TEX_BLOCKS, BLOCKSTATES, MODELS_BLOCK, MODELS_ITEM):
    d.mkdir(parents=True, exist_ok=True)

PAL = {
    ".": (0, 0, 0, 0),
    # IC2 structural steel (Section 1.1)
    "0": (0x11, 0x16, 0x19, 255),
    "1": (0x1C, 0x22, 0x26, 255),
    "2": (0x2B, 0x32, 0x37, 255),
    "3": (0x46, 0x50, 0x56, 255),
    "4": (0x5B, 0x65, 0x6B, 255),
    "5": (0x70, 0x7A, 0x80, 255),
    "6": (0xB0, 0xB8, 0xBC, 255),
    "7": (0xDD, 0xE1, 0xE0, 255),
    # Glass & cyan highlights
    "b": (0x2D, 0x7E, 0xA4, 255),
    "B": (0x61, 0xB6, 0xCF, 255),
    "c": (0x1A, 0x5A, 0x6B, 255),
    "C": (0x38, 0xB6, 0xC8, 255),
    "Q": (0x8D, 0xEE, 0xF7, 255),
    # Treated wood & soil
    "k": (0x1E, 0x13, 0x0B, 255),
    "w": (0x3B, 0x24, 0x14, 255),
    "W": (0x58, 0x38, 0x20, 255),
    "m": (0x75, 0x4D, 0x2E, 255),
    "M": (0x94, 0x67, 0x41, 255),
    "t": (0xB4, 0x86, 0x56, 255),
    # Copper & Gold / Glowstone
    "r": (0x66, 0x3A, 0x1A, 255),
    "R": (0x94, 0x5B, 0x2A, 255),
    "o": (0xCE, 0x7E, 0x3D, 255),
    "O": (0xF5, 0xB4, 0x74, 255),
    "y": (0x8F, 0x69, 0x1E, 255),
    "Y": (0xC8, 0x9D, 0x41, 255),
    "f": (0xF2, 0xC9, 0x4C, 255),
    "F": (0xFF, 0xF0, 0x9E, 255),
    # Stone / Masonry foundation
    "s": (0x3A, 0x40, 0x44, 255),
    "S": (0x52, 0x5A, 0x60, 255),
    "a": (0x68, 0x71, 0x77, 255),
    "A": (0x84, 0x8D, 0x93, 255),
    # Moss / botanical fleck
    "e": (0x1B, 0x45, 0x22, 255),
    "g": (0x28, 0x6B, 0x32, 255),
}


def _png_chunk(tag: bytes, payload: bytes) -> bytes:
    crc = zlib.crc32(tag + payload) & 0xFFFFFFFF
    return struct.pack(">I", len(payload)) + tag + payload + struct.pack(">I", crc)


def save_grid_png(path: Path, rows: list[str]) -> None:
    assert len(rows) == 16, f"Expected 16 rows in {path.name}, got {len(rows)}"
    raw = bytearray()
    for y, row in enumerate(rows):
        assert len(row) == 16, f"Row {y} in {path.name} has length {len(row)} != 16"
        raw.append(0)  # PNG filter type 0 (None)
        for ch in row:
            r, g, b, a = PAL[ch]
            raw.extend((r, g, b, a))
    ihdr = struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)  # 16x16, 8-bit, colorType=6 (RGBA)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + _png_chunk(b"IHDR", ihdr)
        + _png_chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + _png_chunk(b"IEND", b"")
    )
    path.write_bytes(png)


def save_json(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def save_cube_all_block(name: str, tex_name: str | None = None) -> None:
    t = tex_name or name
    save_json(BLOCKSTATES / f"{name}.json", {
        "variants": {"normal": {"model": f"cropmanager:{name}"}}
    })
    save_json(MODELS_BLOCK / f"{name}.json", {
        "parent": "block/cube_all",
        "textures": {"all": f"cropmanager:blocks/{t}"},
    })
    save_json(MODELS_ITEM / f"{name}.json", {
        "parent": f"cropmanager:block/{name}"
    })


def generate_greenhouse_glass_variants() -> None:
    # 0. greenhouse_glass: sleek 1px IC2 brushed-steel frame + minimal corner rivets, crystal-clear center
    save_grid_png(TEX_BLOCKS / "greenhouse_glass.png", [
        "2666666666666652",
        "67Q...........43",
        "6B.............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "6..............3",
        "54............33",
        "2333333333333321",
    ])
    save_cube_all_block("greenhouse_glass")

    # 1. timber_greenhouse_glass: slim 1px treated-oak frame + copper corner brackets, crystal-clear center
    save_grid_png(TEX_BLOCKS / "timber_greenhouse_glass.png", [
        "rOttttttttttttoR",
        "OoQ...........oR",
        "tB.............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "M..............m",
        "oo............Rr",
        "rRmmmmmmmmmmmmrr",
    ])
    save_cube_all_block("timber_greenhouse_glass")

    # 2. luminous_greenhouse_glass: slim 1px IC2 steel outer rim + 1px continuous golden LED filament, clear center
    save_grid_png(TEX_BLOCKS / "luminous_greenhouse_glass.png", [
        "2666666666666652",
        "6YFFFFFFFFFFFFY3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "6F............f3",
        "5yffffffffffffy3",
        "2333333333333321",
    ])
    save_cube_all_block("luminous_greenhouse_glass")

    # 3. reinforced_greenhouse_glass: dark IC2 alloy frame + corner bolt gussets, crystal-clear center (no bars)
    save_grid_png(TEX_BLOCKS / "reinforced_greenhouse_glass.png", [
        "1355553223555531",
        "374..........472",
        "54Q...........42",
        "5..............2",
        "5..............2",
        "3..............2",
        "2..............2",
        "23............32",
        "23............32",
        "2..............2",
        "3..............2",
        "5..............2",
        "5..............2",
        "54............42",
        "374..........472",
        "1222222112222220",
    ])
    save_cube_all_block("reinforced_greenhouse_glass")


def generate_greenhouse_wall_assets() -> None:
    # Masonry courses crowned with a chamfered IC2 brushed-steel trim cap
    save_grid_png(TEX_BLOCKS / "greenhouse_wall.png", [
        "1666666666666661",
        "3755555555555541",
        "2333333333333321",
        "sAAAaaasSAAaaaSs",
        "saSSSSsssaSSSSas",
        "ssssssssssssssss",
        "aSSssAAAaaasSAAa",
        "SSssaSSSSsssaSSs",
        "ssssssssssssssss",
        "sAAAaaasSAAaaaSs",
        "saSSSSsssaSSSSas",
        "ssssssssssssssss",
        "aSSssAAAaaasSAAa",
        "SSssaSSSSsssaSSs",
        "ssssssssssssssss",
        "1222222222222221",
    ])
    save_grid_png(TEX_BLOCKS / "greenhouse_wall_top.png", [
        "1366666666666631",
        "3755555555555572",
        "6544444444444452",
        "6545555555555452",
        "6545666666664452",
        "6545655555544452",
        "6545654444544452",
        "6545654554544452",
        "6545654554544452",
        "6545654444544452",
        "6545655555544452",
        "6545444444444452",
        "6545555555555452",
        "6544444444444452",
        "3755555555555572",
        "1222222222222221",
    ])

    save_json(MODELS_BLOCK / "greenhouse_wall_post.json", {
        "parent": "block/block",
        "textures": {
            "side": "cropmanager:blocks/greenhouse_wall",
            "top": "cropmanager:blocks/greenhouse_wall_top",
            "particle": "cropmanager:blocks/greenhouse_wall",
        },
        "elements": [{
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
        }],
    })
    save_json(MODELS_BLOCK / "greenhouse_wall_side.json", {
        "parent": "block/block",
        "textures": {
            "side": "cropmanager:blocks/greenhouse_wall",
            "top": "cropmanager:blocks/greenhouse_wall_top",
            "particle": "cropmanager:blocks/greenhouse_wall",
        },
        "elements": [{
            "from": [5, 0, 0],
            "to": [11, 14, 8],
            "faces": {
                "down": {"texture": "#top", "cullface": "down"},
                "up": {"texture": "#top"},
                "north": {"texture": "#side", "cullface": "north"},
                "west": {"texture": "#side"},
                "east": {"texture": "#side"},
            },
        }],
    })
    save_json(MODELS_BLOCK / "greenhouse_wall_inventory.json", {
        "parent": "block/block",
        "textures": {
            "side": "cropmanager:blocks/greenhouse_wall",
            "top": "cropmanager:blocks/greenhouse_wall_top",
            "particle": "cropmanager:blocks/greenhouse_wall",
        },
        "display": {
            "gui": {"rotation": [30, 135, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
        },
        "elements": [
            {
                "from": [4, 0, 4],
                "to": [12, 16, 12],
                "faces": {
                    "down": {"texture": "#top"},
                    "up": {"texture": "#top"},
                    "north": {"texture": "#side"},
                    "south": {"texture": "#side"},
                    "west": {"texture": "#side"},
                    "east": {"texture": "#side"},
                },
            },
            {
                "from": [5, 0, 0],
                "to": [11, 13, 16],
                "faces": {
                    "down": {"texture": "#top"},
                    "up": {"texture": "#top"},
                    "north": {"texture": "#side"},
                    "south": {"texture": "#side"},
                    "west": {"texture": "#side"},
                    "east": {"texture": "#side"},
                },
            },
        ],
    })
    save_json(BLOCKSTATES / "greenhouse_wall.json", {
        "multipart": [
            {"when": {"up": "true"}, "apply": {"model": "cropmanager:greenhouse_wall_post"}},
            {"when": {"north": "true"}, "apply": {"model": "cropmanager:greenhouse_wall_side", "uvlock": True}},
            {"when": {"east": "true"}, "apply": {"model": "cropmanager:greenhouse_wall_side", "y": 90, "uvlock": True}},
            {"when": {"south": "true"}, "apply": {"model": "cropmanager:greenhouse_wall_side", "y": 180, "uvlock": True}},
            {"when": {"west": "true"}, "apply": {"model": "cropmanager:greenhouse_wall_side", "y": 270, "uvlock": True}},
        ]
    })
    save_json(MODELS_ITEM / "greenhouse_wall.json", {
        "parent": "cropmanager:block/greenhouse_wall_inventory"
    })


def _box_faces(tex: str) -> dict:
    return {s: {"texture": f"#{tex}"} for s in ("down", "up", "north", "south", "west", "east")}


def _save_fence_models(name: str, post_tex: str, rail_tex: str, collar_tex: str) -> None:
    textures = {
        "post": f"cropmanager:blocks/{post_tex}",
        "rail": f"cropmanager:blocks/{rail_tex}",
        "collar": f"cropmanager:blocks/{collar_tex}",
        "particle": f"cropmanager:blocks/{post_tex}",
    }
    save_json(MODELS_BLOCK / f"{name}_post.json", {
        "parent": "block/block",
        "textures": textures,
        "elements": [
            {"from": [6, 0, 6], "to": [10, 16, 10], "faces": _box_faces("post")},
            {"from": [5.5, 5.5, 5.5], "to": [10.5, 9.5, 10.5], "faces": _box_faces("collar")},
            {"from": [5.5, 11.5, 5.5], "to": [10.5, 15.5, 10.5], "faces": _box_faces("collar")},
        ],
    })
    save_json(MODELS_BLOCK / f"{name}_side.json", {
        "parent": "block/block",
        "textures": textures,
        "elements": [
            {"from": [7, 12, 0], "to": [9, 15, 6], "faces": _box_faces("rail")},
            {"from": [7, 6, 0], "to": [9, 9, 6], "faces": _box_faces("rail")},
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
            {"from": [6, 0, 1], "to": [10, 16, 5], "faces": _box_faces("post")},
            {"from": [6, 0, 11], "to": [10, 16, 15], "faces": _box_faces("post")},
            {"from": [5.5, 11.5, 0.5], "to": [10.5, 15.0, 5.5], "faces": _box_faces("collar")},
            {"from": [5.5, 5.5, 0.5], "to": [10.5, 9.0, 5.5], "faces": _box_faces("collar")},
            {"from": [5.5, 11.5, 10.5], "to": [10.5, 15.0, 15.5], "faces": _box_faces("collar")},
            {"from": [5.5, 5.5, 10.5], "to": [10.5, 9.0, 15.5], "faces": _box_faces("collar")},
            {"from": [7, 12, 0], "to": [9, 15, 16], "faces": _box_faces("rail")},
            {"from": [7, 6, 0], "to": [9, 9, 16], "faces": _box_faces("rail")},
        ],
    })
    save_json(BLOCKSTATES / f"{name}.json", {
        "multipart": [
            {"apply": {"model": f"cropmanager:{name}_post"}},
            {"when": {"north": "true"}, "apply": {"model": f"cropmanager:{name}_side", "uvlock": True}},
            {"when": {"east": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 90, "uvlock": True}},
            {"when": {"south": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 180, "uvlock": True}},
            {"when": {"west": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 270, "uvlock": True}},
        ]
    })
    save_json(MODELS_ITEM / f"{name}.json", {"parent": f"cropmanager:block/{name}_inventory"})


def generate_fences_and_gate_assets() -> None:
    # IC2 brushed tubular steel + hammered copper collar + dark treated garden oak
    save_grid_png(TEX_BLOCKS / "industrial_steel_fence.png", [
        "1365563113655631",
        "2467564224675642",
        "2465564224655642",
        "rRooooRrrRooooRr",
        "ROOOOOORROOOOOOR",
        "2465564224655642",
        "2465564224655642",
        "1354453113544531",
        "2465564224655642",
        "2467564224675642",
        "rRooooRrrRooooRr",
        "ROOOOOORROOOOOOR",
        "2465564224655642",
        "2465564224655642",
        "2454454224544542",
        "1233332112333321",
    ])
    save_grid_png(TEX_BLOCKS / "greenhouse_copper_trim.png", [
        "rrrrrrrrrrrrrrrr",
        "rOOOOOOOOOOOOOOr",
        "rOooooooooooooRr",
        "rOoRRRRRRRRRRoRr",
        "rOoROOOOOOOORoRr",
        "rOoROooooooORoRr",
        "rOoROoRRRRoORoRr",
        "rOoROoRrrRoORoRr",
        "rOoROoRrrRoORoRr",
        "rOoROoRRRRoORoRr",
        "rOoROooooooORoRr",
        "rOoRRRRRRRRRRoRr",
        "rOooooooooooooRr",
        "rRRRRRRRRRRRRRRr",
        "rrrrrrrrrrrrrrrr",
        "kkkkkkkkkkkkkkkk",
    ])
    save_grid_png(TEX_BLOCKS / "treated_garden_wood.png", [
        "kWmMwWWmMwkWmMwW",
        "kWmMwWWmMwkWmMwW",
        "kWWmwwwWmWkWWmww",
        "rRooooRrrRooooRr",
        "kWmMtWWmMtkWmMtW",
        "kWmMwWWmMwkWmMwW",
        "kWWmwwwWmWkWWmww",
        "kWmMwWWmMwkWmMwW",
        "kWmMtWWmMtkWmMtW",
        "kWWmwwwWmWkWWmww",
        "rRooooRrrRooooRr",
        "kWmMwWWmMwkWmMwW",
        "kWmMtWWmMtkWmMtW",
        "kWWmwwwWmWkWWmww",
        "kWmMwWWmMwkWmMwW",
        "kwwwwkwwwwkwwwwk",
    ])

    _save_fence_models(
        "industrial_steel_fence",
        post_tex="industrial_steel_fence",
        rail_tex="industrial_steel_fence",
        collar_tex="greenhouse_copper_trim",
    )
    _save_fence_models(
        "treated_garden_fence",
        post_tex="treated_garden_wood",
        rail_tex="treated_garden_wood",
        collar_tex="greenhouse_copper_trim",
    )

    # Gate models (closed, open, wall_closed, wall_open) — all element coordinates strictly within [0..16]
    gate_tex = {
        "wood": "cropmanager:blocks/treated_garden_wood",
        "copper": "cropmanager:blocks/greenhouse_copper_trim",
        "particle": "cropmanager:blocks/treated_garden_wood",
    }
    for wall_suffix, dy in (("", 0), ("_wall", -3)):
        y_post_min, y_post_max = 5 + dy, 16 + dy
        y_low_min, y_low_max = 6 + dy, 9 + dy
        y_top_min, y_top_max = 12 + dy, 15 + dy
        y_mid_min, y_mid_max = 9 + dy, 12 + dy
        save_json(MODELS_BLOCK / f"treated_garden_gate{wall_suffix}_closed.json", {
            "parent": "block/block",
            "textures": gate_tex,
            "display": {
                "gui": {"rotation": [30, 45, 0], "translation": [0, -1, 0], "scale": [0.8, 0.8, 0.8]},
            },
            "elements": [
                {"from": [0, y_post_min, 7], "to": [2, y_post_max, 9], "faces": _box_faces("wood")},
                {"from": [14, y_post_min, 7], "to": [16, y_post_max, 9], "faces": _box_faces("wood")},
                {"from": [0, y_top_min, 6.8], "to": [2.2, y_top_max, 9.2], "faces": _box_faces("copper")},
                {"from": [13.8, y_top_min, 6.8], "to": [16, y_top_max, 9.2], "faces": _box_faces("copper")},
                {"from": [2, y_low_min, 7], "to": [14, y_low_max, 9], "faces": _box_faces("wood")},
                {"from": [2, y_top_min, 7], "to": [14, y_top_max, 9], "faces": _box_faces("wood")},
                {"from": [6, y_mid_min, 7], "to": [10, y_mid_max, 9], "faces": _box_faces("copper")},
            ],
        })
        save_json(MODELS_BLOCK / f"treated_garden_gate{wall_suffix}_open.json", {
            "parent": "block/block",
            "textures": gate_tex,
            "elements": [
                {"from": [0, y_post_min, 7], "to": [2, y_post_max, 9], "faces": _box_faces("wood")},
                {"from": [14, y_post_min, 7], "to": [16, y_post_max, 9], "faces": _box_faces("wood")},
                {"from": [0, y_top_min, 6.8], "to": [2.2, y_top_max, 9.2], "faces": _box_faces("copper")},
                {"from": [13.8, y_top_min, 6.8], "to": [16, y_top_max, 9.2], "faces": _box_faces("copper")},
                {"from": [0, y_low_min, 9], "to": [2, y_low_max, 15], "faces": _box_faces("wood")},
                {"from": [0, y_top_min, 9], "to": [2, y_top_max, 15], "faces": _box_faces("wood")},
                {"from": [0, y_mid_min, 13], "to": [2, y_mid_max, 15], "faces": _box_faces("copper")},
                {"from": [14, y_low_min, 9], "to": [16, y_low_max, 15], "faces": _box_faces("wood")},
                {"from": [14, y_top_min, 9], "to": [16, y_top_max, 15], "faces": _box_faces("wood")},
                {"from": [14, y_mid_min, 13], "to": [16, y_mid_max, 15], "faces": _box_faces("copper")},
            ],
        })

    gate_variants = {}
    facing_rot = {"south": 0, "west": 90, "north": 180, "east": 270}
    for facing in ("east", "north", "south", "west"):
        for in_wall in ("false", "true"):
            for is_open in ("false", "true"):
                w_part = "_wall" if in_wall == "true" else ""
                o_part = "_open" if is_open == "true" else "_closed"
                key = f"facing={facing},in_wall={in_wall},open={is_open}"
                gate_variants[key] = {
                    "model": f"cropmanager:treated_garden_gate{w_part}{o_part}",
                    "y": facing_rot[facing],
                    "uvlock": True,
                }
    save_json(BLOCKSTATES / "treated_garden_gate.json", {"variants": gate_variants})
    save_json(MODELS_ITEM / "treated_garden_gate.json", {
        "parent": "cropmanager:block/treated_garden_gate_closed"
    })


def generate_catwalk_assets() -> None:
    # Perforated industrial IC2 steel grate with transparent drainage slots (including (4,4), (8,8), etc.)
    save_grid_png(TEX_BLOCKS / "greenhouse_catwalk_top.png", [
        "1366666666666631",
        "3755555555555572",
        "6522222222222242",
        "652..45..45..342",
        "652..45..45..342",
        "6524456445644542",
        "6525566556655642",
        "652..45..45..342",
        "652..45..45..342",
        "6524456445644542",
        "6525566556655642",
        "652..45..45..342",
        "652..45..45..342",
        "6533333333333342",
        "3744444444444472",
        "1222222222222221",
    ])
    save_grid_png(TEX_BLOCKS / "greenhouse_catwalk_side.png", [
        "1666666666666661",
        "3752002552002572",
        "1233333333333321",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ])
    save_json(MODELS_BLOCK / "greenhouse_catwalk.json", {
        "parent": "block/block",
        "textures": {
            "top": "cropmanager:blocks/greenhouse_catwalk_top",
            "side": "cropmanager:blocks/greenhouse_catwalk_side",
            "particle": "cropmanager:blocks/greenhouse_catwalk_top",
        },
        "display": {
            "gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.625, 0.625, 0.625]},
        },
        "elements": [{
            "from": [0, 13, 0],
            "to": [16, 16, 16],
            "faces": {
                "up": {"texture": "#top", "uv": [0, 0, 16, 16], "cullface": "up"},
                "down": {"texture": "#top", "uv": [0, 0, 16, 16]},
                "north": {"texture": "#side", "uv": [0, 0, 16, 3], "cullface": "north"},
                "south": {"texture": "#side", "uv": [0, 0, 16, 3], "cullface": "south"},
                "west": {"texture": "#side", "uv": [0, 0, 16, 3], "cullface": "west"},
                "east": {"texture": "#side", "uv": [0, 0, 16, 3], "cullface": "east"},
            },
        }],
    })
    save_json(BLOCKSTATES / "greenhouse_catwalk.json", {
        "variants": {"normal": {"model": "cropmanager:greenhouse_catwalk"}}
    })
    save_json(MODELS_ITEM / "greenhouse_catwalk.json", {
        "parent": "cropmanager:block/greenhouse_catwalk"
    })


def generate_greenhouse_frame_and_planter_assets() -> None:
    # Remove retired greenhouse_vent files if present
    for old_path in (
        TEX_BLOCKS / "greenhouse_vent_side.png",
        MODELS_BLOCK / "greenhouse_vent.json",
        BLOCKSTATES / "greenhouse_vent.json",
        MODELS_ITEM / "greenhouse_vent.json",
    ):
        if old_path.exists():
            old_path.unlink()

    # 1a. greenhouse_frame: IC2 brushed-steel open lattice truss with riveted corner gussets & X-bracing
    save_grid_png(TEX_BLOCKS / "greenhouse_frame.png", [
        "1366666666666631",
        "3755555555555572",
        "65273......37242",
        "657653....356742",
        "6535653..3565342",
        "65.3565335653.42",
        "65..35666653..42",
        "65...367763...42",
        "65...367763...42",
        "65..35666653..42",
        "65.3565335653.42",
        "6535653..3565342",
        "657653....356742",
        "65273......37242",
        "3744444444444472",
        "1222222222222221",
    ])
    save_cube_all_block("greenhouse_frame")

    # 1b. timber_greenhouse_frame: Treated garden oak frame with hammered copper corner gussets & X-braced timber
    save_grid_png(TEX_BLOCKS / "timber_greenhouse_frame.png", [
        "rROttttttttttORr",
        "ROoMMMMMMMMMMoOR",
        "tMkwOw....wOwkWm",
        "tMOOtMk..kMtOOWm",
        "tMwtMtMkkmMtMwWm",
        "tM.ktMtMMtMtk.Wm",
        "tM..ktroortk..Wm",
        "tM...krOOrk...Wm",
        "tM...krOOrk...Wm",
        "tM..ktroortk..Wm",
        "tM.ktMtMMtMtk.Wm",
        "tMwtMtMkkmMtMwWm",
        "tMOOtMk..kMtOOWm",
        "tMkwOw....wOwkWm",
        "ROoWWWWWWWWWWoOR",
        "rRRwwwwwwwwwwRRr",
    ])
    save_cube_all_block("timber_greenhouse_frame")

    # 1c. reinforced_greenhouse_frame: Heavy dark IC2 alloy frame with reinforced crossbeams & corner bolt gussets
    save_grid_png(TEX_BLOCKS / "reinforced_greenhouse_frame.png", [
        "0135553223555310",
        "1374443223444721",
        "37253..23..35272",
        "545742.23.247532",
        "5434542232454332",
        "54.2454234542.32",
        "33..24566542..22",
        "2222236776322221",
        "2333336776333321",
        "33..24566542..22",
        "54.2454234542.32",
        "5434542232454332",
        "545742.23.247532",
        "37253..23..35272",
        "1373332112333721",
        "0122221001222210",
    ])
    save_cube_all_block("reinforced_greenhouse_frame")

    # 2. raised_planter_bed: rich composted humus top framed by copper/steel corner brackets + vertical treated staves
    save_grid_png(TEX_BLOCKS / "raised_planter_top.png", [
        "rROkMMMMMMMMk673",
        "ROokmttttttmk753",
        "ookmtkwWWwkwmt53",
        "kmtwWkwgWwkwWWmM",
        "kmtWWwkwWWkYwWmM",
        "kmtwkwWWkwWWkwmM",
        "kmtWWkwgWkwWwkmM",
        "kmtwkwkwWWkwYkmM",
        "kmtWWkwWWkwWWkmM",
        "kmtkwWwkWkwkwWmM",
        "kmtwkwWWkwWWkwmM",
        "kmtWWkYkwWWkwgmM",
        "kmtkwWWkwkwWWwmM",
        "57kmwwwwwwwwmkOo",
        "557kkkkkkkkkkkoO",
        "333kwwwwwwwwkRrr",
    ])
    save_grid_png(TEX_BLOCKS / "raised_planter_side.png", [
        "rROkMMMMMMMMk673",
        "ROokttttttttk753",
        "rRrkwwwwwwwwk331",
        "kWmMwWWmMwkWmMwW",
        "kWmMwWWmMwkWmMwW",
        "kWWmwwwWmWkWWmww",
        "kWmMtWWmMtkWmMtW",
        "kWmMwWWmMwkWmMwW",
        "kWWmwwwWmWkWWmww",
        "kWmMwWWmMwkWmMwW",
        "kWmMtWWmMtkWmMtW",
        "kWWmwwwWmWkWWmww",
        "kWmMwWWmMwkWmMwW",
        "573kWWmwwwWmWroR",
        "675kWmMwWWmMwROo",
        "133kwwwwkwwwwrRr",
    ])
    save_json(MODELS_BLOCK / "raised_planter_bed.json", {
        "parent": "block/cube_bottom_top",
        "textures": {
            "top": "cropmanager:blocks/raised_planter_top",
            "bottom": "cropmanager:blocks/treated_garden_wood",
            "side": "cropmanager:blocks/raised_planter_side",
        },
    })
    save_json(BLOCKSTATES / "raised_planter_bed.json", {
        "variants": {"normal": {"model": "cropmanager:raised_planter_bed"}}
    })
    save_json(MODELS_ITEM / "raised_planter_bed.json", {
        "parent": "cropmanager:block/raised_planter_bed"
    })


def _save_pane_models(name: str, pane_tex: str, edge_tex: str) -> None:
    for suffix, parent, needs_edge in (
        ("post", "block/pane_post", True),
        ("side", "block/pane_side", True),
        ("side_alt", "block/pane_side_alt", True),
        ("noside", "block/pane_noside", False),
        ("noside_alt", "block/pane_noside_alt", False),
    ):
        tex = {"pane": f"cropmanager:blocks/{pane_tex}"}
        if needs_edge:
            tex["edge"] = f"cropmanager:blocks/{edge_tex}"
        save_json(MODELS_BLOCK / f"{name}_{suffix}.json", {
            "parent": parent,
            "textures": tex,
        })
    save_json(BLOCKSTATES / f"{name}.json", {
        "multipart": [
            {"apply": {"model": f"cropmanager:{name}_post"}},
            {"when": {"north": "true"}, "apply": {"model": f"cropmanager:{name}_side"}},
            {"when": {"east": "true"}, "apply": {"model": f"cropmanager:{name}_side", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": f"cropmanager:{name}_side_alt"}},
            {"when": {"west": "true"}, "apply": {"model": f"cropmanager:{name}_side_alt", "y": 90}},
            {"when": {"north": "false"}, "apply": {"model": f"cropmanager:{name}_noside"}},
            {"when": {"east": "false"}, "apply": {"model": f"cropmanager:{name}_noside_alt"}},
            {"when": {"south": "false"}, "apply": {"model": f"cropmanager:{name}_noside_alt", "y": 90}},
            {"when": {"west": "false"}, "apply": {"model": f"cropmanager:{name}_noside", "y": 270}},
        ]
    })
    save_json(MODELS_ITEM / f"{name}.json", {
        "parent": "item/generated",
        "textures": {"layer0": f"cropmanager:blocks/{pane_tex}"},
    })


def _pane_top_rows(cap_row: str, pin_row: str, mid_row: str) -> list[str]:
    return [
        f".......{cap_row}.......",
        f".......{pin_row}.......",
        *[f".......{mid_row}......." for _ in range(12)],
        f".......{pin_row}.......",
        f".......{cap_row}.......",
    ]


def generate_greenhouse_glass_pane_assets() -> None:
    # 1. greenhouse_glass_pane: ultra-clean 1px IC2 brushed-steel rail & stile, seamless clear glass
    save_grid_png(TEX_BLOCKS / "greenhouse_glass_pane.png", [
        "2666666666666652",
        "67............43",
        *["6..............3" for _ in range(12)],
        "54............33",
        "2333333333333321",
    ])
    save_grid_png(TEX_BLOCKS / "greenhouse_glass_pane_top.png", _pane_top_rows("23", "75", "64"))
    _save_pane_models("greenhouse_glass_pane", "greenhouse_glass_pane", "greenhouse_glass_pane_top")

    # 2. timber_greenhouse_glass_pane: slim 1px treated-oak rail & copper corner pins, seamless clear glass
    save_grid_png(TEX_BLOCKS / "timber_greenhouse_glass_pane.png", [
        "rOttttttttttttoR",
        "Oo............oR",
        *["M..............m" for _ in range(12)],
        "oo............Rr",
        "rRmmmmmmmmmmmmrr",
    ])
    save_grid_png(TEX_BLOCKS / "timber_greenhouse_glass_pane_top.png", _pane_top_rows("rR", "Oo", "tM"))
    _save_pane_models("timber_greenhouse_glass_pane", "timber_greenhouse_glass_pane", "timber_greenhouse_glass_pane_top")

    # 3. luminous_greenhouse_glass_pane: slim 1px steel + 1px warm golden LED rim, completely clear glass center
    save_grid_png(TEX_BLOCKS / "luminous_greenhouse_glass_pane.png", [
        "2666666666666652",
        "6YFFFFFFFFFFFFY3",
        *["6F............f3" for _ in range(12)],
        "5yffffffffffffy3",
        "2333333333333321",
    ])
    save_grid_png(TEX_BLOCKS / "luminous_greenhouse_glass_pane_top.png", _pane_top_rows("23", "Yy", "Ff"))
    _save_pane_models("luminous_greenhouse_glass_pane", "luminous_greenhouse_glass_pane", "luminous_greenhouse_glass_pane_top")

    # 4. reinforced_greenhouse_glass_pane: clean dark IC2 alloy rail + corner bolts, unobstructed glass
    save_grid_png(TEX_BLOCKS / "reinforced_greenhouse_glass_pane.png", [
        "1355553223555531",
        "37............72",
        *["5..............2" for _ in range(12)],
        "37............72",
        "1222222112222220",
    ])
    save_grid_png(TEX_BLOCKS / "reinforced_greenhouse_glass_pane_top.png", _pane_top_rows("10", "74", "52"))
    _save_pane_models(
        "reinforced_greenhouse_glass_pane",
        "reinforced_greenhouse_glass_pane",
        "reinforced_greenhouse_glass_pane_top",
    )


def _octant_stairs_elements(present: set[tuple[int, int, int]]) -> list[dict]:
    dirs = (
        ("down", (0, -1, 0), lambda x, y, z: y == 0),
        ("up", (0, 1, 0), lambda x, y, z: y == 1),
        ("north", (0, 0, -1), lambda x, y, z: z == 0),
        ("south", (0, 0, 1), lambda x, y, z: z == 1),
        ("west", (-1, 0, 0), lambda x, y, z: x == 0),
        ("east", (1, 0, 0), lambda x, y, z: x == 1),
    )
    elements = []
    for ox, oy, oz in sorted(present):
        faces = {}
        for face_name, (dx, dy, dz), is_outer in dirs:
            if (ox + dx, oy + dy, dz + oz) in present:
                continue
            face_def: dict[str, object] = {"texture": "#glass"}
            if is_outer(ox, oy, oz):
                face_def["cullface"] = face_name
            faces[face_name] = face_def
        if faces:
            elements.append({
                "from": [ox * 8, oy * 8, oz * 8],
                "to": [(ox + 1) * 8, (oy + 1) * 8, (oz + 1) * 8],
                "faces": faces,
            })
    return elements


def _save_glass_stairs_models(name: str, glass_tex: str) -> None:
    base_bottom = {(x, 0, z) for x in (0, 1) for z in (0, 1)}
    shapes = {
        "": base_bottom | {(1, 1, 0), (1, 1, 1)},
        "_inner": base_bottom | {(1, 1, 0), (1, 1, 1), (0, 1, 1)},
        "_outer": base_bottom | {(1, 1, 1)},
    }
    display = {
        "gui": {"rotation": [30, 135, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
        "head": {"rotation": [0, -90, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "thirdperson_lefthand": {"rotation": [75, -135, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    }
    for suffix, octants in shapes.items():
        model_data: dict[str, object] = {
            "parent": "block/block",
            "ambientocclusion": False,
            "textures": {
                "glass": f"cropmanager:blocks/{glass_tex}",
                "particle": f"cropmanager:blocks/{glass_tex}",
            },
            "elements": _octant_stairs_elements(octants),
        }
        if suffix == "":
            model_data["display"] = display
        save_json(MODELS_BLOCK / f"{name}{suffix}.json", model_data)

    def v(model_suffix: str, x: int = 0, y: int = 0) -> dict:
        entry: dict[str, object] = {"model": f"cropmanager:{name}{model_suffix}"}
        if x:
            entry["x"] = x
        if y:
            entry["y"] = y
        if x or y:
            entry["uvlock"] = True
        return entry

    variants = {
        "facing=east,half=bottom,shape=straight": v(""),
        "facing=west,half=bottom,shape=straight": v("", y=180),
        "facing=south,half=bottom,shape=straight": v("", y=90),
        "facing=north,half=bottom,shape=straight": v("", y=270),
        "facing=east,half=bottom,shape=outer_right": v("_outer"),
        "facing=west,half=bottom,shape=outer_right": v("_outer", y=180),
        "facing=south,half=bottom,shape=outer_right": v("_outer", y=90),
        "facing=north,half=bottom,shape=outer_right": v("_outer", y=270),
        "facing=east,half=bottom,shape=outer_left": v("_outer", y=270),
        "facing=west,half=bottom,shape=outer_left": v("_outer", y=90),
        "facing=south,half=bottom,shape=outer_left": v("_outer"),
        "facing=north,half=bottom,shape=outer_left": v("_outer", y=180),
        "facing=east,half=bottom,shape=inner_right": v("_inner"),
        "facing=west,half=bottom,shape=inner_right": v("_inner", y=180),
        "facing=south,half=bottom,shape=inner_right": v("_inner", y=90),
        "facing=north,half=bottom,shape=inner_right": v("_inner", y=270),
        "facing=east,half=bottom,shape=inner_left": v("_inner", y=270),
        "facing=west,half=bottom,shape=inner_left": v("_inner", y=90),
        "facing=south,half=bottom,shape=inner_left": v("_inner"),
        "facing=north,half=bottom,shape=inner_left": v("_inner", y=180),
        "facing=east,half=top,shape=straight": v("", x=180),
        "facing=west,half=top,shape=straight": v("", x=180, y=180),
        "facing=south,half=top,shape=straight": v("", x=180, y=90),
        "facing=north,half=top,shape=straight": v("", x=180, y=270),
        "facing=east,half=top,shape=outer_right": v("_outer", x=180, y=90),
        "facing=west,half=top,shape=outer_right": v("_outer", x=180, y=270),
        "facing=south,half=top,shape=outer_right": v("_outer", x=180, y=180),
        "facing=north,half=top,shape=outer_right": v("_outer", x=180),
        "facing=east,half=top,shape=outer_left": v("_outer", x=180),
        "facing=west,half=top,shape=outer_left": v("_outer", x=180, y=180),
        "facing=south,half=top,shape=outer_left": v("_outer", x=180, y=90),
        "facing=north,half=top,shape=outer_left": v("_outer", x=180, y=270),
        "facing=east,half=top,shape=inner_right": v("_inner", x=180, y=90),
        "facing=west,half=top,shape=inner_right": v("_inner", x=180, y=270),
        "facing=south,half=top,shape=inner_right": v("_inner", x=180, y=180),
        "facing=north,half=top,shape=inner_right": v("_inner", x=180),
        "facing=east,half=top,shape=inner_left": v("_inner", x=180),
        "facing=west,half=top,shape=inner_left": v("_inner", x=180, y=180),
        "facing=south,half=top,shape=inner_left": v("_inner", x=180, y=90),
        "facing=north,half=top,shape=inner_left": v("_inner", x=180, y=270),
    }
    save_json(BLOCKSTATES / f"{name}.json", {"variants": variants})
    save_json(MODELS_ITEM / f"{name}.json", {"parent": f"cropmanager:block/{name}"})


def generate_greenhouse_glass_stairs_assets() -> None:
    for glass_name in (
        "greenhouse_glass",
        "timber_greenhouse_glass",
        "luminous_greenhouse_glass",
        "reinforced_greenhouse_glass",
    ):
        _save_glass_stairs_models(f"{glass_name}_stairs", glass_name)


def main() -> None:
    generate_greenhouse_glass_variants()
    generate_greenhouse_glass_pane_assets()
    generate_greenhouse_glass_stairs_assets()
    generate_greenhouse_wall_assets()
    generate_fences_and_gate_assets()
    generate_catwalk_assets()
    generate_greenhouse_frame_and_planter_assets()
    print("Generated all greenhouse glass, pane, stairs, frame variants, and decorative architecture block assets.")


if __name__ == "__main__":
    main()
