# IC2: Agronomy Expansion

**IC2: Agronomy Expansion** é um addon completo de automação agrícola, genética, logística e engenharia de estufas para **Minecraft 1.12.2** e **IndustrialCraft 2 Experimental (`2.8.222-ex112`)** (compatível com Forge e CleanroomMC).

Ele transforma o cultivo e o cruzamento de plantas do IC2 em um sistema industrial coeso: cuidado e colheita em área 3D, telemetria remota com regras de histerese, hidroponia em cúpula de vidro 3D, irrigação aérea por trilhos, **Misturador Industrial `2×3×3`** para química de Weed-Ex, ecossistema movido a Biogás, multiblocos `3×5×3` / `3×3×5` / `3×8×3`, banco indexado de 500 sementes, alternância integrada de tema **Claro / Dark GUI** e **18 espécies customizadas de crops IC2**.

---

## Requisitos

* **Minecraft:** `1.12.2`
* **Mod Loader:** Minecraft Forge (ou CleanroomMC `1.12.2`)
* **Dependência Obrigatória:** **IndustrialCraft 2 Experimental** (`ic2@[2.8.222-ex112]`)
* **Integração Opcional:** **HEI / JEI** (pesquisa de `Seed Bags` com texturas exclusivas + aba de cultivos do mod)
* **Java:** Java 8+ (Java 21+ suportado no CleanroomMC)

---

## Principais Funcionalidades

### 1. Automação Agrícola 3D e Monitoramento Remoto
* **Crop Manager Avançado:** máquina Tier 2 EU (`100.000 EU`, tanques de `20.000 mB` de Água e Weed-Ex) que aduba, hidrata, aplica Weed-Ex, remove ervas daninhas (com **Weed Killer Upgrade**) e colhe cultivos IC2 em área configurável de `3×3` até `17×17` (em até 3 camadas verticais + deslocamento 3D). Inclui censo ambiental ao vivo e filtro genético.
* **Monitor Agrícola, Machine Manager e Sonda Agrícola:** vincule máquinas com a **Sonda** (alcance base `32` blocos, até `512` com **Upgrades de Alcance Wireless**). Controle operações à distância, transfira colheitas sem fio, distribua **EU Wireless**, emita alarmes Redstone e configure regras automáticas de parada com trava de histerese em `100%` de Weed-Ex.

### 2. Irrigação Aérea, Estufas e Câmara Hidropônica 3D
* **Trilho de Irrigação Aéreo e Regador Suspenso:** trilhos finos `3×3 px` em aço escovado que alimentam regadores direcionais montáveis em trilhos ou paredes (tanque `8.000 mB`, 3 modos de redstone, área `9×9` deslocada `3` blocos à frente em `dy ∈ [-4..0]` e partículas diagonais de água).
* **Regadores Agrícolas (Mk1–Mk3):** regadores 3D sem EU cobrindo `9×9` (`Mk1/Mk2`) ou `17×17` (`Mk3`, velocidade `4×`).
* **Câmara Hidropônica:** terrário em cúpula de vidro 3D Tier 2 EU (`50.000 EU`, `16 EU/t`, tanque `16.000 mB`) com porta frontal animada verde neon, lanterna interna suspensa e renderização do cultivo + substrato dentro da cúpula. Contém a radiação da **Erva-Rádio** e recebe bônus de `+25%` com cúpula `3×3` de Vidro de Estufa e `+50%` com calor IC2 adjacente.
* **Arquitetura de Estufa:** 5 estilos de **Vidro de Estufa** (Padrão, Rústico, **Luminescente** luz 15, **Blindado** e **Armado com Aço**, com Painéis e Escadas), **3 Greenhouse Walls**, **3 Greenhouse Frames**, **Vigas de Aço e Madeira**, **Treliças**, **Cercas e Portão**, **Passarelas Gradeadas**, **Canteiros Elevados** e 4 luminárias nível 15.

### 3. Linha Química, Compostagem e Ecossistema a Biogás
* **Misturador Industrial `2×3×3` (`weed_ex_fabricator`):** multibloco Tier 3 EU com animação 3D OBJ que sintetiza **IC2 Weed-Ex** a partir de **Redstone Diluída** + **Extrato de Grin**.
* **Diluidor de Redstone e Extrator de Grin:** o **Diluidor de Redstone** (Tier 2 EU) mistura `2 Redstone` + `Água` em `250 mB de Redstone Diluída`; o **Extrator de Grin** processa **Pó de Grin** (colhido de **Grinbloom** / **Venomilia**) em **Extrato de Grin**.
* **Composteiras Manual e Elétrica:** a **Composteira Manual** (0 EU, `2×` com água, automação completa por 6 faces e estágios visuais de preenchimento) gera **Composto Orgânico**; a **Composteira Elétrica** converte itens orgânicos + água em **Fertilizante IC2**.
* **Máquinas a Biogás e Calor:** **Capinador a Biogás** (sem EU, gera item `Weed` IC2), **Pulverizador a Biogás** (`9×9` sem EU), **Queimador Térmico a Biogás** (`32 HU/t`), **Tubo Térmico** (`100 HU/t`) e **Gerador a Biogás Agrícola** (multibloco `3×3×3`, `32 EU/t`).

### 4. Genética, Banco de 500 Sementes e 18 Cultivos Customizados
* **Analisador de Sementes, Transpositor Genético e Ferramenta de Cruzamento:** analisa `Seed Bags` até nível `4/4`, transfere traços genéticos e colhe/rearma estacas duplas em um clique.
* **Colmeia Polinizadora e Pó Mutagênico:** acelera cruzamentos em estacas duplas (`3×` mais rápida quando carregada).
* **Baú de Dados de Cultivos e Database Portátil:** `500` slots com busca instantânea, ordenação, Favoritos (`Botão do Meio` / `Shift+R`), coleta magnética e vínculo interdimensional via **Upgrade Linker**.
* **18 Espécies Customizadas de Crops IC2 (com texturas próprias de Seed Bag):**
  * *Suporte e Recursos:* **Grinbloom**, **Bioreed**, **Nitrobulb**, **Glowbloom**, **Sulfurbud**, **Resincane**, **Cryolotus**, **Domesticated Weed**.
  * *Catalisados (exigem **Fertilizante Catalítico** no estágio 2+):* **Lazuli Bloom**, **Quartzreed**, **Cupric Moss**, **Stannum Herb**, **Lithivine**, **Voltreed**, **Radbloom** (`Radioactive Soil`), **Irid Moss**, **Osmium** e **Starmetal**.

### 5. Multiblocos Pesados e Logística de Fluidos
* **Reservatório Agrícola (`3×5×3`):** multibloco Tier 1 EU com 2 tanques, filtros e módulos de expansão.
* **Reservatório de Fluido Industrial (`3×5×3`) e Tanque IBC de Combustível (`3×3×5`):** armazenamento sem EU (`128.000 mB` / `512.000 mB` base) com portas configuráveis nas 6 faces e comparador.
* **Silo Agrícola de Grãos (`3×8×3`):** multibloco cilíndrico 3D OBJ para `128.000`–`384.000` itens, com empilhamento de **Universal Fluid Cells** nos tanques.
* **Tubos de Fluidos em Aço Escovado (6 Variantes):** Padrão, Válvula, Roteador, Avançado, Transbordamento e Retenção (Check Valve).

---

## Alternância Integrada de Tema (GUI Clara / Dark GUI)

Todas as máquinas, tanques, silos e baús de sementes possuem um **botão de alternância Claro / Dark GUI (`#1C1C1D`)** direto na interface, com adaptação automática de contraste — sem precisar baixar Resource Pack separado.

---

## Instalação e Migração

1. Instale **Minecraft 1.12.2** com Forge (ou CleanroomMC) e **IC2 Experimental `2.8.222-ex112`**.
2. Coloque apenas `IC2-Agronomy-Expansion-0.5.0-alpha12.jar` na pasta `mods/`.
3. Cliente e servidor devem usar exatamente a mesma versão.
4. Faça backup do mundo antes de atualizar versões alpha; máquinas, inventários e blocos legados migram automaticamente com segurança.

---

## Links e Idiomas

* **Wiki Oficial:** [GitHub Wiki](https://github.com/filipeleaalsilva-svg/IC2-Agronomy-Expansion/wiki)
* **Código-Fonte e Issues:** [Repositório GitHub](https://github.com/filipeleaalsilva-svg/IC2-Agronomy-Expansion)
* **Idiomas:** Português - Brasil (`pt_br`) e Inglês (`en_us`)
* **Licença:** MIT
