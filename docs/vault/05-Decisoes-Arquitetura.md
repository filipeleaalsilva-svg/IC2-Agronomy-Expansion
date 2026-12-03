---
title: "Decisões de Arquitetura e WIP Arquivados"
version: "0.5.0-alpha12"
updated: "01/12/2026"
tags: [adr, arquitetura, decisoes, wip, cropmanager]
---

# Decisões de Arquitetura (ADRs)

Voltar para [[00-Home]].

Este documento registra decisões técnicas relevantes tomadas durante o desenvolvimento do **IC2: Agronomy Expansion (`cropmanager`)**.

---

## ADR-001 — Arquivamento temporário do WIP `WeedExCrusher`

- **Data:** 01/12/2026
- **Status:** Concluído — Integrado em `src/` (WIP removido)
- **Contexto:** Os arquivos não-rastreados `WeedExCrusherBlock.java`, `WeedExCrusherTile.java` e `WeedExFactoryWorldChecks.java` estavam presentes em `src/` referenciando `CropManager.WEED_EX_CRUSHER` e `CropManager.RAW_WEED_SOLUTION`, ainda não registrados em `CropManager.java`, sem blockstates, modelos, texturas, traduções ou suíte JUnit dedicada. Isso bloqueava a compilação (`:compileJava`) e o Gate G5 de outras entregas.
- **Decisão:** Os arquivos foram temporariamente arquivados em `docs/wip/weed_ex_crusher/` durante a etapa intermediária. Posteriormente, toda a linha modular 1×2 de Weed-EX (`WeedExFactoryBlock`, `WeedExFactoryTopBlock`, `WeedExCrusherTile`, `WeedExPrimaryReactorTile`, `WeedExMaturationReactorTile`, `WeedExSynthesizerTile`, `WeedExPressurizerTile`, `PressurizedFluidPipe` e `WeedExFactoryWorldChecks`) foi concluída com assets, traduções e suítes JUnit, tornando `docs/wip/weed_ex_crusher/` obsoleto e removido.

---

## ADR-002 — Hydroponic Chamber 1×2 (Modelo Blockbench + Solo Interno)

- **Data:** 01/12/2026
- **Status:** Implementado
- **Contexto:** A Hydroponic Chamber foi redesenhada em coluna integrada 1×2 blocos (inspirada no Garden Cloche) utilizando o modelo Blockbench `industrial_growth_chamber`, exigindo solo inserido internamente e renderização ao vivo da terra e do crescimento da semente.
- **Decisão:**
  - **Coluna 1×2 com TileEntity único na base (`Y+0`):** `HydroponicChamberPartBlock` representa o bloco auxiliar `Y+1` (câmara de vidro + lanterna, emitindo luz nível 12 quando ativa), codificando `FACING` (2 bits) + `PART` (1 bit) + `ACTIVE` (1 bit) nos 4 bits de metadata (`0..15`), mantendo limpeza de `PART=2` apenas para compatibilidade reversa. Toda automação (EU, água, itens) permanece concentrada na base `Y+0`, evitando overhead de TPS e riscos na ENet do IC2.
  - **Fatiamento em `[0..16]`:** O modelo Blockbench (`X: [-2.5..17.5], Y: [0..32]`) foi reescalado e fatiado em 3 blocos (`Y+0`, `Y+1`, `Y+2`) com todos os elementos dentro de `[0..16]` (Gate G1), preservando a porta lateral verde de água, o conduíte lateral de energia e adicionando uma porta industrial traseira de itens (`igc_item_port.png`).
  - **Solo interno e compatibilidade de saves:** Adicionado `SLOT_SOIL = 11` (12 slots no total), com migração automática em `readFromNBT` para saves antigos de 11 slots. `Farmland` e `Raised Planter Bed` concedem +25% de velocidade; calor IC2 adjacente mantém +50%. `HydroponicChamberRenderer` renderiza dinamicamente o bloco de solo inserido e o crescimento da planta dentro de `Y+1`.
