#!/usr/bin/env python3
"""
Generates unified, quad-only OBJ/MTL models and crisp 32x32 8-bit RGBA textures
for the 3 storage multiblocks matching the approved concept art:
  1. Agricultural Reservoir (3x5x3) -> agricultural_reservoir.obj/.mtl + reservoir_32_*.png
  2. Industrial Fluid Reservoir (3x5x3) -> fluid_tank.obj/.mtl + fluid_tank_hd_*.png
  3. Agriculture Silo (3x7x3) -> agricultural_silo.obj/.mtl + silo_*_sheet.png, silo_controller.png, water_tower_iron_plate.png
"""
import io
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
BLOCKS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
MODELS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"


def save_rgba_png(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    buf = io.BytesIO()
    img.convert("RGBA").save(buf, "PNG")
    raw = buf.getvalue()
    path.write_bytes(raw)
    w, h, bd, ct = struct.unpack(">IIBB", raw[16:26])
    assert (bd, ct) == (8, 6), f"Invalid PNG header for {path}: bitDepth={bd}, colorType={ct}"


# ---------------------------------------------------------------------------
# Unified 32x32 Textures
# ---------------------------------------------------------------------------

def make_riveted_steel() -> Image.Image:
    """32x32 Dark riveted gunmetal iron frame matching the reference."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            g = ((x * 11 + y * 5) % 5) - 2
            if x in (0, 31) or y in (0, 31):
                c = (28, 30, 35, 255)
            elif x == 1 or y == 1:
                c = (82, 86, 94, 255)
            elif x == 30 or y == 30:
                c = (38, 41, 47, 255)
            else:
                v = 56 + g
                c = (v, v + 2, v + 6, 255)
            px[x, y] = c
    for rx in (4, 12, 20, 27):
        for ry in (4, 12, 20, 27):
            px[rx, ry] = (128, 134, 144, 255)
            px[rx + 1, ry + 1] = (26, 28, 33, 255)
    return im


def make_oak_planks() -> Image.Image:
    """32x32 Warm horizontal oak planks for Agricultural Reservoir."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        ly = y % 8
        for x in range(32):
            g = ((x * 7 + y * 13) % 7) - 3
            if ly == 0:
                c = (78, 45, 20, 255)
            elif ly == 1:
                c = (176, 114, 56, 255)
            elif ly == 7:
                c = (112, 68, 32, 255)
            else:
                r = max(110, min(176, 148 + g * 2))
                gr = max(65, min(115, 92 + int(g * 1.4)))
                b = max(28, min(62, 44 + g))
                c = (r, gr, b, 255)
            px[x, y] = c
    return im


def make_silo_slats() -> Image.Image:
    """32x32 Warm horizontal wooden slats with subtle brass nails for Agriculture Silo."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        ly = y % 8
        for x in range(32):
            g = ((x * 5 + y * 11) % 5) - 2
            if ly == 0:
                c = (94, 58, 24, 255)
            elif ly == 1:
                c = (204, 142, 68, 255)
            elif ly == 7:
                c = (132, 86, 38, 255)
            else:
                r = max(145, min(204, 178 + g * 2))
                gr = max(92, min(144, 118 + int(g * 1.5)))
                b = max(36, min(68, 52 + g))
                c = (r, gr, b, 255)
            px[x, y] = c
    for nx in (3, 28):
        for ny in (4, 12, 20, 28):
            px[nx, ny] = (224, 184, 88, 255)
            px[nx + 1, ny + 1] = (104, 72, 28, 255)
    return im


def make_brushed_steel_shell() -> Image.Image:
    """32x32 Brushed light-grey horizontal steel panels for Industrial Fluid Reservoir."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        ly = y % 8
        for x in range(32):
            g = ((x * 13 + y * 5) % 5) - 2
            if ly == 0:
                v = 112
            elif ly == 1:
                v = 194
            elif ly == 7:
                v = 138
            else:
                v = 166 + g
            px[x, y] = (v - 2, v, v + 5, 255)
    return im


def make_copper_port() -> Image.Image:
    """32x32 Warm orange-copper pipe port & chute texture."""
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            g = ((x * 7 + y * 9) % 5) - 2
            if x in (0, 31) or y in (0, 31):
                c = (118, 54, 22, 255)
            elif x == 1 or y == 1:
                c = (232, 146, 76, 255)
            else:
                r = max(160, min(230, 198 + g * 2))
                gr = max(82, min(136, 108 + g))
                b = max(32, min(64, 46 + g))
                c = (r, gr, b, 255)
            px[x, y] = c
    return im


def make_reservoir_controller() -> Image.Image:
    """32x32 Dark iron control plate with bright green status bar."""
    im = make_riveted_steel()
    d = ImageDraw.Draw(im)
    d.rectangle([5, 11, 26, 20], fill=(24, 26, 30, 255), outline=(88, 94, 104, 255))
    d.rectangle([7, 13, 24, 18], fill=(64, 224, 72, 255))
    d.line([7, 13, 24, 13], fill=(148, 255, 152, 255))
    return im


def make_silo_controller() -> Image.Image:
    """16x16 Dark iron side control box with 2 bright yellow bars and orange trim."""
    im = make_riveted_steel().resize((16, 16), Image.NEAREST)
    d = ImageDraw.Draw(im)
    d.rectangle([2, 2, 13, 11], fill=(26, 28, 32, 255), outline=(84, 90, 100, 255))
    d.rectangle([4, 4, 11, 5], fill=(242, 204, 44, 255))
    d.rectangle([4, 8, 11, 9], fill=(242, 204, 44, 255))
    d.rectangle([1, 12, 14, 14], fill=(208, 110, 44, 255))
    return im


# ---------------------------------------------------------------------------
# Quad-only OBJ Builder
# ---------------------------------------------------------------------------

class ObjBuilder:
    def __init__(self, mtllib: str):
        self.mtllib = mtllib
        self.verts = []
        self.uvs = []
        self.groups = {}  # (group, mat) -> list of ((v, vt) x 4)

    def _v(self, x: float, y: float, z: float) -> int:
        self.verts.append((x, y, z))
        return len(self.verts)

    def _vt(self, u: float, v: float) -> int:
        self.uvs.append((u, v))
        return len(self.uvs)

    def add_quad(self, group: str, mat: str, pts, uv_rect=(0.0, 0.0, 1.0, 1.0)) -> None:
        u0, v0, u1, v1 = uv_rect
        vis = [self._v(*p) for p in pts]
        vtis = [self._vt(u0, v0), self._vt(u1, v0), self._vt(u1, v1), self._vt(u0, v1)]
        self.groups.setdefault((group, mat), []).append(list(zip(vis, vtis)))

    def add_box(self, group: str, mat: str, x0: float, y0: float, z0: float,
                x1: float, y1: float, z1: float,
                skip_faces=(), uv_scale=1.0) -> None:
        dx = max(0.25, (x1 - x0) * uv_scale)
        dy = max(0.25, (y1 - y0) * uv_scale)
        dz = max(0.25, (z1 - z0) * uv_scale)
        faces = {
            "north": ([(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)], (0, 0, dx, dy)),
            "south": ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, dx, dy)),
            "west":  ([(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], (0, 0, dz, dy)),
            "east":  ([(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)], (0, 0, dz, dy)),
            "up":    ([(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)], (0, 0, dx, dz)),
            "down":  ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, 0, dx, dz)),
        }
        for name, (pts, uv) in faces.items():
            if name not in skip_faces:
                self.add_quad(group, mat, pts, uv)

    def add_legs(self, group: str, mat: str, top_y: float) -> None:
        corners = [(-0.9375, -0.9375), (1.5625, -0.9375), (-0.9375, 1.5625), (1.5625, 1.5625)]
        for lx, lz in corners:
            self.add_box(group, mat, lx - 0.0625, 0.0, lz - 0.0625, lx + 0.4375, 0.125, lz + 0.4375)
            self.add_box(group, mat, lx, 0.125, lz, lx + 0.375, top_y, lz + 0.375)

    def add_frame_3xHx3(self, group: str, mat: str, y_min: float, y_max: float, band_ys) -> None:
        # 4 corner columns
        cols = [(-1.0, -1.0), (1.8125, -1.0), (-1.0, 1.8125), (1.8125, 1.8125)]
        for cx, cz in cols:
            self.add_box(group, mat, cx, y_min, cz, cx + 0.1875, y_max, cz + 0.1875)
        # Top and bottom rims + top deck
        self.add_box(group, mat, -1.0, y_min, -1.0, 2.0, y_min + 0.25, 2.0)
        self.add_box(group, mat, -1.0, y_max - 0.25, -1.0, 2.0, y_max, 2.0)
        # Intermediate horizontal bands
        for by in band_ys:
            self.add_box(group, mat, -0.98, by, -0.98, 1.98, by + 0.1875, 1.98)

    def add_hatch(self, group: str, mat: str, x0: float, y0: float, z0: float, x1: float, z1: float) -> None:
        self.add_box(group, mat, x0, y0, z0, x1, y0 + 0.125, z1)
        cx = (x0 + x1) * 0.5
        cz = (z0 + z1) * 0.5
        self.add_box(group, mat, cx - 0.1875, y0 + 0.125, cz - 0.0625, cx + 0.1875, y0 + 0.1875, cz + 0.0625)

    def add_sight_glass(self, frame_group: str, frame_mat: str, glass_mat: str,
                        x0: float, x1: float, y0: float, y1: float, z_front: float) -> None:
        bw = 0.0625
        # Left, right, top, bottom bezel
        self.add_box(frame_group, frame_mat, x0 - bw, y0 - bw, z_front - 0.0625, x0, y1 + bw, z_front + 0.0625)
        self.add_box(frame_group, frame_mat, x1, y0 - bw, z_front - 0.0625, x1 + bw, y1 + bw, z_front + 0.0625)
        self.add_box(frame_group, frame_mat, x0, y1, z_front - 0.0625, x1, y1 + bw, z_front + 0.0625)
        self.add_box(frame_group, frame_mat, x0, y0 - bw, z_front - 0.0625, x1, y0, z_front + 0.0625)
        # Front glass pane
        self.add_quad("glass", glass_mat, [
            (x0, y0, z_front + 0.03),
            (x1, y0, z_front + 0.03),
            (x1, y1, z_front + 0.03),
            (x0, y1, z_front + 0.03),
        ], (0.0, 0.0, 1.0, 1.0))

    def add_copper_port(self, group: str, mat: str, cx: float, cy: float, z0: float, z1: float) -> None:
        self.add_box(group, mat, cx - 0.1875, cy - 0.1875, z0, cx + 0.1875, cy + 0.1875, z1)

    def write(self, path: Path) -> None:
        lines = [f"mtllib {self.mtllib}"]
        for x, y, z in self.verts:
            lines.append(f"v {x:.5f} {y:.5f} {z:.5f}")
        for u, v in self.uvs:
            lines.append(f"vt {u:.5f} {v:.5f}")
        for (group, mat), faces in self.groups.items():
            lines.append(f"g {group}")
            lines.append(f"usemtl {mat}")
            for face in faces:
                toks = " ".join(f"{vi}/{vti}" for vi, vti in face)
                lines.append(f"f {toks}")
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")


# ---------------------------------------------------------------------------
# Model Builders
# ---------------------------------------------------------------------------

def build_agricultural_reservoir() -> None:
    b = ObjBuilder("agricultural_reservoir.mtl")
    # Full-height plank cabinet with a steel plinth and continuous corner posts.
    b.add_box("tank_body", "wood", -0.9375, 0.25, -0.9375, 1.9375, 4.5625, 1.9375)
    b.add_frame_3xHx3("tank_body", "steel", 0.0, 4.8125, [2.25, 3.4375])
    for x in (-0.0625, 1.0625):
        b.add_box("hatches", "steel", x - 0.4375, 4.8125, 0.0625, x + 0.4375, 4.875, 0.9375)
        b.add_box("hatches", "steel", x - 0.375, 4.875, 0.125, x + 0.375, 4.90625, 0.875)
        for foot in (x - 0.1875, x + 0.125):
            b.add_box("hatches", "steel", foot, 4.90625, 0.4375, foot + 0.0625, 4.96875, 0.5625)
        b.add_box("hatches", "steel", x - 0.1875, 4.96875, 0.4375, x + 0.1875, 5.0, 0.5625)
    # 2 continuous sight-glasses
    b.add_sight_glass("tank_body", "steel", "glass", -0.3125, 0.1875, 1.5, 4.375, 1.96)
    b.add_sight_glass("tank_body", "steel", "glass", 0.8125, 1.3125, 1.5, 4.375, 1.96)
    # 2 copper ports + green status controller
    for x in (-0.0625, 1.0625):
        b.add_box("ports", "steel", x - 0.25, 0.9375, 1.9375, x + 0.25, 1.4375, 2.0)
        b.add_box("ports", "copper", x - 0.1875, 1.0, 2.0, x + 0.1875, 1.0625, 2.1875)
        b.add_box("ports", "copper", x - 0.1875, 1.3125, 2.0, x + 0.1875, 1.375, 2.1875)
        for wall in (x - 0.1875, x + 0.125):
            b.add_box("ports", "copper", wall, 1.0625, 2.0, wall + 0.0625, 1.3125, 2.1875)
    b.add_box("controller", "controller", 0.25, 1.0625, 1.9375, 0.75, 1.375, 2.125)

    b.write(MODELS_DIR / "agricultural_reservoir.obj")
    (MODELS_DIR / "agricultural_reservoir.mtl").write_text(
        "\n".join([
            "# Crop Manager - Unified Agricultural Reservoir 3x5x3",
            "newmtl steel",
            "map_Kd cropmanager:blocks/reservoir_32_steel",
            "newmtl wood",
            "map_Kd cropmanager:blocks/reservoir_32_wood",
            "newmtl glass",
            "map_Kd cropmanager:blocks/water_tower_glass",
            "newmtl copper",
            "map_Kd cropmanager:blocks/reservoir_32_copper",
            "newmtl controller",
            "map_Kd cropmanager:blocks/reservoir_32_controller",
        ]) + "\n",
        encoding="utf-8",
    )


def build_fluid_tank() -> None:
    b = ObjBuilder("fluid_tank.mtl")
    # Brushed steel panels run from the plinth to the lid, inside the riveted frame.
    b.add_box("tank_body", "iron_plate", -0.9375, 0.25, -0.9375, 1.9375, 4.5625, 1.9375)
    b.add_frame_3xHx3("tank_body", "steel", 0.0, 4.8125, [1.1875, 2.375, 3.5625])
    b.add_box("hatches", "steel", 0.0625, 4.8125, 0.0625, 0.9375, 4.875, 0.9375)
    b.add_box("hatches", "steel", 0.125, 4.875, 0.125, 0.875, 4.90625, 0.875)
    for x in (0.3125, 0.625):
        b.add_box("hatches", "steel", x, 4.90625, 0.4375, x + 0.0625, 4.96875, 0.5625)
    b.add_box("hatches", "steel", 0.3125, 4.96875, 0.4375, 0.6875, 5.0, 0.5625)
    # The renderer uses the glass quad to position and clip the fluid overlay.
    b.add_sight_glass("tank_body", "steel", "glass", 0.25, 0.75, 1.5, 4.375, 1.96)
    b.add_box("ports", "steel", 0.25, 0.9375, 1.9375, 0.75, 1.4375, 2.0)
    b.add_box("ports", "copper", 0.3125, 1.0, 2.0, 0.6875, 1.0625, 2.1875)
    b.add_box("ports", "copper", 0.3125, 1.3125, 2.0, 0.6875, 1.375, 2.1875)
    for x in (0.3125, 0.625):
        b.add_box("ports", "copper", x, 1.0625, 2.0, x + 0.0625, 1.3125, 2.1875)

    b.write(MODELS_DIR / "fluid_tank.obj")
    (MODELS_DIR / "fluid_tank.mtl").write_text(
        "\n".join([
            "# Crop Manager - Unified Industrial Fluid Reservoir 3x5x3",
            "newmtl steel",
            "map_Kd cropmanager:blocks/fluid_tank_hd_steel",
            "newmtl iron_plate",
            "map_Kd cropmanager:blocks/fluid_tank_hd_shell",
            "newmtl glass",
            "map_Kd cropmanager:blocks/water_tower_glass",
            "newmtl copper",
            "map_Kd cropmanager:blocks/fluid_tank_hd_copper",
        ]) + "\n",
        encoding="utf-8",
    )


def build_agricultural_silo() -> None:
    b = ObjBuilder("agricultural_silo.mtl")
    steel = "water_tower_iron_plate"
    b.add_legs("legs", steel, 2.0)
    # Sloped hopper leaves clear space below the raised outlet.
    upper = [(-0.8125, 2.0, -0.8125), (1.8125, 2.0, -0.8125),
             (1.8125, 2.0, 1.8125), (-0.8125, 2.0, 1.8125)]
    lower = [(0.1875, 0.75, 0.1875), (0.8125, 0.75, 0.1875),
             (0.8125, 0.75, 0.8125), (0.1875, 0.75, 0.8125)]
    for i in range(4):
        j = (i + 1) % 4
        b.add_quad("hopper", "silo_hopper_sheet", [lower[j], lower[i], upper[i], upper[j]],
                   (0, 0, 2, 1))
    b.add_box("hopper", steel, 0.125, 0.625, 0.125, 0.875, 0.78125, 0.875)
    b.add_box("ports", "silo_copper_sheet", 0.25, 0.4375, 0.25, 0.75, 0.625, 0.75)

    # Tall wooden-slat body (Y: 2.0 .. 6.8125)
    b.add_box("silo_body", "silo_body_sheet", -0.9375, 2.25, -0.9375, 1.9375, 6.5625, 1.9375)
    b.add_frame_3xHx3("silo_body", steel, 2.0, 6.8125, [6.3125])
    # Raised slat edges and exposed fasteners on all four faces.
    for y in (2.5, 3.125, 3.75, 4.375, 5.0, 5.625):
        b.add_box("slat_trim", "silo_body_sheet", -0.8125, y, 1.9375, 1.8125, y + 0.125, 1.984375)
        b.add_box("slat_trim", "silo_body_sheet", -0.8125, y, -0.984375, 1.8125, y + 0.125, -0.9375)
        b.add_box("slat_trim", "silo_body_sheet", -0.984375, y, -0.8125, -0.9375, y + 0.125, 1.8125)
        b.add_box("slat_trim", "silo_body_sheet", 1.9375, y, -0.8125, 1.984375, y + 0.125, 1.8125)
        for offset in (-0.625, 1.5625):
            for edge in (-0.984375, 1.984375):
                inset = -0.015625 if edge < 0 else 0
                outer = edge + inset
                b.add_box("fasteners", steel, offset, y + 0.03125, outer,
                          offset + 0.0625, y + 0.09375, outer + 0.015625)
                b.add_box("fasteners", steel, outer, y + 0.03125, offset,
                          outer + 0.015625, y + 0.09375, offset + 0.0625)

    # Wooden-inlaid top hatch (Y: 6.8125 .. 7.0)
    b.add_box("hatches", steel, -0.0625, 6.8125, -0.0625, 1.0625, 6.9375, 1.0625)
    b.add_box("hatches", "silo_roof_sheet", 0.0625, 6.875, 0.0625, 0.9375, 6.96875, 0.9375)
    for x in (0.3125, 0.625):
        b.add_box("hatches", steel, x, 6.96875, 0.4375, x + 0.0625, 6.984375, 0.5625)
    b.add_box("hatches", steel, 0.3125, 6.984375, 0.4375, 0.6875, 7.0, 0.5625)
    b.add_box("hatches", "silo_copper_sheet", 0.4375, 6.84375, 1.0625, 0.5625, 6.9375, 1.125)

    # Side control box with 2 yellow indicator bars on front-right leg + conduits
    b.add_box("controller", "water_tower_iron_plate", 1.5625, 1.6875, 1.875, 1.6875, 2.0625, 1.96875)
    b.add_box("controller", "water_tower_iron_plate", 1.75, 1.6875, 1.875, 1.875, 2.0625, 1.96875)
    b.add_box("controller", "silo_controller", 1.5, 1.0625, 1.625, 1.9375, 1.6875, 2.0625)
    # Frame the grain gauge without entering its glass rectangle.
    for x in (1.53125, 1.875):
        b.add_box("gauge_trim", steel, x, 1.21875, 2.0625, x + 0.03125, 1.65625, 2.0725)
    for y in (1.21875, 1.625):
        b.add_box("gauge_trim", steel, 1.5625, y, 2.0625, 1.875, y + 0.03125, 2.0725)
    # Connect the existing item icon's backing plate to the frame, behind the icon.
    b.add_box("plaque", steel, 0.8125, 0.3125, 1.875, 1.9375, 0.8125, 1.9375)
    b.add_box("plaque", steel, 0.8125, 0.3125, 1.9375, 1.3125, 0.8125, 2.0625)
    # Thin level glass strip on side of control box
    b.add_quad("glass", "glass", [
        (1.5625, 1.25, 2.075),
        (1.875, 1.25, 2.075),
        (1.875, 1.625, 2.075),
        (1.5625, 1.625, 2.075),
    ], (0.0, 0.0, 1.0, 1.0))

    b.write(MODELS_DIR / "agricultural_silo.obj")
    (MODELS_DIR / "agricultural_silo.mtl").write_text(
        "\n".join([
            "# Crop Manager - Unified Agriculture Silo 3x7x3",
            "newmtl water_tower_iron_plate",
            "map_Kd cropmanager:blocks/water_tower_iron_plate",
            "newmtl silo_body_sheet",
            "map_Kd cropmanager:blocks/silo_body_sheet",
            "newmtl silo_hopper_sheet",
            "map_Kd cropmanager:blocks/silo_hopper_sheet",
            "newmtl silo_copper_sheet",
            "map_Kd cropmanager:blocks/silo_copper_sheet",
            "newmtl silo_roof_sheet",
            "map_Kd cropmanager:blocks/silo_roof_sheet",
            "newmtl silo_controller",
            "map_Kd cropmanager:blocks/silo_controller",
            "newmtl glass",
            "map_Kd cropmanager:blocks/water_tower_glass",
        ]) + "\n",
        encoding="utf-8",
    )


def main() -> None:
    steel = make_riveted_steel()
    wood = make_oak_planks()
    slats = make_silo_slats()
    shell = make_brushed_steel_shell()
    copper = make_copper_port()
    res_ctrl = make_reservoir_controller()
    silo_ctrl = make_silo_controller()

    # Agricultural Reservoir 32x32 textures
    save_rgba_png(BLOCKS_DIR / "reservoir_32_steel.png", steel)
    save_rgba_png(BLOCKS_DIR / "reservoir_32_wood.png", wood)
    save_rgba_png(BLOCKS_DIR / "reservoir_32_copper.png", copper)
    save_rgba_png(BLOCKS_DIR / "reservoir_32_controller.png", res_ctrl)

    # Industrial Fluid Reservoir 32x32 textures
    save_rgba_png(BLOCKS_DIR / "fluid_tank_hd_steel.png", steel)
    save_rgba_png(BLOCKS_DIR / "fluid_tank_hd_shell.png", shell)
    save_rgba_png(BLOCKS_DIR / "fluid_tank_hd_copper.png", copper)

    # Agriculture Silo textures (16x16 per AssetIntegrityTest)
    save_rgba_png(BLOCKS_DIR / "water_tower_iron_plate.png", steel.resize((16, 16), Image.NEAREST))
    slats_16 = slats.resize((16, 16), Image.NEAREST)
    copper_16 = copper.resize((16, 16), Image.NEAREST)
    save_rgba_png(BLOCKS_DIR / "silo_body_sheet.png", slats_16)
    save_rgba_png(BLOCKS_DIR / "silo_hopper_sheet.png", slats_16)
    save_rgba_png(BLOCKS_DIR / "silo_roof_sheet.png", slats_16)
    save_rgba_png(BLOCKS_DIR / "silo_copper_sheet.png", copper_16)
    save_rgba_png(BLOCKS_DIR / "silo_controller.png", silo_ctrl)

    build_agricultural_reservoir()
    build_fluid_tank()
    build_agricultural_silo()
    print("Generated unified 32x32 textures and OBJ/MTL models for all 3 multiblocks.")


if __name__ == "__main__":
    main()
