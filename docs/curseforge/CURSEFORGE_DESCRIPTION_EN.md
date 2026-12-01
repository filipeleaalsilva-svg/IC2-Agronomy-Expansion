# IC2: Agronomy Expansion

**IC2: Agronomy Expansion** is a complete agricultural automation, genetics, logistics, and greenhouse engineering addon for **Minecraft 1.12.2** and **IndustrialCraft 2 Experimental (`2.8.222-ex112`)** (compatible with Forge and CleanroomMC).

It turns IC2 crop breeding and farming into a cohesive industrial system: 3D crop care and harvesting, remote telemetry with hysteresis rules, 3D glass-cloche hydroponics, overhead rail irrigation, a `2×3×3` Industrial Mixer for Weed-Ex chemistry, a Biogas-powered farm ecosystem, `3×5×3` / `3×3×5` / `3×8×3` multiblock storage, 500-slot indexed seed storage, built-in Light/Dark GUI theming, and **18 custom IC2 crop species**.

---

## Requirements

* **Minecraft:** `1.12.2`
* **Mod Loader:** Minecraft Forge (or CleanroomMC `1.12.2`)
* **Required Dependency:** **IndustrialCraft 2 Experimental** (`ic2@[2.8.222-ex112]`)
* **Optional Integration:** **HEI / JEI** (searchable IC2 Seed Bags with custom species textures + custom crop recipes tab)
* **Java:** Java 8+ (Java 21+ supported on CleanroomMC)

---

## Key Features

### 1. 3D Crop Automation & Remote Monitoring
* **Advanced Crop Manager:** Tier 2 EU machine (`100,000 EU`, `20,000 mB` Water & Weed-Ex tanks) that fertilizes, hydrates, applies Weed-Ex, clears weeds (with the **Weed Killer Upgrade**), and harvests IC2 crops across a configurable `3×3` to `17×17` area (up to 3 vertical layers + 3D offset). Includes a live environmental census and genetic filtering.
* **Agricultural Monitor, Machine Manager & Probe:** Link machines with the **Agricultural Probe** (`32`-block base range, up to `512` with **Wireless Range Upgrades**). Control operations remotely, transfer harvests wirelessly, distribute **Wireless EU**, emit Redstone alarms, and configure automatic stop rules with a `100%` Weed-Ex hysteresis lock.

### 2. Overhead Irrigation, Greenhouses & 3D Hydroponic Cloche
* **Overhead Irrigation Pipe & Hanging Sprinkler:** Slim `3×3 px` brushed-steel overhead water rails feeding directional rail/wall-mounted sprinklers (`8,000 mB` tank, 3 redstone modes, `9×9` directional spray zone shifted `3` blocks forward across `dy ∈ [-4..0]` with diagonal water spray particles).
* **Agricultural Sprinklers (Mk1–Mk3):** Zero-EU 3D sprinklers covering `9×9` (`Mk1/Mk2`) or `17×17` (`Mk3`, `4×` speed).
* **Hydroponic Chamber:** Tier 2 EU glass-cloche terrarium (`50,000 EU`, `16 EU/t`, `16,000 mB` water tank) with a glowing animated front port, internal hanging grow-lantern, and live crop + substrate rendering inside the dome. Safely contains **Radbloom** radiation and gains `+25%` speed from a `3×3` Greenhouse Glass dome and `+50%` from adjacent IC2 heat.
* **Greenhouse Architecture:** 5 **Greenhouse Glass** styles (Standard, Timber, light-15 **Luminous**, **Reinforced**, and **Steel-Framed**, each with Panes & Stairs), **3 Greenhouse Walls**, **3 Greenhouse Frames**, **Steel & Timber-Steel Girders**, **Garden Trellises**, **Steel/Garden Fences & Gates**, **Drainage Catwalks**, **Raised Planter Beds**, and 4 level-15 lamps.

### 3. Chemical Line, Composting & Biogas Ecosystem
* **2×3×3 Industrial Mixer (`weed_ex_fabricator`):** Tier 3 EU animated OBJ multiblock that synthesizes **IC2 Weed-Ex** from **Diluted Redstone** + **Grin Extract**.
* **Redstone Diluter & Grin Extractor:** Tier 2 **Redstone Diluter** mixes `2 Redstone` + `Water` into `250 mB Diluted Redstone`, while the **Grin Extractor** processes **Grin Powder** (harvested from **Grinbloom** / **Venomilia**) into **Grin Extract**.
* **Manual & Electric Composters:** **Manual Composter** (0 EU, `2×` speed with water, full 6-sided hopper/duct automation and visual fill stages) produces **Organic Compost**; **Electric Composter** converts organic items + water into **IC2 Fertilizer**.
* **Biogas Farm Machines & Heat:** **Biogas Weeder** (zero-EU weed extraction outputting IC2 `Weed`), **Biogas Sprayer** (`9×9` zero-EU crop care), **Biogas Heat Burner** (`32 HU/t` `IHeatSource`), **Thermal Pipe** (`100 HU/t`), and **Agricultural Biogas Generator** (`3×3×3` multiblock, `32 EU/t`).

### 4. Genetics, 500-Slot Seed Database & 18 Custom Crops
* **Seed Analyzer, Gene Transposer & Crossing Tool:** Scan IC2 Seed Bags up to `4/4`, transfer traits via **Gene Transposer**, and harvest/rearm double crop sticks in one click.
* **Pollinator Hive & Mutagenic Powder:** Accelerates double crop stick cross-breeding (`3×` faster when charged).
* **Crop Database Chest & Portable Database:** `500` IC2 Seed Bag slots with instant search, sorting, Favorites (`Middle-Click` / `Shift+R`), magnetic pickup, and interdimensional linking via **Upgrade Linker**.
* **18 Custom IC2 Crop Species (with unique Seed Bag textures):**
  * *Support & Resource Crops:* **Grinbloom**, **Bioreed**, **Nitrobulb**, **Glowbloom**, **Sulfurbud**, **Resincane**, **Cryolotus**, **Domesticated Weed**.
  * *Catalyzed Crops (require **Catalytic Fertilizer** past stage 2):* **Lazuli Bloom**, **Quartzreed**, **Cupric Moss**, **Stannum Herb**, **Lithivine**, **Voltreed**, **Radbloom** (`Radioactive Soil`), **Irid Moss**, **Osmium**, and **Starmetal**.

### 5. Heavy Multiblocks & Fluid Logistics
* **Agricultural Reservoir (`3×5×3`):** Tier 1 EU dual-tank multiblock with fluid filters and expansion modules.
* **Industrial Fluid Reservoir (`3×5×3`) & Industrial IBC Fuel Tank (`3×3×5`):** Zero-EU bulk fluid storage (`128,000 mB` / `512,000 mB` base) with configurable 6-side ports and comparator output.
* **Agricultural Grain Silo (`3×8×3`):** 3D cylindrical OBJ multiblock storing `128,000`–`384,000` items with automated port routing and stackable **Universal Fluid Cells** in tank slots.
* **Brushed-Steel Fluid Pipes (6 Variants):** Standard, Valve, Router, Advanced, Overflow, and Check Valve pipes for zero-EU fluid transport.

---

## Built-In Light & Dark GUI Theme

Every machine, tank, silo, and database chest includes a **Light / Dark GUI toggle button** right in the interface—switch seamlessly between classic IC2 light panels and the sleek `#1C1C1D` dark industrial theme with automatic text contrast.

---

## Installation & World Migration

1. Install **Minecraft 1.12.2** with Forge (or CleanroomMC) and **IC2 Experimental `2.8.222-ex112`**.
2. Drop `IC2-Agronomy-Expansion-0.5.0-alpha12.jar` into `mods/` (do not install `-sources` or `-runtime-tests` JARs).
3. Client and server must run the exact same mod version.
4. **Updating from older alphas:** Back up your world first. Legacy machines, inventories, and retired blocks/items migrate safely on chunk load (`legacyDrops` & Forge `MissingMappings`).

---

## Links & Languages

* **Full Wiki (PT-BR & EN):** [GitHub Wiki](https://github.com/filipeleaalsilva-svg/IC2-Agronomy-Expansion/wiki)
* **Source Code & Issue Tracker:** [GitHub Repository](https://github.com/filipeleaalsilva-svg/IC2-Agronomy-Expansion)
* **Supported Languages:** English (`en_us`) and Portuguese - Brazil (`pt_br`)
* **License:** MIT License
