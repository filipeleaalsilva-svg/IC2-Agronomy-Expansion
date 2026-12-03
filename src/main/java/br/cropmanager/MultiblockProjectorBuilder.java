package br.cropmanager;

import br.cropmanager.MultiblockBlueprintStructure.Blueprint;
import br.cropmanager.MultiblockBlueprintStructure.Cell;
import br.cropmanager.MultiblockBlueprintStructure.CellStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumHand;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Server-side instant builder for the Multiblock Projector.
 */
public final class MultiblockProjectorBuilder {

    public enum Status {
        BUILT,
        ALREADY_COMPLETE,
        DISABLED,
        NO_PERMISSION,
        OUT_OF_BOUNDS,
        UNLOADED,
        OBSTRUCTED,
        ENTITY_BLOCKING,
        MISSING_ITEMS,
        CLIENT_SIDE
    }

    public static final class BuildResult {
        public final Status status;
        public final int conflictCount;
        public final Map<Block, Integer> missingItems;

        private BuildResult(Status status, int conflictCount, Map<Block, Integer> missingItems) {
            this.status = status;
            this.conflictCount = conflictCount;
            this.missingItems = Collections.unmodifiableMap(new LinkedHashMap<>(missingItems));
        }

        static BuildResult of(Status status) {
            return new BuildResult(status, 0, Collections.emptyMap());
        }

        static BuildResult obstructed(int conflicts) {
            return new BuildResult(Status.OBSTRUCTED, conflicts, Collections.emptyMap());
        }

        static BuildResult missing(Map<Block, Integer> missing) {
            return new BuildResult(Status.MISSING_ITEMS, 0, missing);
        }
    }

    private MultiblockProjectorBuilder() {}

    public static BuildResult tryInstantBuild(World world, EntityPlayer player, BlockPos anchorPos,
            EnumFacing front, Blueprint blueprint) {
        return tryInstantBuild(world, player, anchorPos, front, blueprint, EnumHand.MAIN_HAND, EnumFacing.UP);
    }

    public static BuildResult tryInstantBuild(World world, EntityPlayer player, BlockPos anchorPos,
            EnumFacing front, Blueprint blueprint, EnumHand hand, EnumFacing side) {
        if (world == null || player == null || anchorPos == null || blueprint == null) {
            return BuildResult.of(Status.NO_PERMISSION);
        }
        if (world.isRemote) {
            return BuildResult.of(Status.CLIENT_SIDE);
        }
        if (!ManagerConfig.projectorAllowInstantBuild) {
            return BuildResult.of(Status.DISABLED);
        }
        if (player.isSpectator()) {
            return BuildResult.of(Status.NO_PERMISSION);
        }
        double maxRange = Math.max(8, ManagerConfig.projectorMaxRange);
        if (player.getDistanceSqToCenter(anchorPos) > maxRange * maxRange) {
            return BuildResult.of(Status.NO_PERMISSION);
        }

        EnumFacing safeFront = MultiblockBlueprintStructure.sanitizeFacing(front);
        List<Cell> cells = MultiblockBlueprintStructure.cells(blueprint, anchorPos, safeFront);

        int conflicts = 0;
        List<Cell> placements = new ArrayList<>();
        Map<Block, Integer> needed = new LinkedHashMap<>();

        for (Cell cell : cells) {
            if (cell.pos.getY() < 0 || cell.pos.getY() >= world.getHeight()
                    || !world.getWorldBorder().contains(cell.pos)) {
                return BuildResult.of(Status.OUT_OF_BOUNDS);
            }
            if (!world.isBlockLoaded(cell.pos, false)) {
                return BuildResult.of(Status.UNLOADED);
            }
            if (!world.isBlockModifiable(player, cell.pos)
                    || !player.canPlayerEdit(cell.pos, EnumFacing.UP, ItemStack.EMPTY)) {
                return BuildResult.of(Status.NO_PERMISSION);
            }

            CellStatus status = MultiblockBlueprintStructure.evaluateCell(world, cell, safeFront);
            if (status == CellStatus.CONFLICT) {
                conflicts++;
            } else if (status == CellStatus.MISSING) {
                placements.add(cell);
                if (!cell.isInteriorAir) {
                    if (!world.checkNoEntityCollision(new AxisAlignedBB(cell.pos))) {
                        return BuildResult.of(Status.ENTITY_BLOCKING);
                    }
                    Block b = cell.expected.getBlock();
                    needed.put(b, needed.getOrDefault(b, 0) + 1);
                }
            }
        }

        if (conflicts > 0) {
            return BuildResult.obstructed(conflicts);
        }

        BlockPos controllerPos = MultiblockBlueprintStructure.controllerPosition(blueprint, anchorPos, safeFront);
        if (placements.isEmpty()) {
            formController(world, controllerPos, blueprint);
            return BuildResult.of(Status.ALREADY_COMPLETE);
        }

        boolean creative = player.capabilities != null && player.capabilities.isCreativeMode;
        Map<Block, Integer> missing = missingMaterials(player, needed, creative);
        if (!missing.isEmpty()) return BuildResult.missing(missing);

        // Item use can already be capturing snapshots. Own only this build's writes.
        boolean outerCapture = world.captureBlockSnapshots;
        int firstSnapshot = world.capturedBlockSnapshots.size();
        List<BlockSnapshot> snapshots = new ArrayList<>();
        boolean committed = false;
        try {
            boolean placed = true;
            world.captureBlockSnapshots = true;
            try {
                placements.sort((a, b) -> Boolean.compare(a.isController, b.isController));
                for (Cell cell : placements) {
                    if (!world.setBlockState(cell.pos, cell.expected, 3)) {
                        placed = false;
                        break;
                    }
                }
            } finally {
                List<BlockSnapshot> captured = world.capturedBlockSnapshots.subList(
                        firstSnapshot, world.capturedBlockSnapshots.size());
                snapshots.addAll(captured);
                captured.clear();
                world.captureBlockSnapshots = false;
            }
            if (!placed || snapshots.isEmpty()) return BuildResult.obstructed(1);
            boolean canceled = snapshots.size() == 1
                    ? ForgeEventFactory.onPlayerBlockPlace(player, snapshots.get(0), side, hand).isCanceled()
                    : ForgeEventFactory.onPlayerMultiBlockPlace(player, snapshots, side, hand).isCanceled();
            if (canceled) return BuildResult.of(Status.NO_PERMISSION);

            // Event listeners can change the inventory before allowing placement.
            missing = missingMaterials(player, needed, creative);
            if (!missing.isEmpty()) return BuildResult.missing(missing);
            if (!creative) {
                for (Map.Entry<Block, Integer> entry : needed.entrySet()) {
                    ItemStack used = consumeFromInventory(player, entry.getKey(), entry.getValue());
                    if (entry.getKey() == blueprint.controllerBlock() && used.hasTagCompound()) {
                        ItemBlock.setTileEntityNBT(world, player, controllerPos, used);
                    }
                }
                player.inventory.markDirty();
                if (player.inventoryContainer != null) player.inventoryContainer.detectAndSendChanges();
            }
            committed = true;
            for (BlockSnapshot snapshot : snapshots) {
                BlockPos pos = snapshot.getPos();
                IBlockState state = world.getBlockState(pos);
                if (!state.getBlock().hasTileEntity(state)) state.getBlock().onBlockAdded(world, pos, state);
                world.markAndNotifyBlock(pos, null, snapshot.getReplacedBlock(), state, snapshot.getFlag());
            }
            formController(world, controllerPos, blueprint);
            world.playSound(null, controllerPos, SoundType.METAL.getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.9F);
            return BuildResult.of(Status.BUILT);
        } finally {
            boolean restoring = world.restoringBlockSnapshots;
            try {
                if (!committed) {
                    world.restoringBlockSnapshots = true;
                    for (int i = snapshots.size() - 1; i >= 0; i--) snapshots.get(i).restore(true, false);
                }
            } finally {
                world.restoringBlockSnapshots = restoring;
                world.captureBlockSnapshots = outerCapture;
            }
        }
    }

    private static Map<Block, Integer> missingMaterials(EntityPlayer player, Map<Block, Integer> needed, boolean creative) {
        if (creative) return Collections.emptyMap();
        Map<Block, Integer> missing = new LinkedHashMap<>();
        for (Map.Entry<Block, Integer> entry : needed.entrySet()) {
            int available = MultiblockBlueprintStructure.countAvailableInInventory(player, entry.getKey());
            if (available < entry.getValue()) missing.put(entry.getKey(), entry.getValue() - available);
        }
        return missing;
    }

    private static ItemStack consumeFromInventory(EntityPlayer player, Block block, int amount) {
        int remaining = amount;
        ItemStack[] outSample = new ItemStack[] { ItemStack.EMPTY };
        remaining = drainList(player.inventory.mainInventory, block, remaining, outSample);
        if (remaining > 0) {
            drainList(player.inventory.offHandInventory, block, remaining, outSample);
        }
        return outSample[0];
    }

    private static int drainList(NonNullList<ItemStack> list, Block block, int remaining, ItemStack[] outSample) {
        for (int i = 0; i < list.size() && remaining > 0; i++) {
            ItemStack stack = list.get(i);
            if (!MultiblockBlueprintStructure.matchesBlockItem(stack, block)) continue;
            if (outSample[0].isEmpty()) {
                outSample[0] = stack.copy();
                outSample[0].setCount(1);
            }
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            if (stack.isEmpty()) {
                list.set(i, ItemStack.EMPTY);
            }
            remaining -= take;
        }
        return remaining;
    }

    static void formController(World world, BlockPos controllerPos, Blueprint blueprint) {
        if (world == null || controllerPos == null || !world.isBlockLoaded(controllerPos, false)) return;
        TileEntity te = world.getTileEntity(controllerPos);
        if (te instanceof AgriculturalReservoirTile && blueprint == Blueprint.AGRICULTURAL_RESERVOIR) {
            ((AgriculturalReservoirTile) te).tryForm();
        } else if (te instanceof IndustrialTankTile && blueprint == Blueprint.FLUID_TANK) {
            ((IndustrialTankTile) te).tryForm();
        } else if (te instanceof FuelTankTile && blueprint == Blueprint.FUEL_TANK) {
            ((FuelTankTile) te).tryForm();
        } else if (te instanceof AgriculturalSiloTile && blueprint == Blueprint.AGRICULTURAL_SILO) {
            ((AgriculturalSiloTile) te).tryForm();
        } else if (te instanceof BiogasGeneratorTile && blueprint == Blueprint.BIOGAS_GENERATOR) {
            ((BiogasGeneratorTile) te).validateShell();
        } else if (te instanceof WeedExFabricatorTile && blueprint == Blueprint.WEED_EX_FABRICATOR) {
            ((WeedExFabricatorTile) te).validateStructureNow();
        }
    }
}
