"""Build an original heavy biogas engine and its animated radiator fan."""
import math
from generate_unified_multiblocks import MODELS_DIR, ObjBuilder


MATERIALS = {
    "frame": "fluid_tank_hd_steel",
    "cast": "fluid_tank_hd_shell",
    "copper": "fluid_tank_hd_copper",
    "grille": "water_tower_iron_plate",
    "terminal": "biogas_generator",
}


def ring(mesh, group, material, center, inner, outer, start, end, axis="z"):
    """Extrude a hollow octagonal flange that keeps its opening visible."""
    def point(radius, theta, depth):
        u, v = radius * math.cos(theta), radius * math.sin(theta)
        if axis == "x":
            return center[0] + depth, center[1] + v, center[2] + u
        return center[0] + u, center[1] + v, center[2] + depth

    for i in range(8):
        a, b = (i + 0.5) * math.tau / 8, (i + 1.5) * math.tau / 8
        for r1, d1, r2, d2 in (
            (outer, start, outer, end), (inner, end, inner, start),
            (inner, start, outer, start), (outer, end, inner, end),
        ):
            mesh.add_quad(group, material, [
                point(r1, a, d1), point(r1, b, d1), point(r2, b, d2), point(r2, a, d2),
            ])


def build():
    mesh = ObjBuilder("biogas_generator.mtl")
    box = mesh.add_box
    for x in (-0.9375, 1.5):
        box("skid", "frame", x, 0, -1.9375, x + 0.4375, 0.375, 2.9375)
    for z in (-1.875, 0.25, 2.375):
        box("crossmember", "frame", -0.5, 0.125, z, 1.5, 0.375, z + 0.375)

    box("crankcase", "cast", -0.625, 0.375, -0.75, 1.625, 1.625, 1.75)
    box("radiator", "frame", -0.5, 0.375, 1.75, 1.5, 2.625, 2.75)
    box("radiator_recess", "grille", -0.4, 1.1, 2.75, 1.4, 2.525, 2.78125)
    ring(mesh, "fan_shroud", "cast", (0.5, 1.8125, 2.78125), 0.59, 0.725, 0, 0.1875)
    box("cable_terminal", "frame", 0.125, 0.3125, 2.75, 0.875, 0.6875, 2.96875)
    box("cable_contact", "terminal", 0.3125, 0.3125, 2.96875, 0.6875, 0.6875, 3)
    for z in (-0.625, 0.125, 0.875):
        box("cylinder_heads", "cast", -0.5625, 1.625, z, 1.5625, 2.375, z + 0.625)
        box("head_covers", "frame", -0.625, 2.375, z, 1.625, 2.5625, z + 0.625)
        for y in (1.75, 1.9375, 2.125):
            box("cooling_fins", "frame", -0.6875, y, z - 0.025, 1.6875, y + 0.0625, z + 0.65)
    box("service_rail", "frame", 0.25, 2.5625, -0.6875, 0.75, 2.6875, 1.75)
    box("exhaust", "frame", 1.0625, 2.5625, -0.625, 1.375, 2.9375, -0.3125)
    box("exhaust_cap", "cast", 1, 2.9375, -0.6875, 1.4375, 3, -0.25)

    box("alternator", "cast", -0.5, 0.375, -1.6875, 1.5, 2.125, -0.75)
    for z in (-1.625, -1.375, -1.125, -0.875):
        box("alternator_ribs", "frame", -0.625, 0.4375, z, 1.625, 2.25, z + 0.09375)
    box("rear_intake", "frame", 0.125, 1.125, -1.875, 0.875, 1.875, -1.6875)
    ring(mesh, "rear_gas_socket", "copper", (0.5, 1.5, -2), 0.181, 0.33, 0, 0.125)
    for edge, inner in ((-1, -0.625), (2, 1.625)):
        sign = 1 if inner > edge else -1
        ring(mesh, "side_gas_socket", "copper", (edge, 1.5, 0.5), 0.181, 0.33, 0, sign * 0.16, "x")
        ring(mesh, "gas_manifold", "cast", (edge, 1.5, 0.5), 0.181, 0.25, sign * 0.16, inner - edge, "x")
    return mesh


def build_fan():
    fan = ObjBuilder("biogas_generator_fan.mtl")
    fan.add_box("hub", "copper", 0.37, 1.6825, 2.875, 0.63, 1.9425, 2.96)
    for blade in range(6):
        angle = blade * math.tau / 6
        points = []
        for distance, direction in ((0.11, 0), (0.53, 0.18), (0.53, 0.59), (0.11, 0.55)):
            t = angle + direction
            points.append((0.5 + distance * math.cos(t), 1.8125 + distance * math.sin(t), 2.89))
        fan.add_quad("blades", "cast", points)
    return fan


if __name__ == "__main__":
    for name, model in (("biogas_generator", build()), ("biogas_generator_fan", build_fan())):
        model.write(MODELS_DIR / (name + ".obj"))
        materials = sorted({material for _, material in model.groups})
        (MODELS_DIR / (name + ".mtl")).write_text(
            "".join(f"newmtl {k}\nmap_Kd cropmanager:blocks/{MATERIALS[k]}\n" for k in materials),
            encoding="utf-8",
        )
