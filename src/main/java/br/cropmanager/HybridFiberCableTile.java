package br.cropmanager;

import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import ic2.api.energy.tile.IEnergyAcceptor;
import ic2.api.energy.tile.IEnergyConductor;
import ic2.api.energy.tile.IEnergyEmitter;
import ic2.core.block.wiring.CableType;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Universal Fiber Cable TileEntity: IC2 glass-fiber EU conductor with bufferless
 * 16-channel Item and Fluid routing per face.
 */
public final class HybridFiberCableTile extends TileEntity implements IEnergyConductor, ITickable {
    static final int OFF = 0;
    static final int EXTRACT = 1;
    static final int DELIVER = 2;
    static final int MAX_CABLES = CableNetwork.MAX_CABLES;
    static final int GUI_BASE = 29;

    final HybridFiberConfig config = new HybridFiberConfig();
    @Nullable CableNetwork cachedNetwork;
    Random rng = new Random();
    private boolean energyRegistered;

    // Legacy accessors preserved for existing tests / world checks
    private EnumFacing legacyFace = EnumFacing.NORTH;

    int mode() {
        HybridFiberConfig.DomainConfig item = config.domain(legacyFace, false);
        if (item.outputEnabled) return EXTRACT;
        if (item.inputEnabled) return DELIVER;
        return OFF;
    }

    EnumFacing face() { return legacyFace; }

    ItemStack filter() {
        ItemStack f = config.domain(legacyFace, false).filterSlot();
        if (f.isEmpty()) return ItemStack.EMPTY;
        CableFilterData data = CableFilterData.read(f, CableFilterData.FilterKind.ITEM_BASIC);
        return data.itemSlots[0].isEmpty() ? f.copy() : data.itemSlots[0].copy();
    }

    boolean configure(int requestedMode, EnumFacing requestedFace) {
        if (!isLive() || requestedMode < OFF || requestedMode > DELIVER || requestedFace == null) return false;
        legacyFace = requestedFace;
        HybridFiberConfig.DomainConfig item = config.domain(requestedFace, false);
        item.inputEnabled = requestedMode == DELIVER;
        item.outputEnabled = requestedMode == EXTRACT;
        if (requestedMode == EXTRACT) item.tickInterval = 10;
        item.slots.setStackInSlot(0, ItemStack.EMPTY);
        invalidateNetwork();
        syncSettings();
        return true;
    }

    boolean setFilter(ItemStack sample) {
        if (!isLive() || sample == null) return false;
        HybridFiberConfig.DomainConfig item = config.domain(legacyFace, false);
        if (!item.inputEnabled) return false;
        if (sample.isEmpty()) {
            item.slots.setStackInSlot(0, ItemStack.EMPTY);
        } else {
            boolean hasNbt = sample.hasTagCompound();
            ItemStack filterItem = new ItemStack(hasNbt ? CropManager.ADVANCED_ITEM_FILTER : CropManager.ITEM_FILTER);
            CableFilterData data = new CableFilterData(hasNbt
                    ? CableFilterData.FilterKind.ITEM_ADVANCED : CableFilterData.FilterKind.ITEM_BASIC);
            data.checkNbt = hasNbt;
            ItemStack copy = sample.copy();
            copy.setCount(1);
            data.itemSlots[0] = copy;
            CableFilterData.write(filterItem, data);
            item.slots.setStackInSlot(0, filterItem);
        }
        invalidateNetwork();
        syncSettings();
        return true;
    }

    boolean usable(EntityPlayer player) {
        return world != null && !isInvalid() && player != null && player.world == world
                && isLoaded(pos) && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    boolean isLive() {
        return world != null && !world.isRemote && !isInvalid() && isLoaded(pos)
                && world.getTileEntity(pos) == this;
    }

    private boolean isLoaded(BlockPos at) {
        return at.getY() >= 0 && at.getY() < world.getHeight() && world.isBlockLoaded(at, false);
    }

    void invalidateNetwork() {
        if (cachedNetwork != null) {
            cachedNetwork.invalidate();
            cachedNetwork = null;
        }
    }

    void syncSettings() {
        markDirty();
        if (world != null && pos != null && isLoaded(pos)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public void update() {
        if (world == null || world.isRemote || !isLive()) return;
        long time = world.getTotalWorldTime();
        long offset = Math.abs(pos.toLong() % 100L);
        for (EnumFacing side : EnumFacing.values()) {
            HybridFiberConfig.FaceConfig fc = config.face(side);
            if (fc.itemConfig.outputEnabled && (time + offset) % fc.itemConfig.tickInterval == 0) {
                CableNetwork.getOrBuild(this).transferItems(this, side, rng);
            }
            if (fc.fluidConfig.outputEnabled && (time + offset) % fc.fluidConfig.tickInterval == 0) {
                CableNetwork.getOrBuild(this).transferFluids(this, side, rng);
            }
        }
    }

    boolean transferItem() {
        return CableNetwork.getOrBuild(this).transferItems(this, legacyFace, rng);
    }

    void restoreToSource(IItemHandler source, int slot, ItemStack remainder) {
        ItemStack refused = source.insertItem(slot, remainder, false);
        if (!refused.isEmpty()) refused = ItemHandlerHelper.insertItemStacked(source, refused, false);
        if (!refused.isEmpty() && world != null && pos != null) {
            InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), refused);
        }
    }

    void dropContents() {
        if (world == null || world.isRemote || pos == null) return;
        for (EnumFacing side : EnumFacing.values()) {
            for (boolean fluid : new boolean[]{false, true}) {
                HybridFiberConfig.DomainConfig dc = config.domain(side, fluid);
                for (int s = 0; s < dc.slots.getSlots(); s++) {
                    ItemStack stack = dc.slots.getStackInSlot(s);
                    if (!stack.isEmpty()) {
                        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
                        dc.slots.setStackInSlot(s, ItemStack.EMPTY);
                    }
                }
            }
        }
    }

    @Override public boolean acceptsEnergyFrom(IEnergyEmitter emitter, EnumFacing side) { return true; }
    @Override public boolean emitsEnergyTo(IEnergyAcceptor acceptor, EnumFacing side) { return true; }
    @Override public double getConductionLoss() { return CableType.glass.loss; }
    @Override public double getConductorBreakdownEnergy() { return CableType.glass.capacity + 1; }
    @Override public double getInsulationEnergyAbsorption() { return Integer.MAX_VALUE; }
    @Override public double getInsulationBreakdownEnergy() { return 9001; }
    @Override public void removeInsulation() { }
    @Override public void removeConductor() {
        if (isLive()) world.setBlockToAir(pos);
    }

    @Override public void onLoad() {
        if (world != null && !world.isRemote && !energyRegistered) {
            energyRegistered = true;
            MinecraftForge.EVENT_BUS.post(new EnergyTileLoadEvent(this));
            invalidateLoadedConnections();
        }
    }

    void invalidateLoadedConnections() {
        invalidateNetwork();
        // A neighboring chunk may have cached a partial route while this chunk was unloaded.
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos adjacent = pos.offset(side);
            if (!isLoaded(adjacent)) continue;
            TileEntity neighbor = world.getTileEntity(adjacent);
            if (neighbor instanceof HybridFiberCableTile) ((HybridFiberCableTile) neighbor).invalidateNetwork();
        }
    }

    private void leaveEnergyNet() {
        invalidateNetwork();
        if (energyRegistered) {
            energyRegistered = false;
            MinecraftForge.EVENT_BUS.post(new EnergyTileUnloadEvent(this));
        }
    }

    @Override public void onChunkUnload() {
        leaveEnergyNet();
        super.onChunkUnload();
    }

    @Override public void invalidate() {
        leaveEnergyNet();
        super.invalidate();
    }

    @Override public boolean shouldRefresh(World world, BlockPos pos, IBlockState before, IBlockState after) {
        return before.getBlock() != after.getBlock();
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        config.writeToNBT(tag);
        tag.setInteger("LegacyFace", legacyFace.getIndex());
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        config.readFromNBT(tag);
        if (tag.hasKey("LegacyFace", 3)) {
            int f = tag.getInteger("LegacyFace");
            if (f >= 0 && f < 6) legacyFace = EnumFacing.byIndex(f);
        } else if (tag.hasKey("Face", 3)) {
            int f = tag.getInteger("Face");
            if (f >= 0 && f < 6) legacyFace = EnumFacing.byIndex(f);
        }
        invalidateNetwork();
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
    }
}
