"""Generate 3D glass-cloche textures and block/item models for hydroponic_chamber.

All generated PNGs are 8-bit RGBA (bitDepth=8, colorType=6) and all JSON
model element coordinates stay strictly within [0.0, 16.0].
"""
from __future__ import annotations

import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
TEX_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
BLOCK_MODEL_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"
ITEM_MODEL_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "item"

# Dark industrial gunmetal palette matching the CurseForge gallery aesthetic
C_FRAME_OUTER = (20, 25, 32, 255)
C_FRAME_DARK = (29, 36, 46, 255)
C_METAL_MID = (45, 55, 68, 255)
C_METAL_LIGHT = (72, 86, 104, 255)
C_METAL_HIGHLIGHT = (104, 122, 144, 255)
C_RECESS = (15, 19, 24, 255)

C_SUBSTRATE_DARK = (46, 33, 22, 255)
C_SUBSTRATE_MID = (64, 46, 30, 255)

C_GLASS_EDGE = (196, 232, 248, 255)
C_GLASS_SHINE = (238, 250, 255, 255)
C_CLEAR = (0, 0, 0, 0)


def save_rgba(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGBA").save(path, format="PNG")


def make_pedestal_base(w: int = 16, h: int = 16) -> Image.Image:
    img = Image.new("RGBA", (w, h), C_METAL_MID)
    px = img.load()
    for y in range(h):
        for x in range(w):
            if x == 0 or y == 0 or x == w - 1 or y == h - 1:
                px[x, y] = C_FRAME_OUTER
            elif x == 1 or y == 1:
                px[x, y] = C_METAL_LIGHT
            elif x == w - 2 or y == h - 2:
                px[x, y] = C_FRAME_DARK
            elif (x + y) % 5 == 0:
                px[x, y] = (41, 50, 62, 255)
    # Corner rivets
    for rx, ry in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)):
        px[rx, ry] = C_METAL_HIGHLIGHT
    return img


def make_front(active: bool, pulse: int = 0) -> Image.Image:
    img = make_pedestal_base()
    px = img.load()
    # Recessed right-center energy/status window
    for y in range(4, 12):
        for x in range(7, 13):
            if x in (7, 12) or y in (4, 11):
                px[x, y] = C_RECESS
            else:
                if active:
                    # 4-frame subtle neon green pulse
                    boost = (0, 12, 24, 10)[pulse % 4]
                    if 8 <= x <= 11 and 6 <= y <= 9:
                        px[x, y] = (min(255, 110 + boost), 255, min(255, 165 + boost), 255)
                    else:
                        px[x, y] = (22, min(255, 210 + boost), 98, 255)
                else:
                    px[x, y] = (18, 64, 42, 255) if (8 <= x <= 11 and 6 <= y <= 9) else (14, 44, 29, 255)

    # Left-side status bars
    for y in (5, 7, 10):
        for x in range(3, 6):
            if active:
                px[x, y] = (40, 245, 135, 255) if y != 10 else (80, 220, 255, 255)
            else:
                px[x, y] = (24, 72, 52, 255)
    return img


def make_front_active_strip() -> Image.Image:
    strip = Image.new("RGBA", (16, 64), C_CLEAR)
    for frame in range(4):
        tile = make_front(active=True, pulse=frame)
        strip.paste(tile, (0, frame * 16))
    return strip


def make_side() -> Image.Image:
    img = make_pedestal_base()
    px = img.load()
    # Industrial vent slats
    for y in range(4, 12):
        for x in range(3, 13):
            if y % 2 == 0:
                px[x, y] = C_RECESS
            else:
                px[x, y] = C_FRAME_DARK
    for x in range(4, 12):
        px[x, 12] = (24, 88, 62, 255)
    return img


def make_back() -> Image.Image:
    img = make_pedestal_base()
    px = img.load()
    for y in range(4, 12):
        for x in range(4, 12):
            if x in (4, 11) or y in (4, 11):
                px[x, y] = C_RECESS
            else:
                px[x, y] = C_FRAME_DARK
    for y in range(6, 10):
        for x in range(6, 10):
            px[x, y] = C_METAL_LIGHT
    return img


def make_top() -> Image.Image:
    img = make_pedestal_base()
    px = img.load()
    for y in range(3, 13):
        for x in range(3, 13):
            px[x, y] = C_SUBSTRATE_DARK if (x + y) % 2 == 0 else C_SUBSTRATE_MID
    return img


def make_bottom() -> Image.Image:
    img = make_pedestal_base()
    px = img.load()
    for y in range(4, 12):
        for x in range(4, 12):
            px[x, y] = C_FRAME_DARK
    return img


def make_cloche_glass() -> Image.Image:
    img = Image.new("RGBA", (16, 16), C_CLEAR)
    px = img.load()
    for i in range(16):
        px[i, 0] = C_GLASS_EDGE
        px[i, 15] = C_GLASS_EDGE
        px[0, i] = C_GLASS_EDGE
        px[15, i] = C_GLASS_EDGE
    # Crisp corner specular glint pixels (CUTOUT-friendly: 0 or 255 alpha)
    for x, y in ((2, 2), (3, 2), (2, 3), (12, 13), (13, 12)):
        px[x, y] = C_GLASS_SHINE
    return img


def make_lantern(active: bool) -> Image.Image:
    img = Image.new("RGBA", (16, 16), C_FRAME_OUTER)
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15) or x in (1, 14) or y in (1, 14):
                px[x, y] = C_FRAME_DARK
            elif active:
                if 5 <= x <= 10 and 5 <= y <= 10:
                    px[x, y] = (255, 245, 198, 255)
                elif 3 <= x <= 12 and 3 <= y <= 12:
                    px[x, y] = (255, 186, 56, 255)
                else:
                    px[x, y] = (214, 122, 24, 255)
            else:
                px[x, y] = (86, 68, 42, 255) if 4 <= x <= 11 and 4 <= y <= 11 else (54, 42, 28, 255)
    return img


def box(frm, to, faces):
    return {"from": frm, "to": to, "faces": faces}


def all_faces(tex: str, uv=None):
    f = {}
    for d in ("north", "east", "south", "west", "up", "down"):
        entry = {"texture": f"#{tex}"}
        if uv is not None:
            entry["uv"] = uv
        f[d] = entry
    return f


def build_cloche_model(active: bool) -> dict:
    front_tex = "#front_active" if active else "#front"
    lantern_tex = "#lantern" if active else "#lantern_off"

    elements = [
        # 1. Pedestal lower footplate
        box([0.2, 0.0, 0.2], [15.8, 0.8, 15.8], all_faces("bottom")),
        # 2. Main pedestal housing (front faces north = z=0)
        box([0.6, 0.8, 0.8], [15.4, 4.2, 15.4], {
            "north": {"texture": front_tex, "uv": [0, 0, 16, 16]},
            "south": {"texture": "#back", "uv": [0, 0, 16, 16]},
            "east": {"texture": "#side", "uv": [0, 0, 16, 16]},
            "west": {"texture": "#side", "uv": [0, 0, 16, 16]},
            "up": {"texture": "#top", "uv": [0, 0, 16, 16]},
            "down": {"texture": "#bottom", "uv": [0, 0, 16, 16]},
        }),
        # 3. Upper pedestal rim / glass seat
        box([0.3, 4.2, 0.3], [15.7, 4.8, 15.7], {
            "north": {"texture": "#side", "uv": [0, 0, 16, 2]},
            "south": {"texture": "#side", "uv": [0, 0, 16, 2]},
            "east": {"texture": "#side", "uv": [0, 0, 16, 2]},
            "west": {"texture": "#side", "uv": [0, 0, 16, 2]},
            "up": {"texture": "#top", "uv": [0, 0, 16, 16]},
            "down": {"texture": "#bottom", "uv": [0, 0, 16, 16]},
        }),
        # 4. Protruding front elbow pipe (connects to glowing front port)
        box([6.5, 1.4, 0.2], [9.5, 3.6, 0.9], all_faces("back")),
        box([7.2, 1.9, 0.0], [8.8, 3.1, 0.4], all_faces("side")),
        box([7.2, 0.2, 0.0], [8.8, 2.2, 0.8], all_faces("side")),
        box([6.6, 0.0, 0.0], [9.4, 0.4, 1.0], all_faces("bottom")),
        # 5. Internal substrate tray
        box([1.6, 4.8, 1.6], [14.4, 5.55, 14.4], {
            "north": {"texture": "#side", "uv": [1, 1, 15, 3]},
            "south": {"texture": "#side", "uv": [1, 1, 15, 3]},
            "east": {"texture": "#side", "uv": [1, 1, 15, 3]},
            "west": {"texture": "#side", "uv": [1, 1, 15, 3]},
            "up": {"texture": "#top", "uv": [2, 2, 14, 14]},
            "down": {"texture": "#bottom", "uv": [2, 2, 14, 14]},
        }),
        # 6. Glass enclosure walls
        box([0.8, 4.8, 0.8], [15.2, 12.2, 15.2], all_faces("glass", [0, 0, 16, 16])),
        # 7. Four dark-steel corner struts
        box([0.6, 4.8, 0.6], [1.3, 12.2, 1.3], all_faces("bottom")),
        box([14.7, 4.8, 0.6], [15.4, 12.2, 1.3], all_faces("bottom")),
        box([0.6, 4.8, 14.7], [1.3, 12.2, 15.4], all_faces("bottom")),
        box([14.7, 4.8, 14.7], [15.4, 12.2, 15.4], all_faces("bottom")),
        # 8. Dark-steel upper collar
        box([0.3, 12.2, 0.3], [15.7, 13.0, 15.7], all_faces("side", [0, 0, 16, 2])),
        # 9. Stepped glass cloche dome (lower + upper tiers)
        box([1.8, 13.0, 1.8], [14.2, 14.3, 14.2], all_faces("glass", [0, 0, 16, 16])),
        box([3.8, 14.3, 3.8], [12.2, 15.4, 12.2], all_faces("glass", [0, 0, 16, 16])),
        # 10. Top cap / pipe manifold
        box([6.0, 15.4, 6.0], [10.0, 16.0, 10.0], all_faces("back")),
        # 11. Internal hanging grow-lantern + chain
        box([7.6, 12.4, 7.6], [8.4, 15.4, 8.4], all_faces("back")),
        box([6.6, 12.0, 6.6], [9.4, 12.5, 9.4], all_faces("bottom")),
        box([6.8, 10.3, 6.8], [9.2, 12.0, 9.2], {
            "north": {"texture": lantern_tex, "uv": [0, 0, 16, 16]},
            "south": {"texture": lantern_tex, "uv": [0, 0, 16, 16]},
            "east": {"texture": lantern_tex, "uv": [0, 0, 16, 16]},
            "west": {"texture": lantern_tex, "uv": [0, 0, 16, 16]},
            "up": {"texture": "#bottom", "uv": [0, 0, 16, 16]},
            "down": {"texture": lantern_tex, "uv": [0, 0, 16, 16]},
        }),
        box([6.6, 10.0, 6.6], [9.4, 10.3, 9.4], all_faces("bottom")),
    ]

    return {
        "parent": "block/block",
        "textures": {
            "particle": "cropmanager:blocks/hydroponic_chamber_front",
            "front": "cropmanager:blocks/hydroponic_chamber_front",
            "front_active": "cropmanager:blocks/hydroponic_chamber_front_active",
            "side": "cropmanager:blocks/hydroponic_chamber_side",
            "back": "cropmanager:blocks/hydroponic_chamber_back",
            "top": "cropmanager:blocks/hydroponic_chamber_top",
            "bottom": "cropmanager:blocks/hydroponic_chamber_bottom",
            "glass": "cropmanager:blocks/hydroponic_cloche_glass",
            "lantern": "cropmanager:blocks/hydroponic_lantern",
            "lantern_off": "cropmanager:blocks/hydroponic_lantern_off",
        },
        "elements": elements,
    }


def main() -> None:
    save_rgba(make_front(active=False), TEX_DIR / "hydroponic_chamber_front.png")
    save_rgba(make_front_active_strip(), TEX_DIR / "hydroponic_chamber_front_active.png")
    save_rgba(make_side(), TEX_DIR / "hydroponic_chamber_side.png")
    save_rgba(make_back(), TEX_DIR / "hydroponic_chamber_back.png")
    save_rgba(make_top(), TEX_DIR / "hydroponic_chamber_top.png")
    save_rgba(make_bottom(), TEX_DIR / "hydroponic_chamber_bottom.png")
    save_rgba(make_cloche_glass(), TEX_DIR / "hydroponic_cloche_glass.png")
    save_rgba(make_lantern(active=True), TEX_DIR / "hydroponic_lantern.png")
    save_rgba(make_lantern(active=False), TEX_DIR / "hydroponic_lantern_off.png")

    BLOCK_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    (BLOCK_MODEL_DIR / "hydroponic_chamber.json").write_text(
        json.dumps(build_cloche_model(active=False), indent=2) + "\n", encoding="utf-8"
    )
    (BLOCK_MODEL_DIR / "hydroponic_chamber_active.json").write_text(
        json.dumps(build_cloche_model(active=True), indent=2) + "\n", encoding="utf-8"
    )

    ITEM_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    (ITEM_MODEL_DIR / "hydroponic_chamber.json").write_text(
        json.dumps({"parent": "cropmanager:block/hydroponic_chamber"}, indent=2) + "\n",
        encoding="utf-8",
    )
    print("Generated Hydroponic Cloche textures and 3D models successfully.")


if __name__ == "__main__":
    main()
