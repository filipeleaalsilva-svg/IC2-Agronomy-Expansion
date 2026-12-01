"""Generates 16x16 IC2-style machine textures (Machine Casing base) for Crop Manager.

Usage: python art_src/scripts/gen_machine_textures.py [--out DIR] [--preview]
Only faces whose PNG already exists in the target directory are (re)generated, keeping
animation frame counts (height // 16) and the existing .mcmeta files.
"""
import argparse
import os
import shutil
from PIL import Image

BLOCKS = "src/main/resources/assets/cropmanager/textures/blocks"
BACKUP = "art_src/backup_machine_textures"

CASE = (203, 211, 213, 255)
LIGHT = (219, 226, 227, 255)
DARK = (176, 184, 186, 255)
SEAM = (189, 196, 197, 255)
RIVET = (84, 92, 96, 255)
FRAME = (62, 70, 75, 255)
SCREEN = (10, 24, 14, 255)
BLUE = (34, 84, 224, 255)
BLUE_OFF = (24, 40, 110, 255)
CYAN = (60, 220, 240, 255)
GREEN_LED = (70, 230, 70, 255)
GREEN = (60, 200, 60, 255)
GREEN_HI = (120, 255, 120, 255)
TAN = (222, 186, 140, 255)
RED = (220, 60, 50, 255)
YELLOW = (250, 190, 40, 255)
ORANGE = (255, 120, 20, 255)
GRILL = (110, 118, 122, 255)
BLACK = (14, 16, 18, 255)
PANEL = (160, 168, 171, 255)

KEY = {"g": GREEN, "G": GREEN_HI, "t": TAN, "r": RED, "b": BLUE, "c": CYAN, "y": YELLOW, "o": ORANGE}

ICONS = {
    "sprout": ["..g..g..", "..gggg..", "...gg...", "...gg..."],
    "composter": [".t...g..", "tt.gggg.", ".t...g..", "........"],
    "weeder": ["r..gg..r", "..rggr..", "..rggr..", "r..gg..r"],
    "transposer": ["bb......", "bb.bb...", "...bb.cc", "......cc"],
    "analyzer": ["........", ".tt.....", ".tt.....", "gggggggg"],
    "monitor": ["......g.", "..g...g.", ".gg.g.gg", "ggggggg."],
    "fabricator": ["r....g..", "rr.gggg.", "rr...g..", "........"],
    "database": ["bbbbbbbb", "........", "cccccccc", "........"],
}

# name -> (icon, idle LED, active LED, side LED style)
MACHINES = {
    "crop_manager": ("sprout", BLUE, CYAN),
    "advanced_crop_manager": ("sprout", CYAN, GREEN_LED),
    "agricultural_monitor": ("monitor", BLUE, CYAN),
    "biogas_weeder": ("weeder", BLUE, GREEN_LED),
    "electric_composter": ("composter", BLUE, GREEN_LED),
    "gene_transposer": ("transposer", BLUE, CYAN),
    "seed_analyzer": ("analyzer", BLUE, GREEN_LED),
    "weed_ex_fabricator": ("fabricator", BLUE, GREEN_LED),
    "crop_database_chest": ("database", BLUE, CYAN),
}

# machines whose files live in textures/blocks/<name>/<face>.png instead of <name>_<face>.png
SUBDIR = {"weed_ex_fabricator"}
ALL_FACES = ("front", "front_active", "side", "top", "back", "bottom", "left", "right")


def face_path(root, name, face):
    if name in SUBDIR:
        return os.path.join(root, name, f"{face}.png")
    return os.path.join(root, f"{name}_{face}.png")


def new():
    return Image.new("RGBA", (16, 16), CASE)


def rect(im, x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), color)


def casing():
    im = new()
    for i in range(16):
        im.putpixel((i, 0), LIGHT)
        im.putpixel((0, i), LIGHT)
        im.putpixel((i, 15), DARK)
        im.putpixel((15, i), DARK)
    for i in range(1, 15):
        for k in (7, 8):
            im.putpixel((i, k), SEAM)
            im.putpixel((k, i), SEAM)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        im.putpixel((x, y), RIVET)
    return im


def front(icon, led, frame=0, frames=1, active=False):
    im = casing()
    rect(im, 1, 1, 14, 14, CASE)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        im.putpixel((x, y), RIVET)
    # LED housing
    rect(im, 5, 1, 10, 3, FRAME)
    rect(im, 6, 2, 9, 2, led if frame % 2 == 0 else tuple(min(255, c + 30) for c in led[:3]) + (255,))
    # screen
    rect(im, 3, 5, 12, 10, FRAME)
    rect(im, 4, 6, 11, 9, SCREEN)
    rows = ICONS[icon]
    for ry, row in enumerate(rows):
        for rx, ch in enumerate(row):
            if ch in KEY:
                c = KEY[ch]
                if active and frame % 2 == 1 and ch == "g":
                    c = GREEN_HI
                im.putpixel((4 + rx, 6 + ry), c)
    if active and icon == "analyzer":
        # moving scan line over the display
        rect(im, 4, 6, 11, 9, SCREEN)
        for ry, row in enumerate(rows[:3]):
            for rx, ch in enumerate(row):
                if ch in KEY:
                    im.putpixel((4 + rx, 6 + ry), KEY[ch])
        sy = 6 + (frame % 4)
        for x in range(4, 12):
            im.putpixel((x, sy), GREEN_HI)
    # side indicator lights
    for y in (5, 6, 8, 9):
        on = (y + (frame if active else 0)) % 2 == 0 or not active
        for x in (1, 14):
            im.putpixel((x, y), BLUE if on else BLUE_OFF)
    # vent
    rect(im, 4, 12, 11, 14, GRILL)
    for x in (5, 7, 9, 11):
        rect(im, x - 0, 12, x, 13, BLACK)
    return im


def side():
    im = casing()
    rect(im, 5, 5, 10, 10, FRAME)
    rect(im, 6, 6, 9, 9, PANEL)
    for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
        im.putpixel((x, y), YELLOW)
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        im.putpixel((x, y), RIVET)
    return im


def top(grill=True):
    im = casing()
    if grill:
        rect(im, 3, 3, 12, 12, FRAME)
        rect(im, 4, 4, 11, 11, GRILL)
        for y in (5, 7, 9):
            rect(im, 4, y, 11, y, BLACK)
    else:
        rect(im, 4, 4, 11, 11, SEAM)
        for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
            im.putpixel((x, y), RIVET)
    return im


def hopper_top():
    im = casing()
    rect(im, 3, 3, 12, 12, FRAME)
    rect(im, 4, 4, 11, 11, PANEL)
    rect(im, 5, 5, 10, 10, GRILL)
    rect(im, 6, 6, 9, 9, (70, 76, 80, 255))
    rect(im, 7, 7, 8, 8, BLACK)
    return im


def back(grill=False):
    im = casing()
    if grill:
        rect(im, 3, 3, 12, 12, FRAME)
        rect(im, 4, 4, 11, 11, GRILL)
        for y in (5, 7, 9):
            rect(im, 4, y, 11, y, BLACK)
        return im
    rect(im, 4, 4, 11, 11, SEAM)
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        im.putpixel((x, y), RIVET)
    return im


def bottom():
    return casing()


def build_face(name, face, frames):
    icon, idle, active = MACHINES[name]
    if face == "front":
        return [front(icon, idle)]
    if face == "front_active":
        return [front(icon, active, i, frames, True) for i in range(frames)]
    if face in ("side", "left", "right"):
        return [side()]
    if face == "top":
        if name == "electric_composter":
            return [hopper_top()]
        return [top(True)]
    if face == "back":
        return [back(name in ("biogas_weeder", "electric_composter"))]
    if face == "bottom":
        return [bottom()]
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=BLOCKS)
    ap.add_argument("--preview", action="store_true")
    args = ap.parse_args()
    os.makedirs(BACKUP, exist_ok=True)
    written = []
    for name in MACHINES:
        for face in ALL_FACES:
            path = face_path(args.out, name, face)
            if not os.path.exists(path):
                continue
            old = Image.open(path)
            frames = max(1, old.height // 16)
            backup = os.path.join(BACKUP, os.path.relpath(path, args.out).replace(os.sep, "__"))
            if not os.path.exists(backup):
                shutil.copy(path, backup)
            imgs = build_face(name, face, frames)
            sheet = Image.new("RGBA", (16, 16 * len(imgs)))
            for i, im in enumerate(imgs):
                sheet.paste(im, (0, 16 * i))
            sheet.save(path)
            written.append((name, face, sheet))
    print(f"wrote {len(written)} textures")
    if args.preview:
        cols = 6
        faces = ("front", "front_active", "side", "top", "back", "bottom")
        sheet = Image.new("RGBA", (cols * 80, len(MACHINES) * 80), (30, 30, 34, 255))
        for r, name in enumerate(MACHINES):
            for c, face in enumerate(faces):
                for n, f, im in written:
                    if n == name and f == face:
                        tile = im.crop((0, 0, 16, 16)).resize((64, 64), Image.NEAREST)
                        sheet.paste(tile, (c * 80 + 8, r * 80 + 8))
        sheet.save("art_src/previews/machines_preview.png")


if __name__ == "__main__":
    main()
