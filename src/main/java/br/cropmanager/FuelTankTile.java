package br.cropmanager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Master TileEntity for the EU-free 3x3x5 horizontal high-capacity IBC Fuel Tank multiblock.
 * Supports 6-side Pull/Push/Both/Closed port configuration and independent Auto-Pull / Auto-Push toggles.
 */
public final class FuelTankTile extends FarmTile implements ITickable, StorageMultiblock {
    public static final int GUI = 27;
    public static final int HEIGHT = 3;
    public static final int HALF_WIDTH = 1;  // 3 wide perpendicular to facing
    public static final int HALF_LENGTH = 2; // 5 long along facing
    public static final int TRANSFER_INTERVAL = 20;
    public static final int MAX_CAPACITY_UPGRADES = 8;

    static final int CLOSED = 0;
    static final int PULL = 1;
    static final int PUSH = 2;
    static final int BOTH = 3;

    static final int CONTAINER_IN_SLOT = 0;
    static final int CONTAINER_OUT_SLOT = 1;
    static final int CAPACITY_SLOT = 2;
    static final int INVENTORY_SLOTS = 3;

    @Nullable
    private FluidStack filter;
    // EnumFacing indices: 0=DOWN, 1=UP, 2=NORTH(back), 3=SOUTH(front), 4=WEST(left), 5=EAST(right)
    private final int[] portModes = {PUSH, PULL, CLOSED, CLOSED, CLOSED, CLOSED};
    private int redstoneMode;
    public boolean autoPush = true;
    public boolean autoPull = false;
    private int previousSignal = -1;
    private final TankLevelAlarm levelAlarm = new TankLevelAlarm();
    private int previousLevelAlarmSignal;
    private final IFluidHandler[] sideHandlers = new IFluidHandler[6];
    private final IFluidHandler unsidedPort = port(null);

    public int baseY;
    public BlockPos center;
    public EnumFacing structureFacing = EnumFacing.NORTH;
    public boolean formed;

    public final FluidTank tank = new LockedTank();
    public final ItemStackHandler inventory = new ItemStackHandler(INVENTORY_SLOTS) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == CAPACITY_SLOT ? MAX_CAPACITY_UPGRADES : 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == CONTAINER_IN_SLOT) {
                return FluidUtil.getFluidHandler(stack) != null || FluidUtil.getFluidContained(stack) != null;
            }
            if (slot == CAPACITY_SLOT) {
                return stack.getItem() == CropManager.RESERVOIR_CAPACITY;
            }
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged(slot);
        }
    };

    public FuelTankTile() {
        for (EnumFacing face : EnumFacing.values()) {
            sideHandlers[face.getIndex()] = port(face);
        }
    }

    void inventoryChanged(int slot) {
        if (slot == CAPACITY_SLOT) refreshCapacity();
        changed();
    }

    public int upgradeCount() {
        ItemStack stack = inventory.getStackInSlot(CAPACITY_SLOT);
        return stack.getItem() == CropManager.RESERVOIR_CAPACITY
                ? Math.min(MAX_CAPACITY_UPGRADES, Math.max(0, stack.getCount()))
                : 0;
    }

    public int computedCapacity() {
        return ManagerConfig.fuelTankBaseCapacity
                + upgradeCount() * ManagerConfig.fuelTankCapacityPerUpgrade;
    }

    private void refreshCapacity() {
        tank.setCapacity(Math.max(1000, computedCapacity()));
    }

    @Nullable
    public FluidStack filterFluid() {
        return filter;
    }

    public int portMode(int index) {
        return portModes[index];
    }

    public int redstoneMode() {
        return redstoneMode;
    }

    private boolean acceptsFluid(@Nullable FluidStack fluid) {
        if (fluid == null || fluid.amount <= 0) return false;
        if (filter != null) return filter.isFluidEqual(fluid);
        FluidStack current = tank.getFluid();
        return current == null || current.isFluidEqual(fluid);
    }

    private final class LockedTank extends FluidTank {
        LockedTank() {
            super(ManagerConfig.fuelTankBaseCapacity);
        }

        @Override
        public boolean canFillFluidType(@Nullable FluidStack fluid) {
            return acceptsFluid(fluid);
        }

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            if (resource == null || getFluidAmount() >= getCapacity() || !canFillFluidType(resource)) return 0;
            return super.fill(resource, doFill);
        }

        @Override
        protected void onContentsChanged() {
            changed();
        }
    }

    private IFluidHandler port(@Nullable final EnumFacing face) {
        return new IFluidHandler() {
            @Override
            public IFluidTankProperties[] getTankProperties() {
                if (!formed || isInvalid()) return new IFluidTankProperties[0];
                final boolean canPull = allowsPull(face);
                final boolean canPush = allowsPush(face);
                if (!canPull && !canPush) return new IFluidTankProperties[0];
                return new IFluidTankProperties[] {
                    new IFluidTankProperties() {
                        @Override
                        public FluidStack getContents() {
                            return tank.getFluid() == null ? null : tank.getFluid().copy();
                        }

                        @Override
                        public int getCapacity() {
                            return tank.getCapacity();
                        }

                        @Override
                        public boolean canFill() {
                            return canPull && tank.getFluidAmount() < tank.getCapacity();
                        }

                        @Override
                        public boolean canDrain() {
                            return canPush && redstoneAllows() && tank.getFluidAmount() > 0;
                        }

                        @Override
                        public boolean canFillFluidType(@Nullable FluidStack fluid) {
                            return canFill() && acceptsFluid(fluid);
                        }

                        @Override
                        public boolean canDrainFluidType(@Nullable FluidStack fluid) {
                            return canDrain() && fluid != null && fluid.isFluidEqual(tank.getFluid());
                        }
                    }
                };
            }

            @Override
            public int fill(FluidStack resource, boolean execute) {
                if (!formed || isInvalid() || resource == null || resource.amount <= 0) return 0;
                return allowsPull(face) ? tank.fill(resource, execute) : 0;
            }

            @Override
            public FluidStack drain(FluidStack resource, boolean execute) {
                if (!formed || isInvalid() || resource == null || resource.amount <= 0) return null;
                if (!allowsPush(face) || !redstoneAllows()) return null;
                FluidStack current = tank.getFluid();
                return current != null && resource.isFluidEqual(current)
                        ? tank.drain(resource.amount, execute)
                        : null;
            }

            @Override
            public FluidStack drain(int amount, boolean execute) {
                if (!formed || isInvalid() || amount <= 0) return null;
                return allowsPush(face) && redstoneAllows() ? tank.drain(amount, execute) : null;
            }
        };
    }

    private EnumFacing relativeFace(EnumFacing face) {
        if (face.getAxis().isVertical() || world == null) return face;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != CropManager.FUEL_TANK) return face;
        EnumFacing front = state.getValue(FuelTankBlock.FACING);
        if (face == front) return EnumFacing.SOUTH;
        if (face == front.getOpposite()) return EnumFacing.NORTH;
        return face == front.rotateYCCW() ? EnumFacing.EAST : EnumFacing.WEST;
    }

    private boolean allowsPull(@Nullable EnumFacing side) {
        if (side == null) {
            for (int mode : portModes) {
                if (mode == PULL || mode == BOTH) return true;
            }
            return false;
        }
        int mode = portModes[relativeFace(side).getIndex()];
        return mode == PULL || mode == BOTH;
    }

    private boolean allowsPush(@Nullable EnumFacing side) {
        if (side == null) {
            for (int mode : portModes) {
                if (mode == PUSH || mode == BOTH) return true;
            }
            return false;
        }
        int mode = portModes[relativeFace(side).getIndex()];
        return mode == PUSH || mode == BOTH;
    }

    public boolean redstoneAllows() {
        if (redstoneMode == 0) return true;
        if (world == null || center == null) return redstoneMode == 2;
        for (BlockPos shell : shellPositions(center, baseY, structureFacing)) {
            if (world.isBlockLoaded(shell, false) && world.isBlockPowered(shell)) {
                return redstoneMode == 1;
            }
        }
        return redstoneMode == 2;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (world.getTotalWorldTime() % TRANSFER_INTERVAL != 0) return;
        if (!formed) {
            updateLevelAlarm();
            tryForm();
            return;
        }
        StorageMultiblockSupport.Validation validation = validateCurrent();
        if (validation == StorageMultiblockSupport.Validation.INVALID) {
            setFormed(false);
            return;
        }
        if (validation == StorageMultiblockSupport.Validation.DEFER) return;
        processContainers();
        autoPullFluids();
        autoPushFluids();
        updateLevelAlarm();
    }

    public void tryForm() {
        if (world == null || world.isRemote || isInvalid()) return;
        if (formed) {
            StorageMultiblockSupport.Validation current = validateCurrent();
            if (current == StorageMultiblockSupport.Validation.VALID
                    || current == StorageMultiblockSupport.Validation.DEFER) return;
            setFormed(false);
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != CropManager.FUEL_TANK) return;
        EnumFacing facing = state.getValue(FuelTankBlock.FACING);
        BlockPos proposedCenter = pos.offset(facing.getOpposite(), HALF_LENGTH);
        int candidateBase = pos.getY() - 1;
        StorageMultiblockSupport.Validation result = validateStructure(proposedCenter, candidateBase, facing);
        if (result == StorageMultiblockSupport.Validation.VALID) {
            form(proposedCenter, candidateBase, facing);
        } else if (result == StorageMultiblockSupport.Validation.INVALID) {
            setFormed(false);
        }
    }

    private StorageMultiblockSupport.Validation validateCurrent() {
        if (center == null) return StorageMultiblockSupport.Validation.INVALID;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != CropManager.FUEL_TANK) return StorageMultiblockSupport.Validation.INVALID;
        return validateStructure(center, baseY, state.getValue(FuelTankBlock.FACING));
    }

    private StorageMultiblockSupport.Validation validateStructure(BlockPos centerPos, int floorY, EnumFacing facing) {
        if (floorY < 0 || floorY + HEIGHT > world.getHeight()) return StorageMultiblockSupport.Validation.INVALID;
        if (pos.getY() != floorY + 1 || !centerPos.offset(facing, HALF_LENGTH).equals(new BlockPos(pos.getX(), centerPos.getY(), pos.getZ()))) {
            return StorageMultiblockSupport.Validation.INVALID;
        }
        EnumFacing right = facing.rotateY();
        BlockPos.MutableBlockPos check = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy < HEIGHT; dy++) {
            int wy = floorY + dy;
            boolean cap = dy == 0 || dy == HEIGHT - 1;
            for (int dl = -HALF_LENGTH; dl <= HALF_LENGTH; dl++) {
                for (int dw = -HALF_WIDTH; dw <= HALF_WIDTH; dw++) {
                    int wx = centerPos.getX() + facing.getXOffset() * dl + right.getXOffset() * dw;
                    int wz = centerPos.getZ() + facing.getZOffset() * dl + right.getZOffset() * dw;
                    check.setPos(wx, wy, wz);
                    if (!world.isBlockLoaded(check, false)) return StorageMultiblockSupport.Validation.DEFER;
                    boolean interior = !cap && dw == 0 && Math.abs(dl) < HALF_LENGTH;
                    if (interior) {
                        if (world.getBlockState(check).getBlock() != Blocks.AIR) {
                            return StorageMultiblockSupport.Validation.INVALID;
                        }
                        continue;
                    }
                    Block block = world.getBlockState(check).getBlock();
                    Block expected = check.equals(pos) ? CropManager.FUEL_TANK : CropManager.FUEL_TANK_CASING;
                    if (block != expected) return StorageMultiblockSupport.Validation.INVALID;
                }
            }
        }
        return StorageMultiblockSupport.Validation.VALID;
    }

    private void form(BlockPos structureCenter, int structureBaseY, EnumFacing facing) {
        center = structureCenter;
        baseY = structureBaseY;
        structureFacing = facing;
        refreshCapacity();
        setFormed(true);
        linkCasings(pos);
        updateShellComparators();
    }

    private void linkCasings(@Nullable BlockPos masterPos) {
        if (world == null || center == null) return;
        for (BlockPos shell : shellPositions(center, baseY, structureFacing)) {
            if (shell.equals(pos) || !world.isBlockLoaded(shell, false)) continue;
            TileEntity tile = world.getTileEntity(shell);
            if (tile instanceof StorageCasingTile) {
                ((StorageCasingTile) tile).setController(masterPos);
            }
        }
    }

    private void setFormed(boolean value) {
        if (formed == value) return;
        formed = value;
        if (!value) linkCasings(null);
        changed();
        if (world != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    void unformOnBreak() {
        if (!formed) return;
        formed = false;
        linkCasings(null);
        updateLevelAlarm();
        previousSignal = 0;
        updateShellComparators();
    }

    void processContainers() {
        if (!inventory.getStackInSlot(CONTAINER_OUT_SLOT).isEmpty()) return;
        ItemStack source = inventory.getStackInSlot(CONTAINER_IN_SLOT);
        if (source.isEmpty()) return;
        FluidActionResult result = FluidUtil.getFluidContained(source) == null
                ? FluidUtil.tryFillContainer(source.copy(), tank, Integer.MAX_VALUE, null, true)
                : FluidUtil.tryEmptyContainer(source.copy(), tank, Integer.MAX_VALUE, null, true);
        if (result.isSuccess()) {
            inventory.setStackInSlot(CONTAINER_IN_SLOT, ItemStack.EMPTY);
            inventory.setStackInSlot(CONTAINER_OUT_SLOT, result.getResult());
        }
    }

    void autoPullFluids() {
        if (!autoPull || !redstoneAllows() || tank.getFluidAmount() >= tank.getCapacity() || center == null) return;
        int remainingBudget = Math.min(ManagerConfig.fuelTankAutoTransferRate, tank.getCapacity() - tank.getFluidAmount());
        if (remainingBudget <= 0) return;
        Set<BlockPos> visited = new HashSet<>();
        for (BlockPos shell : shellPositions(center, baseY, structureFacing)) {
            for (EnumFacing face : EnumFacing.values()) {
                if (!isExterior(shell, face) || !allowsPull(face)) continue;
                BlockPos sourcePos = shell.offset(face);
                if (!world.isBlockLoaded(sourcePos, false) || !visited.add(sourcePos)) continue;
                if (sourcePos.equals(pos) || containsCasing(sourcePos)) continue;
                TileEntity source = world.getTileEntity(sourcePos);
                if (source == null || source.isInvalid()) continue;
                IFluidHandler handler = source.getCapability(
                        CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
                if (handler != null) {
                    remainingBudget -= pullFromHandler(handler, remainingBudget);
                }
                if (remainingBudget <= 0 || tank.getFluidAmount() >= tank.getCapacity()) return;
            }
        }
    }

    int pullFromHandler(IFluidHandler source, int maxAmount) {
        int filled = StorageMultiblockSupport.pullFluidFromHandler(tank, filter, source, maxAmount);
        if (filled > 0) markDirty();
        return filled;
    }

    void autoPushFluids() {
        if (!autoPush || !redstoneAllows() || tank.getFluidAmount() <= 0 || center == null) return;
        int remainingBudget = ManagerConfig.fuelTankAutoTransferRate;
        if (remainingBudget <= 0) return;
        Set<BlockPos> visited = new HashSet<>();
        for (BlockPos shell : shellPositions(center, baseY, structureFacing)) {
            for (EnumFacing face : EnumFacing.values()) {
                if (!isExterior(shell, face) || !allowsPush(face)) continue;
                BlockPos targetPos = shell.offset(face);
                if (!world.isBlockLoaded(targetPos, false) || !visited.add(targetPos)) continue;
                if (targetPos.equals(pos) || containsCasing(targetPos)) continue;
                TileEntity target = world.getTileEntity(targetPos);
                if (target == null || target.isInvalid()) continue;
                IFluidHandler handler = target.getCapability(
                        CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
                if (handler != null) {
                    remainingBudget -= transferToHandler(handler, remainingBudget);
                }
                if (remainingBudget <= 0 || tank.getFluidAmount() <= 0) return;
            }
        }
    }

    int transferToHandler(IFluidHandler destination, int maxAmount) {
        FluidStack current = tank.getFluid();
        if (current == null || maxAmount <= 0) return 0;
        int proposed = Math.min(maxAmount, tank.getFluidAmount());
        if (proposed <= 0) return 0;
        int accepted = Math.min(proposed, destination.fill(new FluidStack(current, proposed), false));
        if (accepted <= 0) return 0;
        FluidStack drained = tank.drain(accepted, true);
        if (drained == null || drained.amount <= 0) return 0;
        int inserted = Math.max(0, Math.min(drained.amount, destination.fill(drained.copy(), true)));
        if (inserted < drained.amount) {
            tank.setFluid(new FluidStack(drained, tank.getFluidAmount() + drained.amount - inserted));
            changed();
        }
        if (inserted > 0) markDirty();
        return inserted;
    }

    static List<BlockPos> shellPositions(BlockPos structureCenter, int floorY, EnumFacing facing) {
        List<BlockPos> positions = new ArrayList<>(42);
        EnumFacing right = facing.rotateY();
        for (int dy = 0; dy < HEIGHT; dy++) {
            boolean cap = dy == 0 || dy == HEIGHT - 1;
            for (int dl = -HALF_LENGTH; dl <= HALF_LENGTH; dl++) {
                for (int dw = -HALF_WIDTH; dw <= HALF_WIDTH; dw++) {
                    if (cap || Math.abs(dw) == HALF_WIDTH || Math.abs(dl) == HALF_LENGTH) {
                        positions.add(new BlockPos(
                                structureCenter.getX() + facing.getXOffset() * dl + right.getXOffset() * dw,
                                floorY + dy,
                                structureCenter.getZ() + facing.getZOffset() * dl + right.getZOffset() * dw));
                    }
                }
            }
        }
        return positions;
    }

    TankLevelAlarm levelAlarm() {
        return levelAlarm;
    }

    int levelAlarmSignal() {
        return formed && !isInvalid() && levelAlarm.active() ? 15 : 0;
    }

    private void updateLevelAlarm() {
        if (world == null || world.isRemote || !world.isBlockLoaded(pos, false)) return;
        if (formed && levelAlarm.update(tank.getFluidAmount(), tank.getCapacity())) markDirty();
        int signal = levelAlarmSignal();
        if (signal == previousLevelAlarmSignal) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != CropManager.FUEL_TANK) return;
        BlockPos front = pos.offset(state.getValue(FuelTankBlock.FACING));
        if (!world.isBlockLoaded(front, false)) return;
        previousLevelAlarmSignal = signal;
        world.neighborChanged(front, state.getBlock(), pos);
    }

    private void changed() {
        updateLevelAlarm();
        markDirty();
        if (world != null && !world.isRemote && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
            int signal = comparatorSignal();
            if (signal != previousSignal) {
                previousSignal = signal;
                if (state.getBlock() == CropManager.FUEL_TANK) {
                    world.updateComparatorOutputLevel(pos, state.getBlock());
                }
                updateShellComparators();
            }
        }
    }

    private void updateShellComparators() {
        if (world == null || world.isRemote || center == null) return;
        for (BlockPos shell : shellPositions(center, baseY, structureFacing)) {
            if (!shell.equals(pos) && world.isBlockLoaded(shell, false)) {
                world.updateComparatorOutputLevel(shell, CropManager.FUEL_TANK_CASING);
            }
        }
    }

    @Override
    public boolean usable(EntityPlayer player) {
        if (super.usable(player)) return true;
        if (!formed || center == null || isInvalid() || world == null || player.world != world
                || !world.isBlockLoaded(pos, false) || world.getTileEntity(pos) != this) return false;
        for (BlockPos part : shellPositions(center, baseY, structureFacing)) {
            if (player.getDistanceSq(part) <= 64 && world.isBlockLoaded(part, false)
                    && world.getBlockState(part).getBlock() == CropManager.FUEL_TANK_CASING) return true;
        }
        return false;
    }

    @Override
    public boolean isFormed() {
        return formed;
    }

    @Override
    public int comparatorSignal() {
        return formed ? StorageMultiblockSupport.comparatorSignal(tank.getFluidAmount(), tank.getCapacity()) : 0;
    }

    @Override
    public boolean openFromCasing(EntityPlayer player) {
        tryForm();
        if (!formed) return false;
        player.openGui(CropManager.instance, GUI, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    @Override
    public void casingBroken(BlockPos casingPos) {
        if (formed && containsCasing(casingPos)) setFormed(false);
    }

    @Override
    public boolean containsCasing(@Nullable BlockPos candidate) {
        if (center == null || candidate == null || candidate.equals(pos)) return false;
        int dy = candidate.getY() - baseY;
        if (dy < 0 || dy >= HEIGHT) return false;
        int rx = candidate.getX() - center.getX();
        int rz = candidate.getZ() - center.getZ();
        EnumFacing right = structureFacing.rotateY();
        int dl = Math.abs(rx * structureFacing.getXOffset() + rz * structureFacing.getZOffset());
        int dw = Math.abs(rx * right.getXOffset() + rz * right.getZOffset());
        if (dl > HALF_LENGTH || dw > HALF_WIDTH) return false;
        return dy == 0 || dy == HEIGHT - 1 || dw == HALF_WIDTH || dl == HALF_LENGTH;
    }

    @Override
    public boolean isExterior(BlockPos at, @Nullable EnumFacing side) {
        if (side == null || center == null) return side == null;
        if (side == EnumFacing.DOWN) return at.getY() == baseY;
        if (side == EnumFacing.UP) return at.getY() == baseY + HEIGHT - 1;
        int rx = at.getX() - center.getX();
        int rz = at.getZ() - center.getZ();
        int proj = rx * side.getXOffset() + rz * side.getZOffset();
        int limit = side.getAxis() == structureFacing.getAxis() ? HALF_LENGTH : HALF_WIDTH;
        return proj == limit;
    }

    @Override
    public boolean hasPortCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return formed && !isInvalid() && capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
    }

    @SuppressWarnings("unchecked")
    @Override
    @Nullable
    public <T> T getPortCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (!formed || isInvalid() || capability != CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return null;
        return (T) (side == null ? unsidedPort : sideHandlers[side.getIndex()]);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return (formed && isExterior(pos, facing) && hasPortCapability(capability, facing))
                || super.hasCapability(capability, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (formed && isExterior(pos, facing) && hasPortCapability(capability, facing)) {
            return getPortCapability(capability, facing);
        }
        return super.getCapability(capability, facing);
    }

    public NBTTagCompound writeItemData() {
        NBTTagCompound tag = writeToNBT(new NBTTagCompound());
        tag.removeTag("x");
        tag.removeTag("y");
        tag.removeTag("z");
        tag.setBoolean("FuelTankFormed", false);
        tag.removeTag("StructureCenter");
        tag.removeTag("StructureBaseY");
        return tag;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        tag.setTag("Inventory", inventory.serializeNBT());
        writeSettings(tag);
        tag.setInteger("StructureBaseY", baseY);
        tag.setInteger("StructureFacing", structureFacing.getHorizontalIndex());
        tag.setBoolean("FuelTankFormed", formed);
        if (center != null) tag.setLong("StructureCenter", center.toLong());
        tag.setBoolean("AutoPush", autoPush);
        tag.setBoolean("AutoPull", autoPull);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readFixedInventory(inventory, tag.getCompoundTag("Inventory"), INVENTORY_SLOTS);
        readSettings(tag);
        StorageMultiblockSupport.readFluidTank(tank, tag.getCompoundTag("Tank"));
        baseY = tag.getInteger("StructureBaseY");
        structureFacing = EnumFacing.byHorizontalIndex(tag.getInteger("StructureFacing") & 3);
        center = tag.hasKey("StructureCenter", 4) ? BlockPos.fromLong(tag.getLong("StructureCenter")) : null;
        autoPush = !tag.hasKey("AutoPush") || tag.getBoolean("AutoPush");
        autoPull = tag.getBoolean("AutoPull");
        boolean worldSave = tag.hasKey("x") && tag.hasKey("y") && tag.hasKey("z");
        formed = worldSave && tag.getBoolean("FuelTankFormed") && center != null;
        refreshCapacity();
    }

    @Override
    public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        FluidStack fluid = tank.getFluid();
        tag.setInteger("FluidAmount", tank.getFluidAmount());
        tag.setInteger("TankCapacity", tank.getCapacity());
        tag.setString("FluidName", fluid == null ? "" : fluid.getFluid().getName());
        tag.setBoolean("Formed", formed);
        tag.setBoolean("AutoPush", autoPush);
        tag.setBoolean("AutoPull", autoPull);
        tag.setInteger("Signal", comparatorSignal());
        writeSettings(tag);
        return tag;
    }

    @Override
    public void acceptGuiState(NBTTagCompound tag) {
        tank.setCapacity(Math.max(1000, tag.getInteger("TankCapacity")));
        readSettings(tag);
        String fluidName = tag.getString("FluidName");
        int amount = tag.getInteger("FluidAmount");
        Fluid fluid = fluidName.isEmpty() ? null : FluidRegistry.getFluid(fluidName);
        tank.setFluid(fluid == null || amount <= 0 ? null : new FluidStack(fluid, amount));
        formed = tag.getBoolean("Formed");
        autoPush = tag.getBoolean("AutoPush");
        autoPull = tag.getBoolean("AutoPull");
    }

    private void writeSettings(NBTTagCompound tag) {
        levelAlarm.write(tag);
        tag.setIntArray("TankPorts", portModes);
        tag.setInteger("TankRedstone", redstoneMode);
        if (filter != null) tag.setTag("Filter", filter.writeToNBT(new NBTTagCompound()));
    }

    private void readSettings(NBTTagCompound tag) {
        levelAlarm.read(tag);
        int[] saved = tag.getIntArray("TankPorts");
        if (saved.length == portModes.length) {
            for (int i = 0; i < portModes.length; i++) {
                portModes[i] = Math.max(CLOSED, Math.min(BOTH, saved[i]));
            }
        }
        redstoneMode = Math.max(0, Math.min(2, tag.getInteger("TankRedstone")));
        filter = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("Filter"));
    }

    private static void readFixedInventory(ItemStackHandler target, NBTTagCompound saved, int slots) {
        NBTTagCompound copy = saved.copy();
        copy.setInteger("Size", slots);
        target.deserializeNBT(copy);
    }

    @Override
    public boolean control(int action, EntityPlayer player) {
        if (!formed || world == null || world.isRemote || player == null || !usable(player)) return false;
        if (action == 0) {
            autoPush = !autoPush;
        } else if (action == 1) {
            redstoneMode = (redstoneMode + 1) % 3;
        } else if (action == 2) {
            autoPull = !autoPull;
        } else if (action >= 10 && action < 16) {
            int i = action - 10;
            portModes[i] = (portModes[i] + 1) % 4;
        } else if (action == 30) {
            FluidStack sample = FluidUtil.getFluidContained(player.inventory.getItemStack());
            if (sample == null || (tank.getFluid() != null && !sample.isFluidEqual(tank.getFluid()))) return false;
            filter = new FluidStack(sample, 1);
        } else if (action == 31) {
            if (!player.inventory.getItemStack().isEmpty()) return false;
            filter = null;
        } else if (!levelAlarm.control(action)) {
            return false;
        }
        changed();
        return true;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager manager, SPacketUpdateTileEntity packet) {
        boolean previousFormed = formed;
        BlockPos previousCenter = center;
        readFromNBT(packet.getNbtCompound());
        if (previousFormed != formed && world != null) {
            BlockPos redraw = center != null ? center : previousCenter;
            if (redraw != null) {
                world.markBlockRangeForRenderUpdate(
                        redraw.add(-2, 0, -2), redraw.add(2, HEIGHT - 1, 2));
            } else {
                world.markBlockRangeForRenderUpdate(pos.add(-2, -1, -2), pos.add(2, 1, 2));
            }
        }
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
    }

    @Override
    public boolean shouldRefresh(net.minecraft.world.World world, BlockPos pos,
            IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    public AxisAlignedBB renderBounds() {
        if (center == null) return new AxisAlignedBB(pos);
        return new AxisAlignedBB(center.getX() - 2.5, baseY, center.getZ() - 2.5,
                center.getX() + 3.5, baseY + HEIGHT + 0.5, center.getZ() + 3.5);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return renderBounds();
    }
}
