from pathlib import Path
from PIL import Image, ImageDraw
import random

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/cropmanager/textures"
INK = "#1c2226"
STEEL = "#707a80"
LIGHT = "#dde1e0"


def sprite(name, paint):
    image = Image.new("RGBA", (16, 16))
    paint(ImageDraw.Draw(image))
    image.save(ROOT / "items" / (name + ".png"))


def compost(d):
    d.polygon([(1,12),(2,9),(5,8),(6,6),(10,6),(11,8),(13,9),(14,12),(12,14),(3,14)], "#765032", "#302016")
    d.line([(3,10),(6,9),(7,7),(9,7)], "#ae8251")
    d.line([(4,13),(11,13),(13,11)], "#503521")
    for point in [(4,10),(8,8),(11,10),(6,12),(9,11)]:
        d.point(point, "#82a653")


def powder(d):
    for x,y in [(2,11),(5,8),(8,11),(11,9),(6,5),(11,4),(12,12),(3,6)]:
        d.polygon([(x-1,y),(x,y-1),(x+1,y),(x,y+1)], "#9d62bd", "#442750")
        d.point((x,y), "#dbaaed")


def fertilizer(d):
    d.polygon([(4,3),(11,3),(10,5),(12,7),(13,13),(11,14),(4,14),(2,13),(3,7),(5,5)], "#8da39e", "#263938")
    d.line([(4,4),(10,4)], LIGHT)
    d.line([(4,7),(3,12),(4,13)], "#bdcfc5")
    d.rectangle((5,8,10,11), "#2b6b64")
    d.line([(7,8),(7,11)], "#e0bd58")
    d.point((8,9), "#e0bd58")


def fiber(d):
    for points in [[(3,13),(5,8),(11,2)],[(4,13),(7,9),(14,6)],[(3,12),(4,7),(8,2)],[(5,13),(10,10),(14,10)]]:
        d.line(points, "#294825", 3)
        d.line(points, "#83ad52")
    d.line([(3,10),(7,12)], "#bd945d", 2)
    d.line([(2,12),(6,14)], "#8a663e", 2)


def essence(d):
    d.polygon([(6,1),(9,1),(10,2),(10,4),(9,5),(9,6),(12,9),(12,12),(10,14),(5,14),(3,12),(3,9),(6,6),(6,5),(5,4),(5,2)], "#becdd0", INK)
    d.polygon([(5,9),(10,8),(11,10),(11,12),(9,13),(6,13),(4,12),(4,10)], "#c47928")
    d.line([(5,11),(5,10),(8,9)], "#f5ce75")
    d.rectangle((6,2,9,3), STEEL)
    d.point((6,5), LIGHT)


def probe(d):
    d.polygon([(6,1),(8,1),(8,4),(10,5),(11,6),(11,10),(9,12),(9,14),(6,14),(6,12),(4,10),(4,6),(6,4)], STEEL, INK)
    d.line([(5,6),(5,9),(6,10)], LIGHT)
    d.rectangle((6,6,9,9), "#274538")
    d.line([(6,8),(7,8),(8,7),(9,7)], "#9dd271")
    d.point((7,13), LIGHT)


def weed(d):
    for x,y in [(2,4),(8,2),(10,8),(4,10)]:
        d.polygon([(x,y+2),(x+1,y),(x+3,y),(x+4,y+1),(x+3,y+3),(x+1,y+4)], "#607638", "#2a3520")
        d.line([(x+1,y+2),(x+2,y+1)], "#a5b45c")


def linker(d):
    d.polygon([(2,4),(5,4),(9,8),(12,8),(14,10),(14,13),(12,15),(9,15),(7,13),(7,10),(3,7),(1,7),(1,5)], STEEL, INK)
    d.line([(2,5),(5,5),(9,9),(12,9)], LIGHT)
    d.rectangle((9,10,12,12), "#264e60")
    d.line([(10,10),(11,11),(12,10)], "#68c9dc")
    d.point((10,13), "#e6bb5e")


def manual(d):
    d.polygon([(3,2),(11,1),(13,3),(13,12),(11,14),(3,15),(2,13),(2,4)], "#49734f", "#20372b")
    d.polygon([(4,12),(12,11),(12,12),(10,13),(4,14)], "#dccea1")
    d.line([(3,4),(3,11)], "#85ae72")
    d.line([(5,4),(10,3)], "#a7bf82")
    d.line([(7,10),(7,7),(5,6)], "#b1cb88")
    d.line([(7,8),(9,6),(10,6)], "#b1cb88")


for name, paint in {
    "organic_compost": compost, "mutagenic_powder": powder, "catalytic_fertilizer": fertilizer,
    "bio_fiber": fiber, "nitro_essence": essence, "agricultural_probe": probe,
    "weed_seed": weed, "upgrade_linker": linker, "agricultural_manual": manual,
}.items():
    sprite(name, paint)

for name, palette, accents in [
    ("wood", ["#62452e", "#795638", "#8d663f"], ["#ab8051", "#4d3827"]),
    ("rim", ["#523d2d", "#70533a", "#856348"], ["#b08c60", "#36302a"]),
    ("raw", ["#536133", "#697641", "#83874a"], ["#a49356", "#aeb76b"]),
    ("fermenting", ["#604735", "#745638", "#816341"], ["#8b8a53", "#b18951"]),
    ("ready", ["#392d27", "#49372d", "#584232"], ["#765a3c", "#76834a"]),
]:
    rng = random.Random(name)
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    for y in range(16):
        for x in range(16):
            draw.point((x, y), rng.choices(palette, [5, 4, 1])[0])
    if name in ("wood", "rim"):
        for x in range(0, 16, 4):
            draw.line((x, 0, x, 15), accents[1])
            for y in (1, 6, 11):
                y += rng.randrange(2)
                draw.line((x + 1, y, x + 1, y + 2), accents[0])
        if name == "rim":
            draw.line((0, 0, 15, 0), accents[0])
            draw.line((0, 15, 15, 15), accents[1])
            for x in (1, 14):
                draw.point((x, 2), STEEL)
    else:
        for _ in range(25):
            x, y = rng.randrange(15), rng.randrange(15)
            draw.point((x, y), rng.choice(accents))
            draw.point((x + 1, y + 1), palette[0])
    image.save(ROOT / "blocks" / ("manual_composter_" + name + ".png"))
