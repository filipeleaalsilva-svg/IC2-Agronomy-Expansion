package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurfaceRedstoneWireTile extends TileEntity implements ITickable {
    private int level;

    public int level() { return level; }

    boolean setLevel(int value) {
        int next = Math.max(0, Math.min(15, value));
        if (next == level) return false;
        level = next;
        markDirty();
        return true;
    }

    @Override public void onLoad() {
        if (!world.isRemote) world.scheduleUpdate(pos, CropManager.SURFACE_REDSTONE_WIRE, 1);
    }

    @Override public void update() {
        if (world == null || world.isRemote) return;
        int x = pos.getX() & 15, z = pos.getZ() & 15;
        // Chunk load/unload may not dispatch a neighbor change across the boundary.
        if (x >= 2 && x <= 13 && z >= 2 && z <= 13) return;
        if ((world.getTotalWorldTime() + pos.getX() + pos.getY() + pos.getZ()) % 20 != 0) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == CropManager.SURFACE_REDSTONE_WIRE) {
            CropManager.SURFACE_REDSTONE_WIRE.updateTick(world, pos, state, world.rand);
        }
    }

    @Override public boolean shouldRefresh(World world, BlockPos pos, IBlockState before, IBlockState after) {
        return before.getBlock() != after.getBlock();
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Power", level);
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        level = Math.max(0, Math.min(15, tag.getInteger("Power")));
    }
}
