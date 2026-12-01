# Biogas Generator (multibloco IC2): texturas

As texturas de `art_src/blockbench/ic2_biogas_multiblock_static.bbmodel` (97 cubos, 12 grupos, geometria intacta) são geradas por estes scripts.

- `gen_textures.py`: gera 35 texturas pixel-art de 32x32 px (UV 16), sem anti-aliasing, no estilo IC2 1.12.2.
- `apply_textures.py`: salva os PNGs, mapeia `texture` e `uv` (com `rotation: 90` em faces listradas, quando necessário) nas 582 faces, embute os PNGs em base64 (`internal: true`), valida e gera:
  - `texture-sheet.png`: folha comparativa com as referências de `src/.../blocks`;
  - `model-preview.png`: render em 6 ângulos;
  - `model-preview-hero.png`: render frente/direita;
  - `validation.json`: resultado da validação.

Execução (precisa de Pillow): `python art_src/atlases/biogas-generator/apply_textures.py`

## Modos de UV

| Modo | Uso |
|------|-----|
| `mat` | Material contínuo. Densidade 1:1, limitado a 16 por eixo. |
| `band` | Cilindros (tubos, eixo, trilho). Seção transversal mapeada nos 16 de altura. |
| `fit` | Decalque centralizado que mantém a proporção da face (volante, caracol, tampa). |
| `full` | `[0,0,16,16]`. Usado nos painéis dedicados e nos decalques pequenos. |
