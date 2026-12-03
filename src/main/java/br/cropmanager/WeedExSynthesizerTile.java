package br.cropmanager;

import ic2.core.ref.FluidName;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Machine 4 (Controller Synthesizer) of the 1x2 Weed-EX factory line.
 * Synthesizes Stabilized Weed Solution into official IC2 Weed-EX using EU.
 */
public final class WeedExSynthesizerTile extends WeedExFactoryMachineTile {
    public int clientDuration = ManagerConfig.synthesizerDuration;

    public WeedExSynthesizerTile() {
        super(ManagerConfig.synthesizerEnergyCapacity, ManagerConfig.synthesizerSinkTier,
                ManagerConfig.synthesizerDuration, ManagerConfig.synthesizerEuPerTick, "synthesizer_ready");
    }

    @Nullable
    static Fluid weedExFluid() {
        return FluidName.weed_ex.hasInstance()
                ? FluidName.weed_ex.getInstance()
                : FluidRegistry.getFluid("ic2weed_ex");
    }

    public final FluidTank input = new FluidTank(ManagerConfig.synthesizerTankCapacity) {
        { setCanDrain(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == CropManager.STABILIZED_WEED_SOLUTION;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final FluidTank weed = new FluidTank(ManagerConfig.synthesizerTankCapacity) {
        { setCanFill(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            Fluid wx = weedExFluid();
            return wx != null && stack != null && stack.getFluid() == wx;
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
                return f != null && f.getFluid() == CropManager.STABILIZED_WEED_SOLUTION;
            }
            if (slot == 1) return isWeedExContainer(stack);
            if (slot == 7) return isBattery(stack);
            return slot >= 3 && slot < 7 && ManagerTile.isIc2Upgrade(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot >= 3 && slot < 7) upgradesDirty = true;
            markDirty();
        }
    };

    private static boolean isWeedExContainer(ItemStack stack) {
        Fluid wx = weedExFluid();
        if (stack.isEmpty() || wx == null) return false;
        FluidTank sample = new FluidTank(1000);
        sample.setFluid(new FluidStack(wx, 1000));
        return FluidUtil.tryFillContainer(stack, sample, 1000, null, false).isSuccess();
    }

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public IFluidTankProperties[] getTankProperties() {
            return new IFluidTankProperties[] {
                    tankProperty(input, true, false),
                    tankProperty(weed, false, true)
            };
        }

        @Override
        public int fill(FluidStack stack, boolean execute) {
            return (stack != null && stack.getFluid() == CropManager.STABILIZED_WEED_SOLUTION)
                    ? input.fill(stack, execute) : 0;
        }

        @Override
        public FluidStack drain(FluidStack stack, boolean execute) {
            Fluid wx = weedExFluid();
            return (wx != null && stack != null && stack.getFluid() == wx)
                    ? weed.drain(stack, execute) : null;
        }

        @Override
        public FluidStack drain(int amount, boolean execute) {
            return weed.drain(amount, execute);
        }
    };

    private IItemHandler exposed() {
        return exposedItems(inventory, 2, 2);
    }

    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return 3; }
    @Override protected int upgradeEndSlot() { return 7; }
    @Override protected int batterySlot() { return 7; }
    @Override protected int baseDuration() { return ManagerConfig.synthesizerDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.synthesizerEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.synthesizerEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.synthesizerSinkTier; }

    @Override
    protected boolean processMachineTick() {
        emptyFluidContainer(inventory, 0, 2, input);
        fillFluidContainer(inventory, 1, 2, weed);
        int inCost = ManagerConfig.synthesizerInputPerRecipe;
        int outYield = ManagerConfig.synthesizerOutputPerRecipe;
        Fluid wx = weedExFluid();
        if (wx == null) {
            condition = "synthesizer_output";
            return false;
        }
        if (input.getFluidAmount() < inCost) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "synthesizer_ingredients";
            return false;
        }
        FluidStack batch = new FluidStack(wx, outYield);
        if (weed.getFluidAmount() + outYield > weed.getCapacity()
                || (weed.getFluid() != null && weed.getFluid().getFluid() != wx)) {
            condition = "synthesizer_output";
            return false;
        }
        if (energy.getEnergyStored() < euPerTick) {
            condition = "synthesizer_energy";
            return false;
        }
        energy.useEnergy(euPerTick);
        progress++;
        condition = "synthesizer_working";
        if (progress >= workTicks) {
            input.drainInternal(inCost, true);
            weed.fillInternal(batch, true);
            progress = 0;
            condition = "synthesizer_ready";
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
        tag.setInteger("Weed", weed.getFluidAmount());
        tag.setInteger("TankCapacity", weed.getCapacity());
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
            weed.setCapacity(cap);
        }
        syncTank(input, CropManager.STABILIZED_WEED_SOLUTION, tag.getInteger("Input"));
        syncTank(weed, weedExFluid(), tag.getInteger("Weed"));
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
        tag.setTag("WeedTank", weed.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        resizeTank(input, ManagerConfig.synthesizerTankCapacity);
        resizeTank(weed, ManagerConfig.synthesizerTankCapacity);
        loadTank(input, CropManager.STABILIZED_WEED_SOLUTION, tag.getCompoundTag("InputTank"));
        loadTank(weed, weedExFluid(), tag.getCompoundTag("WeedTank"));
        readPoweredNBT(tag);
    }

    private static void loadTank(FluidTank tank, @Nullable Fluid fluid, NBTTagCompound tag) {
        FluidStack saved = FluidStack.loadFluidStackFromNBT(tag);
        syncTank(tank, fluid, (fluid != null && saved != null && saved.getFluid() == fluid) ? saved.amount : 0);
    }

    private static void syncTank(FluidTank tank, @Nullable Fluid fluid, int amount) {
        tank.setFluid((fluid != null && amount > 0)
                ? new FluidStack(fluid, Math.min(amount, tank.getCapacity())) : null);
    }

    @Override
    EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{29, 86, 114, 148, 148, 148, 148, 8},
                new int[]{82, 82, 82, 22, 40, 58, 76, 62},
                2, false,
                s -> isBattery(s) ? new int[]{7, 8}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{3, 7}
                        : new int[]{0, 2});
    }
}
