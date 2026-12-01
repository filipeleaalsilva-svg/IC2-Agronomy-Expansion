package br.cropmanager;

import javax.annotation.Nullable;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/** Tier 2 Redstone Diluter, retaining the legacy tile ID. */
public final class GrinGrinderTile extends PoweredMachineTile {
    public static final int DURATION = 100, EU_PER_TICK = 5;
    public int clientDuration = ManagerConfig.grinderDuration;
    public GrinGrinderTile() {
        super(ManagerConfig.grinderEnergyCapacity, 2,
                ManagerConfig.grinderDuration, ManagerConfig.grinderEuPerTick, "grinder_ready");
    }
    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return 3; }
    @Override protected int upgradeEndSlot() { return 7; }
    @Override protected int batterySlot() { return 7; }
    @Override protected int baseDuration() { return ManagerConfig.grinderDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.grinderEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.grinderEnergyCapacity; }
    @Override protected int baseSinkTier() { return 2; }
    static final int BATCH = 250;
    final FluidTank water = tank(FluidRegistry.WATER);
    final FluidTank diluted = tank(CropManager.DILUTED_REDSTONE);

    private FluidTank tank(Fluid accepted) {
        return new FluidTank(8000) {
            @Override public boolean canFillFluidType(FluidStack stack) {
                return stack != null && stack.getFluid() == accepted;
            }
            @Override protected void onContentsChanged() { markDirty(); }
        };
    }

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override public IFluidTankProperties[] getTankProperties() {
            return new IFluidTankProperties[]{tankProperty(water, true, false), tankProperty(diluted, false, true)};
        }
        @Override public int fill(FluidStack stack, boolean execute) { return water.fill(stack, execute); }
        @Override public FluidStack drain(FluidStack stack, boolean execute) { return diluted.drain(stack, execute); }
        @Override public FluidStack drain(int amount, boolean execute) { return diluted.drain(amount, execute); }
    };

    @Override protected boolean processMachineTick() {
        emptyFluidContainer(inventory, 1, 2, water);
        ItemStack input = inventory.getStackInSlot(0);
        if (input.getItem() != Items.REDSTONE || input.getCount() < 2 || water.getFluidAmount() < BATCH) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "grinder_ingredients";
            return false;
        }
        FluidStack batch = new FluidStack(CropManager.DILUTED_REDSTONE, BATCH);
        if (diluted.fill(batch, false) != BATCH) { condition = "grinder_output"; return false; }
        if (!energy.useEnergy(euPerTick)) { condition = "grinder_energy"; return false; }
        condition = "grinder_working";
        if (++progress >= workTicks) {
            inventory.extractItem(0, 2, false);
            water.drain(BATCH, true);
            diluted.fill(batch, true);
            progress = 0;
            condition = "grinder_ready";
        }
        markDirty();
        return true;
    }
    public final ItemStackHandler inventory = new ItemStackHandler(8) {
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 2 || isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == 0) return stack.getItem() == Items.REDSTONE;
            if (slot == 1) {
                FluidStack contents = FluidUtil.getFluidContained(stack);
                return contents != null && contents.getFluid() == FluidRegistry.WATER;
            }
            if (slot == 7) return isBattery(stack);
            return slot >= 3 && slot < 7 && ManagerTile.isIc2Upgrade(stack);
        }
        @Override protected void onContentsChanged(int slot) { if (slot >= 3 && slot < 7) upgradesDirty = true; markDirty(); }
    };

    private IItemHandler exposed() {
        return exposedItems(inventory, 2, 2);
    }
    @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing face) { return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, face); }
    @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing face) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluids);
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(exposed()) : super.getCapability(capability, face);
    }
    @Override public NBTTagCompound guiState() { NBTTagCompound tag = new NBTTagCompound(); tag.setInteger("Water", water.getFluidAmount()); tag.setInteger("Diluted", diluted.getFluidAmount()); tag.setInteger("Work", progress); tag.setInteger("Duration", workTicks); tag.setString("Condition", condition); tag.setDouble("EU", energy.getEnergyStored()); tag.setDouble("Capacity", energy.getCapacity()); tag.setInteger("Tier", energy.getSinkTier()); return tag; }
    @Override public void acceptGuiState(NBTTagCompound tag) { syncTank(water, FluidRegistry.WATER, tag.getInteger("Water")); syncTank(diluted, CropManager.DILUTED_REDSTONE, tag.getInteger("Diluted")); progress = tag.getInteger("Work"); if (tag.getInteger("Duration") > 0) { clientDuration = tag.getInteger("Duration"); workTicks = clientDuration; } condition = tag.getString("Condition"); energy.setCapacity(tag.getDouble("Capacity")); energy.setEnergyStored(tag.getDouble("EU")); energy.setSinkTier(Math.max(1, tag.getInteger("Tier"))); }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) { super.writeToNBT(tag); writePoweredNBT(tag); tag.setTag("WaterTank", water.writeToNBT(new NBTTagCompound())); tag.setTag("DilutedTank", diluted.writeToNBT(new NBTTagCompound())); return tag; }
    @Override public void readFromNBT(NBTTagCompound tag) { super.readFromNBT(tag); readPoweredNBT(tag);
        loadTank(water, FluidRegistry.WATER, tag.getCompoundTag("WaterTank"));
        loadTank(diluted, CropManager.DILUTED_REDSTONE, tag.getCompoundTag("DilutedTank"));
        if (!tag.hasKey("WaterTank")) progress = 0;
    }
    private static void loadTank(FluidTank tank, Fluid fluid, NBTTagCompound tag) {
        FluidStack saved = FluidStack.loadFluidStackFromNBT(tag);
        syncTank(tank, fluid, saved != null && saved.getFluid() == fluid ? saved.amount : 0);
    }
    private static void syncTank(FluidTank tank, Fluid fluid, int amount) {
        tank.setFluid(amount > 0 ? new FluidStack(fluid, Math.min(amount, tank.getCapacity())) : null);
    }
    @Override EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{38, 80, 122, 148, 148, 148, 148, 8},
                new int[]{52, 52, 52, 22, 40, 58, 76, 62},
                2, false,
                s -> isBattery(s) ? new int[]{7, 8} : ManagerTile.isIc2Upgrade(s) ? new int[]{3, 7} : new int[]{0, 2});
    }
}
