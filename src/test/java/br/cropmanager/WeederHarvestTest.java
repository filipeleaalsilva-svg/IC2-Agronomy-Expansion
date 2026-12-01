package br.cropmanager;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.item.IC2Items;
import ic2.api.item.IItemAPI;
import ic2.core.crop.TileEntityCrop;
import ic2.core.ref.FluidName;
import java.lang.reflect.Field;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public final class WeederHarvestTest {
    private static Fluid testBiogas;

    @BeforeClass
    public static void boot() {
        Bootstrap.register();
        net.minecraft.tileentity.TileEntity.register("cropmanager:biogas_weeder", WeederTile.class);
        testBiogas = FluidRegistry.getFluid("cropmanager_test_weeder_gas");
        if (testBiogas == null) {
            testBiogas = new Fluid("cropmanager_test_weeder_gas",
                    new ResourceLocation("minecraft:blocks/water_still"),
                    new ResourceLocation("minecraft:blocks/water_flow"));
            FluidRegistry.registerFluid(testBiogas);
        }
    }

    @Test
    public void outputSlotUsesIc2ApiWeedAndHasDedicatedOutput() throws Exception {
        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        Object previousApi = apiField.get(null);
        IItemAPI testApi = mock(IItemAPI.class);
        Item testWeedItem = new Item();
        when(testApi.getItemStack("crop_res", "weed")).thenReturn(new ItemStack(testWeedItem));
        apiField.set(null, testApi);
        try {
            WeederTile tile = new WeederTile();
            ItemStack weed = WeederTile.weedStack();

            assertEquals(3, tile.inventory.getSlots());
            assertFalse("The mocked IC2 API must provide its weed item", weed.isEmpty());
            assertTrue(tile.inventory.isItemValid(2, weed));
            assertFalse(tile.inventory.isItemValid(2, new ItemStack(Items.WHEAT)));
            assertTrue("The internal return slot accepts the machine's container remainder",
                    tile.inventory.isItemValid(1, new ItemStack(Items.BUCKET)));
            Field automationField = WeederTile.class.getDeclaredField("items");
            automationField.setAccessible(true);
            IItemHandler automation = (IItemHandler) automationField.get(tile);
            assertEquals("Automation cannot insert into internal or output slots",
                    weed.getCount(), automation.insertItem(1, weed, true).getCount());
        } finally {
            apiField.set(null, previousApi);
        }
    }

    @Test
    public void offsetControlsBoundsResetNbtAndGuiSyncRoundTrip() throws Exception {
        Field fluidField = FluidName.class.getDeclaredField("instance");
        fluidField.setAccessible(true);
        Object previousBiogas = fluidField.get(FluidName.biogas);
        fluidField.set(FluidName.biogas, testBiogas);
        try {
            WeederTile tile = new WeederTile();
            tile.setWorld(mock(World.class));
            tile.cursor = 7;

            assertTrue(tile.control(241, null)); // +X
            assertEquals(1, tile.offsetX);
            assertEquals("Changing offset must reset scan cursor", 0, tile.cursor);

            assertTrue(tile.control(240, null)); // -X -> 0
            assertTrue(tile.control(240, null)); // -X -> -1
            assertTrue(tile.control(243, null)); // +Y -> +1
            assertTrue(tile.control(244, null)); // -Z -> -1
            assertEquals(-1, tile.offsetX);
            assertEquals(1, tile.offsetY);
            assertEquals(-1, tile.offsetZ);

            // Clamping at horizontal (±16) and vertical (±5) limits
            tile.offsetX = ScanLogic.MAX_HORIZONTAL_OFFSET;
            assertFalse(tile.control(241, null));
            assertEquals(ScanLogic.MAX_HORIZONTAL_OFFSET, tile.offsetX);

            tile.offsetY = -ScanLogic.MAX_VERTICAL_OFFSET;
            assertFalse(tile.control(242, null));
            assertEquals(-ScanLogic.MAX_VERTICAL_OFFSET, tile.offsetY);

            tile.offsetZ = -ScanLogic.MAX_HORIZONTAL_OFFSET;
            assertFalse(tile.control(244, null));
            assertEquals(-ScanLogic.MAX_HORIZONTAL_OFFSET, tile.offsetZ);

            // NBT round-trip and out-of-range corruption clamping
            tile.setOffsets(6, -2, -9);
            NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
            WeederTile loaded = new WeederTile();
            loaded.readFromNBT(saved);
            assertEquals(6, loaded.offsetX);
            assertEquals(-2, loaded.offsetY);
            assertEquals(-9, loaded.offsetZ);

            saved.setInteger("OffsetX", 999);
            saved.setInteger("OffsetY", -999);
            saved.setInteger("OffsetZ", -999);
            loaded.readFromNBT(saved);
            assertEquals(ScanLogic.MAX_HORIZONTAL_OFFSET, loaded.offsetX);
            assertEquals(-ScanLogic.MAX_VERTICAL_OFFSET, loaded.offsetY);
            assertEquals(-ScanLogic.MAX_HORIZONTAL_OFFSET, loaded.offsetZ);

            // GUI state sync round-trip
            WeederTile client = new WeederTile();
            client.acceptGuiState(tile.guiState());
            assertEquals(6, client.offsetX);
            assertEquals(-2, client.offsetY);
            assertEquals(-9, client.offsetZ);

            // Restore default (215) resets radius, layers, AND offsets back to 0
            tile.radius = 2;
            tile.layers = 1;
            tile.cursor = 3;
            assertTrue(tile.control(215, null));
            assertEquals(ManagerConfig.defaultRadius, tile.radius);
            assertEquals(ManagerConfig.defaultLayers, tile.layers);
            assertEquals(0, tile.offsetX);
            assertEquals(0, tile.offsetY);
            assertEquals(0, tile.offsetZ);
            assertEquals(0, tile.cursor);
        } finally {
            fluidField.set(FluidName.biogas, previousBiogas);
        }
    }

    @Test
    public void scansShiftedOffsetAreaLeavesUnshiftedOriginUntouchedAndRespectsGuards() throws Exception {
        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        Object previousApi = apiField.get(null);
        Field fluidField = FluidName.class.getDeclaredField("instance");
        fluidField.setAccessible(true);
        Object previousBiogas = fluidField.get(FluidName.biogas);
        CropCard previousWeed = Crops.weed;

        IItemAPI testApi = mock(IItemAPI.class);
        Item testWeedItem = new Item();
        when(testApi.getItemStack("crop_res", "weed")).thenReturn(new ItemStack(testWeedItem));
        apiField.set(null, testApi);
        fluidField.set(FluidName.biogas, testBiogas);
        CropCard weedCard = mock(CropCard.class);
        Crops.weed = weedCard;
        try {
            BlockPos weederPos = new BlockPos(20, 64, 20);
            BlockPos shiftedCenter = weederPos.add(8, 1, -6);

            World world = mock(World.class);
            Field remote = World.class.getDeclaredField("isRemote");
            remote.setAccessible(true);
            remote.setBoolean(world, false);
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);

            TileEntityCrop shiftedWeed = mock(TileEntityCrop.class);
            when(shiftedWeed.getCrop()).thenReturn(weedCard);
            TileEntityCrop originWeed = mock(TileEntityCrop.class);
            when(originWeed.getCrop()).thenReturn(weedCard);

            when(world.getTileEntity(shiftedCenter)).thenReturn(shiftedWeed);
            when(world.getTileEntity(weederPos)).thenReturn(originWeed);

            WeederTile tile = new WeederTile();
            tile.setWorld(world);
            tile.setPos(weederPos);
            tile.radius = 1;
            tile.layers = 2; // same level (bit 1 -> base y = 0, + offsetY 1 = +1)
            tile.setOffsets(8, 1, -6);
            tile.gas.fill(new FluidStack(testBiogas, 4000), true);

            // Client side must not scan
            remote.setBoolean(world, true);
            tile.update();
            verify(shiftedWeed, never()).reset();
            remote.setBoolean(world, false);

            // Full 3x3x1 sweep at shifted offset clears shiftedWeed and never touches originWeed
            int volume = ScanLogic.volume(tile.radius, tile.layers);
            for (int i = 0; i < volume; i++) {
                tile.scanOne();
            }
            verify(shiftedWeed, times(1)).reset();
            verify(originWeed, never()).reset();
            assertEquals(1, tile.removed);
            assertEquals(1, tile.inventory.getStackInSlot(2).getCount());
        } finally {
            Crops.weed = previousWeed;
            fluidField.set(FluidName.biogas, previousBiogas);
            apiField.set(null, previousApi);
        }
    }
}
