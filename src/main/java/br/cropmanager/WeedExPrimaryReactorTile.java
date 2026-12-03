package br.cropmanager;

import javax.annotation.Nullable;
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
 * Machine 2 (Primary Agitated Glass Reactor) of the 1x2 Weed-EX factory line.
 * Reacts Raw Weed Solution + Water into Agitated Weed Solution using EU.
 */
public final class WeedExPrimaryReactorTile extends WeedExFactoryMachineTile {
    public int clientDuration = ManagerConfig.primaryReactorDuration;

    public WeedExPrimaryReactorTile() {
        super(ManagerConfig.primaryReactorEnergyCapacity, ManagerConfig.primaryReactorSinkTier,
                ManagerConfig.primaryReactorDuration, ManagerConfig.primaryReactorEuPerTick, "primary_ready");
    }

    public final FluidTank input = new FluidTank(ManagerConfig.primaryReactorTankCapacity) {
        { setCanDrain(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == CropManager.RAW_WEED_SOLUTION;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final FluidTank water = new FluidTank(ManagerConfig.primaryReactorTankCapacity) {
        { setCanDrain(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == FluidRegistry.WATER;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final FluidTank output = new FluidTank(ManagerConfig.primaryReactorTankCapacity) {
        { setCanFill(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == CropManager.AGITATED_WEED_SOLUTION;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final ItemStackHandler inventory = new ItemStackHandler(8) {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 2 || isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == 0) {
                FluidStack f = fluidInSingleItem(stack);
                return f != null && f.getFluid() == CropManager.RAW_WEED_SOLUTION;
            }
            if (slot == 1) {
                FluidStack f = fluidInSingleItem(stack);
                return f != null && f.getFluid() == FluidRegistry.WATER;
            }
            if (slot == 7) return isBattery(stack);
            return slot >= 3 && slot < 7 && ManagerTile.isIc2Upgrade(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot >= 3 && slot < 7) upgradesDirty = true;
            markDirty();
        }
    };

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public IFluidTankProperties[] getTankProperties() {
            return new IFluidTankProperties[] {
                    tankProperty(input, true, false),
                    tankProperty(water, true, false),
                    tankProperty(output, false, true)
            };
        }

        @Override
        public int fill(FluidStack stack, boolean execute) {
            if (stack == null || stack.getFluid() == null) return 0;
            if (stack.getFluid() == CropManager.RAW_WEED_SOLUTION) return input.fill(stack, execute);
            if (stack.getFluid() == FluidRegistry.WATER) return water.fill(stack, execute);
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack stack, boolean execute) {
            return (stack != null && stack.getFluid() == CropManager.AGITATED_WEED_SOLUTION)
                    ? output.drain(stack, execute) : null;
        }

        @Override
        public FluidStack drain(int amount, boolean execute) {
            return output.drain(amount, execute);
        }
    };

    private IItemHandler exposed() {
        return exposedItems(inventory, 2, 2);
    }

    @Nullable
    @Override
    public FluidStack visibleFluid() {
        if (world != null && world.isRemote && clientVisibleFluid != null) return clientVisibleFluid;
        if (output.getFluidAmount() > 0) return output.getFluid();
        if (input.getFluidAmount() > 0) return input.getFluid();
        if (water.getFluidAmount() > 0) return water.getFluid();
        return null;
    }

    @Override
    public int visibleCapacity() {
        if (world != null && world.isRemote && clientVisibleCapacity > 0) return clientVisibleCapacity;
        return output.getCapacity();
    }

    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return 3; }
    @Override protected int upgradeEndSlot() { return 7; }
    @Override protected int batterySlot() { return 7; }
    @Override protected int baseDuration() { return ManagerConfig.primaryReactorDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.primaryReactorEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.primaryReactorEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.primaryReactorSinkTier; }

    @Override
    protected boolean processMachineTick() {
        emptyFluidContainer(inventory, 0, 2, input);
        emptyFluidContainer(inventory, 1, 2, water);
        int inCost = ManagerConfig.primaryReactorInputPerRecipe;
        int waterCost = ManagerConfig.primaryReactorWaterPerRecipe;
        int outYield = ManagerConfig.primaryReactorOutputPerRecipe;

        if (input.getFluidAmount() < inCost || water.getFluidAmount() < waterCost) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "primary_ingredients";
            return false;
        }
        FluidStack batch = new FluidStack(CropManager.AGITATED_WEED_SOLUTION, outYield);
        if (output.getFluidAmount() + outYield > output.getCapacity()
                || (output.getFluid() != null && output.getFluid().getFluid() != CropManager.AGITATED_WEED_SOLUTION)) {
            condition = "primary_output";
            return false;
        }
        if (energy.getEnergyStored() < euPerTick) {
            condition = "primary_energy";
            return false;
        }
        energy.useEnergy(euPerTick);
        progress++;
        condition = "primary_working";
        if (progress >= workTicks) {
            input.drainInternal(inCost, true);
            water.drainInternal(waterCost, true);
            output.fillInternal(batch, true);
            progress = 0;
            condition = "primary_ready";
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
        tag.setInteger("Input", input.getFluidAmount());
        tag.setInteger("Water", water.getFluidAmount());
        tag.setInteger("Output", output.getFluidAmount());
        tag.setInteger("TankCapacity", output.getCapacity());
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
            input.setCapacity(cap);
            water.setCapacity(cap);
            output.setCapacity(cap);
        }
        syncTank(input, CropManager.RAW_WEED_SOLUTION, tag.getInteger("Input"));
        syncTank(water, FluidRegistry.WATER, tag.getInteger("Water"));
        syncTank(output, CropManager.AGITATED_WEED_SOLUTION, tag.getInteger("Output"));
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
        tag.setTag("InputTank", input.writeToNBT(new NBTTagCompound()));
        tag.setTag("WaterTank", water.writeToNBT(new NBTTagCompound()));
        tag.setTag("OutputTank", output.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        resizeTank(input, ManagerConfig.primaryReactorTankCapacity);
        resizeTank(water, ManagerConfig.primaryReactorTankCapacity);
        resizeTank(output, ManagerConfig.primaryReactorTankCapacity);
        loadTank(input, CropManager.RAW_WEED_SOLUTION, tag.getCompoundTag("InputTank"));
        loadTank(water, FluidRegistry.WATER, tag.getCompoundTag("WaterTank"));
        loadTank(output, CropManager.AGITATED_WEED_SOLUTION, tag.getCompoundTag("OutputTank"));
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
                new int[]{29, 51, 86, 148, 148, 148, 148, 8},
                new int[]{82, 82, 82, 22, 40, 58, 76, 62},
                2, false,
                s -> isBattery(s) ? new int[]{7, 8}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{3, 7}
                        : new int[]{0, 2});
    }
}
