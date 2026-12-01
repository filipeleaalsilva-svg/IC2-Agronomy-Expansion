---
title: "Estruturas e Multiblocos (7)"
version: "0.5.0-alpha12"
updated: "01/12/2026 03:58"
tags: [catalogo, estruturas, multiblocos]
---

# Estruturas e Multiblocos (7)

Voltar para [[01-Catalogo-Geral]] · [[00-Home]].

| Controlador | Casca / Bloco | Estrutura | Dimensões | Composição |
| :---: | :---: | :--- | :--- | :--- |
| ![[assets/greenhouse_heater.png\|48]] | ![[assets/greenhouse_glass.png\|48]] | **Aquecedor de Estufa** (`greenhouse_heater`)<br>_Greenhouse Heater_ | 5×5×4 a 9×9×5 (medidas externas) | Piso contínuo, paredes vedadas, teto de vidro de estufa e um aquecedor voltado para dentro. Portas fechadas vedam as paredes. |
| ![[assets/agricultural_reservoir.png\|48]] | ![[assets/reservoir_casing.png\|48]] | **Reservatório Agrícola** (`agricultural_reservoir`)<br>_Agricultural Reservoir_ | 3×5×3 (casco oco, 42 blocos) | `1× agricultural_reservoir` (controlador na base frontal) + `41× reservoir_casing` |
| ![[assets/fluid_tank.png\|48]] | ![[assets/fluid_tank_casing.png\|48]] | **Reservatório de Fluido Industrial** (`fluid_tank`)<br>_Industrial Fluid Reservoir_ | 3×5×3 (casco oco, 42 blocos) | `1× fluid_tank` (controlador) + `41× fluid_tank_casing` |
| ![[assets/fuel_tank.png\|48]] | ![[assets/fuel_tank_casing.png\|48]] | **Tanque IBC de Combustível** (`fuel_tank`)<br>_Industrial IBC Fuel Tank_ | 3×3×5 horizontal (casco oco, 42 blocos) | `1× fuel_tank` (controlador) + `41× fuel_tank_casing` |
| ![[assets/agricultural_silo.png\|48]] | ![[assets/silo_casing.png\|48]] | **Silo Agrícola de Grãos** (`agricultural_silo`)<br>_Agricultural Grain Silo_ | 3×8×3 (casco oco, 66 blocos) | `1× agricultural_silo` (controlador) + `65× silo_casing` |
| ![[assets/biogas_generator.png\|48]] | ![[assets/biogas_generator_casing.png\|48]] | **Gerador a Biogás Agrícola** (`biogas_generator`)<br>_Agricultural Biogas Generator_ | 3×3×3 (casco oco, 26 blocos) | `1× biogas_generator` (controlador) + `25× biogas_generator_casing` |
| ![[assets/hydroponic_chamber.png\|48]] | ![[assets/greenhouse_glass.png\|48]] | **Câmara Hidropônica** (`hydroponic_chamber`)<br>_Hydroponic Chamber_ | 1×2×1 (Câmara + Cúpula superior) | `1× hydroponic_chamber` + `1×` Vidro/Painel/Escada de Estufa diretamente acima (e `IHeatSource` adjacente opcional para aceleração) |

---

## Detalhamento Técnico das Estruturas

### Aquecedor de Estufa (`greenhouse_heater`)

![[assets/greenhouse_heater.png|48]] ![[assets/greenhouse_glass.png|48]]

- **Dimensões:** 5×5×4 a 9×9×5 (medidas externas)
- **Composição:** Piso contínuo, paredes vedadas, teto de vidro de estufa e um aquecedor voltado para dentro. Portas fechadas vedam as paredes.
- **Especificações:** O aquecedor recebe até 32 HU/t pela traseira. O volume interno determina a reserva térmica. Aberturas aceleram o resfriamento. A Sonda vincula o aquecedor ao Monitor Agrícola.
- **Renderização 3D:** Recinto construído com blocos comuns e reconhecido pelo aquecedor.
- **Descrição In-Game:** Instale na parede vedada da estufa, com a grade para dentro e a entrada de calor para fora.

### Reservatório Agrícola (`agricultural_reservoir`)

![[assets/agricultural_reservoir.png|48]] ![[assets/reservoir_casing.png|48]]

- **Dimensões:** 3×5×3 (casco oco, 42 blocos)
- **Composição:** `1× agricultural_reservoir` (controlador na base frontal) + `41× reservoir_casing`
- **Especificações:** Coleta água de chuva/ambiente e distribui automaticamente para máquinas agrícolas próximas; vazão padrão `4.000 mB/s` (`8.000 mB/s` com `reservoir_pump`), suporta até 8 `reservoir_capacity`, `reservoir_reserve` e Auto-Puxar (`autoInput`).
- **Renderização 3D:** Modelo 3D OBJ/MTL com nível dinâmico de fluido (`agricultural_reservoir.obj`).
- **Descrição In-Game:** Monte uma torre de base 3 × 3 e altura de 5 blocos, com piso e teto fechados e o centro das camadas intermediárias vazio. Use 41 carcaças e um controlador voltado para fora, no centro de uma parede lateral entre o piso e o teto. Clique com o botão direito no controlador. Cada tanque começa com 32.000 mB. Defina filtros com recipientes cheios, configure as portas por face e ligue EU de tier 1 para transferir fluidos automaticamente a 1 EU por 50 mB.

### Reservatório de Fluido Industrial (`fluid_tank`)

![[assets/fluid_tank.png|48]] ![[assets/fluid_tank_casing.png|48]]

- **Dimensões:** 3×5×3 (casco oco, 42 blocos)
- **Composição:** `1× fluid_tank` (controlador) + `41× fluid_tank_casing`
- **Especificações:** Tanque industrial octogonal de alta capacidade para qualquer fluido Forge/IC2; vazão padrão `8.000 mB/s`, suporta upgrades de capacidade, Auto-Puxar (`autoInput`) e saída por comparador Redstone.
- **Renderização 3D:** Modelo 3D octogonal OBJ/MTL (`fluid_tank.obj`).
- **Descrição In-Game:** Monte uma torre oca de ferro 3 × 5 × 3 com 41 Carcaças do Tanque Industrial e 1 controlador voltado para fora em uma parede intermediária. Não consome EU. Armazena 128.000 mB de qualquer fluido único (até 384.000 mB com 8 Expansões de Capacidade). Configure Entrada/Saída por face, modo de válvula Redstone e ligue comparadores em qualquer bloco da estrutura. Reservatório 3×5×3 de tanque único (sem EU). Configure portas, válvula Redstone e comparador.

### Tanque IBC de Combustível (`fuel_tank`)

![[assets/fuel_tank.png|48]] ![[assets/fuel_tank_casing.png|48]]

- **Dimensões:** 3×3×5 horizontal (casco oco, 42 blocos)
- **Composição:** `1× fuel_tank` (controlador) + `41× fuel_tank_casing`
- **Especificações:** Tanque IBC horizontal para combustíveis e fluidos industriais; capacidade base `512.000 mB` (até `1.024.000 mB` com 8 `reservoir_capacity`), `0 EU`, vazão `16.000 mB/s`, configuração independente Pull/Push/Pull+Push/Fechada nas 6 faces e botões Auto-Puxar/Auto-Sair.
- **Renderização 3D:** Modelo 3D IBC horizontal OBJ/MTL (`fuel_tank.obj`).
- **Descrição In-Game:** Tanque horizontal 3×3×5 de alta capacidade (512.000 mB base, sem EU). Pull/Push 6 lados e Auto-Puxar/Sair.

### Silo Agrícola de Grãos (`agricultural_silo`)

![[assets/agricultural_silo.png|48]] ![[assets/silo_casing.png|48]]

- **Dimensões:** 3×8×3 (casco oco, 66 blocos)
- **Composição:** `1× agricultural_silo` (controlador) + `65× silo_casing`
- **Especificações:** Armazenamento massivo de colheitas e produtos agrícolas em item único com trava de filtro, Auto-Puxar (`autoInput`), automação por faces e sinal de comparador Redstone.
- **Renderização 3D:** Modelo 3D OBJ/MTL (`agricultural_silo.obj`).
- **Descrição In-Game:** Monte uma base 3×3 com oito camadas de altura e deixe o núcleo vazio. Coloque o controlador voltado para fora em uma das camadas centrais. O silo armazena um tipo de item por vez.

### Gerador a Biogás Agrícola (`biogas_generator`)

![[assets/biogas_generator.png|48]] ![[assets/biogas_generator_casing.png|48]]

- **Dimensões:** 3×3×3 (casco oco, 26 blocos)
- **Composição:** `1× biogas_generator` (controlador) + `25× biogas_generator_casing`
- **Especificações:** Gerador industrial a Biogás que converte Biogás em energia EU na rede IC2 com alta eficiência, automação de fluidos e controle Redstone.
- **Renderização 3D:** Modelo 3D OBJ/MTL (`biogas_generator.obj`).
- **Descrição In-Game:** Gerador multibloco 3×3×3 que queima biogás do IC2 para gerar EU para a lavoura. Monte uma estrutura oca de 3×3×3 com o controlador no centro de uma parede voltado para fora. Conecte cabos IC2 na face frontal.

### Câmara Hidropônica (`hydroponic_chamber`)

![[assets/hydroponic_chamber.png|48]] ![[assets/greenhouse_glass.png|48]]

- **Dimensões:** 1×2×1 (Câmara + Cúpula superior)
- **Composição:** `1× hydroponic_chamber` + `1×` Vidro/Painel/Escada de Estufa diretamente acima (e `IHeatSource` adjacente opcional para aceleração)
- **Especificações:** Estrutura compacta estilo *Garden Cloche* para cultivo fechado acelerado de sementes IC2 usando EU, água, fertilizante e calor opcional; renderiza o cultivo crescendo em 3D dentro da cúpula.
- **Renderização 3D:** Renderizador 3D `HydroponicChamberRenderer` na cúpula superior.
- **Descrição In-Game:** Máquina Tier 2 EU que cultiva Sacos de Sementes IC2 em ambiente controlado sem precisar de estacas no mundo. Exige Vidro de Estufa diretamente acima e subsolo válido abaixo (Terra/Terra Arada/Grama, ou Terra Radioativa para Erva-Rádio). Uma cúpula 3×3 de Vidro de Estufa concede +25% de velocidade e calor IC2 adjacente concede +50%. Aceita upgrades IC2, tubos de água e automação de Fertilizante Catalítico.
