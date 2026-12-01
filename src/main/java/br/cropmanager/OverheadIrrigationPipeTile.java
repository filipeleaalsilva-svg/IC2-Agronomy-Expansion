package br.cropmanager;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nullable;

/**
 * Tile entity for the slim overhead irrigation rail ({@link OverheadIrrigationPipeBlock}).
 * Buffers up to 1,000 mB of water and equalizes/pushes water to connected rails and
 * {@link HangingSprinklerTile} units.
 */
public class OverheadIrrigationPipeTile extends TileEntity implements ITickable {
    public static final int CAPACITY_MB = 1000;
    public static final int TRANSFER_RATE_MB = 125;

    final FluidTank tank = new FluidTank(CAPACITY_MB) {
        @Override
        public boolean canFillFluidType(FluidStack fluid) {
            return fluid != null && fluid.getFluid() == FluidRegistry.WATER;
        }
    };

    private int tickCounter;

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (++tickCounter % 5 != 0) return;
        distributeWater();
    }

    /** Equalizes water with neighboring overhead rails and pushes water into hanging sprinklers. */
    public void distributeWater() {
        if (world == null || tank.getFluidAmount() <= 0) return;
        for (EnumFacing side : EnumFacing.VALUES) {
            if (tank.getFluidAmount() <= 0) break;
            BlockPos neighborPos = pos.offset(side);
            if (!world.isBlockLoaded(neighborPos)) continue;
            TileEntity neighbor = world.getTileEntity(neighborPos);
            if (neighbor == null || neighbor.isInvalid()) continue;

            if (neighbor instanceof HangingSprinklerTile) {
                IFluidHandler dst = neighbor.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
                if (dst != null) {
                    transferWater(tank, dst, TRANSFER_RATE_MB);
                }
            } else if (neighbor instanceof OverheadIrrigationPipeTile) {
                OverheadIrrigationPipeTile other = (OverheadIrrigationPipeTile) neighbor;
                int diff = tank.getFluidAmount() - other.tank.getFluidAmount();
                if (diff > 1) {
                    transferWater(tank, other.tank, Math.min(TRANSFER_RATE_MB, diff / 2));
                }
            }
        }
    }

    /** Pure helper to move up to {@code maxAmount} mB of water from {@code src} to {@code dst}. */
    public static int transferWater(@Nullable IFluidHandler src, @Nullable IFluidHandler dst, int maxAmount) {
        if (src == null || dst == null || maxAmount <= 0) return 0;
        FluidStack sim = src.drain(new FluidStack(FluidRegistry.WATER, maxAmount), false);
        if (sim == null || sim.amount <= 0) return 0;
        int accepted = dst.fill(sim, false);
        if (accepted <= 0) return 0;
        FluidStack drained = src.drain(new FluidStack(FluidRegistry.WATER, accepted), true);
        if (drained == null || drained.amount <= 0) return 0;
        return dst.fill(drained, true);
    }

    public int getWaterAmount() {
        return tank.getFluidAmount();
    }

    public FluidTank getTank() {
        return tank;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(tank);
        }
        return super.getCapability(capability, facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("Tank")) {
            tank.readFromNBT(tag.getCompoundTag("Tank"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        return tag;
    }
}
