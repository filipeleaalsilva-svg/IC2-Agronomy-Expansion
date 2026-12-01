package br.cropmanager;

import ic2.core.crop.TileEntityCrop;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;

import javax.annotation.Nullable;

/**
 * Tile entity for the directional {@link HangingSprinklerBlock}.
 * Buffers up to 8,000 mB of water and sprays a 9x9 crop zone shifted 3 blocks
 * forward along its facing across Y offsets [0..-4].
 */
public class HangingSprinklerTile extends TileEntity implements ITickable {
    public static final int CAPACITY_MB = 8000;
    public static final int FORWARD_SHIFT = 3;
    public static final int HALF_SPAN = 4;
    public static final int DEPTH_BELOW = 4;
    public static final int COST_CROP_MB = 10;
    public static final int COST_FARMLAND_MB = 5;

    final FluidTank tank = new FluidTank(CAPACITY_MB) {
        @Override
        public boolean canFillFluidType(FluidStack fluid) {
            return fluid != null && fluid.getFluid() == FluidRegistry.WATER;
        }
    };

    int redstoneMode = 2;
    private int tickCounter;

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof HangingSprinklerBlock)) return;

        boolean powered = world.isBlockPowered(pos);
        boolean active = isActive(powered);
        if (state.getValue(HangingSprinklerBlock.ACTIVE) != active) {
            world.setBlockState(pos, state.withProperty(HangingSprinklerBlock.ACTIVE, active), 3);
        }
        if (!active) return;

        int interval = Math.max(5, ManagerConfig.sprinklerBaseInterval / Math.max(1, ManagerConfig.sprinklerMk2Speed));
        if (++tickCounter % interval != 0) return;

        EnumFacing facing = state.getValue(HangingSprinklerBlock.FACING);
        if (irrigateArea(world, pos, facing) > 0) {
            markDirty();
        }
    }

    /** Returns true when this sprinkler has water and its redstone mode allows operation. */
    public boolean isActive(boolean powered) {
        return tank.getFluidAmount() >= COST_FARMLAND_MB && SprinklerTile.redstoneAllows(redstoneMode, powered);
    }

    /** Computes the center of the 9x9 irrigation zone shifted forward along {@code facing}. */
    public static BlockPos areaCenter(BlockPos origin, EnumFacing facing) {
        EnumFacing dir = (facing != null && facing.getAxis().isHorizontal()) ? facing : EnumFacing.NORTH;
        return origin.offset(dir, FORWARD_SHIFT);
    }

    /**
     * Irrigates IC2 crops and farmland in the directional 9x9x5 spray zone.
     *
     * @return total mB of water consumed in this pass
     */
    public int irrigateArea(World world, BlockPos origin, EnumFacing facing) {
        if (world == null || tank.getFluidAmount() < COST_FARMLAND_MB) return 0;
        BlockPos center = areaCenter(origin, facing);
        int minY = Math.max(1, origin.getY() - DEPTH_BELOW);
        int maxY = Math.min(world.getHeight() - 1, origin.getY());
        int spent = 0;

        for (int dx = -HALF_SPAN; dx <= HALF_SPAN; dx++) {
            for (int dz = -HALF_SPAN; dz <= HALF_SPAN; dz++) {
                for (int y = maxY; y >= minY; y--) {
                    if (tank.getFluidAmount() < COST_FARMLAND_MB) return spent;
                    BlockPos target = new BlockPos(center.getX() + dx, y, center.getZ() + dz);
                    if (!world.isBlockLoaded(target)) continue;

                    TileEntity te = world.getTileEntity(target);
                    if (te instanceof TileEntityCrop && tank.getFluidAmount() >= COST_CROP_MB) {
                        if (SprinklerTile.hydrateCrop((TileEntityCrop) te,
                                ManagerConfig.sprinklerHydrationBonus, ManagerConfig.sprinklerGrowthBonus)) {
                            tank.drainInternal(COST_CROP_MB, true);
                            spent += COST_CROP_MB;
                        }
                    }

                    IBlockState targetState = world.getBlockState(target);
                    if (targetState.getBlock() instanceof BlockFarmland && tank.getFluidAmount() >= COST_FARMLAND_MB) {
                        int moisture = targetState.getValue(BlockFarmland.MOISTURE);
                        if (moisture < 7) {
                            world.setBlockState(target, targetState.withProperty(BlockFarmland.MOISTURE, 7), 2);
                            tank.drainInternal(COST_FARMLAND_MB, true);
                            spent += COST_FARMLAND_MB;
                        }
                    }
                }
            }
        }
        return spent;
    }

    public int cycleRedstoneMode() {
        redstoneMode = (redstoneMode + 1) % 3;
        markDirty();
        return redstoneMode;
    }

    public int getRedstoneMode() {
        return redstoneMode;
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
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("Tank")) {
            tank.readFromNBT(tag.getCompoundTag("Tank"));
        }
        redstoneMode = tag.hasKey("RedstoneMode")
                ? Math.max(0, Math.min(2, tag.getInteger("RedstoneMode")))
                : 2;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        tag.setInteger("RedstoneMode", redstoneMode);
        return tag;
    }
}
