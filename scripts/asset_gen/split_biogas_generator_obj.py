#!/usr/bin/env python3
"""Split biogas_generator.obj into static body + 3 rotating part OBJs with reindexed v/vt."""
from pathlib import Path

MODELS_DIR = Path(__file__).resolve().parents[2] / "src/main/resources/assets/cropmanager/models/block"
BODY_OBJ = MODELS_DIR / "biogas_generator.obj"

PARTS = {
    "turbo_wheel": {75, 76},
    "coupling_shaft": {77, 78, 79},
    "alternator_rotor": {91, 92},
}


def parse_cubes(obj_path: Path):
    lines = [l.strip() for l in obj_path.read_text(encoding="utf-8").splitlines() if l.strip()]
    cubes = []
    vs, vts, fs = [], [], []
    for l in lines:
        if l.startswith("v "):
            if fs:
                cubes.append((vs, vts, fs))
                vs, vts, fs = [], [], []
            vs.append(l)
        elif l.startswith("vt "):
            vts.append(l)
        elif l.startswith("f "):
            parts = l.split()[1:]
            local_face = []
            for p in parts:
                vi, vti = (int(x) for x in p.split("/"))
                local_face.append((vi, vti))
            fs.append(local_face)
    if fs:
        cubes.append((vs, vts, fs))
    return cubes


def write_part(out_obj: Path, out_mtl: Path, mtl_name: str, cubes_subset):
    out_lines = [
        f"# Biogas Generator part: {out_obj.stem}",
        f"mtllib {out_mtl.name}",
        "usemtl generator",
    ]
    v_off = 0
    vt_off = 0
    for global_idx, (vs, vts, fs) in cubes_subset:
        # Compute minimum 1-based vertex/vt index used by this cube to convert to 0-based local
        min_v = min(vi for face in fs for vi, _ in face)
        min_vt = min(vti for face in fs for _, vti in face)
        out_lines.extend(vs)
        out_lines.extend(vts)
        for face in fs:
            tokens = [f"{v_off + (vi - min_v) + 1}/{vt_off + (vti - min_vt) + 1}" for vi, vti in face]
            out_lines.append("f " + " ".join(tokens))
        v_off += len(vs)
        vt_off += len(vts)

    out_obj.write_text("\n".join(out_lines) + "\n", encoding="utf-8")
    out_mtl.write_text(
        "# Crop Manager - Biogas Generator material library\n"
        f"newmtl {mtl_name}\n"
        "Ka 1.000 1.000 1.000\n"
        "Kd 1.000 1.000 1.000\n"
        "d 1.0\n"
        "map_Kd cropmanager:blocks/biogas_generator_obj\n",
        encoding="utf-8",
    )


def main():
    cubes = parse_cubes(BODY_OBJ)
    assert len(cubes) == 97, f"Expected 97 cubes in combined OBJ, found {len(cubes)}"
    animated = set().union(*PARTS.values())
    static_cubes = [(i, c) for i, c in enumerate(cubes) if i not in animated]
    write_part(BODY_OBJ, MODELS_DIR / "biogas_generator.mtl", "generator", static_cubes)
    for part_name, indices in PARTS.items():
        subset = [(i, cubes[i]) for i in sorted(indices)]
        write_part(
            MODELS_DIR / f"biogas_generator_{part_name}.obj",
            MODELS_DIR / f"biogas_generator_{part_name}.mtl",
            "generator",
            subset,
        )
    print(f"Split complete: static={len(static_cubes)}, " + ", ".join(f"{k}={len(v)}" for k, v in PARTS.items()))


if __name__ == "__main__":
    main()
