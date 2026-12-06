---
title: "Estruturas e Multiblocos (8)"
version: "0.5.0-alpha13"
updated: "04/12/2026 19:58"
tags: [catalogo, estruturas, multiblocos]
---

# Estruturas e Multiblocos (8)

Voltar para [[01-Catalogo-Geral]] · [[00-Home]].

| Controlador | Casca / Bloco | Estrutura | Dimensões | Composição |
| :---: | :---: | :--- | :--- | :--- |
| ![[assets/greenhouse_heater.png\|48]] | ![[assets/greenhouse_glass.png\|48]] | **Greenhouse Heater** (`greenhouse_heater`)<br>_Greenhouse Heater_ | 5×5×4 a 9×9×5 (medidas externas) | Piso contínuo, paredes vedadas, teto de vidro de estufa e um aquecedor voltado para dentro. Portas fechadas vedam as paredes. |
| ![[assets/agricultural_reservoir.png\|48]] | ![[assets/reservoir_casing.png\|48]] | **Agricultural Reservoir** (`agricultural_reservoir`)<br>_Agricultural Reservoir_ | 3×5×3 (casco oco, 42 blocos) | `1× agricultural_reservoir` (controlador na base frontal) + `41× reservoir_casing` |
| ![[assets/fluid_tank.png\|48]] | ![[assets/fluid_tank_casing.png\|48]] | **Industrial Fluid Reservoir** (`fluid_tank`)<br>_Industrial Fluid Reservoir_ | 3×5×3 (casco oco, 42 blocos) | `1× fluid_tank` (controlador) + `41× fluid_tank_casing` |
| ![[assets/fuel_tank.png\|48]] | ![[assets/fuel_tank_casing.png\|48]] | **Industrial IBC Fuel Tank** (`fuel_tank`)<br>_Industrial IBC Fuel Tank_ | 3×3×5 horizontal (casco oco, 42 blocos) | `1× fuel_tank` (controlador) + `41× fuel_tank_casing` |
| ![[assets/agricultural_silo.png\|48]] | ![[assets/silo_casing.png\|48]] | **Agricultural Grain Silo** (`agricultural_silo`)<br>_Agricultural Grain Silo_ | 3×8×3 (casco oco, 66 blocos) | `1× agricultural_silo` (controlador) + `65× silo_casing` |
| ![[assets/biogas_generator.png\|48]] | ![[assets/biogas_generator_casing.png\|48]] | **Agricultural Biogas Generator** (`biogas_generator`)<br>_Agricultural Biogas Generator_ | 3 de largura × 5 de profundidade × 3 de altura (45 blocos) | `1× biogas_generator` (controlador) + `44× biogas_generator_casing` |
| ![[assets/weed_ex_fabricator.png\|48]] | ![[assets/industrial_mixer_casing.png\|48]] | **weed_ex_fabricator** (`weed_ex_fabricator`)<br>_weed_ex_fabricator_ | 2×3×3 (18 blocos) | `1× weed_ex_fabricator` (controlador) + `17× industrial_mixer_casing` |
| ![[assets/hydroponic_chamber.png\|48]] | ![[assets/hydroponic_chamber_part.png\|48]] | **Hydroponic Chamber** (`hydroponic_chamber`)<br>_Hydroponic Chamber_ | 1×2×1 (Base + Cúpula integrada) | `1× hydroponic_chamber` (base Y+0) + `1× hydroponic_chamber_part` (cúpula integrada Y+1) + bloco de solo no slot interno (`SLOT_SOIL`) |

---

## Detalhamento Técnico das Estruturas

### Greenhouse Heater (`greenhouse_heater`)

![[assets/greenhouse_heater.png|48]] ![[assets/greenhouse_glass.png|48]]

- **Dimensões:** 5×5×4 a 9×9×5 (medidas externas)
- **Composição:** Piso contínuo, paredes vedadas, teto de vidro de estufa e um aquecedor voltado para dentro. Portas fechadas vedam as paredes.
- **Especificações:** O aquecedor recebe até 32 HU/t pela traseira. O volume interno determina a reserva térmica. Aberturas aceleram o resfriamento. A Sonda vincula o aquecedor ao Monitor Agrícola.
- **Renderização 3D:** Recinto construído com blocos comuns e reconhecido pelo aquecedor.
- **Descrição In-Game:** Forneça calor por um tubo térmico ou outra fonte compatível. Instale na parede vedada da estufa, com a grade para dentro e a entrada de calor para fora.

### Agricultural Reservoir (`agricultural_reservoir`)

![[assets/agricultural_reservoir.png|48]] ![[assets/reservoir_casing.png|48]]

- **Dimensões:** 3×5×3 (casco oco, 42 blocos)
- **Composição:** `1× agricultural_reservoir` (controlador na base frontal) + `41× reservoir_casing`
- **Especificações:** Coleta água de chuva/ambiente e distribui automaticamente para máquinas agrícolas próximas; vazão padrão `4.000 mB/s` (`8.000 mB/s` com `reservoir_pump`), suporta até 4 `reservoir_capacity` (+32.000 mB por tanque e por expansão), `reservoir_reserve` e Auto-Puxar (`autoInput`).
- **Renderização 3D:** Modelo 3D OBJ/MTL com nível dinâmico de fluido (`agricultural_reservoir.obj`).
- **Descrição In-Game:** Monte uma torre de base 3 × 3 e altura de 5 blocos, com piso e teto fechados e o centro das camadas intermediárias vazio. Use 41 carcaças e um controlador voltado para fora, no centro de uma parede lateral entre o piso e o teto. Clique com o botão direito no controlador. Cada tanque começa com 64.000 mB. Defina filtros com recipientes cheios, configure as portas por face e ligue EU de tier 1 para transferir fluidos automaticamente a 1 EU por 50 mB.

### Industrial Fluid Reservoir (`fluid_tank`)

![[assets/fluid_tank.png|48]] ![[assets/fluid_tank_casing.png|48]]

- **Dimensões:** 3×5×3 (casco oco, 42 blocos)
- **Composição:** `1× fluid_tank` (controlador) + `41× fluid_tank_casing`
- **Especificações:** Tanque industrial octogonal de alta capacidade para qualquer fluido Forge/IC2; vazão padrão `8.000 mB/s`, suporta upgrades de capacidade, Auto-Puxar (`autoInput`) e saída por comparador Redstone.
- **Renderização 3D:** Modelo 3D octogonal OBJ/MTL (`fluid_tank.obj`).
- **Descrição In-Game:** Monte uma torre oca de ferro 3 × 5 × 3 com 41 Carcaças do Tanque Industrial e 1 controlador voltado para fora em uma parede intermediária. Não consome EU. Armazena 256.000 mB de qualquer fluido único (até 768.000 mB com 8 Expansões de Capacidade). Configure Entrada/Saída por face, modo de válvula Redstone e ligue comparadores em qualquer bloco da estrutura. Reservatório 3×5×3 de tanque único (sem EU). Configure portas, válvula Redstone e comparador.

### Industrial IBC Fuel Tank (`fuel_tank`)

![[assets/fuel_tank.png|48]] ![[assets/fuel_tank_casing.png|48]]

- **Dimensões:** 3×3×5 horizontal (casco oco, 42 blocos)
- **Composição:** `1× fuel_tank` (controlador) + `41× fuel_tank_casing`
- **Especificações:** Tanque IBC horizontal para combustíveis e fluidos industriais; capacidade base `512.000 mB` (até `1.024.000 mB` com 8 `reservoir_capacity`), `0 EU`, vazão `16.000 mB/s`, configuração independente Pull/Push/Pull+Push/Fechada nas 6 faces e botões Auto-Puxar/Auto-Sair.
- **Renderização 3D:** Modelo 3D IBC horizontal OBJ/MTL (`fuel_tank.obj`).
- **Descrição In-Game:** Monte uma estrutura oca de 3×3×5 com o controlador no centro da face frontal. Tanque horizontal 3×3×5 de alta capacidade (512.000 mB base, sem EU). Pull/Push 6 lados e Auto-Puxar/Sair.

### Agricultural Grain Silo (`agricultural_silo`)

![[assets/agricultural_silo.png|48]] ![[assets/silo_casing.png|48]]

- **Dimensões:** 3×8×3 (casco oco, 66 blocos)
- **Composição:** `1× agricultural_silo` (controlador) + `65× silo_casing`
- **Especificações:** Armazenamento massivo de colheitas e produtos agrícolas em item único com trava de filtro, Auto-Puxar (`autoInput`), automação por faces e sinal de comparador Redstone.
- **Renderização 3D:** Modelo 3D OBJ/MTL (`agricultural_silo.obj`).
- **Descrição In-Game:** Monte uma base 3×3 com oito camadas de altura e deixe o núcleo vazio. Coloque o controlador voltado para fora em uma das camadas centrais. O silo armazena um tipo de item por vez.

### Agricultural Biogas Generator (`biogas_generator`)

![[assets/biogas_generator.png|48]] ![[assets/biogas_generator_casing.png|48]]

- **Dimensões:** 3 de largura × 5 de profundidade × 3 de altura (45 blocos)
- **Composição:** `1× biogas_generator` (controlador) + `44× biogas_generator_casing`
- **Especificações:** Consome 1 mB de biogás por tick de geração e fornece até 128 EU/t (tier 2) pela frente. Recebe biogás nas flanges laterais e traseira.
- **Renderização 3D:** Modelo 3D OBJ/MTL (`biogas_generator.obj`).
- **Descrição In-Game:** Gerador multibloco 3×5×3 que queima biogás do IC2 para gerar EU para a lavoura. Monte um gerador com 3 de largura, 5 de profundidade e 3 de altura. Ligue o cabo IC2 ao controlador no centro inferior frontal. O biogás entra pelas flanges no meio das laterais ou da traseira. Saída: 128 EU/t, tier 2. Instale no terminal frontal um conector EU do Industrial Wires que suporte pelo menos 128 EU/t.

### weed_ex_fabricator (`weed_ex_fabricator`)

![[assets/weed_ex_fabricator.png|48]] ![[assets/industrial_mixer_casing.png|48]]

- **Dimensões:** 2×3×3 (18 blocos)
- **Composição:** `1× weed_ex_fabricator` (controlador) + `17× industrial_mixer_casing`
- **Especificações:** Misturador industrial Tier 3 EU que combina Extrato de Grin, água e Redstone Diluída para produzir Weed-EX em lote, com delegação de capabilities pelas carcaças.
- **Renderização 3D:** Modelo 3D multiparte OBJ/MTL (`industrial_mixer_*.obj`).
- **Descrição In-Game:** Misture 250 mB de redstone diluída com extrato de Grin para obter Weed-Ex ou processe colheitas nas entradas de sólidos. 4 lúpulos e 1.000 mB de água rendem 1.000 mB de biogás. 4 Oil Berries rendem 500 mB de petróleo bruto. Com Immersive Engineering instalado, as receitas do Mixer também ficam disponíveis.

### Hydroponic Chamber (`hydroponic_chamber`)

![[assets/hydroponic_chamber.png|48]] ![[assets/hydroponic_chamber_part.png|48]]

- **Dimensões:** 1×2×1 (Base + Cúpula integrada)
- **Composição:** `1× hydroponic_chamber` (base Y+0) + `1× hydroponic_chamber_part` (cúpula integrada Y+1) + bloco de solo no slot interno (`SLOT_SOIL`)
- **Especificações:** Estrutura compacta estilo *Garden Cloche* para cultivo fechado acelerado de sementes IC2 usando EU, água, fertilizante, solo interno e calor opcional; renderiza o solo e o cultivo crescendo em 3D dentro da cúpula.
- **Renderização 3D:** Renderizador 3D `HydroponicChamberRenderer` na cúpula integrada.
- **Descrição In-Game:** Câmara Tier 2 EU de 1x2 blocos estilo Garden Cloche que cultiva Sacos de Sementes IC2 em um domo de vidro integrado com solo real e crescimento visível. Insira um Saco de Sementes e um bloco de solo compatível dentro da máquina (Terra, Grama, Terra Arada, Areia, Areia das Almas, Gelo Compactado, Canteiro Elevado ou Terra Radioativa para Erva-Rádio). Terra Arada ou Canteiro Elevado concede +25% de velocidade e calor IC2 adjacente concede +50%. Aceita upgrades IC2, tubos de água e automação de Fertilizante Catalítico.
