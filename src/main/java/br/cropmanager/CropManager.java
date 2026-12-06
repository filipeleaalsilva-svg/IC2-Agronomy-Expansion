package br.cropmanager;

import br.cropmanager.decoration.GreenhouseWallBlock;
import br.cropmanager.decoration.GreenhouseGlassStairsBlock;
import br.cropmanager.decoration.GreenhouseGlassPaneBlock;
import br.cropmanager.decoration.GreenhouseGlassBlock;
import br.cropmanager.decoration.GreenhouseCatwalkBlock;
import br.cropmanager.decoration.FarmLanternBlock;
import br.cropmanager.decoration.DecorativeBlock;
import br.cropmanager.decoration.ConnectedGreenhouseGlassBlock;
import br.cropmanager.decoration.AgronomyFenceGateBlock;
import br.cropmanager.decoration.AgronomyFenceBlock;
import br.cropmanager.projector.MultiblockProjectorItem;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.ShapedOreRecipe;
import ic2.api.item.IC2Items;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import org.apache.logging.log4j.Logger;

/**
 * Ponto de entrada principal do mod IC2: Agronomy Expansion para Minecraft 1.12.2 e IC2 Experimental.
 *
 * <p>Centraliza a instância dos blocos, itens e fluidos do addon, além de gerenciar o registro no
 * Forge, remapeamento de IDs legados ({@code MissingMappings}) e receitas de fabricação.
 */
@Mod(modid = CropManager.ID, name = CropManager.NAME, version = CropManager.VERSION,
        acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "[" + CropManager.VERSION + "]",
        dependencies = "required-after:ic2@[2.8.222-ex112]")
@Mod.EventBusSubscriber(modid = CropManager.ID)
public final class CropManager {
    public static final String ID = "cropmanager";
    public static final String NAME = "IC2: Agronomy Expansion";
    public static final String VERSION = "0.5.0-alpha13";
    public static final net.minecraft.creativetab.CreativeTabs TAB = new net.minecraft.creativetab.CreativeTabs(ID) {
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void displayAllRelevantItems(net.minecraft.util.NonNullList<ItemStack> items) {
            super.displayAllRelevantItems(items);
            items.sort(java.util.Comparator.comparing(CropCatalog::group));
            items.addAll(CropCatalog.seedBags());
        }
        @Override public ItemStack createIcon() { return new ItemStack(ADVANCED); }
    };
    @Mod.Instance(ID)
    public static CropManager instance;
    public static Logger log;
    public static final ManagerBlock BASIC = new ManagerBlock("crop_manager", 0);
    public static final ManagerBlock ADVANCED = new ManagerBlock("advanced_crop_manager", 1);
    public static final ManagerBlock MONITOR = new ManagerBlock("agricultural_monitor", 3);
    public static final ManagerBlock COMPOSTER = new ManagerBlock("electric_composter", 4);
    public static final ManagerBlock WEED_EX_FABRICATOR = new ManagerBlock("industrial_mixer", 9);
    public static final WeedExFactoryTopBlock WEED_EX_FACTORY_TOP = new WeedExFactoryTopBlock();
    public static final WeedExFactoryBlock WEED_EX_CRUSHER = new WeedExFactoryBlock(
            "weed_ex_crusher", WeedExFactoryTopBlock.Kind.CRUSHER, WeedExCrusherTile::new);
    public static final WeedExFactoryBlock WEED_EX_PRIMARY_REACTOR = new WeedExFactoryBlock(
            "weed_ex_primary_reactor", WeedExFactoryTopBlock.Kind.PRIMARY, WeedExPrimaryReactorTile::new);
    public static final WeedExFactoryBlock WEED_EX_MATURATION_REACTOR = new WeedExFactoryBlock(
            "weed_ex_maturation_reactor", WeedExFactoryTopBlock.Kind.MATURATION, WeedExMaturationReactorTile::new);
    public static final WeedExFactoryBlock WEED_EX_SYNTHESIZER = new WeedExFactoryBlock(
            "weed_ex_synthesizer", WeedExFactoryTopBlock.Kind.SYNTHESIZER, WeedExSynthesizerTile::new);
    public static final WeedExFactoryBlock WEED_EX_PRESSURIZER = new WeedExFactoryBlock(
            "weed_ex_pressurizer", WeedExFactoryTopBlock.Kind.PRESSURIZER, WeedExPressurizerTile::new);
    public static final StorageCasingBlock INDUSTRIAL_MIXER_CASING = new StorageCasingBlock("industrial_mixer_casing");
    public static final ManagerBlock WEEDER = new ManagerBlock("biogas_weeder", 8);
    public static final ManagerBlock GRIN_GRINDER = new ManagerBlock("grin_grinder", 10);
    public static final ManagerBlock GRIN_EXTRACTOR = new ManagerBlock("grin_extractor", 11);
    public static final AgriculturalMachineBlock BIOGAS_SPRAYER = new AgriculturalMachineBlock("biogas_sprayer", BiogasSprayerTile::new);
    public static final AgriculturalMachineBlock BIOGAS_GENERATOR =
            new AgriculturalMachineBlock("biogas_generator", BiogasGeneratorTile::new);
    public static final StorageCasingBlock BIOGAS_GENERATOR_CASING = new StorageCasingBlock("biogas_generator_casing");
    public static final AgriculturalMachineBlock BIOGAS_HEAT_BURNER = new AgriculturalMachineBlock("biogas_heat_burner", BiogasHeatBurnerTile::new);
    public static final AgriculturalMachineBlock GREENHOUSE_HEATER = new AgriculturalMachineBlock("greenhouse_heater", GreenhouseHeaterTile::new);
    public static final AgriculturalMachineBlock MACHINE_MANAGER = new AgriculturalMachineBlock("machine_manager", MachineManagerTile::new);
    public static final ManagerBlock THERMAL_PIPE = new ManagerBlock("thermal_pipe", 12);
    public static final SurfaceRedstoneWireBlock SURFACE_REDSTONE_WIRE = new SurfaceRedstoneWireBlock();
    public static final HybridFiberCableBlock HYBRID_FIBER_CABLE = new HybridFiberCableBlock();
    public static final FluidPipeBlock FLUID_PIPE = FluidPipeBlock.pipe();
    public static final FluidPipeBlock FLUID_PIPE_VALVE = FluidPipeBlock.restrictor();
    public static final FluidPipeBlock FLUID_PIPE_ROUTER = FluidPipeBlock.router();
    public static final FluidPipeBlock ADVANCED_FLUID_PIPE = FluidPipeBlock.advanced();
    public static final FluidPipeBlock FLUID_PIPE_OVERFLOW = FluidPipeBlock.overflow();
    public static final FluidPipeBlock FLUID_PIPE_CHECK = FluidPipeBlock.check();
    public static final FluidPipeBlock PRESSURIZED_FLUID_PIPE = FluidPipeBlock.pressurized();
    static final FluidPipeBlock[] FLUID_PIPES = {
            FLUID_PIPE, FLUID_PIPE_VALVE, FLUID_PIPE_ROUTER, ADVANCED_FLUID_PIPE, FLUID_PIPE_OVERFLOW, FLUID_PIPE_CHECK,
            PRESSURIZED_FLUID_PIPE
    };
    public static final ManagerBlock SEED_ANALYZER = new ManagerBlock("seed_analyzer", 13);
    public static final ManagerBlock HYDROPONIC_CHAMBER = new ManagerBlock("hydroponic_chamber", 14);
    public static final HydroponicChamberPartBlock HYDROPONIC_CHAMBER_PART = new HydroponicChamberPartBlock();
    public static final ManagerBlock GENE_TRANSPOSER = new ManagerBlock("gene_transposer", 15);
    public static final AgriculturalReservoirBlock AGRICULTURAL_RESERVOIR = new AgriculturalReservoirBlock();
    public static final ReservoirCasingBlock RESERVOIR_CASING = new ReservoirCasingBlock();
    public static final IndustrialTankBlock FLUID_TANK = new IndustrialTankBlock();
    public static final StorageCasingBlock FLUID_TANK_CASING = new StorageCasingBlock("fluid_tank_casing");
    public static final FuelTankBlock FUEL_TANK = new FuelTankBlock();
    public static final StorageCasingBlock FUEL_TANK_CASING = new StorageCasingBlock("fuel_tank_casing");
    public static final AgriculturalSiloBlock AGRICULTURAL_SILO = new AgriculturalSiloBlock();
    public static final StorageCasingBlock SILO_CASING = new StorageCasingBlock("silo_casing");
    public static final PollinatorHiveBlock POLLINATOR_HIVE = new PollinatorHiveBlock();
    public static final GreenhouseGlassBlock GREENHOUSE_GLASS = new GreenhouseGlassBlock();
    public static final GreenhouseGlassBlock TIMBER_GREENHOUSE_GLASS =
            new GreenhouseGlassBlock(GreenhouseGlassBlock.Variant.TIMBER);
    public static final GreenhouseGlassBlock LUMINOUS_GREENHOUSE_GLASS =
            new GreenhouseGlassBlock(GreenhouseGlassBlock.Variant.LUMINOUS);
    public static final GreenhouseGlassBlock REINFORCED_GREENHOUSE_GLASS =
            new GreenhouseGlassBlock(GreenhouseGlassBlock.Variant.REINFORCED);
    public static final GreenhouseGlassBlock[] GREENHOUSE_GLASSES = {
            GREENHOUSE_GLASS, TIMBER_GREENHOUSE_GLASS, LUMINOUS_GREENHOUSE_GLASS, REINFORCED_GREENHOUSE_GLASS
    };
    public static final GreenhouseGlassPaneBlock GREENHOUSE_GLASS_PANE =
            new GreenhouseGlassPaneBlock(GreenhouseGlassBlock.Variant.STANDARD);
    public static final GreenhouseGlassPaneBlock TIMBER_GREENHOUSE_GLASS_PANE =
            new GreenhouseGlassPaneBlock(GreenhouseGlassBlock.Variant.TIMBER);
    public static final GreenhouseGlassPaneBlock LUMINOUS_GREENHOUSE_GLASS_PANE =
            new GreenhouseGlassPaneBlock(GreenhouseGlassBlock.Variant.LUMINOUS);
    public static final GreenhouseGlassPaneBlock REINFORCED_GREENHOUSE_GLASS_PANE =
            new GreenhouseGlassPaneBlock(GreenhouseGlassBlock.Variant.REINFORCED);
    public static final GreenhouseGlassPaneBlock[] GREENHOUSE_GLASS_PANES = {
            GREENHOUSE_GLASS_PANE, TIMBER_GREENHOUSE_GLASS_PANE,
            LUMINOUS_GREENHOUSE_GLASS_PANE, REINFORCED_GREENHOUSE_GLASS_PANE
    };
    public static final GreenhouseGlassStairsBlock GREENHOUSE_GLASS_STAIRS =
            new GreenhouseGlassStairsBlock(GREENHOUSE_GLASS);
    public static final GreenhouseGlassStairsBlock TIMBER_GREENHOUSE_GLASS_STAIRS =
            new GreenhouseGlassStairsBlock(TIMBER_GREENHOUSE_GLASS);
    public static final GreenhouseGlassStairsBlock LUMINOUS_GREENHOUSE_GLASS_STAIRS =
            new GreenhouseGlassStairsBlock(LUMINOUS_GREENHOUSE_GLASS);
    public static final GreenhouseGlassStairsBlock REINFORCED_GREENHOUSE_GLASS_STAIRS =
            new GreenhouseGlassStairsBlock(REINFORCED_GREENHOUSE_GLASS);
    public static final GreenhouseGlassStairsBlock[] GREENHOUSE_GLASS_STAIRS_ALL = {
            GREENHOUSE_GLASS_STAIRS, TIMBER_GREENHOUSE_GLASS_STAIRS,
            LUMINOUS_GREENHOUSE_GLASS_STAIRS, REINFORCED_GREENHOUSE_GLASS_STAIRS
    };
    public static final DecorativeBlock GREENHOUSE_FRAME = new DecorativeBlock(DecorativeBlock.Kind.GREENHOUSE_FRAME);
    public static final DecorativeBlock TIMBER_GREENHOUSE_FRAME =
            new DecorativeBlock(DecorativeBlock.Kind.TIMBER_GREENHOUSE_FRAME);
    public static final DecorativeBlock REINFORCED_GREENHOUSE_FRAME =
            new DecorativeBlock(DecorativeBlock.Kind.REINFORCED_GREENHOUSE_FRAME);
    public static final DecorativeBlock[] GREENHOUSE_FRAMES = {
            GREENHOUSE_FRAME, TIMBER_GREENHOUSE_FRAME, REINFORCED_GREENHOUSE_FRAME
    };
    public static final DecorativeBlock GARDEN_TRELLIS = new DecorativeBlock(DecorativeBlock.Kind.GARDEN_TRELLIS);
    public static final DecorativeBlock RAISED_PLANTER_BED =
            new DecorativeBlock(DecorativeBlock.Kind.RAISED_PLANTER_BED);
    public static final ConnectedGreenhouseGlassBlock STEEL_FRAMED_GREENHOUSE_GLASS =
            new ConnectedGreenhouseGlassBlock();
    public static final GreenhouseGlassPaneBlock STEEL_FRAMED_GREENHOUSE_GLASS_PANE =
            new GreenhouseGlassPaneBlock(GreenhouseGlassBlock.Variant.STEEL_FRAMED);
    public static final GreenhouseGlassStairsBlock STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS =
            new GreenhouseGlassStairsBlock(STEEL_FRAMED_GREENHOUSE_GLASS);
    public static final DecorativeBlock INDUSTRIAL_FACTORY_BASE =
            new DecorativeBlock(DecorativeBlock.Kind.INDUSTRIAL_FACTORY_BASE);
    public static final DecorativeBlock STEEL_GIRDER = new DecorativeBlock(DecorativeBlock.Kind.STEEL_GIRDER);
    public static final DecorativeBlock TIMBER_STEEL_GIRDER =
            new DecorativeBlock(DecorativeBlock.Kind.TIMBER_STEEL_GIRDER);
    public static final GreenhouseWallBlock GREENHOUSE_WALL = new GreenhouseWallBlock("greenhouse_wall");
    public static final GreenhouseWallBlock TIMBER_GREENHOUSE_WALL = new GreenhouseWallBlock(
            "timber_greenhouse_wall",
            net.minecraft.block.material.Material.WOOD,
            net.minecraft.block.SoundType.WOOD,
            2.0F,
            10.0F,
            "axe");
    public static final GreenhouseWallBlock REINFORCED_GREENHOUSE_WALL = new GreenhouseWallBlock(
            "reinforced_greenhouse_wall",
            net.minecraft.block.material.Material.IRON,
            net.minecraft.block.SoundType.METAL,
            3.5F,
            60.0F,
            "pickaxe");
    public static final AgronomyFenceBlock INDUSTRIAL_STEEL_FENCE = new AgronomyFenceBlock(
            "industrial_steel_fence",
            net.minecraft.block.material.Material.IRON,
            net.minecraft.block.material.MapColor.IRON,
            net.minecraft.block.SoundType.METAL,
            2.5F,
            12.0F);
    public static final AgronomyFenceBlock TREATED_GARDEN_FENCE = new AgronomyFenceBlock(
            "treated_garden_fence",
            net.minecraft.block.material.Material.WOOD,
            net.minecraft.block.material.MapColor.WOOD,
            net.minecraft.block.SoundType.WOOD,
            2.0F,
            5.0F);
    public static final AgronomyFenceGateBlock TREATED_GARDEN_GATE = new AgronomyFenceGateBlock(
            "treated_garden_gate", net.minecraft.block.SoundType.WOOD, 2.0F, 5.0F);
    public static final GreenhouseCatwalkBlock GREENHOUSE_CATWALK =
            new GreenhouseCatwalkBlock("greenhouse_catwalk");
    public static final FarmLanternBlock FARM_LANTERN = new FarmLanternBlock(
            "farm_lantern", net.minecraft.block.material.Material.IRON, net.minecraft.block.SoundType.GLASS);
    public static final FarmLanternBlock WOODEN_SCONCE = new FarmLanternBlock(
            "wooden_sconce", net.minecraft.block.material.Material.WOOD, net.minecraft.block.SoundType.WOOD);
    public static final FarmLanternBlock INDUSTRIAL_LANTERN = new FarmLanternBlock(
            "industrial_lantern", net.minecraft.block.material.Material.IRON, net.minecraft.block.SoundType.METAL);
    public static final FarmLanternBlock GLASS_LAMP = new FarmLanternBlock(
            "glass_lamp", net.minecraft.block.material.Material.GLASS, net.minecraft.block.SoundType.GLASS);
    static final FarmLanternBlock[] LANTERNS = {FARM_LANTERN, WOODEN_SCONCE, INDUSTRIAL_LANTERN, GLASS_LAMP};
    public static final ManualComposterBlock MANUAL_COMPOSTER = new ManualComposterBlock();
    public static final RadioactiveSoilBlock RADIOACTIVE_SOIL = new RadioactiveSoilBlock();
    public static final SprinklerBlock SPRINKLER_MK1 = new SprinklerBlock("sprinkler_mk1", 1);
    public static final SprinklerBlock SPRINKLER_MK2 = new SprinklerBlock("sprinkler_mk2", 2);
    public static final SprinklerBlock SPRINKLER_MK3 = new SprinklerBlock("sprinkler_mk3", 3);
    public static final OverheadIrrigationPipeBlock OVERHEAD_IRRIGATION_PIPE = new OverheadIrrigationPipeBlock();
    public static final HangingSprinklerBlock HANGING_SPRINKLER = new HangingSprinklerBlock();
    public static final br.cropmanager.chest.block.BlockCropDatabaseChest DATABASE_CHEST = new br.cropmanager.chest.block.BlockCropDatabaseChest();
    public static final CrossingTool CROSSING_TOOL = new CrossingTool();
    public static final br.cropmanager.chest.item.ItemPortableCropDatabase PORTABLE_DATABASE = new br.cropmanager.chest.item.ItemPortableCropDatabase();
    public static final br.cropmanager.chest.item.ItemUpgradeLinker UPGRADE_LINKER = new br.cropmanager.chest.item.ItemUpgradeLinker();
    public static final Item GRINDING_BLADE = new GrindingBlade();
    public static final FertilizerItem ORGANIC_COMPOST = new FertilizerItem("organic_compost", FertilizerItem.Kind.ORGANIC);
    public static final FertilizerItem CATALYTIC_FERTILIZER = new FertilizerItem("catalytic_fertilizer", FertilizerItem.Kind.CATALYTIC);
    public static final MutagenicPowderItem MUTAGENIC_POWDER = new MutagenicPowderItem();
    public static final Item NITRO_ESSENCE = new TooltipItem("nitro_essence", TAB, 64, "cropmanager.nitro_essence_help");
    public static final Item OSMIUM_FRAGMENT = new TooltipItem("osmium_fragment", null, 64, "cropmanager.osmium_fragment_help");
    public static final Item STARMETAL_FRAGMENT = new TooltipItem("starmetal_fragment", null, 64, "cropmanager.starmetal_fragment_help");
    public static final Item BIO_FIBER = new TooltipItem("bio_fiber", TAB, 64, "cropmanager.bio_fiber_help");
    public static final Item WEED_SEED = new TooltipItem("weed_seed", TAB, 64, "cropmanager.weed_seed_help");
    public static final Fluid GRIN_EXTRACT = new Fluid("grin_extract", new ResourceLocation(ID, "blocks/grin_extract_still"), new ResourceLocation(ID, "blocks/grin_extract_flow")).setUnlocalizedName("grin_extract");
    public static final Fluid DILUTED_REDSTONE = new Fluid("diluted_redstone",
            new ResourceLocation("minecraft", "blocks/water_still"),
            new ResourceLocation("minecraft", "blocks/water_flow")).setColor(0xffbf3030);
    public static final Fluid RAW_WEED_SOLUTION = new Fluid("raw_weed_solution",
            new ResourceLocation(ID, "blocks/raw_weed_solution_still"),
            new ResourceLocation(ID, "blocks/raw_weed_solution_flow")).setColor(0xFF28A446);
    public static final Fluid AGITATED_WEED_SOLUTION = new Fluid("agitated_weed_solution",
            new ResourceLocation(ID, "blocks/agitated_weed_solution_still"),
            new ResourceLocation(ID, "blocks/agitated_weed_solution_flow")).setColor(0xFF2ED45A);
    public static final Fluid STABILIZED_WEED_SOLUTION = new Fluid("stabilized_weed_solution",
            new ResourceLocation(ID, "blocks/stabilized_weed_solution_still"),
            new ResourceLocation(ID, "blocks/stabilized_weed_solution_flow")).setColor(0xFF3EF06E);
    public static final FarmTool PROBE = new FarmTool("agricultural_probe");
    public static final Item WEED_KILLER = new MonitorUpgradeItem(MonitorUpgradeItem.Role.WEED_KILLER);
    public static final Item WIRELESS_RANGE = new MonitorUpgradeItem(MonitorUpgradeItem.Role.WIRELESS_RANGE);
    public static final Item HARVEST_TRANSFER = new MonitorUpgradeItem(MonitorUpgradeItem.Role.HARVEST_TRANSFER);
    /** Up to four stack in the Monitor's wireless energy slot, or link to an IC2 energy storage for any IC2 machine. */
    public static final Item WIRELESS_EU = new WirelessEuUpgrade();
    public static final Item RESERVOIR_CAPACITY = new TooltipItem("reservoir_capacity", TAB, 8, "cropmanager.reservoir_capacity_help");
    public static final Item RESERVOIR_PUMP = new TooltipItem("reservoir_pump", TAB, 1, "cropmanager.reservoir_pump_help");
    public static final Item RESERVOIR_RESERVE = new TooltipItem("reservoir_reserve", TAB, 1, "cropmanager.reservoir_reserve_help");
    public static final Item AGRICULTURAL_MANUAL = new br.cropmanager.guide.ItemAgriculturalManual();
    public static final MultiblockProjectorItem MULTIBLOCK_PROJECTOR = new MultiblockProjectorItem();
    public static final CableFilterItem ITEM_FILTER = new CableFilterItem("item_filter", CableFilterData.FilterKind.ITEM_BASIC);
    public static final CableFilterItem ADVANCED_ITEM_FILTER = new CableFilterItem("advanced_item_filter", CableFilterData.FilterKind.ITEM_ADVANCED);
    public static final CableFilterItem LIMIT_ITEM_FILTER = new CableFilterItem("limit_item_filter", CableFilterData.FilterKind.ITEM_LIMIT);
    public static final CableFilterItem FLUID_FILTER = new CableFilterItem("fluid_filter", CableFilterData.FilterKind.FLUID_BASIC);
    public static final CableFilterItem ADVANCED_FLUID_FILTER = new CableFilterItem("advanced_fluid_filter", CableFilterData.FilterKind.FLUID_ADVANCED);
    public static final CableUpgradeItem EXTRACT_UPGRADE = new CableUpgradeItem("extract_upgrade", false);
    public static final CableUpgradeItem EXTRACT_LIMITER_UPGRADE = new CableUpgradeItem("extract_limiter_upgrade", true);
    public static final ManagerBlock[] BLOCKS = {BASIC, ADVANCED, MONITOR, COMPOSTER, WEEDER, WEED_EX_FABRICATOR, GRIN_GRINDER, GRIN_EXTRACTOR, THERMAL_PIPE, SEED_ANALYZER, HYDROPONIC_CHAMBER, GENE_TRANSPOSER};
    @SidedProxy(clientSide = "br.cropmanager.ClientProxy", serverSide = "br.cropmanager.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        log = event.getModLog();
        ManagerConfig.load(event.getSuggestedConfigurationFile());
        GameRegistry.registerTileEntity(ManagerTile.class, new ResourceLocation(ID, "crop_manager"));
        GameRegistry.registerTileEntity(AdvancedManagerTile.class, new ResourceLocation(ID, "advanced_crop_manager"));
        GameRegistry.registerTileEntity(MonitorTile.class, new ResourceLocation(ID, "agricultural_monitor"));
        GameRegistry.registerTileEntity(ComposterTile.class, new ResourceLocation(ID, "electric_composter"));
        GameRegistry.registerTileEntity(WeedExFabricatorTile.class, new ResourceLocation(ID, "weed_ex_fabricator"));
        GameRegistry.registerTileEntity(WeedExFactoryTopTile.class, new ResourceLocation(ID, "weed_ex_factory_top"));
        GameRegistry.registerTileEntity(WeedExCrusherTile.class, new ResourceLocation(ID, "weed_ex_crusher"));
        GameRegistry.registerTileEntity(WeedExPrimaryReactorTile.class, new ResourceLocation(ID, "weed_ex_primary_reactor"));
        GameRegistry.registerTileEntity(WeedExMaturationReactorTile.class, new ResourceLocation(ID, "weed_ex_maturation_reactor"));
        GameRegistry.registerTileEntity(WeedExSynthesizerTile.class, new ResourceLocation(ID, "weed_ex_synthesizer"));
        GameRegistry.registerTileEntity(WeedExPressurizerTile.class, new ResourceLocation(ID, "weed_ex_pressurizer"));
        GameRegistry.registerTileEntity(WeederTile.class, new ResourceLocation(ID, "biogas_weeder"));
        GameRegistry.registerTileEntity(GrinGrinderTile.class, new ResourceLocation(ID, "grin_grinder"));
        GameRegistry.registerTileEntity(GrinExtractorTile.class, new ResourceLocation(ID, "grin_extractor"));
        GameRegistry.registerTileEntity(BiogasSprayerTile.class, new ResourceLocation(ID, "biogas_sprayer"));
        GameRegistry.registerTileEntity(BiogasGeneratorTile.class, new ResourceLocation(ID, "biogas_generator"));
        GameRegistry.registerTileEntity(BiogasHeatBurnerTile.class, new ResourceLocation(ID, "biogas_heat_burner"));
        GameRegistry.registerTileEntity(GreenhouseHeaterTile.class, new ResourceLocation(ID, "greenhouse_heater"));
        GameRegistry.registerTileEntity(MachineManagerTile.class, new ResourceLocation(ID, "machine_manager"));
        GameRegistry.registerTileEntity(ThermalPipeTile.class, new ResourceLocation(ID, "thermal_pipe"));
        GameRegistry.registerTileEntity(SurfaceRedstoneWireTile.class, new ResourceLocation(ID, "surface_redstone_wire"));
        GameRegistry.registerTileEntity(HybridFiberCableTile.class, new ResourceLocation(ID, "hybrid_fiber_cable"));
        GameRegistry.registerTileEntity(FluidPipeTile.class, new ResourceLocation(ID, "fluid_pipe"));
        GameRegistry.registerTileEntity(SeedAnalyzerTile.class, new ResourceLocation(ID, "seed_analyzer"));
        GameRegistry.registerTileEntity(HydroponicChamberTile.class, new ResourceLocation(ID, "hydroponic_chamber"));
        GameRegistry.registerTileEntity(GeneTransposerTile.class, new ResourceLocation(ID, "gene_transposer"));
        GameRegistry.registerTileEntity(AgriculturalReservoirTile.class, new ResourceLocation(ID, "agricultural_reservoir"));
        GameRegistry.registerTileEntity(ReservoirCasingTile.class, new ResourceLocation(ID, "reservoir_casing"));
        GameRegistry.registerTileEntity(IndustrialTankTile.class, new ResourceLocation(ID, "fluid_tank"));
        GameRegistry.registerTileEntity(FuelTankTile.class, new ResourceLocation(ID, "fuel_tank"));
        GameRegistry.registerTileEntity(AgriculturalSiloTile.class, new ResourceLocation(ID, "agricultural_silo"));
        GameRegistry.registerTileEntity(StorageCasingTile.class, new ResourceLocation(ID, "storage_casing"));
        GameRegistry.registerTileEntity(PollinatorHiveTile.class, new ResourceLocation(ID, "pollinator_hive"));
        GameRegistry.registerTileEntity(ManualComposterTile.class, new ResourceLocation(ID, "manual_composter"));
        GameRegistry.registerTileEntity(SprinklerTile.class, new ResourceLocation(ID, "sprinkler"));
        GameRegistry.registerTileEntity(OverheadIrrigationPipeTile.class, new ResourceLocation(ID, "overhead_irrigation_pipe"));
        GameRegistry.registerTileEntity(HangingSprinklerTile.class, new ResourceLocation(ID, "hanging_sprinkler"));
        GameRegistry.registerTileEntity(LegacyRecoveryTile.Collector.class, new ResourceLocation(ID, "agricultural_collector"));
        GameRegistry.registerTileEntity(LegacyRecoveryTile.Sorter.class, new ResourceLocation(ID, "seed_classifier"));
        GameRegistry.registerTileEntity(LegacyRecoveryTile.Bench.class, new ResourceLocation(ID, "seed_workbench"));
        GameRegistry.registerTileEntity(br.cropmanager.chest.inventory.LegacyModularChestTile.class, new ResourceLocation(ID, "modular_chest"));
        GameRegistry.registerTileEntity(br.cropmanager.chest.inventory.TileCropDatabaseChest.class, new ResourceLocation(ID, "chest"));
        GameRegistry.registerTileEntity(br.cropmanager.chest.inventory.TileCropDatabaseChest250.class, new ResourceLocation(ID, "chest_250"));
        GameRegistry.registerTileEntity(br.cropmanager.chest.inventory.TileCropDatabaseChest125.class, new ResourceLocation(ID, "chest_125"));
        FluidRegistry.registerFluid(GRIN_EXTRACT);
        FluidRegistry.registerFluid(DILUTED_REDSTONE);
        FluidRegistry.registerFluid(RAW_WEED_SOLUTION);
        FluidRegistry.registerFluid(AGITATED_WEED_SOLUTION);
        FluidRegistry.registerFluid(STABILIZED_WEED_SOLUTION);
        ManagerNetwork.init();
        proxy.registerClientResources();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, proxy);
    }

    @Mod.EventHandler
    public void postInit(net.minecraftforge.fml.common.event.FMLPostInitializationEvent event) {
        if (IndustrialMixerRecipe.resolveCrudeOilFluid() == null) {
            FluidRegistry.registerFluid(new Fluid("crude_oil", new ResourceLocation("minecraft", "blocks/water_still"),
                    new ResourceLocation("minecraft", "blocks/water_flow")).setColor(0xff302820));
        }
        br.cropmanager.crop.CropPluginCompat.register();
    }

    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        proxy.registerStorageSearchAlias();
        if (net.minecraftforge.fml.common.Loader.isModLoaded("immersiveengineering")) ImmersiveMixerCompat.load();
    }

    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(INDUSTRIAL_MIXER_CASING);
        event.getRegistry().register(WEED_EX_FACTORY_TOP);
        event.getRegistry().register(WEED_EX_CRUSHER);
        event.getRegistry().register(WEED_EX_PRIMARY_REACTOR);
        event.getRegistry().register(WEED_EX_MATURATION_REACTOR);
        event.getRegistry().register(WEED_EX_SYNTHESIZER);
        event.getRegistry().register(WEED_EX_PRESSURIZER);
        event.getRegistry().register(HYDROPONIC_CHAMBER_PART);
        event.getRegistry().registerAll(BLOCKS);
        event.getRegistry().registerAll(BIOGAS_HEAT_BURNER, GREENHOUSE_HEATER, MACHINE_MANAGER, BIOGAS_GENERATOR, BIOGAS_GENERATOR_CASING, BIOGAS_SPRAYER);
        event.getRegistry().register(AGRICULTURAL_RESERVOIR);
        event.getRegistry().register(RESERVOIR_CASING);
        event.getRegistry().register(FLUID_TANK);
        event.getRegistry().register(FLUID_TANK_CASING);
        event.getRegistry().register(FUEL_TANK);
        event.getRegistry().register(FUEL_TANK_CASING);
        event.getRegistry().register(AGRICULTURAL_SILO);
        event.getRegistry().register(SILO_CASING);
        event.getRegistry().register(POLLINATOR_HIVE);
        event.getRegistry().registerAll(GREENHOUSE_GLASSES);
        event.getRegistry().register(STEEL_FRAMED_GREENHOUSE_GLASS);
        event.getRegistry().registerAll(STEEL_FRAMED_GREENHOUSE_GLASS_PANE, STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS);
        event.getRegistry().registerAll(GREENHOUSE_GLASS_PANES);
        event.getRegistry().registerAll(GREENHOUSE_GLASS_STAIRS_ALL);
        event.getRegistry().register(MANUAL_COMPOSTER);
        event.getRegistry().register(RADIOACTIVE_SOIL);
        event.getRegistry().register(SPRINKLER_MK1);
        event.getRegistry().register(SPRINKLER_MK2);
        event.getRegistry().register(SPRINKLER_MK3);
        event.getRegistry().register(OVERHEAD_IRRIGATION_PIPE);
        event.getRegistry().register(HANGING_SPRINKLER);
        event.getRegistry().registerAll(FLUID_PIPES);
        event.getRegistry().register(SURFACE_REDSTONE_WIRE);
        event.getRegistry().register(HYBRID_FIBER_CABLE);
        event.getRegistry().register(DATABASE_CHEST);
        event.getRegistry().registerAll(LANTERNS);
        event.getRegistry().registerAll(GREENHOUSE_FRAMES);
        event.getRegistry().registerAll(GARDEN_TRELLIS, RAISED_PLANTER_BED, STEEL_GIRDER, TIMBER_STEEL_GIRDER,
                INDUSTRIAL_FACTORY_BASE,
                GREENHOUSE_WALL, TIMBER_GREENHOUSE_WALL, REINFORCED_GREENHOUSE_WALL,
                INDUSTRIAL_STEEL_FENCE, TREATED_GARDEN_FENCE, TREATED_GARDEN_GATE, GREENHOUSE_CATWALK);
    }
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        for (ManagerBlock block : BLOCKS) event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        for (net.minecraft.block.Block block : new net.minecraft.block.Block[] {
                BIOGAS_HEAT_BURNER, GREENHOUSE_HEATER, MACHINE_MANAGER, BIOGAS_GENERATOR, BIOGAS_GENERATOR_CASING, BIOGAS_SPRAYER, INDUSTRIAL_MIXER_CASING,
                WEED_EX_CRUSHER, WEED_EX_PRIMARY_REACTOR, WEED_EX_MATURATION_REACTOR, WEED_EX_SYNTHESIZER, WEED_EX_PRESSURIZER}) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
        event.getRegistry().register(new ItemBlock(AGRICULTURAL_RESERVOIR).setRegistryName(AGRICULTURAL_RESERVOIR.getRegistryName()));
        event.getRegistry().register(new ItemBlock(RESERVOIR_CASING).setRegistryName(RESERVOIR_CASING.getRegistryName()));
        event.getRegistry().register(new ItemBlock(FLUID_TANK).setRegistryName(FLUID_TANK.getRegistryName()));
        event.getRegistry().register(new ItemBlock(FLUID_TANK_CASING).setRegistryName(FLUID_TANK_CASING.getRegistryName()));
        event.getRegistry().register(new ItemBlock(FUEL_TANK).setRegistryName(FUEL_TANK.getRegistryName()));
        event.getRegistry().register(new ItemBlock(FUEL_TANK_CASING).setRegistryName(FUEL_TANK_CASING.getRegistryName()));
        event.getRegistry().register(new ItemBlock(AGRICULTURAL_SILO).setRegistryName(AGRICULTURAL_SILO.getRegistryName()));
        event.getRegistry().register(new ItemBlock(SILO_CASING).setRegistryName(SILO_CASING.getRegistryName()));
        event.getRegistry().register(new ItemBlock(POLLINATOR_HIVE).setRegistryName(POLLINATOR_HIVE.getRegistryName()));
        for (GreenhouseGlassBlock glass : GREENHOUSE_GLASSES) {
            event.getRegistry().register(new ItemBlock(glass).setRegistryName(glass.getRegistryName()));
        }
        for (GreenhouseGlassPaneBlock pane : GREENHOUSE_GLASS_PANES) {
            event.getRegistry().register(new ItemBlock(pane).setRegistryName(pane.getRegistryName()));
        }
        for (GreenhouseGlassStairsBlock stairs : GREENHOUSE_GLASS_STAIRS_ALL) {
            event.getRegistry().register(new ItemBlock(stairs).setRegistryName(stairs.getRegistryName()));
        }
        event.getRegistry().register(new ItemBlock(STEEL_FRAMED_GREENHOUSE_GLASS)
                .setRegistryName(STEEL_FRAMED_GREENHOUSE_GLASS.getRegistryName()));
        event.getRegistry().register(new ItemBlock(STEEL_FRAMED_GREENHOUSE_GLASS_PANE)
                .setRegistryName(STEEL_FRAMED_GREENHOUSE_GLASS_PANE.getRegistryName()));
        event.getRegistry().register(new ItemBlock(STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS)
                .setRegistryName(STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS.getRegistryName()));
        for (DecorativeBlock frame : GREENHOUSE_FRAMES) {
            event.getRegistry().register(new ItemBlock(frame).setRegistryName(frame.getRegistryName()));
        }
        event.getRegistry().register(new ItemBlock(GARDEN_TRELLIS).setRegistryName(GARDEN_TRELLIS.getRegistryName()));
        event.getRegistry().register(new ItemBlock(RAISED_PLANTER_BED).setRegistryName(RAISED_PLANTER_BED.getRegistryName()));
        event.getRegistry().register(new ItemBlock(INDUSTRIAL_FACTORY_BASE)
                .setRegistryName(INDUSTRIAL_FACTORY_BASE.getRegistryName()));
        event.getRegistry().register(new ItemBlock(STEEL_GIRDER).setRegistryName(STEEL_GIRDER.getRegistryName()));
        event.getRegistry().register(new ItemBlock(TIMBER_STEEL_GIRDER).setRegistryName(TIMBER_STEEL_GIRDER.getRegistryName()));
        event.getRegistry().register(new ItemBlock(GREENHOUSE_WALL).setRegistryName(GREENHOUSE_WALL.getRegistryName()));
        event.getRegistry().register(new ItemBlock(TIMBER_GREENHOUSE_WALL).setRegistryName(TIMBER_GREENHOUSE_WALL.getRegistryName()));
        event.getRegistry().register(new ItemBlock(REINFORCED_GREENHOUSE_WALL).setRegistryName(REINFORCED_GREENHOUSE_WALL.getRegistryName()));
        for (Block fenceOrGate : new Block[] {
                INDUSTRIAL_STEEL_FENCE, TREATED_GARDEN_FENCE, TREATED_GARDEN_GATE, GREENHOUSE_CATWALK}) {
            event.getRegistry().register(new ItemBlock(fenceOrGate).setRegistryName(fenceOrGate.getRegistryName()));
        }
        for (FarmLanternBlock lamp : LANTERNS) {
            event.getRegistry().register(new ItemBlock(lamp).setRegistryName(lamp.getRegistryName()));
        }
        event.getRegistry().register(new ItemBlock(MANUAL_COMPOSTER).setRegistryName(MANUAL_COMPOSTER.getRegistryName()));
        event.getRegistry().register(new ItemBlock(RADIOACTIVE_SOIL).setRegistryName(RADIOACTIVE_SOIL.getRegistryName()));
        event.getRegistry().register(new ItemBlock(SPRINKLER_MK1).setRegistryName(SPRINKLER_MK1.getRegistryName()));
        event.getRegistry().register(new ItemBlock(SPRINKLER_MK2).setRegistryName(SPRINKLER_MK2.getRegistryName()));
        event.getRegistry().register(new ItemBlock(SPRINKLER_MK3).setRegistryName(SPRINKLER_MK3.getRegistryName()));
        event.getRegistry().register(new ItemBlock(OVERHEAD_IRRIGATION_PIPE).setRegistryName(OVERHEAD_IRRIGATION_PIPE.getRegistryName()));
        event.getRegistry().register(new ItemBlock(HANGING_SPRINKLER).setRegistryName(HANGING_SPRINKLER.getRegistryName()));
        for (FluidPipeBlock pipe : FLUID_PIPES) {
            event.getRegistry().register(new ItemBlock(pipe).setRegistryName(pipe.getRegistryName()));
        }
        event.getRegistry().register(new ItemBlock(SURFACE_REDSTONE_WIRE).setRegistryName(SURFACE_REDSTONE_WIRE.getRegistryName()));
        event.getRegistry().register(new ItemBlock(HYBRID_FIBER_CABLE).setRegistryName(HYBRID_FIBER_CABLE.getRegistryName()));
        event.getRegistry().register(new ItemBlock(DATABASE_CHEST).setRegistryName(DATABASE_CHEST.getRegistryName()));
        event.getRegistry().register(PROBE);
        event.getRegistry().register(WEED_KILLER);
        event.getRegistry().register(WIRELESS_RANGE);
        event.getRegistry().register(HARVEST_TRANSFER);
        event.getRegistry().register(WIRELESS_EU);
        GRINDING_BLADE.setCreativeTab(null);
        event.getRegistry().register(GRINDING_BLADE);
        event.getRegistry().register(RESERVOIR_CAPACITY);
        event.getRegistry().register(RESERVOIR_PUMP);
        event.getRegistry().register(RESERVOIR_RESERVE);
        event.getRegistry().register(ORGANIC_COMPOST);
        event.getRegistry().register(CATALYTIC_FERTILIZER);
        event.getRegistry().register(MUTAGENIC_POWDER);
        event.getRegistry().register(NITRO_ESSENCE);
        event.getRegistry().register(BIO_FIBER);
        event.getRegistry().register(OSMIUM_FRAGMENT);
        event.getRegistry().register(STARMETAL_FRAGMENT);
        event.getRegistry().register(WEED_SEED);
        event.getRegistry().register(PORTABLE_DATABASE);
        event.getRegistry().register(CROSSING_TOOL);
        event.getRegistry().register(UPGRADE_LINKER);
        event.getRegistry().register(AGRICULTURAL_MANUAL);
        event.getRegistry().register(MULTIBLOCK_PROJECTOR);
        event.getRegistry().register(ITEM_FILTER);
        event.getRegistry().register(ADVANCED_ITEM_FILTER);
        event.getRegistry().register(LIMIT_ITEM_FILTER);
        event.getRegistry().register(FLUID_FILTER);
        event.getRegistry().register(ADVANCED_FLUID_FILTER);
        event.getRegistry().register(EXTRACT_UPGRADE);
        event.getRegistry().register(EXTRACT_LIMITER_UPGRADE);
    }
    @SubscribeEvent public static void crops(ic2.api.crops.Crops.CropRegisterEvent event) {
        br.cropmanager.crop.CropRegistry.registerAll();
    }
    @SubscribeEvent public static void missingBlocks(RegistryEvent.MissingMappings<Block> event) {
        for(RegistryEvent.MissingMappings.Mapping<Block> m:event.getMappings()){
            if("cropdatabasechest".equals(m.key.getNamespace())){
                String p=m.key.getPath();
                if(p.equals("crop_database_chest")||p.equals("modular_crop_database")||p.equals("crop_database_chest_250")||p.equals("crop_database_chest_125"))m.remap(DATABASE_CHEST);
                continue;
            }
            if(!ID.equals(m.key.getNamespace()))continue;
            String name=m.key.getPath();
            if(name.equals("agricultural_collector") || name.equals("seed_classifier") || name.equals("seed_workbench"))m.remap(COMPOSTER);
            else if(name.equals("greenhouse_vent"))m.remap(GREENHOUSE_FRAME);
            else if(name.equals("weed_ex_fabricator"))m.remap(WEED_EX_FABRICATOR);
        }
    }
    @SubscribeEvent public static void missingItems(RegistryEvent.MissingMappings<Item> event) {
        for(RegistryEvent.MissingMappings.Mapping<Item> m:event.getMappings()){
            if("cropdatabasechest".equals(m.key.getNamespace())){
                String p=m.key.getPath();
                if(p.equals("crop_database_chest")||p.equals("modular_crop_database")||p.equals("crop_database_chest_250")||p.equals("crop_database_chest_125"))m.remap(Item.getItemFromBlock(DATABASE_CHEST));
                else if(p.equals("portable_crop_database"))m.remap(PORTABLE_DATABASE);
                continue;
            }
            if(!ID.equals(m.key.getNamespace()))continue;
            String name=m.key.getPath();
            if(name.equals("configuration_card"))m.remap(net.minecraft.init.Items.PAPER);
            else if(name.equals("agricultural_notebook") || name.equals("reservoir_guide"))m.remap(AGRICULTURAL_MANUAL);
            else if(name.equals("compost"))m.remap(Item.getItemFromBlock(net.minecraft.init.Blocks.DIRT));
            else if(name.equals("agricultural_collector") || name.equals("seed_classifier") || name.equals("seed_workbench"))m.remap(Item.getItemFromBlock(COMPOSTER));
            else if(name.equals("greenhouse_vent"))m.remap(Item.getItemFromBlock(GREENHOUSE_FRAME));
            else if(name.equals("weed_ex_fabricator"))m.remap(Item.getItemFromBlock(WEED_EX_FABRICATOR));
        }
    }
    @SubscribeEvent public static void recipes(RegistryEvent.Register<IRecipe> event) {
        ItemStack osmium = br.cropmanager.crop.OsmiumCrop.ingot();
        if (!osmium.isEmpty()) recipe(event, "osmium_ingot", osmium, "FFF", "FFF", "FFF", 'F', OSMIUM_FRAGMENT);
        ItemStack starmetal = br.cropmanager.crop.StarmetalCrop.ingot();
        if (!starmetal.isEmpty()) recipe(event, "starmetal_ingot", starmetal, "FFF", "FFF", "FFF", 'F', STARMETAL_FRAGMENT);
        event.getRegistry().register(new net.minecraftforge.oredict.ShapelessOreRecipe(
                new ResourceLocation(ID, "agriculture"), new ItemStack(AGRICULTURAL_MANUAL),
                net.minecraft.init.Items.BOOK, RESERVOIR_CASING).setRegistryName(ID, "reservoir_guide"));
        event.getRegistry().register(new net.minecraftforge.oredict.ShapelessOreRecipe(
                new ResourceLocation(ID, "agriculture"), new ItemStack(AGRICULTURAL_MANUAL),
                net.minecraft.init.Items.BOOK, ORGANIC_COMPOST).setRegistryName(ID, "agricultural_manual_starter"));
        ItemStack harvester = required("te", "crop_harvester");
        ItemStack matron = required("te", "cropmatron");
        ItemStack circuit = required("crafting", "advanced_circuit");
        ItemStack iridium = required("crafting", "iridium");
        ItemStack basicCircuit = required("crafting", "circuit");
        String ironPlate = "plateIron";
        ItemStack ic2CarbonPlate = IC2Items.getItem("crafting", "carbon_plate");
        String carbonPlate = ic2CarbonPlate == null || ic2CarbonPlate.isEmpty() ? ironPlate : "plateCarbon";
        shapeless(event, RESERVOIR_CAPACITY, RESERVOIR_CASING, net.minecraft.init.Items.BUCKET,
                net.minecraft.init.Items.BUCKET, basicCircuit);
        shapeless(event, RESERVOIR_PUMP, net.minecraft.init.Blocks.PISTON, net.minecraft.init.Items.BUCKET,
                THERMAL_PIPE, basicCircuit);
        shapeless(event, RESERVOIR_RESERVE, RESERVOIR_CASING, THERMAL_PIPE, net.minecraft.init.Blocks.REDSTONE_TORCH);
        recipe(event, "crop_manager", new ItemStack(BASIC), "PCP", "SHS", "PBP",
                'P', ironPlate, 'C', basicCircuit, 'S', SPRINKLER_MK1,
                'H', net.minecraft.init.Blocks.HOPPER, 'B', net.minecraft.init.Blocks.CHEST);
        recipe(event, "advanced_crop_manager", new ItemStack(ADVANCED), "HIC", "CBC", "IMI",
                'H', harvester, 'I', iridium, 'C', circuit, 'B', BASIC, 'M', matron);
        recipe(event, "weed_killer_upgrade", new ItemStack(WEED_KILLER), "RGR", "CEC", "RGR", 'R', net.minecraft.init.Items.REDSTONE, 'G', net.minecraft.init.Items.GLOWSTONE_DUST, 'C', circuit, 'E', IC2Items.getItem("upgrade", "overclocker"));
        recipe(event, "wireless_range_upgrade", new ItemStack(WIRELESS_RANGE), " E ", "ECE", " R ", 'E', net.minecraft.init.Items.ENDER_PEARL, 'C', circuit, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "agricultural_monitor", new ItemStack(MONITOR), "IGI", "CPC", "IRI",
                'I', iridium, 'G', net.minecraft.init.Blocks.GLASS, 'C', circuit, 'P', PROBE, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "agricultural_reservoir", new ItemStack(AGRICULTURAL_RESERVOIR), "GBG", "CRC", "PPP",
                'G', net.minecraft.init.Blocks.GLASS, 'B', net.minecraft.init.Items.BUCKET,
                'C', basicCircuit, 'R', RESERVOIR_CASING, 'P', ironPlate);
        recipe(event, "reservoir_casing", new ItemStack(RESERVOIR_CASING, 8), "III", "PPP", "III",
                'I', net.minecraft.init.Items.IRON_INGOT, 'P', "plankWood");
        recipe(event, "fluid_tank_casing", new ItemStack(FLUID_TANK_CASING, 8), "IGI", "I I", "IGI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'G', net.minecraft.init.Blocks.GLASS_PANE);
        recipe(event, "fluid_tank", new ItemStack(FLUID_TANK), "IGI", "BGB", "IRI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'G', net.minecraft.init.Blocks.GLASS,
                'B', net.minecraft.init.Items.BUCKET, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "fuel_tank_casing", new ItemStack(FUEL_TANK_CASING, 8), "IBI", "BGB", "IPI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'B', net.minecraft.init.Blocks.IRON_BARS,
                'G', net.minecraft.init.Blocks.GLASS, 'P', "plankWood");
        recipe(event, "fuel_tank", new ItemStack(FUEL_TANK), "PCP", "BTB", "PRP",
                'P', ironPlate, 'C', basicCircuit,
                'B', net.minecraft.init.Items.BUCKET, 'T', FLUID_TANK, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "silo_casing", new ItemStack(SILO_CASING, 8), "IBI", "IPI", "IBI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'B', net.minecraft.init.Blocks.IRON_BARS,
                'P', "plankWood");
        recipe(event, "agricultural_silo", new ItemStack(AGRICULTURAL_SILO), "IHI", "ICI", "IRI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'H', net.minecraft.init.Blocks.HOPPER,
                'C', "chestWood", 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "agricultural_probe", new ItemStack(PROBE), " G ", "ICI", " R ", 'G', net.minecraft.init.Blocks.GLASS, 'I', net.minecraft.init.Items.IRON_INGOT, 'C', basicCircuit, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "biogas_weeder", new ItemStack(WEEDER), "PBP", "FCF", "PPP",
                'P', ironPlate, 'B', net.minecraft.init.Items.BUCKET, 'F', net.minecraft.init.Blocks.FURNACE, 'C', basicCircuit);
        recipe(event, "electric_composter", new ItemStack(COMPOSTER), "IFI", "CMC", "III",
                'I', net.minecraft.init.Items.IRON_INGOT, 'F', net.minecraft.init.Blocks.FURNACE,
                'C', basicCircuit, 'M', MANUAL_COMPOSTER);
        recipe(event, "industrial_mixer", new ItemStack(WEED_EX_FABRICATOR), "MGM", "GCG", "MRM",
                'M', INDUSTRIAL_MIXER_CASING, 'G', net.minecraft.init.Blocks.GLASS, 'C', circuit, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "industrial_mixer_casing", new ItemStack(INDUSTRIAL_MIXER_CASING, 4), "PIP", "IGI", "PIP",
                'P', ironPlate, 'I', net.minecraft.init.Blocks.IRON_BARS, 'G', net.minecraft.init.Blocks.GLASS_PANE);
        recipe(event, "grin_grinder", new ItemStack(GRIN_GRINDER), "PBP", "FCF", "PRP",
                'P', ironPlate, 'B', net.minecraft.init.Blocks.IRON_BARS, 'F', net.minecraft.init.Items.FLINT,
                'C', circuit, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "grin_extractor", new ItemStack(GRIN_EXTRACTOR), "IGI", "FCF", "IRI", 'I', net.minecraft.init.Items.IRON_INGOT, 'G', net.minecraft.init.Blocks.GLASS, 'F', net.minecraft.init.Blocks.FURNACE, 'C', basicCircuit, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "biogas_sprayer", new ItemStack(BIOGAS_SPRAYER), "WSB",
                'W', WEEDER, 'S', SPRINKLER_MK1, 'B', net.minecraft.init.Items.BUCKET);
        recipe(event, "biogas_generator", new ItemStack(BIOGAS_GENERATOR), "GCI", "II ",
                'I', ironPlate, 'C', basicCircuit, 'G', required("te", "semifluid_generator"));
        recipe(event, "biogas_generator_casing", new ItemStack(BIOGAS_GENERATOR_CASING, 4), "PIP", "I I", "PIP",
                'P', ironPlate, 'I', net.minecraft.init.Items.IRON_INGOT);
        recipe(event, "biogas_heat_burner", new ItemStack(BIOGAS_HEAT_BURNER), "IFI", " T ",
                'I', net.minecraft.init.Items.IRON_INGOT, 'F', net.minecraft.init.Blocks.FURNACE, 'T', THERMAL_PIPE);
        recipe(event, "greenhouse_heater", new ItemStack(GREENHOUSE_HEATER), "IGI", "ITI", "III",
                'I', net.minecraft.init.Items.IRON_INGOT, 'G', GREENHOUSE_GLASS, 'T', THERMAL_PIPE);
        recipe(event, "machine_manager", new ItemStack(MACHINE_MANAGER), "PGP", "CRC", "PBP",
                'P', ironPlate, 'G', net.minecraft.init.Blocks.GLASS, 'C', circuit,
                'R', SURFACE_REDSTONE_WIRE, 'B', basicCircuit);
        recipe(event, "thermal_pipe", new ItemStack(THERMAL_PIPE, 8), "III", "ICI", "III", 'I', net.minecraft.init.Items.IRON_INGOT, 'C', required("crafting", "heat_conductor"));
        recipe(event, "surface_redstone_wire", new ItemStack(SURFACE_REDSTONE_WIRE, 8), "RRR", "CCC",
                'R', net.minecraft.init.Items.REDSTONE, 'C', "plateCopper");
        recipe(event, "hybrid_fiber_cable", new ItemStack(HYBRID_FIBER_CABLE, 4), "PPP", "FFF", "PPP",
                'P', "plateCopper", 'F', required("cable", "type:glass,insulation:0"));
        ItemStack fluidCell = IC2Items.getItem("fluid_cell");
        Object pipeCore = (fluidCell != null && !fluidCell.isEmpty()) ? fluidCell : net.minecraft.init.Items.BUCKET;
        recipe(event, "fluid_pipe", new ItemStack(FLUID_PIPE, 8), "III", "GCG", "III", 'I', net.minecraft.init.Items.IRON_INGOT, 'G', net.minecraft.init.Blocks.GLASS, 'C', pipeCore);
        recipe(event, "fluid_pipe_valve", new ItemStack(FLUID_PIPE_VALVE, 2), " R ", "PLP", " R ", 'R', net.minecraft.init.Items.REDSTONE, 'P', FLUID_PIPE, 'L', net.minecraft.init.Blocks.LEVER);
        recipe(event, "fluid_pipe_router", new ItemStack(FLUID_PIPE_ROUTER, 2), " P ", "PCP", " P ", 'P', FLUID_PIPE, 'C', basicCircuit);
        recipe(event, "pressurized_fluid_pipe", new ItemStack(PRESSURIZED_FLUID_PIPE, 4),
                "IPI", "PGP", "IPI", 'I', ironPlate, 'P', FLUID_PIPE, 'G', net.minecraft.init.Blocks.GLASS);
        recipe(event, "advanced_fluid_pipe", new ItemStack(ADVANCED_FLUID_PIPE, 4), "GPG", "PCP", "GPG", 'G', net.minecraft.init.Items.GOLD_INGOT, 'P', FLUID_PIPE, 'C', basicCircuit);
        recipe(event, "fluid_pipe_overflow", new ItemStack(FLUID_PIPE_OVERFLOW, 2), " P ", "PBP", " H ", 'P', FLUID_PIPE, 'B', net.minecraft.init.Blocks.IRON_BARS, 'H', net.minecraft.init.Blocks.HOPPER);
        recipe(event, "fluid_pipe_check", new ItemStack(FLUID_PIPE_CHECK, 4), " I ", "PBP", " I ", 'I', net.minecraft.init.Items.IRON_INGOT, 'P', FLUID_PIPE, 'B', net.minecraft.init.Blocks.PISTON);
        recipe(event, "item_filter", new ItemStack(ITEM_FILTER), " P ", "PHP", " P ", 'P', net.minecraft.init.Items.PAPER, 'H', net.minecraft.init.Blocks.HOPPER);
        recipe(event, "advanced_item_filter", new ItemStack(ADVANCED_ITEM_FILTER), "RCR", "PFP", "R R", 'R', net.minecraft.init.Items.REDSTONE, 'C', basicCircuit, 'P', ironPlate, 'F', ITEM_FILTER);
        recipe(event, "limit_item_filter", new ItemStack(LIMIT_ITEM_FILTER), "QCQ", "PFP", "R R", 'Q', net.minecraft.init.Items.QUARTZ, 'C', basicCircuit, 'P', ironPlate, 'F', ADVANCED_ITEM_FILTER, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "fluid_filter", new ItemStack(FLUID_FILTER), " P ", "PBP", " P ", 'P', net.minecraft.init.Items.PAPER, 'B', net.minecraft.init.Items.BUCKET);
        recipe(event, "advanced_fluid_filter", new ItemStack(ADVANCED_FLUID_FILTER), "RCR", "PFP", "R R", 'R', net.minecraft.init.Items.REDSTONE, 'C', basicCircuit, 'P', ironPlate, 'F', FLUID_FILTER);
        recipe(event, "extract_upgrade", new ItemStack(EXTRACT_UPGRADE), " P ", "RCR", " I ", 'P', net.minecraft.init.Blocks.PISTON, 'R', net.minecraft.init.Items.REDSTONE, 'C', basicCircuit, 'I', ironPlate);
        recipe(event, "extract_limiter_upgrade", new ItemStack(EXTRACT_LIMITER_UPGRADE), " C ", "RUR", " Q ", 'C', net.minecraft.init.Items.COMPARATOR, 'R', net.minecraft.init.Items.REDSTONE, 'U', EXTRACT_UPGRADE, 'Q', net.minecraft.init.Items.QUARTZ);
        recipe(event, "harvest_transfer_upgrade", new ItemStack(HARVEST_TRANSFER), "IDI", "CEC", "IDI", 'I', iridium, 'D', net.minecraft.init.Items.DIAMOND, 'C', circuit, 'E', net.minecraft.init.Items.ENDER_PEARL);
        recipe(event, "wireless_eu_upgrade", new ItemStack(WIRELESS_EU), "ERE", "ASA", "ETE", 'E', net.minecraft.init.Items.ENDER_PEARL, 'R', net.minecraft.init.Items.REDSTONE, 'A', circuit, 'S', required("upgrade", "energy_storage"), 'T', required("upgrade", "transformer"));
        recipe(event, "upgrade_linker", new ItemStack(UPGRADE_LINKER), " E ", "ICI", " R ", 'E', net.minecraft.init.Items.ENDER_PEARL, 'I', net.minecraft.init.Items.IRON_INGOT, 'C', circuit, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "multiblock_projector", new ItemStack(MULTIBLOCK_PROJECTOR), " G ", "PCP", " L ", 'G', GREENHOUSE_GLASS, 'P', ironPlate, 'C', basicCircuit, 'L', net.minecraft.init.Items.GLOWSTONE_DUST);
        recipe(event, "manual_composter", new ItemStack(MANUAL_COMPOSTER), "P P", "PIP", "ISI", 'P', "plankWood", 'I', net.minecraft.init.Items.IRON_INGOT, 'S', "slabWood");
        recipe(event, "pollinator_hive", new ItemStack(POLLINATOR_HIVE), "PPP", "FFF", "PPP",
                'P', "plankWood", 'F', net.minecraft.init.Blocks.YELLOW_FLOWER);
        recipe(event, "greenhouse_glass", new ItemStack(GREENHOUSE_GLASS, 8), "GGG", "GIG", "GGG",
                'G', net.minecraft.init.Blocks.GLASS, 'I', net.minecraft.init.Items.IRON_INGOT);
        ItemStack copperIngot = IC2Items.getItem("ingot", "copper");
        Object timberCore = (copperIngot != null && !copperIngot.isEmpty())
                ? copperIngot : net.minecraft.init.Items.IRON_NUGGET;
        recipe(event, "timber_greenhouse_glass", new ItemStack(TIMBER_GREENHOUSE_GLASS, 8), "PGP", "GCG", "PGP",
                'P', "plankWood", 'G', net.minecraft.init.Blocks.GLASS, 'C', timberCore);
        recipe(event, "luminous_greenhouse_glass", new ItemStack(LUMINOUS_GREENHOUSE_GLASS, 4), " G ", "GLG", " G ",
                'G', GREENHOUSE_GLASS, 'L', net.minecraft.init.Blocks.GLOWSTONE);
        ItemStack advAlloy = IC2Items.getItem("crafting", "alloy");
        Object reinforcedCore = (advAlloy != null && !advAlloy.isEmpty())
                ? advAlloy : net.minecraft.init.Items.IRON_INGOT;
        recipe(event, "reinforced_greenhouse_glass", new ItemStack(REINFORCED_GREENHOUSE_GLASS, 4), "GBG", "BAB", "GBG",
                'G', GREENHOUSE_GLASS, 'B', net.minecraft.init.Blocks.IRON_BARS, 'A', reinforcedCore);
        for (int i = 0; i < GREENHOUSE_GLASSES.length; i++) {
            GreenhouseGlassPaneBlock pane = GREENHOUSE_GLASS_PANES[i];
            recipe(event, pane.getRegistryName().getPath(), new ItemStack(pane, 16), "GGG", "GGG",
                    'G', GREENHOUSE_GLASSES[i]);
            GreenhouseGlassStairsBlock stairs = GREENHOUSE_GLASS_STAIRS_ALL[i];
            recipe(event, stairs.getRegistryName().getPath(), new ItemStack(stairs, 4), "G  ", "GG ", "GGG",
                    'G', GREENHOUSE_GLASSES[i]);
        }
        recipe(event, "greenhouse_frame", new ItemStack(GREENHOUSE_FRAME, 8), "ISI", "S S", "ISI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'S', "stickWood");
        recipe(event, "timber_greenhouse_frame", new ItemStack(TIMBER_GREENHOUSE_FRAME, 8), "PSP", "SCS", "PSP",
                'P', "plankWood", 'S', "stickWood", 'C', timberCore);
        recipe(event, "reinforced_greenhouse_frame", new ItemStack(REINFORCED_GREENHOUSE_FRAME, 4), "FBF", "BAB", "FBF",
                'F', GREENHOUSE_FRAME, 'B', net.minecraft.init.Blocks.IRON_BARS, 'A', reinforcedCore);
        recipe(event, "steel_framed_greenhouse_glass", new ItemStack(STEEL_FRAMED_GREENHOUSE_GLASS, 4), "IGI", "G G", "IGI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'G', GREENHOUSE_GLASS);
        recipe(event, "steel_framed_greenhouse_glass_pane", new ItemStack(STEEL_FRAMED_GREENHOUSE_GLASS_PANE, 16),
                "GGG", "GGG", 'G', STEEL_FRAMED_GREENHOUSE_GLASS);
        recipe(event, "steel_framed_greenhouse_glass_stairs", new ItemStack(STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS, 4),
                "G  ", "GG ", "GGG", 'G', STEEL_FRAMED_GREENHOUSE_GLASS);
        recipe(event, "industrial_factory_base", new ItemStack(INDUSTRIAL_FACTORY_BASE, 4),
                "PPP", "SSS", 'P', ironPlate, 'S', "stone");
        recipe(event, "steel_girder", new ItemStack(STEEL_GIRDER, 4), "IBI", "BIB", "IBI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'B', net.minecraft.init.Blocks.IRON_BARS);
        recipe(event, "timber_steel_girder", new ItemStack(TIMBER_STEEL_GIRDER, 4), "SPS", "SWS", "SPS",
                'S', net.minecraft.init.Items.IRON_INGOT, 'P', "plankWood", 'W', "stickWood");
        recipe(event, "garden_trellis", new ItemStack(GARDEN_TRELLIS, 4), "S S", "SSS", "S S",
                'S', "stickWood");
        recipe(event, "greenhouse_wall", new ItemStack(GREENHOUSE_WALL, 6), "NNN", "SSS", "SSS",
                'N', net.minecraft.init.Items.IRON_NUGGET, 'S', "stone");
        recipe(event, "timber_greenhouse_wall", new ItemStack(TIMBER_GREENHOUSE_WALL, 6), "WWW", "PPP", "PPP",
                'W', "logWood", 'P', "plankWood");
        Object wallAlloy = (advAlloy != null && !advAlloy.isEmpty())
                ? advAlloy : net.minecraft.init.Blocks.IRON_BARS;
        recipe(event, "reinforced_greenhouse_wall", new ItemStack(REINFORCED_GREENHOUSE_WALL, 6), "AAA", "III", "III",
                'A', wallAlloy, 'I', net.minecraft.init.Items.IRON_INGOT);
        recipe(event, "industrial_steel_fence", new ItemStack(INDUSTRIAL_STEEL_FENCE, 6), "IBI", "IBI",
                'I', net.minecraft.init.Items.IRON_INGOT, 'B', net.minecraft.init.Blocks.IRON_BARS);
        recipe(event, "treated_garden_fence", new ItemStack(TREATED_GARDEN_FENCE, 6), "PSP", "PCP",
                'P', "plankWood", 'S', "stickWood", 'C', timberCore);
        recipe(event, "treated_garden_gate", new ItemStack(TREATED_GARDEN_GATE), "SPS", "SCS",
                'P', "plankWood", 'S', "stickWood", 'C', timberCore);
        recipe(event, "greenhouse_catwalk", new ItemStack(GREENHOUSE_CATWALK, 6), "BBB", "I I",
                'B', net.minecraft.init.Blocks.IRON_BARS, 'I', net.minecraft.init.Items.IRON_INGOT);
        recipe(event, "raised_planter_bed", new ItemStack(RAISED_PLANTER_BED, 4), "NCN", "PDP", "PPP",
                'N', net.minecraft.init.Items.IRON_NUGGET, 'C', ORGANIC_COMPOST,
                'D', net.minecraft.init.Blocks.DIRT, 'P', "plankWood");
        recipe(event, "crossing_tool", new ItemStack(CROSSING_TOOL), "SCC",
                'S', net.minecraft.init.Items.SHEARS, 'C', new ItemStack(ic2.core.ref.ItemName.crop_stick.getInstance()));
        recipe(event, "farm_lantern", new ItemStack(FARM_LANTERN, 4), " I ", "IGI", " I ",
                'I', net.minecraft.init.Items.IRON_INGOT, 'G', net.minecraft.init.Items.GLOWSTONE_DUST);
        recipe(event, "wooden_sconce", new ItemStack(WOODEN_SCONCE), "ML",
                'M', "plankWood", 'L', FARM_LANTERN);
        recipe(event, "industrial_lantern", new ItemStack(INDUSTRIAL_LANTERN), "ML",
                'M', net.minecraft.init.Blocks.IRON_BARS, 'L', FARM_LANTERN);
        recipe(event, "glass_lamp", new ItemStack(GLASS_LAMP), "ML",
                'M', net.minecraft.init.Blocks.GLASS, 'L', FARM_LANTERN);
        ItemStack cropnalyzer = IC2Items.getItem("cropnalyzer");
        if (cropnalyzer == null || cropnalyzer.isEmpty()) cropnalyzer = basicCircuit;
        recipe(event, "seed_analyzer", new ItemStack(SEED_ANALYZER), "IGI", "CAC", "IRI", 'I', net.minecraft.init.Items.IRON_INGOT, 'G', net.minecraft.init.Blocks.GLASS, 'C', basicCircuit, 'A', cropnalyzer, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "hydroponic_chamber", new ItemStack(HYDROPONIC_CHAMBER), "GGG", "SCS", "PFP",
                'G', GREENHOUSE_GLASS, 'S', SPRINKLER_MK2, 'C', circuit, 'P', ironPlate, 'F', FLUID_PIPE);
        recipe(event, "gene_transposer", new ItemStack(GENE_TRANSPOSER), "PMP", "CSC", "PRP",
                'P', ironPlate, 'M', MUTAGENIC_POWDER, 'C', circuit, 'S', SEED_ANALYZER, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "weed_ex_crusher", new ItemStack(WEED_EX_CRUSHER), "HPH", "GFG", "PBP",
                'H', net.minecraft.init.Blocks.HOPPER, 'P', ironPlate, 'G', GRINDING_BLADE,
                'F', net.minecraft.init.Blocks.FURNACE, 'B', required("resource", "machine"));
        recipe(event, "weed_ex_primary_reactor", new ItemStack(WEED_EX_PRIMARY_REACTOR), "PGP", "GTG", "CBC",
                'P', ironPlate, 'G', net.minecraft.init.Blocks.GLASS, 'T', FLUID_PIPE,
                'C', basicCircuit, 'B', required("resource", "machine"));
        recipe(event, "weed_ex_maturation_reactor", new ItemStack(WEED_EX_MATURATION_REACTOR), "PGP", "GTG", "CBC",
                'P', ironPlate, 'G', GREENHOUSE_GLASS, 'T', FLUID_PIPE,
                'C', circuit, 'B', required("resource", "machine"));
        recipe(event, "weed_ex_synthesizer", new ItemStack(WEED_EX_SYNTHESIZER), "PCP", "TBT", "RCR",
                'P', ironPlate, 'C', circuit, 'T', FLUID_PIPE,
                'B', required("resource", "machine"), 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "weed_ex_pressurizer", new ItemStack(WEED_EX_PRESSURIZER), "PTP", "CUC", "PBP",
                'P', ironPlate, 'T', FLUID_PIPE, 'C', basicCircuit,
                'U', carbonPlate,
                'B', required("resource", "machine"));
        ItemStack grinPowder = required("crop_res", "grin_powder");
        recipe(event, "catalytic_fertilizer", new ItemStack(CATALYTIC_FERTILIZER, 2), " C ", "NGN", " C ", 'C', ORGANIC_COMPOST, 'N', NITRO_ESSENCE, 'G', grinPowder);
        recipe(event, "mutagenic_powder", new ItemStack(MUTAGENIC_POWDER, 2), " G ", "NPN", " G ", 'G', net.minecraft.init.Items.GLOWSTONE_DUST, 'N', NITRO_ESSENCE, 'P', grinPowder);
        ItemStack plantBall = IC2Items.getItem("crafting", "plant_ball");
        if (plantBall != null && !plantBall.isEmpty()) {
            recipe(event, "bio_fiber_plant_ball", plantBall.copy(), "FF", "FF", 'F', BIO_FIBER);
        }
        ItemStack weedRes = IC2Items.getItem("crop_res", "weed");
        Object weedIngredient = (weedRes != null && !weedRes.isEmpty()) ? weedRes : net.minecraft.init.Blocks.TALLGRASS;
        event.getRegistry().register(new net.minecraftforge.oredict.ShapelessOreRecipe(
                new ResourceLocation(ID, "agriculture"), new ItemStack(WEED_SEED, 2),
                weedIngredient, weedIngredient, net.minecraft.init.Items.WHEAT_SEEDS)
                .setRegistryName(ID, "weed_seed"));
        ItemStack uraniumCore = IC2Items.getItem("crushed", "uranium");
        if (uraniumCore == null || uraniumCore.isEmpty()) uraniumCore = IC2Items.getItem("nuclear", "uranium_238");
        if (uraniumCore != null && !uraniumCore.isEmpty()) {
            recipe(event, "radioactive_soil", new ItemStack(RADIOACTIVE_SOIL, 2), "DCD", "CUC", "DCD",
                    'D', net.minecraft.init.Blocks.DIRT, 'C', ORGANIC_COMPOST, 'U', uraniumCore);
        }
        recipe(event, "sprinkler_mk1", new ItemStack(SPRINKLER_MK1), " I ", "IBI", "RIR",
                'I', net.minecraft.init.Items.IRON_INGOT, 'B', net.minecraft.init.Items.WATER_BUCKET, 'R', net.minecraft.init.Items.REDSTONE);
        recipe(event, "sprinkler_mk2", new ItemStack(SPRINKLER_MK2), "G G", "BMB", "RCR",
                'G', net.minecraft.init.Items.GOLD_INGOT, 'B', net.minecraft.init.Items.WATER_BUCKET, 'M', SPRINKLER_MK1, 'R', net.minecraft.init.Items.REDSTONE, 'C', basicCircuit);
        recipe(event, "sprinkler_mk3", new ItemStack(SPRINKLER_MK3), "D D", "BMB", "RCR",
                'D', net.minecraft.init.Items.DIAMOND, 'B', net.minecraft.init.Items.WATER_BUCKET, 'M', SPRINKLER_MK2, 'R', net.minecraft.init.Items.REDSTONE, 'C', circuit);
        recipe(event, "overhead_irrigation_pipe", new ItemStack(OVERHEAD_IRRIGATION_PIPE, 8), "III", " P ", "   ",
                'I', net.minecraft.init.Items.IRON_INGOT, 'P', FLUID_PIPE);
        recipe(event, "hanging_sprinkler", new ItemStack(HANGING_SPRINKLER), " P ", "GCG", " I ",
                'P', OVERHEAD_IRRIGATION_PIPE, 'G', net.minecraft.init.Items.GOLD_INGOT, 'C', SPRINKLER_MK2, 'I', net.minecraft.init.Items.IRON_INGOT);
        event.getRegistry().register(br.cropmanager.chest.crafting.CropChestRecipe.create().setRegistryName(ID, "crop_database_chest"));
        event.getRegistry().register(br.cropmanager.chest.crafting.PortableCropRecipe.create().setRegistryName(ID, "portable_crop_database"));
        event.getRegistry().register(new br.cropmanager.chest.crafting.PortableLinkRecipe().setRegistryName(ID, "portable_database_link"));
    }
    private static void shapeless(RegistryEvent.Register<IRecipe> event, Item result, Object... ingredients) {
        event.getRegistry().register(new net.minecraftforge.oredict.ShapelessOreRecipe(
                new ResourceLocation(ID, "agriculture"), new ItemStack(result), ingredients)
                .setRegistryName(result.getRegistryName()));
    }

    private static void recipe(RegistryEvent.Register<IRecipe> event, String name, ItemStack output, Object... shape) {
        event.getRegistry().register(new ShapedOreRecipe(new ResourceLocation(ID, "agriculture"), output, shape).setRegistryName(ID, name));
    }
    private static ItemStack required(String item, String variant) {
        ItemStack stack = IC2Items.getItem(item, variant);
        if (stack == null || stack.isEmpty()) throw new IllegalStateException("Missing IC2 ingredient: " + item + "/" + variant);
        log.info("Recipe ingredient {}/{} = {}:{}", item, variant, stack.getItem().getRegistryName(), stack.getMetadata());
        return stack;
    }
}
