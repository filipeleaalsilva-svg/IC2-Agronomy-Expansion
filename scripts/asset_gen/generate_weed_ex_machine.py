"""Generate a Weed-EX machine's two baked model halves and pixel-art textures."""
import argparse
import json
from pathlib import Path

from PIL import Image, ImageDraw


ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/cropmanager"
PALETTES = {
    "crusher": (148, 86, 58), "primary_reactor": (65, 114, 96),
    "maturation_reactor": (143, 110, 55), "synthesizer": (62, 97, 133),
}
SIDES = ("north", "south", "west", "east", "up", "down")


def clean_synthesizer_texture(name, kind, active=False):
    hi = (122, 152, 180, 255)
    body = (72, 102, 132, 255)
    mid = (64, 92, 120, 255)
    seam_dark = (48, 72, 98, 255)
    seam_hi = (94, 124, 154, 255)
    shadow = (38, 56, 76, 255)
    bolt = (28, 42, 58, 255)
    cavity = (17, 22, 25, 255)

    image = Image.new("RGBA", (16, 16), body)
    draw = ImageDraw.Draw(image)
    # Clean IC2 outer bevel (matches weed_ex_factory_metal geometry, zero noise)
    draw.line((0, 0, 15, 0), fill=hi)
    draw.line((0, 0, 0, 15), fill=hi)
    draw.line((1, 15, 15, 15), fill=shadow)
    draw.line((15, 1, 15, 15), fill=shadow)
    for bx, by in ((2, 2), (13, 2), (2, 13), (13, 13)):
        draw.point((bx, by), fill=bolt)

    if kind == "panel":
        draw.rectangle((4, 4, 11, 11), fill=mid)
        draw.line((3, 3, 12, 3), fill=seam_dark)
        draw.line((3, 3, 3, 12), fill=seam_dark)
        draw.line((4, 12, 12, 12), fill=seam_hi)
        draw.line((12, 4, 12, 12), fill=seam_hi)
    elif kind == "grille":
        draw.rectangle((3, 3, 12, 12), fill=cavity)
        draw.line((3, 3, 12, 3), fill=bolt)
        draw.line((3, 3, 3, 12), fill=bolt)
        draw.line((4, 12, 12, 12), fill=seam_hi)
        draw.line((12, 4, 12, 12), fill=seam_hi)
        blade = (78, 112, 142, 255) if active else (56, 82, 108, 255)
        for y in (4, 6, 8, 10):
            if active:
                draw.line((4, y, 11, y), fill=(52, 168, 142, 255))
                draw.line((6, y, 9, y), fill=(104, 222, 178, 255))
            else:
                draw.line((4, y, 11, y), fill=cavity)
            draw.line((4, y + 1, 11, y + 1), fill=blade)
    elif kind == "console":
        # Flat dark IC2 display screen (3..12, 3..8)
        draw.rectangle((3, 3, 12, 8), fill=(12, 24, 28, 255) if active else (14, 20, 24, 255))
        draw.line((3, 3, 12, 3), fill=bolt)
        draw.line((3, 3, 3, 8), fill=bolt)
        draw.line((4, 8, 12, 8), fill=seam_hi)
        draw.line((12, 4, 12, 8), fill=seam_hi)
        if active:
            draw.line((5, 5, 10, 5), fill=(88, 214, 141, 255))
            draw.line((5, 6, 8, 6), fill=(66, 186, 214, 255))
            draw.point((6, 5), fill=(168, 244, 194, 255))
            draw.point((10, 6), fill=(221, 204, 85, 255))
        else:
            draw.line((5, 5, 8, 5), fill=(38, 76, 74, 255))
            draw.line((5, 6, 7, 6), fill=(30, 56, 62, 255))
        # Lower keypad + status indicator (y=10..12)
        draw.rectangle((4, 10, 8, 12), fill=shadow)
        draw.point((5, 11), fill=seam_hi)
        draw.point((7, 11), fill=seam_hi)
        draw.rectangle((10, 10, 11, 11), fill=(185, 162, 71, 255) if active else shadow)
        draw.point((10, 10), fill=(245, 214, 92, 255) if active else (84, 78, 54, 255))

    image.save(ASSETS / "textures/blocks" / (name + ".png"))


def texture(name, kind, alloy, active=False):
    if name.startswith("weed_ex_synthesizer_"):
        clean_synthesizer_texture(name, kind, active=active)
        return
    def color(delta=0):
        return tuple(max(0, min(255, level + delta)) for level in alloy) + (255,)

    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    if kind == "glass":
        draw.rectangle((0, 0, 15, 15), outline=color(20))
        draw.line((2, 3, 2, 9), fill=color(60))
        draw.point((3, 2), fill=color(80))
    else:
        for y in range(16):
            for x in range(16):
                draw.point((x, y), fill=color((x * 7 + y * 11 + x * y) % 11 - 5))
        draw.rectangle((0, 0, 15, 15), outline=color(-43))
        draw.line((1, 1, 14, 1), fill=color(39))
        draw.line((1, 1, 1, 14), fill=color(20))
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            draw.point((x, y), fill=(167, 174, 178, 255))
            draw.point((x + 1, y + 1), fill=(29, 33, 35, 255))
        if kind == "console":
            draw.rectangle((3, 4, 12, 9), fill=(19, 28, 31, 255), outline=color(17))
            draw.rectangle((4, 5, 11, 8), fill=(39, 91, 75, 255) if active else (32, 54, 51, 255))
            draw.line((5, 6, 9, 6), fill=(153, 230, 151, 255) if active else (74, 118, 91, 255))
            draw.rectangle((4, 11, 6, 12), fill=color(32))
            draw.point((10, 11), fill=(251, 207, 94, 255) if active else (91, 81, 51, 255))
        elif kind == "grille":
            for y in range(4, 13, 2):
                draw.line((3, y, 12, y), fill=(26, 31, 33, 255))
                draw.line((4, y + 1, 11, y + 1), fill=color(38 if active else -13))
    image.save(ASSETS / "textures/blocks" / (name + ".png"))


def box(name, low, high, material, **surfaces):
    assert all(0 <= a < b <= 16 for a, b in zip(low, high))
    return {"name": name, "from": low, "to": high, "faces": {
        side: {"texture": "#" + surfaces.get(side, material), "uv": [0, 0, 16, 16]} for side in SIDES
    }}


def socket(x0, x1):
    return [box("pipe_flange", (x0, a, b), (x1, c, d), "jacket") for a, b, c, d in (
        (5, 5, 6.25, 11), (9.75, 5, 11, 11), (6.25, 5, 9.75, 6.25), (6.25, 9.75, 9.75, 11),
    )]


def base(machine):
    parts = [
        box("skid", (0, 0, 0), (16, 2, 16), "dark"),
        box("cabinet", (2, 2, 2), (14, 14, 14), "metal", south="grille"),
        box("service_door", (3, 3, 1), (13, 13, 2.125), "jacket"),
        box("raised_console", (5, 5, 0), (11, 11, 1.125), "dark", north="console"),
        box("top_adapter", (1, 14, 1), (15, 16, 15), "dark"),
    ]
    parts += [box("upright", (x, 2, z), (x + 2, 14, z + 2), "dark")
              for x in (1, 13) for z in (1, 13)]
    return parts + socket(14, 16) + ([] if machine == "crusher" else socket(0, 2))


def crusher():
    parts = [
        box("crushing_head", (2, 0, 2), (14, 9, 14), "metal", north="grille"),
        box("motor_saddle", (3, 9, 3), (13, 11, 13), "dark"),
        box("feed_hopper", (2, 11, 2), (14, 14, 14), "jacket"),
    ]
    return parts + [box("hopper_lip", low, high, "dark") for low, high in (
        ((0, 14, 0), (16, 16, 2)), ((0, 14, 14), (16, 16, 16)),
        ((0, 14, 2), (2, 16, 14)), ((14, 14, 2), (16, 16, 14)),
    )]


def reactor(maturation):
    # Preserve the dynamic fluid's 2.6..13.4 and 2.1..12.9 clearance.
    parts = [
        box("tank_sump", (1, 0, 1), (15, 2, 15), "dark"),
        box("glass_front", (2.5, 2, 2), (13.5, 13, 2.5), "glass"),
        box("glass_rear", (2.5, 2, 13.5), (13.5, 13, 14), "glass"),
        box("glass_left", (2, 2, 2.5), (2.5, 13, 13.5), "glass"),
        box("glass_right", (13.5, 2, 2.5), (14, 13, 13.5), "glass"),
        box("tank_lid", (1, 13, 1), (15, 14.5, 15), "dark"),
    ]
    parts += [box("frame_corner", (x, 2, z), (x + 1.5, 13, z + 1.5), "jacket")
              for x in (1, 13.5) for z in (1, 13.5)]
    if maturation:
        for y in (3, 7.5, 12):
            parts += [box("jacket_left", (0.75, y, 1), (2, y + 0.75, 15), "jacket"),
                      box("jacket_right", (14, y, 1), (15.25, y + 0.75, 15), "jacket")]
        parts.append(box("thermostat", (3, 14.5, 4), (13, 16, 12), "jacket", north="console"))
    else:
        parts.append(box("agitator", (5, 14.5, 5), (11, 16, 11), "metal"))
    return parts


def synthesizer():
    return [
        box("synthesis_tower", (2, 0, 2), (14, 13, 14), "metal", north="grille"),
        box("control_bus", (4, 2, 0.75), (12, 12, 2.125), "jacket", north="console"),
        box("tower_cap", (1, 13, 1), (15, 15, 15), "dark"),
        box("service_hatch", (4, 15, 4), (12, 16, 12), "jacket"),
    ] + [box("heat_sink", (x, y, 3), (x + 1.5, y + 1, 13), "jacket")
         for x in (0.5, 14) for y in (2, 5, 8, 11)]


def write_model(name, prefix, parts, active=False):
    textures = {
        "metal": "weed_ex_factory_metal", "dark": "weed_ex_factory_dark",
        "jacket": prefix + "_jacket", "glass": prefix + "_glass",
        "grille": prefix + ("_grille_on" if active else "_grille"),
        "console": prefix + "_console_panel", "console_active": prefix + "_console_on",
        "particle": "weed_ex_factory_metal",
    }
    if active:
        for part in parts:
            if part["name"] == "raised_console":
                part["faces"]["north"]["texture"] = "#console_active"
    used = {face["texture"][1:] for part in parts for face in part["faces"].values()} | {"particle"}
    model = {"ambientocclusion": False,
             "textures": {key: "cropmanager:blocks/" + tex for key, tex in textures.items() if key in used},
             "elements": parts}
    (ASSETS / "models/block" / (name + ".json")).write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


def build(machine):
    prefix = "weed_ex_" + machine
    palette = PALETTES[machine]
    for suffix, kind in (("_jacket", "panel"), ("_grille", "grille"), ("_console_panel", "console")):
        texture(prefix + suffix, kind, palette)
    if "reactor" in machine:
        texture(prefix + "_glass", "glass", palette)
    if machine in ("crusher", "synthesizer"):
        texture(prefix + "_grille_on", "grille", palette, active=True)
        texture(prefix + "_console_on", "console", palette, active=True)
        write_model(prefix + "_active", prefix, base(machine), active=True)
    top = crusher() if machine == "crusher" else synthesizer() if machine == "synthesizer" else reactor(
        machine.startswith("maturation"))
    write_model(prefix, prefix, base(machine))
    write_model(prefix + "_top", prefix, top)
    if machine == "crusher":
        write_model(prefix + "_top_active", prefix, crusher(), active=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("machine", choices=PALETTES)
    build(parser.parse_args().machine)
