package br.cropmanager;

import ic2.api.item.IC2Items;
import javax.annotation.Nullable;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Machine 1 (Thermal Crusher with Hopper) of the 1x2 Weed-EX factory line.
 * Converts 1x Grin Powder + 1x Redstone + Water into Raw Weed Solution using EU.
 */
public final class WeedExCrusherTile extends WeedExFactoryMachineTile {
    public int clientDuration = ManagerConfig.crusherDuration;

    public WeedExCrusherTile() {
        super(ManagerConfig.crusherEnergyCapacity, ManagerConfig.crusherSinkTier,
                ManagerConfig.crusherDuration, ManagerConfig.crusherEuPerTick, "crusher_ready");
    }

    public final FluidTank water = new FluidTank(ManagerConfig.crusherTankCapacity) {
        { setCanDrain(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == FluidRegistry.WATER;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final FluidTank slurry = new FluidTank(ManagerConfig.crusherTankCapacity) {
        { setCanFill(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == CropManager.RAW_WEED_SOLUTION;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final ItemStackHandler inventory = new ItemStackHandler(9) {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 3 || isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == 0) {
                ItemStack grin = IC2Items.getItem("crop_res", "grin_powder");
                return grin != null && !grin.isEmpty() && ItemStack.areItemsEqual(stack, grin);
            }
            if (slot == 1) return stack.getItem() == Items.REDSTONE;
            if (slot == 2) {
                FluidStack fluid = fluidInSingleItem(stack);
                return fluid != null && fluid.getFluid() == FluidRegistry.WATER;
            }
            if (slot == 8) return isBattery(stack);
            return slot >= 4 && slot < 8 && ManagerTile.isIc2Upgrade(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot >= 4 && slot < 8) upgradesDirty = true;
            markDirty();
        }
    };

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public IFluidTankProperties[] getTankProperties() {
            return new IFluidTankProperties[] {
                    tankProperty(water, true, false),
                    tankProperty(slurry, false, true)
            };
        }

        @Override
        public int fill(FluidStack stack, boolean execute) {
            return (stack != null && stack.getFluid() == FluidRegistry.WATER) ? water.fill(stack, execute) : 0;
        }

        @Override
        public FluidStack drain(FluidStack stack, boolean execute) {
            return (stack != null && stack.getFluid() == CropManager.RAW_WEED_SOLUTION) ? slurry.drain(stack, execute) : null;
        }

        @Override
        public FluidStack drain(int amount, boolean execute) {
            return slurry.drain(amount, execute);
        }
    };

    private IItemHandler exposed() {
        return exposedItems(inventory, 3, 3);
    }

    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return 4; }
    @Override protected int upgradeEndSlot() { return 8; }
    @Override protected int batterySlot() { return 8; }
    @Override protected int baseDuration() { return ManagerConfig.crusherDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.crusherEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.crusherEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.crusherSinkTier; }

    @Override
    protected boolean processMachineTick() {
        emptyFluidContainer(inventory, 2, 3, water);
        ItemStack grin = inventory.getStackInSlot(0);
        ItemStack redstone = inventory.getStackInSlot(1);
        if (grin.isEmpty() || redstone.isEmpty()) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "crusher_ingredients";
            return false;
        }
        int waterCost = ManagerConfig.crusherWaterPerRecipe;
        int outYield = ManagerConfig.crusherOutputPerRecipe;
        if (water.getFluidAmount() < waterCost) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "crusher_water";
            return false;
        }
        FluidStack batch = new FluidStack(CropManager.RAW_WEED_SOLUTION, outYield);
        if (slurry.getFluidAmount() + outYield > slurry.getCapacity()
                || (slurry.getFluid() != null && slurry.getFluid().getFluid() != CropManager.RAW_WEED_SOLUTION)) {
            condition = "crusher_output";
            return false;
        }
        if (energy.getEnergyStored() < euPerTick) {
            condition = "crusher_energy";
            return false;
        }
        energy.useEnergy(euPerTick);
        progress++;
        condition = "crusher_working";
        if (progress >= workTicks) {
            inventory.extractItem(0, 1, false);
            inventory.extractItem(1, 1, false);
            water.drainInternal(waterCost, true);
            slurry.fillInternal(batch, true);
            progress = 0;
            condition = "crusher_ready";
        }
        markDirty();
        return true;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing face) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || super.hasCapability(capability, face);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing face) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(exposed());
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluids);
        }
        return super.getCapability(capability, face);
    }

    @Override
    public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Water", water.getFluidAmount());
        tag.setInteger("Slurry", slurry.getFluidAmount());
        tag.setInteger("TankCapacity", water.getCapacity());
        tag.setInteger("Work", progress);
        tag.setInteger("Duration", workTicks);
        tag.setString("Condition", condition);
        tag.setDouble("EU", energy.getEnergyStored());
        tag.setDouble("Capacity", energy.getCapacity());
        tag.setDouble("EuPerTick", euPerTick);
        tag.setInteger("Tier", energy.getSinkTier());
        return tag;
    }

    @Override
    public void acceptGuiState(NBTTagCompound tag) {
        int cap = tag.getInteger("TankCapacity");
        if (cap > 0) {
            water.setCapacity(cap);
            slurry.setCapacity(cap);
        }
        syncTank(water, FluidRegistry.WATER, tag.getInteger("Water"));
        syncTank(slurry, CropManager.RAW_WEED_SOLUTION, tag.getInteger("Slurry"));
        progress = tag.getInteger("Work");
        if (tag.getInteger("Duration") > 0) {
            clientDuration = tag.getInteger("Duration");
            workTicks = clientDuration;
        }
        condition = tag.getString("Condition");
        energy.setCapacity(tag.getDouble("Capacity"));
        energy.setEnergyStored(tag.getDouble("EU"));
        if (tag.hasKey("EuPerTick")) euPerTick = tag.getDouble("EuPerTick");
        energy.setSinkTier(Math.max(1, tag.getInteger("Tier")));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        writePoweredNBT(tag);
        tag.setTag("WaterTank", water.writeToNBT(new NBTTagCompound()));
        tag.setTag("SlurryTank", slurry.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        resizeTank(water, ManagerConfig.crusherTankCapacity);
        resizeTank(slurry, ManagerConfig.crusherTankCapacity);
        loadTank(water, FluidRegistry.WATER, tag.getCompoundTag("WaterTank"));
        loadTank(slurry, CropManager.RAW_WEED_SOLUTION, tag.getCompoundTag("SlurryTank"));
        readPoweredNBT(tag);
    }

    private static void loadTank(FluidTank tank, Fluid fluid, NBTTagCompound tag) {
        FluidStack saved = FluidStack.loadFluidStackFromNBT(tag);
        syncTank(tank, fluid, (saved != null && saved.getFluid() == fluid) ? saved.amount : 0);
    }

    private static void syncTank(FluidTank tank, Fluid fluid, int amount) {
        tank.setFluid(amount > 0 ? new FluidStack(fluid, Math.min(amount, tank.getCapacity())) : null);
    }

    @Override
    EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{56, 78, 56, 86, 148, 148, 148, 148, 8},
                new int[]{34, 34, 72, 72, 22, 40, 58, 76, 62},
                3, false,
                s -> isBattery(s) ? new int[]{8, 9}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{4, 8}
                        : new int[]{0, 3});
    }
}
