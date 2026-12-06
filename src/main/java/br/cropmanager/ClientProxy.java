package br.cropmanager;

import br.cropmanager.decoration.GreenhouseWallBlock;
import br.cropmanager.decoration.GreenhouseGlassStairsBlock;
import br.cropmanager.decoration.GreenhouseGlassPaneBlock;
import br.cropmanager.decoration.GreenhouseGlassBlock;
import br.cropmanager.decoration.FarmLanternBlock;
import br.cropmanager.decoration.DecorativeBlock;
import br.cropmanager.projector.MultiblockProjectorData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

@Mod.EventBusSubscriber(modid = CropManager.ID, value = Side.CLIENT)
public final class ClientProxy extends CommonProxy {
    private static final KeyBinding TOGGLE_SEED_PICKUP = new KeyBinding(
            "key.cropmanager.toggle_seed_pickup", Keyboard.KEY_K, "key.categories.cropmanager");
    private static final KeyBinding ROTATE_PROJECTOR = new KeyBinding(
            "key.cropmanager.rotate_projector", Keyboard.KEY_R, "key.categories.cropmanager");

    @Override public void openGuideBook() {
        Minecraft.getMinecraft().displayGuiScreen(new br.cropmanager.guide.GuiAgriculturalManual());
    }

    @Override public void openProjectorGui(net.minecraft.util.EnumHand hand) {
        Minecraft.getMinecraft().displayGuiScreen(new MultiblockProjectorGui(hand));
    }

    @Override public void registerClientResources() {
        FarmGuiStyle.registerPalette();
        ClientRegistry.registerKeyBinding(TOGGLE_SEED_PICKUP);
        ClientRegistry.registerKeyBinding(ROTATE_PROJECTOR);
    }

    @Override public void registerStorageSearchAlias() {
        if (net.minecraftforge.fml.common.Loader.isModLoaded("storagenetwork")) SimpleStorageSearch.install();
    }

    @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        while (TOGGLE_SEED_PICKUP.isPressed()) {
            if (mc.currentScreen == null && mc.player != null
                    && (mc.player.getHeldItemMainhand().getItem() == CropManager.PORTABLE_DATABASE
                    || mc.player.getHeldItemOffhand().getItem() == CropManager.PORTABLE_DATABASE)) {
                ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ToggleSeedPickup());
            }
        }
        while (ROTATE_PROJECTOR.isPressed()) {
            if (mc.currentScreen == null && mc.player != null) {
                net.minecraft.util.EnumHand hand = null;
                if (mc.player.getHeldItemMainhand().getItem() == CropManager.MULTIBLOCK_PROJECTOR) {
                    hand = net.minecraft.util.EnumHand.MAIN_HAND;
                } else if (mc.player.getHeldItemOffhand().getItem() == CropManager.MULTIBLOCK_PROJECTOR) {
                    hand = net.minecraft.util.EnumHand.OFF_HAND;
                }
                if (hand != null) {
                    MultiblockProjectorData.rotateClockwise(mc.player.getHeldItem(hand));
                    ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                            hand, ManagerNetwork.ProjectorAction.ROTATE, 0));
                }
            }
        }
    }

    @SubscribeEvent public static void renderComposterHud(net.minecraftforge.client.event.RenderGameOverlayEvent.Post event) {
        if (event.getType() != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null || mc.world == null || mc.player == null
                || mc.objectMouseOver == null
                || mc.objectMouseOver.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
            return;
        }
        TileEntity te = mc.world.getTileEntity(mc.objectMouseOver.getBlockPos());
        if (!(te instanceof ManualComposterTile)) return;
        ManualComposterTile tile = (ManualComposterTile) te;

        final net.minecraft.item.ItemStack stack;
        if (tile.isReady()) {
            stack = new net.minecraft.item.ItemStack(CropManager.ORGANIC_COMPOST, tile.readyCount);
        } else if (!tile.rawInputs.isEmpty()) {
            net.minecraft.item.ItemStack first = tile.rawInputs.get(tile.rawInputs.size() - 1);
            stack = first.copy();
            stack.setCount(tile.itemCount());
        } else {
            return;
        }

        int x = event.getResolution().getScaledWidth() / 2 + 8;
        int y = event.getResolution().getScaledHeight() / 2 - 8;
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        mc.getRenderItem().renderItemOverlays(mc.fontRenderer, stack, x, y);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        mc.fontRenderer.drawStringWithShadow(
                net.minecraft.util.text.TextFormatting.YELLOW + stack.getDisplayName(), x + 20, y + 4, 0xFFFFFF);
        if (tile.isFermenting()) {
            mc.fontRenderer.drawStringWithShadow(
                    tile.progressPercent() + "%", x + 20, y + 14, tile.hydrated ? 0x80CAFF : 0x9CDEB0);
        }
    }
    @SubscribeEvent public static void catalogTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        net.minecraft.item.ItemStack stack = event.getItemStack();
        ic2.api.crops.CropCard card = CropCatalog.species(stack);
        if (card == null && !CropManager.ID.equals(stack.getItem().getRegistryName().getNamespace())) return;
        if (card != null) {
            event.getToolTip().add(net.minecraft.client.resources.I18n.format("cropmanager.seed_tier", card.getProperties().getTier()));
        }
        String group = CropCatalog.group(stack).name().toLowerCase(java.util.Locale.ROOT);
        event.getToolTip().add(net.minecraft.util.text.TextFormatting.DARK_GRAY
                + net.minecraft.client.resources.I18n.format("cropmanager.catalog." + group) + " · /crop");
    }

    @SubscribeEvent public static void stitch(net.minecraftforge.client.event.TextureStitchEvent.Pre event) {
        FluidRenderColors.clearCache();
        event.getMap().registerSprite(CropManager.GRIN_EXTRACT.getStill());
        event.getMap().registerSprite(CropManager.GRIN_EXTRACT.getFlowing());
        event.getMap().registerSprite(CropManager.DILUTED_REDSTONE.getStill());
        event.getMap().registerSprite(CropManager.DILUTED_REDSTONE.getFlowing());
        event.getMap().registerSprite(CropManager.RAW_WEED_SOLUTION.getStill());
        event.getMap().registerSprite(CropManager.RAW_WEED_SOLUTION.getFlowing());
        event.getMap().registerSprite(CropManager.AGITATED_WEED_SOLUTION.getStill());
        event.getMap().registerSprite(CropManager.AGITATED_WEED_SOLUTION.getFlowing());
        event.getMap().registerSprite(CropManager.STABILIZED_WEED_SOLUTION.getStill());
        event.getMap().registerSprite(CropManager.STABILIZED_WEED_SOLUTION.getFlowing());
        for (br.cropmanager.crop.BaseCropCard card : br.cropmanager.crop.CropRegistry.ALL) {
            event.getMap().registerSprite(new net.minecraft.util.ResourceLocation(CropManager.ID, "items/seed_bag_" + card.getId()));
        }
    }

    @SubscribeEvent public static void onModelBake(net.minecraftforge.client.event.ModelBakeEvent event) {
        java.util.Map<String, net.minecraft.client.renderer.block.model.IBakedModel> bakedSpeciesMap = new java.util.HashMap<>();
        java.util.function.Function<net.minecraft.util.ResourceLocation, net.minecraft.client.renderer.texture.TextureAtlasSprite> textureGetter =
                tex -> Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(tex.toString());
        for (br.cropmanager.crop.BaseCropCard card : br.cropmanager.crop.CropRegistry.ALL) {
            net.minecraft.util.ResourceLocation loc = new net.minecraft.util.ResourceLocation(CropManager.ID, "item/seed_bag_" + card.getId());
            try {
                net.minecraftforge.client.model.IModel model = net.minecraftforge.client.model.ModelLoaderRegistry.getModel(loc);
                net.minecraft.client.renderer.block.model.IBakedModel baked = model.bake(
                        model.getDefaultState(),
                        net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM,
                        textureGetter);
                if (baked != null) {
                    bakedSpeciesMap.put(card.getId(), baked);
                }
            } catch (Exception e) {
                CropManager.log.warn("Failed to bake seed bag model for {}: {}", card.getId(), e.toString());
            }
        }
        if (bakedSpeciesMap.isEmpty()) {
            return;
        }
        java.util.List<ModelResourceLocation> keys = new java.util.ArrayList<>(event.getModelRegistry().getKeys());
        for (ModelResourceLocation key : keys) {
            if ("ic2".equals(key.getNamespace())
                    && ("crop/crop_seed_bag".equals(key.getPath()) || "crop_seed_bag".equals(key.getPath()))) {
                net.minecraft.client.renderer.block.model.IBakedModel original = event.getModelRegistry().getObject(key);
                if (original != null && !(original instanceof SeedBagBakedModel)) {
                    event.getModelRegistry().putObject(key, new SeedBagBakedModel(original, bakedSpeciesMap));
                }
            }
        }
    }
    @SubscribeEvent public static void models(ModelRegistryEvent event) {
        net.minecraft.client.renderer.block.statemap.StateMap machineNoFormedMap =
                new net.minecraft.client.renderer.block.statemap.StateMap.Builder()
                        .ignore(AgriculturalMachineBlock.FORMED).build();
        for (AgriculturalMachineBlock agBlock : new AgriculturalMachineBlock[] {
                CropManager.BIOGAS_HEAT_BURNER, CropManager.GREENHOUSE_HEATER,
                CropManager.MACHINE_MANAGER, CropManager.BIOGAS_SPRAYER}) {
            ModelLoader.setCustomStateMapper(agBlock, machineNoFormedMap);
        }
        for (net.minecraft.block.Block block : new net.minecraft.block.Block[] {
                CropManager.BIOGAS_HEAT_BURNER, CropManager.GREENHOUSE_HEATER, CropManager.MACHINE_MANAGER, CropManager.BIOGAS_GENERATOR, CropManager.BIOGAS_GENERATOR_CASING, CropManager.BIOGAS_SPRAYER, CropManager.INDUSTRIAL_MIXER_CASING,
                CropManager.WEED_EX_CRUSHER, CropManager.WEED_EX_PRIMARY_REACTOR, CropManager.WEED_EX_MATURATION_REACTOR, CropManager.WEED_EX_SYNTHESIZER, CropManager.WEED_EX_PRESSURIZER}) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0,
                    new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }
        net.minecraft.client.renderer.block.statemap.StateMap machineMap =
                new net.minecraft.client.renderer.block.statemap.StateMap.Builder()
                        .ignore(ManagerBlock.NORTH, ManagerBlock.EAST, ManagerBlock.SOUTH, ManagerBlock.WEST, ManagerBlock.UP, ManagerBlock.DOWN).build();
        net.minecraft.client.renderer.block.statemap.StateMap pipeMap =
                new net.minecraft.client.renderer.block.statemap.StateMap.Builder()
                        .ignore(ManagerBlock.FACING, ManagerBlock.ACTIVE).build();
        net.minecraft.client.renderer.block.statemap.StateMap mixerMap =
                new net.minecraft.client.renderer.block.statemap.StateMap.Builder()
                        .ignore(ManagerBlock.EAST, ManagerBlock.SOUTH, ManagerBlock.WEST, ManagerBlock.UP, ManagerBlock.DOWN).build();
        for (ManagerBlock block : CropManager.BLOCKS) {
            ModelLoader.setCustomStateMapper(block, block == CropManager.THERMAL_PIPE ? pipeMap : block == CropManager.WEED_EX_FABRICATOR ? mixerMap : machineMap);
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0, new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.MANUAL_COMPOSTER), 0, new ModelResourceLocation(CropManager.MANUAL_COMPOSTER.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.RADIOACTIVE_SOIL), 0, new ModelResourceLocation(CropManager.RADIOACTIVE_SOIL.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.SPRINKLER_MK1), 0, new ModelResourceLocation(CropManager.SPRINKLER_MK1.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.SPRINKLER_MK2), 0, new ModelResourceLocation(CropManager.SPRINKLER_MK2.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.SPRINKLER_MK3), 0, new ModelResourceLocation(CropManager.SPRINKLER_MK3.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.OVERHEAD_IRRIGATION_PIPE), 0, new ModelResourceLocation(CropManager.OVERHEAD_IRRIGATION_PIPE.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.HANGING_SPRINKLER), 0, new ModelResourceLocation(CropManager.HANGING_SPRINKLER.getRegistryName(), "inventory"));
        for (FluidPipeBlock pipe : CropManager.FLUID_PIPES) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(pipe), 0, new ModelResourceLocation(pipe.getRegistryName(), "inventory"));
        }
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.SURFACE_REDSTONE_WIRE), 0,
                new ModelResourceLocation(CropManager.SURFACE_REDSTONE_WIRE.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.HYBRID_FIBER_CABLE), 0,
                new ModelResourceLocation(CropManager.HYBRID_FIBER_CABLE.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.DATABASE_CHEST), 0, new ModelResourceLocation(CropManager.DATABASE_CHEST.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.AGRICULTURAL_RESERVOIR), 0,
                new ModelResourceLocation(CropManager.AGRICULTURAL_RESERVOIR.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.RESERVOIR_CASING), 0,
                new ModelResourceLocation(CropManager.RESERVOIR_CASING.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.FLUID_TANK), 0,
                new ModelResourceLocation(CropManager.FLUID_TANK.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.FLUID_TANK_CASING), 0,
                new ModelResourceLocation(CropManager.FLUID_TANK_CASING.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.FUEL_TANK), 0,
                new ModelResourceLocation(CropManager.FUEL_TANK.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.FUEL_TANK_CASING), 0,
                new ModelResourceLocation(CropManager.FUEL_TANK_CASING.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.AGRICULTURAL_SILO), 0,
                new ModelResourceLocation(CropManager.AGRICULTURAL_SILO.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.SILO_CASING), 0,
                new ModelResourceLocation(CropManager.SILO_CASING.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.POLLINATOR_HIVE), 0,
                new ModelResourceLocation(CropManager.POLLINATOR_HIVE.getRegistryName(), "inventory"));
        for (GreenhouseGlassBlock glass : CropManager.GREENHOUSE_GLASSES) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(glass), 0,
                    new ModelResourceLocation(glass.getRegistryName(), "inventory"));
        }
        for (GreenhouseGlassPaneBlock pane : CropManager.GREENHOUSE_GLASS_PANES) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(pane), 0,
                    new ModelResourceLocation(pane.getRegistryName(), "inventory"));
        }
        for (GreenhouseGlassStairsBlock stairs : CropManager.GREENHOUSE_GLASS_STAIRS_ALL) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(stairs), 0,
                    new ModelResourceLocation(stairs.getRegistryName(), "inventory"));
        }
        for (net.minecraft.block.Block steel : new net.minecraft.block.Block[] {
                CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_PANE, CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS}) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(steel), 0,
                    new ModelResourceLocation(steel.getRegistryName(), "inventory"));
        }
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(CropManager.STEEL_FRAMED_GREENHOUSE_GLASS), 0,
                new ModelResourceLocation(CropManager.STEEL_FRAMED_GREENHOUSE_GLASS.getRegistryName(), "inventory"));
        for (DecorativeBlock frame : CropManager.GREENHOUSE_FRAMES) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(frame), 0,
                    new ModelResourceLocation(frame.getRegistryName(), "inventory"));
        }
        for (DecorativeBlock decor : new DecorativeBlock[] {
                CropManager.GARDEN_TRELLIS, CropManager.RAISED_PLANTER_BED,
                CropManager.STEEL_GIRDER, CropManager.TIMBER_STEEL_GIRDER, CropManager.INDUSTRIAL_FACTORY_BASE}) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(decor), 0,
                    new ModelResourceLocation(decor.getRegistryName(), "inventory"));
        }
        for (GreenhouseWallBlock wall : new GreenhouseWallBlock[] {
                CropManager.GREENHOUSE_WALL, CropManager.TIMBER_GREENHOUSE_WALL, CropManager.REINFORCED_GREENHOUSE_WALL}) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(wall), 0,
                    new ModelResourceLocation(wall.getRegistryName(), "inventory"));
        }
        ModelLoader.setCustomStateMapper(
                CropManager.TREATED_GARDEN_GATE,
                new net.minecraft.client.renderer.block.statemap.StateMap.Builder()
                        .ignore(net.minecraft.block.BlockFenceGate.POWERED).build());
        for (net.minecraft.block.Block fenceOrGate : new net.minecraft.block.Block[] {
                CropManager.INDUSTRIAL_STEEL_FENCE, CropManager.TREATED_GARDEN_FENCE,
                CropManager.TREATED_GARDEN_GATE, CropManager.GREENHOUSE_CATWALK}) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(fenceOrGate), 0,
                    new ModelResourceLocation(fenceOrGate.getRegistryName(), "inventory"));
        }
        for (FarmLanternBlock lamp : CropManager.LANTERNS) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(lamp), 0,
                    new ModelResourceLocation(lamp.getRegistryName(), "inventory"));
        }
        for (Item item : new Item[] {CropManager.PROBE, CropManager.WEED_KILLER, CropManager.WIRELESS_RANGE, CropManager.HARVEST_TRANSFER, CropManager.WIRELESS_EU, CropManager.GRINDING_BLADE, CropManager.RESERVOIR_CAPACITY, CropManager.RESERVOIR_PUMP, CropManager.RESERVOIR_RESERVE, CropManager.ORGANIC_COMPOST, CropManager.CATALYTIC_FERTILIZER, CropManager.MUTAGENIC_POWDER, CropManager.NITRO_ESSENCE, CropManager.BIO_FIBER, CropManager.OSMIUM_FRAGMENT, CropManager.STARMETAL_FRAGMENT, CropManager.WEED_SEED, CropManager.PORTABLE_DATABASE, CropManager.CROSSING_TOOL, CropManager.UPGRADE_LINKER, CropManager.AGRICULTURAL_MANUAL, CropManager.MULTIBLOCK_PROJECTOR, CropManager.ITEM_FILTER, CropManager.ADVANCED_ITEM_FILTER, CropManager.LIMIT_ITEM_FILTER, CropManager.FLUID_FILTER, CropManager.ADVANCED_FLUID_FILTER, CropManager.EXTRACT_UPGRADE, CropManager.EXTRACT_LIMITER_UPGRADE}) ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        ClientRegistry.bindTileEntitySpecialRenderer(FluidPipeTile.class, new PressurizedPipeRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(MonitorTile.class, new MonitorRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(HydroponicChamberTile.class, new HydroponicChamberRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(AgriculturalReservoirTile.class, new ReservoirRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(IndustrialTankTile.class, new IndustrialTankRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(FuelTankTile.class, new FuelTankRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(AgriculturalSiloTile.class, new AgriculturalSiloRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(BiogasGeneratorTile.class, new BiogasGeneratorRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(WeedExFabricatorTile.class, new IndustrialMixerRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(WeedExCrusherTile.class, new WeedExCrusherRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(WeedExPrimaryReactorTile.class, new WeedExReactorRenderer(true));
        ClientRegistry.bindTileEntitySpecialRenderer(WeedExMaturationReactorTile.class, new WeedExReactorRenderer(false));
        ClientRegistry.bindTileEntitySpecialRenderer(br.cropmanager.chest.inventory.TileCropDatabaseChest.class, new br.cropmanager.chest.client.CropChestRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(br.cropmanager.chest.inventory.TileCropDatabaseChest250.class, new br.cropmanager.chest.client.CropChestRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(br.cropmanager.chest.inventory.TileCropDatabaseChest125.class, new br.cropmanager.chest.client.CropChestRenderer());
    }
    @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == CrossingTool.GUI) {
            CrossingToolContainer container = CrossingToolContainer.open(player, x);
            return container == null ? null : new CrossingToolGui(container);
        }
        if (id == 12) {
            br.cropmanager.chest.inventory.PortableCropInventory portable =
                    br.cropmanager.chest.inventory.PortableCropInventory.open(player, x);
            return portable == null ? null : new br.cropmanager.chest.client.GuiCropDatabaseChest(
                    new br.cropmanager.chest.inventory.ContainerCropDatabaseChest(player.inventory, portable));
        }
        if (id == 13) {
            return new br.cropmanager.chest.client.GuiCropDatabaseChest(
                    new br.cropmanager.chest.inventory.ContainerCropDatabaseChest(
                            player.inventory, new br.cropmanager.chest.inventory.TileCropDatabaseChest(), x));
        }
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == MachineManagerTile.GUI && tile instanceof MachineManagerTile) {
            return new MachineManagerGui(player.inventory, (MachineManagerTile) tile);
        }
        if (id == BiogasSprayerTile.GUI && tile instanceof BiogasSprayerTile) return new AgriculturalMachineGui(player.inventory, (FarmTile) tile);
        if (id == BiogasGeneratorTile.GUI && tile instanceof BiogasGeneratorTile) return new AgriculturalMachineGui(player.inventory, (BiogasGeneratorTile) tile);
        if (id == FluidPipeTile.ROUTER_GUI && tile instanceof FluidPipeTile) return new FluidPipeRouterGui(player.inventory, (FluidPipeTile) tile);
        if (id >= HybridFiberCableTile.GUI_BASE && id < HybridFiberCableTile.GUI_BASE + 6
                && tile instanceof HybridFiberCableTile) {
            return new HybridFiberCableGui(player.inventory, (HybridFiberCableTile) tile,
                    net.minecraft.util.EnumFacing.byIndex(id - HybridFiberCableTile.GUI_BASE));
        }
        if (id == CableFilterItem.GUI) {
            return new CableFilterGui(player.inventory, x);
        }
        if (id == 15 && tile instanceof AgriculturalReservoirTile)
            return new ReservoirGui(player.inventory, (AgriculturalReservoirTile) tile);
        if (id == 16 && tile instanceof IndustrialTankTile)
            return new IndustrialTankGui(player.inventory, (IndustrialTankTile) tile);
        if (id == FuelTankTile.GUI && tile instanceof FuelTankTile)
            return new FuelTankGui(player.inventory, (FuelTankTile) tile);
        if (id == 17 && tile instanceof AgriculturalSiloTile)
            return new AgriculturalSiloGui(player.inventory, (AgriculturalSiloTile) tile);
        if (id == 11 && tile instanceof br.cropmanager.chest.inventory.TileCropDatabaseChest) {
            return new br.cropmanager.chest.client.GuiCropDatabaseChest(
                    new br.cropmanager.chest.inventory.ContainerCropDatabaseChest(
                            player.inventory, (br.cropmanager.chest.inventory.TileCropDatabaseChest) tile));
        }
        if (id == 0 && tile instanceof ManagerTile) return new ManagerGui(player.inventory, (ManagerTile)tile);
        if (id == 8 && tile instanceof WeedExFabricatorTile) return new EquipmentGui(player.inventory, (FarmTile)tile);
        if (id == WeedExFactoryMachineTile.GUI && tile instanceof WeedExFactoryMachineTile) {
            return new WeedExFactoryGui(player.inventory, (WeedExFactoryMachineTile) tile);
        }
        if (id == 9 && tile instanceof GrinGrinderTile || id == 10 && tile instanceof GrinExtractorTile || id == 14 && tile instanceof SeedAnalyzerTile || id == HydroponicChamberTile.GUI && tile instanceof HydroponicChamberTile || id == GeneTransposerTile.GUI && tile instanceof GeneTransposerTile) return new EquipmentGui(player.inventory, (FarmTile)tile);
        return (id == 2 && tile instanceof MonitorTile || id == 3 && tile instanceof ComposterTile || id == 7 && tile instanceof WeederTile) ? new EquipmentGui(player.inventory, (FarmTile)tile) : null;
    }
    @Override public void receiveState(ManagerNetwork.State message) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.player == null || message.tag == null) return;
            FarmTile tile = FarmTile.openMachine(mc.player);
            if (tile != null && mc.player.openContainer.windowId == message.window && tile.getPos().equals(message.pos)) {
                tile.acceptGuiState(message.tag);
                if (tile instanceof ManagerTile || tile instanceof WeederTile) AreaPreview.refresh(tile);
            }
        });
    }
    @Override public void receiveCableState(ManagerNetwork.CableState message) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.player == null || message.tag == null) return;
            if (mc.player.openContainer instanceof HybridFiberCableContainer
                    && mc.player.openContainer.windowId == message.window) {
                HybridFiberCableContainer cont = (HybridFiberCableContainer) mc.player.openContainer;
                if (cont.cable.getPos().equals(message.pos)) {
                    cont.cable.readFromNBT(message.tag);
                }
            }
        });
    }
    @Override public void showReadout(net.minecraft.nbt.NBTTagCompound tag) {
        Minecraft.getMinecraft().addScheduledTask(() -> { if (tag != null) Minecraft.getMinecraft().displayGuiScreen(new ProbeGui(tag)); });
    }
    @Override public void receiveChestSettings(int window, net.minecraft.nbt.NBTTagCompound tag) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            EntityPlayer player = Minecraft.getMinecraft().player;
            if (player != null && tag != null && player.openContainer.windowId == window
                    && player.openContainer instanceof br.cropmanager.chest.inventory.ContainerCropDatabaseChest) {
                ((br.cropmanager.chest.inventory.ContainerCropDatabaseChest) player.openContainer).readManagement(tag);
            }
        });
    }
    @Override public void receiveChestView(br.cropmanager.chest.network.ChestViewMessage message) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            EntityPlayer player = Minecraft.getMinecraft().player;
            if (player != null && message != null && player.openContainer.windowId == message.getWindow()
                    && player.openContainer instanceof br.cropmanager.chest.inventory.ContainerCropDatabaseChest) {
                ((br.cropmanager.chest.inventory.ContainerCropDatabaseChest) player.openContainer).applyView(
                        message.getPage(), message.getPageCount(), message.getOccupied(),
                        message.isPickup(), message.isFavoritesOnly(), message.getRevision(), message.getPositions());
            }
        });
    }
}
