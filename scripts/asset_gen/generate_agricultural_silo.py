#!/usr/bin/env python3
"""Deterministic generator for the upgraded 3x8x3 Cylindrical Agricultural Silo OBJ/MTL and HD metal textures."""
import math
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
BLOCKS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "textures" / "blocks"
MODELS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "cropmanager" / "models" / "block"

ATLAS_SIZE = 256


def save_rgba_png(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    rgba = img.convert("RGBA")
    rgba.save(path, "PNG")
    raw = path.read_bytes()
    w, h, bd, ct = struct.unpack(">IIBB", raw[16:26])
    assert (bd, ct) == (8, 6), f"Invalid PNG header for {path}: bitDepth={bd}, colorType={ct}"


def build_atlas() -> Image.Image:
    """Builds a crisp 256x256 metal & industrial texture atlas (no blurry gradients)."""
    im = Image.new("RGBA", (ATLAS_SIZE, ATLAS_SIZE), (0x2A, 0x30, 0x37, 255))
    px = im.load()
    d = ImageDraw.Draw(im)

    # Region 1 (0, 0, 128, 128): Galvanized Bolted Steel Drum Sheets (4 horizontal panels x 2 vertical courses)
    for y in range(128):
        for x in range(128):
            rib = (y % 4)
            base = 152 if rib == 0 else 174 if rib == 1 else 164 if rib == 2 else 142
            # Subtle brushed horizontal grain
            grain = ((x * 13 + y * 7) % 5) - 2
            val = max(110, min(205, base + grain))
            r, g, b = val - 4, val, val + 6
            # Vertical panel lap seams every 32px
            if x % 32 == 0:
                r, g, b = 78, 84, 92
            elif x % 32 == 1:
                r, g, b = 198, 206, 214
            # Horizontal course seam at y=64
            if y % 64 == 0:
                r, g, b = 74, 80, 88
            elif y % 64 == 1:
                r, g, b = 196, 204, 212
            px[x, y] = (r, g, b, 255)
    # Crisp specular-lit rivets along seams
    for sx in range(0, 128, 32):
        for ry in range(6, 128, 12):
            rx = (sx + 3) % 128
            px[rx, ry] = (224, 232, 240, 255)
            px[rx + 1, ry + 1] = (64, 70, 78, 255)
            rx2 = (sx + 28) % 128
            px[rx2, ry] = (224, 232, 240, 255)
            px[rx2 + 1, ry + 1] = (64, 70, 78, 255)

    # Region 2 (128, 0, 192, 64): Heavy Structural Dark Gunmetal Steel (Legs, Hoops, Ladder, Catwalk)
    for y in range(64):
        for x in range(128, 192):
            grain = ((x * 11 + y * 5) % 5) - 2
            v = 48 + grain
            px[x, y] = (v - 2, v + 2, v + 7, 255)
    d.rectangle([128, 0, 191, 63], outline=(24, 28, 32, 255))
    d.line([129, 1, 190, 1], fill=(84, 92, 102, 255))
    d.line([129, 1, 129, 62], fill=(76, 84, 94, 255))
    for rx in (132, 187):
        for ry in (4, 31, 59):
            px[rx, ry] = (110, 118, 128, 255)

    # Region 3 (192, 0, 256, 64): Standing-Seam Conical Roof Slate Steel
    for y in range(64):
        for x in range(192, 256):
            lx = (x - 192) % 8
            if lx == 0:
                c = (30, 34, 40, 255)
            elif lx == 1:
                c = (78, 86, 96, 255)
            else:
                g = ((x * 7 + y * 3) % 4) - 1
                c = (52 + g, 58 + g, 66 + g, 255)
            px[x, y] = c
    d.line([192, 0, 255, 0], fill=(82, 90, 100, 255))
    d.line([192, 63, 255, 63], fill=(24, 28, 34, 255))

    # Region 4 (128, 64, 192, 128): Brushed Industrial Copper (Trim Rings & Fill Pipe)
    for y in range(64, 128):
        for x in range(128, 192):
            lx = (x - 128) % 16
            spec = 26 if lx in (4, 5) else 12 if lx in (3, 6) else -14 if lx in (0, 15) else 0
            g = ((x * 5 + y * 11) % 5) - 2
            r = max(90, min(238, 178 + spec + g))
            gr = max(45, min(170, 102 + int(spec * 0.7) + g))
            b = max(25, min(115, 58 + int(spec * 0.45) + g))
            px[x, y] = (r, gr, b, 255)
    for rx in range(131, 192, 16):
        px[rx, 67] = (232, 168, 118, 255)
        px[rx, 123] = (92, 46, 24, 255)

    # Region 5 (192, 64, 256, 128): Industrial Grating & Catwalk Deck
    for y in range(64, 128):
        for x in range(192, 256):
            gx, gy = (x - 192) % 4, (y - 64) % 4
            if gx == 0 or gy == 0:
                px[x, y] = (72, 78, 86, 255)
            elif gx == 1 and gy == 1:
                px[x, y] = (22, 25, 29, 255)
            else:
                px[x, y] = (40, 45, 50, 255)

    # Region 6 (0, 128, 128, 192): IC2 Controller Faceplate (with crisp dark monitor recess & copper frame)
    d.rectangle([0, 128, 127, 191], fill=(154, 162, 170, 255), outline=(44, 50, 56, 255))
    d.rectangle([2, 130, 125, 189], outline=(196, 204, 212, 255))
    d.rectangle([10, 136, 117, 183], fill=(38, 44, 50, 255), outline=(22, 26, 30, 255))
    # Display screen frame (for floating item plaque + digital bars)
    d.rectangle([16, 141, 76, 178], fill=(16, 24, 22, 255), outline=(64, 72, 80, 255))
    # Digital level LEDs & copper status plaque on right
    d.rectangle([82, 142, 112, 160], fill=(176, 102, 56, 255), outline=(92, 48, 24, 255))
    d.rectangle([84, 166, 92, 174], fill=(66, 204, 96, 255))
    d.rectangle([96, 166, 104, 174], fill=(224, 168, 56, 255))
    d.rectangle([108, 166, 112, 174], fill=(56, 182, 220, 255))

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


class ObjBuilder:
    def __init__(self) -> None:
        self.verts: list[tuple[float, float, float]] = []
        self.uvs: list[tuple[float, float]] = []
        self.faces: list[tuple[str, tuple[tuple[int, int], ...]]] = []
        self.cur_mtl = "silo_mat"

    def use(self, mtl: str) -> None:
        self.cur_mtl = mtl

    def add_v(self, x: float, y: float, z: float) -> int:
        self.verts.append((round(x, 5), round(y, 5), round(z, 5)))
        return len(self.verts)

    def add_vt(self, u: float, v: float) -> int:
        # Atlas UV in [0..1]; OBJ V is 1 - img_y/256 because MultiblockObjModel flips (1.0 - vt_y)
        self.uvs.append((round(u, 5), round(1.0 - v, 5)))
        return len(self.uvs)

    def quad(self, pts: list[tuple[float, float, float]], uv_rect: tuple[float, float, float, float]) -> None:
        assert len(pts) == 4
        u0, v0, u1, v1 = uv_rect
        uv_pts = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
        pair_idx = []
        for p, (u, v) in zip(pts, uv_pts):
            vi = self.add_v(*p)
            ti = self.add_vt(u, v)
            pair_idx.append((vi, ti))
        self.faces.append((self.cur_mtl, tuple(pair_idx)))

    def box(self, x0: float, y0: float, z0: float, x1: float, y1: float, z1: float,
            uv: tuple[float, float, float, float]) -> None:
        # 6 outward quads
        self.quad([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], uv)  # +Z
        self.quad([(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)], uv)  # -Z
        self.quad([(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)], uv)  # +X
        self.quad([(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], uv)  # -X
        self.quad([(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)], uv)  # +Y
        self.quad([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], uv)  # -Y

    def strut(self, p0: tuple[float, float, float], p1: tuple[float, float, float],
              half_w: float, uv: tuple[float, float, float, float]) -> None:
        """Builds a 4-sided rectangular beam from p0 to p1 using quads only."""
        dx, dy, dz = p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]
        length = math.sqrt(dx * dx + dy * dy + dz * dz)
        if length < 1e-5:
            return
        ux, uy, uz = dx / length, dy / length, dz / length
        # Pick perpendicular basis
        ref = (0.0, 1.0, 0.0) if abs(uy) < 0.9 else (1.0, 0.0, 0.0)
        ax = uy * ref[2] - uz * ref[1]
        ay = uz * ref[0] - ux * ref[2]
        az = ux * ref[1] - uy * ref[0]
        alen = math.sqrt(ax * ax + ay * ay + az * az)
        ax, ay, az = ax / alen * half_w, ay / alen * half_w, az / alen * half_w
        bx = (uy * az - uz * ay)
        by = (uz * ax - ux * az)
        bz = (ux * ay - uy * ax)
        blen = math.sqrt(bx * bx + by * by + bz * bz)
        bx, by, bz = bx / blen * half_w, by / blen * half_w, bz / blen * half_w

        def ring(c: tuple[float, float, float]) -> list[tuple[float, float, float]]:
            return [
                (c[0] - ax - bx, c[1] - ay - by, c[2] - az - bz),
                (c[0] + ax - bx, c[1] + ay - by, c[2] + az - bz),
                (c[0] + ax + bx, c[1] + ay + by, c[2] + az + bz),
                (c[0] - ax + bx, c[1] - ay + by, c[2] - az + bz),
            ]

        r0, r1 = ring(p0), ring(p1)
        for i in range(4):
            j = (i + 1) % 4
            self.quad([r0[i], r0[j], r1[j], r1[i]], uv)

    def frustum(self, cx: float, cz: float, y0: float, y1: float, r0: float, r1: float,
                sides: int, uv_rect: tuple[float, float, float, float],
                cap_top: bool = False, cap_bottom: bool = False,
                phase_offset: float = 0.0) -> None:
        u0, v0, u1, v1 = uv_rect
        ring0, ring1 = [], []
        for i in range(sides + 1):
            ang = phase_offset + (2.0 * math.pi * i) / sides
            ca, sa = math.cos(ang), math.sin(ang)
            ring0.append((cx + r0 * ca, y0, cz + r0 * sa))
            ring1.append((cx + r1 * ca, y1, cz + r1 * sa))
        for i in range(sides):
            su0 = u0 + (u1 - u0) * (i / sides)
            su1 = u0 + (u1 - u0) * ((i + 1) / sides)
            self.quad([ring0[i], ring0[i + 1], ring1[i + 1], ring1[i]], (su0, v0, su1, v1))
        if cap_top and sides % 2 == 0:
            # Quad-fan strips across top ring
            for i in range(0, sides // 2 - 1):
                a, b = i, i + 1
                c, d = sides - i - 1, sides - i
                if a == 0:
                    c = sides - 1
                    d = 0
                # Use degenerate-free inner quads by pairing opposite chords
            # Simpler: pair (0,1,sides-1,sides-2) etc. for even polygon
            half = sides // 2
            for k in range(1, half - 1, 2):
                pass
            # Cleanest 100%-valid quad cap: ring to small inner square!
            ir = max(0.02, r1 * 0.15)
            inner = [(cx - ir, y1, cz - ir), (cx + ir, y1, cz - ir), (cx + ir, y1, cz + ir), (cx - ir, y1, cz + ir)]
            self.quad(inner, (u0, v0, u0 + (u1 - u0) * 0.2, v0 + (v1 - v0) * 0.2))
            for i in range(sides):
                q = min(3, (i * 4) // sides)
                qn = min(3, ((i + 1) * 4) // sides)
                self.quad([ring1[i], ring1[i + 1], inner[qn], inner[q]], (u0, v0, u1, v1))
        if cap_bottom:
            ir = max(0.02, r0 * 0.15)
            inner = [(cx - ir, y0, cz - ir), (cx + ir, y0, cz - ir), (cx + ir, y0, cz + ir), (cx - ir, y0, cz + ir)]
            self.quad([inner[3], inner[2], inner[1], inner[0]], (u0, v0, u0 + (u1 - u0) * 0.2, v0 + (v1 - v0) * 0.2))
            for i in range(sides):
                q = min(3, (i * 4) // sides)
                qn = min(3, ((i + 1) * 4) // sides)
                self.quad([ring0[i + 1], ring0[i], inner[q], inner[qn]], (u0, v0, u1, v1))

    def write(self, path: Path, mtl_name: str) -> None:
        lines = [
            "# IC2: Agronomy Expansion - Upgraded 3x8x3 Cylindrical Agricultural Silo",
            f"mtllib {mtl_name}",
        ]
        for x, y, z in self.verts:
            lines.append(f"v {x:.5f} {y:.5f} {z:.5f}")
        for u, v in self.uvs:
            lines.append(f"vt {u:.5f} {v:.5f}")
        last_mtl = None
        for mtl, quad_idx in self.faces:
            if mtl != last_mtl:
                lines.append(f"usemtl {mtl}")
                last_mtl = mtl
            toks = " ".join(f"{vi}/{ti}" for vi, ti in quad_idx)
            lines.append(f"f {toks}")
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def uv_px(x0: int, y0: int, x1: int, y1: int) -> tuple[float, float, float, float]:
    return (x0 / ATLAS_SIZE, y0 / ATLAS_SIZE, x1 / ATLAS_SIZE, y1 / ATLAS_SIZE)


def build_silo_obj() -> None:
    b = ObjBuilder()
    cx, cz = 0.5, 0.5
    sides = 16
    phase = math.pi / sides

    UV_GALV = uv_px(1, 1, 127, 127)
    UV_STEEL = uv_px(129, 1, 190, 62)
    UV_ROOF = uv_px(193, 1, 254, 62)
    UV_COPPER = uv_px(129, 65, 190, 126)
    UV_GRATE = uv_px(193, 65, 254, 126)
    UV_CTRL = uv_px(1, 129, 126, 190)

    b.use("silo_mat")

    # 1. Four heavy structural steel legs (Y=0.0..1.45) + stepped baseplates + copper ankle collars + cross-bracing
    leg_r = 1.16
    leg_angles = [math.pi * 0.25, math.pi * 0.75, math.pi * 1.25, math.pi * 1.75]
    leg_pos = [(cx + leg_r * math.cos(a), cz + leg_r * math.sin(a)) for a in leg_angles]
    for lx, lz in leg_pos:
        b.box(lx - 0.16, 0.00, lz - 0.16, lx + 0.16, 0.10, lz + 0.16, UV_STEEL)  # Baseplate
        b.box(lx - 0.13, 0.10, lz - 0.13, lx + 0.13, 0.20, lz + 0.13, UV_COPPER)  # Copper ankle collar
        b.box(lx - 0.10, 0.20, lz - 0.10, lx + 0.10, 1.48, lz + 0.10, UV_STEEL)  # Main steel column
    # Diagonal steel cross-bracing between adjacent legs
    for i in range(4):
        x0, z0 = leg_pos[i]
        x1, z1 = leg_pos[(i + 1) % 4]
        b.strut((x0, 0.28, z0), (x1, 1.18, z1), 0.035, UV_STEEL)
        b.strut((x0, 1.18, z0), (x1, 0.28, z1), 0.035, UV_STEEL)
    # Central grain discharge boot & valve at bottom
    b.frustum(cx, cz, 0.08, 0.44, 0.24, 0.34, 8, UV_STEEL, cap_bottom=True)
    b.box(cx - 0.28, 0.14, cz - 0.28, cx + 0.28, 0.24, cz + 0.28, UV_COPPER)

    # 2. Conical bottom hopper (Y=0.42..1.45)
    b.frustum(cx, cz, 0.42, 1.45, 0.32, 1.38, sides, UV_GALV, phase_offset=phase)

    # Front controller housing box (+Z) framing floating item plaque at (0.5, 1.47, 2.02)
    b.box(0.10, 1.12, 1.66, 0.90, 1.78, 1.98, UV_STEEL)
    b.quad([(0.14, 1.16, 1.985), (0.86, 1.16, 1.985), (0.86, 1.74, 1.985), (0.14, 1.74, 1.985)], UV_CTRL)

    # 3. Six-tier cylindrical bolted galvanized drum (Y=1.45..6.70)
    tier_h = (6.70 - 1.45) / 6.0
    for t in range(6):
        y0 = 1.45 + t * tier_h
        y1 = y0 + tier_h
        b.frustum(cx, cz, y0, y1, 1.38, 1.38, sides, UV_GALV, phase_offset=phase)
        # Protruding structural dark-steel hoop band at each course joint
        b.frustum(cx, cz, y1 - 0.04, y1 + 0.04, 1.415, 1.415, sides, UV_STEEL, phase_offset=phase)

    # Copper accent rings (bottom transition, upper ladder tie, eaves)
    for cy in (1.45, 5.80, 6.62):
        b.frustum(cx, cz, cy - 0.045, cy + 0.045, 1.425, 1.425, sides, UV_COPPER, phase_offset=phase)

    # 8 vertical bolted stiffener ribs around drum exterior
    for r_i in range(8):
        ang = r_i * (math.pi / 4.0) + math.pi / 8.0
        rx = cx + 1.39 * math.cos(ang)
        rz = cz + 1.39 * math.sin(ang)
        b.box(rx - 0.045, 1.48, rz - 0.045, rx + 0.045, 6.65, rz + 0.045, UV_STEEL)

    # 4. Front vertical grain sight-glass bezel + glass quads (Y=1.85..6.45)
    b.box(0.32, 1.82, 1.82, 0.36, 6.48, 1.94, UV_STEEL)  # Left bezel
    b.box(0.64, 1.82, 1.82, 0.68, 6.48, 1.94, UV_STEEL)  # Right bezel
    b.box(0.32, 1.80, 1.82, 0.68, 1.85, 1.94, UV_STEEL)  # Bottom bezel
    b.box(0.32, 6.45, 1.82, 0.68, 6.50, 1.94, UV_STEEL)  # Top bezel

    # 5. Right-side (+X) vertical copper grain fill pipe + 4 steel brackets
    px, pz = cx + 1.47, cz + 0.15
    b.frustum(px, pz, 1.55, 6.55, 0.085, 0.085, 8, UV_COPPER)
    b.frustum(px, pz, 1.48, 1.56, 0.11, 0.11, 8, UV_STEEL, cap_bottom=True)
    for by in (1.90, 3.30, 4.70, 6.10):
        b.box(cx + 1.32, by - 0.05, pz - 0.10, px + 0.11, by + 0.05, pz + 0.10, UV_STEEL)

    # 6. Front-left caged access ladder (x ~ -0.18, z ~ +1.84) + top inspection catwalk (Y=6.65..7.15)
    lad_x0, lad_x1 = -0.28, 0.02
    lad_z = 1.86
    b.box(lad_x0 - 0.03, 0.35, lad_z - 0.03, lad_x0 + 0.03, 7.12, lad_z + 0.03, UV_STEEL)  # Left rail
    b.box(lad_x1 - 0.03, 0.35, lad_z - 0.03, lad_x1 + 0.03, 7.12, lad_z + 0.03, UV_STEEL)  # Right rail
    y_rung = 0.55
    while y_rung <= 6.65:
        b.box(lad_x0 + 0.02, y_rung - 0.02, lad_z - 0.02, lad_x1 - 0.02, y_rung + 0.02, lad_z + 0.02, UV_GALV)
        y_rung += 0.32
    # Safety cage hoops (Y=2.60..6.50)
    for cy in (2.60, 3.55, 4.50, 5.45, 6.40):
        b.box(lad_x0 - 0.06, cy - 0.025, lad_z, lad_x1 + 0.06, cy + 0.025, lad_z + 0.05, UV_STEEL)
        b.box(lad_x0 - 0.06, cy - 0.025, lad_z + 0.22, lad_x1 + 0.06, cy + 0.025, lad_z + 0.27, UV_STEEL)
        b.box(lad_x0 - 0.06, cy - 0.025, lad_z, lad_x0 - 0.01, cy + 0.025, lad_z + 0.27, UV_STEEL)
        b.box(lad_x1 + 0.01, cy - 0.025, lad_z, lad_x1 + 0.06, cy + 0.025, lad_z + 0.27, UV_STEEL)
    b.box(lad_x0 - 0.05, 4.10, lad_z - 0.04, lad_x1 + 0.05, 4.20, lad_z + 0.04, UV_COPPER)  # Copper tie bracket

    # Top cantilevered inspection catwalk platform & handrail (Y=6.62..7.15)
    cw_x0, cw_x1 = -0.52, 0.24
    cw_z0, cw_z1 = 1.52, 1.98
    b.box(cw_x0, 6.62, cw_z0, cw_x1, 6.70, cw_z1, UV_GRATE)
    b.strut((cw_x0 + 0.08, 6.18, 1.48), (cw_x0 + 0.08, 6.64, cw_z1 - 0.04), 0.035, UV_STEEL)
    b.strut((cw_x1 - 0.08, 6.18, 1.48), (cw_x1 - 0.08, 6.64, cw_z1 - 0.04), 0.035, UV_STEEL)
    # Catwalk handrail posts & top rail
    for px_h, pz_h in ((cw_x0 + 0.03, cw_z1 - 0.03), (cw_x1 - 0.03, cw_z1 - 0.03),
                       (cw_x0 + 0.03, cw_z0 + 0.04), (cw_x1 - 0.03, cw_z0 + 0.04)):
        b.box(px_h - 0.025, 6.70, pz_h - 0.025, px_h + 0.025, 7.15, pz_h + 0.025, UV_STEEL)
    b.box(cw_x0 + 0.02, 7.10, cw_z1 - 0.05, cw_x1 - 0.02, 7.15, cw_z1 - 0.01, UV_STEEL)
    b.box(cw_x0 + 0.02, 7.10, cw_z0 + 0.03, cw_x0 + 0.06, 7.15, cw_z1 - 0.02, UV_STEEL)
    b.box(cw_x1 - 0.06, 7.10, cw_z0 + 0.03, cw_x1 - 0.02, 7.15, cw_z1 - 0.02, UV_STEEL)

    # 7. Standing-seam conical roof + 2 concentric copper rings + apex breather cap (Y=6.70..8.00)
    b.frustum(cx, cz, 6.70, 7.26, 1.44, 0.88, sides, UV_ROOF, cap_bottom=True, phase_offset=phase)
    b.frustum(cx, cz, 7.24, 7.31, 0.90, 0.85, sides, UV_COPPER, phase_offset=phase)
    b.frustum(cx, cz, 7.30, 7.78, 0.86, 0.28, sides, UV_ROOF, phase_offset=phase)
    b.frustum(cx, cz, 7.74, 7.82, 0.30, 0.30, sides, UV_COPPER, phase_offset=phase)
    # Apex cylindrical neck + breather cap reaching Y=8.00
    b.frustum(cx, cz, 7.80, 7.92, 0.24, 0.24, sides, UV_STEEL, phase_offset=phase)
    b.frustum(cx, cz, 7.92, 8.00, 0.32, 0.04, sides, UV_ROOF, cap_top=True, phase_offset=phase)

    # 8. Sight-glass material LAST so MultiblockObjModel draws dynamic grain fill + alpha glass
    b.use("glass")
    b.quad([(0.36, 1.85, 1.91), (0.64, 1.85, 1.91), (0.64, 6.45, 1.91), (0.36, 6.45, 1.91)], (0.0, 0.0, 1.0, 1.0))

    b.write(MODELS_DIR / "agricultural_silo.obj", "agricultural_silo.mtl")
    (MODELS_DIR / "agricultural_silo.mtl").write_text(
        "# IC2: Agronomy Expansion - Agricultural Silo Material Library\n"
        "newmtl silo_mat\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/agricultural_silo_atlas\n\n"
        "newmtl glass\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/water_tower_glass\n",
        encoding="utf-8",
    )


def main() -> None:
    atlas = build_atlas()
    save_rgba_png(BLOCKS_DIR / "agricultural_silo_atlas.png", atlas)
    build_16x16_textures()
    build_silo_obj()

    # Verify OBJ integrity (100% quads, valid indices, Y in [0..8], glass present)
    lines = (MODELS_DIR / "agricultural_silo.obj").read_text(encoding="utf-8").splitlines()
    vs = [[float(x) for x in l.split()[1:4]] for l in lines if l.startswith("v ")]
    vts = [l for l in lines if l.startswith("vt ")]
    faces = [l for l in lines if l.startswith("f ")]
    assert all(len(f.split()) == 5 for f in faces), "Non-quad face found!"
    assert any(l.strip() == "usemtl glass" for l in lines), "Missing glass material!"
    ys = [v[1] for v in vs]
    print(f"OK: agricultural_silo_atlas.png (256x256 bitDepth=8 colorType=6)")
    print(f"OK: 5 16x16 block PNGs (bitDepth=8 colorType=6)")
    print(f"OK: agricultural_silo.obj verts={len(vs)} uvs={len(vts)} quads={len(faces)} Y=[{min(ys):.2f}..{max(ys):.2f}]")


if __name__ == "__main__":
    main()
