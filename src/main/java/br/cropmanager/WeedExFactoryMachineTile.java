package br.cropmanager;

import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidStack;

/**
 * Shared base TileEntity for all 1x2 Weed-EX factory machines.
 */
abstract class WeedExFactoryMachineTile extends PoweredMachineTile {
    public static final int GUI = 30;
    private String lastVisualFluid = "";
    private int lastVisualStep = -1;
    private boolean lastVisualActive;
    private boolean visualSyncedOnce;

    @Nullable
    protected FluidStack clientVisibleFluid;
    protected int clientVisibleCapacity;

    protected WeedExFactoryMachineTile(int energyCapacity, int sinkTier, int initialDuration,
            double initialEuPerTick, String initialCondition) {
        super(energyCapacity, sinkTier, initialDuration, initialEuPerTick, initialCondition);
    }

    @Nullable
    public FluidStack visibleFluid() {
        return clientVisibleFluid;
    }

    public int visibleCapacity() {
        return clientVisibleCapacity;
    }

    protected boolean isVisualActive() {
        if (world != null && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof WeedExFactoryBlock) {
                return state.getValue(WeedExFactoryBlock.ACTIVE);
            }
        }
        return progress > 0;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (pos != null && pos.getY() + 1 < world.getHeight() && world.isBlockLoaded(pos, false)) {
            IBlockState baseState = world.getBlockState(pos);
            BlockPos topPos = pos.up();
            if (baseState.getBlock() instanceof WeedExFactoryBlock && world.isBlockLoaded(topPos, false)) {
                IBlockState topState = world.getBlockState(topPos);
                if (topState.getBlock() != CropManager.WEED_EX_FACTORY_TOP
                        && topState.getBlock().isReplaceable(world, topPos)) {
                    WeedExFactoryBlock.placeTop(world, pos,
                            baseState.getValue(WeedExFactoryBlock.FACING),
                            baseState.getValue(WeedExFactoryBlock.ACTIVE));
                }
            }
        }
        super.update();
        syncVisualIfNeeded();
    }

    @Override
    protected void setActive(boolean active) {
        if (world == null || pos == null || !world.isBlockLoaded(pos, false)) return;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof WeedExFactoryBlock)) return;
        if (state.getValue(WeedExFactoryBlock.ACTIVE) != active) {
            world.setBlockState(pos, state.withProperty(WeedExFactoryBlock.ACTIVE, active), 18);
            for (EnumFacing face : EnumFacing.values()) {
                BlockPos neighbor = pos.offset(face);
                if (world.isBlockLoaded(neighbor, false)) {
                    world.observedNeighborChanged(neighbor, state.getBlock(), pos);
                }
            }
        }
        if (pos.getY() + 1 < world.getHeight() && world.isBlockLoaded(pos.up(), false)) {
            IBlockState topState = world.getBlockState(pos.up());
            if (topState.getBlock() == CropManager.WEED_EX_FACTORY_TOP
                    && topState.getValue(WeedExFactoryTopBlock.ACTIVE) != active) {
                world.setBlockState(pos.up(), topState.withProperty(WeedExFactoryTopBlock.ACTIVE, active), 3);
            }
        }
    }

    private void syncVisualIfNeeded() {
        FluidStack vis = visibleFluid();
        int cap = Math.max(1, visibleCapacity());
        String fluidName = (vis != null && vis.getFluid() != null && vis.amount > 0) ? vis.getFluid().getName() : "";
        int step = (vis != null && vis.amount > 0) ? Math.max(1, Math.min(16, (int) Math.ceil(vis.amount * 16.0 / cap))) : 0;
        boolean active = isVisualActive();
        if (!visualSyncedOnce || !Objects.equals(fluidName, lastVisualFluid)
                || step != lastVisualStep || active != lastVisualActive) {
            visualSyncedOnce = true;
            lastVisualFluid = fluidName;
            lastVisualStep = step;
            lastVisualActive = active;
            if (world != null && pos != null && world.isBlockLoaded(pos, false)) {
                IBlockState state = world.getBlockState(pos);
                world.notifyBlockUpdate(pos, state, state, 3);
            }
        }
    }

    @Override
    public boolean usable(EntityPlayer player) {
        if (super.usable(player)) return true;
        return !isInvalid() && world != null && player.world == world
                && pos != null && world.isBlockLoaded(pos, false)
                && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.up()) <= 64;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = writeToNBT(new NBTTagCompound());
        FluidStack vis = visibleFluid();
        if (vis != null && vis.amount > 0) {
            tag.setTag("VisFluid", vis.writeToNBT(new NBTTagCompound()));
        }
        tag.setInteger("VisCap", visibleCapacity());
        return tag;
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
        clientVisibleFluid = tag.hasKey("VisFluid", 10)
                ? FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("VisFluid"))
                : null;
        clientVisibleCapacity = Math.max(0, tag.getInteger("VisCap"));
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        handleUpdateTag(pkt.getNbtCompound());
    }
}
