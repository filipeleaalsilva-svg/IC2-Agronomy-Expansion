package br.cropmanager;

import ic2.api.energy.tile.IHeatSource;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.BlockDoor;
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

/** Archetype B structure, HU delivery, and persistence of a heated greenhouse. */
public final class GreenhouseHeaterTest {
    private static final BlockPos ORIGIN = new BlockPos(0, 64, 0);

    @BeforeClass public static void bootstrap() {
        Bootstrap.register();
        if (TileEntity.getKey(GreenhouseHeaterTile.class) == null)
            TileEntity.register("cropmanager:greenhouse_heater", GreenhouseHeaterTile.class);
    }

    private static final class HeatSource extends TileEntity implements IHeatSource {
        int delivered;
        boolean enabled = true;

        @Override public int maxrequestHeatTick(EnumFacing side) {
            return enabled && side == EnumFacing.SOUTH ? 32 : 0;
        }

        @Override public int requestHeat(EnumFacing side, int request) {
            return drawHeat(side, request, false);
        }

        @Override public int drawHeat(EnumFacing side, int request, boolean simulate) {
            int amount = Math.min(maxrequestHeatTick(side), request);
            if (!simulate) delivered += amount;
            return amount;
        }
    }

    private static final class Room {
        final Map<BlockPos, IBlockState> blocks = new HashMap<>();
        final World world = mock(World.class);
        final GreenhouseHeaterTile heater = new GreenhouseHeaterTile();
        final HeatSource source = new HeatSource();
        final BlockPos heaterPos = ORIGIN.add(2, 1, 0);
        final BlockPos door = ORIGIN.add(1, 1, 0);
        final BlockPos crop = ORIGIN.add(2, 1, 2);
        final BlockPos roof;
        long time;

        Room(int width, int depth, int height) {
            roof = ORIGIN.add(2, height - 1, 2);
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) for (int z = 0; z < depth; z++) {
                if (y == height - 1) blocks.put(ORIGIN.add(x, y, z), CropManager.GREENHOUSE_GLASS.getDefaultState());
                else if (y == 0 || x == 0 || x == width - 1 || z == 0 || z == depth - 1)
                    blocks.put(ORIGIN.add(x, y, z), Blocks.STONE.getDefaultState());
            }
            blocks.put(crop.down(), Blocks.FARMLAND.getDefaultState());
            blocks.put(heaterPos, CropManager.GREENHOUSE_HEATER.getDefaultState()
                    .withProperty(AgriculturalMachineBlock.FACING, EnumFacing.SOUTH));
            blocks.put(door.up(), Blocks.OAK_DOOR.getDefaultState().withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER));
            door(false);
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(call -> {
                BlockPos pos = call.getArgument(0);
                assertTrue("Read from unloaded position " + pos, world.isBlockLoaded(pos, false));
                return blocks.getOrDefault(pos, Blocks.AIR.getDefaultState());
            });
            when(world.getTileEntity(heaterPos)).thenReturn(heater);
            when(world.getTileEntity(heaterPos.north())).thenReturn(source);
            when(world.getTotalWorldTime()).thenAnswer(call -> time);
            heater.setWorld(world);
            heater.setPos(heaterPos);
        }

        void ticks(int count) {
            for (int i = 0; i < count; i++) {
                time++;
                heater.update();
            }
        }

        void door(boolean open) {
            blocks.put(door, Blocks.OAK_DOOR.getDefaultState().withProperty(BlockDoor.OPEN, open));
        }
    }

    @Test public void acceptsMinimumMaximumAndRectangularGreenhousesAndRejectsExcessWidth() {
        for (int[] size : new int[][] {{5, 5, 4}, {9, 9, 5}, {5, 9, 4}}) {
            Room room = new Room(size[0], size[1], size[2]);
            room.ticks(25);
            assertTrue(room.heater.covers(room.crop));
            assertTrue(room.heater.covers(ORIGIN.add(size[0] - 2, size[2] - 2, size[1] - 2)));
            assertFalse(room.heater.covers(room.heaterPos.north()));
            assertTrue(room.source.delivered > 0);
        }
        for (int[] size : new int[][] {{4, 5, 4}, {10, 5, 4}, {5, 5, 6}}) {
            Room invalid = new Room(size[0], size[1], size[2]);
            invalid.ticks(25);
            assertFalse(invalid.heater.covers(invalid.crop));
            assertEquals(0, invalid.source.delivered);
        }
    }

    @Test public void doorsAndRoofBreachesCoolTheRoomAndRepairRestoresHeat() {
        Room room = new Room(5, 5, 4);
        room.ticks(60);
        int warm = room.heater.warmth();
        assertTrue(warm > 0);
        room.door(true);
        room.ticks(25);
        assertEquals("greenhouse_seal_broken", room.heater.condition());
        assertTrue(room.heater.warmth() < warm);
        room.door(false);
        room.ticks(30);
        assertEquals("greenhouse_heating", room.heater.condition());
        assertTrue(room.heater.warmth() > 0);

        room.blocks.put(room.roof, Blocks.STONE.getDefaultState());
        room.ticks(25);
        assertEquals("greenhouse_seal_broken", room.heater.condition());
        room.blocks.put(room.roof, CropManager.GREENHOUSE_GLASS.getDefaultState());
        room.blocks.remove(ORIGIN.add(0, 1, 2));
        room.ticks(25);
        assertEquals("greenhouse_seal_broken", room.heater.condition());
    }

    @Test public void largerAirVolumeWarmsMoreSlowlyAndLostSupplyIsReported() {
        Room small = new Room(5, 5, 4);
        Room large = new Room(9, 9, 5);
        small.ticks(30);
        large.ticks(30);
        assertTrue(small.heater.warmth() > large.heater.warmth());
        small.source.enabled = false;
        int before = small.heater.warmth();
        small.ticks(34);
        assertEquals("greenhouse_no_heat", small.heater.condition());
        assertTrue(small.heater.warmth() < before);
    }

    @Test public void clientAndUnloadedRoomNeverDrawHeatOrReadUnloadedBlock() throws Exception {
        Room room = new Room(5, 5, 4);
        Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(room.world, true);
        room.ticks(25);
        assertEquals(0, room.source.delivered);
        assertEquals(0, room.heater.warmth());

        remote.setBoolean(room.world, false);
        when(room.world.isBlockLoaded(room.roof, false)).thenReturn(false);
        room.ticks(25);
        assertEquals(0, room.source.delivered);
    }

    @Test public void aSecondHeaterCannotClaimTheSameRoom() {
        Room room = new Room(5, 5, 4);
        room.blocks.put(ORIGIN.add(4, 1, 2), CropManager.GREENHOUSE_HEATER.getDefaultState()
                .withProperty(AgriculturalMachineBlock.FACING, EnumFacing.WEST));
        room.ticks(25);
        assertFalse(room.heater.covers(room.crop));
        assertEquals(0, room.source.delivered);
    }

    @Test public void roomBoundsAndHeatRechargeAfterNbtRoundTrip() {
        Room room = new Room(5, 5, 4);
        room.ticks(25);
        int warmth = room.heater.warmth();
        assertTrue(warmth > 0);
        GreenhouseHeaterTile restored = new GreenhouseHeaterTile();
        restored.setWorld(room.world);
        restored.setPos(room.heaterPos);
        restored.readFromNBT(room.heater.writeToNBT(new NBTTagCompound()));
        assertEquals(warmth, restored.warmth());
        assertFalse(restored.covers(room.crop));
        restored.update();
        assertTrue(restored.covers(room.crop));
        assertFalse(restored.covers(room.heaterPos.north()));

        NBTTagCompound corrupt = room.heater.writeToNBT(new NBTTagCompound());
        corrupt.setInteger("Heat", Integer.MAX_VALUE);
        restored.readFromNBT(corrupt);
        assertEquals(100, restored.warmth());
        corrupt.setInteger("Heat", -1);
        restored.readFromNBT(corrupt);
        assertEquals(0, restored.warmth());
    }
}
