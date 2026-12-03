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
 * Headless Archetype C + 1x2 top capability delegation tests for {@link WeedExCrusherTile}.
 */
public final class WeedExCrusherTest {
    @Test
    public void deniedBaseEditLeavesBothFactoryBlocksUntouched() {
        World world = mock(World.class);
        net.minecraft.entity.player.EntityPlayer player = mock(net.minecraft.entity.player.EntityPlayer.class);
        BlockPos base = new BlockPos(0, 64, 0);
        BlockPos top = base.up();
        when(world.getBlockState(base)).thenReturn(CropManager.WEED_EX_CRUSHER.getDefaultState());
        when(world.isBlockModifiable(player, top)).thenReturn(true);
        when(player.canPlayerEdit(top, EnumFacing.UP, ItemStack.EMPTY)).thenReturn(true);
        assertFalse(CropManager.WEED_EX_FACTORY_TOP.removedByPlayer(
                CropManager.WEED_EX_FACTORY_TOP.getDefaultState(), world, top, player, true));
        Mockito.verify(world, Mockito.never()).destroyBlock(any(BlockPos.class), Mockito.anyBoolean());
        Mockito.verify(world, Mockito.never()).setBlockToAir(any(BlockPos.class));
        Mockito.verify(world, Mockito.never()).setBlockState(any(BlockPos.class), any(IBlockState.class), Mockito.anyInt());
    }

    private static final EnumFacing[] ALL_FACES = {
            EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH,
            EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, null
    };

    private static Object previousIc2Items;
    private static Field ic2AvailableField;
    private static Object previousIc2Available;
    private static Capability<IItemHandler> previousItemCap;
    private static Capability<IFluidHandler> previousFluidCap;

    private static Item grinPowderItem;
    private static Item overclockerItem;
    private static Item storageUpgradeItem;
    private static Item transformerUpgradeItem;
    private static Item batteryItem;

    @SuppressWarnings("unchecked")
    @BeforeClass
    public static void bootstrap() throws ReflectiveOperationException {
        Bootstrap.register();
        FluidRegistry.registerFluid(CropManager.RAW_WEED_SOLUTION);

        ic2AvailableField = Info.class.getDeclaredField("ic2Available");
        ic2AvailableField.setAccessible(true);
        previousIc2Available = ic2AvailableField.get(null);
        ic2AvailableField.set(null, Boolean.FALSE);

        registerTile("cropmanager:weed_ex_crusher", WeedExCrusherTile.class);
        registerTile("cropmanager:weed_ex_factory_top", WeedExFactoryTopTile.class);

        grinPowderItem = registerTestItem("crusher_grin_powder", new Item().setMaxStackSize(64));
        overclockerItem = registerTestItem("crusher_overclocker", new TestOverclockerUpgrade());
        storageUpgradeItem = registerTestItem("crusher_energy_storage", new TestStorageUpgrade());
        transformerUpgradeItem = registerTestItem("crusher_transformer", new TestTransformerUpgrade());
        batteryItem = registerTestItem("crusher_battery", new TestBatteryItem());

        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        previousIc2Items = apiField.get(null);
        IItemAPI api = mock(IItemAPI.class);
        when(api.getItemStack("crop_res", "grin_powder")).thenAnswer(inv -> new ItemStack(grinPowderItem));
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
            setStaticField(CapabilityItemHandler.class, "ITEM_HANDLER_CAPABILITY",
                    providers.get(IItemHandler.class.getName().intern()));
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

    private static void setStaticField(Class<?> owner, String fieldName, Object value) throws ReflectiveOperationException {
        Field f = owner.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(null, value);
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

    private static WeedExCrusherTile placeCrusher(Map<BlockPos, IBlockState> states, Map<BlockPos, TileEntity> tiles, BlockPos pos) {
        World world = mockWorld(states, tiles, false);
        states.put(pos, CropManager.WEED_EX_CRUSHER.getDefaultState());
        states.put(pos.up(), CropManager.WEED_EX_FACTORY_TOP.getDefaultState());
        WeedExCrusherTile tile = new WeedExCrusherTile();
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
    public void c1CompleteCrushingCycleProducesRawWeedSolution() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        BlockPos pos = new BlockPos(0, 64, 0);
        WeedExCrusherTile tile = placeCrusher(states, tiles, pos);

        tile.inventory.setStackInSlot(0, new ItemStack(grinPowderItem, 2));
        tile.inventory.setStackInSlot(1, new ItemStack(Items.REDSTONE, 2));
        tile.water.fillInternal(new FluidStack(FluidRegistry.WATER, 1000), true);
        tile.energy.setEnergyStored(10000);

        for (int i = 0; i < ManagerConfig.crusherDuration; i++) {
            tile.update();
        }
        assertEquals(1, tile.inventory.getStackInSlot(0).getCount());
        assertEquals(1, tile.inventory.getStackInSlot(1).getCount());
        assertEquals(500, tile.water.getFluidAmount());
        assertEquals(500, tile.slurry.getFluidAmount());
        assertEquals(CropManager.RAW_WEED_SOLUTION, tile.slurry.getFluid().getFluid());
        assertEquals("crusher_ready", tile.condition);
    }

    @Test
    public void c2LockupsAbortionsAndMidCycleInputRemoval() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        BlockPos pos = new BlockPos(0, 64, 0);
        WeedExCrusherTile tile = placeCrusher(states, tiles, pos);

        tile.inventory.setStackInSlot(0, new ItemStack(grinPowderItem));
        tile.inventory.setStackInSlot(1, new ItemStack(Items.REDSTONE));
        tile.water.fillInternal(new FluidStack(FluidRegistry.WATER, 1000), true);
        tile.energy.setEnergyStored(0);

        tile.update();
        assertEquals("crusher_energy", tile.condition);
        assertEquals(0, tile.progress);

        // Full output tank
        tile.energy.setEnergyStored(5000);
        tile.slurry.fillInternal(new FluidStack(CropManager.RAW_WEED_SOLUTION, tile.slurry.getCapacity()), true);
        tile.update();
        assertEquals("crusher_output", tile.condition);
        assertEquals(5000, tile.energy.getEnergyStored(), 0.01);

        // Mid-cycle removal resets progress
        tile.slurry.drainInternal(tile.slurry.getCapacity(), true);
        tile.update();
        assertEquals(1, tile.progress);
        tile.inventory.setStackInSlot(1, ItemStack.EMPTY);
        tile.update();
        assertEquals(0, tile.progress);
        assertEquals("crusher_ingredients", tile.condition);
    }

    @Test
    public void c3Ic2UpgradesAndNanRecovery() {
        WeedExCrusherTile tile = new WeedExCrusherTile();
        assertTrue(tile.isSupportMachine());
        assertNotNull(tile.energySink());
        assertFalse(tile.inventory.isItemValid(4, new ItemStack(Items.DIAMOND)));
        assertFalse(tile.inventory.isItemValid(8, new ItemStack(Items.REDSTONE)));
        assertTrue(tile.inventory.isItemValid(4, new ItemStack(overclockerItem)));
        assertTrue(tile.inventory.isItemValid(8, new ItemStack(batteryItem)));

        tile.inventory.setStackInSlot(4, new ItemStack(overclockerItem, 2));
        tile.inventory.setStackInSlot(5, new ItemStack(storageUpgradeItem, 1));
        tile.inventory.setStackInSlot(6, new ItemStack(transformerUpgradeItem, 1));
        tile.recalculateUpgrades();

        assertTrue(tile.workTicks < ManagerConfig.crusherDuration);
        assertTrue(tile.euPerTick > ManagerConfig.crusherEuPerTick);
        assertTrue(tile.energy.getCapacity() > ManagerConfig.crusherEnergyCapacity);
        assertEquals(2, tile.energy.getSinkTier());

        NBTTagCompound tag = tile.writeToNBT(new NBTTagCompound());
        tag.setDouble("energy", Double.NaN);
        WeedExCrusherTile restored = new WeedExCrusherTile();
        restored.readFromNBT(tag);
        assertEquals(0.0, restored.energy.getEnergyStored(), 0.0);
    }

    @Test
    public void c4AutomationAndTopBlockDelegationOnAllFaces() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        BlockPos pos = new BlockPos(0, 64, 0);
        WeedExCrusherTile tile = placeCrusher(states, tiles, pos);
        TileEntity top = tiles.get(pos.up());

        for (EnumFacing face : ALL_FACES) {
            IItemHandler baseItems = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face);
            IItemHandler topItems = top.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face);
            assertNotNull(baseItems);
            assertNotNull(topItems);
            assertFalse(baseItems.insertItem(0, new ItemStack(Items.APPLE), true).isEmpty());
            assertTrue(baseItems.extractItem(0, 1, true).isEmpty());
            assertTrue(baseItems.extractItem(4, 1, true).isEmpty());

            IFluidHandler baseFluids = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face);
            IFluidHandler topFluids = top.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face);
            assertNotNull(baseFluids);
            assertNotNull(topFluids);
            assertEquals(0, topFluids.fill(new FluidStack(CropManager.RAW_WEED_SOLUTION, 100), true));
        }

        IFluidHandler topFluids = top.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        assertEquals(500, topFluids.fill(new FluidStack(FluidRegistry.WATER, 500), true));
        assertEquals(500, tile.water.getFluidAmount());
    }

    @Test
    public void c5NbtAndGuiStateRoundTrip() {
        Map<BlockPos, IBlockState> states = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        WeedExCrusherTile tile = placeCrusher(states, tiles, new BlockPos(0, 64, 0));
        tile.water.fillInternal(new FluidStack(FluidRegistry.WATER, 1234), true);
        tile.slurry.fillInternal(new FluidStack(CropManager.RAW_WEED_SOLUTION, 567), true);
        tile.energy.setEnergyStored(4321);
        tile.progress = 25;
        tile.condition = "crusher_working";

        NBTTagCompound nbt = tile.writeToNBT(new NBTTagCompound());
        WeedExCrusherTile restored = new WeedExCrusherTile();
        restored.readFromNBT(nbt);
        assertEquals(1234, restored.water.getFluidAmount());
        assertEquals(567, restored.slurry.getFluidAmount());
        assertEquals(4321, restored.energy.getEnergyStored(), 0.01);
        assertEquals(25, restored.progress);
        assertTrue(restored.workTicks >= 1);

        WeedExCrusherTile client = new WeedExCrusherTile();
        client.acceptGuiState(tile.guiState());
        assertEquals(1234, client.water.getFluidAmount());
        assertEquals(567, client.slurry.getFluidAmount());
        assertEquals(25, client.progress);
        assertEquals("crusher_working", client.condition);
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
