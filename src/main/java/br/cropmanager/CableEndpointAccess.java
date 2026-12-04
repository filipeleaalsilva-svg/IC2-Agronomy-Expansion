package br.cropmanager;

import ic2.core.block.TileEntityBlock;
import ic2.core.block.TileEntityInventory;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/**
 * Resolves {@link IItemHandler} and {@link IFluidHandler} for adjacent endpoints,
 * enabling simultaneous input and output on the same face for both IC2 machines and
 * Crop Manager blocks/multiblocks.
 */
final class CableEndpointAccess {
    private CableEndpointAccess() {}

    @Nullable
    static IItemHandler resolveItemHandler(@Nullable TileEntity tile, EnumFacing targetSide) {
        if (tile == null || tile.isInvalid() || tile instanceof HybridFiberCableTile) return null;
        if (tile instanceof TileEntityInventory) {
            return new Ic2OmniItemHandler((TileEntityInventory) tile);
        }
        IItemHandler port = resolveMultiblockItemPort(tile);
        if (port != null) return port;
        IItemHandler sided = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, targetSide);
        return sided != null ? sided : tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
    }

    @Nullable
    static IFluidHandler resolveFluidHandler(@Nullable TileEntity tile, EnumFacing targetSide) {
        if (tile == null || tile.isInvalid() || tile instanceof HybridFiberCableTile) return null;
        IFluidHandler port = resolveMultiblockFluidPort(tile);
        if (port != null) return port;
        if (tile instanceof TileEntityBlock) {
            return new Ic2OmniFluidHandler((TileEntityBlock) tile, targetSide);
        }
        IFluidHandler sided = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, targetSide);
        return sided != null ? sided : tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
    }

    @Nullable
    private static IItemHandler resolveMultiblockItemPort(TileEntity tile) {
        if (tile instanceof StorageCasingTile) {
            StorageMultiblock master = ((StorageCasingTile) tile).controller();
            if (master != null && master.isFormed()) {
                return master.getPortCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            }
        } else if (tile instanceof StorageMultiblock && ((StorageMultiblock) tile).isFormed()) {
            return ((StorageMultiblock) tile).getPortCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        }
        return null;
    }

    @Nullable
    private static IFluidHandler resolveMultiblockFluidPort(TileEntity tile) {
        if (tile instanceof StorageCasingTile) {
            StorageMultiblock master = ((StorageCasingTile) tile).controller();
            if (master != null && master.isFormed()) {
                return master.getPortCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
            }
        } else if (tile instanceof ReservoirCasingTile) {
            AgriculturalReservoirTile master = ((ReservoirCasingTile) tile).controller();
            if (master != null && master.formed) {
                return master.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
            }
        } else if (tile instanceof StorageMultiblock && ((StorageMultiblock) tile).isFormed()) {
            return ((StorageMultiblock) tile).getPortCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
        }
        return null;
    }

    /**
     * Exposes an IC2 {@link TileEntityInventory} so input slots accept insertion and output slots
     * allow extraction from any face, bypassing {@code preferredSide} restrictions while still
     * respecting IC2 slot input/output rules.
     */
    private static final class Ic2OmniItemHandler implements IItemHandler {
        private final TileEntityInventory inv;

        Ic2OmniItemHandler(TileEntityInventory inv) {
            this.inv = inv;
        }

        @Override
        public int getSlots() {
            return inv.getSizeInventory();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inv.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || slot < 0 || slot >= inv.getSizeInventory()) return stack;
            if (!inv.isItemValidForSlot(slot, stack)) return stack;
            ItemStack existing = inv.getStackInSlot(slot);
            int limit = Math.min(stack.getMaxStackSize(), inv.getInventoryStackLimit());
            if (!existing.isEmpty()) {
                if (existing.getItem() != stack.getItem()
                        || existing.getMetadata() != stack.getMetadata()
                        || !ItemStack.areItemStackTagsEqual(existing, stack)) {
                    return stack;
                }
                limit -= existing.getCount();
            }
            if (limit <= 0) return stack;
            int toInsert = Math.min(stack.getCount(), limit);
            if (!simulate) {
                if (existing.isEmpty()) {
                    ItemStack placed = stack.copy();
                    placed.setCount(toInsert);
                    inv.setInventorySlotContents(slot, placed);
                } else {
                    ItemStack grown = existing.copy();
                    grown.grow(toInsert);
                    inv.setInventorySlotContents(slot, grown);
                }
                inv.markDirty();
            }
            if (toInsert >= stack.getCount()) return ItemStack.EMPTY;
            ItemStack rem = stack.copy();
            rem.shrink(toInsert);
            return rem;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || slot < 0 || slot >= inv.getSizeInventory()) return ItemStack.EMPTY;
            ItemStack existing = inv.getStackInSlot(slot);
            if (existing.isEmpty() || !canExtractAnyFace(slot, existing)) return ItemStack.EMPTY;
            int toTake = Math.min(amount, existing.getCount());
            if (simulate) {
                ItemStack sim = existing.copy();
                sim.setCount(toTake);
                return sim;
            }
            ItemStack taken = inv.decrStackSize(slot, toTake);
            if (!taken.isEmpty()) inv.markDirty();
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inv.getInventoryStackLimit();
        }

        private boolean canExtractAnyFace(int slot, ItemStack stack) {
            for (EnumFacing face : EnumFacing.VALUES) {
                if (inv.canExtractItem(slot, stack, face)) return true;
            }
            return false;
        }
    }

    /**
     * Wraps an IC2 {@link TileEntityBlock}'s {@link IFluidHandler} capabilities so both filling
     * input tanks and draining output tanks work from the same cable face.
     */
    private static final class Ic2OmniFluidHandler implements IFluidHandler {
        private final TileEntityBlock block;
        private final EnumFacing primarySide;

        Ic2OmniFluidHandler(TileEntityBlock block, EnumFacing primarySide) {
            this.block = block;
            this.primarySide = primarySide;
        }

        private List<IFluidHandler> handlers() {
            List<IFluidHandler> list = new ArrayList<>(7);
            IFluidHandler primary = block.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, primarySide);
            if (primary != null) list.add(primary);
            for (EnumFacing face : EnumFacing.VALUES) {
                if (face == primarySide) continue;
                IFluidHandler h = block.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face);
                if (h != null) list.add(h);
            }
            return list;
        }

        @Override
        public IFluidTankProperties[] getTankProperties() {
            IFluidHandler primary = block.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, primarySide);
            if (primary != null) return primary.getTankProperties();
            return new IFluidTankProperties[0];
        }

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            if (resource == null || resource.amount <= 0) return 0;
            for (IFluidHandler h : handlers()) {
                int filled = h.fill(resource, doFill);
                if (filled > 0) return filled;
            }
            return 0;
        }

        @Override
        @Nullable
        public FluidStack drain(FluidStack resource, boolean doDrain) {
            if (resource == null || resource.amount <= 0) return null;
            for (IFluidHandler h : handlers()) {
                FluidStack drained = h.drain(resource, doDrain);
                if (drained != null && drained.amount > 0) return drained;
            }
            return null;
        }

        @Override
        @Nullable
        public FluidStack drain(int maxDrain, boolean doDrain) {
            if (maxDrain <= 0) return null;
            for (IFluidHandler h : handlers()) {
                FluidStack drained = h.drain(maxDrain, doDrain);
                if (drained != null && drained.amount > 0) return drained;
            }
            return null;
        }
    }
}
