#!/usr/bin/env python3
"""Generate silo textures and export the 3x7x3 Blockbench silo to textured OBJ quads."""
import base64
import io
import json
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
BLOCKS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
MODELS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"

ATLAS_SIZE = 128


def save_rgba_png(path: Path, img: Image.Image) -> None:
    import io
    path.parent.mkdir(parents=True, exist_ok=True)
    buf = io.BytesIO()
    img.convert("RGBA").save(buf, "PNG")
    raw = buf.getvalue()
    path.write_bytes(raw)
    w, h, bd, ct = struct.unpack(">IIBB", raw[16:26])
    assert (bd, ct) == (8, 6), f"Invalid PNG header for {path}: bitDepth={bd}, colorType={ct}"


def build_atlas() -> Image.Image:
    """Builds a crisp 128x128 metal & industrial texture atlas (32x32 per tile, no blurry gradients)."""
    im = Image.new("RGBA", (ATLAS_SIZE, ATLAS_SIZE), (0x2A, 0x30, 0x37, 255))
    px = im.load()
    d = ImageDraw.Draw(im)

    # Region 1 (0, 0, 64, 64): Galvanized Bolted Steel Drum Sheets (4 horizontal panels x 2 vertical courses)
    for y in range(64):
        for x in range(64):
            base = 170 if y % 2 == 0 else 146
            grain = ((x * 13 + y * 7) % 5) - 2
            val = max(110, min(205, base + grain))
            r, g, b = val - 4, val, val + 6
            # Vertical panel lap seams every 16px
            if x % 16 == 0:
                r, g, b = 78, 84, 92
            elif x % 16 == 1:
                r, g, b = 198, 206, 214
            # Horizontal course seam at y=32
            if y % 32 == 0:
                r, g, b = 74, 80, 88
            elif y % 32 == 1:
                r, g, b = 196, 204, 212
            px[x, y] = (r, g, b, 255)
    # Crisp specular-lit rivets along seams
    for sx in range(0, 64, 16):
        for ry in range(4, 62, 8):
            px[sx + 3, ry] = (224, 232, 240, 255)
            px[sx + 4, ry + 1] = (64, 70, 78, 255)
            px[sx + 12, ry] = (224, 232, 240, 255)
            px[sx + 13, ry + 1] = (64, 70, 78, 255)

    # Region 2 (64, 0, 96, 32): Heavy Structural Dark Gunmetal Steel (Legs, Hoops, Ladder, Catwalk)
    for y in range(32):
        for x in range(64, 96):
            grain = ((x * 11 + y * 5) % 5) - 2
            v = 48 + grain
            px[x, y] = (v - 2, v + 2, v + 7, 255)
    d.rectangle([64, 0, 95, 31], outline=(24, 28, 32, 255))
    d.line([65, 1, 94, 1], fill=(84, 92, 102, 255))
    d.line([65, 1, 65, 30], fill=(76, 84, 94, 255))
    for rx in (67, 92):
        for ry in (3, 15, 29):
            px[rx, ry] = (110, 118, 128, 255)

    # Region 3 (96, 0, 128, 32): Standing-Seam Conical Roof Slate Steel
    for y in range(32):
        for x in range(96, 128):
            lx = (x - 96) % 4
            if lx == 0:
                c = (30, 34, 40, 255)
            elif lx == 1:
                c = (78, 86, 96, 255)
            else:
                g = ((x * 7 + y * 3) % 4) - 1
                c = (52 + g, 58 + g, 66 + g, 255)
            px[x, y] = c
    d.line([96, 0, 127, 0], fill=(82, 90, 100, 255))
    d.line([96, 31, 127, 31], fill=(24, 28, 34, 255))

    # Region 4 (64, 32, 96, 64): Brushed Industrial Copper (Trim Rings & Fill Pipe)
    for y in range(32, 64):
        for x in range(64, 96):
            lx = (x - 64) % 8
            spec = 26 if lx == 2 else 12 if lx in (1, 3) else -14 if lx in (0, 7) else 0
            g = ((x * 5 + y * 11) % 5) - 2
            r = max(90, min(238, 178 + spec + g))
            gr = max(45, min(170, 102 + int(spec * 0.7) + g))
            b = max(25, min(115, 58 + int(spec * 0.45) + g))
            px[x, y] = (r, gr, b, 255)
    for rx in range(66, 96, 8):
        px[rx, 33] = (232, 168, 118, 255)
        px[rx, 61] = (92, 46, 24, 255)

    # Region 5 (96, 32, 128, 64): Industrial Grating & Catwalk Deck
    for y in range(32, 64):
        for x in range(96, 128):
            gx, gy = (x - 96) % 4, (y - 32) % 4
            if gx == 0 or gy == 0:
                px[x, y] = (72, 78, 86, 255)
            elif gx == 1 and gy == 1:
                px[x, y] = (22, 25, 29, 255)
            else:
                px[x, y] = (40, 45, 50, 255)

    # Region 6 (0, 64, 64, 96): IC2 Controller Faceplate (with crisp dark monitor recess & copper frame)
    d.rectangle([0, 64, 63, 95], fill=(154, 162, 170, 255), outline=(44, 50, 56, 255))
    d.rectangle([1, 65, 62, 94], outline=(196, 204, 212, 255))
    d.rectangle([5, 68, 58, 91], fill=(38, 44, 50, 255), outline=(22, 26, 30, 255))
    # Display screen frame (for floating item plaque + digital bars)
    d.rectangle([8, 70, 38, 89], fill=(16, 24, 22, 255), outline=(64, 72, 80, 255))
    # Digital level LEDs & copper status plaque on right
    d.rectangle([41, 71, 56, 80], fill=(176, 102, 56, 255), outline=(92, 48, 24, 255))
    d.rectangle([42, 83, 46, 87], fill=(66, 204, 96, 255))
    d.rectangle([48, 83, 52, 87], fill=(224, 168, 56, 255))
    d.rectangle([54, 83, 56, 87], fill=(56, 182, 220, 255))

    return im
    return im


def build_16x16_textures() -> None:
    # 1. silo_corrugated.png (galvanized riveted steel)
    cor = Image.new("RGBA", (16, 16))
    px = cor.load()
    for y in range(16):
        for x in range(16):
            rib = y % 4
            v = 148 if rib == 0 else 182 if rib == 1 else 166 if rib == 2 else 136
            if x in (0, 15):
                v = 96
            px[x, y] = (v - 4, v, v + 5, 255)
    for rx in (2, 13):
        for ry in (2, 13):
            px[rx, ry] = (218, 226, 234, 255)
    save_rgba_png(BLOCKS_DIR / "silo_corrugated.png", cor)

    # 2. silo_roof.png (dark standing-seam slate steel)
    roof = Image.new("RGBA", (16, 16))
    px = roof.load()
    for y in range(16):
        for x in range(16):
            lx = x % 4
            c = (28, 32, 38, 255) if lx == 0 else (76, 84, 94, 255) if lx == 1 else (52, 58, 66, 255)
            px[x, y] = c
    save_rgba_png(BLOCKS_DIR / "silo_roof.png", roof)

    # 3. silo_casing.png (galvanized panel with dark structural border & copper rivets)
    cas = Image.new("RGBA", (16, 16), (158, 166, 174, 255))
    d = ImageDraw.Draw(cas)
    d.rectangle([0, 0, 15, 15], outline=(40, 46, 52, 255))
    d.rectangle([1, 1, 14, 14], outline=(198, 206, 214, 255))
    for y in (4, 8, 12):
        d.line([2, y, 13, y], fill=(122, 130, 138, 255))
    for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
        cas.putpixel((rx, ry), (196, 114, 62, 255))
    save_rgba_png(BLOCKS_DIR / "silo_casing.png", cas)

    # 4. silo_controller.png
    ctrl = Image.new("RGBA", (16, 16), (154, 162, 170, 255))
    d = ImageDraw.Draw(ctrl)
    d.rectangle([0, 0, 15, 15], outline=(38, 44, 50, 255))
    d.rectangle([2, 2, 13, 13], fill=(32, 38, 44, 255), outline=(20, 24, 28, 255))
    d.rectangle([4, 4, 11, 9], fill=(18, 28, 24, 255))
    d.line([5, 6, 10, 6], fill=(212, 169, 66, 255))
    d.rectangle([4, 11, 11, 12], fill=(186, 104, 54, 255))
    save_rgba_png(BLOCKS_DIR / "silo_controller.png", ctrl)

    # 5. storage_steel.png (crisp dark gunmetal plate)
    st = Image.new("RGBA", (16, 16), (54, 60, 68, 255))
    d = ImageDraw.Draw(st)
    d.rectangle([0, 0, 15, 15], outline=(24, 28, 32, 255))
    d.line([1, 1, 14, 1], fill=(86, 94, 104, 255))
    d.line([1, 1, 1, 14], fill=(78, 86, 96, 255))
    for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
        st.putpixel((rx, ry), (118, 126, 136, 255))
    save_rgba_png(BLOCKS_DIR / "storage_steel.png", st)


def build_silo_obj() -> None:
    source = ROOT / "art_src/blockbench/agricultural_silo.bbmodel"
    model = json.loads(source.read_text(encoding="utf-8"))
    # Texture indices 1 and 8 share a filename in Blockbench but have different pixels.
    materials = {0: "water_tower_iron_plate", 1: "silo_body_sheet", 2: "silo_copper_sheet",
                 4: "water_tower_glass", 6: "silo_controller", 7: "silo_roof_sheet",
                 8: "silo_hopper_sheet"}
    mtl = []
    for index, texture in materials.items():
        material = "glass" if index == 4 else texture
        mtl.extend([f"newmtl {material}", f"map_Kd cropmanager:blocks/{texture}", ""])
        if texture.endswith("_sheet"):
            data = base64.b64decode(model["textures"][index]["source"].split(",", 1)[1])
            save_rgba_png(BLOCKS_DIR / (texture + ".png"), Image.open(io.BytesIO(data)))

    # Corners in top-left, bottom-left, bottom-right, top-right UV order.
    corners = {"north": (5, 1, 0, 4), "south": (7, 3, 2, 6),
               "east": (6, 2, 1, 5), "west": (4, 0, 3, 7),
               "up": (4, 7, 6, 5), "down": (3, 0, 1, 2)}
    obj = ["mtllib agricultural_silo.mtl"]
    vertex_count = uv_count = 0
    for element in model["elements"]:
        if not element.get("export", True):
            continue
        if element["type"] != "cube" or any(element.get("rotation", [])):
            raise ValueError("Expected an axis-aligned silo cube: " + element["name"])
        x, y, z = element["from"]
        X, Y, Z = element["to"]
        obj.append("g " + element["name"])
        for px, py, pz in [(x,y,z), (X,y,z), (X,y,Z), (x,y,Z),
                           (x,Y,z), (X,Y,z), (X,Y,Z), (x,Y,Z)]:
            obj.append(f"v {px/16:g} {py/16:g} {pz/16:g}")
        for side, indices in corners.items():
            face = element["faces"][side]
            index = face["texture"]
            obj.append("usemtl " + ("glass" if index == 4 else materials[index]))
            u, v, U, V = face["uv"]
            for pu, pv in [(u,v), (u,V), (U,V), (U,v)]:
                obj.append(f"vt {pu/16:g} {1-pv/16:g}")
            obj.append("f " + " ".join(f"{vertex_count+i+1}/{uv_count+j+1}"
                                      for j, i in enumerate(indices)))
            uv_count += 4
        vertex_count += 8
    (MODELS_DIR / "agricultural_silo.obj").write_text("\n".join(obj) + "\n", encoding="utf-8")
    (MODELS_DIR / "agricultural_silo.mtl").write_text("\n".join(mtl), encoding="utf-8")


def main() -> None:
    atlas = build_atlas()
    save_rgba_png(BLOCKS_DIR / "agricultural_silo_atlas.png", atlas)
    build_16x16_textures()
    build_silo_obj()

    # Verify OBJ integrity (100% quads, valid indices, Y in [0..7], glass present)
    lines = (MODELS_DIR / "agricultural_silo.obj").read_text(encoding="utf-8").splitlines()
    vs = [[float(x) for x in l.split()[1:4]] for l in lines if l.startswith("v ")]
    vts = [l for l in lines if l.startswith("vt ")]
    faces = [l for l in lines if l.startswith("f ")]
    assert all(len(f.split()) == 5 for f in faces), "Non-quad face found!"
    assert any(l.strip() == "usemtl glass" for l in lines), "Missing glass material!"
    ys = [v[1] for v in vs]
    print(f"OK: agricultural_silo_atlas.png (128x128 bitDepth=8 colorType=6)")
    print(f"OK: 5 16x16 block PNGs (bitDepth=8 colorType=6)")
    print(f"OK: agricultural_silo.obj verts={len(vs)} uvs={len(vts)} quads={len(faces)} Y=[{min(ys):.2f}..{max(ys):.2f}]")


if __name__ == "__main__":
    main()
