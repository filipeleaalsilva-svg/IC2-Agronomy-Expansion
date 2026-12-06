package br.cropmanager;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import static org.junit.Assert.*;

/** Archetype B tests for FluidPipe (auto-transfer, anti-loop, bounds, NBT, capabilities). */
public final class FluidPipeTest {
    @BeforeClass
    public static void boot() {
        Bootstrap.register();
        TestCapabilityHelper.ensureFluidCapabilities();
        if (TileEntity.getKey(FluidPipeTile.class) == null) {
            TileEntity.register("cropmanager:fluid_pipe", FluidPipeTile.class);
        }
        if (TileEntity.getKey(IndustrialTankTile.class) == null) {
            TileEntity.register("cropmanager:fluid_tank", IndustrialTankTile.class);
        }
        if (TileEntity.getKey(StorageCasingTile.class) == null) {
            TileEntity.register("cropmanager:storage_casing", StorageCasingTile.class);
        }
        if (TileEntity.getKey(AgriculturalReservoirTile.class) == null) {
            TileEntity.register("cropmanager:agricultural_reservoir", AgriculturalReservoirTile.class);
        }
        if (TileEntity.getKey(ReservoirCasingTile.class) == null) {
            TileEntity.register("cropmanager:reservoir_casing", ReservoirCasingTile.class);
        }
        if (!ForgeRegistries.ITEMS.containsKey(CropManager.RESERVOIR_RESERVE.getRegistryName())) {
            ForgeRegistries.ITEMS.register(CropManager.RESERVOIR_RESERVE);
        }
    }

    @Test
    public void allSixFaceLayoutsJoinSmoothlyExceptAtFittings() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        BlockPos pos = new BlockPos(0, 64, 0);
        for (int mask = 0; mask < 64; mask++) {
            tiles.clear();
            tiles.put(pos, new FluidPipeTile());
            java.util.Set<EnumFacing.Axis> axes = java.util.EnumSet.noneOf(EnumFacing.Axis.class);
            for (EnumFacing side : EnumFacing.VALUES) {
                if ((mask & (1 << side.getIndex())) != 0) {
                    tiles.put(pos.offset(side), new FluidPipeTile(FluidPipeBlock.Kind.ADVANCED));
                    axes.add(side.getAxis());
                }
            }
            IBlockState actual = CropManager.FLUID_PIPE.getActualState(CropManager.FLUID_PIPE.getDefaultState(), world, pos);
            for (EnumFacing side : EnumFacing.VALUES) {
                FluidPipeBlock.Join expected = FluidPipeBlock.Join.NONE;
                if (tiles.containsKey(pos.offset(side))) {
                    expected = axes.size() > 1 ? FluidPipeBlock.Join.COLLAR : FluidPipeBlock.Join.PLAIN;
                }
                assertEquals("mask " + mask + " " + side, expected, FluidPipeBlock.join(actual, side));
            }
        }
    }

    @Test
    public void adjacentBendsShareOneCollarAndFaceLocksRemoveIt() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        BlockPos left = new BlockPos(15, 64, 0);
        BlockPos right = left.east();
        FluidPipeTile rightPipe = new FluidPipeTile(FluidPipeBlock.Kind.CHECK);
        tiles.put(left, new FluidPipeTile());
        tiles.put(right, rightPipe);
        tiles.put(left.up(), new FluidPipeTile());
        tiles.put(right.north(), new FluidPipeTile());
        IBlockState line = CropManager.FLUID_PIPE.getDefaultState();
        IBlockState check = CropManager.FLUID_PIPE_CHECK.getDefaultState().withProperty(FluidPipeBlock.FACING, EnumFacing.WEST);
        assertEquals(FluidPipeBlock.Join.COLLAR, FluidPipeBlock.join(line.getActualState(world, left), EnumFacing.EAST));
        assertEquals(FluidPipeBlock.Join.PLAIN, FluidPipeBlock.join(check.getActualState(world, right), EnumFacing.WEST));
        rightPipe.toggleDisconnected(EnumFacing.WEST);
        assertEquals(FluidPipeBlock.Join.NONE, FluidPipeBlock.join(line.getActualState(world, left), EnumFacing.EAST));
        assertEquals(FluidPipeBlock.Join.NONE, FluidPipeBlock.join(check.getActualState(world, right), EnumFacing.WEST));
        assertEquals(EnumFacing.WEST, check.getActualState(world, right).getValue(FluidPipeBlock.FACING));
    }

    @Test
    public void transfersFromSourceToConsumerAndEqualizesWithoutPingPongLoop() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);

        BlockPos srcPos = new BlockPos(0, 64, 0);
        BlockPos p1Pos = new BlockPos(1, 64, 0);
        BlockPos p2Pos = new BlockPos(2, 64, 0);
        BlockPos dstPos = new BlockPos(3, 64, 0);

        FluidTank srcTank = new FluidTank(10000);
        srcTank.setCanFill(false); // dedicated output source
        srcTank.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        tiles.put(srcPos, tankTile(srcTank));

        FluidTank dstTank = new FluidTank(10000);
        dstTank.setCanDrain(false); // dedicated consumer (like Sprinkler)
        tiles.put(dstPos, tankTile(dstTank));

        FluidPipeTile p1 = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p1Pos, CropManager.FLUID_PIPE.getDefaultState());
        FluidPipeTile p2 = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p2Pos, CropManager.FLUID_PIPE.getDefaultState());
        tiles.put(p1Pos, p1);
        tiles.put(p2Pos, p2);

        // Pulse interval = 5 ticks -> transfers fluidPipeTransferMb on 5th tick
        int pulse = ManagerConfig.fluidPipeTransferMb;
        srcTank.setFluid(new FluidStack(FluidRegistry.WATER, pulse * 2));
        for (int t = 0; t < 5; t++) p1.update();
        assertEquals(pulse, srcTank.getFluidAmount());
        assertEquals(pulse, dstTank.getFluidAmount());

        // Bidirectional tanks equalize safely without oscillating forever
        srcTank.setCanFill(true);
        dstTank.setCanDrain(true);
        srcTank.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        dstTank.setFluid(new FluidStack(FluidRegistry.WATER, 0));
        for (int t = 0; t < 20; t++) {
            p1.update();
            p2.update();
        }
        assertEquals(500, srcTank.getFluidAmount());
        assertEquals(500, dstTank.getFluidAmount());
    }

    @Test
    public void pressurizedPipeDeliversAFullBatchBetweenSeparateInputAndOutputTanks() throws Exception {
        FluidRegistry.registerFluid(CropManager.RAW_WEED_SOLUTION);
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        BlockPos pos = new BlockPos(1, 64, 0);
        WeedExCrusherTile crusher = new WeedExCrusherTile();
        WeedExPrimaryReactorTile reactor = new WeedExPrimaryReactorTile();
        tiles.put(pos.west(), crusher);
        tiles.put(pos.east(), reactor);
        FluidPipeTile pipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PRESSURIZED), world, pos,
                CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState());
        tiles.put(pos, pipe);
        crusher.slurry.fillInternal(new FluidStack(CropManager.RAW_WEED_SOLUTION, 500), true);
        for (int tick = 0; tick < 20; tick++) pipe.update();
        assertEquals(0, crusher.slurry.getFluidAmount());
        assertEquals(500, reactor.input.getFluidAmount());
    }

    @Test
    public void respectsClientSideGuardUnloadedChunksWorldHeightAndCapabilities() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World clientWorld = mockWorld(tiles, true);

        BlockPos pPos = new BlockPos(5, 0, 5);
        FluidTank src = new FluidTank(4000);
        src.setFluid(new FluidStack(FluidRegistry.WATER, 2000));
        tiles.put(pPos.east(), tankTile(src));
        // Below world (y = -1) must be ignored cleanly
        tiles.put(pPos.down(), tankTile(new FluidTank(4000)));

        FluidPipeTile clientPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), clientWorld, pPos, CropManager.FLUID_PIPE.getDefaultState());
        tiles.put(pPos, clientPipe);
        for (int t = 0; t < 10; t++) clientPipe.update();
        assertEquals("Client world must be a no-op", 0, clientPipe.cooldown);
        assertEquals(2000, src.getFluidAmount());

        // Unloaded chunk & y<0 guard on server
        World serverWorld = mockWorld(tiles, false);
        Mockito.when(serverWorld.isBlockLoaded(pPos.east(), false)).thenReturn(false);
        FluidPipeTile serverPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), serverWorld, pPos, CropManager.FLUID_PIPE.getDefaultState());
        for (int t = 0; t < 5; t++) serverPipe.update();
        assertEquals(2000, src.getFluidAmount());

        // Capabilities on all 6 faces + null + external passive fill
        World fillWorld = mockWorld(tiles, false);
        FluidTank dst = new FluidTank(4000);
        tiles.put(pPos.west(), tankTile(dst));
        FluidPipeTile activePipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), fillWorld, pPos, CropManager.FLUID_PIPE.getDefaultState());
        for (EnumFacing face : EnumFacing.VALUES) {
            assertTrue(activePipe.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face));
            assertNotNull(activePipe.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face));
        }
        assertTrue(activePipe.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null));
        IFluidHandler westIn = activePipe.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.EAST);
        assertEquals(0, westIn.fill(null, true));
        assertNull(westIn.drain(100, true));
        assertEquals(300, westIn.fill(new FluidStack(FluidRegistry.WATER, 300), true));
        assertEquals(300, dst.getFluidAmount());
    }

    @Test
    public void nbtClampingShouldRefreshAndDynamicBoundingBoxHold() throws Exception {
        NBTTagCompound corrupt = new NBTTagCompound();
        corrupt.setInteger("Kind", 99);
        corrupt.setInteger("OutputSide", -3);
        corrupt.setInteger("Cooldown", -50);
        FluidPipeTile loaded = new FluidPipeTile();
        loaded.readFromNBT(corrupt);
        assertEquals(FluidPipeBlock.Kind.CHECK, loaded.kind);
        assertEquals(EnumFacing.NORTH, loaded.outputSide);
        assertEquals(0, loaded.cooldown);

        FluidPipeTile original = new FluidPipeTile(FluidPipeBlock.Kind.PIPE);
        original.cooldown = 3;
        NBTTagCompound saved = original.writeToNBT(new NBTTagCompound());
        FluidPipeTile roundTrip = new FluidPipeTile();
        roundTrip.readFromNBT(saved);
        assertEquals(FluidPipeBlock.Kind.PIPE, roundTrip.kind);
        assertEquals(3, roundTrip.cooldown);

        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        BlockPos pos = new BlockPos(2, 64, 2);
        assertFalse(roundTrip.shouldRefresh(world, pos, CropManager.FLUID_PIPE.getDefaultState(), CropManager.FLUID_PIPE.getDefaultState()));
        assertTrue(roundTrip.shouldRefresh(world, pos, CropManager.FLUID_PIPE.getDefaultState(), Blocks.AIR.getDefaultState()));

        // Bounding box connects toward north neighbor
        tiles.put(pos.north(), tankTile(new FluidTank(1000)));
        AxisAlignedBB box = CropManager.FLUID_PIPE.getBoundingBox(CropManager.FLUID_PIPE.getDefaultState(), world, pos);
        assertEquals(0.0, box.minZ, 1e-6);
        assertEquals(0.75, box.maxZ, 1e-6);
    }

    @Test
    public void fourPipeRingEqualizesWithoutInfiniteLoopAndGuardsReentrancy() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);

        BlockPos p00 = new BlockPos(0, 64, 0);
        BlockPos p10 = new BlockPos(1, 64, 0);
        BlockPos p11 = new BlockPos(1, 64, 1);
        BlockPos p01 = new BlockPos(0, 64, 1);

        FluidPipeTile[] ring = {
                attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p00, CropManager.FLUID_PIPE.getDefaultState()),
                attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p10, CropManager.FLUID_PIPE.getDefaultState()),
                attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p11, CropManager.FLUID_PIPE.getDefaultState()),
                attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p01, CropManager.FLUID_PIPE.getDefaultState())
        };
        tiles.put(p00, ring[0]);
        tiles.put(p10, ring[1]);
        tiles.put(p11, ring[2]);
        tiles.put(p01, ring[3]);

        FluidTank t1 = new FluidTank(10000);
        t1.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        FluidTank t2 = new FluidTank(10000);
        tiles.put(p00.west(), tankTile(t1));
        tiles.put(p11.east(), tankTile(t2));

        for (int t = 0; t < 40; t++) {
            for (FluidPipeTile pipe : ring) pipe.update();
        }
        assertEquals(500, t1.getFluidAmount());
        assertEquals(500, t2.getFluidAmount());

        // Further ticking remains stable at 500 / 500 with conservation
        for (int t = 0; t < 40; t++) {
            for (FluidPipeTile pipe : ring) pipe.update();
        }
        assertEquals(500, t1.getFluidAmount());
        assertEquals(500, t2.getFluidAmount());

        // Re-entrancy guard (TRANSFERRING): re-entering pipe.fill() during fill() returns 0 without stack overflow
        AtomicInteger reentrantFillResult = new AtomicInteger(-1);
        FluidTank src = new FluidTank(10000);
        src.setCanFill(false);
        src.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        FluidTank reentrantDst = new FluidTank(10000) {
            @Override public int fill(FluidStack resource, boolean doFill) {
                int accepted = super.fill(resource, doFill);
                if (doFill && accepted > 0) {
                    IFluidHandler cap = ring[0].getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.NORTH);
                    reentrantFillResult.set(cap.fill(new FluidStack(FluidRegistry.WATER, 100), true));
                }
                return accepted;
            }
        };
        reentrantDst.setCanDrain(false);
        tiles.put(p00.west(), tankTile(src));
        tiles.put(p11.east(), tankTile(reentrantDst));
        int pulse = ManagerConfig.fluidPipeTransferMb;
        src.setFluid(new FluidStack(FluidRegistry.WATER, pulse * 2));
        for (int t = 0; t < 5; t++) ring[0].update();
        assertEquals(0, reentrantFillResult.get());
        assertEquals(pulse, src.getFluidAmount());
        assertEquals(pulse, reentrantDst.getFluidAmount());
    }

    @Test
    public void threeTankEqualizationConvergesRespectsDeadbandAndBypassesFullTank() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);

        BlockPos p1Pos = new BlockPos(1, 64, 0);
        BlockPos p2Pos = new BlockPos(2, 64, 0);
        BlockPos p3Pos = new BlockPos(3, 64, 0);
        FluidPipeTile p1 = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p1Pos, CropManager.FLUID_PIPE.getDefaultState());
        FluidPipeTile p2 = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p2Pos, CropManager.FLUID_PIPE.getDefaultState());
        FluidPipeTile p3 = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, p3Pos, CropManager.FLUID_PIPE.getDefaultState());
        tiles.put(p1Pos, p1);
        tiles.put(p2Pos, p2);
        tiles.put(p3Pos, p3);

        FluidTank t1 = new FluidTank(10000);
        FluidTank t2 = new FluidTank(10000);
        FluidTank t3 = new FluidTank(10000);
        tiles.put(p1Pos.west(), tankTile(t1));
        tiles.put(p2Pos.south(), tankTile(t2));
        tiles.put(p3Pos.east(), tankTile(t3));

        // 3000 / 0 / 0 -> 1000 / 1000 / 1000
        t1.setFluid(new FluidStack(FluidRegistry.WATER, 3000));
        for (int t = 0; t < 100; t++) {
            p1.update();
            p2.update();
            p3.update();
        }
        assertEquals(1000, t1.getFluidAmount());
        assertEquals(1000, t2.getFluidAmount());
        assertEquals(1000, t3.getFluidAmount());

        // <= 1 mB deadband holds at (1001, 1000, 1000)
        t1.setFluid(new FluidStack(FluidRegistry.WATER, 1001));
        t2.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        t3.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        for (int t = 0; t < 20; t++) {
            p1.update();
            p2.update();
            p3.update();
        }
        assertEquals(1001, t1.getFluidAmount());
        assertEquals(1000, t2.getFluidAmount());
        assertEquals(1000, t3.getFluidAmount());

        // Difference of 2 mB (1002, 1000, 1000) moves 1 mB and stops within <= 1 mB deadband
        t1.setFluid(new FluidStack(FluidRegistry.WATER, 1002));
        for (int t = 0; t < 20; t++) {
            p1.update();
            p2.update();
            p3.update();
        }
        assertEquals(3002, t1.getFluidAmount() + t2.getFluidAmount() + t3.getFluidAmount());
        assertEquals(1001, t1.getFluidAmount());
        int min = Math.min(t1.getFluidAmount(), Math.min(t2.getFluidAmount(), t3.getFluidAmount()));
        int max = Math.max(t1.getFluidAmount(), Math.max(t2.getFluidAmount(), t3.getFluidAmount()));
        assertTrue("Levels must stabilize within 1 mB deadband", max - min <= 1);

        // Full tank bypass: T2 full at 200 mB does not block T1 from delivering to T3
        FluidTank smallFull = new FluidTank(200);
        smallFull.setFluid(new FluidStack(FluidRegistry.WATER, 200));
        tiles.put(p2Pos.south(), tankTile(smallFull));
        t1.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        t3.setFluid(null);
        for (int t = 0; t < 20; t++) {
            p1.update();
            p2.update();
            p3.update();
        }
        assertEquals(200, smallFull.getFluidAmount());
        assertEquals(500, t1.getFluidAmount());
        assertEquals(500, t3.getFluidAmount());
    }

    @Test
    public void restrictorGatesFlowByRedstoneAndRouterDirectsOutputOnly() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        final boolean[] powered = {false};
        Mockito.when(world.isBlockPowered(Mockito.any(BlockPos.class))).thenAnswer(inv -> powered[0]);

        BlockPos rPos = new BlockPos(1, 64, 0);
        FluidPipeBlock restrictorBlock = FluidPipeBlock.restrictor();
        IBlockState unpoweredState = restrictorBlock.getDefaultState().withProperty(FluidPipeBlock.POWERED, false);
        FluidPipeTile restrictor = attach(new FluidPipeTile(FluidPipeBlock.Kind.RESTRICTOR), world, rPos, unpoweredState);
        tiles.put(rPos, restrictor);

        FluidTank src = new FluidTank(4000);
        src.setCanFill(false);
        src.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        FluidTank dst = new FluidTank(4000);
        dst.setCanDrain(false);
        tiles.put(rPos.west(), tankTile(src));
        tiles.put(rPos.east(), tankTile(dst));

        // Unpowered restrictor blocks auto-pull and external fill
        assertFalse(restrictor.allowsInputFrom(EnumFacing.WEST));
        for (int t = 0; t < 10; t++) restrictor.update();
        assertEquals(1000, src.getFluidAmount());
        assertEquals(0, dst.getFluidAmount());
        assertEquals(0, restrictor.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.WEST)
                .fill(new FluidStack(FluidRegistry.WATER, 100), true));

        // neighborChanged updates powered state and blockstate; powered restrictor allows transfer
        powered[0] = true;
        restrictorBlock.neighborChanged(unpoweredState, world, rPos, Blocks.REDSTONE_BLOCK, rPos.north());
        assertTrue(restrictor.powered);
        Mockito.verify(world).setBlockState(rPos,
                restrictorBlock.getDefaultState().withProperty(FluidPipeBlock.POWERED, true), 3);
        Mockito.when(world.getBlockState(rPos)).thenReturn(
                restrictorBlock.getDefaultState().withProperty(FluidPipeBlock.POWERED, true));
        int pulse = ManagerConfig.fluidPipeTransferMb;
        src.setFluid(new FluidStack(FluidRegistry.WATER, pulse * 2));
        for (int t = 0; t < 5; t++) restrictor.update();
        assertEquals(pulse, src.getFluidAmount());
        assertEquals(pulse, dst.getFluidAmount());

        // Check Valve with outputSide = EAST refuses input from EAST and pushes only to EAST (even when dst > src)
        BlockPos checkPos = new BlockPos(10, 64, 10);
        FluidPipeBlock checkBlock = FluidPipeBlock.check();
        IBlockState checkState = checkBlock.getDefaultState().withProperty(FluidPipeBlock.FACING, EnumFacing.EAST);
        FluidPipeTile checkValve = attach(new FluidPipeTile(FluidPipeBlock.Kind.CHECK), world, checkPos, checkState);
        tiles.put(checkPos, checkValve);

        assertFalse(checkValve.allowsInputFrom(EnumFacing.EAST));
        assertTrue(checkValve.allowsInputFrom(EnumFacing.WEST));
        FluidTank rSrc = new FluidTank(4000);
        rSrc.setFluid(new FluidStack(FluidRegistry.WATER, 500));
        FluidTank rEastDst = new FluidTank(4000);
        rEastDst.setFluid(new FluidStack(FluidRegistry.WATER, 600));
        FluidTank rSouthDst = new FluidTank(4000);
        rSouthDst.setCanDrain(false);
        tiles.put(checkPos.west(), tankTile(rSrc));
        tiles.put(checkPos.east(), tankTile(rEastDst));
        tiles.put(checkPos.south(), tankTile(rSouthDst));

        for (int t = 0; t < 5; t++) checkValve.update();
        assertEquals(0, rSrc.getFluidAmount());
        assertEquals(1100, rEastDst.getFluidAmount());
        assertEquals("Check valve must not push to non-output faces", 0, rSouthDst.getFluidAmount());
    }

    @Test
    public void fluidPipeRespectsIndustrialTankRedstoneValveAndReservoirReserve() throws Exception {
        // 1. IndustrialTank redstone valve: HIGH mode blocks OUTPUT pipe pull when unpowered, INPUT pipe still fills
        Map<BlockPos, TileEntity> tankTiles = new HashMap<>();
        World tankWorld = mockWorld(tankTiles, false);
        final boolean[] tankPowered = {false};
        Mockito.when(tankWorld.isBlockPowered(Mockito.any(BlockPos.class))).thenAnswer(inv -> tankPowered[0]);
        Map<BlockPos, IBlockState> tankStates = new HashMap<>();
        Mockito.when(tankWorld.getBlockState(Mockito.any(BlockPos.class))).thenAnswer(inv ->
                tankStates.getOrDefault(inv.getArguments()[0], Blocks.AIR.getDefaultState()));

        BlockPos tankCenter = new BlockPos(0, 64, 0);
        BlockPos tankCtrlPos = tankCenter.north().up();
        IndustrialTankTile tankCtrl = new IndustrialTankTile();
        tankCtrl.setWorld(tankWorld);
        tankCtrl.setPos(tankCtrlPos);
        tankTiles.put(tankCtrlPos, tankCtrl);
        tankStates.put(tankCtrlPos, CropManager.FLUID_TANK.getDefaultState().withProperty(IndustrialTankBlock.FACING, EnumFacing.NORTH));
        for (int y = 0; y < IndustrialTankTile.FIXED_HEIGHT; y++) {
            boolean cap = y == 0 || y == IndustrialTankTile.FIXED_HEIGHT - 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!cap && dx == 0 && dz == 0) continue;
                    BlockPos p = new BlockPos(tankCenter.getX() + dx, tankCenter.getY() + y, tankCenter.getZ() + dz);
                    if (!p.equals(tankCtrlPos)) {
                        StorageCasingTile ct = new StorageCasingTile();
                        ct.setWorld(tankWorld);
                        ct.setPos(p);
                        tankTiles.put(p, ct);
                        tankStates.put(p, CropManager.FLUID_TANK_CASING.getDefaultState());
                    }
                }
            }
        }
        tankCtrl.tryForm();
        assertTrue(tankCtrl.formed);

        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        player.world = tankWorld;
        Mockito.when(player.getDistanceSq(tankCtrlPos)).thenReturn(4.0);
        assertTrue(tankCtrl.control(1, player)); // redstoneMode = 1 (HIGH)
        tankCtrl.tank.fill(new FluidStack(FluidRegistry.WATER, 5000), true);

        // INPUT pipe pushing into top UP casing + OUTPUT pipe pulling from bottom DOWN casing
        BlockPos inPipePos = tankCenter.up(5);
        BlockPos inSrcPos = inPipePos.up();
        FluidTank inSrc = new FluidTank(10000);
        inSrc.setCanFill(false);
        inSrc.setFluid(new FluidStack(FluidRegistry.WATER, 2000));
        tankTiles.put(inSrcPos, tankTile(inSrc));
        FluidPipeTile inPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), tankWorld, inPipePos, CropManager.FLUID_PIPE.getDefaultState());
        tankTiles.put(inPipePos, inPipe);
        tankStates.put(inPipePos, CropManager.FLUID_PIPE.getDefaultState());

        BlockPos outPipePos = tankCenter.down();
        BlockPos outDstPos = outPipePos.down();
        FluidTank outDst = new FluidTank(10000);
        outDst.setCanDrain(false);
        tankTiles.put(outDstPos, tankTile(outDst));
        FluidPipeTile outPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), tankWorld, outPipePos, CropManager.FLUID_PIPE.getDefaultState());
        tankTiles.put(outPipePos, outPipe);
        tankStates.put(outPipePos, CropManager.FLUID_PIPE.getDefaultState());

        int pulse = ManagerConfig.fluidPipeTransferMb;
        // Unpowered: OUTPUT pipe cannot drain tank, while INPUT pipe fills one pulse
        for (int t = 0; t < 5; t++) {
            outPipe.update();
            inPipe.update();
        }
        assertEquals(0, outDst.getFluidAmount());
        assertEquals(5000 + pulse, tankCtrl.tank.getFluidAmount());

        // Powered: OUTPUT pipe drains one pulse per 5-tick cycle
        tankPowered[0] = true;
        for (int t = 0; t < 5; t++) outPipe.update();
        assertEquals(pulse, outDst.getFluidAmount());
        assertEquals(5000, tankCtrl.tank.getFluidAmount());

        // 2. AgriculturalReservoir RESERVE (25%, 50%, 75%) stops OUTPUT pipe at 8000 / 16000 / 24000 mB while INPUT pipe stays open
        Map<BlockPos, TileEntity> resTiles = new HashMap<>();
        World resWorld = mockWorld(resTiles, false);
        Map<BlockPos, IBlockState> resStates = new HashMap<>();
        Mockito.when(resWorld.getBlockState(Mockito.any(BlockPos.class))).thenAnswer(inv ->
                resStates.getOrDefault(inv.getArguments()[0], Blocks.AIR.getDefaultState()));

        BlockPos resCenter = new BlockPos(0, 64, 0);
        BlockPos resCtrlPos = resCenter.north().up();
        AgriculturalReservoirTile resCtrl = new AgriculturalReservoirTile();
        resCtrl.setWorld(resWorld);
        resCtrl.setPos(resCtrlPos);
        resTiles.put(resCtrlPos, resCtrl);
        resStates.put(resCtrlPos, CropManager.AGRICULTURAL_RESERVOIR.getDefaultState()
                .withProperty(AgriculturalReservoirBlock.FACING, EnumFacing.NORTH));
        for (int y = 0; y < AgriculturalReservoirTile.FIXED_HEIGHT; y++) {
            boolean cap = y == 0 || y == AgriculturalReservoirTile.FIXED_HEIGHT - 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!cap && dx == 0 && dz == 0) continue;
                    BlockPos p = new BlockPos(resCenter.getX() + dx, resCenter.getY() + y, resCenter.getZ() + dz);
                    if (!p.equals(resCtrlPos)) {
                        ReservoirCasingTile ct = new ReservoirCasingTile();
                        ct.setWorld(resWorld);
                        ct.setPos(p);
                        resTiles.put(p, ct);
                        resStates.put(p, CropManager.RESERVOIR_CASING.getDefaultState());
                    }
                }
            }
        }
        resCtrl.tryForm();
        assertTrue(resCtrl.formed);

        EntityPlayer resPlayer = Mockito.mock(EntityPlayer.class);
        resPlayer.world = resWorld;
        Mockito.when(resPlayer.getDistanceSq(resCtrlPos)).thenReturn(4.0);
        resCtrl.inventory.setStackInSlot(AgriculturalReservoirTile.FIRST_MODULE_SLOT,
                new ItemStack(CropManager.RESERVOIR_RESERVE, 1));

        BlockPos resOutPipePos = resCenter.south().up().south();
        BlockPos resOutDstPos = resOutPipePos.south();
        FluidTank resOutDst = new FluidTank(64000);
        resOutDst.setCanDrain(false);
        resTiles.put(resOutDstPos, tankTile(resOutDst));
        FluidPipeTile resOutPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), resWorld, resOutPipePos, CropManager.FLUID_PIPE.getDefaultState());
        resTiles.put(resOutPipePos, resOutPipe);
        resStates.put(resOutPipePos, CropManager.FLUID_PIPE.getDefaultState());

        BlockPos resInPipePos = resCenter.north().up(2).north();
        BlockPos resInSrcPos = resInPipePos.north();
        FluidTank resInSrc = new FluidTank(64000);
        resInSrc.setCanFill(false);
        resInSrc.setFluid(new FluidStack(FluidRegistry.WATER, 4000));
        resTiles.put(resInSrcPos, tankTile(resInSrc));
        FluidPipeTile resInPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), resWorld, resInPipePos, CropManager.FLUID_PIPE.getDefaultState());
        resTiles.put(resInPipePos, resInPipe);
        resStates.put(resInPipePos, CropManager.FLUID_PIPE.getDefaultState());

        int[] expectedReserves = {16000, 32000, 48000};
        for (int step = 1; step <= 3; step++) {
            assertTrue(resCtrl.control(40, resPlayer));
            resCtrl.water.setFluid(new FluidStack(FluidRegistry.WATER, 60000));
            resOutDst.setFluid(null);
            for (int t = 0; t < 500; t++) resOutPipe.update();
            assertEquals(expectedReserves[step - 1], resCtrl.water.getFluidAmount());
            assertEquals(60000 - expectedReserves[step - 1], resOutDst.getFluidAmount());

            // INPUT pipe remains unrestricted even at reserve threshold
            for (int t = 0; t < 5; t++) resInPipe.update();
            assertEquals(expectedReserves[step - 1] + pulse, resCtrl.water.getFluidAmount());
        }
    }

    @Test
    public void valveInvertRouterPerFluidAdvancedFourChannelOverflowCheckAndWrenchLockWork() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);

        // 1. Valve normal & inverted redstone modes
        BlockPos vPos = new BlockPos(0, 64, 0);
        FluidPipeTile valve = attach(new FluidPipeTile(FluidPipeBlock.Kind.RESTRICTOR), world, vPos, CropManager.FLUID_PIPE_VALVE.getDefaultState());
        tiles.put(vPos, valve);
        Mockito.when(world.isBlockPowered(vPos)).thenReturn(false);
        assertFalse(valve.isOpen());
        valve.valveInverted = true;
        assertTrue(valve.isOpen());
        Mockito.when(world.isBlockPowered(vPos)).thenReturn(true);
        assertFalse(valve.isOpen());

        // 2. Wrench face disconnect lock blocks connection & capability on that side
        BlockPos aPos = new BlockPos(5, 64, 0);
        BlockPos bPos = new BlockPos(6, 64, 0);
        FluidPipeTile pipeA = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, aPos, CropManager.FLUID_PIPE.getDefaultState());
        FluidPipeTile pipeB = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, bPos, CropManager.FLUID_PIPE.getDefaultState());
        tiles.put(aPos, pipeA);
        tiles.put(bPos, pipeB);
        assertTrue(FluidPipeBlock.canConnectFluid(world, aPos, EnumFacing.EAST));
        assertTrue(pipeA.toggleDisconnected(EnumFacing.EAST));
        assertFalse(FluidPipeBlock.canConnectFluid(world, aPos, EnumFacing.EAST));
        assertFalse(pipeA.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.EAST));
        assertTrue(pipeA.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.WEST));

        // 3. Router per-fluid filtering routes Water to EAST and Lava to WEST
        BlockPos rPos = new BlockPos(10, 64, 0);
        FluidPipeTile router = attach(new FluidPipeTile(FluidPipeBlock.Kind.ROUTER), world, rPos, CropManager.FLUID_PIPE_ROUTER.getDefaultState());
        router.setRouterFilter(EnumFacing.EAST, new FluidStack(FluidRegistry.WATER, 1));
        router.setRouterFilter(EnumFacing.WEST, new FluidStack(FluidRegistry.LAVA, 1));
        FluidTank eastTank = new FluidTank(4000);
        FluidTank westTank = new FluidTank(4000);
        tiles.put(rPos, router);
        tiles.put(rPos.east(), tankTile(eastTank));
        tiles.put(rPos.west(), tankTile(westTank));
        IFluidHandler rIn = router.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        assertEquals(500, rIn.fill(new FluidStack(FluidRegistry.WATER, 500), true));
        assertEquals(300, rIn.fill(new FluidStack(FluidRegistry.LAVA, 300), true));
        assertEquals(500, eastTank.getFluidAmount());
        assertEquals(300, westTank.getFluidAmount());

        // 4. Advanced Fluid Pipe transfers multiple distinct fluids in parallel at 4x rate
        BlockPos advPos = new BlockPos(20, 64, 0);
        FluidPipeTile adv = attach(new FluidPipeTile(FluidPipeBlock.Kind.ADVANCED), world, advPos, CropManager.ADVANCED_FLUID_PIPE.getDefaultState());
        FluidTank srcWater = new FluidTank(new FluidStack(FluidRegistry.WATER, 5000), 5000);
        srcWater.setCanFill(false);
        FluidTank srcLava = new FluidTank(new FluidStack(FluidRegistry.LAVA, 5000), 5000);
        srcLava.setCanFill(false);
        FluidTank dstWater = new FluidTank(5000) {
            @Override public boolean canFillFluidType(FluidStack f) { return f != null && f.getFluid() == FluidRegistry.WATER; }
        };
        dstWater.setCanDrain(false);
        FluidTank dstLava = new FluidTank(5000) {
            @Override public boolean canFillFluidType(FluidStack f) { return f != null && f.getFluid() == FluidRegistry.LAVA; }
        };
        dstLava.setCanDrain(false);
        tiles.put(advPos, adv);
        tiles.put(advPos.north(), tankTile(srcWater));
        tiles.put(advPos.south(), tankTile(srcLava));
        tiles.put(advPos.east(), tankTile(dstWater));
        tiles.put(advPos.west(), tankTile(dstLava));
        for (int t = 0; t < 5; t++) adv.update();
        int expectedAdv = ManagerConfig.fluidPipeTransferMb * FluidPipeTile.ADVANCED_CHANNELS;
        assertEquals(expectedAdv, dstWater.getFluidAmount());
        assertEquals(expectedAdv, dstLava.getFluidAmount());

        // 5. Overflow pipe voids ONLY excess when normal tanks are full
        BlockPos ovPipePos = new BlockPos(30, 64, 0);
        BlockPos ovDrainPos = new BlockPos(31, 64, 0);
        FluidPipeTile ovPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PIPE), world, ovPipePos, CropManager.FLUID_PIPE.getDefaultState());
        FluidPipeTile ovDrain = attach(new FluidPipeTile(FluidPipeBlock.Kind.OVERFLOW), world, ovDrainPos, CropManager.FLUID_PIPE_OVERFLOW.getDefaultState());
        FluidTank smallTank = new FluidTank(100);
        tiles.put(ovPipePos, ovPipe);
        tiles.put(ovDrainPos, ovDrain);
        tiles.put(ovPipePos.west(), tankTile(smallTank));
        IFluidHandler ovIn = ovPipe.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        assertEquals(250, ovIn.fill(new FluidStack(FluidRegistry.WATER, 250), true));
        assertEquals(100, smallTank.getFluidAmount()); // 100 saved, 150 excess voided

        // 6. Check Valve allows one-way only and blocks reverse input
        BlockPos chkPos = new BlockPos(40, 64, 0);
        FluidPipeTile check = attach(new FluidPipeTile(FluidPipeBlock.Kind.CHECK), world, chkPos,
                CropManager.FLUID_PIPE_CHECK.getDefaultState().withProperty(FluidPipeBlock.FACING, EnumFacing.EAST));
        tiles.put(chkPos, check);
        assertFalse(check.allowsInputFrom(EnumFacing.EAST));
        assertTrue(check.allowsInputFrom(EnumFacing.WEST));

        // 7. NBT round-trip preserves disconnectedMask, valveInverted, and routerFilters
        NBTTagCompound saved = router.writeToNBT(new NBTTagCompound());
        saved.setInteger("DisconnectedMask", 1 << EnumFacing.NORTH.getIndex());
        saved.setBoolean("ValveInverted", true);
        FluidPipeTile restored = new FluidPipeTile();
        restored.readFromNBT(saved);
        assertTrue(restored.isDisconnected(EnumFacing.NORTH));
        assertTrue(restored.valveInverted);
        assertNotNull(restored.routerFilter(EnumFacing.EAST));
        assertEquals(FluidRegistry.WATER, restored.routerFilter(EnumFacing.EAST).getFluid());
    }

    @Test
    public void routerControlAcceptsFluidContainerAndSyncsGuiState() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        BlockPos rPos = new BlockPos(50, 64, 0);
        FluidPipeTile router = attach(new FluidPipeTile(FluidPipeBlock.Kind.ROUTER), world, rPos,
                CropManager.FLUID_PIPE_ROUTER.getDefaultState());
        tiles.put(rPos, router);

        net.minecraft.entity.player.EntityPlayer player = Mockito.mock(net.minecraft.entity.player.EntityPlayer.class);
        net.minecraft.entity.player.InventoryPlayer inv = new net.minecraft.entity.player.InventoryPlayer(player);
        player.inventory = inv;
        player.world = world;
        Mockito.when(player.isSpectator()).thenReturn(false);
        Mockito.when(player.isEntityAlive()).thenReturn(true);
        Mockito.when(player.getDistanceSq(Mockito.any(BlockPos.class))).thenReturn(1.0);
        Mockito.when(player.getHeldItemMainhand()).thenReturn(new net.minecraft.item.ItemStack(net.minecraft.init.Items.WATER_BUCKET));
        Mockito.when(player.getHeldItemOffhand()).thenReturn(net.minecraft.item.ItemStack.EMPTY);

        // Left-click (action = face index) sets filter from held fluid container
        assertTrue(router.control(EnumFacing.NORTH.getIndex(), player));
        assertNotNull(router.routerFilter(EnumFacing.NORTH));
        assertEquals(FluidRegistry.WATER, router.routerFilter(EnumFacing.NORTH).getFluid());

        // Left-click with empty container does not clear existing filter
        Mockito.when(player.getHeldItemMainhand()).thenReturn(net.minecraft.item.ItemStack.EMPTY);
        assertTrue(router.control(EnumFacing.NORTH.getIndex(), player));
        assertNotNull(router.routerFilter(EnumFacing.NORTH));

        // GUI state round-trip preserves cardinal filters
        FluidPipeTile clientRouter = new FluidPipeTile(FluidPipeBlock.Kind.ROUTER);
        clientRouter.acceptGuiState(router.guiState());
        assertNotNull(clientRouter.routerFilter(EnumFacing.NORTH));
        assertEquals(FluidRegistry.WATER, clientRouter.routerFilter(EnumFacing.NORTH).getFluid());

        // Right-click (action = 10 + face index) clears filter
        assertTrue(router.control(10 + EnumFacing.NORTH.getIndex(), player));
        assertNull(router.routerFilter(EnumFacing.NORTH));
    }

    @Test
    public void wrenchTargetFaceAndToolDetection() {
        // Clicking the bottom arm of a pipe targets DOWN even if raytrace hit the SOUTH side
        assertEquals(EnumFacing.DOWN, FluidPipeBlock.targetFaceForWrench(EnumFacing.SOUTH, 0.5F, 0.1F, 0.5F));
        assertEquals(EnumFacing.UP, FluidPipeBlock.targetFaceForWrench(EnumFacing.SOUTH, 0.5F, 0.9F, 0.5F));
        assertEquals(EnumFacing.NORTH, FluidPipeBlock.targetFaceForWrench(EnumFacing.UP, 0.5F, 0.5F, 0.1F));
        assertEquals(EnumFacing.SOUTH, FluidPipeBlock.targetFaceForWrench(EnumFacing.UP, 0.5F, 0.5F, 0.9F));
        assertEquals(EnumFacing.WEST, FluidPipeBlock.targetFaceForWrench(EnumFacing.UP, 0.1F, 0.5F, 0.5F));
        assertEquals(EnumFacing.EAST, FluidPipeBlock.targetFaceForWrench(EnumFacing.UP, 0.9F, 0.5F, 0.5F));
        // Clicking the center hub uses the hit block face
        assertEquals(EnumFacing.SOUTH, FluidPipeBlock.targetFaceForWrench(EnumFacing.SOUTH, 0.5F, 0.5F, 0.5F));

        net.minecraft.item.Item wrenchItem = new net.minecraft.item.Item().setRegistryName("test", "omniwand");
        assertTrue(FluidPipeBlock.isWrench(new net.minecraft.item.ItemStack(wrenchItem)));
        net.minecraft.item.Item nonWrench = new net.minecraft.item.Item().setRegistryName("test", "stick");
        assertFalse(FluidPipeBlock.isWrench(new net.minecraft.item.ItemStack(nonWrench)));
    }

    static World mockWorld(Map<BlockPos, TileEntity> tiles, boolean remote) throws Exception {
        World world = Mockito.mock(World.class);
        Field rf = World.class.getDeclaredField("isRemote");
        rf.setAccessible(true);
        rf.set(world, remote);
        Mockito.when(world.getHeight()).thenReturn(256);
        Mockito.when(world.isBlockLoaded(Mockito.any(BlockPos.class), Mockito.eq(false))).thenAnswer(inv -> {
            BlockPos p = (BlockPos) inv.getArguments()[0];
            return p != null && p.getY() >= 0 && p.getY() < 256;
        });
        Mockito.when(world.getTileEntity(Mockito.any(BlockPos.class))).thenAnswer(inv -> tiles.get(inv.getArguments()[0]));
        return world;
    }

    static <T extends TileEntity> T attach(T tile, World world, BlockPos pos, IBlockState state) {
        tile.setWorld(world);
        tile.setPos(pos);
        Mockito.when(world.getBlockState(pos)).thenReturn(state);
        return tile;
    }

    static TileEntity tankTile(final FluidTank tank) {
        return new TileEntity() {
            @Override
            public boolean hasCapability(Capability<?> cap, EnumFacing facing) {
                return cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(cap, facing);
            }
            @Override
            public <T> T getCapability(Capability<T> cap, EnumFacing facing) {
                if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
                    return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(tank);
                }
                return super.getCapability(cap, facing);
            }
        };
    }
}
