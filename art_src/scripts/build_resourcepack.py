"""Builds the IC2-style resource pack (machines + items) into resourcepack/ and dist/ as a zip.

Usage: python art_src/scripts/build_resourcepack.py
"""
import json
import os
import shutil
import zipfile
from PIL import Image

import gen_machine_textures as machines
import gen_item_textures as items

PACK = "resourcepack/IC2-Agronomy-Expansion-IC2-Style"
TEX = os.path.join(PACK, "assets/cropmanager/textures")
SRC = "src/main/resources/assets/cropmanager/textures"


def main():
    if os.path.isdir(PACK):
        shutil.rmtree(PACK)
    os.makedirs(os.path.join(TEX, "blocks"))
    os.makedirs(os.path.join(TEX, "items"))
    count = 0
    for name in machines.MACHINES:
        for face in machines.ALL_FACES:
            for suffix in ("", ".mcmeta"):
                rel = os.path.relpath(machines.face_path(os.path.join(SRC, "blocks"), name, face) + suffix,
                                      os.path.join(SRC, "blocks"))
                src = os.path.join(SRC, "blocks", rel)
                if os.path.exists(src):
                    dst = os.path.join(TEX, "blocks", rel)
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    shutil.copy(src, dst)
                    count += 1
    for name in items.BUILDERS:
        shutil.copy(os.path.join(SRC, "items", name + ".png"), os.path.join(TEX, "items", name + ".png"))
        count += 1
    with open(os.path.join(PACK, "pack.mcmeta"), "w", encoding="utf-8") as fh:
        json.dump({"pack": {"pack_format": 3,
                            "description": "IC2: Agronomy Expansion - IC2-style machine & item textures (16x16)"}}, fh, indent=2)
    icon = Image.open(os.path.join(TEX, "blocks", "crop_manager_front.png")).convert("RGBA").resize((128, 128), Image.NEAREST)
    icon.save(os.path.join(PACK, "pack.png"))
    os.makedirs("dist", exist_ok=True)
    zpath = "dist/IC2-Agronomy-Expansion-IC2-Style-ResourcePack.zip"
    with zipfile.ZipFile(zpath, "w", zipfile.ZIP_DEFLATED) as z:
        for root, _, files in os.walk(PACK):
            for f in files:
                full = os.path.join(root, f)
                z.write(full, os.path.relpath(full, PACK).replace(os.sep, "/"))
    print(f"{count} textures -> {zpath}")


if __name__ == "__main__":
    main()
