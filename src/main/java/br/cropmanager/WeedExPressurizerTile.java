package br.cropmanager;

import ic2.core.ref.FluidName;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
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
 * Machine 5 (Output Pressurizer Condenser) of the 1x2 Weed-EX factory line.
 * Buffers up to 32B of IC2 Weed-EX, fills containers, and actively pumps to connected neighbors.
 */
public final class WeedExPressurizerTile extends WeedExFactoryMachineTile {
    public int clientDuration = ManagerConfig.pressurizerDuration;

    public WeedExPressurizerTile() {
        super(ManagerConfig.pressurizerEnergyCapacity, ManagerConfig.pressurizerSinkTier,
                ManagerConfig.pressurizerDuration, ManagerConfig.pressurizerEuPerTick, "pressurizer_ready");
    }

    @Nullable
    static Fluid weedExFluid() {
        return FluidName.weed_ex.hasInstance()
                ? FluidName.weed_ex.getInstance()
                : FluidRegistry.getFluid("ic2weed_ex");
    }

    public final FluidTank weed = new FluidTank(ManagerConfig.pressurizerTankCapacity) {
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
            Fluid wx = weedExFluid();
            if (slot == 0) {
                FluidStack f = fluidInSingleItem(stack);
                return wx != null && f != null && f.getFluid() == wx;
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
            return new IFluidTankProperties[] { tankProperty(weed, true, true) };
        }

        @Override
        public int fill(FluidStack stack, boolean execute) {
            Fluid wx = weedExFluid();
            return (wx != null && stack != null && stack.getFluid() == wx) ? weed.fill(stack, execute) : 0;
        }

        @Override
        public FluidStack drain(FluidStack stack, boolean execute) {
            Fluid wx = weedExFluid();
            return (wx != null && stack != null && stack.getFluid() == wx) ? weed.drain(stack, execute) : null;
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
    @Override protected int baseDuration() { return ManagerConfig.pressurizerDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.pressurizerEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.pressurizerEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.pressurizerSinkTier; }

    @Override
    protected boolean processMachineTick() {
        emptyFluidContainer(inventory, 0, 2, weed);
        fillFluidContainer(inventory, 1, 2, weed);

        if (weed.getFluidAmount() <= 0) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "pressurizer_empty";
            return false;
        }
        if (!hasAcceptingNeighbor()) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "pressurizer_ready";
            return false;
        }
        if (energy.getEnergyStored() < euPerTick) {
            condition = "pressurizer_energy";
            return false;
        }
        energy.useEnergy(euPerTick);
        progress++;
        condition = "pressurizer_pumping";
        if (progress >= workTicks) {
            pumpToNeighbors();
            progress = 0;
            condition = "pressurizer_ready";
        }
        markDirty();
        return true;
    }

    private boolean hasAcceptingNeighbor() {
        if (world == null || pos == null) return false;
        FluidStack sample = weed.getFluid();
        if (sample == null || sample.amount <= 0) return false;
        FluidStack probe = new FluidStack(sample.getFluid(), Math.min(sample.amount, ManagerConfig.pressurizerTransferPerCycle));
        for (BlockPos origin : new BlockPos[] { pos, pos.up() }) {
            for (EnumFacing face : EnumFacing.VALUES) {
                BlockPos targetPos = origin.offset(face);
                if (targetPos.equals(pos) || targetPos.equals(pos.up())) continue;
                if (targetPos.getY() < 0 || targetPos.getY() >= world.getHeight() || !world.isBlockLoaded(targetPos, false)) {
                    continue;
                }
                TileEntity te = world.getTileEntity(targetPos);
                if (te == null || te instanceof WeedExFactoryTopTile) continue;
                IFluidHandler handler = te.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
                if (handler != null && handler.fill(probe, false) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private void pumpToNeighbors() {
        if (world == null || pos == null) return;
        int remaining = Math.min(weed.getFluidAmount(), ManagerConfig.pressurizerTransferPerCycle);
        if (remaining <= 0 || weed.getFluid() == null) return;
        Fluid fluid = weed.getFluid().getFluid();
        for (BlockPos origin : new BlockPos[] { pos, pos.up() }) {
            for (EnumFacing face : EnumFacing.VALUES) {
                if (remaining <= 0) return;
                BlockPos targetPos = origin.offset(face);
                if (targetPos.equals(pos) || targetPos.equals(pos.up())) continue;
                if (targetPos.getY() < 0 || targetPos.getY() >= world.getHeight() || !world.isBlockLoaded(targetPos, false)) {
                    continue;
                }
                TileEntity te = world.getTileEntity(targetPos);
                if (te == null || te instanceof WeedExFactoryTopTile) continue;
                IFluidHandler handler = te.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
                if (handler == null) continue;
                int filled = handler.fill(new FluidStack(fluid, remaining), true);
                if (filled > 0) {
                    weed.drainInternal(filled, true);
                    remaining -= filled;
                }
            }
        }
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
        if (cap > 0) weed.setCapacity(cap);
        Fluid wx = weedExFluid();
        int amt = tag.getInteger("Weed");
        weed.setFluid((wx != null && amt > 0) ? new FluidStack(wx, Math.min(amt, weed.getCapacity())) : null);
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
        tag.setTag("WeedTank", weed.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        resizeTank(weed, ManagerConfig.pressurizerTankCapacity);
        Fluid wx = weedExFluid();
        FluidStack saved = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("WeedTank"));
        weed.setFluid((wx != null && saved != null && saved.getFluid() == wx)
                ? new FluidStack(wx, Math.min(saved.amount, weed.getCapacity())) : null);
        readPoweredNBT(tag);
    }

    @Override
    EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{34, 86, 114, 148, 148, 148, 148, 8},
                new int[]{82, 82, 82, 22, 40, 58, 76, 62},
                2, false,
                s -> isBattery(s) ? new int[]{7, 8}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{3, 7}
                        : new int[]{0, 2});
    }
}
