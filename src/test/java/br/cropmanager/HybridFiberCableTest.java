package br.cropmanager;

import ic2.core.block.wiring.CableType;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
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
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Archetype B hybrid cable routing, lifecycle, and persistence. */
public final class HybridFiberCableTest {
    private static Field capabilityField;
    private static Object previousCapability;

    @BeforeClass public static void bootstrap() throws ReflectiveOperationException {
        Bootstrap.register();
        if (!ForgeRegistries.ITEMS.containsKey(CropManager.ADVANCED_ITEM_FILTER.getRegistryName()))
            ForgeRegistries.ITEMS.register(CropManager.ADVANCED_ITEM_FILTER);
        capabilityField = CapabilityItemHandler.class.getDeclaredField("ITEM_HANDLER_CAPABILITY");
        capabilityField.setAccessible(true);
        previousCapability = capabilityField.get(null);
        capabilityField.set(null, mock(Capability.class));
        if (TileEntity.getKey(HybridFiberCableTile.class) == null)
            TileEntity.register("cropmanager:hybrid_fiber_cable", HybridFiberCableTile.class);
    }

    @AfterClass public static void restoreCapability() throws ReflectiveOperationException {
        if (capabilityField != null) capabilityField.set(null, previousCapability);
    }

    @Test public void cableScreenSlotsFollowTheSelectedFaceAndResource() {
        HybridFiberCableTile cable = new HybridFiberCableTile();
        HybridFiberCableContainer menu = new HybridFiberCableContainer(
                new net.minecraft.entity.player.InventoryPlayer(null), cable, EnumFacing.WEST);
        ItemStack filter = new ItemStack(CropManager.ADVANCED_ITEM_FILTER);
        cable.config.domain(EnumFacing.WEST, false).slots.setStackInSlot(0, filter);
        assertEquals(39, menu.inventorySlots.size());
        for (net.minecraft.inventory.Slot slot : menu.inventorySlots) {
            assertTrue(slot.xPos >= 24 && slot.xPos + 16 <= 216);
            assertTrue(slot.yPos >= 0 && slot.yPos + 16 <= 212);
            for (int previous = 0; previous < slot.slotNumber; previous++) {
                net.minecraft.inventory.Slot other = menu.getSlot(previous);
                assertTrue(Math.abs(slot.xPos - other.xPos) >= 16 || Math.abs(slot.yPos - other.yPos) >= 16);
            }
        }
        assertSame(filter, menu.getSlot(0).getStack());
        menu.fluidTab = true;
        assertTrue(menu.getSlot(0).getStack().isEmpty());
        menu.fluidTab = false;
        menu.activeFace = EnumFacing.EAST;
        assertTrue(menu.getSlot(0).getStack().isEmpty());
        menu.activeFace = EnumFacing.WEST;
        assertSame(filter, menu.getSlot(0).getStack());
    }

    private static final class Circuit {
        final World world = mock(World.class);
        final BlockPos first = new BlockPos(0, 64, 0);
        final BlockPos middle = first.east();
        final BlockPos last = middle.east();
        final BlockPos sourcePos = first.west();
        final BlockPos destPos = last.east();
        final Map<BlockPos, TileEntity> tiles = new HashMap<>();
        final Map<BlockPos, IBlockState> states = new HashMap<>();
        final ItemStackHandler source = new ItemStackHandler(2);
        final ItemStackHandler dest = new ItemStackHandler(1);
        final HybridFiberCableTile extract;
        final HybridFiberCableTile deliver;

        Circuit() {
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(call ->
                    states.getOrDefault(call.getArgument(0), Blocks.AIR.getDefaultState()));
            when(world.getTileEntity(any(BlockPos.class))).thenAnswer(call -> tiles.get(call.getArgument(0)));
            extract = cable(first);
            cable(middle);
            deliver = cable(last);
            inventory(sourcePos, source, EnumFacing.EAST);
            inventory(destPos, dest, EnumFacing.WEST);
            assertTrue(extract.configure(HybridFiberCableTile.EXTRACT, EnumFacing.WEST));
            assertTrue(deliver.configure(HybridFiberCableTile.DELIVER, EnumFacing.EAST));
            assertTrue(deliver.setFilter(new ItemStack(Items.IRON_INGOT)));
        }

        HybridFiberCableTile cable(BlockPos pos) {
            HybridFiberCableTile cable = new HybridFiberCableTile();
            cable.setWorld(world);
            cable.setPos(pos);
            tiles.put(pos, cable);
            states.put(pos, CropManager.HYBRID_FIBER_CABLE.getDefaultState());
            return cable;
        }

        void inventory(BlockPos pos, ItemStackHandler handler, EnumFacing face) {
            TileEntity inventory = mock(TileEntity.class);
            when(inventory.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face)).thenReturn(true);
            when(inventory.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face)).thenReturn(handler);
            tiles.put(pos, inventory);
            states.put(pos, Blocks.CHEST.getDefaultState());
        }
    }

    @Test public void movesOneMatchingItemThroughSidedInventoriesAndLeavesOtherItems() {
        Circuit c = new Circuit();
        c.source.setStackInSlot(0, new ItemStack(Items.GOLD_INGOT, 8));
        c.source.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 4));
        assertTrue(c.extract.transferItem());
        assertEquals(8, c.source.getStackInSlot(0).getCount());
        assertEquals(0, c.source.getStackInSlot(1).getCount());
        assertEquals(4, c.dest.getStackInSlot(0).getCount());
        assertEquals(Items.IRON_INGOT, c.dest.getStackInSlot(0).getItem());
        assertFalse(c.deliver.transferItem());
        assertEquals(4, c.source.getStackInSlot(1).getCount() + c.dest.getStackInSlot(0).getCount());
    }

    @Test public void fullDestinationMissingLinkOrUnloadedChunkLeaveSourceIntact() {
        Circuit c = new Circuit();
        c.source.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 4));
        c.dest.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 64));
        assertFalse(c.extract.transferItem());
        assertEquals(4, c.source.getStackInSlot(0).getCount());
        assertEquals(64, c.dest.getStackInSlot(0).getCount());

        c.dest.setStackInSlot(0, ItemStack.EMPTY);
        c.extract.invalidateNetwork();
        when(c.world.isBlockLoaded(c.middle, false)).thenReturn(false);
        clearInvocations(c.world);
        assertFalse(c.extract.transferItem());
        verify(c.world, never()).getTileEntity(c.middle);
        verify(c.world, never()).getBlockState(c.middle);
        when(c.world.isBlockLoaded(c.middle, false)).thenReturn(true);
        c.tiles.remove(c.middle);
        c.states.remove(c.middle);
        c.extract.invalidateNetwork();
        assertFalse(c.extract.transferItem());
        assertEquals(4, c.source.getStackInSlot(0).getCount());
        assertTrue(c.dest.getStackInSlot(0).isEmpty());
        c.cable(c.middle);
        c.extract.invalidateNetwork();
        assertTrue(c.extract.transferItem());
        assertEquals(4, c.source.getStackInSlot(0).getCount() + c.dest.getStackInSlot(0).getCount());
    }

    @Test public void allowsBranchingAndAcceptsUnfilteredDelivery() {
        Circuit c = new Circuit();
        c.source.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 4));
        c.cable(c.middle.north());
        c.extract.invalidateNetwork();
        assertTrue(c.deliver.setFilter(ItemStack.EMPTY));
        assertTrue(c.extract.transferItem());
        assertTrue(c.source.getStackInSlot(0).isEmpty());
        assertEquals(4, c.dest.getStackInSlot(0).getCount());
    }

    @Test public void refusesAnExactItemWithDifferentNbtAndReturnsAnUnexpectedCommitRejection() {
        Circuit c = new Circuit();
        ItemStack template = new ItemStack(Items.IRON_INGOT);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("batch", "kept");
        template.setTagCompound(tag);
        assertTrue(c.deliver.setFilter(template));
        c.source.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 4));
        assertFalse(c.extract.transferItem());
        assertEquals(4, c.source.getStackInSlot(0).getCount());

        c.source.setStackInSlot(1, template.copy());
        ItemStackHandler rejectionDuringCommit = new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return simulate ? ItemStack.EMPTY : stack;
            }
        };
        c.inventory(c.destPos, rejectionDuringCommit, EnumFacing.WEST);
        assertFalse(c.extract.transferItem());
        assertEquals(1, c.source.getStackInSlot(1).getCount());
        assertEquals(tag, c.source.getStackInSlot(1).getTagCompound());
        assertTrue(rejectionDuringCommit.getStackInSlot(0).isEmpty());
    }

    @Test public void configurationPersistsAsTemplateOnlyAndCorruptModesAreDisabled() {
        Circuit c = new Circuit();
        ItemStack template = new ItemStack(Items.IRON_INGOT, 7);
        NBTTagCompound metadata = new NBTTagCompound();
        metadata.setString("name", "batch1");
        template.setTagCompound(metadata);
        assertTrue(c.deliver.setFilter(template));
        assertEquals(7, template.getCount());
        HybridFiberCableTile restored = new HybridFiberCableTile();
        NBTTagCompound save = c.deliver.writeToNBT(new NBTTagCompound());
        restored.readFromNBT(save);
        assertEquals(HybridFiberCableTile.DELIVER, restored.mode());
        assertEquals(EnumFacing.EAST, restored.face());
        assertEquals(1, restored.filter().getCount());
        assertEquals(metadata, restored.filter().getTagCompound());
        restored.filter().setCount(0);
        assertEquals(1, restored.filter().getCount());
        NBTTagCompound corruptLegacy = new NBTTagCompound();
        corruptLegacy.setInteger("Mode", Integer.MAX_VALUE);
        corruptLegacy.setInteger("Face", -1);
        restored.readFromNBT(corruptLegacy);
        assertEquals(HybridFiberCableTile.OFF, restored.mode());
    }

    @Test public void clientCannotTransferAndCableDoesNotExposeAnItemBuffer() throws Exception {
        Circuit c = new Circuit();
        c.source.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 4));
        Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(c.world, true);
        c.extract.update();
        assertFalse(c.extract.transferItem());
        assertEquals(4, c.source.getStackInSlot(0).getCount());
        assertFalse(c.extract.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null));
        assertNull(c.extract.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.WEST));
    }

    @Test public void legacyDeliveryPreservesMetadataAndNbtAcrossMigration() {
        ItemStack charcoal = new ItemStack(Items.COAL, 7, 1);
        NBTTagCompound sampleTag = new NBTTagCompound();
        sampleTag.setString("batch", "legacy");
        charcoal.setTagCompound(sampleTag);
        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setInteger("Mode", HybridFiberCableTile.DELIVER);
        legacy.setInteger("Face", EnumFacing.SOUTH.getIndex());
        legacy.setTag("Filter", charcoal.writeToNBT(new NBTTagCompound()));
        HybridFiberCableTile tile = new HybridFiberCableTile();
        tile.readFromNBT(legacy);
        tile.readFromNBT(tile.writeToNBT(new NBTTagCompound()));
        HybridFiberConfig.DomainConfig input = tile.config.domain(EnumFacing.SOUTH, false);
        assertTrue(input.inputEnabled);
        assertTrue(CableFilterData.matchesItem(input.filterSlot(), charcoal));
        assertFalse(CableFilterData.matchesItem(input.filterSlot(), new ItemStack(Items.COAL, 1, 1)));
        ItemStack otherMeta = new ItemStack(Items.COAL, 1, 0);
        otherMeta.setTagCompound(sampleTag.copy());
        assertFalse(CableFilterData.matchesItem(input.filterSlot(), otherMeta));
    }

    @Test public void usesGlassFiberConductionAndKeepsSettingsOnlyForTheSameBlock() {
        Circuit c = new Circuit();
        IBlockState state = c.states.get(c.first);
        assertFalse(c.extract.shouldRefresh(c.world, c.first, state, state));
        assertTrue(c.extract.shouldRefresh(c.world, c.first, state, Blocks.AIR.getDefaultState()));
        assertEquals(CableType.glass.loss, c.extract.getConductionLoss(), 0.0);
        assertEquals(CableType.glass.capacity + 1, c.extract.getConductorBreakdownEnergy(), 0.0);
        for (EnumFacing face : EnumFacing.values()) {
            assertTrue(c.extract.acceptsEnergyFrom(null, face));
            assertTrue(c.extract.emitsEnergyTo(null, face));
        }
    }
}
