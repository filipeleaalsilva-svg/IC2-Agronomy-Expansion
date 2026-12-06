---
title: "Página 3 — Testes Existentes (488 testes)"
version: "0.5.0-alpha13"
updated: "04/12/2026 20:07"
tags: [testes, qa, junit, cleanroom]
---

# Página 3 — Lista de Testes Existentes

Voltar para [[00-Home]].

## Resumo da Cobertura de Testes

| Camada | Quantidade | Localização |
| :--- | :---: | :--- |
| **Suítes Unitárias (JUnit 4 + Mockito)** | 79 suítes (488 `@Test`) | `src/test/java/br/cropmanager/` |
| **Helpers / Fixtures de Teste** | 2 arquivos | `src/test/java/br/cropmanager/` |
| **Testes de Runtime / Integração Cleanroom** | 16 classes | `src/runtimeTest/java/br/cropmanager/` |
| **Checklists e Scripts de QA** | 0 arquivos | `.agents/tests/` |

### Comandos de Execução

```powershell
# Suíte completa JUnit + build e reobfuscação
$env:GRADLE_USER_HOME = "$PWD\.gradle-home"; .\gradlew.bat processResources --rerun test --rerun jar --rerun reobfJar --rerun --no-daemon --console=plain

# Auditoria estática do JAR
python scripts/build/verify_artifact.py

# Smoke tests em servidor Cleanroom
.\scripts\build\smoke_cleanroom.ps1 -RunWorldTests
```

---

## Suítes Unitárias JUnit (79 suítes · 488 testes)

| Suíte | Domínio | `@Test` | Arquivo |
| :--- | :--- | :---: | :--- |
| `AgriculturalReservoirTest` | Núcleo / Máquinas / Blocos | 23 | `src/test/java/br/cropmanager/AgriculturalReservoirTest.java` |
| `AgriculturalSiloTest` | Núcleo / Máquinas / Blocos | 13 | `src/test/java/br/cropmanager/AgriculturalSiloTest.java` |
| `AlarmLogicTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/AlarmLogicTest.java` |
| `AssetIntegrityTest` | Núcleo / Máquinas / Blocos | 15 | `src/test/java/br/cropmanager/AssetIntegrityTest.java` |
| `AutomationRulesTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/AutomationRulesTest.java` |
| `BasicCropManagerTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/BasicCropManagerTest.java` |
| `BiogasGeneratorTest` | Núcleo / Máquinas / Blocos | 8 | `src/test/java/br/cropmanager/BiogasGeneratorTest.java` |
| `BiogasHeatBurnerTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/BiogasHeatBurnerTest.java` |
| `BiogasSprayerTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/BiogasSprayerTest.java` |
| `CableFilterTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/CableFilterTest.java` |
| `CableNetworkTest` | Núcleo / Máquinas / Blocos | 8 | `src/test/java/br/cropmanager/CableNetworkTest.java` |
| `CableUpgradeTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/CableUpgradeTest.java` |
| `ChestSettingsTest` | Baú de Dados (`chest`) | 5 | `src/test/java/br/cropmanager/chest/ChestSettingsTest.java` |
| `ContainerTest` | Baú de Dados (`chest`) | 23 | `src/test/java/br/cropmanager/chest/ContainerTest.java` |
| `CropChestRecipeTest` | Baú de Dados (`chest`) | 8 | `src/test/java/br/cropmanager/chest/crafting/CropChestRecipeTest.java` |
| `PortableCropRecipeTest` | Baú de Dados (`chest`) | 1 | `src/test/java/br/cropmanager/chest/crafting/PortableCropRecipeTest.java` |
| `CropGuiLayoutTest` | Baú de Dados (`chest`) | 6 | `src/test/java/br/cropmanager/chest/CropGuiLayoutTest.java` |
| `PackCropProductsTest` | Baú de Dados (`chest`) | 3 | `src/test/java/br/cropmanager/chest/PackCropProductsTest.java` |
| `PortableInventoryTest` | Baú de Dados (`chest`) | 12 | `src/test/java/br/cropmanager/chest/PortableInventoryTest.java` |
| `PortableSeedPickupTest` | Baú de Dados (`chest`) | 8 | `src/test/java/br/cropmanager/chest/PortableSeedPickupTest.java` |
| `SeedInventoryTest` | Baú de Dados (`chest`) | 13 | `src/test/java/br/cropmanager/chest/SeedInventoryTest.java` |
| `SortTest` | Baú de Dados (`chest`) | 6 | `src/test/java/br/cropmanager/chest/SortTest.java` |
| `UpgradeLinkerTest` | Baú de Dados (`chest`) | 3 | `src/test/java/br/cropmanager/chest/UpgradeLinkerTest.java` |
| `CleanroomCompatibilityTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/CleanroomCompatibilityTest.java` |
| `CropSurveyTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/CropSurveyTest.java` |
| `CrossingToolTest` | Núcleo / Máquinas / Blocos | 1 | `src/test/java/br/cropmanager/CrossingToolTest.java` |
| `EnergyWarningTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/EnergyWarningTest.java` |
| `ExpansionTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/ExpansionTest.java` |
| `FarmLanternTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/FarmLanternTest.java` |
| `FertilizerAndCropTest` | Núcleo / Máquinas / Blocos | 9 | `src/test/java/br/cropmanager/FertilizerAndCropTest.java` |
| `FluidPipeTest` | Núcleo / Máquinas / Blocos | 13 | `src/test/java/br/cropmanager/FluidPipeTest.java` |
| `FuelTankTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/FuelTankTest.java` |
| `GeneTransposerTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/GeneTransposerTest.java` |
| `GreenhouseDecorBlocksTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/GreenhouseDecorBlocksTest.java` |
| `GreenhouseGlassPaneTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/GreenhouseGlassPaneTest.java` |
| `GreenhouseGlassStairsTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/GreenhouseGlassStairsTest.java` |
| `GreenhouseGlassTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/GreenhouseGlassTest.java` |
| `GreenhouseHeaterTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/GreenhouseHeaterTest.java` |
| `GrinChainTest` | Núcleo / Máquinas / Blocos | 10 | `src/test/java/br/cropmanager/GrinChainTest.java` |
| `GuideBookLayoutTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/GuideBookLayoutTest.java` |
| `HangingSprinklerTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/HangingSprinklerTest.java` |
| `HybridFiberCableTest` | Núcleo / Máquinas / Blocos | 9 | `src/test/java/br/cropmanager/HybridFiberCableTest.java` |
| `HydroponicChamberTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/HydroponicChamberTest.java` |
| `IndustrialFactoryBaseTest` | Núcleo / Máquinas / Blocos | 1 | `src/test/java/br/cropmanager/IndustrialFactoryBaseTest.java` |
| `IndustrialMixerRecipeTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/IndustrialMixerRecipeTest.java` |
| `IndustrialMixerStructureTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/IndustrialMixerStructureTest.java` |
| `IndustrialTankTest` | Núcleo / Máquinas / Blocos | 15 | `src/test/java/br/cropmanager/IndustrialTankTest.java` |
| `MachineManagerTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/MachineManagerTest.java` |
| `MachineWrenchTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/MachineWrenchTest.java` |
| `ManagerConfigTest` | Núcleo / Máquinas / Blocos | 20 | `src/test/java/br/cropmanager/ManagerConfigTest.java` |
| `ManagerSettingsTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/ManagerSettingsTest.java` |
| `ManualComposterTest` | Núcleo / Máquinas / Blocos | 9 | `src/test/java/br/cropmanager/ManualComposterTest.java` |
| `ManualLayoutTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/ManualLayoutTest.java` |
| `MonitorTankDiagnosticTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/MonitorTankDiagnosticTest.java` |
| `MultiblockProjectorTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/MultiblockProjectorTest.java` |
| `MutagenicPowderTest` | Núcleo / Máquinas / Blocos | 8 | `src/test/java/br/cropmanager/MutagenicPowderTest.java` |
| `OsmiumCropTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/OsmiumCropTest.java` |
| `PersistenceTest` | Núcleo / Máquinas / Blocos | 12 | `src/test/java/br/cropmanager/PersistenceTest.java` |
| `PollinatorHiveTest` | Núcleo / Máquinas / Blocos | 10 | `src/test/java/br/cropmanager/PollinatorHiveTest.java` |
| `PressurizedFluidPipeTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/PressurizedFluidPipeTest.java` |
| `ReviewFixesRegressionTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/ReviewFixesRegressionTest.java` |
| `ScanLogicTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/ScanLogicTest.java` |
| `SeedAnalyzerTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/SeedAnalyzerTest.java` |
| `SprinklerTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/SprinklerTest.java` |
| `StarmetalCropTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/StarmetalCropTest.java` |
| `SteelFramedGreenhouseGlassTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/SteelFramedGreenhouseGlassTest.java` |
| `SteelGirderTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/SteelGirderTest.java` |
| `StorageMultiblockModelTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/StorageMultiblockModelTest.java` |
| `SurfaceRedstoneWireTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/SurfaceRedstoneWireTest.java` |
| `TankLevelAlarmTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/TankLevelAlarmTest.java` |
| `TinkersMetalCropTest` | Núcleo / Máquinas / Blocos | 1 | `src/test/java/br/cropmanager/TinkersMetalCropTest.java` |
| `UiNumbersTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/UiNumbersTest.java` |
| `WeederHarvestTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/WeederHarvestTest.java` |
| `WeedExCrusherTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/WeedExCrusherTest.java` |
| `WeedExMaturationReactorTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/WeedExMaturationReactorTest.java` |
| `WeedExPressurizerTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/WeedExPressurizerTest.java` |
| `WeedExPrimaryReactorTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/WeedExPrimaryReactorTest.java` |
| `WeedExSynthesizerTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/WeedExSynthesizerTest.java` |
| `WeedPlantingTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/WeedPlantingTest.java` |

### Helpers e Fixtures (2)

- `SeedFixtures` (`src/test/java/br/cropmanager/chest/SeedFixtures.java`)
- `TestCapabilityHelper` (`src/test/java/br/cropmanager/TestCapabilityHelper.java`)

---

## Testes de Runtime / Integração Cleanroom (16)

| Classe | Arquivo | Resumo |
| :--- | :--- | :--- |
| `ClientChecks` | `src/runtimeTest/java/br/cropmanager/ClientChecks.java` | Opt-in real-client GUI/network fixtures; excluded from the release JAR. |
| `CrossingWorldChecks` | `src/runtimeTest/java/br/cropmanager/CrossingWorldChecks.java` | Invoke with stages 0..3 in consecutive boots of the same disposable save. |
| `FluidPipeWorldChecks` | `src/runtimeTest/java/br/cropmanager/FluidPipeWorldChecks.java` | Módulo de implementação do mod. |
| `GreenhouseHeatWorldChecks` | `src/runtimeTest/java/br/cropmanager/GreenhouseHeatWorldChecks.java` | Módulo de implementação do mod. |
| `HybridFiberCableWorldChecks` | `src/runtimeTest/java/br/cropmanager/HybridFiberCableWorldChecks.java` | Módulo de implementação do mod. |
| `HydroponicWorldChecks` | `src/runtimeTest/java/br/cropmanager/HydroponicWorldChecks.java` | Módulo de implementação do mod. |
| `CatalogClientChecks` | `src/runtimeTest/java/br/cropmanager/jei/CatalogClientChecks.java` | Módulo de implementação do mod. |
| `MachineManagerWorldChecks` | `src/runtimeTest/java/br/cropmanager/MachineManagerWorldChecks.java` | Módulo de implementação do mod. |
| `OverheadIrrigationWorldChecks` | `src/runtimeTest/java/br/cropmanager/OverheadIrrigationWorldChecks.java` | CleanroomMC 1.12.2 in-world integration checks for the overhead irrigation rail ({@link OverheadIrrigationPipeBlock}) and directional {@link HangingSprinklerBlock}. |
| `RuntimeChecks` | `src/runtimeTest/java/br/cropmanager/RuntimeChecks.java` | Optional separate test addon. Runs only in its explicitly named disposable world. |
| `ShowcaseCommand` | `src/runtimeTest/java/br/cropmanager/ShowcaseCommand.java` | OP command (/cmshowcase) available only when the runtimeTest addon is loaded. |
| `ShowcaseFarmBuilder` | `src/runtimeTest/java/br/cropmanager/ShowcaseFarmBuilder.java` | Builds a complete, self-sustaining Agronomy Complex showcasing every block, multiblock, pipe, wireless EU tier, machine, tool and custom IC2 crop in the mod. |
| `StarmetalWorldChecks` | `src/runtimeTest/java/br/cropmanager/StarmetalWorldChecks.java` | Módulo de implementação do mod. |
| `SurfaceRedstoneWireWorldChecks` | `src/runtimeTest/java/br/cropmanager/SurfaceRedstoneWireWorldChecks.java` | Módulo de implementação do mod. |
| `TankLevelAlarmWorldChecks` | `src/runtimeTest/java/br/cropmanager/TankLevelAlarmWorldChecks.java` | Módulo de implementação do mod. |
| `WeedExFactoryWorldChecks` | `src/runtimeTest/java/br/cropmanager/WeedExFactoryWorldChecks.java` | In-world validation harness for the 1x2 modular Weed-EX factory line (Base platform + Pressurized Pipes + Crusher -> Primary -> Maturation -> Synthesizer -> Pressurizer). |

---

## Checklists Manuais e Scripts de QA (0)

