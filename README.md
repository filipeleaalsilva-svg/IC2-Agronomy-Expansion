**English** | [Português (PT-BR)](README.pt-BR.md) | [Official Wiki](https://github.com/filipeleaalsilva-svg/IC2-Agronomy-Expansion/wiki)

# IC2: Agronomy Expansion 0.5.0-alpha13

![Minecraft](https://img.shields.io/badge/Minecraft-1.12.2-62B47A)
![IC2](https://img.shields.io/badge/IC2%20Experimental-2.8.222--ex112-4B7BEC)
![Java](https://img.shields.io/badge/Java-8%20target-ED8B00)
![License](https://img.shields.io/badge/License-MIT-blue)

Addon for **Minecraft 1.12.2** and **IndustrialCraft 2 Experimental (`2.8.222-ex112`)**. It brings together advanced crop automation, remote monitoring, Weed-Ex processing and composting, IC2 seed analysis and indexed storage, multiblock fluid/item logistics, pollination, and a custom line of IC2 crops and fertilizers.

---

## Quick Start (Development & Testing)

Source and resources live in `src/`, build tools in `scripts/build/`, source artwork in `art_src/`, resource packs in `resourcepack/`, and documentation in `docs/`. Local dependencies go in `libs/`; Gradle creates `build/` and packaged deliveries go in `dist/`.

The project uses **Gradle 9.7.0** with **RetroFuturaGradle 2.0.3** (targeting Java 8 bytecode). Gradle 9.7 requires **Java 17 or newer** to run the daemon, while the mod code compiles to Java 8.

The build also uses `libs/ImmersiveEngineering-0.12-98.jar` to compile and test Industrial Mix compatibility. Installing IE in the game enables its Mixer recipes.

Place the audited IC2 JAR at `libs/industrialcraft-2-2.8.222-ex112.jar` (its SHA-256 checksum is verified by the `verifyIc2` task) and run in PowerShell:

```powershell
# Point GRADLE_USER_HOME to the local cache when working offline
$env:GRADLE_USER_HOME = "$PWD\.gradle-home"

# Run the unit test suite offline
.\gradlew.bat test --offline -x downloadFernflower

# Build the main JAR and Cleanroom runtime-test JAR
.\gradlew.bat build reobfRuntimeTests
py scripts\build\verify_artifact.py
```

---

## Installation & Upgrading

1. Copy **only** `IC2-Agronomy-Expansion-0.5.0-alpha13.jar` into your `mods/` folder (do not install the `runtime-tests` JAR).
2. Client and server must run the exact same version (`acceptableRemoteVersions = [0.5.0-alpha13]`).
3. **IndustrialCraft 2 Experimental (`2.8.222-ex112`)** is required (**HEI/JEI** integration is optional).
4. Both the classic light IC2 UI and the dark industrial theme (`#1C1C1D`) are built directly into the mod JAR with a one-click toggle button across machine and storage GUIs.

### Legacy World Migration
- Back up your world before upgrading between alpha versions.
- The legacy **basic Crop Manager** automatically migrates to the **Advanced Crop Manager** after chunk load (up to 32 migrations per tick via `LegacyMigration`), preserving inventory, EU, tanks, area, and controls.
- Removed legacy blocks (`agricultural_collector`, `seed_classifier`, `seed_workbench`) are retired lazily via `LegacyRecoveryTile`, dropping their items on the ground; stored items in inventories are remapped via Forge `MissingMappings`.
- Native IC2 Crop-Matron and Crop Harvester remain available.

---

## Blocks & Features

### Advanced Crop Manager (`advanced_crop_manager`)
- **Recipe:** `HIC / CMC / III` (Crop Harvester, Iridium, Advanced Circuit, Crop-Matron).
- **Specs:** Tier 2, `100,000 EU` base buffer, `20,000 mB` tanks (water and Weed-Ex), 26 internal slots (fertilizers, 15 outputs, 4 IC2 upgrades, and fluid containers).
- **Operation:** Scans from `3×3` up to `17×17` (`1..8` radius, server-configurable) across up to 3 vertical layers (`below / level / above`) with configurable 3D area offset (`offsetX`, `offsetY`, `offsetZ`), never force-loading chunks.
- **Integrated Survey:** The **Data** tab consolidates planted species (respecting IC2 scan level) and real nutrient, hydration, air quality, and light readings at the end of each full sweep.
- **Automation:** Supports Capability input/output (note: in 0.5.0-alpha6+, `ITEM_HANDLER_CAPABILITY` is omitted on the `DOWN` face to avoid crashes with Ender IO 5.5.x Cleanroom conduits).

### Agricultural Probe & Monitor (`agricultural_probe`, `agricultural_monitor`)
- **Probe:** Inspects IC2 crops (respecting scan level) and links machines (`ManagerTile`, `WeederTile`, or `TileEntityCropmatron`) to a Monitor via *Sneak + Right-Click*.
- **Monitor:** `32`-block base range in the same dimension, doubling per *Wireless Range Upgrade* (up to `512` blocks with 4 upgrades).
- **Resources & Network:** `16,000 mB` water and Weed-Ex buffers, 3 fertilizer slots, 1 *Harvest Transfer* slot, 1 *Wireless EU Upgrade* slot (powering the linked target and nearby support machines within `16` blocks), and configurable redstone output (Off / Alarm / Normal / 5s Test).
- **Stop Rules (Auto. Tab):** Remotely pauses the Manager based on water, Weed-Ex, fertilizer, energy, or full-output thresholds; Weed-Ex triggers enable a hysteresis lock until the tank refills to `100%`.

### Biogas Weeder (`biogas_weeder`)
- Dedicated 3D machine with zero EU consumption; uses a `16,000 mB` **IC2 Biogas** tank.
- Scans `2` positions per tick (`1 mB` per loaded position checked + `20 mB` per weed removed), removing only real weeds (`Crops.weed`) without breaking crop sticks or tall crops.
- Each removed weed outputs an IC2 **Weed** item into the machine's dedicated output slot (if full, the weed remains on the Crop Stick).

### Composters (Manual & Electric)
- **Manual Composter (`manual_composter`):** Early-game zero-energy block; accepts `8` organic items via direct world interaction, accelerates with water (`2x`), and produces **Organic Compost** (`organic_compost`).
- **Electric Composter (`electric_composter`):** Tier 1, `20,000 EU` buffer, `16,000 mB` water tank. Converts **`4` organic items + `1,000 mB` water → `1` IC2 Fertilizer** in `200` ticks at `5 EU/t`, supporting 4 IC2 upgrades and a battery slot.

### Weed-Ex Production Line & Thermal Pipe
- **Redstone Diluter (`grin_grinder`):** Tier 2 EU machine replacing the legacy Grin Grinder; mixes `2` Redstone + `250 mB` water → `250 mB` **Diluted Redstone**.
- **Grin Extractor (`grin_extractor`):** Tier 1, `100` ticks at `5 EU/t`; combines `1` Grin Powder + `1,000 mB` water → `1,000 mB` **Grin Extract**.
- **Industrial Mixer (`weed_ex_fabricator` + `industrial_mixer_casing`):** Tier 3 `2×3×3` multiblock with animated 3D OBJ kinematics synthesizing **Weed-Ex** from **Diluted Redstone** + **Grin Extract**.
- **Modular 1×2 Weed-EX Factory Line:** **Thermal Crusher** (`weed_ex_crusher`), **Primary Reactor** (`weed_ex_primary_reactor`), **Maturation Reactor** (`weed_ex_maturation_reactor`), **Controller Synthesizer** (`weed_ex_synthesizer`), and **Output Pressurizer** (`weed_ex_pressurizer`), connected via **Pressurized Fluid Pipes** (`pressurized_fluid_pipe`) on **Industrial Factory Bases** (`industrial_factory_base`).
- **Thermal Pipe (`thermal_pipe`):** Connects `IHeatSource` blocks to compatible machines (up to `100 HU/t`). Supports IC2 wrench dismantling via *Sneak + Right-Click*.

### Seed Analyzer, Storage, Multiblocks & Custom Crops
- **Seed Analyzer (`seed_analyzer`):** Tier 1, `100` ticks at `5 EU/t`; analyzes seed bags up to level 4 and displays genetics and stats in the GUI.
- **Crop Database Chest (`crop_database_chest`) & Portable Database (`portable_crop_database`):** Stores `500` seed bags in a paginated `5×5` grid with text search, sorting (Type / Tier / Stats), favorites (without mutating seed NBT), configurable magnetic pickup, inventory auto-collect, and interdimensional remote linking via **Upgrade Linker (`upgrade_linker`)**.
- **Agricultural Sprinklers (`sprinkler_mk1`, `sprinkler_mk2`, `sprinkler_mk3`):** Zero-EU 3D blocks that hydrate farmland and IC2 crop sticks and accelerate growth (`9×9` on Mk1/Mk2, `17×17` on Mk3; `4×` speed on Mk2/Mk3), with 3 redstone modes via *Sneak + Right-Click*.
- **Agricultural Reservoir (`agricultural_reservoir` + `reservoir_casing`):** `3×5×3` dual-tank multiblock with IC2 power, fluid filters, pump/reserve modules, and capacity upgrades.
- **Industrial Fluid Tank (`fluid_tank` + `fluid_tank_casing`):** Zero-EU `3×5×3` multiblock for bulk single-fluid storage (`128,000 mB` base + up to 8 `+32,000 mB` upgrades), configurable face ports, and redstone auto-extract.
- **Agricultural Silo (`agricultural_silo` + `silo_casing`):** Zero-EU `3×8×3` multiblock for bulk single-item storage (`128,000` base + up to 8 `+32,000` upgrades), template lock, configurable ports, and redstone auto-extract.
- **Fluid Pipe (`fluid_pipe`):** Zero-EU fluid logistics with automatic tank equalization and round-robin distribution across adjacent tanks.
- **Pollinator Hive (`pollinator_hive`) & Greenhouse Glass (`greenhouse_glass`, `timber_greenhouse_glass`, `luminous_greenhouse_glass`, `reinforced_greenhouse_glass`):** The Hive speeds up cross-breeding on nearby double crop sticks (optionally consuming **Mutagenic Powder** to triple cadence); Greenhouse Glass grants a random-tick growth bonus to the crop directly below (`luminous_greenhouse_glass` emits light `15` and works underground/at night without daylight above, while `reinforced_greenhouse_glass` is blast-resistant).
- **Hydroponic Chamber (`hydroponic_chamber`):** Tier 2 EU machine (`50,000 EU`, `16 EU/t`, `16,000 mB` water tank) that grows IC2 Seed Bags in a controlled enclosure (`VirtualCropTile`). Requires any Greenhouse Glass variant above and valid subsoil below (`dirt`/`farmland`/`grass`/`raised_planter_bed`, or `radioactive_soil` for `radbloom`), with optional `3×3` glass dome (`+25%` speed) and adjacent IC2 heat (`+50%` speed) bonuses.
- **Wi-Fi EU Grid & Dish Antenna (`eu_wifi_plug`, `eu_wifi_point`, `eu_dish_antenna`):** 1,000 public/private EU channels (`100,000 EU` smoothing buffer, selectable `T1–T4` output and redstone control) plus area wireless power distribution integrated with `WirelessEuUpgrade`.
- **Biogas Ecosystem (`biogas_generator` + `biogas_generator_casing`, `biogas_sprayer`, `biogas_heat_burner`):** `3×3×3` multiblock EU generator with 3D OBJ/TESR model, EU-free crop sprayer, and IC2 `IHeatSource` burner (`32 HU/t`).
- **Diagonal Sprinkler (`sprinkler_diagonal`) & Crossing Tool (`crossing_tool`):** Independently switched 4-quadrant `9×9` sprinkler with a dry cross walkway, plus a portable tool for harvesting and rearming double crop sticks.
- **Greenhouse Decor, Architecture & Lighting (`greenhouse_frame`, `garden_trellis`, `greenhouse_wall`, `industrial_steel_fence`, `treated_garden_fence`, `treated_garden_gate`, `greenhouse_catwalk`, `greenhouse_vent`, `raised_planter_bed`, `farm_lantern`, `wooden_sconce`, `industrial_lantern`, `glass_lamp`):** Structural frames, trellises, connected foundation walls, material-isolated fences & wall-aligning gates, light-transparent drainage catwalks, louvered vents, fertile planter beds, and light-level-15 wall/floor/ceiling lamps.
- **Agricultural Manual (`agricultural_manual`) & HEI/JEI Plugin:** In-game illustrated guide with search and category index, plus optional HEI/JEI integration for IC2 seeds and mod crops.
- **Wireless EU Upgrade (`wireless_eu_upgrade`):** Implements IC2 `IUpgradeItem`; binds via *Sneak + Right-Click* to `IEnergyStorage` blocks (`BatBox`, `CESU`, `MFE`, `MFSU`), Wi-Fi EU channels, or Dish Antennas to power any IC2 machine with upgrade slots.
- **Multiblock Projector (`multiblock_projector`):** Holographic blueprint viewer with layer-by-layer projection and atomic instant-build for the mod's multiblocks.
- **Overhead Irrigation (`overhead_irrigation_pipe`, `hanging_sprinkler`):** Slim brushed-steel overhead water rails feeding directional `9×9` hanging sprinklers without EU consumption.
- **Custom Crops & Fertilizers:** Registers `18` IC2 crop species (`grinbloom`, `bioreed`, `nitrobulb`, `glowbloom`, `sulfurbud`, `lazuli_bloom`, `quartzreed`, `lithivine`, `irid_moss`, `radbloom` with `radioactive_soil`, `resincane`, `cryolotus`, `cupric_moss`, `stannum_herb`, `voltreed`, `osmium`, `starmetal`, and `weed_crop`), materials (`bio_fiber`, `nitro_essence`, `mutagenic_powder`), and fertilizers (`organic_compost`, `catalytic_fertilizer`).

---

## Architecture Overview

| Package | Responsibility |
|---|---|
| `br.cropmanager` | Central registry (`CropManager`), configuration (`ManagerConfig`), networking (`ManagerNetwork`), proxies (`CommonProxy`/`ClientProxy`), shared bases (`FarmTile`, `PoweredMachineTile`, `EquipmentLayout`, `StorageMultiblockSupport`), machines and TileEntities (`ManagerTile`, `MonitorTile`, `WeederTile`, `ComposterTile`, `GrinGrinderTile`, `GrinExtractorTile`, `WeedExFabricatorTile`, `SeedAnalyzerTile`, `HydroponicChamberTile`, `VirtualCropTile`, `ManualComposterTile`, `ThermalPipeTile`, `SprinklerTile`, `DiagonalSprinklerTile`, `PollinatorHiveTile`, `FluidPipeTile`, `AgriculturalReservoirTile`, `IndustrialTankTile`, `AgriculturalSiloTile`, `BiogasGeneratorTile`, `BiogasSprayerTile`, `BiogasHeatBurnerTile`, `EuWifiPlugTile`, `EuWifiPointTile`, `EuDishAntennaTile`, `WirelessEuGridData`), tools (`CrossingTool`, `FarmTool`, `WirelessEuUpgrade`), pure logic (`ScanLogic`, `AutomationRules`, `CropSurvey`, `ManagerSettings`, `AlarmLogic`, `EnergyWarning`, `CrossBreedingHelper`, `StorageMultiblock`), and GUIs/renderers. |
| `br.cropmanager.crop` | Registry (`CropRegistry`), base card (`BaseCropCard`), `RadbloomCropCard`, and catalyzed soil mechanics. |
| `br.cropmanager.chest.*` | Block, unit inventory, portable item, linker, networking, recipes, search/genetics integration, and Crop Database Chest GUI (`500` slots). |
| `br.cropmanager.guide` | In-game Agricultural Manual (`ItemAgriculturalManual`, `GuiAgriculturalManual`, `ManualRegistry`, `ManualCategory`, `ManualEntry`). |
| `br.cropmanager.jei` | Optional HEI/JEI integration (`CropManagerJeiPlugin`, `CropRecipeCategory`, `CropRecipeWrapper`). |

---

## Configuration (`config/cropmanager.cfg`)

Main keys loaded by `ManagerConfig`:

| Category | Key | Default | Range | Description |
|---|---|---:|---:|---|
| `processing` | `baseIntervalTicks` | `2` | `1–20` | Ticks per position without upgrades |
| `processing` | `maxPositionsPerTick` | `8` | `1–32` | Cap on positions scanned per tick |
| `area` | `maxRadius` | `8` | `1–16` | Maximum horizontal radius allowed by server |
| `area` | `defaultRadius` | `4` | `1–maxRadius` | Default radius for newly placed machines |
| `area` | `defaultLayers` | `7` | `1–7` | Layer bitmask (`1` below, `2` level, `4` above) |
| `energy` | `scanEU` / `careEU` / `harvestEU` | `1` / `10` / `20` | `1–1000` | Base EU cost per scan, care, and harvest |
| `advanced_manager` | `advancedEnergyCapacity` | `100000` | `1000–10M` | Advanced Crop Manager base EU buffer |
| `advanced_manager` | `advancedTankCapacity` | `20000` | `1000–1M` | Water and Weed-Ex tank capacity (mB) |
| `monitor` | `baseRange` | `32` | `1–512` | Base Monitor range in blocks |
| `monitor` | `wirelessEuRatePerUpgrade` | `256` | `1–100000` | Transfer rate (EU/t) per Wireless EU upgrade |
| `weeder` | `gasCapacity` | `16000` | `1000–1M` | Biogas tank capacity (mB) |
| `composter` | `requiredItems` / `waterPerRecipe` | `4` / `1000` | `1–64` / `0–16000` | Organic inputs and water per fertilizer |
| `thermal_pipe` | `maxHeatPerTick` | `100` | `1–100000` | Heat transfer cap per tick (HU/t) |
| `database_chest` | `autoCollectRadius` | `3` | `1–16` | Magnetic pickup radius of the Database Chest |
| `crops` | `enableCustomCrops` | `true` | `true/false` | Enables registration of custom IC2 crop species |
| `hydroponic_chamber` | `durationTicks` / `euPerTick` | `200` / `16` | `10–72k` / `1–10k` | Base cycle duration and EU/t of the Hydroponic Chamber |
| `wifi_grid` | `channelBufferEU` | `100000` | `1k–10M` | Smoothing EU buffer per Wi-Fi EU channel |
| `dish_antenna` | `baseRadius` / `maxTransferPerTick` | `16` / `512` | `4–64` / `32–16k` | Dish Antenna base radius and max wireless EU/t |

See [docs/CONFIGURACAO.md](docs/CONFIGURACAO.md) for detailed formulas.

---

## Tests & Quality

- **`src/test/java/br/cropmanager/**`:** **290 unit tests** across **45 suites** covering scan logic, automation rules, NBT persistence, capabilities, asset/i18n integrity (`796` `en_us`/`pt_br` keys), Hydroponic Chamber, Wi-Fi EU grid, Dish Antenna, Biogas machines, multiblocks, fluid pipes, pollination, Database Chest inventory, recipes, and dupe protection.
- **`src/runtimeTest/java/br/cropmanager/**`:** Separate addon (`cropmanager_tests`, never packaged in the release JAR) for live Cleanroom runtime validation (`RuntimeChecks.java` and `ClientChecks.java`).

---

## Additional Documentation

- [Project Architecture & Category Index (`docs/PROJECT_INDEX.md`)](docs/PROJECT_INDEX.md)
- [Code Review Report (`docs/reports/REVISAO_CODIGO.md`)](docs/reports/REVISAO_CODIGO.md)
- [Technical Report (`docs/reports/RELATORIO_TECNICO.md`)](docs/reports/RELATORIO_TECNICO.md)
- [Changelog (`CHANGELOG.md`)](CHANGELOG.md)
- [Configuration & Formulas (`docs/CONFIGURACAO.md`)](docs/CONFIGURACAO.md)
- [Cleanroom Validation Guide (`docs/reports/VALIDACAO.md`)](docs/reports/VALIDACAO.md)
- [Previous Technical Verification (`docs/reports/VERIFICACAO.md`)](docs/reports/VERIFICACAO.md)

---

## License

Released under the [MIT License](LICENSE).
