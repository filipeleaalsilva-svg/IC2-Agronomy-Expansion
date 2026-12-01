package br.cropmanager;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

/** Headless unit tests for the 3x3x5 horizontal high-capacity IBC Fuel Tank multiblock. */
public final class FuelTankTest {

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
        if (TileEntity.getKey(FuelTankTile.class) == null) {
            TileEntity.register("cropmanager:fuel_tank", FuelTankTile.class);
        }
        if (TileEntity.getKey(StorageCasingTile.class) == null) {
            TileEntity.register("cropmanager:storage_casing", StorageCasingTile.class);
        }
    }

    private static final class Setup {
        final World world;
        final Map<BlockPos, IBlockState> states = new HashMap<>();
        final Map<BlockPos, TileEntity> tiles = new HashMap<>();
        final BlockPos center;
        final BlockPos controllerPos;
        final FuelTankTile tile;
        final EntityPlayer player;

        Setup(EnumFacing facing) {
            world = mock(World.class);
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), anyBoolean())).thenReturn(true);
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv ->
                    states.getOrDefault(inv.getArgument(0), Blocks.AIR.getDefaultState()));
            when(world.getTileEntity(any(BlockPos.class))).thenAnswer(inv ->
                    tiles.get(inv.getArgument(0)));

            center = new BlockPos(10, 65, 10);
            int baseY = 64;
            controllerPos = center.offset(facing, FuelTankTile.HALF_LENGTH);
            IBlockState ctrlState = CropManager.FUEL_TANK.getDefaultState().withProperty(FuelTankBlock.FACING, facing);
            IBlockState casingState = CropManager.FUEL_TANK_CASING.getDefaultState();

            for (BlockPos shell : FuelTankTile.shellPositions(center, baseY, facing)) {
                if (shell.equals(controllerPos)) {
                    states.put(shell, ctrlState);
                } else {
                    states.put(shell, casingState);
                    StorageCasingTile casing = new StorageCasingTile();
                    casing.setWorld(world);
                    casing.setPos(shell);
                    tiles.put(shell, casing);
                }
            }

            tile = new FuelTankTile();
            tile.setWorld(world);
            tile.setPos(controllerPos);
            tiles.put(controllerPos, tile);

            player = mock(EntityPlayer.class);
            player.world = world;
            when(player.getDistanceSq(any(BlockPos.class))).thenReturn(4.0);
        }
    }

    @Test
    public void levelAlarmOnlyPowersFrontAndPreservesValveAndComparator() {
        Setup s = new Setup(EnumFacing.NORTH);
        s.tile.tryForm();
        assertTrue(s.tile.formed);
        assertTrue(s.tile.control(50, s.player));
        s.tile.update();
        IBlockState state = s.states.get(s.controllerPos);
        assertEquals(15, state.getWeakPower(s.world, s.controllerPos, EnumFacing.SOUTH));
        assertEquals(0, state.getWeakPower(s.world, s.controllerPos, EnumFacing.NORTH));
        assertEquals(0, state.getComparatorInputOverride(s.world, s.controllerPos));
        assertEquals(0, s.tile.redstoneMode());
        int band = s.tile.tank.getCapacity() * 3 / 10;
        assertEquals(band, s.tile.tank.fill(new FluidStack(FluidRegistry.WATER, band), true));
        s.tile.update();
        assertEquals(15, state.getWeakPower(s.world, s.controllerPos, EnumFacing.SOUTH));
        assertTrue(state.getComparatorInputOverride(s.world, s.controllerPos) > 0);

        FuelTankTile restored = new FuelTankTile();
        restored.readFromNBT(s.tile.writeToNBT(new NBTTagCompound()));
        assertTrue(restored.levelAlarm().active());
        assertEquals(band, restored.tank.getFluidAmount());
        assertEquals(0, restored.redstoneMode());
    }

    @Test
    public void forms3x3x5MultiblockAndExposesHighBaseCapacityAndUpgrades() {
        Setup s = new Setup(EnumFacing.NORTH);
        s.tile.tryForm();
        assertTrue("3x3x5 Fuel Tank should form", s.tile.formed);
        assertEquals(512000, s.tile.tank.getCapacity());
        assertEquals(42, FuelTankTile.shellPositions(s.center, 64, EnumFacing.NORTH).size());

        // Add 8 capacity upgrades -> 512,000 + 8 * 64,000 = 1,024,000 mB
        s.tile.inventory.setStackInSlot(FuelTankTile.CAPACITY_SLOT, new ItemStack(CropManager.RESERVOIR_CAPACITY, 8));
        assertEquals(8, s.tile.upgradeCount());
        assertEquals(1024000, s.tile.tank.getCapacity());

        // Breaking a casing unforms cleanly
        BlockPos corner = s.center.add(1, -1, 2);
        assertTrue(s.tile.containsCasing(corner));
        s.tile.casingBroken(corner);
        assertFalse(s.tile.formed);
    }

    @Test
    public void rejectsNonAirInteriorBlock() {
        Setup s = new Setup(EnumFacing.SOUTH);
        s.states.put(s.center, Blocks.STONE.getDefaultState());
        s.tile.tryForm();
        assertFalse("Interior must be hollow air", s.tile.formed);
    }

    @Test
    public void sixSidePortModesControlPullPushAndBothCapabilities() {
        Setup s = new Setup(EnumFacing.NORTH);
        s.tile.tryForm();
        assertTrue(s.tile.formed);

        // Configure ALL 6 faces via GUI actions 10..15:
        // Default: DOWN=PUSH(2), UP=PULL(1), NORTH(back)=0, SOUTH(front)=0, WEST(left)=0, EAST(right)=0
        // Cycle SOUTH (front, index 3) 3 times -> CLOSED(0)->PULL(1)->PUSH(2)->BOTH(3)
        assertTrue(s.tile.control(13, s.player));
        assertEquals(FuelTankTile.PULL, s.tile.portMode(3));
        assertTrue(s.tile.control(13, s.player));
        assertEquals(FuelTankTile.PUSH, s.tile.portMode(3));
        assertTrue(s.tile.control(13, s.player));
        assertEquals(FuelTankTile.BOTH, s.tile.portMode(3));

        // Front face is world NORTH when facing=NORTH
        IFluidHandler frontPort = s.tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.NORTH);
        assertNotNull(frontPort);
        assertEquals(2000, frontPort.fill(new FluidStack(FluidRegistry.WATER, 2000), true));
        FluidStack drained = frontPort.drain(500, true);
        assertNotNull(drained);
        assertEquals(500, drained.amount);

        // Closed side (EAST relative -> world WEST when facing=NORTH) rejects both fill and drain
        IFluidHandler closedPort = s.tile.getPortCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.WEST);
        assertNotNull(closedPort);
        assertEquals(0, closedPort.fill(new FluidStack(FluidRegistry.WATER, 1000), true));
        assertNull(closedPort.drain(1000, true));

        // Null side works when at least one port allows pull/push
        IFluidHandler nullPort = s.tile.getPortCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
        assertNotNull(nullPort);
        assertEquals(1000, nullPort.fill(new FluidStack(FluidRegistry.WATER, 1000), true));
    }

    @Test
    public void autoPullAndAutoPushTransferFluidsIndependentlyAndRespectRedstone() {
        Setup s = new Setup(EnumFacing.NORTH);
        s.tile.tryForm();
        assertTrue(s.tile.formed);

        // Put a full source tank above the top face (UP is default PULL)
        BlockPos topPos = s.center.add(0, 2, 0);
        TileEntity sourceTile = mock(TileEntity.class);
        FluidTank sourceTank = new FluidTank(new FluidStack(FluidRegistry.WATER, 20000), 20000);
        when(sourceTile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.DOWN)).thenReturn(sourceTank);
        s.tiles.put(topPos, sourceTile);

        // Put an empty target tank below the bottom face (DOWN is default PUSH)
        BlockPos botPos = s.center.add(0, -2, 0);
        TileEntity targetTile = mock(TileEntity.class);
        FluidTank targetTank = new FluidTank(20000);
        when(targetTile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP)).thenReturn(targetTank);
        s.tiles.put(botPos, targetTile);

        // Initially autoPull is OFF -> nothing pulled
        s.tile.autoPullFluids();
        assertEquals(0, s.tile.tank.getFluidAmount());

        // Toggle autoPull ON via GUI action 2
        assertTrue(s.tile.control(2, s.player));
        assertTrue(s.tile.autoPull);
        s.tile.autoPullFluids();
        assertEquals(ManagerConfig.fuelTankAutoTransferRate, s.tile.tank.getFluidAmount());
        assertEquals(20000 - ManagerConfig.fuelTankAutoTransferRate, sourceTank.getFluidAmount());

        // autoPush is ON by default -> pushes to bottom tank
        s.tile.autoPushFluids();
        assertEquals(ManagerConfig.fuelTankAutoTransferRate, targetTank.getFluidAmount());
        assertEquals(0, s.tile.tank.getFluidAmount());

        // Toggle autoPush OFF via GUI action 0
        assertTrue(s.tile.control(0, s.player));
        assertFalse(s.tile.autoPush);
        s.tile.tank.fill(new FluidStack(FluidRegistry.WATER, 2000), true);
        s.tile.autoPushFluids();
        assertEquals(ManagerConfig.fuelTankAutoTransferRate, targetTank.getFluidAmount());

        // Redstone HIGH mode (action 1) blocks autoPull when unpowered
        assertTrue(s.tile.control(1, s.player));
        assertEquals(1, s.tile.redstoneMode());
        assertFalse(s.tile.redstoneAllows());
        int before = s.tile.tank.getFluidAmount();
        s.tile.autoPullFluids();
        assertEquals(before, s.tile.tank.getFluidAmount());
    }

    @Test
    public void nbtAndGuiStateRoundTripAndClampCorruptValues() {
        Setup s = new Setup(EnumFacing.EAST);
        s.tile.tryForm();
        s.tile.tank.fill(new FluidStack(FluidRegistry.WATER, 123456), true);
        s.tile.control(2, s.player); // autoPull = true
        s.tile.control(0, s.player); // autoPush = false
        s.tile.control(10, s.player); // DOWN: PUSH -> BOTH

        NBTTagCompound saved = s.tile.writeToNBT(new NBTTagCompound());
        saved.setInteger("TankRedstone", 99);
        saved.setIntArray("TankPorts", new int[] {-5, 99, 1, 2, 3, 0});

        FuelTankTile restored = new FuelTankTile();
        restored.readFromNBT(saved);
        assertEquals(123456, restored.tank.getFluidAmount());
        assertTrue(restored.autoPull);
        assertFalse(restored.autoPush);
        assertEquals(2, restored.redstoneMode());
        assertEquals(FuelTankTile.CLOSED, restored.portMode(0));
        assertEquals(FuelTankTile.BOTH, restored.portMode(1));

        // GUI state round-trip
        NBTTagCompound gui = s.tile.guiState();
        FuelTankTile client = new FuelTankTile();
        client.acceptGuiState(gui);
        assertEquals(123456, client.tank.getFluidAmount());
        assertTrue(client.autoPull);
        assertFalse(client.autoPush);
        assertEquals(FuelTankTile.BOTH, client.portMode(0));

        // shouldRefresh false on same block, true on different block
        IBlockState st = CropManager.FUEL_TANK.getDefaultState();
        assertFalse(s.tile.shouldRefresh(s.world, s.controllerPos, st, st.withProperty(FuelTankBlock.FORMED, true)));
        assertTrue(s.tile.shouldRefresh(s.world, s.controllerPos, st, Blocks.AIR.getDefaultState()));
    }

    @Test
    public void stackableUniversalFluidCellsAcceptShiftClickAndProcessWithoutLoss() {
        Setup s = new Setup(EnumFacing.NORTH);
        s.tile.tryForm();
        assertTrue(s.tile.formed);

        final Item cell = new Item() {
            @Override
            public ICapabilityProvider initCapabilities(ItemStack stack, NBTTagCompound nbt) {
                if (stack.getCount() != 1) {
                    return null;
                }
                return new FluidHandlerItemStack(stack, 1000);
            }
        }.setMaxStackSize(64);

        ItemStack waterCells = new ItemStack(cell, 64);
        NBTTagCompound fluidTag = new FluidStack(FluidRegistry.WATER, 1000).writeToNBT(new NBTTagCompound());
        NBTTagCompound root = new NBTTagCompound();
        root.setTag(FluidHandlerItemStack.FLUID_NBT_KEY, fluidTag);
        waterCells.setTagCompound(root);

        assertNull(waterCells.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null));
        assertTrue(s.tile.inventory.isItemValid(FuelTankTile.CONTAINER_IN_SLOT, waterCells.copy()));
        assertEquals(ItemStack.EMPTY,
                s.tile.inventory.insertItem(FuelTankTile.CONTAINER_IN_SLOT, waterCells.copy(), false));
        assertEquals(64, s.tile.inventory.getStackInSlot(FuelTankTile.CONTAINER_IN_SLOT).getCount());
        s.tile.inventory.setStackInSlot(FuelTankTile.CONTAINER_IN_SLOT, ItemStack.EMPTY);

        s.player.inventory = new InventoryPlayer(s.player);
        s.player.inventory.mainInventory.set(0, waterCells.copy());

        FuelTankContainer container = new FuelTankContainer(s.player.inventory, s.tile);
        container.transferStackInSlot(s.player, FuelTankTile.INVENTORY_SLOTS + 27);
        assertTrue(s.player.inventory.getStackInSlot(0).isEmpty());
        assertEquals(64, s.tile.inventory.getStackInSlot(FuelTankTile.CONTAINER_IN_SLOT).getCount());

        for (int i = 0; i < 4; i++) {
            s.tile.processContainers();
        }
        assertEquals(4000, s.tile.tank.getFluidAmount());
        assertEquals(60, s.tile.inventory.getStackInSlot(FuelTankTile.CONTAINER_IN_SLOT).getCount());
        assertEquals(4, s.tile.inventory.getStackInSlot(FuelTankTile.CONTAINER_OUT_SLOT).getCount());
    }
}
