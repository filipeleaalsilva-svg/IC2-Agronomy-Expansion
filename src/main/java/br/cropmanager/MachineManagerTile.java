package br.cropmanager;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;

public final class MachineManagerTile extends FarmTile implements ITickable {
    static final int GUI = 28;
    static final int SLOT_COUNT = 3;
    static final int RANGE = 32;
    static final int ALWAYS = 0;
    static final int WITH_SIGNAL = 1;
    static final int WITHOUT_SIGNAL = 2;
    static final int PULSE_TOGGLE = 3;
    static final int UNLINK_ACTION = 10;

    private final BlockPos[] targets = new BlockPos[SLOT_COUNT];
    private final int[] modes = new int[SLOT_COUNT];
    private final boolean[] pulses = {true, true, true};
    private NBTTagCompound clientState = new NBTTagCompound();
    private boolean inputPowered;
    private boolean sampled;
    private long previousSample = Long.MIN_VALUE;

    static boolean supports(TileEntity tile) {
        return tile instanceof ComposterTile || tile instanceof GrinGrinderTile || tile instanceof GrinExtractorTile
                || tile instanceof WeedExFactoryMachineTile;
    }

    private boolean isServer() {
        return world != null && !world.isRemote && !isInvalid()
                && world.isBlockLoaded(pos, false) && world.getTileEntity(pos) == this;
    }

    boolean link(BlockPos target, int dimension) {
        if (!isServer() || dimension != world.provider.getDimension() || target == null || slotOf(target) >= 0) return false;
        PoweredMachineTile machine = machineAt(target);
        if (machine == null || machine.hasOtherMachineManager(pos)) return false;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (targets[slot] != null) continue;
            targets[slot] = target.toImmutable();
            modes[slot] = ALWAYS;
            pulses[slot] = true;
            machine.setMachineManager(pos);
            markDirty();
            return true;
        }
        return false;
    }

    boolean unlink(int slot) {
        if (!isServer() || !validSlot(slot) || targets[slot] == null) return false;
        PoweredMachineTile machine = linkedMachine(slot);
        if (machine != null) machine.setMachineManager(null);
        targets[slot] = null;
        modes[slot] = ALWAYS;
        pulses[slot] = true;
        markDirty();
        return true;
    }

    boolean setMode(int slot, int mode) {
        if (!isServer() || !validSlot(slot) || targets[slot] == null || mode < ALWAYS || mode > PULSE_TOGGLE) return false;
        sampleInput();
        if (modes[slot] != mode) {
            modes[slot] = mode;
            pulses[slot] = true;
            markDirty();
        }
        return true;
    }

    boolean owns(FarmTile machine) {
        return supports(machine) && machine.getWorld() == world && slotOf(machine.getPos()) >= 0
                && pos.distanceSq(machine.getPos()) <= RANGE * RANGE;
    }

    boolean allows(FarmTile machine) {
        if (!owns(machine)) return true;
        sampleInput();
        return slotAllows(slotOf(machine.getPos()));
    }

    private boolean slotAllows(int slot) {
        switch (modes[slot]) {
            case WITH_SIGNAL: return inputPowered;
            case WITHOUT_SIGNAL: return !inputPowered;
            case PULSE_TOGGLE: return pulses[slot];
            default: return true;
        }
    }

    private int slotOf(BlockPos target) {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (target.equals(targets[slot])) return slot;
        }
        return -1;
    }

    @Nullable private PoweredMachineTile machineAt(BlockPos target) {
        if (target == null || target.getY() < 0 || target.getY() >= world.getHeight()
                || pos.distanceSq(target) > RANGE * RANGE || !world.isBlockLoaded(target, false)) return null;
        TileEntity tile = world.getTileEntity(target);
        return supports(tile) && !tile.isInvalid() ? (PoweredMachineTile) tile : null;
    }

    @Nullable private PoweredMachineTile linkedMachine(int slot) {
        PoweredMachineTile machine = machineAt(targets[slot]);
        return machine != null && pos.equals(machine.machineManager()) ? machine : null;
    }

    private static boolean validSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    @Nullable BlockPos target(int slot) { return validSlot(slot) ? targets[slot] : null; }
    int mode(int slot) { return validSlot(slot) ? modes[slot] : ALWAYS; }
    boolean pulseEnabled(int slot) { return validSlot(slot) && pulses[slot]; }
    boolean inputPowered() { return inputPowered; }

    @Override public void update() {
        if (isServer()) sampleInput();
    }

    private void sampleInput() {
        long tick = world.getTotalWorldTime();
        if (previousSample == tick) return;
        previousSample = tick;
        boolean powered = readInput();
        if (sampled && powered && !inputPowered) {
            for (int slot = 0; slot < SLOT_COUNT; slot++) {
                if (targets[slot] != null && modes[slot] == PULSE_TOGGLE) {
                    pulses[slot] = !pulses[slot];
                    markDirty();
                }
            }
        }
        inputPowered = powered;
        sampled = true;
    }

    private boolean readInput() {
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos neighbor = pos.offset(side);
            if (!world.isBlockLoaded(neighbor, false)) continue;
            IBlockState state = world.getBlockState(neighbor);
            if (state.getBlock().shouldCheckWeakPower(state, world, neighbor, side)) {
                // Vanilla strong-power lookup can inspect every adjacent block of the conductor.
                for (EnumFacing reach : EnumFacing.values()) {
                    BlockPos source = neighbor.offset(reach);
                    if (world.isBlockLoaded(source, false)
                            && world.getBlockState(source).getStrongPower(world, source, reach) > 0) return true;
                }
            } else if (world.getRedstonePower(neighbor, side) > 0) {
                return true;
            }
        }
        return false;
    }

    @Override public boolean control(int action, EntityPlayer player) {
        if (!isServer() || player == null || !usable(player) || !world.isBlockModifiable(player, pos)) return false;
        if (validSlot(action)) return setMode(action, (modes[action] + 1) % 4);
        return validSlot(action - UNLINK_ACTION) && unlink(action - UNLINK_ACTION);
    }

    @Override public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("InputPowered", inputPowered);
        NBTTagList slots = new NBTTagList();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            NBTTagCompound row = new NBTTagCompound();
            row.setInteger("Mode", modes[slot]);
            row.setBoolean("PulseEnabled", pulses[slot]);
            if (targets[slot] != null) {
                row.setLong("Target", targets[slot].toLong());
                PoweredMachineTile machine = isServer() ? linkedMachine(slot) : null;
                if (machine == null) {
                    row.setString("Status", "unavailable");
                } else {
                    IBlockState state = world.getBlockState(targets[slot]);
                    row.setString("Name", state.getBlock().getTranslationKey() + ".name");
                    row.setString("Status", !slotAllows(slot) ? "paused"
                            : state.getBlock() instanceof ManagerBlock && state.getValue(ManagerBlock.ACTIVE) ? "running" : "ready");
                }
            }
            slots.appendTag(row);
        }
        tag.setTag("MachineSlots", slots);
        return tag;
    }

    @Override public void acceptGuiState(NBTTagCompound tag) {
        clientState = tag;
    }

    NBTTagCompound clientState() { return clientState; }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList slots = new NBTTagList();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (targets[slot] == null) continue;
            NBTTagCompound row = new NBTTagCompound();
            row.setInteger("Slot", slot);
            row.setLong("Target", targets[slot].toLong());
            row.setInteger("Mode", modes[slot]);
            row.setBoolean("PulseEnabled", pulses[slot]);
            slots.appendTag(row);
        }
        tag.setTag("MachineSlots", slots);
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        java.util.Arrays.fill(targets, null);
        java.util.Arrays.fill(modes, ALWAYS);
        java.util.Arrays.fill(pulses, true);
        inputPowered = false;
        sampled = false;
        previousSample = Long.MIN_VALUE;
        NBTTagList slots = tag.getTagList("MachineSlots", 10);
        for (int i = 0; i < slots.tagCount(); i++) {
            NBTTagCompound row = slots.getCompoundTagAt(i);
            int slot = row.getInteger("Slot");
            if (!row.hasKey("Slot", 3) || !validSlot(slot) || targets[slot] != null || !row.hasKey("Target", 4)) continue;
            BlockPos target = BlockPos.fromLong(row.getLong("Target"));
            if (target.getY() < 0 || target.getY() >= 256 || pos.distanceSq(target) > RANGE * RANGE || slotOf(target) >= 0) continue;
            targets[slot] = target;
            int mode = row.getInteger("Mode");
            modes[slot] = mode >= ALWAYS && mode <= PULSE_TOGGLE ? mode : ALWAYS;
            pulses[slot] = !row.hasKey("PulseEnabled", 1) || row.getBoolean("PulseEnabled");
        }
    }
}
