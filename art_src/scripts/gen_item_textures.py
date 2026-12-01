"""Generates 16x16 IC2-style item textures for Crop Manager.

Usage: python art_src/scripts/gen_item_textures.py [--preview]
"""
import argparse
import math
import os
import shutil
from PIL import Image

ITEMS = "src/main/resources/assets/cropmanager/textures/items"
BACKUP = "art_src/backup_item_textures"


def rgb(r, g, b):
    return (r, g, b, 255)


def from_ascii(rows, pal):
    assert len(rows) == 16, len(rows)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                im.putpixel((x, y), pal[ch])
    return im


def pile(base, hi, sh, outline, flecks):
    """IC2-style dust pile: outlined mound, top-left light, bottom-right shade."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cx, cy, rx, ry = 7.5, 11.5, 6.6, 7.8
    inside = set()
    for y in range(3, 15):
        for x in range(16):
            dx, dy = (x - cx) / rx, (y - cy) / ry
            if dx * dx + dy * dy <= 1:
                inside.add((x, y))
    for (x, y) in inside:
        edge = any((x + a, y + b) not in inside for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            c = outline
        else:
            d = (x - cx) + (y - cy)
            c = hi if d < -3 else sh if d > 3 else base
        im.putpixel((x, y), c)
    for (x, y), c in flecks:
        if (x, y) in inside:
            im.putpixel((x, y), c)
    return im


def organic_compost():
    return pile(rgb(122, 86, 52), rgb(160, 116, 70), rgb(84, 58, 36), rgb(38, 26, 18),
                [((5, 10), rgb(90, 160, 50)), ((9, 9), rgb(120, 190, 60)), ((7, 12), rgb(90, 160, 50)),
                 ((10, 12), rgb(70, 130, 40)), ((6, 8), rgb(120, 190, 60)), ((4, 12), rgb(60, 40, 24))])


def mutagenic_powder():
    return pile(rgb(150, 60, 190), rgb(196, 108, 232), rgb(98, 34, 140), rgb(44, 16, 62),
                [((6, 9), rgb(130, 255, 110)), ((10, 11), rgb(130, 255, 110)), ((8, 12), rgb(240, 220, 255)),
                 ((5, 12), rgb(130, 255, 110)), ((9, 8), rgb(240, 220, 255))])


def catalytic_fertilizer():
    return pile(rgb(40, 170, 170), rgb(100, 220, 214), rgb(22, 106, 118), rgb(10, 48, 56),
                [((6, 10), rgb(255, 224, 90)), ((10, 9), rgb(255, 224, 90)), ((8, 12), rgb(255, 224, 90)),
                 ((5, 12), rgb(230, 250, 250)), ((10, 12), rgb(230, 250, 250))])


def bio_fiber():
    pal = {"k": rgb(30, 54, 24), "h": rgb(160, 214, 96), "g": rgb(100, 172, 62), "d": rgb(62, 120, 42),
           "b": rgb(206, 162, 92), "B": rgb(150, 110, 60)}
    rows = [
        "................",
        "...........kk...",
        "..........khgk..",
        ".........khhgk..",
        "........khhggk..",
        ".......kBbbbBk..",
        "......kBbbbBkk..",
        ".....khhggdk....",
        "....khhggdk.....",
        "...khhggdk......",
        "..khgggdk.......",
        ".khhggdk........",
        ".kghgdk.........",
        "..kgdk..........",
        "...kk...........",
        "................",
    ]
    return from_ascii(rows, pal)


def nitro_essence():
    pal = {"k": rgb(40, 28, 24), "w": rgb(214, 232, 240), "c": rgb(168, 116, 64), "C": rgb(120, 80, 44),
           "o": rgb(255, 134, 30), "O": rgb(255, 198, 80), "r": rgb(190, 74, 12)}
    rows = [
        "................",
        "......kkkk......",
        "......kcCk......",
        "......kccCk.....",
        ".....kkwwkk.....",
        ".....kwwwwk.....",
        "....kwwoowwk....",
        "...kwwOOooowk...",
        "...kwOOoooorwk..",
        "...kwOooooorwk..",
        "...kwoooooorwk..",
        "...kworooorrwk..",
        "....kwrrrrrwk...",
        ".....kwwwwwk....",
        "......kkkkk.....",
        "................",
    ]
    rows = [r[:16].ljust(16, ".") for r in rows]
    return from_ascii(rows, pal)


def agricultural_probe():
    pal = {"k": rgb(30, 34, 38), "m": rgb(188, 196, 198), "n": rgb(122, 130, 134),
           "b": rgb(40, 104, 240), "s": rgb(28, 68, 34), "l": rgb(112, 242, 112)}
    rows = [
        "......kbbk......",
        "......kbbk......",
        ".....kknnkk.....",
        "....kmmmmmmk....",
        "...kmkkkkkkmk...",
        "...kmksslskmk...",
        "...kmkslslkmk...",
        "...kmksllskmk...",
        "...kmkkkkkkmk...",
        "...kmmmmmmmmk...",
        "...kmnnmmnnmk...",
        "....kkmmmmkk....",
        ".....knnnnk.....",
        "......knnk......",
        "......knnk......",
        ".......kk.......",
    ]
    return from_ascii(rows, pal)


def weed_seed():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    k, s, t = rgb(30, 40, 20), rgb(70, 112, 40), rgb(140, 180, 72)
    shape = [".kk.", "kstk", "kssk", ".kk."]
    for ox, oy in ((2, 2), (9, 3), (5, 7), (10, 9), (1, 10)):
        for y, row in enumerate(shape):
            for x, ch in enumerate(row):
                if ch == "k":
                    im.putpixel((ox + x, oy + y), k)
                elif ch == "s":
                    im.putpixel((ox + x, oy + y), s)
                elif ch == "t":
                    im.putpixel((ox + x, oy + y), t)
    return im


def upgrade_linker():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    k, m, light, n = rgb(36, 40, 46), rgb(186, 194, 198), rgb(222, 228, 230), rgb(134, 142, 148)
    b, y, yd = rgb(40, 104, 240), rgb(250, 190, 40), rgb(190, 130, 20)
    for yy in range(1, 15):
        for xx in range(2, 14):
            edge = xx in (2, 13) or yy in (1, 14)
            c = k if edge else light if (xx == 3 or yy == 2) else n if (xx == 12 or yy == 13) else m
            im.putpixel((xx, yy), c)
    for p in ((4, 4), (5, 4), (6, 4), (7, 4), (7, 5), (7, 6), (8, 6), (9, 6), (10, 6), (10, 7), (10, 8)):
        im.putpixel(p, b)
    for p in ((4, 4), (10, 8)):
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            im.putpixel((p[0] + dx - (1 if p == (10, 8) else 0), p[1] + dy), b)
    for xx in (4, 6, 8, 10):
        for yy in (11, 12):
            im.putpixel((xx, yy), y)
        im.putpixel((xx + 1, 12), yd)
    return im


def agricultural_manual():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    k, c, ch, cs = rgb(14, 36, 22), rgb(36, 112, 62), rgb(60, 156, 88), rgb(22, 72, 40)
    page, pageh = rgb(238, 228, 196), rgb(200, 188, 150)
    for yy in range(1, 15):
        for xx in range(3, 13):
            edge = xx in (3, 12) or yy in (1, 14)
            col = k if edge else cs if xx == 4 else ch if (yy == 2 or xx == 5) else c
            im.putpixel((xx, yy), col)
    for yy in range(2, 14):
        im.putpixel((12, yy), page)
    for xx in range(4, 12):
        im.putpixel((xx, 14), pageh)
    spr = [".g.g.", ".ggg.", "..g..", "..g.."]
    for y, row in enumerate(spr):
        for x, ch2 in enumerate(row):
            if ch2 == "g":
                im.putpixel((6 + x - 1, 5 + y), rgb(160, 255, 130))
    return im


BUILDERS = {
    "organic_compost": organic_compost,
    "mutagenic_powder": mutagenic_powder,
    "catalytic_fertilizer": catalytic_fertilizer,
    "bio_fiber": bio_fiber,
    "nitro_essence": nitro_essence,
    "agricultural_probe": agricultural_probe,
    "weed_seed": weed_seed,
    "upgrade_linker": upgrade_linker,
    "agricultural_manual": agricultural_manual,
}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=ITEMS)
    ap.add_argument("--preview", action="store_true")
    args = ap.parse_args()
    os.makedirs(BACKUP, exist_ok=True)
    sheet = Image.new("RGBA", (len(BUILDERS) * 72, 80), (60, 60, 66, 255))
    for i, (name, fn) in enumerate(BUILDERS.items()):
        path = os.path.join(args.out, name + ".png")
        if os.path.exists(path):
            backup = os.path.join(BACKUP, name + ".png")
            if not os.path.exists(backup):
                shutil.copy(path, backup)
        im = fn()
        im.save(path)
        sheet.paste(im.resize((64, 64), Image.NEAREST), (i * 72 + 4, 8), im.resize((64, 64), Image.NEAREST))
    print("wrote", len(BUILDERS))
    if args.preview:
        sheet.save("art_src/previews/items_preview.png")


if __name__ == "__main__":
    main()
