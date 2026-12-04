package br.cropmanager;

import ic2.api.info.Info;
import ic2.api.item.ElectricItem;
import ic2.api.item.IC2Items;
import ic2.api.item.IElectricItem;
import ic2.api.item.IElectricItemManager;
import ic2.api.item.IItemAPI;
import ic2.api.upgrade.IEnergyStorageUpgrade;
import ic2.api.upgrade.IProcessingUpgrade;
import ic2.api.upgrade.ITransformerUpgrade;
import ic2.api.upgrade.IUpgradableBlock;
import ic2.api.upgrade.IUpgradeItem;
import ic2.api.upgrade.UpgradableProperty;
import ic2.core.ref.FluidName;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Headless Archetype C tests for {@link WeedExSynthesizerTile}.
 */
public final class WeedExSynthesizerTest {
    @Test
    public void upperConsoleUsesOrientationAndActivityOfBase() {
        World world = mock(World.class);
        BlockPos pos = new BlockPos(4, 64, 8);
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            when(world.getBlockState(pos)).thenReturn(CropManager.WEED_EX_SYNTHESIZER.getDefaultState()
                    .withProperty(WeedExFactoryBlock.FACING, facing).withProperty(WeedExFactoryBlock.ACTIVE, true));
            IBlockState upper = CropManager.WEED_EX_FACTORY_TOP.getActualState(
                    CropManager.WEED_EX_FACTORY_TOP.getDefaultState(), world, pos.up());
            assertEquals(facing, upper.getValue(WeedExFactoryTopBlock.FACING));
            assertTrue(upper.getValue(WeedExFactoryTopBlock.ACTIVE));
            assertEquals(WeedExFactoryTopBlock.Kind.SYNTHESIZER, upper.getValue(WeedExFactoryTopBlock.KIND));
        }
    }

    private static final EnumFacing[] ALL_FACES = {
            EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH,
            EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, null
    };

    private static Object previousIc2Items;
    private static Field ic2AvailableField;
    private static Object previousIc2Available;
    private static Field weedExInstanceField;
    private static Fluid previousWeedExFluid;

    private static Item overclockerItem;
    private static Item storageUpgradeItem;
    private static Item transformerUpgradeItem;
    private static Item batteryItem;

    @SuppressWarnings("unchecked")
    @BeforeClass
    public static void bootstrap() throws ReflectiveOperationException {
        Bootstrap.register();
        FluidRegistry.registerFluid(CropManager.STABILIZED_WEED_SOLUTION);

        weedExInstanceField = FluidName.class.getDeclaredField("instance");
        weedExInstanceField.setAccessible(true);
        previousWeedExFluid = (Fluid) weedExInstanceField.get(FluidName.weed_ex);
        if (!FluidName.weed_ex.hasInstance()) {
            Fluid weedEx = FluidRegistry.getFluid("ic2weed_ex");
            if (weedEx == null) {
                weedEx = new Fluid("ic2weed_ex",
                        new ResourceLocation("ic2", "blocks/fluid/weed_ex_still"),
                        new ResourceLocation("ic2", "blocks/fluid/weed_ex_flow"));
                FluidRegistry.registerFluid(weedEx);
            }
            FluidName.weed_ex.setInstance(weedEx);
        }

        ic2AvailableField = Info.class.getDeclaredField("ic2Available");
        ic2AvailableField.setAccessible(true);
        previousIc2Available = ic2AvailableField.get(null);
        ic2AvailableField.set(null, Boolean.FALSE);

        registerTile("cropmanager:weed_ex_synthesizer", WeedExSynthesizerTile.class);
        registerTile("cropmanager:weed_ex_factory_top", WeedExFactoryTopTile.class);

        overclockerItem = registerTestItem("synth_overclocker", new TestOverclockerUpgrade());
        storageUpgradeItem = registerTestItem("synth_energy_storage", new TestStorageUpgrade());
        transformerUpgradeItem = registerTestItem("synth_transformer", new TestTransformerUpgrade());
        batteryItem = registerTestItem("synth_battery", new TestBatteryItem());

        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        previousIc2Items = apiField.get(null);
        IItemAPI api = mock(IItemAPI.class);
        when(api.getItemStack("upgrade", "overclocker")).thenAnswer(inv -> new ItemStack(overclockerItem));
        when(api.getItemStack("upgrade", "energy_storage")).thenAnswer(inv -> new ItemStack(storageUpgradeItem));
        when(api.getItemStack("upgrade", "transformer")).thenAnswer(inv -> new ItemStack(transformerUpgradeItem));
        apiField.set(null, api);

        TestCapabilityHelper.ensureFluidCapabilities();
        if (CapabilityItemHandler.ITEM_HANDLER_CAPABILITY == null) {
            CapabilityItemHandler.register();
            Field capMapField = CapabilityManager.class.getDeclaredField("providers");
            capMapField.setAccessible(true);
            Map<String, Capability<?>> providers = (Map<String, Capability<?>>) capMapField.get(CapabilityManager.INSTANCE);
            Field f = CapabilityItemHandler.class.getDeclaredField("ITEM_HANDLER_CAPABILITY");
            f.setAccessible(true);
            f.set(null, providers.get(IItemHandler.class.getName().intern()));
        }

        if (ElectricItem.manager == null) {
            ElectricItem.manager = mock(IElectricItemManager.class);
        }
    }

    @AfterClass
    public static void teardown() throws ReflectiveOperationException {
        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        apiField.set(null, previousIc2Items);
        if (ic2AvailableField != null) ic2AvailableField.set(null, previousIc2Available);
        if (weedExInstanceField != null) weedExInstanceField.set(FluidName.weed_ex, previousWeedExFluid);
    }

    private static void registerTile(String id, Class<? extends TileEntity> cls) {
        if (TileEntity.getKey(cls) == null) TileEntity.register(id, cls);
    }

    private static Item registerTestItem(String name, Item item) {
        ResourceLocation key = new ResourceLocation("cropmanager", "test_" + name);
        Item existing = ForgeRegistries.ITEMS.getValue(key);
        if (existing != null) return existing;
        item.setRegistryName(key);
        ForgeRegistries.ITEMS.register(item);
        return item;
    }

    private static World mockWorld(Map<BlockPos, IBlockState> states, Map<BlockPos, TileEntity> tiles, boolean isRemote) {
        World world = mock(World.class);
        try {
            Field remote = World.class.getDeclaredField("isRemote");
            remote.setAccessible(true);
            remote.setBoolean(world, isRemote);
            Field provider = World.class.getDeclaredField("provider");
            provider.setAccessible(true);
            provider.set(world, new WorldProviderSurface());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        when(world.getHeight()).thenReturn(256);
        when(world.isBlockLoaded(any(BlockPos.class), Mockito.anyBoolean())).thenReturn(true);
        when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv -> {
            IBlockState s = states.get(inv.getArgument(0));
            return s != null ? s : net.minecraft.init.Blocks.AIR.getDefaultState();
        });
        when(world.setBlockState(any(BlockPos.class), any(IBlockState.class), Mockito.anyInt())).thenAnswer(inv -> {
            states.put(((BlockPos) inv.getArgument(0)).toImmutable(), inv.getArgument(1));
            return true;
        });
        when(world.getTileEntity(any(BlockPos.class))).thenAnswer(inv -> tiles.get(inv.getArgument(0)));
        return world;
    }

    private static WeedExSynthesizerTile placeSynthesizer(Map<BlockPos, IBlockState> states, Map<BlockPos, TileEntity> tiles, BlockPos pos) {
        World world = mockWorld(states, tiles, false);
        states.put(pos, CropManager.WEED_EX_SYNTHESIZER.getDefaultState());
        states.put(pos.up(), CropManager.WEED_EX_FACTORY_TOP.getDefaultState());
        WeedExSynthesizerTile tile = new WeedExSynthesizerTile();
        tile.setWorld(world);
        tile.setPos(pos);
        tiles.put(pos, tile);
        WeedExFactoryTopTile top = new WeedExFactoryTopTile();
        top.setWorld(world);
        top.setPos(pos.up());
        tiles.put(pos.up(), top);
        return tile;
    }

    @Test
    public void c1CompleteSynthesisCycleProducesIc2WeedEx() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        WeedExSynthesizerTile tile = placeSynthesizer(states, tiles, new BlockPos(0, 64, 0));

        tile.input.fillInternal(new FluidStack(CropManager.STABILIZED_WEED_SOLUTION, 1000), true);
        tile.energy.setEnergyStored(20000);
        for (int i = 0; i < ManagerConfig.synthesizerDuration; i++) {
            tile.update();
        }
        assertEquals(500, tile.input.getFluidAmount());
        assertEquals(500, tile.weed.getFluidAmount());
        assertEquals(FluidName.weed_ex.getInstance(), tile.weed.getFluid().getFluid());
        assertEquals("synthesizer_ready", tile.condition);
    }

    @Test
    public void c2LockupsAndAbortions() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        WeedExSynthesizerTile tile = placeSynthesizer(states, tiles, new BlockPos(0, 64, 0));

        tile.input.fillInternal(new FluidStack(CropManager.STABILIZED_WEED_SOLUTION, 500), true);
        tile.energy.setEnergyStored(0);
        tile.update();
        assertEquals("synthesizer_energy", tile.condition);
        assertEquals(0, tile.progress);

        tile.energy.setEnergyStored(5000);
        tile.weed.fillInternal(new FluidStack(FluidName.weed_ex.getInstance(), tile.weed.getCapacity()), true);
        tile.update();
        assertEquals("synthesizer_output", tile.condition);
        assertEquals(5000, tile.energy.getEnergyStored(), 0.01);

        tile.weed.drainInternal(tile.weed.getCapacity(), true);
        tile.update();
        assertEquals(1, tile.progress);
        tile.input.drainInternal(500, true);
        tile.update();
        assertEquals(0, tile.progress);
        assertEquals("synthesizer_ingredients", tile.condition);
    }

    @Test
    public void c3Ic2UpgradesAndNanRecovery() {
        WeedExSynthesizerTile tile = new WeedExSynthesizerTile();
        assertTrue(tile.isSupportMachine());
        assertNotNull(tile.energySink());
        assertFalse(tile.inventory.isItemValid(3, new ItemStack(Items.DIAMOND)));
        assertTrue(tile.inventory.isItemValid(3, new ItemStack(overclockerItem)));
        assertTrue(tile.inventory.isItemValid(7, new ItemStack(batteryItem)));

        tile.inventory.setStackInSlot(3, new ItemStack(overclockerItem, 2));
        tile.inventory.setStackInSlot(4, new ItemStack(storageUpgradeItem, 1));
        tile.inventory.setStackInSlot(5, new ItemStack(transformerUpgradeItem, 1));
        tile.recalculateUpgrades();

        assertTrue(tile.workTicks < ManagerConfig.synthesizerDuration);
        assertTrue(tile.euPerTick > ManagerConfig.synthesizerEuPerTick);
        assertTrue(tile.energy.getCapacity() > ManagerConfig.synthesizerEnergyCapacity);
        assertEquals(3, tile.energy.getSinkTier());

        NBTTagCompound tag = tile.writeToNBT(new NBTTagCompound());
        tag.setDouble("energy", Double.NaN);
        WeedExSynthesizerTile restored = new WeedExSynthesizerTile();
        restored.readFromNBT(tag);
        assertEquals(0.0, restored.energy.getEnergyStored(), 0.0);
    }

    @Test
    public void c4AutomationOnAllFacesAndTopDelegation() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        BlockPos pos = new BlockPos(0, 64, 0);
        WeedExSynthesizerTile tile = placeSynthesizer(states, tiles, pos);
        TileEntity top = tiles.get(pos.up());

        for (EnumFacing face : ALL_FACES) {
            IItemHandler items = top.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face);
            assertNotNull(items);
            assertFalse(items.insertItem(0, new ItemStack(Items.APPLE), true).isEmpty());
            assertTrue(items.extractItem(0, 1, true).isEmpty());
            IFluidHandler fluids = top.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face);
            assertNotNull(fluids);
            assertEquals(0, fluids.fill(new FluidStack(FluidName.weed_ex.getInstance(), 100), true));
        }

        IFluidHandler fluids = top.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        assertEquals(500, fluids.fill(new FluidStack(CropManager.STABILIZED_WEED_SOLUTION, 500), true));
        assertEquals(500, tile.input.getFluidAmount());
    }

    @Test
    public void c5NbtAndGuiStateRoundTrip() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        WeedExSynthesizerTile tile = placeSynthesizer(states, tiles, new BlockPos(0, 64, 0));
        tile.input.fillInternal(new FluidStack(CropManager.STABILIZED_WEED_SOLUTION, 600), true);
        tile.weed.fillInternal(new FluidStack(FluidName.weed_ex.getInstance(), 900), true);
        tile.energy.setEnergyStored(12345);
        tile.progress = 55;
        tile.condition = "synthesizer_working";

        NBTTagCompound nbt = tile.writeToNBT(new NBTTagCompound());
        WeedExSynthesizerTile restored = new WeedExSynthesizerTile();
        restored.readFromNBT(nbt);
        assertEquals(600, restored.input.getFluidAmount());
        assertEquals(900, restored.weed.getFluidAmount());
        assertEquals(12345, restored.energy.getEnergyStored(), 0.01);
        assertEquals(55, restored.progress);

        WeedExSynthesizerTile client = new WeedExSynthesizerTile();
        client.acceptGuiState(tile.guiState());
        assertEquals(600, client.input.getFluidAmount());
        assertEquals(900, client.weed.getFluidAmount());
        assertEquals(55, client.progress);
        assertEquals("synthesizer_working", client.condition);
    }

    private static abstract class TestUpgradeBase extends Item implements IUpgradeItem {
        @Override public boolean isSuitableFor(ItemStack stack, Set<UpgradableProperty> types) { return types != null && !types.isEmpty(); }
        @Override public boolean onTick(ItemStack stack, IUpgradableBlock parent) { return false; }
        @Override public Collection<ItemStack> onProcessEnd(ItemStack stack, IUpgradableBlock parent, Collection<ItemStack> output) {
            return Collections.emptyList();
        }
    }

    private static final class TestOverclockerUpgrade extends TestUpgradeBase implements IProcessingUpgrade {
        @Override public int getExtraProcessTime(ItemStack stack, IUpgradableBlock parent) { return 0; }
        @Override public double getProcessTimeMultiplier(ItemStack stack, IUpgradableBlock parent) { return 0.7; }
        @Override public int getExtraEnergyDemand(ItemStack stack, IUpgradableBlock parent) { return 0; }
        @Override public double getEnergyDemandMultiplier(ItemStack stack, IUpgradableBlock parent) { return 1.6; }
    }

    private static final class TestStorageUpgrade extends TestUpgradeBase implements IEnergyStorageUpgrade {
        @Override public int getExtraEnergyStorage(ItemStack stack, IUpgradableBlock parent) { return 10000; }
        @Override public double getEnergyStorageMultiplier(ItemStack stack, IUpgradableBlock parent) { return 1.0; }
    }

    private static final class TestTransformerUpgrade extends TestUpgradeBase implements ITransformerUpgrade {
        @Override public int getExtraTier(ItemStack stack, IUpgradableBlock parent) { return 1; }
    }

    private static final class TestBatteryItem extends Item implements IElectricItem {
        @Override public boolean canProvideEnergy(ItemStack stack) { return true; }
        @Override public double getMaxCharge(ItemStack stack) { return 10000; }
        @Override public int getTier(ItemStack stack) { return 1; }
        @Override public double getTransferLimit(ItemStack stack) { return 100; }
    }
}
