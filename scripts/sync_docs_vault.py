#!/usr/bin/env python3
"""
Sincronizador determinístico do Vault Obsidian de documentação viva (docs/vault/).

Lê diretamente a fonte única de verdade do projeto:
  - src/main/java/br/cropmanager/CropManager.java e demais classes Java
  - src/main/java/br/cropmanager/crop/CropRegistry.java
  - src/main/resources/assets/cropmanager/lang/{pt_br,en_us}.lang
  - src/main/resources/assets/cropmanager/{blockstates,models,textures}/
  - src/test/java/, src/runtimeTest/java/ e .agents/tests/
  - CHANGELOG.md

Uso:
  python scripts/sync_docs_vault.py          # Regenera o vault e copia PNGs
  python scripts/sync_docs_vault.py --check  # Regenera e valida integridade (exit 1 se falhar)
"""

from __future__ import annotations

import argparse
import json
import re
import shutil
import struct
import sys
from datetime import datetime
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Tuple

ROOT = Path(__file__).resolve().parents[1]
MODID = "cropmanager"

JAVA_ROOT = ROOT / "src/main/java/br/cropmanager"
ASSETS_ROOT = ROOT / f"src/main/resources/assets/{MODID}"
TEST_ROOT = ROOT / "src/test/java/br/cropmanager"
RUNTIME_TEST_ROOT = ROOT / "src/runtimeTest/java/br/cropmanager"
AGENTS_TESTS_ROOT = ROOT / ".agents/tests"
CHANGELOG_SRC = ROOT / "CHANGELOG.md"

VAULT_DIR = ROOT / "docs/vault"
VAULT_ASSETS_DIR = VAULT_DIR / "assets"

# Prioridade de chaves de textura ao inspecionar models JSON de blocos/itens
TEXTURE_KEY_PRIORITY = (
    "layer0",
    "front",
    "north",
    "all",
    "side",
    "top",
    "up",
    "end",
    "texture",
    "pane",
    "glass",
    "frame",
    "plank",
    "wall",
    "particle",
)

# Metadados estruturais dos multiblocos e estruturas suportadas pelo mod
STRUCTURES_SPEC = [
    {
        "id": "greenhouse_heater",
        "controller": "greenhouse_heater",
        "casing": "greenhouse_glass",
        "dimensions": "5×5×4 a 9×9×5 (medidas externas)",
        "blocks": "Piso contínuo, paredes vedadas, teto de vidro de estufa e um aquecedor voltado para dentro. Portas fechadas vedam as paredes.",
        "specs": "O aquecedor recebe até 32 HU/t pela traseira. O volume interno determina a reserva térmica. Aberturas aceleram o resfriamento. A Sonda vincula o aquecedor ao Monitor Agrícola.",
        "render_model": "Recinto construído com blocos comuns e reconhecido pelo aquecedor.",
    },
    {
        "id": "agricultural_reservoir",
        "controller": "agricultural_reservoir",
        "casing": "reservoir_casing",
        "dimensions": "3×5×3 (casco oco, 42 blocos)",
        "blocks": "`1× agricultural_reservoir` (controlador na base frontal) + `41× reservoir_casing`",
        "specs": "Coleta água de chuva/ambiente e distribui automaticamente para máquinas agrícolas próximas; vazão padrão `4.000 mB/s` (`8.000 mB/s` com `reservoir_pump`), suporta até 4 `reservoir_capacity` (+32.000 mB por tanque e por expansão), `reservoir_reserve` e Auto-Puxar (`autoInput`).",
        "render_model": "Modelo 3D OBJ/MTL com nível dinâmico de fluido (`agricultural_reservoir.obj`).",
    },
    {
        "id": "fluid_tank",
        "controller": "fluid_tank",
        "casing": "fluid_tank_casing",
        "dimensions": "3×5×3 (casco oco, 42 blocos)",
        "blocks": "`1× fluid_tank` (controlador) + `41× fluid_tank_casing`",
        "specs": "Tanque industrial octogonal de alta capacidade para qualquer fluido Forge/IC2; vazão padrão `8.000 mB/s`, suporta upgrades de capacidade, Auto-Puxar (`autoInput`) e saída por comparador Redstone.",
        "render_model": "Modelo 3D octogonal OBJ/MTL (`fluid_tank.obj`).",
    },
    {
        "id": "fuel_tank",
        "controller": "fuel_tank",
        "casing": "fuel_tank_casing",
        "dimensions": "3×3×5 horizontal (casco oco, 42 blocos)",
        "blocks": "`1× fuel_tank` (controlador) + `41× fuel_tank_casing`",
        "specs": "Tanque IBC horizontal para combustíveis e fluidos industriais; capacidade base `512.000 mB` (até `1.024.000 mB` com 8 `reservoir_capacity`), `0 EU`, vazão `16.000 mB/s`, configuração independente Pull/Push/Pull+Push/Fechada nas 6 faces e botões Auto-Puxar/Auto-Sair.",
        "render_model": "Modelo 3D IBC horizontal OBJ/MTL (`fuel_tank.obj`).",
    },
    {
        "id": "agricultural_silo",
        "controller": "agricultural_silo",
        "casing": "silo_casing",
        "dimensions": "3×8×3 (casco oco, 66 blocos)",
        "blocks": "`1× agricultural_silo` (controlador) + `65× silo_casing`",
        "specs": "Armazenamento massivo de colheitas e produtos agrícolas em item único com trava de filtro, Auto-Puxar (`autoInput`), automação por faces e sinal de comparador Redstone.",
        "render_model": "Modelo 3D OBJ/MTL (`agricultural_silo.obj`).",
    },
    {
        "id": "biogas_generator",
        "controller": "biogas_generator",
        "casing": "biogas_generator_casing",
        "dimensions": "3 de largura × 5 de profundidade × 3 de altura (45 blocos)",
        "blocks": "`1× biogas_generator` (controlador) + `44× biogas_generator_casing`",
        "specs": "Consome 1 mB de biogás por tick de geração e fornece até 128 EU/t (tier 2) pela frente. Recebe biogás nas flanges laterais e traseira.",
        "render_model": "Modelo 3D OBJ/MTL (`biogas_generator.obj`).",
    },
    {
        "id": "weed_ex_fabricator",
        "controller": "weed_ex_fabricator",
        "casing": "industrial_mixer_casing",
        "dimensions": "2×3×3 (18 blocos)",
        "blocks": "`1× weed_ex_fabricator` (controlador) + `17× industrial_mixer_casing`",
        "specs": "Misturador industrial Tier 3 EU que combina Extrato de Grin, água e Redstone Diluída para produzir Weed-EX em lote, com delegação de capabilities pelas carcaças.",
        "render_model": "Modelo 3D multiparte OBJ/MTL (`industrial_mixer_*.obj`).",
    },
    {
        "id": "hydroponic_chamber",
        "controller": "hydroponic_chamber",
        "casing": "hydroponic_chamber_part",
        "dimensions": "1×2×1 (Base + Cúpula integrada)",
        "blocks": "`1× hydroponic_chamber` (base Y+0) + `1× hydroponic_chamber_part` (cúpula integrada Y+1) + bloco de solo no slot interno (`SLOT_SOIL`)",
        "specs": "Estrutura compacta estilo *Garden Cloche* para cultivo fechado acelerado de sementes IC2 usando EU, água, fertilizante, solo interno e calor opcional; renderiza o solo e o cultivo crescendo em 3D dentro da cúpula.",
        "render_model": "Renderizador 3D `HydroponicChamberRenderer` na cúpula integrada.",
    },
]


def load_lang(path: Path) -> Dict[str, str]:
    data: Dict[str, str] = {}
    if not path.exists():
        return data
    for raw in path.read_text(encoding="utf-8", errors="replace").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        k, v = line.split("=", 1)
        data[k.strip()] = v.strip()
    return data


def read_mod_metadata() -> Tuple[str, str]:
    src = (JAVA_ROOT / "CropManager.java").read_text(encoding="utf-8", errors="replace")
    m_name = re.search(r'public\s+static\s+final\s+String\s+NAME\s*=\s*"([^"]+)"', src)
    m_ver = re.search(r'public\s+static\s+final\s+String\s+VERSION\s*=\s*"([^"]+)"', src)
    return (
        m_name.group(1) if m_name else "IC2: Agronomy Expansion",
        m_ver.group(1) if m_ver else "unknown",
    )


def png_dimensions(path: Path) -> Tuple[int, int]:
    try:
        with path.open("rb") as f:
            header = f.read(24)
        if len(header) >= 24 and header[:8] == b"\x89PNG\r\n\x1a\n":
            w, h = struct.unpack(">II", header[16:24])
            return w, h
    except OSError:
        pass
    return (0, 0)


def resolve_texture_from_model(model_rel: str, visited: Optional[set] = None) -> Optional[Path]:
    """Segue a cadeia de parent/textures em models/*.json para encontrar o melhor PNG em textures/."""
    if visited is None:
        visited = set()
    if model_rel in visited:
        return None
    visited.add(model_rel)

    if model_rel.startswith(f"{MODID}:"):
        model_rel = model_rel[len(MODID) + 1 :]
    if model_rel.startswith("minecraft:") or model_rel.startswith("builtin/"):
        return None

    model_path = ASSETS_ROOT / "models" / f"{model_rel}.json"
    if not model_path.exists():
        return None

    try:
        data = json.loads(model_path.read_text(encoding="utf-8", errors="replace"))
    except json.JSONDecodeError:
        return None

    textures = data.get("textures", {})
    candidates: List[Path] = []
    if isinstance(textures, dict):
        ordered_keys = list(TEXTURE_KEY_PRIORITY) + [
            k for k in textures.keys() if k not in TEXTURE_KEY_PRIORITY
        ]
        for key in ordered_keys:
            val = textures.get(key)
            if not isinstance(val, str) or val.startswith("#"):
                continue
            if val.startswith(f"{MODID}:"):
                tex_rel = val[len(MODID) + 1 :]
                tex_path = ASSETS_ROOT / "textures" / f"{tex_rel}.png"
                if tex_path.exists() and tex_path not in candidates:
                    candidates.append(tex_path)

    # Preferir texturas estáticas (w == h) quando houver alternativa; caso contrário usar a primeira
    for c in candidates:
        w, h = png_dimensions(c)
        if w > 0 and w == h:
            return c
    if candidates:
        return candidates[0]

    parent = data.get("parent")
    if isinstance(parent, str):
        return resolve_texture_from_model(parent, visited)
    return None


def resolve_png_for_entry(entry_id: str, is_block: bool) -> Optional[Path]:
    # 1. Modelo de item (representação oficial no inventário)
    p = resolve_texture_from_model(f"item/{entry_id}")
    if p:
        return p
    # 2. Modelo de bloco direto
    if is_block:
        p = resolve_texture_from_model(f"block/{entry_id}")
        if p:
            return p
        # 3. Primeiro modelo referenciado no blockstate
        bs_path = ASSETS_ROOT / "blockstates" / f"{entry_id}.json"
        if bs_path.exists():
            bs_text = bs_path.read_text(encoding="utf-8", errors="replace")
            for m in re.finditer(r'"model"\s*:\s*"([^"]+)"', bs_text):
                model_ref = m.group(1)
                if model_ref.startswith(f"{MODID}:"):
                    model_ref = "block/" + model_ref[len(MODID) + 1 :]
                elif ":" not in model_ref:
                    model_ref = "block/" + model_ref
                p = resolve_texture_from_model(model_ref)
                if p:
                    return p
    # 4. Busca direta por nome em textures/blocks ou textures/items
    for sub in (("blocks", "items") if is_block else ("items", "blocks")):
        direct = ASSETS_ROOT / "textures" / sub / f"{entry_id}.png"
        if direct.exists():
            return direct
        front = ASSETS_ROOT / "textures" / sub / f"{entry_id}_front.png"
        if front.exists():
            return front
    return None


def clean_md_cell(text: str) -> str:
    return text.replace("|", "\\|").replace("\r", "").replace("\n", " ").strip()


def collect_description(entry_id: str, lang_pt: Dict[str, str], is_block: bool) -> str:
    parts: List[str] = []

    def add_key(k: str) -> None:
        val = lang_pt.get(k, "").strip()
        if val:
            # Limpa formatações \n literais do Minecraft .lang
            val = val.replace("\\n", " ").strip()
            if val and val not in parts:
                parts.append(val)

    # Chaves principais do manual in-game e tooltips
    add_key(f"cropmanager.guide.{entry_id}.desc")
    add_key(f"cropmanager.guide.{entry_id}.info")
    add_key(f"cropmanager.{entry_id}_help")
    add_key(f"cropmanager.{entry_id}.help")
    add_key(f"cropmanager.upgrade_{entry_id.replace('_upgrade', '')}")
    add_key(f"cropmanager.{entry_id}_desc")
    add_key(f"cropmanager.{entry_id}_info")

    # Fallback inteligente para variantes conhecidas de grupo
    if not parts:
        if entry_id in ("wooden_sconce", "industrial_lantern", "glass_lamp"):
            add_key("cropmanager.guide.mounted_lights.info")
        elif entry_id.endswith("_pane"):
            base = entry_id[: -len("_pane")]
            add_key(f"cropmanager.{base}_help")
            add_key(f"cropmanager.guide.{base}.info")
        elif entry_id.endswith("_stairs"):
            base = entry_id[: -len("_stairs")]
            add_key(f"cropmanager.{base}_help")
            add_key(f"cropmanager.guide.{base}.info")
        elif entry_id == "agricultural_manual":
            add_key("cropmanager.guide.tooltip")
            add_key("cropmanager.guide.home.desc")
        elif entry_id == "upgrade_linker":
            add_key("cropmanager.chest.upgrade_linker.tooltip")
            add_key("cropmanager.upgrade_linker.help")
        elif entry_id == "portable_crop_database":
            add_key("cropmanager.chest.portable.tooltip")
            add_key("cropmanager.guide.portable_crop_database.desc")
        elif entry_id == "crop_database_chest":
            add_key("cropmanager.guide.crop_database_chest.desc")
            add_key("cropmanager.guide.crop_database_chest.info")
        elif entry_id == "agricultural_probe":
            add_key("cropmanager.probe_link_help")

    if not parts and entry_id.endswith('_casing'):
        base = entry_id[: -len('_casing')]
        add_key(f'cropmanager.{base}_help')
        add_key(f'cropmanager.guide.{base}.desc')

    # Último recurso: buscar qualquer chave no pt_br.lang contendo o ID com sufixo desc/help/info/tooltip
    if not parts:
        for k, v in lang_pt.items():
            if entry_id in k and any(
                suf in k for suf in (".desc", ".info", "_help", ".help", "tooltip")
            ):
                val = v.replace("\\n", " ").strip()
                if val and val not in parts:
                    parts.append(val)

    return " ".join(parts).strip()


def categorize_item(item_id: str) -> str:
    if item_id in ("agricultural_manual", "agricultural_probe", "crossing_tool", "portable_crop_database", "upgrade_linker"):
        return "Ferramentas, Manuais e Terminais"
    if "upgrade" in item_id or item_id.startswith("reservoir_"):
        return "Upgrades de Máquinas e Multiblocos"
    if item_id in ("organic_compost", "catalytic_fertilizer", "mutagenic_powder"):
        return "Fertilizantes e Genética"
    return "Materiais, Lâminas e Sementes"


def categorize_block(block_id: str) -> str:
    if block_id in ("crop_manager", "advanced_crop_manager", "agricultural_monitor", "crop_database_chest",
                    "machine_manager", "hybrid_fiber_cable", "surface_redstone_wire"):
        return "Automação, Monitoramento e Banco de Sementes"
    if block_id in (
        "electric_composter",
        "grin_grinder",
        "grin_extractor",
        "weed_ex_fabricator",
        "seed_analyzer",
        "hydroponic_chamber",
        "hydroponic_chamber_part",
        "gene_transposer",
        "weed_ex_crusher",
        "weed_ex_primary_reactor",
        "weed_ex_maturation_reactor",
        "weed_ex_synthesizer",
        "weed_ex_pressurizer",
        "weed_ex_factory_top",
    ):
        return "Máquinas Elétricas (EU), Química e Genética"
    if block_id in ("biogas_weeder", "biogas_sprayer", "biogas_heat_burner", "thermal_pipe", "greenhouse_heater"):
        return "Biogás e Transporte Térmico (HU)"
    if block_id in (
        "agricultural_reservoir",
        "reservoir_casing",
        "fluid_tank",
        "fluid_tank_casing",
        "fuel_tank",
        "fuel_tank_casing",
        "agricultural_silo",
        "silo_casing",
        "biogas_generator",
        "biogas_generator_casing",
        "industrial_mixer_casing",
    ):
        return "Multiblocos e Cascas Estruturais"
    if "fluid_pipe" in block_id:
        return "Tubulação e Roteamento de Fluidos"
    if block_id in ("manual_composter", "sprinkler_mk1", "sprinkler_mk2", "sprinkler_mk3",
                    "overhead_irrigation_pipe", "hanging_sprinkler", "pollinator_hive", "radioactive_soil"):
        return "Irrigação, Polinização, Compostagem Manual e Solo"
    if "greenhouse_glass" in block_id:
        return "Estufas — Vidros, Painéis e Escadas"
    return "Estufas — Estruturas, Decoração e Iluminação"


def parse_crops(lang_pt: Dict[str, str]) -> List[Dict[str, str]]:
    registry_src = (JAVA_ROOT / "crop/CropRegistry.java").read_text(encoding="utf-8", errors="replace")
    radbloom_src = (JAVA_ROOT / "crop/RadbloomCropCard.java").read_text(encoding="utf-8", errors="replace")

    crops: List[Dict[str, str]] = []

    # Ordem oficial em ALL
    m_all = re.search(r"ALL\s*=\s*Collections\.unmodifiableList\(\s*Arrays\.asList\(([^)]+)\)", registry_src, re.S)
    order = [tok.strip() for tok in m_all.group(1).split(",")] if m_all else []

    # Mapear blocos de definição de cada constante em CropRegistry.java
    const_pattern = re.compile(
        r"public\s+static\s+final\s+(?:BaseCropCard|RadbloomCropCard)\s+(\w+)\s*=\s*new\s+(?:BaseCropCard|RadbloomCropCard)\s*\((.*?)\);\s*",
        re.S,
    )
    defs: Dict[str, str] = {m.group(1): m.group(2) for m in const_pattern.finditer(registry_src)}
    for constant, class_name in (("OSMIUM", "OsmiumCrop"), ("STARMETAL", "StarmetalCrop")):
        source = (JAVA_ROOT / f"crop/{class_name}.java").read_text(encoding="utf-8")
        defs[constant] = source.split("super(", 1)[1].split(");", 1)[0]

    for const_name in order:
        body = defs.get(const_name, "")
        if const_name == "RADBLOOM":
            crop_id = "radbloom"
            m_prop = re.search(r"new\s+CropProperties\(\s*(\d+)", radbloom_src)
            tier = m_prop.group(1) if m_prop else "7"
            m_attr = re.search(r'new\s+String\[\]\s*\{([^}]+)\}', radbloom_src)
            attrs = m_attr.group(1).replace('"', "").strip() if m_attr else "Radioactive, Rare, Catalyzed"
            catalyzed = "Sim"
            special = "Exige Solo Radioativo (`radioactive_soil`) abaixo; emite radiação (mitigada por traje Hazmat)."
        else:
            m_id = re.search(r'"([a-z0-9_]+)"', body)
            crop_id = m_id.group(1) if m_id else const_name.lower()
            m_prop = re.search(r"new\s+CropProperties\(\s*(\d+)", body)
            tier = m_prop.group(1) if m_prop else "?"
            m_attr = re.search(r'new\s+String\[\]\s*\{([^}]+)\}', body)
            attrs = m_attr.group(1).replace('"', "").strip() if m_attr else ""
            # Booleano catalisador (true/false após o lambda de drop)
            m_cat = re.search(r",\s*(true|false)\s*(?:,|$)", body)
            catalyzed = "Sim" if (m_cat and m_cat.group(1) == "true") else "Não"
            special_parts: List[str] = []
            m_below = re.findall(r'isBlockBelow\(([^)]+)\)', body)
            if m_below:
                cleaned = ", ".join(b.replace('"', "").replace("Blocks.", "") for b in m_below)
                special_parts.append(f"Subsolo: `{cleaned}`")
            m_light = re.search(r",\s*(?:true|false)\s*,\s*(\d+)\s*$", body)
            if m_light:
                special_parts.append(f"Emite luz nível {m_light.group(1)}")
            if crop_id == "bioreed":
                special_parts.append("Plantável diretamente com `bio_fiber`")
            elif crop_id == "weed_crop":
                special_parts.append("Plantável diretamente com `weed_seed`; não espalha praga")
            special = "; ".join(special_parts) if special_parts else "—"

        name_pt = (
            lang_pt.get(f"cropmanager.crop.{crop_id}")
            or lang_pt.get(f"cropmanager.guide.crop.{crop_id}.title")
            or crop_id
        )
        desc_parts = []
        for k in (
            f"cropmanager.guide.crop.{crop_id}.desc",
            f"cropmanager.guide.crop.{crop_id}.info",
        ):
            v = lang_pt.get(k, "").replace("\\n", " ").strip()
            if v and v not in desc_parts:
                desc_parts.append(v)
        desc = " ".join(desc_parts)

        # Textura do estágio maduro
        crops_tex_dir = ASSETS_ROOT / "textures/blocks/crops"
        png_path: Optional[Path] = None
        for stage in (4, 3, 2, 1, 0):
            cand = crops_tex_dir / f"{crop_id}_{stage}.png"
            if cand.exists():
                png_path = cand
                break

        crops.append(
            {
                "id": crop_id,
                "name_pt": name_pt,
                "tier": tier,
                "attrs": attrs,
                "catalyzed": catalyzed,
                "special": special,
                "desc": desc,
                "png": str(png_path) if png_path else "",
            }
        )
    return crops


def extract_first_javadoc(java_file: Path) -> str:
    text = java_file.read_text(encoding="utf-8", errors="replace")
    m = re.search(r"/\*\*(.*?)\*/\s*(?:@[\w.]+(?:\([^)]*\))?\s*)*(?:public|final|abstract|class|interface|enum)", text, re.S)
    if not m:
        return "Módulo de implementação do mod."
    raw = m.group(1)
    lines = []
    for line in raw.splitlines():
        line = re.sub(r"^\s*\*\s?", "", line).strip()
        if not line or line.startswith("@"):
            if lines:
                break
            continue
        lines.append(line)
        if line.endswith("."):
            break
    summary = " ".join(lines)
    summary = re.sub(r"\{@code\s+([^}]+)\}", r"`\1`", summary)
    summary = re.sub(r"<[^>]+>", "", summary)
    return summary.strip() or "Módulo de implementação do mod."


def classify_java_module(rel_path: str) -> str:
    if rel_path.startswith("projector/") or Path(rel_path).stem.startswith(("MultiblockProjector", "MultiblockBlueprint")):
        return "Projetor de Multiblocos"
    if rel_path.startswith("decoration/"):
        return "Blocos Decorativos da Estufa"
    if rel_path.startswith("chest/"):
        return "Baú de Dados de Cultivos e Terminal Portátil (`br.cropmanager.chest.*`)"
    if rel_path.startswith("crop/"):
        return "Cultivos Customizados IC2 (`br.cropmanager.crop.*`)"
    if rel_path.startswith("guide/"):
        return "Manual Agrícola In-Game (`br.cropmanager.guide.*`)"
    if rel_path.startswith("jei/"):
        return "Integração JEI / HEI (`br.cropmanager.jei.*`)"

    stem = Path(rel_path).stem
    if stem in ("CropManager", "ManagerConfig", "ManagerNetwork", "CommonProxy", "ClientProxy", "FarmTile", "PoweredMachineTile", "LegacyMigration", "LegacyRecoveryTile", "Ic2Reflection"):
        return "Núcleo, Configuração, Rede, Proxies e Migração"
    if any(k in stem for k in ("Manager", "Monitor", "ScanLogic", "AutomationRules", "AlarmLogic", "EnergyWarning", "CropSurvey", "AreaPreview", "AreaWidgets")):
        return "Automação de Lavoura, Varredura 3D e Monitoramento"
    if any(k in stem for k in ("Reservoir", "Storage", "Tank", "Silo", "MultiblockObj", "FluidPipe", "PressurizedPipe", "FluidRenderColors")):
        return "Multiblocos 3D e Logística de Fluidos/Armazenamento"
    if any(k in stem for k in ("Weeder", "Composter", "Grin", "WeedEx", "IndustrialMixer", "SeedAnalyzer", "Hydroponic", "VirtualCrop", "GeneTransposer", "Biogas", "ThermalPipe", "Equipment", "AgriculturalMachine")):
        return "Máquinas Elétricas (EU), Química, Biogás e Transporte Térmico"
    if any(k in stem for k in ("Greenhouse", "Decorative", "AgronomyFence", "Lantern", "Sprinkler", "OverheadIrrigation", "Pollinator", "RadioactiveSoil", "WeedPlanting")):
        return "Estufas, Irrigação, Polinização, Solo e Arquitetura"
    return "Itens, Ferramentas, Genética e Motor Visual de GUI"


def scan_junit_suites() -> Tuple[List[Dict[str, object]], int]:
    suites: List[Dict[str, object]] = []
    total_tests = 0
    for java_file in sorted(TEST_ROOT.rglob("*.java")):
        text = java_file.read_text(encoding="utf-8", errors="replace")
        test_methods = re.findall(r"^\s*@Test\b", text, re.MULTILINE)
        rel = java_file.relative_to(TEST_ROOT).as_posix()
        count = len(test_methods)
        total_tests += count
        is_helper = count == 0
        suites.append(
            {
                "name": java_file.stem,
                "rel": rel,
                "count": count,
                "is_helper": is_helper,
                "category": "Baú de Dados (`chest`)" if rel.startswith("chest/") else "Núcleo / Máquinas / Blocos",
                "summary": extract_first_javadoc(java_file),
            }
        )
    return suites, total_tests


def write_vault() -> Tuple[bool, List[str]]:
    mod_name, mod_version = read_mod_metadata()
    agora = datetime.now().strftime("%d/%m/%Y %H:%M")

    lang_pt = load_lang(ASSETS_ROOT / "lang/pt_br.lang")
    lang_en = load_lang(ASSETS_ROOT / "lang/en_us.lang")

    blockstates = sorted(p.stem for p in (ASSETS_ROOT / "blockstates").glob("*.json"))
    models_item = sorted(p.stem for p in (ASSETS_ROOT / "models/item").glob("*.json"))
    block_set = set(blockstates)
    item_ids = sorted(i for i in models_item if i not in block_set)

    VAULT_DIR.mkdir(parents=True, exist_ok=True)
    VAULT_ASSETS_DIR.mkdir(parents=True, exist_ok=True)

    # Limpar assets antigos antes de copiar os atuais (evita PNGs órfãos)
    for old_png in VAULT_ASSETS_DIR.glob("*.png"):
        old_png.unlink()

    warnings: List[str] = []
    copied_assets: Dict[str, str] = {}

    def stage_png(asset_key: str, src_path: Optional[Path]) -> str:
        if src_path and src_path.exists():
            dest_name = f"{asset_key}.png"
            shutil.copy2(src_path, VAULT_ASSETS_DIR / dest_name)
            copied_assets[asset_key] = dest_name
            return f"![[assets/{dest_name}\\|48]]"
        warnings.append(f"PNG ausente para `{asset_key}`")
        return "*(sem PNG)*"

    # ---- 1a. ITENS ----
    items_by_cat: Dict[str, List[Dict[str, str]]] = {}
    for item_id in item_ids:
        png = resolve_png_for_entry(item_id, is_block=False)
        img_md = stage_png(item_id, png)
        name_pt = lang_pt.get(f"item.{MODID}.{item_id}.name", item_id)
        name_en = lang_en.get(f"item.{MODID}.{item_id}.name", item_id)
        desc = collect_description(item_id, lang_pt, is_block=False)
        if not desc:
            warnings.append(f"Descrição ausente para item `{item_id}`")
            desc = "*(descrição pendente em `pt_br.lang`)*"
        cat = categorize_item(item_id)
        items_by_cat.setdefault(cat, []).append(
            {
                "id": item_id,
                "img": img_md,
                "name_pt": name_pt,
                "name_en": name_en,
                "desc": desc,
            }
        )

    # ---- 1b. BLOCOS ----
    blocks_by_cat: Dict[str, List[Dict[str, str]]] = {}
    for block_id in blockstates:
        png = resolve_png_for_entry(block_id, is_block=True)
        img_md = stage_png(block_id, png)
        name_pt = lang_pt.get(f"tile.{MODID}.{block_id}.name", block_id)
        name_en = lang_en.get(f"tile.{MODID}.{block_id}.name", block_id)
        desc = collect_description(block_id, lang_pt, is_block=True)
        if not desc:
            warnings.append(f"Descrição ausente para bloco `{block_id}`")
            desc = "*(descrição pendente em `pt_br.lang`)*"
        cat = categorize_block(block_id)
        blocks_by_cat.setdefault(cat, []).append(
            {
                "id": block_id,
                "img": img_md,
                "name_pt": name_pt,
                "name_en": name_en,
                "desc": desc,
            }
        )

    # ---- 1c. ESTRUTURAS / MULTIBLOCOS ----
    structures_rows: List[Dict[str, str]] = []
    for spec in STRUCTURES_SPEC:
        ctrl = spec["controller"]
        casing = spec["casing"]
        ctrl_img = f"![[assets/{ctrl}.png\\|48]]" if ctrl in copied_assets else stage_png(ctrl, resolve_png_for_entry(ctrl, True))
        casing_img = f"![[assets/{casing}.png\\|48]]" if casing in copied_assets else stage_png(casing, resolve_png_for_entry(casing, True))
        name_pt = lang_pt.get(f"tile.{MODID}.{ctrl}.name", ctrl)
        name_en = lang_en.get(f"tile.{MODID}.{ctrl}.name", ctrl)
        desc = collect_description(ctrl, lang_pt, is_block=True)
        structures_rows.append(
            {
                "id": spec["id"],
                "name_pt": name_pt,
                "name_en": name_en,
                "ctrl_img": ctrl_img,
                "casing_img": casing_img,
                "dimensions": spec["dimensions"],
                "blocks": spec["blocks"],
                "specs": spec["specs"],
                "render_model": spec["render_model"],
                "desc": desc,
            }
        )

    # ---- 1d. CULTIVOS ----
    crops = parse_crops(lang_pt)
    for c in crops:
        src = Path(c["png"]) if c["png"] else None
        c["img"] = stage_png(f"crop_{c['id']}", src)
        if not c["desc"]:
            warnings.append(f"Descrição ausente para cultivo `{c['id']}`")
            c["desc"] = "*(descrição pendente em `pt_br.lang`)*"

    # ---- 2. IMPLEMENTAÇÕES ----
    java_files = sorted(JAVA_ROOT.rglob("*.java"))
    modules: Dict[str, List[Tuple[str, str]]] = {}
    for jf in java_files:
        rel = jf.relative_to(JAVA_ROOT).as_posix()
        mod_group = classify_java_module(rel)
        modules.setdefault(mod_group, []).append((rel, extract_first_javadoc(jf)))

    # ---- 3. TESTES ----
    junit_suites, total_junit_tests = scan_junit_suites()
    active_junit_suites = [s for s in junit_suites if not s["is_helper"]]
    helper_files = [s for s in junit_suites if s["is_helper"]]
    runtime_files = sorted(RUNTIME_TEST_ROOT.rglob("*.java")) if RUNTIME_TEST_ROOT.exists() else []
    qa_files = sorted(AGENTS_TESTS_ROOT.iterdir()) if AGENTS_TESTS_ROOT.exists() else []

    # ================== ESCRITA DAS PÁGINAS DO VAULT ==================

    # 00-Home.md
    home_md = f"""---
title: "{mod_name} — Documentação Viva"
version: "{mod_version}"
updated: "{agora}"
tags: [home, cropmanager, documentacao]
---

# {mod_name} (`{MODID}`)

> **Versão:** `{mod_version}` · **Minecraft:** `1.12.2` (Forge / Cleanroom) · **IC2 Experimental:** `2.8.222-ex112`  
> **Última sincronização automática:** {agora}

Bem-vindo ao **Vault de Documentação Viva** do **{mod_name}**. Todas as páginas abaixo são geradas e sincronizadas automaticamente a partir do código-fonte, traduções, texturas PNG, suítes de teste e changelog.

---

## Resumo do Projeto

| Métrica | Quantidade | Página |
| :--- | :---: | :--- |
| **Itens** | {len(item_ids)} | [[01a-Itens]] |
| **Blocos** | {len(blockstates)} | [[01b-Blocos]] |
| **Estruturas / Multiblocos** | {len(structures_rows)} | [[01c-Estruturas]] |
| **Cultivos Customizados IC2** | {len(crops)} | [[01d-Cultivos]] |
| **Classes Java Implementadas** | {len(java_files)} | [[02-Implementacoes]] |
| **Suítes JUnit / Testes Unitários** | {len(active_junit_suites)} suítes / {total_junit_tests} testes | [[03-Testes]] |
| **Classes de Runtime Test (Cleanroom)** | {len(runtime_files)} | [[03-Testes]] |
| **PNGs Sincronizados no Vault** | {len(copied_assets)} | `docs/vault/assets/` |

---

## Navegação Principal

1. **[[01-Catalogo-Geral|Página 1 — Catálogo Completo (Itens, Blocos, Estruturas e Cultivos)]]**
   - [[01a-Itens|Itens ({len(item_ids)})]]
   - [[01b-Blocos|Blocos ({len(blockstates)})]]
   - [[01c-Estruturas|Estruturas e Multiblocos ({len(structures_rows)})]]
   - [[01d-Cultivos|Cultivos Customizados IC2 ({len(crops)})]]
2. **[[02-Implementacoes|Página 2 — Implementações e Arquitetura]]**
3. **[[03-Testes|Página 3 — Lista de Testes Existentes]]**
4. **[[04-Changelog|Página 4 — Changelog]]**
5. [[09-Revisão da alpha13|Revisão da alpha13 — correções e validação]]

---

## Atualização Contínua

Sempre que qualquer item, bloco, estrutura, implementação ou teste for alterado, execute:

```bash
python scripts/sync_catalog.py
python scripts/sync_docs_vault.py --check
```

Consulte a skill obrigatória `.agents/skills/cropmanager-docs-vault/SKILL.md` para o checklist completo de manutenção desta documentação.
"""
    (VAULT_DIR / "00-Home.md").write_text(home_md, encoding="utf-8")

    # 01-Catalogo-Geral.md
    cat_geral_md = f"""---
title: "Página 1 — Catálogo Geral"
version: "{mod_version}"
updated: "{agora}"
tags: [catalogo, itens, blocos, estruturas, cultivos]
---

# Página 1 — Catálogo Geral

Voltar para [[00-Home]].

Este índice reúne todos os elementos jogáveis do **{mod_name}** (`{mod_version}`), cada um com sua **textura PNG** e **descrição completa** sincronizada diretamente do mod.

| Seção | Total | Descrição |
| :--- | :---: | :--- |
| **[[01a-Itens\\|Itens]]** | {len(item_ids)} | Ferramentas, manuais, terminal portátil, upgrades, fertilizantes, materiais e sementes. |
| **[[01b-Blocos\\|Blocos]]** | {len(blockstates)} | Máquinas de automação, máquinas EU, linha química/Biogás, tubulação, estufas, iluminação e decoração. |
| **[[01c-Estruturas\\|Estruturas e Multiblocos]]** | {len(structures_rows)} | Reservatório Agrícola, Tanques Industriais, Silo, Gerador a Biogás e cúpula da Câmara Hidropônica. |
| **[[01d-Cultivos\\|Cultivos Customizados IC2]]** | {len(crops)} | Espécies customizadas registradas em `CropRegistry.ALL` com estágios, requisitos e drops. |
"""
    (VAULT_DIR / "01-Catalogo-Geral.md").write_text(cat_geral_md, encoding="utf-8")

    # 01a-Itens.md
    lines_items = [
        "---",
        f'title: "Catálogo de Itens ({len(item_ids)})"',
        f'version: "{mod_version}"',
        f'updated: "{agora}"',
        "tags: [catalogo, itens]",
        "---",
        "",
        f"# Catálogo de Itens ({len(item_ids)})",
        "",
        "Voltar para [[01-Catalogo-Geral]] · [[00-Home]].",
        "",
    ]
    for cat_name in (
        "Ferramentas, Manuais e Terminais",
        "Upgrades de Máquinas e Multiblocos",
        "Fertilizantes e Genética",
        "Materiais, Lâminas e Sementes",
    ):
        entries = items_by_cat.get(cat_name, [])
        if not entries:
            continue
        lines_items.append(f"## {cat_name} ({len(entries)})")
        lines_items.append("")
        lines_items.append("| PNG | ID | Nome (PT-BR / EN) | Descrição Completa |")
        lines_items.append("| :---: | :--- | :--- | :--- |")
        for e in entries:
            lines_items.append(
                f"| {e['img']} | `{e['id']}` | **{clean_md_cell(e['name_pt'])}**<br>_{clean_md_cell(e['name_en'])}_ | {clean_md_cell(e['desc'])} |"
            )
        lines_items.append("")
    (VAULT_DIR / "01a-Itens.md").write_text("\n".join(lines_items), encoding="utf-8")

    # 01b-Blocos.md
    lines_blocks = [
        "---",
        f'title: "Catálogo de Blocos ({len(blockstates)})"',
        f'version: "{mod_version}"',
        f'updated: "{agora}"',
        "tags: [catalogo, blocos]",
        "---",
        "",
        f"# Catálogo de Blocos ({len(blockstates)})",
        "",
        "Voltar para [[01-Catalogo-Geral]] · [[00-Home]].",
        "",
    ]
    block_cat_order = (
        "Automação, Monitoramento e Banco de Sementes",
        "Máquinas Elétricas (EU), Química e Genética",
        "Biogás e Transporte Térmico (HU)",
        "Multiblocos e Cascas Estruturais",
        "Tubulação e Roteamento de Fluidos",
        "Irrigação, Polinização, Compostagem Manual e Solo",
        "Estufas — Vidros, Painéis e Escadas",
        "Estufas — Estruturas, Decoração e Iluminação",
    )
    for cat_name in block_cat_order:
        entries = blocks_by_cat.get(cat_name, [])
        if not entries:
            continue
        lines_blocks.append(f"## {cat_name} ({len(entries)})")
        lines_blocks.append("")
        lines_blocks.append("| PNG | ID | Nome (PT-BR / EN) | Descrição Completa |")
        lines_blocks.append("| :---: | :--- | :--- | :--- |")
        for e in entries:
            lines_blocks.append(
                f"| {e['img']} | `{e['id']}` | **{clean_md_cell(e['name_pt'])}**<br>_{clean_md_cell(e['name_en'])}_ | {clean_md_cell(e['desc'])} |"
            )
        lines_blocks.append("")
    (VAULT_DIR / "01b-Blocos.md").write_text("\n".join(lines_blocks), encoding="utf-8")

    # 01c-Estruturas.md
    lines_struct = [
        "---",
        f'title: "Estruturas e Multiblocos ({len(structures_rows)})"',
        f'version: "{mod_version}"',
        f'updated: "{agora}"',
        "tags: [catalogo, estruturas, multiblocos]",
        "---",
        "",
        f"# Estruturas e Multiblocos ({len(structures_rows)})",
        "",
        "Voltar para [[01-Catalogo-Geral]] · [[00-Home]].",
        "",
        "| Controlador | Casca / Bloco | Estrutura | Dimensões | Composição |",
        "| :---: | :---: | :--- | :--- | :--- |",
    ]
    for s in structures_rows:
        lines_struct.append(
            f"| {s['ctrl_img']} | {s['casing_img']} | **{clean_md_cell(s['name_pt'])}** (`{s['id']}`)<br>_{clean_md_cell(s['name_en'])}_ | {clean_md_cell(s['dimensions'])} | {clean_md_cell(s['blocks'])} |"
        )
    lines_struct.append("")
    lines_struct.append("---")
    lines_struct.append("")
    lines_struct.append("## Detalhamento Técnico das Estruturas")
    lines_struct.append("")
    for s in structures_rows:
        lines_struct.append(f"### {s['name_pt']} (`{s['id']}`)")
        lines_struct.append("")
        lines_struct.append(f"{s['ctrl_img'].replace('\\|', '|')} {s['casing_img'].replace('\\|', '|')}")
        lines_struct.append("")
        lines_struct.append(f"- **Dimensões:** {s['dimensions']}")
        lines_struct.append(f"- **Composição:** {s['blocks']}")
        lines_struct.append(f"- **Especificações:** {s['specs']}")
        lines_struct.append(f"- **Renderização 3D:** {s['render_model']}")
        if s["desc"]:
            lines_struct.append(f"- **Descrição In-Game:** {s['desc']}")
        lines_struct.append("")
    (VAULT_DIR / "01c-Estruturas.md").write_text("\n".join(lines_struct), encoding="utf-8")

    # 01d-Cultivos.md
    lines_crops = [
        "---",
        f'title: "Cultivos Customizados IC2 ({len(crops)})"',
        f'version: "{mod_version}"',
        f'updated: "{agora}"',
        "tags: [catalogo, cultivos, ic2]",
        "---",
        "",
        f"# Cultivos Customizados IC2 ({len(crops)})",
        "",
        "Voltar para [[01-Catalogo-Geral]] · [[00-Home]].",
        "",
        "| PNG (Maduro) | ID | Nome (PT-BR) | Tier | Catalisador | Atributos | Requisitos Especiais | Descrição |",
        "| :---: | :--- | :--- | :---: | :---: | :--- | :--- | :--- |",
    ]
    for c in crops:
        lines_crops.append(
            f"| {c['img']} | `{c['id']}` | **{clean_md_cell(c['name_pt'])}** | {c['tier']} | {c['catalyzed']} | {clean_md_cell(c['attrs'])} | {clean_md_cell(c['special'])} | {clean_md_cell(c['desc'])} |"
        )
    lines_crops.append("")
    (VAULT_DIR / "01d-Cultivos.md").write_text("\n".join(lines_crops), encoding="utf-8")

    # 02-Implementacoes.md
    lines_impl = [
        "---",
        f'title: "Página 2 — Implementações ({len(java_files)} classes)"',
        f'version: "{mod_version}"',
        f'updated: "{agora}"',
        "tags: [implementacoes, arquitetura, codigo]",
        "---",
        "",
        f"# Página 2 — Implementações e Arquitetura",
        "",
        "Voltar para [[00-Home]].",
        "",
        f"Mapeamento automático de todas as **{len(java_files)} classes Java** atualmente implementadas em `src/main/java/br/cropmanager/`, organizadas por subsistema.",
        "",
        "## Visão Geral dos Subsistemas",
        "",
        "| Subsistema | Classes |",
        "| :--- | :---: |",
    ]
    mod_order = (
        "Núcleo, Configuração, Rede, Proxies e Migração",
        "Automação de Lavoura, Varredura 3D e Monitoramento",
        "Máquinas Elétricas (EU), Química, Biogás e Transporte Térmico",
        "Multiblocos 3D e Logística de Fluidos/Armazenamento",
        "Estufas, Irrigação, Polinização, Solo e Arquitetura",
        "Blocos Decorativos da Estufa",
        "Projetor de Multiblocos",
        "Itens, Ferramentas, Genética e Motor Visual de GUI",
        "Baú de Dados de Cultivos e Terminal Portátil (`br.cropmanager.chest.*`)",
        "Cultivos Customizados IC2 (`br.cropmanager.crop.*`)",
        "Manual Agrícola In-Game (`br.cropmanager.guide.*`)",
        "Integração JEI / HEI (`br.cropmanager.jei.*`)",
    )
    for group in mod_order:
        items = modules.get(group, [])
        if items:
            lines_impl.append(f"| {group} | {len(items)} |")
    lines_impl.append("")
    lines_impl.append("---")
    lines_impl.append("")
    for group in mod_order:
        items = modules.get(group, [])
        if not items:
            continue
        lines_impl.append(f"## {group} ({len(items)})")
        lines_impl.append("")
        lines_impl.append("| Classe | Resumo da Implementação |")
        lines_impl.append("| :--- | :--- |")
        for rel, summary in items:
            lines_impl.append(f"| `{rel}` | {clean_md_cell(summary)} |")
        lines_impl.append("")

    lines_impl += [
        "---",
        "",
        "## Resource Packs e Ferramentas de Build",
        "",
        "- **Tema Claro IC2 (padrão no JAR):** texturas de GUI em `src/main/resources/assets/cropmanager/textures/gui/`.",
        "- **Resource Pack Tema Escuro (`#1C1C1D`):** gerado por `scripts/build/BuildDarkGuiPack.java`.",
        "- **Resource Pack Estilo IC2 Nativo (`#C6C6C6`):** gerado por `scripts/build/BuildIc2StylePack.java`.",
        "- **Auditoria de Artefato:** `scripts/build/verify_artifact.py` valida bytecode Java 8, modelos JSON, PNGs RGBA 8-bit, `.mcmeta` e paridade `en_us`/`pt_br`.",
        "",
    ]
    (VAULT_DIR / "02-Implementacoes.md").write_text("\n".join(lines_impl), encoding="utf-8")

    # 03-Testes.md
    lines_tests = [
        "---",
        f'title: "Página 3 — Testes Existentes ({total_junit_tests} testes)"',
        f'version: "{mod_version}"',
        f'updated: "{agora}"',
        "tags: [testes, qa, junit, cleanroom]",
        "---",
        "",
        "# Página 3 — Lista de Testes Existentes",
        "",
        "Voltar para [[00-Home]].",
        "",
        "## Resumo da Cobertura de Testes",
        "",
        "| Camada | Quantidade | Localização |",
        "| :--- | :---: | :--- |",
        f"| **Suítes Unitárias (JUnit 4 + Mockito)** | {len(active_junit_suites)} suítes ({total_junit_tests} `@Test`) | `src/test/java/br/cropmanager/` |",
        f"| **Helpers / Fixtures de Teste** | {len(helper_files)} arquivos | `src/test/java/br/cropmanager/` |",
        f"| **Testes de Runtime / Integração Cleanroom** | {len(runtime_files)} classes | `src/runtimeTest/java/br/cropmanager/` |",
        f"| **Checklists e Scripts de QA** | {len(qa_files)} arquivos | `.agents/tests/` |",
        "",
        "### Comandos de Execução",
        "",
        "```powershell",
        "# Suíte completa JUnit + build e reobfuscação",
        '$env:GRADLE_USER_HOME = "$PWD\\.gradle-home"; .\\gradlew.bat processResources --rerun test --rerun jar --rerun reobfJar --rerun --no-daemon --console=plain',
        "",
        "# Auditoria estática do JAR",
        "python scripts/build/verify_artifact.py",
        "",
        "# Smoke tests em servidor Cleanroom",
        ".\\scripts\\build\\smoke_cleanroom.ps1 -RunWorldTests",
        "```",
        "",
        "---",
        "",
        f"## Suítes Unitárias JUnit ({len(active_junit_suites)} suítes · {total_junit_tests} testes)",
        "",
        "| Suíte | Domínio | `@Test` | Arquivo |",
        "| :--- | :--- | :---: | :--- |",
    ]
    for s in active_junit_suites:
        lines_tests.append(f"| `{s['name']}` | {s['category']} | {s['count']} | `src/test/java/br/cropmanager/{s['rel']}` |")

    if helper_files:
        lines_tests += [
            "",
            f"### Helpers e Fixtures ({len(helper_files)})",
            "",
        ]
        for h in helper_files:
            lines_tests.append(f"- `{h['name']}` (`src/test/java/br/cropmanager/{h['rel']}`)")

    lines_tests += [
        "",
        "---",
        "",
        f"## Testes de Runtime / Integração Cleanroom ({len(runtime_files)})",
        "",
        "| Classe | Arquivo | Resumo |",
        "| :--- | :--- | :--- |",
    ]
    for rf in runtime_files:
        rel = rf.relative_to(RUNTIME_TEST_ROOT).as_posix()
        lines_tests.append(f"| `{rf.stem}` | `src/runtimeTest/java/br/cropmanager/{rel}` | {clean_md_cell(extract_first_javadoc(rf))} |")

    lines_tests += [
        "",
        "---",
        "",
        f"## Checklists Manuais e Scripts de QA ({len(qa_files)})",
        "",
    ]
    for qf in qa_files:
        lines_tests.append(f"- `{qf.name}` (`.agents/tests/{qf.name}`)")
    lines_tests.append("")
    (VAULT_DIR / "03-Testes.md").write_text("\n".join(lines_tests), encoding="utf-8")

    # 04-Changelog.md (espelho direto de CHANGELOG.md)
    cl_body = CHANGELOG_SRC.read_text(encoding="utf-8", errors="replace").strip() if CHANGELOG_SRC.exists() else "# Changelog\n"
    cl_md = f"""---
title: "Página 4 — Changelog"
version: "{mod_version}"
updated: "{agora}"
tags: [changelog, historico]
---

> Espelho sincronizado automaticamente de `CHANGELOG.md` em **{agora}**.  
> Voltar para [[00-Home]].

---

{cl_body}
"""
    (VAULT_DIR / "04-Changelog.md").write_text(cl_md, encoding="utf-8")

    # Validação de links internos e PNGs embutidos
    md_files = list(VAULT_DIR.glob("*.md"))
    valid_pages = {p.stem for p in md_files}
    for md in md_files:
        content = md.read_text(encoding="utf-8", errors="replace")
        # Verificar embeds de imagem ![[assets/xxx.png|48]] ou ![[assets/xxx.png\|48]]
        for m in re.finditer(r"!\[\[assets/([^\]|\\]+)", content):
            img_name = m.group(1).strip()
            if not (VAULT_ASSETS_DIR / img_name).exists():
                warnings.append(f"Imagem quebrada em `{md.name}`: `assets/{img_name}`")
        # Verificar wikilinks de página [[Pagina]] ou [[Pagina|Label]]
        for m in re.finditer(r"(?<!!)\[\[([^\]|\\]+)", content):
            target = m.group(1).strip()
            if target not in valid_pages:
                warnings.append(f"Wikilink quebrado em `{md.name}`: `[[{target}]]`")

    print(
        f"Vault Obsidian sincronizado em: {VAULT_DIR}\n"
        f"  - Itens: {len(item_ids)}\n"
        f"  - Blocos: {len(blockstates)}\n"
        f"  - Estruturas: {len(structures_rows)}\n"
        f"  - Cultivos: {len(crops)}\n"
        f"  - Classes Java: {len(java_files)}\n"
        f"  - Testes JUnit: {len(active_junit_suites)} suítes / {total_junit_tests} testes\n"
        f"  - PNGs sincronizados: {len(copied_assets)}"
    )
    if warnings:
        print(f"\nAVISOS ({len(warnings)}):")
        for w in warnings:
            print(f"  - {w}")
    else:
        print("Integridade: 100% OK (0 PNGs ausentes, 0 descrições ausentes, 0 links quebrados).")

    return len(warnings) == 0, warnings


def main(argv: Sequence[str]) -> int:
    parser = argparse.ArgumentParser(description="Sincroniza o Vault Obsidian de documentação do Crop Manager.")
    parser.add_argument("--check", action="store_true", help="Retorna código 1 se houver qualquer aviso de integridade.")
    args = parser.parse_args(argv)

    ok, _ = write_vault()
    if args.check and not ok:
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
