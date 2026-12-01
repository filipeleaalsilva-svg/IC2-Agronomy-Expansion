- [ ] # Implementation and Testing Protocol — Crop Manager (Minecraft 1.12.2 · Forge & CleanroomMC)

  This document defines the mandatory validation gate for any implementation, extension, or refactoring of items, blocks, `TileEntity`, EU machines, or custom IC2 crops in this mod.

  ## **1. Core Rule (\*Hard Stop Gate\*)**

  Implement **one item or feature at a time**. **NEVER** start Item N+1 until Item N passes **100%** of:

  1. Your dedicated JUnit suite (`src/test/java/br/cropmanager/<Feature>Test.java`) covering all required lines of your **Archetype (A–D)**.
  2. The **Global Gates (G1–G5)** (assets, PNGs/animations, `en_us`/`pt_br`parity, `NaN`configuration/security limits, and a clean Gradle build).
  3. **No cheating:** It is prohibited to use `@Ignore`, skip tests, delete assertions, or relax limits to force the build to pass.

  ## **2. Global Gates (Required for EVERY Item, Block, Machine, or Crop)**

  Gate Scope Mandatory Verification
  **G1 Assets and Models** Register the new block/item/crop in `AssetIntegrityTest.java`. Validate `blockstates/*.json`, `models/block/*.json`, `models/item/*.json`, disk existence of all `cropmanager:` references and 3D elements within `[0..16]`.
  **G2 PNG and `.mcmeta`**Follow `docs/TEXTURE_GUIDELINES.md`: every new PNG must be **8-bit RGBA** (`bitDepth=8, colorType=6`) with exact resolution (`16×16` blocks/items/crops; `16×(16*N)` animated strips; `512×512` machine GUIs). Every animated texture (`h > w`) requires `.png.mcmeta` with `“interpolate”: false` and `“frametime” > 0`. If any GUI changes, regenerate the Dark GUI package via `python scripts/asset_gen/generate_gui_textures.py`.
  **G3 Translation Parity** Exact 1:1 parity between `en_us.lang` and `pt_br.lang` (no duplicate keys, empty values, or `\ufffd`). Include `.name`, `_help` tooltips, and all GUI/`condition`/status keys used by the new code.
  **G4 Config and Security `NaN `**If you add keys to `ManagerConfig.java`, create tests in `ManagerConfigTest.java` covering defaults, custom values, *clamping* outside of `[min, max]`, and handling `NaN`/`Infinity` in any `finiteFloat` (always restoring defaults in the `finally` block).
  **G5 Clean Gradle Build** Run with local cache `.gradle-home` (Java 17+ host, Java 8 target bytecode):
  `$env:GRADLE_USER_HOME = “$PWD\.gradle-home”; .\gradlew.bat processResources --rerun test --rerun jar --rerun reobfJar --rerun --no-daemon --console=plain`
  Should exit with code `0`, passing `verifyIc2`, `compileJava`, all JUnit suites (`0` failures, `0` errors, `0` skipped), and `reobfJar`.
  **G6 CleanroomMC & Side Isolation** Covered automatically in JUnit by `CleanroomCompatibilityTest.java`: blocks `sun.misc.Unsafe`, `com.sun.*`, `jdk.internal.*`, `Field.modifiers` reflection (Java 21+/25 incompatible), and `net.minecraft.client.*`/`org.lwjgl.*` leaks into common/server classes (`*Tile`, `*Container`, `*Packet`, `*Structure`, `*Config`, `*Data`, `*Recipe`, `*Crop`) or unguarded `Block`/`Item` files without `@SideOnly(Side.CLIENT)`.

  ## **3. \*Headless\* JUnit Test Suite by Archetype**

  Use `net.minecraft.init.Bootstrap.register()`, `TileEntity.register(“cropmanager:<id>”, ...)`, and `Mockito.mock(World.class)` (server-side `isRemote == false`) so that all tests run *headless* without launching Minecraft.

  ### **Archetype A — Consumable Item / Tool**

  **(e.g., Organic Compound, Catalytic Fertilizer, Mutagenic Powder, Probe, Upgrades)**

  - **A1. Happy Path:** valid target accepted (`canApply`/action returns `true`) and exact state change applied.
  - **A2. Safeguards and Limits (\*Caps\*):** rejects `ItemStack.EMPTY`, `null`target, incorrect block/tile, and already saturated targets; safely limits values (e.g., IC2 nutrients/water `0..100`, farming attributes `0..31`, loads `>= 0`).
  - **A3. Consumption and Side Storage:** In Survival mode, consumes 1 unit/durability **only** upon success; in Creative mode, does not consume; with `world.isRemote == true` does not alter server state; respects `canPlayerEdit`.
  - **A4. Deterministic RNG** *(if probabilistic)*: inject/seed `Random` to test both success and failure, ensuring the target is never corrupted upon failure.
  - **A5. Machine/Pipeline Hooks** *(if applicable)*: validate recognition in `ManagerTile.isFertilizer`, `ComposterTile.organic`, or `isItemValid` of the target machine.

  ### **Archetype B — Passive or Interactive World Block / Tile (Non-EU)**

  **(e.g., Manual Compost Bin, Watering Cans Mk1–3, Pollinator Hive, Greenhouse Glass)**

  - **B1. Main World Rule:** validates the core mechanics (e.g., light/sky checks, scan radius, speed multiplier, weed suppression, growth/crossing bonuses).
  - **B2. `update()` and Side Guard** *(if `ITickable`)*: advances cooldown/progress at the configured rate, triggers the effect at the interval, stops and resets when resources/water/conditions are lacking, and does nothing when `world.isRemote == true`.
  - **B3. Area Limits and Idempotence:** ignores unloaded *chunks* (`!world.isBlockLoaded(pos, false)`), `y < 0 || y >= world.getHeight()`, incompatible tiles, and targets already at maximum.
  - **B4. NBT and \*Clamping\* for Corruption** *(if `TileEntity`)*: `writeToNBT` → `readFromNBT` preserves all state; invalid values in the NBT (tier out of range, `duration <= 0`, `progress > duration`, negative values) are safely corrected.
  - **B5. Lifecycle and Capabilities** *(if `TileEntity`)*: `shouldRefresh` returns `false` for state updates of the same block (`ACTIVE`/`FILL`) and `true` when the block changes; `dropContents()` drops and clears items without duplication; `IItemHandler`/`IFluidHandler` filter out invalid items/fluids and tolerate `EnumFacing == null`.

  ### **Archetype C — EU-Powered Support Machine (`FarmTile` + `IUpgradableBlock`)**

  **(e.g., Seed Analyzer, Electric Compost Bin, Grin Grinder/Extractor, Hydroponic Chamber)**

  - **C1. Complete Processing Cycle:** with valid inputs + EU (+ fluid/heat/structure if required), consumes exactly `euPerTick` over `workTicks`, generates the expected output, and updates `condition` and telemetry.
  - ***\*C2. Lockups, Abortions, and Structural Requirements:\****
    - Insufficient EU → `no_energy`, `progress` does not advance, inputs remain intact.
    - Full/incompatible output → `no_space`, `0` EU spent, no item loss.
    - Removal of an input mid-cycle → `progress` resets cleanly.
    - **Structural Requirements** *(if applicable, e.g., Hydroponic Chamber)*: a valid structure allows work to proceed; absence or invalidity of a required neighbor blocks progress with an explicit `condition` and `0` EU spent; optional bonuses scale speed without corrupting state; restoring the structure resumes normally.
  - **C3. IC2 Energy, Upgrades, and `NaN` Recovery:** `isSupportMachine() == true`, `energySink() != null`, `applyIc2Upgrades` scales `workTicks`/`euPerTick`/`capacity`/`sinkTier`, upgrade slots reject non-IC2 items, battery slot requires `IElectricItem`, and `NaN`/`Infinity` EU in NBT is reset to `0`.
  - **C4. Automation on All 6 Faces + `null`:** test `itemsForFace` / capabilities on all `EnumFacing.values()` + `null`: only valid inputs in input slots, no extraction from input/upgrade/battery slots; output slot extraction only; tanks apply fluid filter and `canFill`/`canDrain`.
  - **C5. NBT Round-Trip and GUI Synchronization:** `writeToNBT` → `readFromNBT` and `guiState()` → `acceptGuiState()` fully preserve state with `duration >= 1` and `tier >= 1`.

  ### **Archetype D — IC2 Custom Crops (`BaseCropCard` / `CropCard`)**

  **(e.g., Grinbloom, Bioreed, Radbloom, Glowbloom)**

  - **D1. Registry and Metadata:** present in `CropRegistry.ALL`, `owner == “cropmanager”`, `maxSize >= 2`, `1 <= sizeAfterHarvest < maxSize`, `getTexturesLocation().size() == maxSize`, `unlocalizedName == “cropmanager.crop.” + id`, and `CropRegistry.registerAll()` respects `enableCustomCrops = false`.
  - **D2. Growth Gates (`canGrow`):** blocks at `size >= maxSize`, blocks when light is below the minimum (`< 9`), allows passage at the limit, and enforces catalyst (`size >= 2`) and underground (`isBlockBelow`) rules.
  - **D3. Harvesting and Drops:** `canBeHarvested` returns `false` for `size < maxSize` and `true` at `maxSize`; `previewGain()` and `getGain()` return non-empty defensive copies; catalyzed crops decrease load by `1` (floor `0`).
  - **D4. Passive Effects** *(if applicable)*: `getEmittedLight` follows the stage curve; tick/collision auras (e.g., radiation) respect Hazmat/Creative protection and configuration-based deactivation (`radius == 0`).

  ## **4. In-World Validation and Cross-Compatibility (Forge Java 8 & CleanroomMC Java 21+)**

  For changes to `TileEntity`, multi-blocks, network packets, or rendering:

  1. **In-World Harness (`src/runtimeTest`):** create a focused `@Mod` class `src/runtimeTest/java/br/cropmanager/<Feature>WorldChecks.java` (following `FluidPipeWorldChecks` / `OverheadIrrigationWorldChecks`) supporting both an isolated `-Dcropmanager.test<Feature>Only=true` flag and the full `-Dcropmanager.testWorld=true` sweep. Validate world placement, `getActualState`, `Capabilities`, tick simulation (`((ITickable) te).update()`), IC2 interactions (`TileEntityCrop`/ENet), and NBT persistence across reload.
  2. **Dedicated Server (`runServer` / Cleanroom Smoke):** confirm startup until `Done!` without `NoClassDefFoundError` (`@SideOnly(Side.CLIENT)` leak) using `.\scripts\build\smoke_cleanroom.ps1 -RunWorldTests` or `.\scripts\build\run_all_tests.ps1` (which resolves `archivesName` and `version` dynamically from `build.gradle`).
  3. **Cross-Validation:** Test the compiled `.jar` (Java 8 bytecode) on both the **Forge 1.12.2 (JDK 8)** profile and the **CleanroomMC (JDK 21+/25 · LWJGL3)** profile, verifying `CleanroomCompatibilityTest` (Gate G6) and the absence of rendering or runtime failures.

  ## **5. Closure Checklist (\*Sign-Off\* Required)**

  Before releasing the next item in the plan, explicitly verify and report:

  - Item `<name>` falling under Archetype `<A/B/C/D>` — all required test cases added to `<Feature>Test.java`.
  - Global Gates G1–G4 updated (`AssetIntegrityTest`, compliance with `TEXTURE_GUIDELINES.md`, parity between `en_us`and `pt_br`, `ManagerConfigTest`).
  - Global Gate G5 executed and approved (`BUILD SUCCESSFUL`, exact JUnit count: `X suites, Y tests, 0 failures, 0 errors, 0 skipped`).
  - Only after all the checkboxes above are green: release Item N+1.

  1. 
## Crossing Tool and crop catalog regression fixtures

- Run `gradlew.bat -I gradle/catalog-qa.gradle runClient` to check the actual HEI index and recipe focus and capture the composter and item screenshots under `build/catalog-client/screenshots`.
- Repeat with `crops.enableCustomCrops=false` in the isolated client's Crop Manager config. The expected species counts in the client log are 16 and 0 respectively.
- Build the isolated server fixture with `gradlew.bat -I gradle/catalog-qa.gradle reobfRuntimeTests`. Start the disposable `cropmanager-test-world` with IC2, the reobfuscated mod and test addon. Run four separate boots with `-Dcropmanager.crossingStage=0` through `3`. Each stage shuts down the server to save its state and logs `CROSSING_STAGE_PASSED` on success.
