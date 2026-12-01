package br.cropmanager;

import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import ic2.api.energy.tile.IEnergyAcceptor;
import ic2.api.energy.tile.IEnergyConductor;
import ic2.api.energy.tile.IEnergyEmitter;
import ic2.core.block.wiring.CableType;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/** IC2 glass-fiber conductor with a separate, bufferless item route. */
public final class HybridFiberCableTile extends TileEntity implements IEnergyConductor, ITickable {
    static final int OFF = 0;
    static final int EXTRACT = 1;
    static final int DELIVER = 2;
    static final int MAX_CABLES = 32;
    private static final int TRANSFER_INTERVAL = 8;
    private int mode;
    private EnumFacing face = EnumFacing.NORTH;
    private ItemStack filter = ItemStack.EMPTY;
    private boolean energyRegistered;

    int mode() { return mode; }
    EnumFacing face() { return face; }
    ItemStack filter() { return filter.copy(); }

    boolean configure(int requestedMode, EnumFacing requestedFace) {
        if (!isLive() || requestedMode < OFF || requestedMode > DELIVER || requestedFace == null) return false;
        if (mode == requestedMode && face == requestedFace) return true;
        mode = requestedMode;
        face = requestedFace;
        filter = ItemStack.EMPTY;
        syncSettings();
        return true;
    }

    boolean setFilter(ItemStack sample) {
        if (!isLive() || mode != DELIVER || sample == null) return false;
        filter = sample.copy();
        if (!filter.isEmpty()) filter.setCount(1);
        syncSettings();
        return true;
    }

    private boolean isLive() {
        return world != null && !world.isRemote && !isInvalid() && isLoaded(pos)
                && world.getTileEntity(pos) == this;
    }

    private boolean isLoaded(BlockPos at) {
        return at.getY() >= 0 && at.getY() < world.getHeight() && world.isBlockLoaded(at, false);
    }

    private void syncSettings() {
        markDirty();
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 2);
    }

    @Override public void update() {
        if (world != null && !world.isRemote && mode == EXTRACT && world.getTotalWorldTime() % TRANSFER_INTERVAL == 0) {
            transferItem();
        }
    }

    boolean transferItem() {
        if (mode != EXTRACT || !isLive()) return false;
        HybridFiberCableTile destination = findDelivery();
        if (destination == null || destination.filter.isEmpty()) return false;
        BlockPos sourcePos = pos.offset(face);
        BlockPos targetPos = destination.pos.offset(destination.face);
        if (sourcePos.equals(targetPos) || !isLoaded(sourcePos) || !isLoaded(targetPos)) return false;
        TileEntity sourceTile = world.getTileEntity(sourcePos);
        TileEntity targetTile = world.getTileEntity(targetPos);
        if (!canUseInventory(sourceTile) || !canUseInventory(targetTile) || sourceTile == targetTile
                || sameVanillaChest(sourceTile, targetTile)) return false;
        IItemHandler source = sourceTile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
        IItemHandler target = targetTile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, destination.face.getOpposite());
        if (source == null || target == null || source == target) return false;
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack sample = source.extractItem(slot, 1, true);
            if (sample.isEmpty() || !ItemHandlerHelper.canItemStacksStack(sample, destination.filter)) continue;
            if (!ItemHandlerHelper.insertItemStacked(target, sample, true).isEmpty()) continue;
            ItemStack extracted = source.extractItem(slot, 1, false);
            if (extracted.isEmpty()) continue;
            ItemStack remainder = extracted;
            if (extracted.getCount() == 1 && ItemHandlerHelper.canItemStacksStack(extracted, destination.filter)) {
                remainder = ItemHandlerHelper.insertItemStacked(target, extracted, false);
            }
            if (remainder.isEmpty()) return true;
            restoreToSource(source, slot, remainder);
            return false;
        }
        return false;
    }

    private static boolean canUseInventory(TileEntity tile) {
        return tile != null && !tile.isInvalid() && !(tile instanceof HybridFiberCableTile);
    }

    private boolean sameVanillaChest(TileEntity source, TileEntity target) {
        if (!(source instanceof TileEntityChest) || !(target instanceof TileEntityChest)
                || source.getPos().getY() != target.getPos().getY()
                || source.getPos().distanceSq(target.getPos()) != 1) return false;
        return world.getBlockState(source.getPos()).getBlock() == world.getBlockState(target.getPos()).getBlock();
    }

    private void restoreToSource(IItemHandler source, int slot, ItemStack remainder) {
        ItemStack refused = source.insertItem(slot, remainder, false);
        if (!refused.isEmpty()) refused = ItemHandlerHelper.insertItemStacked(source, refused, false);
        if (!refused.isEmpty()) {
            // Output-only capabilities may refuse a rollback. Keep the item in the world at the source end.
            InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), refused);
        }
    }

    @Nullable private HybridFiberCableTile findDelivery() {
        HybridFiberCableTile previous = null;
        HybridFiberCableTile current = this;
        for (int count = 1; count <= MAX_CABLES; count++) {
            HybridFiberCableTile next = null;
            for (EnumFacing direction : EnumFacing.values()) {
                BlockPos neighbor = current.pos.offset(direction);
                if (!isLoaded(neighbor) || previous != null && neighbor.equals(previous.pos)) continue;
                TileEntity tile = world.getTileEntity(neighbor);
                if (!(tile instanceof HybridFiberCableTile) || tile.isInvalid()) continue;
                if (next != null) return null;
                next = (HybridFiberCableTile) tile;
            }
            if (next == null) return count >= 2 && current.mode == DELIVER ? current : null;
            if (count > 1 && current.mode != OFF) return null;
            previous = current;
            current = next;
        }
        return null;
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
        }
    }
    private void leaveEnergyNet() {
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
        tag.setInteger("Mode", mode);
        tag.setInteger("Face", face.getIndex());
        if (mode == DELIVER && !filter.isEmpty()) tag.setTag("Filter", filter.writeToNBT(new NBTTagCompound()));
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        int savedMode = tag.getInteger("Mode");
        int savedFace = tag.getInteger("Face");
        boolean validFace = tag.hasKey("Face", 3) && savedFace >= 0 && savedFace < EnumFacing.values().length;
        mode = validFace && savedMode >= OFF && savedMode <= DELIVER ? savedMode : OFF;
        face = validFace ? EnumFacing.byIndex(savedFace) : EnumFacing.NORTH;
        filter = mode == DELIVER ? new ItemStack(tag.getCompoundTag("Filter")) : ItemStack.EMPTY;
        if (!filter.isEmpty()) filter.setCount(1);
    }
    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
    }
}
