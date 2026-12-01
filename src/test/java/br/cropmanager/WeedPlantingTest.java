package br.cropmanager;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.item.IC2Items;
import ic2.api.item.IItemAPI;
import ic2.core.crop.TileEntityCrop;
import java.lang.reflect.Field;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Archetype A gate tests for {@link WeedPlantingHandler} (IC2 Weed planting onto empty single crop sticks).
 */
public final class WeedPlantingTest {
    private static final BlockPos POS = new BlockPos(12, 65, -8);

    // FML injects @Cancelable via ASM in-game; plain JUnit provides the flag directly.
    private static final class TestRightClickBlock extends PlayerInteractEvent.RightClickBlock {
        TestRightClickBlock(EntityPlayer player, EnumHand hand, BlockPos pos, EnumFacing face) {
            super(player, hand, pos, face, new Vec3d(0.5D, 0.5D, 0.5D));
        }

        @Override
        public boolean isCancelable() {
            return true;
        }
    }

    private Field apiField;
    private Object previousApi;
    private CropCard previousWeed;
    private IItemAPI testApi;
    private Item testWeedItem;
    private CropCard weedCard;

    @BeforeClass
    public static void boot() {
        Bootstrap.register();
    }

    @Before
    public void setUp() throws Exception {
        apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        previousApi = apiField.get(null);
        previousWeed = Crops.weed;

        testApi = mock(IItemAPI.class);
        testWeedItem = new Item();
        when(testApi.getItemStack("crop_res", "weed")).thenReturn(new ItemStack(testWeedItem));
        apiField.set(null, testApi);

        weedCard = mock(CropCard.class);
        when(weedCard.canGrow(any())).thenReturn(true);
        Crops.weed = weedCard;
    }

    @After
    public void tearDown() throws Exception {
        Crops.weed = previousWeed;
        if (apiField != null) {
            apiField.set(null, previousApi);
        }
    }

    private static World mockWorld(boolean isRemote, boolean blockModifiable) throws Exception {
        World world = mock(World.class);
        Field remoteField = World.class.getDeclaredField("isRemote");
        remoteField.setAccessible(true);
        remoteField.setBoolean(world, isRemote);
        when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
        when(world.isBlockModifiable(any(EntityPlayer.class), any(BlockPos.class))).thenReturn(blockModifiable);
        return world;
    }

    private static EntityPlayer mockPlayer(World world, ItemStack held, boolean creative, boolean canEdit) {
        EntityPlayer player = mock(EntityPlayer.class);
        player.world = world;
        PlayerCapabilities caps = new PlayerCapabilities();
        caps.isCreativeMode = creative;
        player.capabilities = caps;
        when(player.getEntityWorld()).thenReturn(world);
        when(player.getHeldItem(any(EnumHand.class))).thenReturn(held);
        when(player.canPlayerEdit(any(BlockPos.class), any(EnumFacing.class), any(ItemStack.class)))
                .thenReturn(canEdit);
        return player;
    }

    @Test
    public void happyPathPlantsWeedOnEmptySingleCropAndCancelsRightClickEvent() throws Exception {
        // A1: Direct API happy path on server
        World world = mockWorld(false, true);
        TileEntityCrop crop = mock(TileEntityCrop.class);
        ItemStack stack = new ItemStack(testWeedItem, 2);
        EntityPlayer player = mockPlayer(world, stack, false, true);

        assertTrue(WeedPlantingHandler.canPlantWeed(stack, crop));
        assertTrue(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, stack, crop));

        verify(crop).reset();
        verify(crop).setCrop(weedCard);
        verify(crop).setCurrentSize(1);
        verify(crop).setStatGrowth(1);
        verify(crop).setStatGain(1);
        verify(crop).setStatResistance(1);
        verify(crop).setScanLevel(1);
        assertTrue(crop.dirty);
        verify(crop).updateState();
        verify(world).markChunkDirty(POS, crop);
        assertEquals(1, stack.getCount());

        // A1: RightClickBlock event handler cancels with SUCCESS and plays placement sound on server
        TileEntityCrop eventCrop = mock(TileEntityCrop.class);
        when(world.getTileEntity(POS)).thenReturn(eventCrop);
        ItemStack eventStack = new ItemStack(testWeedItem, 2);
        EntityPlayer eventPlayer = mockPlayer(world, eventStack, false, true);
        TestRightClickBlock event = new TestRightClickBlock(eventPlayer, EnumHand.MAIN_HAND, POS, EnumFacing.UP);

        WeedPlantingHandler.onRightClickBlock(event);

        assertTrue(event.isCanceled());
        assertEquals(EnumActionResult.SUCCESS, event.getCancellationResult());
        verify(eventCrop).reset();
        verify(eventCrop).setCrop(weedCard);
        verify(eventCrop).setCurrentSize(1);
        verify(eventCrop).updateState();
        verify(world).markChunkDirty(POS, eventCrop);
        verify(world).playSound(
                (EntityPlayer) null, POS, SoundEvents.BLOCK_GRASS_PLACE, SoundCategory.BLOCKS, 0.8F, 1.0F);
        assertEquals(1, eventStack.getCount());
    }

    @Test
    public void guardsRejectEmptyWrongItemNullOccupiedCrossingWeedExAndNonGrowableTargets() throws Exception {
        // A2: Item, target, and crop-state guards
        World world = mockWorld(false, true);
        TileEntityCrop emptyCrop = mock(TileEntityCrop.class);
        ItemStack validWeed = new ItemStack(testWeedItem, 2);
        EntityPlayer player = mockPlayer(world, validWeed, false, true);

        assertFalse(WeedPlantingHandler.canPlantWeed(ItemStack.EMPTY, emptyCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, ItemStack.EMPTY, emptyCrop));
        assertFalse(WeedPlantingHandler.canPlantWeed(null, emptyCrop));

        ItemStack wheat = new ItemStack(Items.WHEAT, 2);
        assertFalse(WeedPlantingHandler.canPlantWeed(wheat, emptyCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, wheat, emptyCrop));
        assertEquals(2, wheat.getCount());

        assertFalse(WeedPlantingHandler.canPlantWeed(validWeed, null));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, validWeed, null));
        assertFalse(WeedPlantingHandler.plantWeed(null, POS, EnumFacing.UP, player, validWeed, emptyCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, null, EnumFacing.UP, player, validWeed, emptyCrop));

        TileEntityCrop occupiedCrop = mock(TileEntityCrop.class);
        when(occupiedCrop.getCrop()).thenReturn(mock(CropCard.class));
        assertFalse(WeedPlantingHandler.canPlantWeed(validWeed, occupiedCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, validWeed, occupiedCrop));
        verify(occupiedCrop, never()).reset();

        TileEntityCrop crossingCrop = mock(TileEntityCrop.class);
        when(crossingCrop.isCrossingBase()).thenReturn(true);
        assertFalse(WeedPlantingHandler.canPlantWeed(validWeed, crossingCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, validWeed, crossingCrop));
        verify(crossingCrop, never()).reset();

        TileEntityCrop weedExCrop = mock(TileEntityCrop.class);
        when(weedExCrop.getStorageWeedEX()).thenReturn(25);
        assertFalse(WeedPlantingHandler.canPlantWeed(validWeed, weedExCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, validWeed, weedExCrop));
        verify(weedExCrop, never()).reset();

        TileEntityCrop ungrowableCrop = mock(TileEntityCrop.class);
        when(weedCard.canGrow(ungrowableCrop)).thenReturn(false);
        assertFalse(WeedPlantingHandler.canPlantWeed(validWeed, ungrowableCrop));
        assertFalse(WeedPlantingHandler.plantWeed(world, POS, EnumFacing.UP, player, validWeed, ungrowableCrop));
        verify(ungrowableCrop, never()).reset();

        assertEquals("Failed guard checks must never consume items", 2, validWeed.getCount());

        // Event guard: non-crop tile leaves event uncanceled
        when(world.getTileEntity(POS)).thenReturn(mock(TileEntity.class));
        TestRightClickBlock nonCropEvent = new TestRightClickBlock(player, EnumHand.MAIN_HAND, POS, EnumFacing.UP);
        WeedPlantingHandler.onRightClickBlock(nonCropEvent);
        assertFalse(nonCropEvent.isCanceled());

        // Missing IC2 weed registration guard
        Crops.weed = null;
        assertFalse(WeedPlantingHandler.canPlantWeed(validWeed, emptyCrop));
    }

    @Test
    public void survivalConsumesOneCreativePreservesStackAndClientOrPermissionsDoNotMutate() throws Exception {
        // A3: Survival shrinks by 1 ONLY on success
        World serverWorld = mockWorld(false, true);
        ItemStack survivalStack = new ItemStack(testWeedItem, 3);
        EntityPlayer survivalPlayer = mockPlayer(serverWorld, survivalStack, false, true);
        TileEntityCrop validCrop = mock(TileEntityCrop.class);

        assertTrue(WeedPlantingHandler.plantWeed(
                serverWorld, POS, EnumFacing.UP, survivalPlayer, survivalStack, validCrop));
        assertEquals(2, survivalStack.getCount());

        TileEntityCrop occupiedCrop = mock(TileEntityCrop.class);
        when(occupiedCrop.getCrop()).thenReturn(weedCard);
        assertFalse(WeedPlantingHandler.plantWeed(
                serverWorld, POS, EnumFacing.UP, survivalPlayer, survivalStack, occupiedCrop));
        assertEquals("Survival stack must not shrink when planting is rejected", 2, survivalStack.getCount());

        // A3: Creative mode plants weed without shrinking stack
        ItemStack creativeStack = new ItemStack(testWeedItem, 3);
        EntityPlayer creativePlayer = mockPlayer(serverWorld, creativeStack, true, true);
        TileEntityCrop creativeCrop = mock(TileEntityCrop.class);

        assertTrue(WeedPlantingHandler.plantWeed(
                serverWorld, POS, EnumFacing.UP, creativePlayer, creativeStack, creativeCrop));
        verify(creativeCrop).setCrop(weedCard);
        assertEquals(3, creativeStack.getCount());

        // A3: Client side returns true without mutating crop or shrinking stack
        World clientWorld = mockWorld(true, true);
        ItemStack clientStack = new ItemStack(testWeedItem, 3);
        EntityPlayer clientPlayer = mockPlayer(clientWorld, clientStack, false, true);
        TileEntityCrop clientCrop = mock(TileEntityCrop.class);
        when(clientWorld.getTileEntity(POS)).thenReturn(clientCrop);

        assertTrue(WeedPlantingHandler.plantWeed(
                clientWorld, POS, EnumFacing.UP, clientPlayer, clientStack, clientCrop));
        verify(clientCrop, never()).reset();
        verify(clientCrop, never()).setCrop(any());
        verify(clientCrop, never()).updateState();
        verify(clientWorld, never()).markChunkDirty(any(BlockPos.class), any(TileEntity.class));
        assertEquals(3, clientStack.getCount());

        TestRightClickBlock clientEvent = new TestRightClickBlock(clientPlayer, EnumHand.MAIN_HAND, POS, EnumFacing.UP);
        WeedPlantingHandler.onRightClickBlock(clientEvent);
        assertTrue(clientEvent.isCanceled());
        assertEquals(EnumActionResult.SUCCESS, clientEvent.getCancellationResult());
        verify(clientCrop, never()).setCrop(any());
        assertEquals(3, clientStack.getCount());

        // A3: canPlayerEdit == false prevents mutation and consumption
        ItemStack deniedEditStack = new ItemStack(testWeedItem, 3);
        EntityPlayer deniedEditPlayer = mockPlayer(serverWorld, deniedEditStack, false, false);
        TileEntityCrop protectedCrop1 = mock(TileEntityCrop.class);
        assertFalse(WeedPlantingHandler.plantWeed(
                serverWorld, POS, EnumFacing.UP, deniedEditPlayer, deniedEditStack, protectedCrop1));
        verify(protectedCrop1, never()).reset();
        verify(protectedCrop1, never()).setCrop(any());
        assertEquals(3, deniedEditStack.getCount());

        // A3: world.isBlockModifiable == false prevents mutation and consumption
        World unmodifiableWorld = mockWorld(false, false);
        ItemStack unmodifiableStack = new ItemStack(testWeedItem, 3);
        EntityPlayer unmodifiablePlayer = mockPlayer(unmodifiableWorld, unmodifiableStack, false, true);
        TileEntityCrop protectedCrop2 = mock(TileEntityCrop.class);
        assertFalse(WeedPlantingHandler.plantWeed(
                unmodifiableWorld, POS, EnumFacing.UP, unmodifiablePlayer, unmodifiableStack, protectedCrop2));
        verify(protectedCrop2, never()).reset();
        verify(protectedCrop2, never()).setCrop(any());
        assertEquals(3, unmodifiableStack.getCount());
    }

    @Test
    public void pipelineHookRecognizesIc2WeedInElectricComposter() {
        // A5: Harvested/plantable IC2 Weed feeds directly into Electric Composter Fertilizer production
        ItemStack weedStack = WeederTile.weedStack();
        assertFalse(weedStack.isEmpty());
        assertTrue(WeederTile.isWeedItem(weedStack));
        assertTrue(ComposterTile.organic(weedStack));
        assertTrue(new ComposterTile().inventory.isItemValid(0, weedStack));
    }
}
