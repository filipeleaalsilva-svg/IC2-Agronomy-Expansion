package br.cropmanager;

import ic2.api.energy.EnergyNet;
import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import ic2.api.energy.tile.IEnergyAcceptor;
import ic2.api.energy.tile.IEnergySource;
import ic2.core.ref.FluidName;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 3-wide, 5-deep, 3-high Biogas Generator burning IC2 biogas at 128 EU/t (Tier 2).
 */
public final class BiogasGeneratorTile extends FarmTile implements ITickable, IEnergySource, StorageMultiblock {
    static final int GUI = 22;
    static final int HEIGHT = BiogasGeneratorStructure.HEIGHT;
    private static final int OUTPUT = 128;
    static final int BUFFER = 2048;
    private boolean formed;
    private boolean active;
    private boolean registered;
    @Nullable
    private EnumFacing formedFront;
    @Nullable
    private BlockPos center;
    private int checkTicks;
    private int previousSignal = -1;
    private double storedEu;
    private int animationTicks;
    private boolean clientActive;
    final FluidTank gas = new FluidTank(16000) {
        { setCanDrain(false); }
        @Override public boolean canFillFluidType(FluidStack stack) {
            return stack != null && stack.getFluid() == FluidName.biogas.getInstance();
        }
        @Override protected void onContentsChanged() {
            markDirty();
            updateComparator(formedFront);
        }
    };

    @Nullable
    private EnumFacing front() {
        if (world == null || pos == null || !world.isBlockLoaded(pos, false)) return null;
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == CropManager.BIOGAS_GENERATOR ? state.getValue(AgriculturalMachineBlock.FACING) : null;
    }

    void unformOnBreak() {
        EnumFacing oldFront = formedFront != null ? formedFront : front();
        formed = false;
        active = false;
        formedFront = null;
        center = null;
        previousSignal = 0;
        if (oldFront != null && world != null) {
            BiogasGeneratorStructure.linkCasings(world, pos, oldFront, null);
            BiogasGeneratorStructure.updateComparators(world, pos, oldFront);
        }
    }

    private void updateComparator(@Nullable EnumFacing shellFront) {
        if (world == null || world.isRemote || pos == null || !world.isBlockLoaded(pos, false)) return;
        int signal = comparatorSignal();
        if (signal == previousSignal) return;
        previousSignal = signal;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == CropManager.BIOGAS_GENERATOR) {
            world.updateComparatorOutputLevel(pos, state.getBlock());
        }
        if (shellFront != null) {
            BiogasGeneratorStructure.updateComparators(world, pos, shellFront);
        }
    }

    private void syncBlock() {
        if (world != null && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    private void unformAndSync() {
        unformOnBreak();
        markDirty();
        syncBlock();
        if (world != null && !world.isRemote && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == CropManager.BIOGAS_GENERATOR) {
                world.updateComparatorOutputLevel(pos, state.getBlock());
            }
        }
    }

    void validateShell() {
        EnumFacing facing = front();
        if (facing == null) {
            if (formed || center != null || formedFront != null) unformAndSync();
            return;
        }
        StorageMultiblockSupport.Validation result = BiogasGeneratorStructure.validate(world, pos, facing);
        if (result == StorageMultiblockSupport.Validation.DEFER) return;
        boolean valid = result == StorageMultiblockSupport.Validation.VALID;
        BlockPos proposedCenter = valid ? BiogasGeneratorStructure.center(pos, facing) : null;
        if (formed == valid && (!valid ? (center == null && formedFront == null)
                : (facing == formedFront && proposedCenter.equals(center)))) {
            return;
        }
        EnumFacing oldFront = formedFront;
        if (oldFront != null) {
            BiogasGeneratorStructure.linkCasings(world, pos, oldFront, null);
        }
        formed = valid;
        formedFront = valid ? facing : null;
        center = proposedCenter;
        if (!valid) active = false;
        if (valid) BiogasGeneratorStructure.linkCasings(world, pos, facing, pos);
        updateComparator(valid ? facing : (oldFront != null ? oldFront : facing));
        markDirty();
        syncBlock();
    }

    @Override public void update() {
        if (world == null) return;
        if (world.isRemote) {
            tickAnimation();
            return;
        }
        if (checkTicks-- <= 0) {
            validateShell();
            checkTicks = 19;
        }
        boolean burning = formed && storedEu <= BUFFER - OUTPUT && gas.getFluidAmount() > 0;
        if (burning) {
            gas.drainInternal(1, true);
            storedEu += OUTPUT;
            markDirty();
        }
        if (active != burning) {
            active = burning;
            markDirty();
            syncBlock();
        }
    }

    private void tickAnimation() {
        boolean running = formed && active;
        if (clientActive) animationTicks = (animationTicks + 1) % 3600;
        clientActive = running;
    }

    float spinTime(float partialTicks) {
        return animationTicks + (clientActive ? partialTicks : 0.0F);
    }

    boolean isActive() {
        return formed && active;
    }

    @Override public void onLoad() {
        registerEnergy();
    }

    private void registerEnergy() {
        if (!world.isRemote && !registered && EnergyNet.instance != null) {
            MinecraftForge.EVENT_BUS.post(new EnergyTileLoadEvent(this));
            registered = true;
        }
    }

    private void unregisterEnergy() {
        if (registered) {
            MinecraftForge.EVENT_BUS.post(new EnergyTileUnloadEvent(this));
            registered = false;
        }
    }

    void refreshEnergyConnections() {
        if (registered) {
            unregisterEnergy();
            registerEnergy();
        }
    }

    int displayedEnergy() {
        return (int) storedEu;
    }

    @Override public void invalidate() {
        unregisterEnergy();
        super.invalidate();
    }

    @Override public void onChunkUnload() {
        unregisterEnergy();
        super.onChunkUnload();
    }

    @Override public boolean emitsEnergyTo(IEnergyAcceptor receiver, EnumFacing side) {
        EnumFacing facing = front();
        return facing != null && side == facing;
    }
    @Override public double getOfferedEnergy() { return formed ? Math.min(OUTPUT, storedEu) : 0; }
    @Override public int getSourceTier() { return 2; }
    @Override public void drawEnergy(double amount) {
        if (!formed || !Double.isFinite(amount) || amount <= 0) return;
        storedEu = Math.max(0, storedEu - amount);
        markDirty();
    }

    @Override public boolean isFormed() { return formed; }
    @Nullable BlockPos center() { return center; }
    int baseY() { return pos.getY(); }
    @Override public boolean containsCasing(BlockPos part) {
        return formed && formedFront != null && BiogasGeneratorStructure.containsCasing(pos, formedFront, part);
    }
    @Override public boolean isExterior(BlockPos part, EnumFacing side) {
        return formed && formedFront != null && BiogasGeneratorStructure.isExterior(pos, formedFront, part, side);
    }
    @Override public void casingBroken(BlockPos part) {
        if (!containsCasing(part)) return;
        unformOnBreak();
        checkTicks = 0;
        markDirty();
        syncBlock();
        if (world != null && !world.isRemote && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == CropManager.BIOGAS_GENERATOR) {
                world.updateComparatorOutputLevel(pos, state.getBlock());
            }
        }
    }
    @Override public int comparatorSignal() {
        return formed ? StorageMultiblockSupport.comparatorSignal(gas.getFluidAmount(), gas.getCapacity()) : 0;
    }

    @Override public boolean usable(EntityPlayer player) {
        EnumFacing f = formedFront != null ? formedFront : front();
        return super.usable(player) || (formed && BiogasGeneratorStructure.canUseFromShell(this, player, pos, f));
    }
    @Override public boolean openFromCasing(EntityPlayer player) {
        if (!formed || !usable(player)) return false;
        openGui(player);
        return true;
    }
    void openGui(EntityPlayer player) {
        player.openGui(CropManager.instance, GUI, world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override public boolean hasPortCapability(Capability<?> capability, EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
    }
    @Override public boolean isPort(BlockPos at, @Nullable EnumFacing side) {
        return formed && formedFront != null && BiogasGeneratorStructure.isGasPort(pos, formedFront, at, side);
    }
    @Override public <T> T getPortCapability(Capability<T> capability, EnumFacing side) {
        return hasPortCapability(capability, side) ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(gas) : null;
    }
    @Override public boolean hasCapability(Capability<?> capability, EnumFacing side) {
        return (side == null && hasPortCapability(capability, null)) || super.hasCapability(capability, side);
    }
    @Override public <T> T getCapability(Capability<T> capability, EnumFacing side) {
        return side == null && hasPortCapability(capability, null)
                ? getPortCapability(capability, null) : super.getCapability(capability, side);
    }

    @Override public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Formed", formed);
        tag.setBoolean("Active", active);
        tag.setInteger("Gas", gas.getFluidAmount());
        tag.setDouble("EU", storedEu);
        return tag;
    }
    @Override public void acceptGuiState(NBTTagCompound tag) {
        formed = tag.getBoolean("Formed");
        active = tag.getBoolean("Active");
        gas.setFluid(tag.getInteger("Gas") == 0 ? null : new FluidStack(FluidName.biogas.getInstance(), tag.getInteger("Gas")));
        storedEu = tag.getDouble("EU");
    }

    public NBTTagCompound writeItemData() {
        NBTTagCompound tag = writeToNBT(new NBTTagCompound());
        tag.removeTag("x");
        tag.removeTag("y");
        tag.removeTag("z");
        return tag;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("GasTank", gas.writeToNBT(new NBTTagCompound()));
        tag.setDouble("StoredEU", storedEu);
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        StorageMultiblockSupport.readFluidTank(gas, tag.getCompoundTag("GasTank"));
        FluidStack fuel = gas.getFluid();
        if (!gas.canFillFluidType(fuel)) gas.setFluid(null);
        else fuel.amount = Math.min(gas.getCapacity(), fuel.amount);
        double saved = tag.getDouble("StoredEU");
        storedEu = Double.isFinite(saved) ? Math.max(0, Math.min(BUFFER, saved)) : 0;
        formed = false;
        active = false;
        formedFront = null;
        center = null;
        checkTicks = 0;
        previousSignal = -1;
    }

    @Override public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = writeToNBT(new NBTTagCompound());
        tag.setBoolean("Formed", formed);
        tag.setBoolean("Active", active);
        if (formedFront != null) {
            tag.setInteger("FormedFront", formedFront.getHorizontalIndex());
        }
        if (center != null) {
            tag.setInteger("CenterX", center.getX());
            tag.setInteger("CenterY", center.getY());
            tag.setInteger("CenterZ", center.getZ());
        }
        return tag;
    }

    @Override public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override public void onDataPacket(NetworkManager manager, SPacketUpdateTileEntity packet) {
        boolean previousFormed = formed;
        BlockPos previousCenter = center;
        handleUpdateTag(packet.getNbtCompound());
        if (previousFormed != formed && world != null) {
            BlockPos redraw = center != null ? center : previousCenter;
            if (redraw != null) {
                world.markBlockRangeForRenderUpdate(
                        redraw.add(-2, 0, -2), redraw.add(2, HEIGHT - 1, 2));
            } else {
                world.markBlockRangeForRenderUpdate(pos.add(-4, 0, -4), pos.add(4, HEIGHT - 1, 4));
            }
        }
    }

    @Override public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
        formed = tag.getBoolean("Formed");
        active = tag.getBoolean("Active");
        formedFront = tag.hasKey("FormedFront")
                ? EnumFacing.byHorizontalIndex(tag.getInteger("FormedFront"))
                : null;
        center = tag.hasKey("CenterX")
                ? new BlockPos(tag.getInteger("CenterX"), tag.getInteger("CenterY"), tag.getInteger("CenterZ"))
                : null;
    }

    @Override public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @SideOnly(Side.CLIENT)
    @Override public AxisAlignedBB getRenderBoundingBox() {
        if (center == null) return new AxisAlignedBB(pos);
        return new AxisAlignedBB(center.getX() - 2.5, baseY(), center.getZ() - 2.5,
                center.getX() + 3.5, baseY() + HEIGHT, center.getZ() + 3.5);
    }
}
