---
title: "Página 2 — Implementações (162 classes)"
version: "0.5.0-alpha12"
updated: "01/12/2026 03:58"
tags: [implementacoes, arquitetura, codigo]
---

# Página 2 — Implementações e Arquitetura

Voltar para [[00-Home]].

Mapeamento automático de todas as **162 classes Java** atualmente implementadas em `src/main/java/br/cropmanager/`, organizadas por subsistema.

## Visão Geral dos Subsistemas

| Subsistema | Classes |
| :--- | :---: |
| Núcleo, Configuração, Rede, Proxies e Migração | 9 |
| Automação de Lavoura, Varredura 3D e Monitoramento | 19 |
| Máquinas Elétricas (EU), Química, Biogás e Transporte Térmico | 23 |
| Multiblocos 3D e Logística de Fluidos/Armazenamento | 33 |
| Estufas, Irrigação, Polinização, Solo e Arquitetura | 18 |
| Itens, Ferramentas, Genética e Motor Visual de GUI | 19 |
| Baú de Dados de Cultivos e Terminal Portátil (`br.cropmanager.chest.*`) | 26 |
| Cultivos Customizados IC2 (`br.cropmanager.crop.*`) | 6 |
| Manual Agrícola In-Game (`br.cropmanager.guide.*`) | 5 |
| Integração JEI / HEI (`br.cropmanager.jei.*`) | 4 |

---

## Núcleo, Configuração, Rede, Proxies e Migração (9)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `ClientProxy.java` | Módulo de implementação do mod. |
| `CommonProxy.java` | Módulo de implementação do mod. |
| `CropManager.java` | Ponto de entrada principal do mod IC2: Agronomy Expansion para Minecraft 1.12.2 e IC2 Experimental. |
| `FarmTile.java` | Classe base para entidades de bloco (TileEntities) das máquinas agrícolas do mod. |
| `LegacyMigration.java` | Defers block replacement until chunk/TileEntity loading has finished. |
| `LegacyRecoveryTile.java` | Reads retired Crop Manager tile IDs so older saves can finish loading safely. |
| `ManagerConfig.java` | Configuração centralizada do Crop Manager carregada a partir de `config/cropmanager.cfg`. |
| `ManagerNetwork.java` | Canal de rede ({@link SimpleNetworkWrapper}) responsável pela sincronização cliente-servidor de estados de máquina, ações de interface, leitura da sonda e buscas no Baú de Dados. |
| `PoweredMachineTile.java` | Shared base for Tier-1 EU support machines with IC2 upgrades, battery discharge, progress scaling, and automated item capability exposure. |

## Automação de Lavoura, Varredura 3D e Monitoramento (19)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `AdvancedManagerTile.java` | Módulo de implementação do mod. |
| `AlarmLogic.java` | Módulo de implementação do mod. |
| `AreaPreview.java` | One local preview; never requests chunks or changes machine settings. |
| `AreaWidgets.java` | Módulo de implementação do mod. |
| `AutomationRules.java` | Tank rules and a persistent stop latch; independent of any monitor being loaded. |
| `CropSurvey.java` | One completed scan's planted species and real IC2 environment samples. |
| `CropSurveyWidgets.java` | Local presentation of completed surveys; no inventory slots or server actions. |
| `EnergyWarning.java` | Keeps a failed action's energy requirement between scan ticks. |
| `MachineManagerGui.java` | Módulo de implementação do mod. |
| `MachineManagerTile.java` | Módulo de implementação do mod. |
| `ManagerBlock.java` | Módulo de implementação do mod. |
| `ManagerContainer.java` | Container servidor-cliente do {@link ManagerTile}, sincronizando os 26 slots internos (fertilizante, saída de colheita, upgrades e recipientes de fluido) e o estado de telemetria via rede. |
| `ManagerGui.java` | Módulo de implementação do mod. |
| `ManagerSettings.java` | Applies one GUI control to the latest server state, never a client snapshot. |
| `ManagerTile.java` | Entidade de bloco do Crop Manager (básico legado e {@link AdvancedManagerTile} avançado). |
| `MonitorRenderer.java` | Módulo de implementação do mod. |
| `MonitorTile.java` | Entidade de bloco do Monitor Agrícola. |
| `MonitorUpgradeItem.java` | Typed item for Crop Manager / Agricultural Monitor upgrades with localized tooltip. |
| `ScanLogic.java` | Pure traversal and budgeting rules, shared by the machine and its tests. |

## Máquinas Elétricas (EU), Química, Biogás e Transporte Térmico (23)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `AgriculturalMachineBlock.java` | Módulo de implementação do mod. |
| `AgriculturalMachineGui.java` | Módulo de implementação do mod. |
| `BiogasGeneratorRenderer.java` | Renders the 3x3x3 IC2 Biogas Generator OBJ mesh and biogas sight-glass level. |
| `BiogasGeneratorTile.java` | Módulo de implementação do mod. |
| `BiogasHeatBurnerTile.java` | Módulo de implementação do mod. |
| `BiogasSprayerTile.java` | Módulo de implementação do mod. |
| `ComposterTile.java` | Entidade de bloco da Composteira Elétrica (Tier 1). |
| `EquipmentContainer.java` | Container compartilhado pelas máquinas de suporte ({@link MonitorTile}, {@link WeederTile}, {@link ComposterTile}, {@link GrinGrinderTile}, {@link GrinExtractorTile}, {@link WeedExFabricatorTile} e {@link SeedAnalyzerTile}). |
| `EquipmentGui.java` | Módulo de implementação do mod. |
| `EquipmentLayout.java` | Declarative slot layout and shift-click routing descriptor for {@link EquipmentContainer}. |
| `GeneTransposerTile.java` | Máquina de suporte Tier 2 que transpõe genes entre dois sacos de sementes do IC2. |
| `GrindingBlade.java` | Módulo de implementação do mod. |
| `GrinExtractorTile.java` | Entidade de bloco do Extrator de Grin (Tier 1). |
| `GrinGrinderTile.java` | Entidade de bloco do Moedor de Grin (Tier 1). |
| `HydroponicChamberRenderer.java` | Renders the planted IC2 crop growing on top of the {@link HydroponicChamberTile} inside its Greenhouse Glass dome, inspired by Immersive Engineering's Garden Cloche. |
| `HydroponicChamberTile.java` | Tier-2 EU Hydroponic Chamber that cultivates IC2 Seed Bags inside a controlled structural enclosure. |
| `ManualComposterBlock.java` | Wooden Actually-Additions-style half-height manual composter with direct right-click interaction. |
| `ManualComposterTile.java` | Early-game non-electric composter tile: turns organic inputs into Organic Compost over time. |
| `SeedAnalyzerTile.java` | Máquina de suporte Tier 1 que analisa sacos de sementes do IC2 em lote até o nível 4. |
| `ThermalPipeTile.java` | Passive thermal link that forwards IC2 heat requests through adjacent pipes. |
| `VirtualCropTile.java` | Lightweight {@link ICropTile} adapter used by {@link HydroponicChamberTile} to evaluate {@link CropCard#getGain(ICropTile)} safely for both vanilla IC2 and custom crops without triggering world crop ticks or radiation auras. |
| `WeederTile.java` | Entidade de bloco do Capinador a Biogás. |
| `WeedExFabricatorTile.java` | Misturador de Weed-Ex (Tier 1): combina Extrato de Grin e redstone para produzir fluido Weed-Ex. |

## Multiblocos 3D e Logística de Fluidos/Armazenamento (33)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `AgriculturalReservoirBlock.java` | Controller for the scalable agricultural reservoir. |
| `AgriculturalReservoirTile.java` | Master TileEntity for the 3x3xH two-fluid agricultural reservoir. |
| `AgriculturalSiloBlock.java` | Controller for the EU-free 3x8x3 Agricultural Grain Silo bulk storage multiblock. |
| `AgriculturalSiloContainer.java` | Container for the Agricultural Grain Silo GUI (ID 17) with virtual bulk deposit/withdraw slots. |
| `AgriculturalSiloGui.java` | Clean single-tab GUI for the EU-free 3x8x3 Agricultural Grain Silo. |
| `AgriculturalSiloRenderer.java` | Renders the 3x8x3 Agricultural Grain Silo OBJ mesh, grain level gauge, and stored item icon. |
| `AgriculturalSiloTile.java` | Master TileEntity for the EU-free 3x8x3 single-item bulk Agricultural Grain Silo. |
| `FluidPipeBlock.java` | Non-EU fluid pipe family: - PIPE: standard fluid pipe - RESTRICTOR (fluid_pipe_valve): redstone valve (normal/inverted) - ROUTER (fluid_pipe_router): 6-side per-fluid router with GUI - ADVANCED (advanced_fluid_pipe): 4-channel high-throughput pipe - OVERFLOW (fluid_pipe_overflow): voids excess fluid only when network tanks are full - CHECK (fluid_pipe_check): 6-way one-way check valve (anti-backflow) All variants support Wrench right-click on a face to disconnect/reconnect that side. |
| `FluidPipeRouterGui.java` | Compact 6-side per-fluid filter GUI for the Fluid Pipe Router (GUI ID 28). |
| `FluidPipeTile.java` | Shared TileEntity for the Fluid Pipe family: PIPE, RESTRICTOR (valve), ROUTER (6-side fluid filter), ADVANCED (4 parallel fluid channels), OVERFLOW (excess void drain), and CHECK (one-way anti-backflow valve). |
| `FuelTankBlock.java` | Controller for the EU-free 3x3x5 horizontal Industrial IBC Fuel Tank multiblock. |
| `FuelTankContainer.java` | Container for the high-capacity 3x3x5 IBC Fuel Tank GUI (ID 27). |
| `FuelTankGui.java` | GUI for the high-capacity 3x3x5 IBC Fuel Tank with 6-side Pull/Push/Both config and Auto-Pull/Auto-Push toggles. |
| `FuelTankRenderer.java` | Renders the 3x3x5 horizontal Industrial IBC Fuel Tank OBJ mesh. |
| `FuelTankTile.java` | Master TileEntity for the EU-free 3x3x5 horizontal high-capacity IBC Fuel Tank multiblock. |
| `IndustrialTankBlock.java` | Controller for the EU-free 3x5x3 single-fluid Industrial Fluid Reservoir multiblock. |
| `IndustrialTankContainer.java` | Container for the single-fluid Industrial Fluid Reservoir GUI (ID 16). |
| `IndustrialTankGui.java` | Clean single-tab GUI for the EU-free Industrial Fluid Reservoir. |
| `IndustrialTankRenderer.java` | Renders the 3x5x3 Industrial Fluid Reservoir OBJ mesh and single-column sight-glass fluid level. |
| `IndustrialTankTile.java` | Master TileEntity for the EU-free 3x5x3 single-fluid Industrial Fluid Reservoir. |
| `MultiblockObjModel.java` | Renders a multiblock OBJ/MTL mesh in controller-relative coordinates with a single-column glass level fill. |
| `ReservoirCasingBlock.java` | Structural shell block; part appearance is derived from its cached controller offset. |
| `ReservoirCasingTile.java` | Non-ticking casing endpoint that forwards formed-structure capabilities to its controller. |
| `ReservoirContainer.java` | Container slots align with the supplied IC2-style reservoir panel. |
| `ReservoirGui.java` | Módulo de implementação do mod. |
| `ReservoirRenderer.java` | Draws the two decorative liquid columns inside the structure's strictly-air core. |
| `ReservoirTowerModel.java` | Draws the supplied multiblock OBJ in controller-relative coordinates. |
| `StorageCasingBlock.java` | Structural shell block for EU-free 3xHx3 storage multiblocks (3x5x3 fluid tank and 3x8x3 agricultural silo). |
| `StorageCasingTile.java` | Non-ticking, EU-free casing endpoint that forwards formed-structure access to its controller. |
| `StorageMultiblock.java` | Shared contract for EU-free 3xHx3 storage multiblock controllers exposed via {@link StorageCasingTile}. |
| `StorageMultiblockSupport.java` | Shared geometry, validation, casing-binding, and comparator helpers for 3xHx3 storage multiblocks. |
| `TankLevelAlarm.java` | The persistent binary level alarm, independent of proportional comparator and valve settings. |
| `TankLevelAlarmGui.java` | Módulo de implementação do mod. |

## Estufas, Irrigação, Polinização, Solo e Arquitetura (18)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `AgronomyFenceBlock.java` | Connected agricultural and industrial fence with chunk-safe neighbor checks. |
| `AgronomyFenceGateBlock.java` | Treated wood-and-copper garden fence gate that also lowers into `IN_WALL` alignment when placed beside {@link GreenhouseWallBlock} or vanilla walls. |
| `ConnectedGreenhouseGlassBlock.java` | Steel-framed greenhouse glass: translucent glass whose thin steel frame is drawn only on edges that do not touch another block of the same type, so adjacent panes merge into one continuous window. |
| `DecorativeBlock.java` | Decorative agricultural and greenhouse building blocks. |
| `FarmLanternBlock.java` | Tickless decorative Farm Lantern supporting floor, ceiling (hanging), and wall-bracket mounting. |
| `GreenhouseCatwalkBlock.java` | Top-flush perforated IC2 steel catwalk grate (y = 13..16) for greenhouse aisles over pipes. |
| `GreenhouseGlassBlock.java` | Cutout greenhouse pane that gives one directly adjacent IC2 crop a small growth boost. |
| `GreenhouseGlassPaneBlock.java` | Connected cutout greenhouse glass pane for walls and partitions across all four Greenhouse Glass variants. |
| `GreenhouseGlassStairsBlock.java` | Cutout sloped greenhouse glass stairs for pitched greenhouse roofs across all four variants. |
| `GreenhouseHeaterTile.java` | A sealed section of greenhouse wall that draws heat from its outside face. |
| `GreenhouseRoom.java` | A naturally built rectangular greenhouse, including its floor, walls and roof. |
| `GreenhouseWallBlock.java` | Connected masonry-and-steel foundation wall for greenhouse bases and farm perimeters. |
| `PollinatorHiveBlock.java` | Passive IC2-style hive which accelerates one nearby double-crop crossing site per pulse. |
| `PollinatorHiveTile.java` | Stores Mutagenic Powder charges and runs one safe cross-breeding pulse at a time. |
| `RadioactiveSoilBlock.java` | Required subsoil block beneath farmland to cultivate radioactive IC2 crops (Radbloom). |
| `SprinklerBlock.java` | 3D tiered agricultural sprinkler (Mk1: 9x9 1x, Mk2: 9x9 4x, Mk3: 17x17 4x). |
| `SprinklerTile.java` | Tiered agricultural sprinkler: hydrates farmland & IC2 crops and accelerates crop growth without EU. |
| `WeedPlantingHandler.java` | Allows planting the native IC2 Weed item (`ic2:crop_res#weed`) directly onto empty single IC2 crop sticks so players can run dedicated Weed plots with an offset Biogas Weeder to mass-produce IC2 Fertilizer. |

## Itens, Ferramentas, Genética e Motor Visual de GUI (19)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `CropCatalog.java` | Módulo de implementação do mod. |
| `CrossBreedingHelper.java` | Shared cross-breeding acceleration and safe stat-bonus logic for IC2 double crop sticks. |
| `CrossingTool.java` | Módulo de implementação do mod. |
| `CrossingToolContainer.java` | Módulo de implementação do mod. |
| `CrossingToolGui.java` | Módulo de implementação do mod. |
| `EuWifiContainer.java` | Shared server/client container for {@link EuWifiPlugTile} and {@link EuWifiPointTile}. |
| `FarmButton.java` | Módulo de implementação do mod. |
| `FarmGuiStyle.java` | Samples the installed IC2 skin directly, including its original info icon. |
| `FarmTool.java` | Módulo de implementação do mod. |
| `FertilizerItem.java` | Custom fertilizers compatible with IC2 crops and the Advanced Crop Manager. |
| `HybridFiberCableBlock.java` | Módulo de implementação do mod. |
| `HybridFiberCableTile.java` | IC2 glass-fiber conductor with a separate, bufferless item route. |
| `MutagenicPowderItem.java` | Consumable powder that accelerates IC2 cross-breeding on double crop sticks while suppressing weeds. |
| `ProbeGui.java` | Módulo de implementação do mod. |
| `SurfaceRedstoneWireBlock.java` | Surface-mounted, single-channel redstone wire. |
| `SurfaceRedstoneWireTile.java` | Módulo de implementação do mod. |
| `TooltipItem.java` | Simple named item with a localized client-only tooltip. |
| `UiNumbers.java` | Display-only rounding: machine decisions always use the original values. |
| `WirelessEuUpgrade.java` | IC2-compatible upgrade that wirelessly draws EU from a linked IC2 energy storage (BatBox, CESU, MFE, MFSU, etc.) into any IUpgradableBlock machine. |

## Baú de Dados de Cultivos e Terminal Portátil (`br.cropmanager.chest.*`) (26)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `chest/block/BlockCropDatabaseChest.java` | Módulo de implementação do mod. |
| `chest/client/CropChestRenderer.java` | Two textured boxes preserve the original six faces, with a vanilla-style hinge. |
| `chest/client/CropGuiLayout.java` | Geometry only: shared by the renderer, hit testing and headless layout checks. |
| `chest/client/GuiCropDatabaseChest.java` | Fixed-size crop display and independently opening side drawers. No font scaling. |
| `chest/crafting/CropChestRecipe.java` | Fixed layout: each universal cell supplies one bucket and is returned. |
| `chest/crafting/PortableCropRecipe.java` | Módulo de implementação do mod. |
| `chest/crafting/PortableLinkRecipe.java` | Shapeless recipe that applies a bound Upgrade Linker onto a Portable Crop Database, preserving all stored seeds and settings inside the portable item. |
| `chest/integration/CropInformation.java` | Read-only snapshot. Never writes analysis or statistics back to the bag. |
| `chest/integration/PackCropProducts.java` | Declared alternatives from E2E-E 1.87.3, not a simulated harvest. |
| `chest/integration/ProductionInformation.java` | Módulo de implementação do mod. |
| `chest/integration/SeedSearch.java` | Módulo de implementação do mod. |
| `chest/inventory/ChestSettings.java` | Settings for the tier 3 chest. Seed Bag NBT is never modified. |
| `chest/inventory/ContainerCropDatabaseChest.java` | Container paginado e filtrável compartilhado pelo Baú de Dados de Cultivos, Database Portátil e acesso remoto vinculado (GUI 11, 12 e 13). |
| `chest/inventory/LegacyModularChestTile.java` | Read-only compatibility type for worlds made with the removed 0.8 modular block. |
| `chest/inventory/PortableCropInventory.java` | Reuses the chest container without registering a world TileEntity or changing Seed Bag NBT. |
| `chest/inventory/SeedInventory.java` | Seed-only storage shared by the GUI and automation. |
| `chest/inventory/SeedSortMode.java` | Módulo de implementação do mod. |
| `chest/inventory/TileCropDatabaseChest.java` | Entidade de bloco do Baú de Dados de Cultivos com capacidade para 500 sacos de sementes IC2. |
| `chest/inventory/TileCropDatabaseChest125.java` | Módulo de implementação do mod. |
| `chest/inventory/TileCropDatabaseChest250.java` | Separate tile ID keeps capacity fixed when loading worlds and synchronizing chunks. |
| `chest/item/ItemPortableCropDatabase.java` | Resolves the linked {@link TileCropDatabaseChest} from the item stack's NBT. |
| `chest/item/ItemUpgradeLinker.java` | Upgrade item that binds to a placed Crop Database Chest and links it to a Portable Crop Database. |
| `chest/item/PortableSeedPickup.java` | Copies input, tries enabled portables in slot order, then the offhand. Never changes the supplied stack. |
| `chest/network/ChestMessage.java` | Search requests and view acknowledgements use the currently open window only. |
| `chest/network/ChestSettingsMessage.java` | Sends the placed chest's saved settings to the player viewing it. |
| `chest/network/ChestViewMessage.java` | Compact view-mapping packet replacing 506 `SPacketWindowProperty` updates whenever the Crop Database Chest view changes. |

## Cultivos Customizados IC2 (`br.cropmanager.crop.*`) (6)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `crop/BaseCropCard.java` | Shared IC2 CropCard base for Crop Manager species, with optional Catalytic Soil requirement. |
| `crop/CropPluginCompat.java` | Optional soft integration with "IC2 Crop Breeding Plugin": registers every Crop Manager crop with `crops.api.CropPluginAPI#registerCropCard(CropCard, ItemStack)` so the plugin lists them (with their drop as display item). Uses reflection; does nothing when the plugin is absent. |
| `crop/CropRegistry.java` | Registers Crop Manager's custom IC2 crops (Agricultural Support + Catalyzed species). |
| `crop/OsmiumCrop.java` | Módulo de implementação do mod. |
| `crop/RadbloomCropCard.java` | Catalyzed radioactive crop: requires Radioactive Soil beneath farmland and emits IC2 radiation when mature. |
| `crop/StarmetalCrop.java` | The last stage requires starlight produced by a nearby Astral Sorcery collector crystal. |

## Manual Agrícola In-Game (`br.cropmanager.guide.*`) (5)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `guide/GuiAgriculturalManual.java` | Módulo de implementação do mod. |
| `guide/ItemAgriculturalManual.java` | In-game illustrated guide book item that opens {@link GuiAgriculturalManual} on the client. |
| `guide/ManualCategory.java` | Módulo de implementação do mod. |
| `guide/ManualEntry.java` | Módulo de implementação do mod. |
| `guide/ManualRegistry.java` | Módulo de implementação do mod. |

## Integração JEI / HEI (`br.cropmanager.jei.*`) (4)

| Classe | Resumo da Implementação |
| :--- | :--- |
| `jei/CatalogSeed.java` | HEI indexes mod searches by ingredient owner. The displayed and given stack is still the IC2 bag. |
| `jei/CropManagerJeiPlugin.java` | Optional HEI/JEI plugin: separates IC2 Seed Bags by species and displays Crop Manager crop drops/requirements. |
| `jei/CropRecipeCategory.java` | HEI/JEI category displaying IC2: Agronomy Expansion custom crops, their soil/catalyst needs, and drops. |
| `jei/CropRecipeWrapper.java` | HEI/JEI recipe entry for a Crop Manager custom IC2 crop. |

---

## Resource Packs e Ferramentas de Build

- **Tema Claro IC2 (padrão no JAR):** texturas de GUI em `src/main/resources/assets/cropmanager/textures/gui/`.
- **Resource Pack Tema Escuro (`#1C1C1D`):** gerado por `scripts/build/BuildDarkGuiPack.java`.
- **Resource Pack Estilo IC2 Nativo (`#C6C6C6`):** gerado por `scripts/build/BuildIc2StylePack.java`.
- **Auditoria de Artefato:** `scripts/build/verify_artifact.py` valida bytecode Java 8, modelos JSON, PNGs RGBA 8-bit, `.mcmeta` e paridade `en_us`/`pt_br`.
