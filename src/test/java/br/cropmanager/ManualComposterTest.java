package br.cropmanager;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import static org.junit.Assert.*;

public final class ManualComposterTest {
    @BeforeClass
    @SuppressWarnings("unchecked")
    public static void boot() throws ReflectiveOperationException {
        Bootstrap.register();
        Field providersField = CapabilityManager.class.getDeclaredField("providers");
        providersField.setAccessible(true);
        Map<String, Capability<?>> providers =
                (Map<String, Capability<?>>) providersField.get(CapabilityManager.INSTANCE);
        if (!providers.containsKey(IItemHandler.class.getName().intern())) {
            CapabilityItemHandler.register();
        }
        if (CapabilityItemHandler.ITEM_HANDLER_CAPABILITY == null) {
            Field itemCapField = CapabilityItemHandler.class.getDeclaredField("ITEM_HANDLER_CAPABILITY");
            itemCapField.setAccessible(true);
            itemCapField.set(null, providers.get(IItemHandler.class.getName().intern()));
        }
        if (TileEntity.getKey(ManualComposterTile.class) == null) {
            TileEntity.register("cropmanager:manual_composter", ManualComposterTile.class);
        }
    }

    @Test
    public void rejectsNonOrganicAndAcceptsOrganicUntilFull() {
        ManualComposterTile tile = new ManualComposterTile();
        assertFalse(tile.addOrganic(new ItemStack(Items.IRON_INGOT)));
        assertEquals(0, tile.itemCount());
        assertEquals(0, tile.visualFill());

        for (int i = 0; i < ManagerConfig.manualComposterRequiredItems; i++) {
            assertTrue("Should accept organic item #" + i, tile.addOrganic(new ItemStack(Items.WHEAT)));
        }
        assertTrue(tile.isFermenting());
        assertEquals(4, tile.visualFill());
        assertFalse("Full composter must not accept more items", tile.addOrganic(new ItemStack(Items.WHEAT)));
    }

    @Test
    public void hydrationDoublesCompostingSpeedAndProducesOrganicCompost() {
        ManualComposterTile tile = new ManualComposterTile();
        World serverWorld = Mockito.mock(World.class);
        tile.setWorld(serverWorld);
        tile.duration = 20;

        for (int i = 0; i < ManagerConfig.manualComposterRequiredItems; i++) {
            tile.addOrganic(new ItemStack(CropManager.BIO_FIBER));
        }
        assertTrue(tile.hydrate());
        assertFalse("Second hydration should be ignored", tile.hydrate());

        // 20 ticks duration with 2x water multiplier finishes in 10 ticks
        for (int t = 0; t < 10; t++) tile.update();
        assertTrue(tile.isReady());
        assertEquals(5, tile.visualFill());

        ItemStack out = tile.collectCompost();
        assertEquals(CropManager.ORGANIC_COMPOST, out.getItem());
        assertEquals(ManagerConfig.manualComposterOutputCount, out.getCount());
        assertFalse(tile.isReady());
        assertEquals(0, tile.visualFill());
    }

    @Test
    public void weedAndWeedSeedFillManualComposterAtTwoToOneRatio() {
        ManualComposterTile tile = new ManualComposterTile();
        World serverWorld = Mockito.mock(World.class);
        tile.setWorld(serverWorld);
        tile.duration = 10;

        // 4 Weed Seeds count as 8 organic points -> produces 2 Organic Compost (2:1 ratio)
        for (int i = 0; i < 4; i++) {
            assertTrue("Should accept weed_seed #" + i, tile.addOrganic(new ItemStack(CropManager.WEED_SEED)));
        }
        assertEquals(8, tile.itemCount());
        assertTrue(tile.isFermenting());
        assertFalse("Full composter must not accept more weed seeds", tile.addOrganic(new ItemStack(CropManager.WEED_SEED)));

        for (int t = 0; t < 10; t++) tile.update();
        assertTrue(tile.isReady());
        ItemStack out = tile.collectCompost();
        assertEquals(CropManager.ORGANIC_COMPOST, out.getItem());
        assertEquals(2, out.getCount());
    }

    @Test
    public void persistsProgressHydrationAndReadyStateInNbt() {
        ManualComposterTile original = new ManualComposterTile();
        original.duration = 400;
        original.addOrganic(new ItemStack(Items.CARROT));
        original.addOrganic(new ItemStack(Items.POTATO));
        original.hydrate();
        original.progress = 123;

        NBTTagCompound tag = original.writeToNBT(new NBTTagCompound());
        ManualComposterTile loaded = new ManualComposterTile();
        loaded.readFromNBT(tag);

        assertEquals(2, loaded.itemCount());
        assertTrue(loaded.hydrated);
        assertEquals(123, loaded.progress);
        assertEquals(400, loaded.duration);
    }

    @Test
    public void halfHeightBoundingBoxAndArchetypeGuardsHold() throws Exception {
        net.minecraft.util.math.AxisAlignedBB bounds = CropManager.MANUAL_COMPOSTER.getBoundingBox(
                CropManager.MANUAL_COMPOSTER.getDefaultState(), null, net.minecraft.util.math.BlockPos.ORIGIN);
        assertEquals(0.0, bounds.minY, 1e-6);
        assertEquals(0.5, bounds.maxY, 1e-6);
        assertEquals(0.0625, bounds.minX, 1e-6);
        assertEquals(0.9375, bounds.maxX, 1e-6);

        // Client side guard (B2)
        ManualComposterTile clientTile = new ManualComposterTile();
        World clientWorld = Mockito.mock(World.class);
        java.lang.reflect.Field remoteField = World.class.getDeclaredField("isRemote");
        remoteField.setAccessible(true);
        remoteField.set(clientWorld, true);
        clientTile.setWorld(clientWorld);
        clientTile.duration = 10;
        for (int i = 0; i < ManagerConfig.manualComposterRequiredItems; i++) {
            clientTile.addOrganic(new ItemStack(Items.WHEAT));
        }
        clientTile.update();
        assertEquals("Client world must not advance server fermentation", 0, clientTile.progress);

        // Corrupted NBT clamping (B4) and shouldRefresh lifecycle (B5)
        NBTTagCompound corrupt = new NBTTagCompound();
        corrupt.setInteger("Duration", -50);
        corrupt.setInteger("Progress", 99999);
        corrupt.setInteger("ReadyCount", -3);
        ManualComposterTile clamped = new ManualComposterTile();
        clamped.readFromNBT(corrupt);
        assertTrue(clamped.duration >= 1);
        assertTrue(clamped.progress >= 0 && clamped.progress <= clamped.duration);
        assertEquals(0, clamped.readyCount);

        assertFalse(clamped.shouldRefresh(clientWorld, net.minecraft.util.math.BlockPos.ORIGIN,
                CropManager.MANUAL_COMPOSTER.getStateFromMeta(0),
                CropManager.MANUAL_COMPOSTER.getStateFromMeta(5)));
        assertTrue(clamped.shouldRefresh(clientWorld, net.minecraft.util.math.BlockPos.ORIGIN,
                CropManager.MANUAL_COMPOSTER.getDefaultState(),
                net.minecraft.init.Blocks.AIR.getDefaultState()));
    }

    @Test
    public void exposesItemHandlerCapabilityOnAllFacesAndNull() {
        ManualComposterTile tile = new ManualComposterTile();
        for (EnumFacing face : EnumFacing.values()) {
            assertTrue("Should expose ITEM_HANDLER_CAPABILITY on " + face,
                    tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face));
            IItemHandler handler = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face);
            assertNotNull("Capability handler should not be null on " + face, handler);
            assertEquals(2, handler.getSlots());
        }
        assertTrue("Should expose ITEM_HANDLER_CAPABILITY on null face",
                tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null));
        IItemHandler nullFaceHandler = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        assertNotNull("Capability handler should not be null on null face", nullFaceHandler);
        assertEquals(2, nullFaceHandler.getSlots());
    }

    @Test
    public void insertItemValidatesSlotOrganicValueRemainderAndState() {
        ManualComposterTile tile = new ManualComposterTile();
        IItemHandler handler = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
        assertNotNull(handler);

        // Rejects ItemStack.EMPTY
        assertTrue(handler.insertItem(0, ItemStack.EMPTY, false).isEmpty());
        assertEquals(0, tile.itemCount());

        // Rejects non-organic item (Items.DIAMOND)
        ItemStack diamond = new ItemStack(Items.DIAMOND, 3);
        ItemStack diamondRem = handler.insertItem(0, diamond, false);
        assertEquals(Items.DIAMOND, diamondRem.getItem());
        assertEquals(3, diamondRem.getCount());
        assertEquals(0, tile.itemCount());

        // Rejects slot 1
        ItemStack wheatForSlot1 = new ItemStack(Items.WHEAT, 2);
        ItemStack slot1Rem = handler.insertItem(1, wheatForSlot1, false);
        assertEquals(Items.WHEAT, slot1Rem.getItem());
        assertEquals(2, slot1Rem.getCount());
        assertEquals(0, tile.itemCount());

        // Inserts valid organic items up to manualComposterRequiredItems, returning exact remainder
        int req = ManagerConfig.manualComposterRequiredItems;
        ItemStack excessWheat = new ItemStack(Items.WHEAT, req + 5);
        ItemStack wheatRem = handler.insertItem(0, excessWheat, false);
        assertEquals(Items.WHEAT, wheatRem.getItem());
        assertEquals(5, wheatRem.getCount());
        assertEquals(req, tile.itemCount());
        assertTrue(tile.isFermenting());

        // Rejects insertion once isFermenting()
        ItemStack extraWheat = new ItemStack(Items.WHEAT, 1);
        ItemStack fermentingRem = handler.insertItem(0, extraWheat, false);
        assertEquals(1, fermentingRem.getCount());
        assertEquals(req, tile.itemCount());

        // Rejects insertion once isReady()
        tile.rawInputs.clear();
        tile.readyCount = 2;
        assertTrue(tile.isReady());
        ItemStack readyRem = handler.insertItem(0, new ItemStack(Items.WHEAT, 1), false);
        assertEquals(1, readyRem.getCount());

        // Respects organicValue (WEED_SEED counts as 2)
        ManualComposterTile weedTile = new ManualComposterTile();
        IItemHandler weedHandler = weedTile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        assertNotNull(weedHandler);
        int expectedUnits = (req + 1) / 2;
        ItemStack weedSeeds = new ItemStack(CropManager.WEED_SEED, req);
        ItemStack weedRem = weedHandler.insertItem(0, weedSeeds, false);
        assertEquals(req - expectedUnits, weedRem.getCount());
        assertEquals(expectedUnits * 2, weedTile.itemCount());
        assertTrue(weedTile.isFermenting());
    }

    @Test
    public void extractItemSupportsPartialAndFullExtractionAndUpdatesState() {
        ManualComposterTile tile = new ManualComposterTile();
        World serverWorld = Mockito.mock(World.class);
        BlockPos pos = new BlockPos(10, 64, 10);
        IBlockState readyState = CropManager.MANUAL_COMPOSTER.getDefaultState()
                .withProperty(ManualComposterBlock.FILL, 5);
        Mockito.when(serverWorld.isBlockLoaded(pos, false)).thenReturn(true);
        Mockito.when(serverWorld.getBlockState(pos)).thenReturn(readyState);
        tile.setWorld(serverWorld);
        tile.setPos(pos);
        tile.duration = 10;

        IItemHandler handler = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.DOWN);
        assertNotNull(handler);

        // Returns EMPTY before isReady()
        handler.insertItem(0, new ItemStack(Items.WHEAT, 2), false);
        assertTrue(handler.extractItem(1, 1, false).isEmpty());

        // Fill and ferment until ready
        int remaining = Math.max(0, ManagerConfig.manualComposterRequiredItems - tile.itemCount());
        if (remaining > 0) {
            handler.insertItem(0, new ItemStack(Items.WHEAT, remaining), false);
        }
        tile.hydrate();
        for (int t = 0; t < 10; t++) {
            tile.update();
        }
        assertTrue(tile.isReady());
        int initialReady = tile.readyCount;
        assertTrue(initialReady >= 2);

        // Returns EMPTY from slot 0 even when ready
        assertTrue(handler.extractItem(0, 1, false).isEmpty());

        // Partial extraction decrements readyCount
        ItemStack partial = handler.extractItem(1, 1, false);
        assertEquals(CropManager.ORGANIC_COMPOST, partial.getItem());
        assertEquals(1, partial.getCount());
        assertEquals(initialReady - 1, tile.readyCount);
        assertTrue(tile.isReady());

        // Full extraction resets readyCount, progress, hydrated, rawInputs, and updates block state
        tile.progress = 3;
        tile.hydrated = true;
        tile.rawInputs.add(new ItemStack(Items.WHEAT, 1));
        ItemStack rest = handler.extractItem(1, 64, false);
        assertEquals(CropManager.ORGANIC_COMPOST, rest.getItem());
        assertEquals(initialReady - 1, rest.getCount());
        assertEquals(0, tile.readyCount);
        assertFalse(tile.isReady());
        assertEquals(0, tile.progress);
        assertFalse(tile.hydrated);
        assertTrue(tile.rawInputs.isEmpty());
        assertEquals(0, tile.visualFill());

        IBlockState expectedEmptyState = CropManager.MANUAL_COMPOSTER.getDefaultState()
                .withProperty(ManualComposterBlock.FILL, 0);
        Mockito.verify(serverWorld, Mockito.atLeastOnce()).setBlockState(pos, expectedEmptyState, 3);
        Mockito.verify(serverWorld, Mockito.atLeastOnce())
                .notifyBlockUpdate(Mockito.eq(pos), Mockito.any(IBlockState.class), Mockito.any(IBlockState.class), Mockito.eq(3));
    }

    @Test
    public void clientSyncRoundTripPreservesStateViaUpdateTagAndPacket() {
        ManualComposterTile source = new ManualComposterTile();
        source.setPos(new BlockPos(1, 70, 2));
        source.duration = 400;
        source.addOrganic(new ItemStack(Items.CARROT));
        source.addOrganic(new ItemStack(Items.POTATO));
        source.hydrate();
        source.progress = 150;
        source.readyCount = 3;

        // getUpdateTag -> handleUpdateTag
        NBTTagCompound tag = source.getUpdateTag();
        ManualComposterTile tagTarget = new ManualComposterTile();
        tagTarget.handleUpdateTag(tag);

        assertEquals(source.rawInputs.size(), tagTarget.rawInputs.size());
        assertEquals(source.itemCount(), tagTarget.itemCount());
        assertEquals(source.progress, tagTarget.progress);
        assertEquals(source.hydrated, tagTarget.hydrated);
        assertEquals(source.readyCount, tagTarget.readyCount);

        // getUpdatePacket -> onDataPacket
        SPacketUpdateTileEntity packet = source.getUpdatePacket();
        assertNotNull(packet);
        ManualComposterTile packetTarget = new ManualComposterTile();
        packetTarget.onDataPacket(Mockito.mock(NetworkManager.class), packet);

        assertEquals(source.rawInputs.size(), packetTarget.rawInputs.size());
        assertEquals(source.itemCount(), packetTarget.itemCount());
        assertEquals(source.progress, packetTarget.progress);
        assertEquals(source.hydrated, packetTarget.hydrated);
        assertEquals(source.readyCount, packetTarget.readyCount);
    }
}
