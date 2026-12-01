"""Generate textures, multipart blockstates, block models, and item models
for overhead_irrigation_pipe and hanging_sprinkler.

All generated PNGs are 8-bit RGBA (bitDepth=8, colorType=6) and all JSON
model element coordinates stay strictly within [0.0, 16.0].
"""
from __future__ import annotations

import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEX_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
BS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "blockstates"
BLOCK_MODEL_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"
ITEM_MODEL_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "item"


def save_rgba(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGBA").save(path, format="PNG")


def make_pipe_rail() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (156, 168, 182, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y in (0, 15):
                px[x, y] = (72, 82, 96, 255)
            elif y in (1, 2):
                px[x, y] = (212, 222, 232, 255)
            elif y in (13, 14):
                px[x, y] = (108, 120, 134, 255)
            elif x % 8 == 0:
                px[x, y] = (128, 140, 154, 255)
    return img


def make_pipe_collar() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (52, 62, 74, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = (30, 36, 44, 255)
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = (82, 94, 108, 255)
            elif 6 <= x <= 9 and 6 <= y <= 9:
                px[x, y] = (54, 198, 236, 255)
    return img


def make_clamp() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (48, 57, 70, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = (24, 30, 38, 255)
            elif x == 1 or y == 1:
                px[x, y] = (86, 98, 114, 255)
            elif x == 14 or y == 14:
                px[x, y] = (34, 41, 50, 255)
    return img


def make_led(active: bool) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (26, 32, 40, 255))
    px = img.load()
    for y in range(2, 14):
        for x in range(2, 14):
            if active:
                if 5 <= x <= 10 and 5 <= y <= 10:
                    px[x, y] = (190, 252, 255, 255)
                else:
                    px[x, y] = (46, 224, 255, 255)
            else:
                px[x, y] = (22, 74, 92, 255) if 4 <= x <= 11 and 4 <= y <= 11 else (18, 52, 66, 255)
    return img


def make_body() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (112, 124, 138, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = (42, 50, 60, 255)
            elif x == 1 or y == 1:
                px[x, y] = (164, 178, 192, 255)
            elif x == 14 or y == 14:
                px[x, y] = (74, 84, 96, 255)
    return img


def make_nozzle() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (186, 106, 62, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = (102, 54, 28, 255)
            elif y in (1, 2) or x in (1, 2):
                px[x, y] = (226, 144, 92, 255)
            elif y in (13, 14) or x in (13, 14):
                px[x, y] = (138, 76, 42, 255)
    return img


def all_faces(tex: str, uv=None):
    f = {}
    for d in ("north", "east", "south", "west", "up", "down"):
        entry = {"texture": f"#{tex}"}
        if uv is not None:
            entry["uv"] = uv
        f[d] = entry
    return f


def write_json(path: Path, data: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def generate_pipe_models() -> None:
    tex = {
        "particle": "cropmanager:blocks/overhead_irrigation_pipe",
        "rail": "cropmanager:blocks/overhead_irrigation_pipe",
        "collar": "cropmanager:blocks/overhead_irrigation_pipe_collar",
    }
    write_json(BLOCK_MODEL_DIR / "overhead_irrigation_pipe_core.json", {
        "parent": "block/block",
        "textures": tex,
        "elements": [
            {"from": [6.2, 10.8, 6.2], "to": [9.8, 14.2, 9.8], "faces": all_faces("collar", [0, 0, 16, 16])},
        ],
    })
    write_json(BLOCK_MODEL_DIR / "overhead_irrigation_pipe_arm.json", {
        "parent": "block/block",
        "textures": tex,
        "elements": [
            {"from": [6.5, 11.0, 0.0], "to": [9.5, 14.0, 6.2], "faces": all_faces("rail", [0, 0, 16, 16])},
            {"from": [6.1, 10.6, 4.8], "to": [9.9, 14.4, 5.8], "faces": all_faces("collar", [0, 0, 16, 16])},
        ],
    })
    write_json(BLOCK_MODEL_DIR / "overhead_irrigation_pipe_arm_up.json", {
        "parent": "block/block",
        "textures": tex,
        "elements": [
            {"from": [6.5, 14.2, 6.5], "to": [9.5, 16.0, 9.5], "faces": all_faces("rail", [0, 0, 16, 16])},
        ],
    })
    write_json(BLOCK_MODEL_DIR / "overhead_irrigation_pipe_arm_down.json", {
        "parent": "block/block",
        "textures": tex,
        "elements": [
            {"from": [6.5, 0.0, 6.5], "to": [9.5, 10.8, 9.5], "faces": all_faces("rail", [0, 0, 16, 16])},
        ],
    })
    write_json(BS_DIR / "overhead_irrigation_pipe.json", {
        "multipart": [
            {"apply": {"model": "cropmanager:overhead_irrigation_pipe_core"}},
            {"when": {"north": "true"}, "apply": {"model": "cropmanager:overhead_irrigation_pipe_arm"}},
            {"when": {"east": "true"}, "apply": {"model": "cropmanager:overhead_irrigation_pipe_arm", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": "cropmanager:overhead_irrigation_pipe_arm", "y": 180}},
            {"when": {"west": "true"}, "apply": {"model": "cropmanager:overhead_irrigation_pipe_arm", "y": 270}},
            {"when": {"up": "true"}, "apply": {"model": "cropmanager:overhead_irrigation_pipe_arm_up"}},
            {"when": {"down": "true"}, "apply": {"model": "cropmanager:overhead_irrigation_pipe_arm_down"}},
        ],
    })
    write_json(ITEM_MODEL_DIR / "overhead_irrigation_pipe.json", {
        "parent": "block/block",
        "textures": tex,
        "elements": [
            {"from": [0.0, 6.5, 6.5], "to": [16.0, 9.5, 9.5], "faces": all_faces("rail", [0, 0, 16, 16])},
            {"from": [6.0, 6.0, 6.0], "to": [10.0, 10.0, 10.0], "faces": all_faces("collar", [0, 0, 16, 16])},
        ],
    })


def build_sprinkler_body(active: bool) -> dict:
    led = "led_on" if active else "led_off"
    return {
        "parent": "block/block",
        "textures": {
            "particle": "cropmanager:blocks/hanging_sprinkler_body",
            "clamp": "cropmanager:blocks/hanging_sprinkler_clamp",
            "led_on": "cropmanager:blocks/hanging_sprinkler_led_on",
            "led_off": "cropmanager:blocks/hanging_sprinkler_led_off",
            "body": "cropmanager:blocks/hanging_sprinkler_body",
            "rail": "cropmanager:blocks/overhead_irrigation_pipe",
            "nozzle": "cropmanager:blocks/hanging_sprinkler_nozzle",
        },
        "elements": [
            # Upper clamp housing
            {"from": [5.2, 10.2, 5.2], "to": [10.8, 14.8, 10.8], "faces": all_faces("clamp", [0, 0, 16, 16])},
            # Top cyan LED cap
            {"from": [5.8, 14.8, 5.8], "to": [10.2, 15.6, 10.2], "faces": all_faces(led, [0, 0, 16, 16])},
            # Front upper LED indicator
            {"from": [6.0, 11.0, 5.0], "to": [10.0, 14.0, 5.4], "faces": all_faces(led, [0, 0, 16, 16])},
            # Silver suspension stem
            {"from": [7.1, 7.6, 7.1], "to": [8.9, 10.2, 8.9], "faces": all_faces("rail", [0, 0, 16, 16])},
            # Lower nozzle housing
            {"from": [5.6, 4.4, 5.6], "to": [10.4, 7.8, 10.4], "faces": all_faces("body", [0, 0, 16, 16])},
            # Cyan indicator window on lower housing
            {"from": [6.2, 5.0, 5.3], "to": [9.8, 7.2, 5.8], "faces": all_faces(led, [0, 0, 16, 16])},
            # Angled copper spray nozzle pointing north (-Z) and downward
            {
                "from": [7.0, 5.1, 2.8],
                "to": [9.0, 6.7, 5.6],
                "rotation": {"origin": [8.0, 6.0, 5.6], "axis": "x", "angle": 22.5},
                "faces": all_faces("nozzle", [0, 0, 16, 16]),
            },
            {
                "from": [6.7, 4.8, 2.3],
                "to": [9.3, 6.9, 3.1],
                "rotation": {"origin": [8.0, 6.0, 5.6], "axis": "x", "angle": 22.5},
                "faces": all_faces("nozzle", [0, 0, 16, 16]),
            },
        ],
    }


def generate_sprinkler_models() -> None:
    write_json(BLOCK_MODEL_DIR / "hanging_sprinkler.json", build_sprinkler_body(active=False))
    write_json(BLOCK_MODEL_DIR / "hanging_sprinkler_active.json", build_sprinkler_body(active=True))

    arm_tex = {
        "particle": "cropmanager:blocks/overhead_irrigation_pipe",
        "rail": "cropmanager:blocks/overhead_irrigation_pipe",
        "collar": "cropmanager:blocks/overhead_irrigation_pipe_collar",
    }
    write_json(BLOCK_MODEL_DIR / "hanging_sprinkler_pipe_arm.json", {
        "parent": "block/block",
        "textures": arm_tex,
        "elements": [
            {"from": [6.5, 11.0, 0.0], "to": [9.5, 14.0, 5.2], "faces": all_faces("rail", [0, 0, 16, 16])},
            {"from": [6.1, 10.6, 4.3], "to": [9.9, 14.4, 5.2], "faces": all_faces("collar", [0, 0, 16, 16])},
        ],
    })
    write_json(BLOCK_MODEL_DIR / "hanging_sprinkler_pipe_up.json", {
        "parent": "block/block",
        "textures": arm_tex,
        "elements": [
            {"from": [6.5, 14.8, 6.5], "to": [9.5, 16.0, 9.5], "faces": all_faces("rail", [0, 0, 16, 16])},
        ],
    })

    multipart = []
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    for facing, y_rot in rot.items():
        for active_str, suffix in (("false", ""), ("true", "_active")):
            apply_obj = {"model": f"cropmanager:hanging_sprinkler{suffix}"}
            if y_rot != 0:
                apply_obj["y"] = y_rot
            multipart.append({
                "when": {"facing": facing, "active": active_str},
                "apply": apply_obj,
            })

    multipart.append({"when": {"pipe_up": "true"}, "apply": {"model": "cropmanager:hanging_sprinkler_pipe_up"}})
    multipart.append({"when": {"pipe_north": "true"}, "apply": {"model": "cropmanager:hanging_sprinkler_pipe_arm"}})
    multipart.append({"when": {"pipe_east": "true"}, "apply": {"model": "cropmanager:hanging_sprinkler_pipe_arm", "y": 90}})
    multipart.append({"when": {"pipe_south": "true"}, "apply": {"model": "cropmanager:hanging_sprinkler_pipe_arm", "y": 180}})
    multipart.append({"when": {"pipe_west": "true"}, "apply": {"model": "cropmanager:hanging_sprinkler_pipe_arm", "y": 270}})

    write_json(BS_DIR / "hanging_sprinkler.json", {"multipart": multipart})
    write_json(ITEM_MODEL_DIR / "hanging_sprinkler.json", {
        "parent": "cropmanager:block/hanging_sprinkler_active",
    })


def main() -> None:
    save_rgba(make_pipe_rail(), TEX_DIR / "overhead_irrigation_pipe.png")
    save_rgba(make_pipe_collar(), TEX_DIR / "overhead_irrigation_pipe_collar.png")
    save_rgba(make_clamp(), TEX_DIR / "hanging_sprinkler_clamp.png")
    save_rgba(make_led(active=True), TEX_DIR / "hanging_sprinkler_led_on.png")
    save_rgba(make_led(active=False), TEX_DIR / "hanging_sprinkler_led_off.png")
    save_rgba(make_body(), TEX_DIR / "hanging_sprinkler_body.png")
    save_rgba(make_nozzle(), TEX_DIR / "hanging_sprinkler_nozzle.png")

    generate_pipe_models()
    generate_sprinkler_models()
    print("Generated Overhead Irrigation Pipe and Hanging Sprinkler assets successfully.")


if __name__ == "__main__":
    main()
