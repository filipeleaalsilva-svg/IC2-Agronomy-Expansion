package br.cropmanager;

import ic2.core.crop.TileEntityCrop;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Headless Archetype B unit tests for {@link HangingSprinklerTile} and
 * {@link OverheadIrrigationPipeTile}.
 */
public final class HangingSprinklerTest {
    private static final BlockPos ORIGIN = new BlockPos(20, 68, 20);

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
        TestCapabilityHelper.ensureFluidCapabilities();
        if (TileEntity.getKey(HangingSprinklerTile.class) == null) {
            TileEntity.register("cropmanager:hanging_sprinkler", HangingSprinklerTile.class);
        }
        if (TileEntity.getKey(OverheadIrrigationPipeTile.class) == null) {
            TileEntity.register("cropmanager:overhead_irrigation_pipe", OverheadIrrigationPipeTile.class);
        }
    }

    private static World mockWorld(Map<BlockPos, IBlockState> blocks, Map<BlockPos, TileEntity> tiles,
                                   boolean loaded) throws Exception {
        World world = mock(World.class);
        Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(world, false);
        when(world.getHeight()).thenReturn(256);
        when(world.isBlockLoaded(any(BlockPos.class))).thenReturn(loaded);
        when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv -> {
            BlockPos p = inv.getArgument(0);
            return blocks.getOrDefault(p, Blocks.AIR.getDefaultState());
        });
        when(world.setBlockState(any(BlockPos.class), any(IBlockState.class), org.mockito.ArgumentMatchers.anyInt()))
                .thenAnswer(inv -> {
                    BlockPos p = inv.getArgument(0);
                    IBlockState st = inv.getArgument(1);
                    blocks.put(p, st);
                    return true;
                });
        when(world.getTileEntity(any(BlockPos.class))).thenAnswer(inv -> tiles.get(inv.getArgument(0)));
        return world;
    }

    @Test
    public void directionalAreaShiftsThreeBlocksForwardInAllFacings() {
        assertEquals(ORIGIN.north(3), HangingSprinklerTile.areaCenter(ORIGIN, EnumFacing.NORTH));
        assertEquals(ORIGIN.east(3), HangingSprinklerTile.areaCenter(ORIGIN, EnumFacing.EAST));
        assertEquals(ORIGIN.south(3), HangingSprinklerTile.areaCenter(ORIGIN, EnumFacing.SOUTH));
        assertEquals(ORIGIN.west(3), HangingSprinklerTile.areaCenter(ORIGIN, EnumFacing.WEST));
    }

    @Test
    public void irrigatesFarmlandAndCropsInsideDirectional9x9AndSkipsOutside() throws Exception {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(blocks, tiles, true);

        HangingSprinklerTile sprinkler = new HangingSprinklerTile();
        sprinkler.setWorld(world);
        sprinkler.setPos(ORIGIN);
        sprinkler.getTank().fill(new FluidStack(FluidRegistry.WATER, 2000), true);

        // Facing EAST -> center is (23, 68, 20), 9x9 covers x=[19..27], z=[16..24], y=[64..68]
        BlockPos insideDry = new BlockPos(27, 65, 24);
        BlockPos outsideDry = new BlockPos(28, 65, 24);
        blocks.put(insideDry, Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0));
        blocks.put(outsideDry, Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0));

        TileEntityCrop cropInside = mock(TileEntityCrop.class);
        int[] cropWater = {0};
        when(cropInside.getStorageWater()).thenAnswer(inv -> cropWater[0]);
        org.mockito.Mockito.doAnswer(inv -> { cropWater[0] = inv.getArgument(0); return null; })
                .when(cropInside).setStorageWater(org.mockito.ArgumentMatchers.anyInt());
        tiles.put(new BlockPos(23, 66, 20), cropInside);

        int spent = sprinkler.irrigateArea(world, ORIGIN, EnumFacing.EAST);

        assertEquals(HangingSprinklerTile.COST_FARMLAND_MB + HangingSprinklerTile.COST_CROP_MB, spent);
        assertEquals(7, blocks.get(insideDry).getValue(BlockFarmland.MOISTURE).intValue());
        assertEquals(0, blocks.get(outsideDry).getValue(BlockFarmland.MOISTURE).intValue());
        assertTrue("IC2 crop inside directional zone should receive water", cropWater[0] > 0);
    }

    @Test
    public void redstoneModesAndWaterTankFilter() {
        HangingSprinklerTile sprinkler = new HangingSprinklerTile();
        assertEquals(0, sprinkler.getTank().fill(new FluidStack(FluidRegistry.LAVA, 1000), true));
        assertFalse("Empty tank should stay inactive", sprinkler.isActive(false));

        sprinkler.getTank().fill(new FluidStack(FluidRegistry.WATER, 1000), true);
        // Default mode 2: active when unpowered, paused when powered
        assertTrue(sprinkler.isActive(false));
        assertFalse(sprinkler.isActive(true));

        // Mode 0: always active regardless of redstone
        assertEquals(0, sprinkler.cycleRedstoneMode());
        assertTrue(sprinkler.isActive(false));
        assertTrue(sprinkler.isActive(true));

        // Mode 1: requires redstone signal
        assertEquals(1, sprinkler.cycleRedstoneMode());
        assertFalse(sprinkler.isActive(false));
        assertTrue(sprinkler.isActive(true));
    }

    @Test
    public void skipsUnloadedChunksAndClampsLowY() throws Exception {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World unloadedWorld = mockWorld(blocks, tiles, false);

        BlockPos lowPos = new BlockPos(0, 2, 0);
        HangingSprinklerTile sprinkler = new HangingSprinklerTile();
        sprinkler.setWorld(unloadedWorld);
        sprinkler.setPos(lowPos);
        sprinkler.getTank().fill(new FluidStack(FluidRegistry.WATER, 500), true);

        blocks.put(new BlockPos(0, 1, -3), Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0));
        assertEquals(0, sprinkler.irrigateArea(unloadedWorld, lowPos, EnumFacing.NORTH));
        assertEquals(500, sprinkler.getWaterAmount());
    }

    @Test
    public void overheadPipeDistributesWaterToConnectedPipeAndHangingSprinkler() throws Exception {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(blocks, tiles, true);

        OverheadIrrigationPipeTile pipeA = new OverheadIrrigationPipeTile();
        pipeA.setWorld(world);
        pipeA.setPos(ORIGIN);
        pipeA.getTank().fill(new FluidStack(FluidRegistry.WATER, 800), true);

        OverheadIrrigationPipeTile pipeB = new OverheadIrrigationPipeTile();
        pipeB.setWorld(world);
        pipeB.setPos(ORIGIN.east());

        HangingSprinklerTile sprinkler = new HangingSprinklerTile();
        sprinkler.setWorld(world);
        sprinkler.setPos(ORIGIN.down());

        tiles.put(ORIGIN, pipeA);
        tiles.put(ORIGIN.east(), pipeB);
        tiles.put(ORIGIN.down(), sprinkler);

        pipeA.distributeWater();

        assertTrue("Pipe should push water into connected hanging sprinkler", sprinkler.getWaterAmount() > 0);
        assertTrue("Pipe should equalize water with neighbor rail", pipeB.getWaterAmount() > 0);
        assertEquals(800, pipeA.getWaterAmount() + pipeB.getWaterAmount() + sprinkler.getWaterAmount());
    }

    @Test
    public void capabilitiesAndNbtPersistenceRoundTrip() {
        HangingSprinklerTile sprinkler = new HangingSprinklerTile();
        sprinkler.getTank().fill(new FluidStack(FluidRegistry.WATER, 3450), true);
        assertEquals(0, sprinkler.cycleRedstoneMode());
        assertEquals(1, sprinkler.cycleRedstoneMode());

        assertFalse("Toggling ACTIVE property must preserve TileEntity",
                sprinkler.shouldRefresh(null, ORIGIN,
                        CropManager.HANGING_SPRINKLER.getDefaultState(),
                        CropManager.HANGING_SPRINKLER.getDefaultState().withProperty(HangingSprinklerBlock.ACTIVE, true)));

        assertTrue(sprinkler.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null));
        for (EnumFacing face : EnumFacing.VALUES) {
            IFluidHandler handler = sprinkler.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face);
            assertNotNull(handler);
        }

        NBTTagCompound tag = sprinkler.writeToNBT(new NBTTagCompound());
        HangingSprinklerTile restored = new HangingSprinklerTile();
        restored.readFromNBT(tag);
        assertEquals(3450, restored.getWaterAmount());
        assertEquals(1, restored.getRedstoneMode());

        OverheadIrrigationPipeTile pipe = new OverheadIrrigationPipeTile();
        pipe.getTank().fill(new FluidStack(FluidRegistry.WATER, 620), true);
        assertTrue(pipe.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null));
        NBTTagCompound pipeTag = pipe.writeToNBT(new NBTTagCompound());
        OverheadIrrigationPipeTile restoredPipe = new OverheadIrrigationPipeTile();
        restoredPipe.readFromNBT(pipeTag);
        assertEquals(620, restoredPipe.getWaterAmount());
    }

    @Test
    public void clientSideUpdateDoesNothingAndPipeRejectsNonWater() throws Exception {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World clientWorld = mockWorld(blocks, tiles, true);
        Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(clientWorld, true);

        HangingSprinklerTile sprinkler = new HangingSprinklerTile();
        sprinkler.setWorld(clientWorld);
        sprinkler.setPos(ORIGIN);
        sprinkler.getTank().fill(new FluidStack(FluidRegistry.WATER, 1000), true);
        blocks.put(ORIGIN, CropManager.HANGING_SPRINKLER.getDefaultState());
        blocks.put(ORIGIN.north(3).down(), Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0));

        for (int i = 0; i < 40; i++) sprinkler.update();
        assertEquals("Client-side sprinkler update must not drain water", 1000, sprinkler.getWaterAmount());
        assertEquals("Client-side sprinkler update must not hydrate farmland",
                0, blocks.get(ORIGIN.north(3).down()).getValue(BlockFarmland.MOISTURE).intValue());

        OverheadIrrigationPipeTile pipe = new OverheadIrrigationPipeTile();
        pipe.setWorld(clientWorld);
        pipe.setPos(ORIGIN.up());
        assertEquals("Overhead pipe must reject non-water fluids",
                0, pipe.getTank().fill(new FluidStack(FluidRegistry.LAVA, 500), true));
        pipe.getTank().fill(new FluidStack(FluidRegistry.WATER, 500), true);
        tiles.put(ORIGIN, sprinkler);
        for (int i = 0; i < 10; i++) pipe.update();
        assertEquals("Client-side pipe update must not transfer water", 500, pipe.getWaterAmount());
    }
}
