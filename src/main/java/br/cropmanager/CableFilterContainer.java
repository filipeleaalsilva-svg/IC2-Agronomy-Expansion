package br.cropmanager;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * Server/client container for editing a {@link CableFilterItem} held in the player's inventory.
 * Locks the active filter slot against movement to prevent duplication or desynchronization.
 */
public final class CableFilterContainer extends Container {
    final EntityPlayer player;
    final int heldSlot;
    final CableFilterData.FilterKind kind;

    public CableFilterContainer(InventoryPlayer inv, int heldSlot) {
        this.player = inv.player;
        this.heldSlot = heldSlot;
        ItemStack stack = heldStack();
        this.kind = stack.getItem() instanceof CableFilterItem
                ? ((CableFilterItem) stack.getItem()).kind
                : CableFilterData.FilterKind.ITEM_BASIC;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 108 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(inv, col, 8 + col * 18, 166));
        }
    }

    ItemStack heldStack() {
        if (heldSlot < 0 || heldSlot >= player.inventory.getSizeInventory()) return ItemStack.EMPTY;
        return player.inventory.getStackInSlot(heldSlot);
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p != player || !p.isEntityAlive()) return false;
        ItemStack s = heldStack();
        return !s.isEmpty() && s.getItem() instanceof CableFilterItem
                && ((CableFilterItem) s.getItem()).kind == kind;
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer p) {
        if (slotId >= 0 && slotId < inventorySlots.size()) {
            Slot slot = inventorySlots.get(slotId);
            if (slot != null && slot.inventory == p.inventory && slot.getSlotIndex() == heldSlot) {
                return ItemStack.EMPTY;
            }
        }
        if (clickType == ClickType.SWAP && dragType == heldSlot) {
            return ItemStack.EMPTY;
        }
        return super.slotClick(slotId, dragType, clickType, p);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        return ItemStack.EMPTY;
    }

    void applyToggleFlag(int flagIndex) {
        ItemStack filter = heldStack();
        if (filter.isEmpty()) return;
        CableFilterData data = CableFilterData.read(filter, kind);
        if (flagIndex == 0 && kind.supportsBlacklist) data.blacklist = !data.blacklist;
        else if (flagIndex == 1 && kind.supportsOreDict) data.checkOreDict = !data.checkOreDict;
        else if (flagIndex == 2 && kind.supportsMeta) data.checkMeta = !data.checkMeta;
        else if (flagIndex == 3 && kind.supportsNbt) data.checkNbt = !data.checkNbt;
        CableFilterData.write(filter, data);
        player.inventory.markDirty();
    }

    void applyGhostSlot(int slotIndex, ItemStack itemSample, @Nullable FluidStack fluidSample) {
        if (slotIndex < 0 || slotIndex >= kind.slotCount) return;
        ItemStack filter = heldStack();
        if (filter.isEmpty()) return;
        CableFilterData data = CableFilterData.read(filter, kind);
        if (kind.itemFilter) {
            if (itemSample.isEmpty()) {
                data.itemSlots[slotIndex] = ItemStack.EMPTY;
            } else {
                ItemStack copy = itemSample.copy();
                copy.setCount(1);
                data.itemSlots[slotIndex] = copy;
            }
        } else {
            data.fluidSlots[slotIndex] = (fluidSample == null || fluidSample.getFluid() == null)
                    ? null : new FluidStack(fluidSample.getFluid(), 1, fluidSample.tag != null ? fluidSample.tag.copy() : null);
        }
        CableFilterData.write(filter, data);
        player.inventory.markDirty();
    }

    void applyLimitDelta(int slotIndex, int delta) {
        if (!kind.supportsLimit || slotIndex < 0 || slotIndex >= kind.slotCount) return;
        ItemStack filter = heldStack();
        if (filter.isEmpty()) return;
        CableFilterData data = CableFilterData.read(filter, kind);
        data.limits[slotIndex] = CableFilterData.clampLimit(data.limits[slotIndex] + delta);
        CableFilterData.write(filter, data);
        player.inventory.markDirty();
    }
}
