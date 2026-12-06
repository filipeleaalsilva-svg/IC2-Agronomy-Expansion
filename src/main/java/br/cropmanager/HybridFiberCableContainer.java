package br.cropmanager;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Container for {@link HybridFiberCableTile} (GUI IDs 29..34).
 * Exposes 3 dynamic slots (0 = Filter, 1..2 = Upgrades) mapped to the currently selected
 * {@link EnumFacing} and domain tab (Item vs Fluid), keeping a fixed 39-slot layout.
 */
public final class HybridFiberCableContainer extends Container {
    final HybridFiberCableTile cable;
    EnumFacing activeFace;
    boolean fluidTab;

    public HybridFiberCableContainer(InventoryPlayer inv, HybridFiberCableTile cable, EnumFacing initialFace) {
        this.cable = cable;
        this.activeFace = initialFace != null ? initialFace : EnumFacing.NORTH;

        IItemHandlerModifiable dynamicHandler = new IItemHandlerModifiable() {
            private HybridFiberConfig.DomainConfig activeDomain() {
                return cable.config.domain(activeFace, fluidTab);
            }

            @Override
            public void setStackInSlot(int slot, ItemStack stack) {
                activeDomain().slots.setStackInSlot(slot, stack);
                cable.invalidateNetwork();
                cable.markDirty();
            }

            @Override public int getSlots() { return 3; }
            @Override public ItemStack getStackInSlot(int slot) { return activeDomain().slots.getStackInSlot(slot); }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                ItemStack res = activeDomain().slots.insertItem(slot, stack, simulate);
                if (!simulate && res.getCount() != stack.getCount()) {
                    cable.invalidateNetwork();
                    cable.markDirty();
                }
                return res;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                ItemStack res = activeDomain().slots.extractItem(slot, amount, simulate);
                if (!simulate && !res.isEmpty()) {
                    cable.invalidateNetwork();
                    cable.markDirty();
                }
                return res;
            }

            @Override public int getSlotLimit(int slot) { return activeDomain().slots.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return activeDomain().slots.isItemValid(slot, stack); }
        };

        // Slot 0: Input Filter slot (left panel); Slots 1..2: Output Upgrade slots (right panel)
        addSlotToContainer(new SlotItemHandler(dynamicHandler, 0, 49, 96) {
            @Override public boolean isItemValid(ItemStack stack) { return dynamicHandler.isItemValid(0, stack); }
            @Override public int getSlotStackLimit() { return 1; }
        });
        addSlotToContainer(new SlotItemHandler(dynamicHandler, 1, 144, 91) {
            @Override public boolean isItemValid(ItemStack stack) { return dynamicHandler.isItemValid(1, stack); }
        });
        addSlotToContainer(new SlotItemHandler(dynamicHandler, 2, 165, 91) {
            @Override public boolean isItemValid(ItemStack stack) { return dynamicHandler.isItemValid(2, stack); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(inv, col + row * 9 + 9, 40 + col * 18, 133 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(inv, col, 40 + col * 18, 191));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return cable.usable(player);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (net.minecraft.inventory.IContainerListener listener : listeners) {
            if (listener instanceof EntityPlayerMP) {
                ManagerNetwork.CHANNEL.sendTo(
                        new ManagerNetwork.CableState(cable.getPos(), windowId, cable.writeToNBT(new net.minecraft.nbt.NBTTagCompound())),
                        (EntityPlayerMP) listener);
            }
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!mergeItemStack(stack, 3, inventorySlots.size(), true)) return ItemStack.EMPTY;
        } else {
            HybridFiberConfig.DomainConfig dc = cable.config.domain(activeFace, fluidTab);
            if (dc.slots.isItemValid(0, stack)) {
                if (!mergeItemStack(stack, 0, 1, false)) return ItemStack.EMPTY;
            } else if (dc.slots.isItemValid(1, stack) || dc.slots.isItemValid(2, stack)) {
                if (!mergeItemStack(stack, 1, 3, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return copy;
    }
}
