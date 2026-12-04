package br.cropmanager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/**
 * Shared TileEntity for the Fluid Pipe family:
 * PIPE, RESTRICTOR (valve), ROUTER (6-side fluid filter), ADVANCED (4 parallel fluid channels),
 * OVERFLOW (excess void drain), and CHECK (one-way anti-backflow valve).
 */
public final class FluidPipeTile extends FarmTile implements ITickable {
    public static final int ROUTER_GUI = 28;
    public static final int ADVANCED_CHANNELS = 4;
    private static final int MAX_NETWORK_NODES = 256;
    private static final ThreadLocal<Boolean> TRANSFERRING = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final EnumFacing[][] SINGLE_DIR = new EnumFacing[EnumFacing.VALUES.length][1];

    static {
        for (EnumFacing face : EnumFacing.VALUES) {
            SINGLE_DIR[face.getIndex()][0] = face;
        }
    }

    public FluidPipeBlock.Kind kind = FluidPipeBlock.Kind.PIPE;
    public boolean powered;
    public boolean valveInverted;
    public EnumFacing outputSide = EnumFacing.NORTH;
    public int disconnectedMask;
    private int extractOnlyMask;
    public int cooldown;
    private int rrCursor;

    /** Per-face fluid filters for ROUTER (index = EnumFacing.getIndex()). */
    private final FluidStack[] routerFilters = new FluidStack[6];
    /** Per-face default/fallback route flags for ROUTER (bitmask). */
    public int routerDefaultMask = 0x3F;

    private final IFluidHandler[] sidedHandlers = new IFluidHandler[6];
    private final IFluidHandler unsidedHandler = createHandler(null);

    public FluidPipeTile() {
        this(FluidPipeBlock.Kind.PIPE);
    }

    public FluidPipeTile(FluidPipeBlock.Kind kind) {
        this.kind = kind != null ? kind : FluidPipeBlock.Kind.PIPE;
        for (EnumFacing side : EnumFacing.VALUES) {
            sidedHandlers[side.getIndex()] = createHandler(side);
        }
    }

    public boolean isDisconnected(@Nullable EnumFacing side) {
        return side != null && (disconnectedMask & (1 << side.getIndex())) != 0;
    }

    public boolean toggleDisconnected(EnumFacing side) {
        boolean next = !isDisconnected(side);
        setDisconnected(side, next);
        return next;
    }

    public boolean isExtractFace(@Nullable EnumFacing side) {
        return side != null && (extractOnlyMask & (1 << side.getIndex())) != 0;
    }

    boolean toggleExtractFace(EnumFacing side) {
        int bit = 1 << side.getIndex();
        extractOnlyMask ^= bit;
        syncClient();
        return (extractOnlyMask & bit) != 0;
    }

    public void setDisconnected(EnumFacing side, boolean disconnected) {
        int bit = 1 << side.getIndex();
        if (disconnected) disconnectedMask |= bit;
        else disconnectedMask &= ~bit;
        syncClient();
    }

    @Nullable
    public FluidStack routerFilter(EnumFacing side) {
        return routerFilters[side.getIndex()];
    }

    public void setRouterFilter(EnumFacing side, @Nullable FluidStack fluid) {
        routerFilters[side.getIndex()] = (fluid == null || fluid.getFluid() == null) ? null : new FluidStack(fluid.getFluid(), 1);
        syncClient();
    }

    public boolean isRouterDefault(EnumFacing side) {
        return (routerDefaultMask & (1 << side.getIndex())) != 0;
    }

    public void setRouterDefault(EnumFacing side, boolean enabled) {
        int bit = 1 << side.getIndex();
        if (enabled) routerDefaultMask |= bit;
        else routerDefaultMask &= ~bit;
        syncClient();
    }

    public boolean hasAnyRouterFilter() {
        for (FluidStack f : routerFilters) {
            if (f != null) return true;
        }
        return false;
    }

    public boolean isOpen() {
        if (kind != FluidPipeBlock.Kind.RESTRICTOR) return true;
        if (world != null && pos != null && world.isBlockLoaded(pos, false)) {
            powered = world.isBlockPowered(pos);
        }
        return valveInverted ? !powered : powered;
    }

    public EnumFacing routerOutput() {
        if ((kind == FluidPipeBlock.Kind.CHECK || kind == FluidPipeBlock.Kind.ROUTER)
                && world != null && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            if (state != null && state.getProperties().containsKey(FluidPipeBlock.FACING)) {
                outputSide = state.getValue(FluidPipeBlock.FACING);
            }
        }
        return outputSide != null ? outputSide : EnumFacing.NORTH;
    }

    public boolean allowsInputFrom(@Nullable EnumFacing side) {
        if (isDisconnected(side)) return false;
        if (!isOpen()) return false;
        if (kind == FluidPipeBlock.Kind.CHECK && side != null && side == routerOutput()) return false;
        if (kind == FluidPipeBlock.Kind.ROUTER && !hasAnyRouterFilter() && side != null && side == routerOutput()) return false;
        return true;
    }

    private static final int PRESSURIZED_INTERVAL = 5;
    private static final int FLUID_DECAY_TICKS = 20;
    private String renderedFluidName = "";
    private int fluidDecayTicks;

    public String renderedFluidName() {
        return renderedFluidName;
    }

    private void recordFlow(Fluid fluid) {
        if (kind != FluidPipeBlock.Kind.PRESSURIZED) return;
        fluidDecayTicks = FLUID_DECAY_TICKS;
        setRenderedFluidName(fluid.getName());
    }

    private void setRenderedFluidName(String name) {
        if (name.equals(renderedFluidName)) return;
        renderedFluidName = name;
        syncClient();
    }

    private int transferRate() {
        if (kind == FluidPipeBlock.Kind.PRESSURIZED) return Math.max(1, ManagerConfig.pressurizedPipeTransferPerCycle);
        int base = Math.max(1, ManagerConfig.fluidPipeTransferMb);
        return kind == FluidPipeBlock.Kind.ADVANCED ? base * ADVANCED_CHANNELS : base;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote || pos == null || !world.isBlockLoaded(pos, false)) return;
        if (kind == FluidPipeBlock.Kind.PRESSURIZED && fluidDecayTicks > 0 && --fluidDecayTicks == 0) {
            setRenderedFluidName("");
        }
        if (kind == FluidPipeBlock.Kind.RESTRICTOR) {
            boolean nowPowered = world.isBlockPowered(pos);
            if (powered != nowPowered) {
                powered = nowPowered;
                markDirty();
            }
            boolean open = isOpen();
            IBlockState state = world.getBlockState(pos);
            if (state != null && state.getProperties().containsKey(FluidPipeBlock.POWERED)
                    && state.getValue(FluidPipeBlock.POWERED) != open) {
                world.setBlockState(pos, state.withProperty(FluidPipeBlock.POWERED, open), 3);
            }
            if (!open) return;
        }
        if (kind == FluidPipeBlock.Kind.OVERFLOW) return;

        int interval = kind == FluidPipeBlock.Kind.PRESSURIZED
                ? PRESSURIZED_INTERVAL : Math.max(1, ManagerConfig.fluidPipeIntervalTicks);
        if (++cooldown < interval) return;
        cooldown = 0;

        int maxMb = transferRate();
        int maxChannels = kind == FluidPipeBlock.Kind.ADVANCED ? ADVANCED_CHANNELS : 1;
        Set<Fluid> transferredFluids = new HashSet<>();

        for (EnumFacing side : EnumFacing.VALUES) {
            if (transferredFluids.size() >= maxChannels) break;
            if (!allowsInputFrom(side)) continue;
            BlockPos adjPos = pos.offset(side);
            if (adjPos.getY() < 0 || adjPos.getY() >= world.getHeight() || !world.isBlockLoaded(adjPos, false)) continue;
            TileEntity adj = world.getTileEntity(adjPos);
            if (adj == null || adj.isInvalid() || adj instanceof FluidPipeTile) continue;
            IFluidHandler src = adj.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
            if (src == null) continue;

            if (kind == FluidPipeBlock.Kind.ADVANCED) {
                pullMultiChannel(adjPos, src, maxMb, maxChannels, transferredFluids);
            } else {
                FluidStack available = src.drain(maxMb, false);
                if (available == null || available.amount <= 0) continue;
                if (pullSingleFluid(adjPos, src, available)) {
                    transferredFluids.add(available.getFluid());
                }
            }
        }
    }

    private void pullMultiChannel(BlockPos adjPos, IFluidHandler src, int maxMb,
            int maxChannels, Set<Fluid> transferredFluids) {
        IFluidTankProperties[] props = src.getTankProperties();
        boolean triedProps = false;
        if (props != null) {
            for (IFluidTankProperties prop : props) {
                if (transferredFluids.size() >= maxChannels) return;
                if (prop == null) continue;
                FluidStack contents = prop.getContents();
                if (contents == null || contents.amount <= 0 || transferredFluids.contains(contents.getFluid())) continue;
                triedProps = true;
                FluidStack probe = src.drain(new FluidStack(contents.getFluid(), Math.min(maxMb, contents.amount)), false);
                if (probe != null && probe.amount > 0 && pullSingleFluid(adjPos, src, probe)) {
                    transferredFluids.add(probe.getFluid());
                }
            }
        }
        if (!triedProps && transferredFluids.size() < maxChannels) {
            FluidStack available = src.drain(maxMb, false);
            if (available != null && available.amount > 0 && !transferredFluids.contains(available.getFluid())) {
                if (pullSingleFluid(adjPos, src, available)) {
                    transferredFluids.add(available.getFluid());
                }
            }
        }
    }

    private boolean pullSingleFluid(BlockPos adjPos, IFluidHandler src, FluidStack available) {
        int simAccepted = distributeToNetwork(adjPos, available, false, true, src);
        if (simAccepted <= 0) return false;

        FluidStack simDrained = src.drain(new FluidStack(available, simAccepted), false);
        if (simDrained == null || simDrained.amount <= 0) return false;

        int verifiedAccept = distributeToNetwork(adjPos, simDrained, false, true, src);
        if (verifiedAccept <= 0) return false;

        FluidStack drained = src.drain(new FluidStack(simDrained, verifiedAccept), true);
        if (drained != null && drained.amount > 0) {
            distributeToNetwork(adjPos, drained, true, true, src);
            return true;
        }
        return false;
    }

    int distributeToNetwork(@Nullable BlockPos sourceBlockPos, FluidStack resource, boolean doFill,
            boolean autoPull, @Nullable IFluidHandler autoPullSource) {
        if (resource == null || resource.amount <= 0 || world == null || (doFill && world.isRemote) || pos == null || !isOpen()) return 0;
        if (Boolean.TRUE.equals(TRANSFERRING.get())) return 0;

        TRANSFERRING.set(Boolean.TRUE);
        try {
            DiscoveryResult discovery = discoverEndpoints(sourceBlockPos, autoPullSource, resource);
            List<Endpoint> endpoints = discovery.endpoints;
            if (endpoints.isEmpty() && !discovery.hasOverflow) return 0;

            boolean srcCanFill = autoPull && autoPullSource != null && canFillFluid(autoPullSource, resource);
            int srcAmount = srcCanFill ? (fluidAmount(autoPullSource, resource) + (doFill ? resource.amount : 0)) : 0;

            int remaining = resource.amount;
            int moved = 0;
            int count = endpoints.size();
            if (count > 0) {
                int start = Math.floorMod(rrCursor, count);
                for (int i = 0; i < count && remaining > 0; i++) {
                    Endpoint ep = endpoints.get((start + i) % count);
                    int limit = remaining;
                    if (srcCanFill && !ep.routed && canDrainFluid(ep.handler, resource)) {
                        int dstAmount = fluidAmount(ep.handler, resource);
                        if (srcAmount <= dstAmount + 1) continue;
                        limit = Math.min(limit, (srcAmount - dstAmount) / 2);
                        if (limit <= 0) continue;
                    }
                    int accepted = Math.max(0, Math.min(limit, ep.handler.fill(new FluidStack(resource, limit), doFill)));
                    if (accepted > 0) {
                        if (doFill) {
                            for (PipeStep step = ep.path; step != null; step = step.previous) {
                                step.pipe.recordFlow(resource.getFluid());
                            }
                        }
                        moved += accepted;
                        remaining -= accepted;
                        if (srcCanFill) srcAmount -= accepted;
                        if (doFill) rrCursor = (start + i + 1) % count;
                    }
                }
            }
            // Overflow pipe voids remaining excess ONLY after all normal tanks/machines in the network are full
            if (remaining > 0 && discovery.hasOverflow) {
                if (doFill) {
                    for (PipeStep step = discovery.overflow; step != null; step = step.previous) {
                        step.pipe.recordFlow(resource.getFluid());
                    }
                }
                moved += remaining;
                remaining = 0;
            }
            if (doFill && moved < resource.amount && autoPullSource != null) {
                int leftover = resource.amount - moved;
                autoPullSource.fill(new FluidStack(resource, leftover), true);
            }
            return moved;
        } finally {
            TRANSFERRING.set(Boolean.FALSE);
        }
    }

    private EnumFacing[] routerExitsFor(FluidStack resource) {
        if (!hasAnyRouterFilter()) {
            return SINGLE_DIR[routerOutput().getIndex()];
        }
        List<EnumFacing> matched = new ArrayList<>(6);
        for (EnumFacing dir : EnumFacing.VALUES) {
            if (isDisconnected(dir)) continue;
            FluidStack filter = routerFilters[dir.getIndex()];
            if (filter != null && filter.isFluidEqual(resource)) {
                matched.add(dir);
            }
        }
        if (!matched.isEmpty()) {
            return matched.toArray(new EnumFacing[0]);
        }
        List<EnumFacing> fallback = new ArrayList<>(6);
        for (EnumFacing dir : EnumFacing.VALUES) {
            if (isDisconnected(dir)) continue;
            if (routerFilters[dir.getIndex()] == null && isRouterDefault(dir)) {
                fallback.add(dir);
            }
        }
        return fallback.toArray(new EnumFacing[0]);
    }

    private DiscoveryResult discoverEndpoints(@Nullable BlockPos sourceBlockPos,
            @Nullable IFluidHandler excludeHandler, FluidStack resource) {
        Map<Long, Boolean> visitedPipes = new HashMap<>();
        Map<Long, Endpoint[]> foundByPos = new HashMap<>();
        List<Endpoint> found = new ArrayList<>();
        Queue<PipeStep> queue = new ArrayDeque<>();
        BlockPos.MutableBlockPos nextPos = new BlockPos.MutableBlockPos();
        int maxY = world.getHeight();
        PipeStep overflow = null;

        boolean startRouted = (kind == FluidPipeBlock.Kind.ROUTER || kind == FluidPipeBlock.Kind.CHECK);
        visitedPipes.put(pos.toLong(), startRouted);
        queue.add(new PipeStep(this, startRouted, null));

        while (!queue.isEmpty()) {
            PipeStep step = queue.poll();
            FluidPipeTile cur = step.pipe;
            if (overflow == null && cur.kind == FluidPipeBlock.Kind.OVERFLOW) {
                overflow = step;
            }
            EnumFacing[] exits;
            if (cur.kind == FluidPipeBlock.Kind.CHECK) {
                exits = SINGLE_DIR[cur.routerOutput().getIndex()];
            } else if (cur.kind == FluidPipeBlock.Kind.ROUTER) {
                exits = cur.routerExitsFor(resource);
            } else {
                exits = EnumFacing.VALUES;
            }

            for (EnumFacing dir : exits) {
                if (cur.isDisconnected(dir)) continue;
                nextPos.setPos(cur.pos).move(dir);
                if (nextPos.getY() < 0 || nextPos.getY() >= maxY || !world.isBlockLoaded(nextPos, false)) continue;
                if (sourceBlockPos != null && nextPos.equals(sourceBlockPos)) continue;
                TileEntity te = world.getTileEntity(nextPos);
                if (te == null || te.isInvalid()) continue;

                EnumFacing targetFace = dir.getOpposite();
                long key = nextPos.toLong();
                if (te instanceof FluidPipeTile) {
                    FluidPipeTile nextPipe = (FluidPipeTile) te;
                    if (!nextPipe.allowsInputFrom(targetFace)) continue;
                    boolean nextRouted = step.routed
                            || nextPipe.kind == FluidPipeBlock.Kind.ROUTER
                            || nextPipe.kind == FluidPipeBlock.Kind.CHECK;
                    Boolean prev = visitedPipes.get(key);
                    if (prev == null) {
                        if (visitedPipes.size() >= MAX_NETWORK_NODES) continue;
                        visitedPipes.put(key, nextRouted);
                        queue.add(new PipeStep(nextPipe, nextRouted, step));
                    } else if (!prev && nextRouted) {
                        visitedPipes.put(key, Boolean.TRUE);
                        queue.add(new PipeStep(nextPipe, true, step));
                    }
                } else {
                    if ((cur.extractOnlyMask & (1 << dir.getIndex())) != 0) continue;
                    IFluidHandler handler = te.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, targetFace);
                    if (handler != null && handler != excludeHandler) {
                        Endpoint[] slots = foundByPos.get(key);
                        if (slots == null) {
                            slots = new Endpoint[EnumFacing.VALUES.length];
                            foundByPos.put(key, slots);
                        }
                        int idx = targetFace.getIndex();
                        Endpoint existing = slots[idx];
                        if (existing == null) {
                            Endpoint created = new Endpoint(handler, step);
                            slots[idx] = created;
                            found.add(created);
                        } else if (!existing.routed && step.routed) {
                            int listIdx = found.indexOf(existing);
                            Endpoint updated = new Endpoint(handler, step);
                            slots[idx] = updated;
                            if (listIdx >= 0) found.set(listIdx, updated);
                        }
                    }
                }
            }
        }
        return new DiscoveryResult(found, overflow);
    }

    private static boolean canFillFluid(IFluidHandler handler, FluidStack sample) {
        IFluidTankProperties[] props = handler.getTankProperties();
        if (props == null) return false;
        for (IFluidTankProperties p : props) {
            if (p != null && p.canFill() && p.canFillFluidType(sample)) return true;
        }
        return false;
    }

    private static boolean canDrainFluid(IFluidHandler handler, FluidStack sample) {
        IFluidTankProperties[] props = handler.getTankProperties();
        if (props == null) return false;
        for (IFluidTankProperties p : props) {
            if (p != null && p.canDrain() && p.canDrainFluidType(sample)) return true;
        }
        return false;
    }

    private static int fluidAmount(IFluidHandler handler, FluidStack target) {
        IFluidTankProperties[] props = handler.getTankProperties();
        if (props == null) return 0;
        int sum = 0;
        for (IFluidTankProperties p : props) {
            if (p == null) continue;
            FluidStack c = p.getContents();
            if (c != null && c.isFluidEqual(target)) sum += Math.max(0, c.amount);
        }
        return sum;
    }

    private IFluidHandler createHandler(@Nullable final EnumFacing side) {
        return new IFluidHandler() {
            @Override
            public IFluidTankProperties[] getTankProperties() {
                final boolean canReceive = allowsInputFrom(side);
                return new IFluidTankProperties[] {
                    new IFluidTankProperties() {
                        @Override public FluidStack getContents() { return null; }
                        @Override public int getCapacity() { return transferRate(); }
                        @Override public boolean canFill() { return canReceive; }
                        @Override public boolean canDrain() { return false; }
                        @Override public boolean canFillFluidType(FluidStack fluid) { return canReceive && fluid != null; }
                        @Override public boolean canDrainFluidType(FluidStack fluid) { return false; }
                    }
                };
            }

            @Override
            public int fill(FluidStack resource, boolean doFill) {
                if (resource == null || resource.amount <= 0 || !allowsInputFrom(side)) return 0;
                BlockPos origin = (pos != null && side != null) ? pos.offset(side) : null;
                return distributeToNetwork(origin, resource, doFill, false, null);
            }

            @Override public FluidStack drain(FluidStack resource, boolean doDrain) { return null; }
            @Override public FluidStack drain(int maxDrain, boolean doDrain) { return null; }
        };
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && isDisconnected(facing)) return false;
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            if (isDisconnected(facing)) return null;
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(
                    facing == null ? unsidedHandler : sidedHandlers[facing.getIndex()]);
        }
        return super.getCapability(capability, facing);
    }

    void syncClient() {
        markDirty();
        if (world != null && !world.isRemote && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("RouterDef", routerDefaultMask);
        for (int i = 0; i < 6; i++) {
            tag.setString("RF" + i, routerFilters[i] == null ? "" : routerFilters[i].getFluid().getName());
        }
        return tag;
    }

    @Override
    public void acceptGuiState(NBTTagCompound tag) {
        routerDefaultMask = tag.getInteger("RouterDef") & 0x3F;
        for (int i = 0; i < 6; i++) {
            String name = tag.getString("RF" + i);
            Fluid f = name.isEmpty() ? null : FluidRegistry.getFluid(name);
            routerFilters[i] = f == null ? null : new FluidStack(f, 1);
        }
    }

    @Override
    public boolean control(int action, EntityPlayer player) {
        if (kind != FluidPipeBlock.Kind.ROUTER || !usable(player)) return false;
        if (action >= 0 && action < 6) {
            // Set filter from held/cursor fluid container
            FluidStack sample = FluidUtil.getFluidContained(player.inventory.getItemStack());
            if (sample == null) sample = FluidUtil.getFluidContained(player.getHeldItemMainhand());
            if (sample == null) sample = FluidUtil.getFluidContained(player.getHeldItemOffhand());
            if (sample != null) setRouterFilter(EnumFacing.byIndex(action), sample);
            return true;
        }
        if (action >= 10 && action < 16) {
            // Clear filter on face
            setRouterFilter(EnumFacing.byIndex(action - 10), null);
            return true;
        }
        if (action >= 20 && action < 26) {
            // Toggle default/fallback flag on face
            EnumFacing face = EnumFacing.byIndex(action - 20);
            setRouterDefault(face, !isRouterDefault(face));
            return true;
        }
        return false;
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
        int prevMask = disconnectedMask;
        boolean prevInv = valveInverted;
        readFromNBT(packet.getNbtCompound());
        if (world != null && (prevMask != disconnectedMask || prevInv != valveInverted)) {
            world.markBlockRangeForRenderUpdate(pos.add(-1, -1, -1), pos.add(1, 1, 1));
        }
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
    }

    @Override
    public void markDirty() {
        if (world != null && !world.isRemote && pos != null && world.isBlockLoaded(pos, false)) {
            world.markChunkDirty(pos, this);
        }
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Kind", kind.ordinal());
        tag.setBoolean("Powered", powered);
        tag.setBoolean("ValveInverted", valveInverted);
        tag.setInteger("OutputSide", (outputSide != null ? outputSide : EnumFacing.NORTH).getIndex());
        tag.setInteger("DisconnectedMask", disconnectedMask & 0x3F);
        tag.setInteger("ExtractOnlyMask", extractOnlyMask & 0x3F);
        tag.setInteger("RouterDef", routerDefaultMask & 0x3F);
        for (int i = 0; i < 6; i++) {
            if (routerFilters[i] != null) {
                tag.setString("RF" + i, routerFilters[i].getFluid().getName());
            }
        }
        tag.setInteger("Cooldown", cooldown);
        if (kind == FluidPipeBlock.Kind.PRESSURIZED) tag.setString("RenderedFluid", renderedFluidName);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        FluidPipeBlock.Kind[] kinds = FluidPipeBlock.Kind.values();
        int k = tag.getInteger("Kind");
        kind = kinds[k >= kinds.length ? FluidPipeBlock.Kind.CHECK.ordinal() : Math.max(0, k)];
        powered = tag.getBoolean("Powered");
        valveInverted = tag.getBoolean("ValveInverted");
        int sideIdx = tag.hasKey("OutputSide") ? tag.getInteger("OutputSide") : EnumFacing.NORTH.getIndex();
        if (sideIdx < 0 || sideIdx > 5) sideIdx = EnumFacing.NORTH.getIndex();
        outputSide = EnumFacing.byIndex(sideIdx);
        disconnectedMask = tag.getInteger("DisconnectedMask") & 0x3F;
        extractOnlyMask = tag.getInteger("ExtractOnlyMask") & 0x3F;
        routerDefaultMask = tag.hasKey("RouterDef") ? (tag.getInteger("RouterDef") & 0x3F) : 0x3F;
        for (int i = 0; i < 6; i++) {
            String name = tag.getString("RF" + i);
            Fluid f = name.isEmpty() ? null : FluidRegistry.getFluid(name);
            routerFilters[i] = f == null ? null : new FluidStack(f, 1);
        }
        cooldown = Math.max(0, tag.getInteger("Cooldown"));
        String fluid = tag.getString("RenderedFluid");
        renderedFluidName = kind == FluidPipeBlock.Kind.PRESSURIZED && FluidRegistry.getFluid(fluid) != null ? fluid : "";
        fluidDecayTicks = renderedFluidName.isEmpty() ? 0 : FLUID_DECAY_TICKS;
    }

    private static final class PipeStep {
        final FluidPipeTile pipe;
        final boolean routed;
        final PipeStep previous;
        PipeStep(FluidPipeTile pipe, boolean routed, PipeStep previous) {
            this.pipe = pipe;
            this.previous = previous;
            this.routed = routed;
        }
    }

    private static final class Endpoint {
        final IFluidHandler handler;
        final boolean routed;
        final PipeStep path;
        Endpoint(IFluidHandler handler, PipeStep path) {
            this.handler = handler;
            this.path = path;
            this.routed = path.routed;
        }
    }

    private static final class DiscoveryResult {
        final List<Endpoint> endpoints;
        final boolean hasOverflow;
        final PipeStep overflow;
        DiscoveryResult(List<Endpoint> endpoints, PipeStep overflow) {
            this.endpoints = endpoints;
            this.overflow = overflow;
            this.hasOverflow = overflow != null;
        }
    }
}
