package br.cropmanager;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Archetype B placement, connected surfaces and tile persistence for the signal wire. */
public final class SurfaceRedstoneWireTest {
    private static final BlockPos ORIGIN = new BlockPos(0, 64, 0);

    @BeforeClass public static void bootstrap() {
        Bootstrap.register();
        if (TileEntity.getKey(SurfaceRedstoneWireTile.class) == null)
            TileEntity.register("cropmanager:surface_redstone_wire", SurfaceRedstoneWireTile.class);
    }

    private static final class Circuit {
        final World world = mock(World.class);
        final Map<BlockPos, IBlockState> blocks = new HashMap<>();
        final Map<BlockPos, SurfaceRedstoneWireTile> tiles = new HashMap<>();
        final BlockPos floor = ORIGIN.up(3);
        final BlockPos wallTop = ORIGIN.east().up(2);
        final BlockPos wallMiddle = ORIGIN.east().up();
        final BlockPos wallBottom = ORIGIN.east();
        final BlockPos ceiling = ORIGIN.down();

        Circuit() {
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(call ->
                    blocks.getOrDefault(call.getArgument(0), Blocks.AIR.getDefaultState()));
            when(world.isSideSolid(any(BlockPos.class), any(EnumFacing.class), eq(false))).thenAnswer(call ->
                    world.getBlockState(call.getArgument(0)).isFullCube());
            when(world.getTileEntity(any(BlockPos.class))).thenAnswer(call -> tiles.get(call.getArgument(0)));
            for (int y = 0; y < 3; y++) blocks.put(ORIGIN.up(y), Blocks.STONE.getDefaultState());
            place(floor, EnumFacing.DOWN);
            place(wallTop, EnumFacing.WEST);
            place(wallMiddle, EnumFacing.WEST);
            place(wallBottom, EnumFacing.WEST);
            place(ceiling, EnumFacing.UP);
        }

        void place(BlockPos pos, EnumFacing support) {
            blocks.put(pos, CropManager.SURFACE_REDSTONE_WIRE.getDefaultState().withProperty(SurfaceRedstoneWireBlock.SUPPORT, support));
            SurfaceRedstoneWireTile tile = new SurfaceRedstoneWireTile();
            tile.setWorld(world);
            tile.setPos(pos);
            tiles.put(pos, tile);
        }

        boolean connected(BlockPos from, EnumFacing support, BlockPos to) {
            return CropManager.SURFACE_REDSTONE_WIRE.connections(world, from, support).contains(to);
        }
    }

    @Test public void connectsSupportedFloorWallAndCeilingAcrossExposedOuterCorners() {
        Circuit circuit = new Circuit();
        assertTrue(circuit.connected(circuit.floor, EnumFacing.DOWN, circuit.wallTop));
        assertTrue(circuit.connected(circuit.wallTop, EnumFacing.WEST, circuit.floor));
        assertTrue(circuit.connected(circuit.wallTop, EnumFacing.WEST, circuit.wallMiddle));
        assertTrue(circuit.connected(circuit.wallBottom, EnumFacing.WEST, circuit.ceiling));
        assertTrue(circuit.connected(circuit.ceiling, EnumFacing.UP, circuit.wallBottom));
        circuit.blocks.put(circuit.floor.east(), Blocks.STONE.getDefaultState());
        assertFalse(circuit.connected(circuit.floor, EnumFacing.DOWN, circuit.wallTop));
        assertFalse(circuit.connected(circuit.wallTop, EnumFacing.WEST, circuit.floor));
    }

    @Test public void connectionSearchSkipsUnloadedCornerAndNeighborCells() {
        Circuit circuit = new Circuit();
        for (BlockPos unloaded : Arrays.asList(circuit.floor.east(), circuit.wallTop)) {
            when(circuit.world.isBlockLoaded(unloaded, false)).thenReturn(false);
            clearInvocations(circuit.world);
            assertFalse(circuit.connected(circuit.floor, EnumFacing.DOWN, circuit.wallTop));
            verify(circuit.world, never()).getBlockState(unloaded);
            verify(circuit.world, never()).getTileEntity(unloaded);
            when(circuit.world.isBlockLoaded(unloaded, false)).thenReturn(true);
        }
    }

    @Test public void placementUsesClickedFaceAndRequiresSolidSupport() {
        Circuit circuit = new Circuit();
        SurfaceRedstoneWireBlock block = CropManager.SURFACE_REDSTONE_WIRE;
        for (EnumFacing support : EnumFacing.VALUES) {
            BlockPos position = ORIGIN.up(10).offset(support.getOpposite());
            circuit.blocks.put(position.offset(support), Blocks.STONE.getDefaultState());
            assertTrue(block.canPlaceBlockOnSide(circuit.world, position, support.getOpposite()));
            IBlockState placed = block.getStateForPlacement(circuit.world, position, support.getOpposite(),
                    0.5F, 0.5F, 0.5F, 0, null);
            assertEquals(support, placed.getValue(SurfaceRedstoneWireBlock.SUPPORT));
        }
        assertFalse(block.canPlaceBlockOnSide(circuit.world, ORIGIN.up(15), EnumFacing.UP));
    }

    @Test public void clientUpdateDoesNotReadWorldOrChangePower() throws Exception {
        Circuit circuit = new Circuit();
        java.lang.reflect.Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(circuit.world, true);
        clearInvocations(circuit.world);
        CropManager.SURFACE_REDSTONE_WIRE.updateTick(circuit.world, circuit.floor,
                circuit.blocks.get(circuit.floor), new Random(42L));
        verifyZeroInteractions(circuit.world);
        assertEquals(0, circuit.tiles.get(circuit.floor).level());
    }

    @Test public void attenuationStopsAtZeroAndClearsBeyondACut() {
        Circuit circuit = new Circuit();
        BlockPos start = ORIGIN.add(-30, 0, 0);
        for (int segment = 0; segment < 16; segment++) {
            BlockPos position = start.east(segment);
            circuit.blocks.put(position.down(), Blocks.STONE.getDefaultState());
            circuit.place(position, EnumFacing.DOWN);
        }
        circuit.blocks.put(start.west(), Blocks.REDSTONE_BLOCK.getDefaultState());

        SurfaceRedstoneWireBlock wire = CropManager.SURFACE_REDSTONE_WIRE;
        assertEquals(15, wire.resolvePower(circuit.world, start));
        assertEquals(1, wire.resolvePower(circuit.world, start.east(14)));
        assertEquals(0, wire.resolvePower(circuit.world, start.east(15)));
        circuit.blocks.remove(start.east(3));
        circuit.tiles.remove(start.east(3));
        assertEquals(13, wire.resolvePower(circuit.world, start.east(2)));
        assertEquals(0, wire.resolvePower(circuit.world, start.east(4)));
    }

    @Test public void clampedSignalSurvivesNbtAndSupportStateUpdatesKeepTile() {
        Circuit circuit = new Circuit();
        SurfaceRedstoneWireTile tile = circuit.tiles.get(circuit.floor);
        NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
        saved.setInteger("Power", Integer.MAX_VALUE);
        tile.readFromNBT(saved);
        assertEquals(15, tile.level());
        SurfaceRedstoneWireTile restored = new SurfaceRedstoneWireTile();
        restored.readFromNBT(tile.writeToNBT(new NBTTagCompound()));
        assertEquals(15, restored.level());
        saved.setInteger("Power", -1);
        tile.readFromNBT(saved);
        assertEquals(0, tile.level());
        IBlockState state = circuit.blocks.get(circuit.floor);
        assertFalse(tile.shouldRefresh(circuit.world, circuit.floor, state,
                state.withProperty(SurfaceRedstoneWireBlock.SUPPORT, EnumFacing.WEST)));
        assertTrue(tile.shouldRefresh(circuit.world, circuit.floor, state, Blocks.AIR.getDefaultState()));
    }

    @Test public void connectsWallAndFloorDirectlyAcrossInsideCorner() {
        Circuit circuit = new Circuit();
        // Solid wall at (10, 64, 0) and (10, 65, 0), solid floor at (11, 63, 0) and (12, 63, 0)
        BlockPos wallBase = new BlockPos(10, 64, 0);
        circuit.blocks.put(wallBase, Blocks.STONE.getDefaultState());
        circuit.blocks.put(wallBase.up(), Blocks.STONE.getDefaultState());
        circuit.blocks.put(wallBase.east().down(), Blocks.STONE.getDefaultState());
        circuit.blocks.put(wallBase.east(2).down(), Blocks.STONE.getDefaultState());

        // Case A: wall wire at (11, 64, 0) supported WEST + floor wire at (12, 64, 0) supported DOWN
        BlockPos wallWire = wallBase.east();
        BlockPos floorWire = wallBase.east(2);
        circuit.place(wallWire, EnumFacing.WEST);
        circuit.place(floorWire, EnumFacing.DOWN);
        assertTrue(circuit.connected(wallWire, EnumFacing.WEST, floorWire));
        assertTrue(circuit.connected(floorWire, EnumFacing.DOWN, wallWire));

        // Signal propagates directly from a redstone block next to the wall wire to the floor wire
        circuit.blocks.put(wallWire.north(), Blocks.REDSTONE_BLOCK.getDefaultState());
        assertEquals(15, CropManager.SURFACE_REDSTONE_WIRE.resolvePower(circuit.world, wallWire));
        assertEquals(14, CropManager.SURFACE_REDSTONE_WIRE.resolvePower(circuit.world, floorWire));

        // Case B: floor wire at (11, 64, 0) supported DOWN + wall wire at (11, 65, 0) supported WEST
        circuit.place(wallWire, EnumFacing.DOWN);
        BlockPos upperWallWire = wallWire.up();
        circuit.place(upperWallWire, EnumFacing.WEST);
        assertTrue(circuit.connected(wallWire, EnumFacing.DOWN, upperWallWire));
        assertTrue(circuit.connected(upperWallWire, EnumFacing.WEST, wallWire));
    }
}
