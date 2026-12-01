# CurseForge & Modrinth Publishing Kit — IC2: Agronomy Expansion

Este documento reúne os metadados, caminhos das imagens e o código-fonte completo da descrição (**Markdown**) pronto para copiar e colar na página do projeto no **CurseForge** e no **Modrinth** (`0.5.0-alpha12`).

---

## 1. Metadados Recomendados para o Formulário da CurseForge

- **Project Name:** `IC2: Agronomy Expansion`
- **URL Slug Sugerido:** `ic2-agronomy-expansion`
- **Summary (Descrição Curta - máx. 255 caracteres):**
  > IndustrialCraft 2 Experimental addon for Minecraft 1.12.2 featuring 3D crop automation, 2x3x3 Industrial Mixer, 3D glass-cloche hydroponics, overhead rail sprinklers, 3x8x3 cylindrical grain silos, 500-slot seed database, built-in Dark GUI & 18 custom crops.
- **Primary Category:** `Technology`
- **Secondary Categories:** `Technology - Farming`, `Technology - Energy, Fluid, and Item Transport`, `Technology - Processing`, `Addons - Industrial Craft`
- **Game Version:** `Minecraft 1.12.2`
- **Modloader:** `Forge` *(Compatível com **CleanroomMC**)*
- **Required Dependency:** `Industrial Craft` (`2.8.222-ex112`)
- **Optional Dependency:** `Had Enough Items (HEI)` / `Just Enough Items (JEI)`
- **License:** `MIT License`

---

## 2. Mapa de Arquivos de Imagem (`docs/artwork/curseforge/`)

| Onde usar no CurseForge | Arquivo Recomendado | Resolução |
| :--- | :--- | :--- |
| **Project Avatar (Logo Quadrada)** | `docs/curseforge/curseforge-logo-512.png` *(ou `logo/curseforge_avatar_alpha12_1024.png`)* | `512×512` / `1024×1024` |
| **Topo da Descrição (Hero Banner)** | `docs/artwork/curseforge/banner/hero_banner_alpha12_compact.png` *(ou `hero_banner_alpha12_1920x1080.png`)* | `1920×600` / `1920×1080` |
| **Aba Images / Gallery (Card 1)** | `docs/artwork/curseforge/gallery/01_advanced_crop_automation.jpg` | `16:9` |
| **Aba Images / Gallery (Card 2)** | `docs/artwork/curseforge/gallery/02_chemical_weed_management.jpg` | `16:9` |
| **Aba Images / Gallery (Card 3)** | `docs/artwork/curseforge/gallery/03_seed_genetics_database.jpg` | `16:9` |
| **Aba Images / Gallery (Card 4)** | `docs/artwork/curseforge/gallery/04_multiblock_logistics.jpg` | `16:9` |
| **Aba Images / Gallery (Card 5)** | `docs/artwork/curseforge/gallery/05_wifi_energy_and_greenhouse.jpg` | `1:1` |
| **Divisores de Seção na Descrição** | `docs/artwork/curseforge/sections/header_*.png` | `900×120` |

> **Dica para incorporar imagens na descrição do CurseForge:**
> Suba primeiro `hero_banner_alpha12_compact.png`, `gallery/` e `sections/` na aba **Images** do projeto no CurseForge (ou use links `raw.githubusercontent.com`), copie o endereço da imagem e substitua os caminhos relativos no template abaixo.

---

## 3. Template da Descrição (Copy & Paste Markdown para CurseForge / Modrinth)

````markdown
<p align="center">
  <img src="../artwork/curseforge/banner/hero_banner_alpha12_compact.png" alt="IC2: Agronomy Expansion Banner" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.12.2-62B47A?style=for-the-badge&logo=minecraft" alt="Minecraft 1.12.2">
  <img src="https://img.shields.io/badge/IC2_Experimental-2.8.222--ex112-4B7BEC?style=for-the-badge" alt="IC2 Experimental">
  <img src="https://img.shields.io/badge/Cleanroom_&_Forge-Compatible-26DE81?style=for-the-badge" alt="Cleanroom Compatible">
  <img src="https://img.shields.io/badge/License-MIT-FD9644?style=for-the-badge" alt="MIT License">
</p>

<p align="center">
  <b>IC2: Agronomy Expansion</b> transforms traditional <b>IndustrialCraft 2 Experimental</b> agriculture into a full-scale industrial ecosystem. Engineer 3D automated farms, irrigate with overhead steel rails and directional hanging sprinklers, synthesize Weed-Ex in a <code>2×3×3</code> Industrial Mixer, cultivate inside 3D glass-cloche hydroponics, erect <code>3×5×3</code> / <code>3×3×5</code> / <code>3×8×3</code> multiblocks, and manage <b>18 custom IC2 crop species</b>!
</p>

---

<p align="center">
  <img src="../artwork/curseforge/sections/header_overview.png" alt="Overview & Core Architecture" width="100%">
</p>

### Why IC2: Agronomy Expansion?
- **Chunk-Safe 3D Scanning:** Configurable scan radius (`3×3` to `17×17`) across 3 vertical layers with 3D offset controls and zero chunk-loading lag.
- **Built-In Light & Dark GUI Toggle:** Switch any machine, tank, silo, or seed chest between classic IC2 light UI and `#1C1C1D` Dark GUI with one click.
- **Overhead Irrigation & 3D Hydroponic Cloche:** Slim `3×3 px` overhead water rails feeding directional **Hanging Sprinklers**, plus **Hydroponic Chambers** with glowing glass domes and internal crop rendering.
- **Heavy Multiblocks & Chemical Processing:** `2×3×3` animated **Industrial Mixer**, `3×8×3` cylindrical **Agricultural Silo**, `3×3×5` **Industrial IBC Fuel Tank**, `3×5×3` **Reservoirs**, and brushed-steel **Fluid Pipes** (`6` variants).

---

<p align="center">
  <img src="../artwork/curseforge/sections/header_automation.png" alt="3D Automation & Chemical Line" width="100%">
</p>

### Advanced Crop Manager, Overhead Irrigation & Industrial Mixer
- **Advanced Crop Manager (`advanced_crop_manager`):** Tier 2 EU machine (`100,000 EU`, dual `20,000 mB` Water & Weed-Ex tanks) with live soil/light/humidity census and genetic filtering.
- **Overhead Irrigation Pipe & Hanging Sprinkler:** Brushed-steel overhead rails (`1,000 mB`) feeding directional wall/rail-mounted sprinklers (`8,000 mB`, 3 redstone modes, `9×9` spray zone shifted `3` blocks forward).
- **Redstone Diluter → Grin Extractor → 2×3×3 Industrial Mixer:** Dilute `2 Redstone` + `Water` into `Diluted Redstone`, extract **Grin Extract** from **Grinbloom**/**Venomilia** powder, and synthesize **IC2 Weed-Ex** inside the animated `2×3×3` OBJ multiblock.
- **Manual & Electric Composters + Biogas Ecosystem:** 6-sided automated **Manual Composter** with visual fill levels, **Electric Composter**, **Biogas Weeder**, **Biogas Sprayer**, **Biogas Heat Burner** (`32 HU/t`), and `3×3×3` **Biogas Generator** (`32 EU/t`).

---

<p align="center">
  <img src="../artwork/curseforge/sections/header_genetics.png" alt="Genetics Lab & Seed Storage" width="100%">
</p>

### Seed Lab, 500-Slot Database & 18 Custom IC2 Crops
- **Seed Analyzer, Gene Transposer & Crossing Tool:** Scan seeds up to Level 4, transpose traits, and harvest/rearm crossing sticks in one click.
- **Crop Database Chest & Portable Database:** Stores **500 Seed Bags** with instant search, sorting, favorites, magnetic pickup, and interdimensional access via **Upgrade Linker**.
- **18 Custom IC2 Crops (with dedicated Seed Bag textures):** *Grinbloom*, *Bioreed*, *Nitrobulb*, *Glowbloom*, *Sulfurbud*, *Resincane*, *Cryolotus*, *Domesticated Weed*, *Lazuli Bloom*, *Quartzreed*, *Cupric Moss*, *Stannum Herb*, *Lithivine*, *Voltreed*, *Radbloom*, *Irid Moss*, *Osmium*, and *Starmetal*.

---

<p align="center">
  <img src="../artwork/curseforge/sections/header_logistics.png" alt="Multiblocks & Fluid Logistics" width="100%">
</p>

### Heavy Multiblocks & Greenhouse Engineering
- **3D Cylindrical Agricultural Silo (`3×8×3`):** Zero-EU bulk item storage (`128,000`–`384,000` items) with ladder, walkway, and roof manifold.
- **Industrial IBC Fuel Tank (`3×3×5`) & Fluid Tanks (`3×5×3`):** Zero-EU bulk fluid storage (`512,000 mB` / `128,000 mB`) with 6-side port routing and stackable Universal Fluid Cells.
- **Brushed-Steel Fluid Pipes (6 Variants):** Pipe, Valve, Router, Advanced, Overflow, and Check Valve.
- **Hydroponic Cloche & Greenhouse Architecture:** Glass-cloche **Hydroponic Chamber**, 5 **Greenhouse Glass** variants (including Panes & Stairs), **3 Greenhouse Walls**, **3 Greenhouse Frames**, **Steel & Timber-Steel Girders**, **Trellises**, **Fences/Gates**, **Catwalks**, and level-15 lamps.

---

<p align="center">
  <img src="../artwork/curseforge/sections/header_installation.png" alt="Installation & Compatibility" width="100%">
</p>

### Requirements & Installation
1. Install **Minecraft 1.12.2** with **Forge** (or **CleanroomMC**).
2. Install **IndustrialCraft 2 Experimental** (`industrialcraft-2-2.8.222-ex112.jar`).
3. Drop `IC2-Agronomy-Expansion-0.5.0-alpha12.jar` into your `mods/` folder.
4. *(Optional)* Install **HEI** or **JEI** to browse all 18 custom Seed Bags, machine recipes, and fluid processes, or craft the in-game **Agricultural Manual**.
5. **Documentation:** Full guides in English and Portuguese are available on the [GitHub Wiki](https://github.com/filipeleaalsilva-svg/IC2-Agronomy-Expansion/wiki).
````
