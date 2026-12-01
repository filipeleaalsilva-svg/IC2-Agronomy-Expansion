import re
from pathlib import Path
from datetime import datetime

OUTPUT_FILE = Path("docs/catalog/auto_catalog.md")

REGEX_REGISTRY_NAME = [
    re.compile(r'setRegistryName\s*\((?:[^,]+,\s*)?"([a-z0-9_]+)"\s*\)'),
    re.compile(r'ResourceLocation\s*\([^,]+,\s*"([a-z0-9_]+)"\s*\)'),
    re.compile(r'new\s+\w*(?:Block|Item)\w*\s*\(\s*"([a-z0-9_]+)"'),
]


def detectar_raiz_src() -> tuple[Path, Path]:
    raiz = Path(__file__).resolve().parents[1]
    assets = raiz / "src/main/resources/assets"
    if assets.exists():
        return raiz / "src/main/java", assets
    raise FileNotFoundError("Pasta 'src/main/resources/assets' não encontrada na raiz do projeto.")


def detectar_modid(assets_root: Path) -> str:
    pastas = [p.name for p in assets_root.iterdir() if p.is_dir() and p.name != "minecraft"]
    if not pastas:
        raise RuntimeError(f"Nenhum modid encontrado em {assets_root}")
    return pastas[0]


def escanear_ids_java(java_root: Path) -> set[str]:
    ids = set()
    if not java_root.exists():
        return ids
    for arquivo in java_root.rglob("*.java"):
        conteudo = arquivo.read_text(encoding="utf-8", errors="ignore")
        for padrao in REGEX_REGISTRY_NAME:
            ids.update(padrao.findall(conteudo))
    return ids


def listar_nomes(pasta: Path, extensao: str) -> set[str]:
    if not pasta.exists():
        return set()
    return {p.stem for p in pasta.rglob(f"*{extensao}")}


def carregar_lang(caminho: Path) -> str:
    if not caminho.exists():
        return ""
    return caminho.read_text(encoding="utf-8", errors="ignore").lower()


def tem_traducao(texto_lang: str, item_id: str) -> bool:
    return f".{item_id.lower()}.name=" in texto_lang


def gerar_catalogo():
    java_root, assets_root = detectar_raiz_src()
    modid = detectar_modid(assets_root)
    base = assets_root / modid

    ids_java = escanear_ids_java(java_root)
    blockstates = listar_nomes(base / "blockstates", ".json")
    models_block = listar_nomes(base / "models" / "block", ".json")
    models_item = listar_nomes(base / "models" / "item", ".json")
    recipes = listar_nomes(base / "recipes", ".json")

    tex_blocks = listar_nomes(base / "textures" / "blocks", ".png") | listar_nomes(base / "textures" / "block", ".png")
    tex_items = listar_nomes(base / "textures" / "items", ".png") | listar_nomes(base / "textures" / "item", ".png")
    todas_tex = tex_blocks | tex_items

    lang_en = carregar_lang(base / "lang" / "en_us.lang")
    lang_pt = carregar_lang(base / "lang" / "pt_br.lang")

    blocos = sorted(blockstates | models_block)
    itens = sorted(models_item - set(blocos))
    so_no_java = sorted(ids_java - set(blocos) - set(itens))

    mark = lambda ok: "✅" if ok else "❌"
    agora = datetime.now().strftime("%d/%m/%Y %H:%M")

    linhas = [
        f"# Catálogo Automático — `{modid}`",
        f"> Atualizado em **{agora}** (Java + Assets).",
        "",
        f"- **Blocos:** {len(blocos)}",
        f"- **Itens:** {len(itens)}",
        f"- **Apenas no Java (sem JSON):** {len(so_no_java)}",
        "",
        "## Blocos",
        "| ID | Java | Blockstate | Model Bloco | Model Item | Textura | Receita | EN | PT-BR |",
        "| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |",
    ]

    for b in blocos:
        linhas.append(
            f"| `{b}` | {mark(b in ids_java)} | {mark(b in blockstates)} | {mark(b in models_block)} | "
            f"{mark(b in models_item)} | {mark(b in todas_tex)} | {mark(b in recipes)} | "
            f"{mark(tem_traducao(lang_en, b))} | {mark(tem_traducao(lang_pt, b))} |"
        )

    linhas += [
        "",
        "## Itens",
        "| ID | Java | Model Item | Textura | Receita | EN | PT-BR |",
        "| :--- | :---: | :---: | :---: | :---: | :---: | :---: |",
    ]

    for i in itens:
        linhas.append(
            f"| `{i}` | {mark(i in ids_java)} | {mark(i in models_item)} | "
            f"{mark(i in todas_tex)} | {mark(i in recipes)} | "
            f"{mark(tem_traducao(lang_en, i))} | {mark(tem_traducao(lang_pt, i))} |"
        )

    if so_no_java:
        linhas += [
            "",
            "## Apenas no Código Java (Faltam JSONs)",
            "| ID Detectado | Textura | Receita | EN | PT-BR |",
            "| :--- | :---: | :---: | :---: | :---: |",
        ]
        for j in so_no_java:
            linhas.append(
                f"| `{j}` | {mark(j in todas_tex)} | {mark(j in recipes)} | "
                f"{mark(tem_traducao(lang_en, j))} | {mark(tem_traducao(lang_pt, j))} |"
            )

    OUTPUT_FILE.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_FILE.write_text("\n".join(linhas) + "\n", encoding="utf-8")
    print(f"Catálogo atualizado com sucesso em: {OUTPUT_FILE}")


if __name__ == "__main__":
    gerar_catalogo()
