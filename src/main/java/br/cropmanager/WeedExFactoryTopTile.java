package br.cropmanager;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;

/**
 * Capability proxy TileEntity for the Y+1 upper block of 1x2 Weed-EX factory machines.
 * Non-ticking: delegates fluid and item capabilities directly to the base machine at Y+0.
 */
public final class WeedExFactoryTopTile extends TileEntity {
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Nullable
    private WeedExFactoryMachineTile baseTile() {
        if (world == null || pos == null || pos.getY() <= 0 || !world.isBlockLoaded(pos.down(), false)) {
            return null;
        }
        TileEntity base = world.getTileEntity(pos.down());
        return (base instanceof WeedExFactoryMachineTile && !base.isInvalid())
                ? (WeedExFactoryMachineTile) base
                : null;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            WeedExFactoryMachineTile base = baseTile();
            if (base != null) return base.hasCapability(capability, facing);
        }
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            WeedExFactoryMachineTile base = baseTile();
            if (base != null) return base.getCapability(capability, facing);
        }
        return super.getCapability(capability, facing);
    }
}
