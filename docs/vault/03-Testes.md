---
title: "Página 3 — Testes Existentes (393 testes)"
version: "0.5.0-alpha12"
updated: "01/12/2026 08:00"
tags: [testes, qa, junit, cleanroom]
---

# Página 3 — Lista de Testes Existentes

Voltar para [[00-Home]].

## Resumo da Cobertura de Testes

| Camada | Quantidade | Localização |
| :--- | :---: | :--- |
| **Suítes Unitárias (JUnit 4 + Mockito)** | 61 suítes (393 `@Test`) | `src/test/java/br/cropmanager/` |
| **Helpers / Fixtures de Teste** | 2 arquivos | `src/test/java/br/cropmanager/` |
| **Testes de Runtime / Integração Cleanroom** | 14 classes | `src/runtimeTest/java/br/cropmanager/` |
| **Checklists e Scripts de QA** | 2 scripts (`run_all_tests.ps1`, `smoke_cleanroom.ps1`) | `scripts/build/` |

### Arquitetura de Testes Automatizados (1.12.2 · Forge Java 8 + CleanroomMC Java 21+/25)

1. **Camada 1 — Unitários Headless (`src/test`):** JUnit 4.13.2 + Mockito 2.28.2 com `Bootstrap.register()` e `World` mockado (`isRemote = false`), cobrindo os Arquétipos A–D definidos em `TESTES.md`.
2. **Camada 2 — Guardas Globais (G1–G6):** `AssetIntegrityTest` (JSONs, PNG 8-bit RGBA, `.mcmeta`, paridade `en_us`/`pt_br`), `ManagerConfigTest` (clamping e `NaN`/`Infinity`) e `CleanroomCompatibilityTest` (bloqueia `sun.misc.Unsafe`, `com.sun.*`, `jdk.internal.*`, reflexão em `Field.modifiers` e vazamento de `net.minecraft.client.*`/`org.lwjgl.*` para classes comuns/servidor).
3. **Camada 3 — Integração In-World CleanroomMC (`src/runtimeTest`):** Addon separado reobfuscado (`reobfRuntimeTests`, nunca embutido no JAR de distribuição) com classes `@Mod` por domínio (`<Feature>WorldChecks.java`) rodando em `cropmanager-test-world` no servidor Cleanroom 0.6.11-alpha (Java 25).
4. **Camada 4 — QA de Cliente / HEI (`-PclientQa`, `gradle/catalog-qa.gradle`):** Verificação de catálogo HEI, contagem de crops com `enableCustomCrops=true/false` e screenshots de regressão.

### Comandos de Execução

```powershell
# Suíte completa JUnit + build e reobfuscação (Gate G5)
$env:GRADLE_USER_HOME = "$PWD\.gradle-home"; .\gradlew.bat processResources --rerun test --rerun jar --rerun reobfJar --rerun --no-daemon --console=plain

# Auditoria estática do JAR
python scripts/build/verify_artifact.py

# Smoke tests em servidor Cleanroom (Java 25)
.\scripts\build\smoke_cleanroom.ps1 -RunWorldTests

# Rotina completa (GUI + JUnit + Build + Cleanroom Smoke + RuntimeChecks)
.\scripts\build\run_all_tests.ps1
```

---

## Suítes Unitárias JUnit (61 suítes · 393 testes)

| Suíte | Domínio | `@Test` | Arquivo |
| :--- | :--- | :---: | :--- |
| `AgriculturalReservoirTest` | Núcleo / Máquinas / Blocos | 21 | `src/test/java/br/cropmanager/AgriculturalReservoirTest.java` |
| `AgriculturalSiloTest` | Núcleo / Máquinas / Blocos | 13 | `src/test/java/br/cropmanager/AgriculturalSiloTest.java` |
| `AlarmLogicTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/AlarmLogicTest.java` |
| `AssetIntegrityTest` | Núcleo / Máquinas / Blocos | 11 | `src/test/java/br/cropmanager/AssetIntegrityTest.java` |
| `AutomationRulesTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/AutomationRulesTest.java` |
| `BiogasGeneratorTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/BiogasGeneratorTest.java` |
| `BiogasHeatBurnerTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/BiogasHeatBurnerTest.java` |
| `BiogasSprayerTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/BiogasSprayerTest.java` |
| `CleanroomCompatibilityTest` | Compatibilidade Cleanroom / SideOnly | 3 | `src/test/java/br/cropmanager/CleanroomCompatibilityTest.java` |
| `ChestSettingsTest` | Baú de Dados (`chest`) | 5 | `src/test/java/br/cropmanager/chest/ChestSettingsTest.java` |
| `ContainerTest` | Baú de Dados (`chest`) | 21 | `src/test/java/br/cropmanager/chest/ContainerTest.java` |
| `CropChestRecipeTest` | Baú de Dados (`chest`) | 8 | `src/test/java/br/cropmanager/chest/crafting/CropChestRecipeTest.java` |
| `PortableCropRecipeTest` | Baú de Dados (`chest`) | 1 | `src/test/java/br/cropmanager/chest/crafting/PortableCropRecipeTest.java` |
| `CropGuiLayoutTest` | Baú de Dados (`chest`) | 6 | `src/test/java/br/cropmanager/chest/CropGuiLayoutTest.java` |
| `PackCropProductsTest` | Baú de Dados (`chest`) | 3 | `src/test/java/br/cropmanager/chest/PackCropProductsTest.java` |
| `PortableInventoryTest` | Baú de Dados (`chest`) | 12 | `src/test/java/br/cropmanager/chest/PortableInventoryTest.java` |
| `PortableSeedPickupTest` | Baú de Dados (`chest`) | 8 | `src/test/java/br/cropmanager/chest/PortableSeedPickupTest.java` |
| `SeedInventoryTest` | Baú de Dados (`chest`) | 13 | `src/test/java/br/cropmanager/chest/SeedInventoryTest.java` |
| `SortTest` | Baú de Dados (`chest`) | 6 | `src/test/java/br/cropmanager/chest/SortTest.java` |
| `UpgradeLinkerTest` | Baú de Dados (`chest`) | 3 | `src/test/java/br/cropmanager/chest/UpgradeLinkerTest.java` |
| `CropSurveyTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/CropSurveyTest.java` |
| `CrossingToolTest` | Núcleo / Máquinas / Blocos | 1 | `src/test/java/br/cropmanager/CrossingToolTest.java` |
| `EnergyWarningTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/EnergyWarningTest.java` |
| `ExpansionTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/ExpansionTest.java` |
| `FarmLanternTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/FarmLanternTest.java` |
| `FertilizerAndCropTest` | Núcleo / Máquinas / Blocos | 9 | `src/test/java/br/cropmanager/FertilizerAndCropTest.java` |
| `FluidPipeTest` | Núcleo / Máquinas / Blocos | 10 | `src/test/java/br/cropmanager/FluidPipeTest.java` |
| `FuelTankTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/FuelTankTest.java` |
| `GeneTransposerTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/GeneTransposerTest.java` |
| `GreenhouseDecorBlocksTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/GreenhouseDecorBlocksTest.java` |
| `GreenhouseGlassPaneTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/GreenhouseGlassPaneTest.java` |
| `GreenhouseGlassStairsTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/GreenhouseGlassStairsTest.java` |
| `GreenhouseGlassTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/GreenhouseGlassTest.java` |
| `GreenhouseHeaterTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/GreenhouseHeaterTest.java` |
| `GrinChainTest` | Núcleo / Máquinas / Blocos | 11 | `src/test/java/br/cropmanager/GrinChainTest.java` |
| `HangingSprinklerTest` | Irrigação Aérea (Arquétipo B) | 7 | `src/test/java/br/cropmanager/HangingSprinklerTest.java` |
| `HybridFiberCableTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/HybridFiberCableTest.java` |
| `HydroponicChamberTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/HydroponicChamberTest.java` |
| `IndustrialMixerStructureTest` | Multibloco 2x3x3 (Arquétipo B/C) | 4 | `src/test/java/br/cropmanager/IndustrialMixerStructureTest.java` |
| `IndustrialTankTest` | Núcleo / Máquinas / Blocos | 14 | `src/test/java/br/cropmanager/IndustrialTankTest.java` |
| `MachineManagerTest` | Núcleo / Máquinas / Blocos | 7 | `src/test/java/br/cropmanager/MachineManagerTest.java` |
| `ManagerConfigTest` | Núcleo / Máquinas / Blocos | 14 | `src/test/java/br/cropmanager/ManagerConfigTest.java` |
| `ManagerSettingsTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/ManagerSettingsTest.java` |
| `ManualComposterTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/ManualComposterTest.java` |
| `MonitorTankDiagnosticTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/MonitorTankDiagnosticTest.java` |
| `MutagenicPowderTest` | Núcleo / Máquinas / Blocos | 8 | `src/test/java/br/cropmanager/MutagenicPowderTest.java` |
| `OsmiumCropTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/OsmiumCropTest.java` |
| `PersistenceTest` | Núcleo / Máquinas / Blocos | 11 | `src/test/java/br/cropmanager/PersistenceTest.java` |
| `PollinatorHiveTest` | Núcleo / Máquinas / Blocos | 10 | `src/test/java/br/cropmanager/PollinatorHiveTest.java` |
| `ReviewFixesRegressionTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/ReviewFixesRegressionTest.java` |
| `ScanLogicTest` | Núcleo / Máquinas / Blocos | 5 | `src/test/java/br/cropmanager/ScanLogicTest.java` |
| `SeedAnalyzerTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/SeedAnalyzerTest.java` |
| `SprinklerTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/SprinklerTest.java` |
| `StarmetalCropTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/StarmetalCropTest.java` |
| `SteelFramedGreenhouseGlassTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/SteelFramedGreenhouseGlassTest.java` |
| `SteelGirderTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/SteelGirderTest.java` |
| `SurfaceRedstoneWireTest` | Núcleo / Máquinas / Blocos | 6 | `src/test/java/br/cropmanager/SurfaceRedstoneWireTest.java` |
| `TankLevelAlarmTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/TankLevelAlarmTest.java` |
| `UiNumbersTest` | Núcleo / Máquinas / Blocos | 2 | `src/test/java/br/cropmanager/UiNumbersTest.java` |
| `WeederHarvestTest` | Núcleo / Máquinas / Blocos | 3 | `src/test/java/br/cropmanager/WeederHarvestTest.java` |
| `WeedPlantingTest` | Núcleo / Máquinas / Blocos | 4 | `src/test/java/br/cropmanager/WeedPlantingTest.java` |

### Helpers e Fixtures (2)

- `SeedFixtures` (`src/test/java/br/cropmanager/chest/SeedFixtures.java`)
- `TestCapabilityHelper` (`src/test/java/br/cropmanager/TestCapabilityHelper.java`)

---

## Testes de Runtime / Integração Cleanroom (14)

| Classe | Arquivo | Resumo |
| :--- | :--- | :--- |
| `ClientChecks` | `src/runtimeTest/java/br/cropmanager/ClientChecks.java` | Opt-in real-client GUI/network fixtures; excluded from the release JAR. |
| `CrossingWorldChecks` | `src/runtimeTest/java/br/cropmanager/CrossingWorldChecks.java` | Invoke with stages 0..3 in consecutive boots of the same disposable save. |
| `FluidPipeWorldChecks` | `src/runtimeTest/java/br/cropmanager/FluidPipeWorldChecks.java` | Conexões reais de tubulação, face lock com reload NBT e entrega de água via capability. |
| `GreenhouseHeatWorldChecks` | `src/runtimeTest/java/br/cropmanager/GreenhouseHeatWorldChecks.java` | Aquecimento de estufa e propagação térmica in-world. |
| `HybridFiberCableWorldChecks` | `src/runtimeTest/java/br/cropmanager/HybridFiberCableWorldChecks.java` | Conexões e roteamento do cabo de fibra híbrido in-world. |
| `CatalogClientChecks` | `src/runtimeTest/java/br/cropmanager/jei/CatalogClientChecks.java` | Validação de catálogo HEI e contagem de crops customizados. |
| `MachineManagerWorldChecks` | `src/runtimeTest/java/br/cropmanager/MachineManagerWorldChecks.java` | Automação e controle do Machine Manager in-world. |
| `OverheadIrrigationWorldChecks` | `src/runtimeTest/java/br/cropmanager/OverheadIrrigationWorldChecks.java` | Fluxo de água de `OverheadIrrigationPipe` → `HangingSprinkler`, `getActualState`, hidratação direcional 9x9 de farmland + `TileEntityCrop` IC2 e reload NBT (`-Dcropmanager.testOverheadOnly=true`). |
| `RuntimeChecks` | `src/runtimeTest/java/br/cropmanager/RuntimeChecks.java` | Optional separate test addon. Runs only in its explicitly named disposable world. |
| `ShowcaseCommand` | `src/runtimeTest/java/br/cropmanager/ShowcaseCommand.java` | OP command (/cmshowcase) available only when the runtimeTest addon is loaded. |
| `ShowcaseFarmBuilder` | `src/runtimeTest/java/br/cropmanager/ShowcaseFarmBuilder.java` | Builds a complete, self-sustaining Agronomy Complex showcasing every block, multiblock, pipe, wireless EU tier, machine, tool and custom IC2 crop in the mod. |
| `StarmetalWorldChecks` | `src/runtimeTest/java/br/cropmanager/StarmetalWorldChecks.java` | Validação in-world do cultivo Starmetal. |
| `SurfaceRedstoneWireWorldChecks` | `src/runtimeTest/java/br/cropmanager/SurfaceRedstoneWireWorldChecks.java` | Validação in-world do fio de redstone de superfície. |
| `TankLevelAlarmWorldChecks` | `src/runtimeTest/java/br/cropmanager/TankLevelAlarmWorldChecks.java` | Validação in-world do alarme de nível de tanque. |

---

## Checklists Manuais e Scripts de QA (2)

- `scripts/build/smoke_cleanroom.ps1` — Smoke test e execução de `runtimeTest` no servidor Cleanroom 0.6.11-alpha (Java 25).
- `scripts/build/run_all_tests.ps1` — Pipeline completo (GUI + JUnit + Build + Cleanroom Smoke + RuntimeChecks + sincronização com instância PrismLauncher, lendo `archivesName` e `version` dinamicamente do `build.gradle`).

