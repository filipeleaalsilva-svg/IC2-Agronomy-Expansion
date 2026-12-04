package br.cropmanager;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.ArgumentMatchers;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Archetype B headless tests for {@link CableNetwork}, {@link HybridFiberConfig},
 * {@link CableEndpointAccess}, 16-channel isolation, priority, Round-Robin, Random,
 * Redstone modes, Limit Item Filter, and same-face IO.
 */
public final class CableNetworkTest {
    private static Field itemCapField;
    private static Object prevItemCap;
    private static Field fluidCapField;
    private static Object prevFluidCap;

    @SuppressWarnings("unchecked")
    @BeforeClass
    public static void setup() throws ReflectiveOperationException {
        Bootstrap.register();
        if (TileEntity.getKey(HybridFiberCableTile.class) == null) {
            TileEntity.register("cropmanager:hybrid_fiber_cable", HybridFiberCableTile.class);
        }
        if (TileEntity.getKey(ComposterTile.class) == null) {
            TileEntity.register("cropmanager:electric_composter", ComposterTile.class);
        }
        itemCapField = CapabilityItemHandler.class.getDeclaredField("ITEM_HANDLER_CAPABILITY");
        itemCapField.setAccessible(true);
        prevItemCap = itemCapField.get(null);
        Capability<IItemHandler> itemCap = mock(Capability.class);
        when(itemCap.cast(ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
        itemCapField.set(null, itemCap);

        TestCapabilityHelper.ensureFluidCapabilities();
        fluidCapField = CapabilityFluidHandler.class.getDeclaredField("FLUID_HANDLER_CAPABILITY");
        fluidCapField.setAccessible(true);
        prevFluidCap = fluidCapField.get(null);
        Capability<IFluidHandler> fluidCap = mock(Capability.class);
        when(fluidCap.cast(ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
        fluidCapField.set(null, fluidCap);
    }

    @AfterClass
    public static void tearDown() throws ReflectiveOperationException {
        if (itemCapField != null) itemCapField.set(null, prevItemCap);
        if (fluidCapField != null) fluidCapField.set(null, prevFluidCap);
    }

    private static final class Sim {
        final World world = mock(World.class);
        final Map<BlockPos, TileEntity> tiles = new HashMap<>();
        final Map<BlockPos, IBlockState> states = new HashMap<>();
        boolean powered;

        Sim() {
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv ->
                    states.getOrDefault(inv.getArgument(0), Blocks.AIR.getDefaultState()));
            when(world.getTileEntity(any(BlockPos.class))).thenAnswer(inv -> tiles.get(inv.getArgument(0)));
            when(world.isBlockPowered(any(BlockPos.class))).thenAnswer(inv -> powered);
            when(world.getRedstonePowerFromNeighbors(any(BlockPos.class))).thenAnswer(inv -> powered ? 15 : 0);
        }

        HybridFiberCableTile cable(BlockPos pos) {
            HybridFiberCableTile c = new HybridFiberCableTile();
            c.setWorld(world);
            c.setPos(pos);
            tiles.put(pos, c);
            states.put(pos, CropManager.HYBRID_FIBER_CABLE.getDefaultState());
            return c;
        }

        void itemEndpoint(BlockPos pos, ItemStackHandler handler) {
            TileEntity te = mock(TileEntity.class);
            when(te.hasCapability(eq(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY), any())).thenReturn(true);
            when(te.getCapability(eq(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY), any())).thenReturn(handler);
            tiles.put(pos, te);
            states.put(pos, Blocks.CHEST.getDefaultState());
        }

        void fluidEndpoint(BlockPos pos, FluidTank tank) {
            TileEntity te = mock(TileEntity.class);
            when(te.hasCapability(eq(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY), any())).thenReturn(true);
            when(te.getCapability(eq(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY), any())).thenReturn(tank);
            tiles.put(pos, te);
            states.put(pos, Blocks.IRON_BLOCK.getDefaultState());
        }
    }

    @Test
    public void loadedCableRejoinsTheNetworkCachedAcrossTheChunkBoundary() {
        Sim sim = new Sim();
        HybridFiberCableTile source = sim.cable(new BlockPos(15, 64, 0));
        CableNetwork isolated = CableNetwork.getOrBuild(source);
        HybridFiberCableTile neighbor = sim.cable(source.getPos().east());
        neighbor.invalidateLoadedConnections();
        assertFalse(isolated.isValid());
        assertSame(CableNetwork.getOrBuild(source), CableNetwork.getOrBuild(neighbor));
    }

    @Test
    public void channelIsolationPriorityAndRoundRobin() {
        Sim sim = new Sim();
        HybridFiberCableTile c0 = sim.cable(new BlockPos(0, 64, 0));
        HybridFiberCableTile c1 = sim.cable(new BlockPos(1, 64, 0));
        HybridFiberCableTile c2 = sim.cable(new BlockPos(2, 64, 0));

        ItemStackHandler src = new ItemStackHandler(1);
        src.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 16));
        sim.itemEndpoint(new BlockPos(0, 65, 0), src);

        ItemStackHandler dstA = new ItemStackHandler(1);
        ItemStackHandler dstB = new ItemStackHandler(1);
        ItemStackHandler dstOtherChannel = new ItemStackHandler(1);
        sim.itemEndpoint(new BlockPos(1, 65, 0), dstA);
        sim.itemEndpoint(new BlockPos(2, 65, 0), dstB);
        sim.itemEndpoint(new BlockPos(2, 63, 0), dstOtherChannel);

        // Output on channel 3, Round-Robin, 4 items/op
        HybridFiberConfig.DomainConfig out = c0.config.domain(EnumFacing.UP, false);
        out.outputEnabled = true;
        out.setOutputChannel(3);
        out.distributionMode = HybridFiberConfig.DIST_ROUND_ROBIN;

        // Inputs on channel 3 with equal priority
        c1.config.domain(EnumFacing.UP, false).inputEnabled = true;
        c1.config.domain(EnumFacing.UP, false).setInputChannel(3);
        c2.config.domain(EnumFacing.UP, false).inputEnabled = true;
        c2.config.domain(EnumFacing.UP, false).setInputChannel(3);

        // Input on channel 7 (must stay isolated)
        c2.config.domain(EnumFacing.DOWN, false).inputEnabled = true;
        c2.config.domain(EnumFacing.DOWN, false).setInputChannel(7);
        c2.config.domain(EnumFacing.DOWN, false).setPriority(999);

        // Limiter to 1 item/op so Round-Robin alternates cleanly per operation
        ItemStack lim = new ItemStack(CropManager.EXTRACT_LIMITER_UPGRADE);
        CableUpgradeItem.setExtractLimit(lim, 1);
        out.slots.setStackInSlot(1, lim);

        assertTrue(CableNetwork.getOrBuild(c0).transferItems(c0, EnumFacing.UP, new Random(1)));
        assertTrue(CableNetwork.getOrBuild(c0).transferItems(c0, EnumFacing.UP, new Random(1)));

        assertEquals(1, dstA.getStackInSlot(0).getCount());
        assertEquals(1, dstB.getStackInSlot(0).getCount());
        assertTrue(dstOtherChannel.getStackInSlot(0).isEmpty());
    }

    @Test
    public void limitItemFilterCapsDestinationStock() {
        Sim sim = new Sim();
        HybridFiberCableTile c0 = sim.cable(new BlockPos(0, 64, 0));
        HybridFiberCableTile c1 = sim.cable(new BlockPos(1, 64, 0));

        ItemStackHandler src = new ItemStackHandler(1);
        src.setStackInSlot(0, new ItemStack(Items.APPLE, 32));
        sim.itemEndpoint(new BlockPos(0, 65, 0), src);

        ItemStackHandler dst = new ItemStackHandler(2);
        dst.setStackInSlot(0, new ItemStack(Items.APPLE, 3));
        sim.itemEndpoint(new BlockPos(1, 65, 0), dst);

        c0.config.domain(EnumFacing.UP, false).outputEnabled = true;
        HybridFiberConfig.DomainConfig in = c1.config.domain(EnumFacing.UP, false);
        in.inputEnabled = true;

        ItemStack limitFilter = new ItemStack(CropManager.LIMIT_ITEM_FILTER);
        CableFilterData fd = new CableFilterData(CableFilterData.FilterKind.ITEM_LIMIT);
        fd.itemSlots[0] = new ItemStack(Items.APPLE);
        fd.limits[0] = 5;
        CableFilterData.write(limitFilter, fd);
        in.slots.setStackInSlot(0, limitFilter);

        assertTrue(CableNetwork.getOrBuild(c0).transferItems(c0, EnumFacing.UP, new Random(1)));
        assertEquals(5, dst.getStackInSlot(0).getCount());
        assertEquals(30, src.getStackInSlot(0).getCount());
    }

    @Test
    public void redstoneModesAndFluidTransferWorkSimultaneously() {
        Sim sim = new Sim();
        HybridFiberCableTile c0 = sim.cable(new BlockPos(0, 64, 0));
        HybridFiberCableTile c1 = sim.cable(new BlockPos(1, 64, 0));

        FluidTank srcTank = new FluidTank(new FluidStack(FluidRegistry.WATER, 2000), 4000);
        FluidTank dstTank = new FluidTank(4000);
        sim.fluidEndpoint(new BlockPos(0, 65, 0), srcTank);
        sim.fluidEndpoint(new BlockPos(1, 65, 0), dstTank);

        HybridFiberConfig.DomainConfig outF = c0.config.domain(EnumFacing.UP, true);
        outF.outputEnabled = true;
        outF.redstoneMode = HybridFiberConfig.REDSTONE_HIGH;
        c1.config.domain(EnumFacing.UP, true).inputEnabled = true;

        sim.powered = false;
        assertFalse(CableNetwork.getOrBuild(c0).transferFluids(c0, EnumFacing.UP, new Random(1)));
        assertEquals(0, dstTank.getFluidAmount());

        sim.powered = true;
        assertTrue(CableNetwork.getOrBuild(c0).transferFluids(c0, EnumFacing.UP, new Random(1)));
        assertEquals(250, dstTank.getFluidAmount());
        assertEquals(1750, srcTank.getFluidAmount());
    }

    @Test
    public void randomDistributionSettingAndChannelSurviveNbtRoundTrip() {
        Sim sim = new Sim();
        HybridFiberCableTile c0 = sim.cable(new BlockPos(0, 64, 0));
        HybridFiberConfig.DomainConfig dc = c0.config.domain(EnumFacing.NORTH, false);
        dc.outputEnabled = true;
        dc.distributionMode = HybridFiberConfig.DIST_RANDOM;
        dc.setOutputChannel(11);
        dc.setPriority(50);

        NBTTagCompound saved = c0.writeToNBT(new NBTTagCompound());
        HybridFiberCableTile restored = new HybridFiberCableTile();
        restored.readFromNBT(saved);
        HybridFiberConfig.DomainConfig rdc = restored.config.domain(EnumFacing.NORTH, false);
        assertTrue(rdc.outputEnabled);
        assertEquals(HybridFiberConfig.DIST_RANDOM, rdc.distributionMode);
        assertEquals(11, rdc.outputChannel);
        assertEquals(50, rdc.priority);
    }

    @Test public void seededRandomOnlyShufflesWithinTheHighestPriorityTier() {
        Sim sim = new Sim();
        BlockPos pos = new BlockPos(0, 64, 0);
        HybridFiberCableTile cable = sim.cable(pos);
        ItemStackHandler source = new ItemStackHandler(1);
        source.setStackInSlot(0, new ItemStack(Items.APPLE, 12));
        sim.itemEndpoint(pos.up(), source);
        HybridFiberConfig.DomainConfig out = cable.config.domain(EnumFacing.UP, false);
        out.outputEnabled = true;
        out.distributionMode = HybridFiberConfig.DIST_RANDOM;
        ItemStackHandler north = new ItemStackHandler(1);
        ItemStackHandler south = new ItemStackHandler(1);
        ItemStackHandler low = new ItemStackHandler(1);
        sim.itemEndpoint(pos.north(), north);
        sim.itemEndpoint(pos.south(), south);
        sim.itemEndpoint(pos.down(), low);
        for (EnumFacing side : new EnumFacing[]{EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.DOWN}) {
            cable.config.domain(side, false).inputEnabled = true;
        }
        cable.config.domain(EnumFacing.DOWN, false).setPriority(-1);
        CableNetwork net = CableNetwork.getOrBuild(cable);
        assertTrue(net.transferItems(cable, EnumFacing.UP, new Random(0)));
        assertEquals(4, north.getStackInSlot(0).getCount());
        assertTrue(net.transferItems(cable, EnumFacing.UP, new Random(4096)));
        assertEquals(4, south.getStackInSlot(0).getCount());
        assertTrue(low.getStackInSlot(0).isEmpty());
        cable.config.domain(EnumFacing.DOWN, false).setPriority(999);
        cable.invalidateNetwork();
        assertFalse(net.isValid());
        assertTrue(CableNetwork.getOrBuild(cable).transferItems(cable, EnumFacing.UP, new Random(0)));
        assertEquals(4, low.getStackInSlot(0).getCount());
        assertTrue(source.getStackInSlot(0).isEmpty());
    }

    @Test public void tickScheduleAndChannelIsolationCoverAllSixteenColors() {
        Sim sim = new Sim();
        BlockPos pos = new BlockPos(0, 64, 0);
        HybridFiberCableTile cable = sim.cable(pos);
        ItemStackHandler source = new ItemStackHandler(1);
        ItemStackHandler destination = new ItemStackHandler(1);
        sim.itemEndpoint(pos.up(), source);
        sim.itemEndpoint(pos.down(), destination);
        HybridFiberConfig.DomainConfig out = cable.config.domain(EnumFacing.UP, false);
        HybridFiberConfig.DomainConfig in = cable.config.domain(EnumFacing.DOWN, false);
        out.outputEnabled = true;
        in.inputEnabled = true;
        long offset = Math.abs(pos.toLong() % 100L);
        for (int channel = 0; channel < 16; channel++) {
            source.setStackInSlot(0, new ItemStack(Items.APPLE, 4));
            destination.setStackInSlot(0, ItemStack.EMPTY);
            out.setOutputChannel(channel);
            in.setInputChannel((channel + 1) % 16);
            cable.invalidateNetwork();
            out.tickInterval = HybridFiberConfig.TICK_INTERVALS[channel % 4];
            long due = 100L * out.tickInterval - offset;
            when(sim.world.getTotalWorldTime()).thenReturn(due);
            cable.update();
            assertTrue(destination.getStackInSlot(0).isEmpty());
            in.setInputChannel(channel);
            cable.invalidateNetwork();
            when(sim.world.getTotalWorldTime()).thenReturn(due - 1);
            cable.update();
            assertTrue(destination.getStackInSlot(0).isEmpty());
            when(sim.world.getTotalWorldTime()).thenReturn(due);
            cable.update();
            assertEquals(4, destination.getStackInSlot(0).getCount());
            assertTrue(source.getStackInSlot(0).isEmpty());
        }
    }

    @Test
    public void sameFaceSupportsBothInputAndOutputOnMachine() {
        Sim sim = new Sim();
        HybridFiberCableTile c0 = sim.cable(new BlockPos(0, 64, 0));
        HybridFiberCableTile c1 = sim.cable(new BlockPos(1, 64, 0));

        // Machine at (0,65,0) connected on UP face of c0 for BOTH Input (Green=13) and Output (Blue=11)
        ComposterTile machine = new ComposterTile();
        machine.setWorld(sim.world);
        machine.setPos(new BlockPos(0, 65, 0));
        sim.tiles.put(new BlockPos(0, 65, 0), machine);
        sim.states.put(new BlockPos(0, 65, 0), CropManager.COMPOSTER.getDefaultState());

        // Organic chest at (1,65,0) sends apples into machine on channel 13; machine output goes to (1,63,0) on channel 11
        ItemStackHandler seedChest = new ItemStackHandler(1);
        seedChest.setStackInSlot(0, new ItemStack(Items.APPLE, 1));
        ItemStackHandler outChest = new ItemStackHandler(1);
        sim.itemEndpoint(new BlockPos(1, 65, 0), seedChest);
        sim.itemEndpoint(new BlockPos(1, 63, 0), outChest);

        c1.config.domain(EnumFacing.UP, false).outputEnabled = true;
        c1.config.domain(EnumFacing.UP, false).setOutputChannel(13);

        // Same face UP on c0: Input on ch 13 AND Output on ch 11!
        c0.config.domain(EnumFacing.UP, false).inputEnabled = true;
        c0.config.domain(EnumFacing.UP, false).setInputChannel(13);
        c0.config.domain(EnumFacing.UP, false).outputEnabled = true;
        c0.config.domain(EnumFacing.UP, false).setOutputChannel(11);

        c1.config.domain(EnumFacing.DOWN, false).inputEnabled = true;
        c1.config.domain(EnumFacing.DOWN, false).setInputChannel(11);

        // 1) Insert apple into machine via c0 UP face
        assertTrue(CableNetwork.getOrBuild(c1).transferItems(c1, EnumFacing.UP, new Random(1)));
        assertEquals(Items.APPLE, machine.inventory.getStackInSlot(0).getItem());

        // Slot 1 is the composter output. Slot 2 is reserved for upgrades.
        machine.inventory.setStackInSlot(1, new ItemStack(Items.EMERALD, 1));
        assertTrue(CableNetwork.getOrBuild(c0).transferItems(c0, EnumFacing.UP, new Random(1)));
        assertEquals(Items.EMERALD, outChest.getStackInSlot(0).getItem());
        assertTrue(machine.inventory.getStackInSlot(1).isEmpty());
        assertEquals(1, machine.inventory.getStackInSlot(0).getCount());
    }
}
