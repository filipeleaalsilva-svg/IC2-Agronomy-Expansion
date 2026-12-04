package br.cropmanager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Cached BFS network graph for {@link HybridFiberCableTile} with 16 color-coded channels
 * for Items and Fluids, descending priority ordering, Round-Robin, Random, and Limit Item Filter.
 */
final class CableNetwork {
    static final int MAX_CABLES = 256;

    static final class InputEndpoint {
        final HybridFiberCableTile cable;
        final EnumFacing face;
        final int priority;
        final int distance;

        InputEndpoint(HybridFiberCableTile cable, EnumFacing face, int priority, int distance) {
            this.cable = cable;
            this.face = face;
            this.priority = priority;
            this.distance = distance;
        }
    }

    @SuppressWarnings("unchecked")
    private final List<InputEndpoint>[] itemInputs = new List[HybridFiberConfig.CHANNEL_COUNT];
    @SuppressWarnings("unchecked")
    private final List<InputEndpoint>[] fluidInputs = new List[HybridFiberConfig.CHANNEL_COUNT];
    private final List<HybridFiberCableTile> members = new ArrayList<>();
    private boolean valid = true;

    private CableNetwork() {
        for (int i = 0; i < HybridFiberConfig.CHANNEL_COUNT; i++) {
            itemInputs[i] = new ArrayList<>();
            fluidInputs[i] = new ArrayList<>();
        }
    }

    boolean isValid() {
        return valid;
    }

    void invalidate() {
        if (!valid) return;
        valid = false;
        for (HybridFiberCableTile member : members) {
            if (member.cachedNetwork == this) {
                member.cachedNetwork = null;
            }
        }
    }

    static CableNetwork getOrBuild(HybridFiberCableTile seed) {
        if (seed.cachedNetwork != null && seed.cachedNetwork.isValid()) {
            return seed.cachedNetwork;
        }
        return rebuild(seed.getWorld(), seed.getPos());
    }

    static CableNetwork rebuild(World world, BlockPos seedPos) {
        CableNetwork net = new CableNetwork();
        if (world == null || seedPos == null) return net;

        Queue<BlockPos> queue = new ArrayDeque<>();
        Queue<Integer> distQueue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(seedPos);
        distQueue.add(0);
        visited.add(seedPos);

        while (!queue.isEmpty() && net.members.size() < MAX_CABLES) {
            BlockPos pos = queue.poll();
            int dist = distQueue.poll();
            if (!isLoaded(world, pos)) continue;
            TileEntity te = world.getTileEntity(pos);
            if (!(te instanceof HybridFiberCableTile) || te.isInvalid()) continue;
            HybridFiberCableTile cable = (HybridFiberCableTile) te;
            if (cable.cachedNetwork != null && cable.cachedNetwork != net) {
                cable.cachedNetwork.valid = false;
            }
            cable.cachedNetwork = net;
            net.members.add(cable);

            for (EnumFacing side : EnumFacing.values()) {
                HybridFiberConfig.FaceConfig fc = cable.config.face(side);
                if (fc.itemConfig.inputEnabled) {
                    net.itemInputs[fc.itemConfig.inputChannel & 0xF].add(
                            new InputEndpoint(cable, side, fc.itemConfig.priority, dist));
                }
                if (fc.fluidConfig.inputEnabled) {
                    net.fluidInputs[fc.fluidConfig.inputChannel & 0xF].add(
                            new InputEndpoint(cable, side, fc.fluidConfig.priority, dist));
                }
                BlockPos neighbor = pos.offset(side);
                if (!visited.contains(neighbor) && isLoaded(world, neighbor)) {
                    TileEntity nTe = world.getTileEntity(neighbor);
                    if (nTe instanceof HybridFiberCableTile && !nTe.isInvalid()) {
                        visited.add(neighbor);
                        queue.add(neighbor);
                        distQueue.add(dist + 1);
                    }
                }
            }
        }

        Comparator<InputEndpoint> byPriorityDesc = (a, b) -> {
            int cmp = Integer.compare(b.priority, a.priority);
            return cmp != 0 ? cmp : Integer.compare(a.distance, b.distance);
        };
        for (int c = 0; c < HybridFiberConfig.CHANNEL_COUNT; c++) {
            net.itemInputs[c].sort(byPriorityDesc);
            net.fluidInputs[c].sort(byPriorityDesc);
        }
        return net;
    }

    static boolean redstoneAllows(World world, BlockPos pos, int redstoneMode) {
        if (redstoneMode == HybridFiberConfig.REDSTONE_ALWAYS) return true;
        if (redstoneMode == HybridFiberConfig.REDSTONE_NEVER) return false;
        boolean powered = world.isBlockPowered(pos) || world.getRedstonePowerFromNeighbors(pos) > 0;
        return redstoneMode == HybridFiberConfig.REDSTONE_HIGH ? powered : !powered;
    }

    boolean transferItems(HybridFiberCableTile sourceCable, EnumFacing sourceFace, Random rng) {
        World world = sourceCable.getWorld();
        if (world == null || world.isRemote || !sourceCable.isLive()) return false;
        HybridFiberConfig.DomainConfig outCfg = sourceCable.config.domain(sourceFace, false);
        if (!outCfg.outputEnabled) return false;
        if (!redstoneAllows(world, sourceCable.getPos(), outCfg.redstoneMode)) return false;

        BlockPos sourcePos = sourceCable.getPos().offset(sourceFace);
        if (!isLoaded(world, sourcePos)) return false;
        TileEntity sourceTile = world.getTileEntity(sourcePos);
        IItemHandler sourceHandler = CableEndpointAccess.resolveItemHandler(sourceTile, sourceFace.getOpposite());
        if (sourceHandler == null) return false;

        List<InputEndpoint> rawTargets = itemInputs[outCfg.outputChannel & 0xF];
        if (rawTargets.isEmpty()) return false;

        int budget = CableUpgradeItem.itemExtractCount(outCfg.upgrade0(), outCfg.upgrade1());
        List<InputEndpoint> ordered = orderByPriorityTier(rawTargets, outCfg.distributionMode, outCfg.roundRobinIndex, rng);

        boolean movedAny = false;
        int remainingBudget = budget;
        for (int slot = 0; slot < sourceHandler.getSlots() && remainingBudget > 0; slot++) {
            ItemStack simExtract = sourceHandler.extractItem(slot, remainingBudget, true);
            if (simExtract.isEmpty()) continue;

            for (int tIdx = 0; tIdx < ordered.size() && remainingBudget > 0; tIdx++) {
                InputEndpoint dest = ordered.get(tIdx);
                if (!dest.cable.isLive()) continue;
                BlockPos targetPos = dest.cable.getPos().offset(dest.face);
                if (!isLoaded(world, targetPos)) continue;
                if (sourcePos.equals(targetPos)) continue;

                TileEntity targetTile = world.getTileEntity(targetPos);
                if (sameVanillaChest(world, sourceTile, targetTile)) continue;
                IItemHandler targetHandler = CableEndpointAccess.resolveItemHandler(targetTile, dest.face.getOpposite());
                if (targetHandler == null || targetHandler == sourceHandler) continue;

                HybridFiberConfig.DomainConfig inCfg = dest.cable.config.domain(dest.face, false);
                if (!inCfg.inputEnabled) continue;
                ItemStack filter = inCfg.filterSlot();
                if (!CableFilterData.matchesItem(filter, simExtract)) continue;

                int allowedByLimit = remainingBudget;
                int limit = CableFilterData.itemLimit(filter, simExtract);
                if (limit >= 0) {
                    int currentInDest = countMatching(targetHandler, simExtract, filter);
                    int available = limit - currentInDest;
                    if (available <= 0) continue;
                    allowedByLimit = Math.min(allowedByLimit, available);
                }

                ItemStack probe = simExtract.copy();
                if (probe.getCount() > allowedByLimit) probe.setCount(allowedByLimit);
                ItemStack simRemainder = ItemHandlerHelper.insertItemStacked(targetHandler, probe, true);
                int canInsert = probe.getCount() - simRemainder.getCount();
                if (canInsert <= 0) continue;

                ItemStack extracted = sourceHandler.extractItem(slot, canInsert, false);
                if (extracted.isEmpty()) continue;

                ItemStack leftover = ItemHandlerHelper.insertItemStacked(targetHandler, extracted, false);
                int actuallyMoved = extracted.getCount() - leftover.getCount();
                if (!leftover.isEmpty()) {
                    sourceCable.restoreToSource(sourceHandler, slot, leftover);
                }
                if (actuallyMoved > 0) {
                    movedAny = true;
                    remainingBudget -= actuallyMoved;
                    if (outCfg.distributionMode == HybridFiberConfig.DIST_ROUND_ROBIN) {
                        outCfg.roundRobinIndex = (outCfg.roundRobinIndex + 1) % Math.max(1, ordered.size());
                    }
                    simExtract = sourceHandler.extractItem(slot, remainingBudget, true);
                    if (simExtract.isEmpty()) break;
                }
            }
        }
        if (movedAny) sourceCable.markDirty();
        return movedAny;
    }

    boolean transferFluids(HybridFiberCableTile sourceCable, EnumFacing sourceFace, Random rng) {
        World world = sourceCable.getWorld();
        if (world == null || world.isRemote || !sourceCable.isLive()) return false;
        HybridFiberConfig.DomainConfig outCfg = sourceCable.config.domain(sourceFace, true);
        if (!outCfg.outputEnabled) return false;
        if (!redstoneAllows(world, sourceCable.getPos(), outCfg.redstoneMode)) return false;

        BlockPos sourcePos = sourceCable.getPos().offset(sourceFace);
        if (!isLoaded(world, sourcePos)) return false;
        TileEntity sourceTile = world.getTileEntity(sourcePos);
        IFluidHandler sourceHandler = CableEndpointAccess.resolveFluidHandler(sourceTile, sourceFace.getOpposite());
        if (sourceHandler == null) return false;

        List<InputEndpoint> rawTargets = fluidInputs[outCfg.outputChannel & 0xF];
        if (rawTargets.isEmpty()) return false;

        int budget = CableUpgradeItem.fluidExtractAmount(outCfg.upgrade0(), outCfg.upgrade1());
        FluidStack simDrain = sourceHandler.drain(budget, false);
        if (simDrain == null || simDrain.amount <= 0) return false;

        List<InputEndpoint> ordered = orderByPriorityTier(rawTargets, outCfg.distributionMode, outCfg.roundRobinIndex, rng);
        boolean movedAny = false;
        int remaining = simDrain.amount;

        for (InputEndpoint dest : ordered) {
            if (remaining <= 0) break;
            if (!dest.cable.isLive()) continue;
            BlockPos targetPos = dest.cable.getPos().offset(dest.face);
            if (!isLoaded(world, targetPos) || sourcePos.equals(targetPos)) continue;

            TileEntity targetTile = world.getTileEntity(targetPos);
            IFluidHandler targetHandler = CableEndpointAccess.resolveFluidHandler(targetTile, dest.face.getOpposite());
            if (targetHandler == null || targetHandler == sourceHandler) continue;

            HybridFiberConfig.DomainConfig inCfg = dest.cable.config.domain(dest.face, true);
            if (!inCfg.inputEnabled) continue;
            if (!CableFilterData.matchesFluid(inCfg.filterSlot(), simDrain)) continue;

            FluidStack offer = new FluidStack(simDrain, remaining);
            int accepted = targetHandler.fill(offer, false);
            if (accepted <= 0) continue;

            FluidStack drained = sourceHandler.drain(new FluidStack(simDrain, accepted), true);
            if (drained == null || drained.amount <= 0) continue;

            int filled = targetHandler.fill(drained, true);
            if (filled > 0) {
                movedAny = true;
                remaining -= filled;
                if (outCfg.distributionMode == HybridFiberConfig.DIST_ROUND_ROBIN) {
                    outCfg.roundRobinIndex = (outCfg.roundRobinIndex + 1) % Math.max(1, ordered.size());
                }
            }
        }
        if (movedAny) sourceCable.markDirty();
        return movedAny;
    }

    private static List<InputEndpoint> orderByPriorityTier(List<InputEndpoint> sorted, int distMode,
            int rrIndex, Random rng) {
        if (sorted.size() <= 1 || distMode == HybridFiberConfig.DIST_NORMAL) {
            return sorted;
        }
        List<InputEndpoint> result = new ArrayList<>(sorted.size());
        int i = 0;
        while (i < sorted.size()) {
            int p = sorted.get(i).priority;
            int j = i + 1;
            while (j < sorted.size() && sorted.get(j).priority == p) j++;
            int tierSize = j - i;
            if (tierSize == 1) {
                result.add(sorted.get(i));
            } else if (distMode == HybridFiberConfig.DIST_ROUND_ROBIN) {
                int start = Math.floorMod(rrIndex, tierSize);
                for (int k = 0; k < tierSize; k++) {
                    result.add(sorted.get(i + ((start + k) % tierSize)));
                }
            } else {
                List<InputEndpoint> tier = new ArrayList<>(sorted.subList(i, j));
                Collections.shuffle(tier, rng);
                result.addAll(tier);
            }
            i = j;
        }
        return result;
    }

    private static int countMatching(IItemHandler handler, ItemStack sample, ItemStack filterStack) {
        int total = 0;
        for (int s = 0; s < handler.getSlots(); s++) {
            ItemStack in = handler.getStackInSlot(s);
            if (!in.isEmpty() && ItemHandlerHelper.canItemStacksStack(in, sample)
                    && CableFilterData.matchesItem(filterStack, in)) {
                total += in.getCount();
            }
        }
        return total;
    }

    private static boolean sameVanillaChest(World world, @Nullable TileEntity source, @Nullable TileEntity target) {
        if (!(source instanceof TileEntityChest) || !(target instanceof TileEntityChest)
                || source.getPos().getY() != target.getPos().getY()
                || source.getPos().distanceSq(target.getPos()) != 1) return false;
        return world.getBlockState(source.getPos()).getBlock() == world.getBlockState(target.getPos()).getBlock();
    }

    private static boolean isLoaded(World world, BlockPos pos) {
        return pos.getY() >= 0 && pos.getY() < world.getHeight() && world.isBlockLoaded(pos, false);
    }
}
