package br.cropmanager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Pure server/common catalog of all supported multiblock blueprints, cell geometry,
 * block matching, and inventory counting for the Multiblock Projector.
 */
public final class MultiblockBlueprintStructure {

    public enum Blueprint {
        AGRICULTURAL_RESERVOIR("agricultural_reservoir", 3, 5, 3),
        FLUID_TANK("fluid_tank", 3, 5, 3),
        FUEL_TANK("fuel_tank", 3, 3, 5),
        AGRICULTURAL_SILO("agricultural_silo", 3, 7, 3),
        BIOGAS_GENERATOR("biogas_generator", BiogasGeneratorStructure.WIDTH, BiogasGeneratorStructure.HEIGHT, BiogasGeneratorStructure.DEPTH),
        WEED_EX_FABRICATOR("industrial_mixer", 2, 3, 3);

        public final String id;
        public final int width;
        public final int height;
        public final int depth;

        Blueprint(String id, int width, int height, int depth) {
            this.id = id;
            this.width = width;
            this.height = height;
            this.depth = depth;
        }

        public String translationKey() {
            return "tile.cropmanager." + id + ".name";
        }

        public String dimensionLabel() {
            return width + "x" + height + "x" + depth;
        }

        public Block controllerBlock() {
            switch (this) {
                case AGRICULTURAL_RESERVOIR:
                    return CropManager.AGRICULTURAL_RESERVOIR;
                case FLUID_TANK:
                    return CropManager.FLUID_TANK;
                case FUEL_TANK:
                    return CropManager.FUEL_TANK;
                case AGRICULTURAL_SILO:
                    return CropManager.AGRICULTURAL_SILO;
                case BIOGAS_GENERATOR:
                    return CropManager.BIOGAS_GENERATOR;
                case WEED_EX_FABRICATOR:
                    return CropManager.WEED_EX_FABRICATOR;
                default:
                    return CropManager.AGRICULTURAL_RESERVOIR;
            }
        }

        public Block casingBlock() {
            switch (this) {
                case AGRICULTURAL_RESERVOIR:
                    return CropManager.RESERVOIR_CASING;
                case FLUID_TANK:
                    return CropManager.FLUID_TANK_CASING;
                case FUEL_TANK:
                    return CropManager.FUEL_TANK_CASING;
                case AGRICULTURAL_SILO:
                    return CropManager.SILO_CASING;
                case BIOGAS_GENERATOR:
                    return CropManager.BIOGAS_GENERATOR_CASING;
                case WEED_EX_FABRICATOR:
                    return CropManager.INDUSTRIAL_MIXER_CASING;
                default:
                    return CropManager.RESERVOIR_CASING;
            }
        }

        public static Blueprint byId(@Nullable String id) {
            if (id != null) {
                String norm = id.trim().toLowerCase(Locale.ROOT);
                if ("weed_ex_fabricator".equals(norm)) return WEED_EX_FABRICATOR;
                for (Blueprint bp : values()) {
                    if (bp.id.equals(norm)) return bp;
                }
            }
            return AGRICULTURAL_RESERVOIR;
        }

        public static Blueprint byOrdinal(int index) {
            Blueprint[] all = values();
            if (index < 0 || index >= all.length) return AGRICULTURAL_RESERVOIR;
            return all[index];
        }

        public Blueprint next() {
            Blueprint[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    public enum CellStatus {
        MATCHED,
        MISSING,
        CONFLICT
    }

    public static final class Cell {
        public final BlockPos pos;
        public final IBlockState expected;
        public final boolean isController;
        public final boolean isInteriorAir;
        public final int layer;

        Cell(BlockPos pos, IBlockState expected, boolean isController, boolean isInteriorAir, int layer) {
            this.pos = pos;
            this.expected = expected;
            this.isController = isController;
            this.isInteriorAir = isInteriorAir;
            this.layer = layer;
        }
    }

    private MultiblockBlueprintStructure() {}

    public static EnumFacing sanitizeFacing(@Nullable EnumFacing facing) {
        return facing != null && facing.getAxis().isHorizontal() ? facing : EnumFacing.NORTH;
    }

    public static BlockPos controllerPosition(Blueprint bp, BlockPos anchorPos, EnumFacing facing) {
        EnumFacing front = sanitizeFacing(facing);
        if (bp == Blueprint.BIOGAS_GENERATOR) return anchorPos.offset(front, BiogasGeneratorStructure.DEPTH / 2);
        if (bp == Blueprint.FUEL_TANK) {
            return anchorPos.offset(front, FuelTankTile.HALF_LENGTH).up(1);
        }
        if (bp == Blueprint.WEED_EX_FABRICATOR) {
            return anchorPos.offset(front);
        }
        return anchorPos.offset(front).up(1);
    }

    public static List<Cell> cells(Blueprint bp, BlockPos anchorPos, EnumFacing facing) {
        if (bp == null || anchorPos == null) return Collections.emptyList();
        EnumFacing front = sanitizeFacing(facing);
        List<Cell> list = new ArrayList<>();
        switch (bp) {
            case AGRICULTURAL_RESERVOIR:
                buildHollow3xHx3(list, anchorPos, front, AgriculturalReservoirTile.FIXED_HEIGHT,
                        CropManager.AGRICULTURAL_RESERVOIR.getDefaultState().withProperty(AgriculturalReservoirBlock.FACING, front),
                        CropManager.RESERVOIR_CASING.getDefaultState());
                break;
            case FLUID_TANK:
                buildHollow3xHx3(list, anchorPos, front, IndustrialTankTile.FIXED_HEIGHT,
                        CropManager.FLUID_TANK.getDefaultState().withProperty(IndustrialTankBlock.FACING, front),
                        CropManager.FLUID_TANK_CASING.getDefaultState());
                break;
            case AGRICULTURAL_SILO:
                buildHollow3xHx3(list, anchorPos, front, AgriculturalSiloTile.FIXED_HEIGHT,
                        CropManager.AGRICULTURAL_SILO.getDefaultState().withProperty(AgriculturalSiloBlock.FACING, front),
                        CropManager.SILO_CASING.getDefaultState());
                break;
            case BIOGAS_GENERATOR:
                BlockPos controller = controllerPosition(bp, anchorPos, front);
                list.add(new Cell(controller, bp.controllerBlock().getDefaultState()
                        .withProperty(AgriculturalMachineBlock.FACING, front), true, false, 0));
                for (BlockPos casing : BiogasGeneratorStructure.casingPositions(controller, front)) {
                    list.add(new Cell(casing, bp.casingBlock().getDefaultState(), false, false,
                            casing.getY() - controller.getY()));
                }
                break;
            case FUEL_TANK:
                buildFuelTank(list, anchorPos, front);
                break;
            case WEED_EX_FABRICATOR:
                buildIndustrialMixer(list, anchorPos, front);
                break;
            default:
                break;
        }
        return list;
    }

    private static void buildHollow3xHx3(List<Cell> out, BlockPos centerBase, EnumFacing front, int height,
            IBlockState controllerState, IBlockState casingState) {
        BlockPos controllerPos = centerBase.offset(front).up(1);
        for (int dy = 0; dy < height; dy++) {
            boolean horizontalCap = dy == 0 || dy == height - 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = centerBase.add(dx, dy, dz);
                    boolean interior = dx == 0 && dz == 0;
                    if (interior && !horizontalCap) {
                        out.add(new Cell(p, Blocks.AIR.getDefaultState(), false, true, dy));
                    } else if (p.equals(controllerPos)) {
                        out.add(new Cell(p, controllerState, true, false, dy));
                    } else {
                        out.add(new Cell(p, casingState, false, false, dy));
                    }
                }
            }
        }
    }

    private static void buildFuelTank(List<Cell> out, BlockPos centerBase, EnumFacing front) {
        EnumFacing right = front.rotateY();
        BlockPos controllerPos = centerBase.offset(front, FuelTankTile.HALF_LENGTH).up(1);
        IBlockState controllerState = CropManager.FUEL_TANK.getDefaultState().withProperty(FuelTankBlock.FACING, front);
        IBlockState casingState = CropManager.FUEL_TANK_CASING.getDefaultState();
        for (int dy = 0; dy < FuelTankTile.HEIGHT; dy++) {
            boolean cap = dy == 0 || dy == FuelTankTile.HEIGHT - 1;
            for (int dl = -FuelTankTile.HALF_LENGTH; dl <= FuelTankTile.HALF_LENGTH; dl++) {
                for (int dw = -FuelTankTile.HALF_WIDTH; dw <= FuelTankTile.HALF_WIDTH; dw++) {
                    int wx = centerBase.getX() + front.getXOffset() * dl + right.getXOffset() * dw;
                    int wy = centerBase.getY() + dy;
                    int wz = centerBase.getZ() + front.getZOffset() * dl + right.getZOffset() * dw;
                    BlockPos p = new BlockPos(wx, wy, wz);
                    boolean interior = !cap && dw == 0 && Math.abs(dl) < FuelTankTile.HALF_LENGTH;
                    if (interior) {
                        out.add(new Cell(p, Blocks.AIR.getDefaultState(), false, true, dy));
                    } else if (p.equals(controllerPos)) {
                        out.add(new Cell(p, controllerState, true, false, dy));
                    } else {
                        out.add(new Cell(p, casingState, false, false, dy));
                    }
                }
            }
        }
    }

    private static void buildIndustrialMixer(List<Cell> out, BlockPos anchorPos, EnumFacing front) {
        BlockPos controllerPos = anchorPos.offset(front);
        IBlockState controllerState = CropManager.WEED_EX_FABRICATOR.getDefaultState().withProperty(ManagerBlock.FACING, front);
        IBlockState casingState = CropManager.INDUSTRIAL_MIXER_CASING.getDefaultState();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 3; z++) {
                    BlockPos p = IndustrialMixerStructure.cell(controllerPos, front, x, z, y);
                    boolean isCtrl = x == 0 && z == 0 && y == 0;
                    IBlockState expected = y > 0 ? Blocks.AIR.getDefaultState() : (isCtrl ? controllerState : casingState);
                    out.add(new Cell(p, expected, isCtrl, y > 0, y));
                }
            }
        }
    }

    @Nullable
    public static EnumFacing facingOf(IBlockState state) {
        if (state == null) return null;
        Block block = state.getBlock();
        if (block == CropManager.AGRICULTURAL_RESERVOIR) return state.getValue(AgriculturalReservoirBlock.FACING);
        if (block == CropManager.FLUID_TANK) return state.getValue(IndustrialTankBlock.FACING);
        if (block == CropManager.FUEL_TANK) return state.getValue(FuelTankBlock.FACING);
        if (block == CropManager.AGRICULTURAL_SILO) return state.getValue(AgriculturalSiloBlock.FACING);
        if (block == CropManager.BIOGAS_GENERATOR) return state.getValue(AgriculturalMachineBlock.FACING);
        if (block == CropManager.WEED_EX_FABRICATOR) return state.getValue(ManagerBlock.FACING);
        return null;
    }

    public static boolean isReplaceableFoliage(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.AIR) return true;
        return block.isReplaceable(world, pos) && !state.getMaterial().isLiquid() && !block.hasTileEntity(state);
    }

    public static boolean isReplaceableForPlacement(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.AIR) return true;
        return block.isReplaceable(world, pos) && !state.getMaterial().isLiquid() && !block.hasTileEntity(state);
    }

    public static CellStatus evaluateCell(@Nullable World world, Cell cell, EnumFacing front) {
        if (world == null || cell == null || cell.pos.getY() < 0 || cell.pos.getY() >= world.getHeight()
                || !world.isBlockLoaded(cell.pos, false)) {
            return CellStatus.CONFLICT;
        }
        IBlockState actual = world.getBlockState(cell.pos);
        if (cell.isInteriorAir) {
            if (actual.getBlock() == Blocks.AIR) return CellStatus.MATCHED;
            return isReplaceableFoliage(world, cell.pos, actual) ? CellStatus.MISSING : CellStatus.CONFLICT;
        }
        if (actual.getBlock() == cell.expected.getBlock()) {
            if (!cell.isController) return CellStatus.MATCHED;
            EnumFacing actualFacing = facingOf(actual);
            return actualFacing == sanitizeFacing(front) ? CellStatus.MATCHED : CellStatus.CONFLICT;
        }
        return isReplaceableForPlacement(world, cell.pos, actual) ? CellStatus.MISSING : CellStatus.CONFLICT;
    }

    public static Map<Block, Integer> totalRequiredBlocks(Blueprint bp) {
        Map<Block, Integer> counts = new LinkedHashMap<>();
        counts.put(bp.controllerBlock(), 1);
        int casings = 0;
        for (Cell c : cells(bp, BlockPos.ORIGIN, EnumFacing.NORTH)) {
            if (!c.isInteriorAir && !c.isController) {
                casings++;
            }
        }
        if (casings > 0) {
            counts.put(bp.casingBlock(), casings);
        }
        return counts;
    }

    public static Map<Block, Integer> missingBlocksAt(@Nullable World world, Blueprint bp, BlockPos anchorPos, EnumFacing front) {
        Map<Block, Integer> missing = new LinkedHashMap<>();
        if (world == null || anchorPos == null) return totalRequiredBlocks(bp);
        int missingCtrl = 0;
        int missingCasing = 0;
        for (Cell c : cells(bp, anchorPos, front)) {
            if (c.isInteriorAir) continue;
            if (evaluateCell(world, c, front) == CellStatus.MISSING) {
                if (c.isController) missingCtrl++;
                else missingCasing++;
            }
        }
        if (missingCtrl > 0) missing.put(bp.controllerBlock(), missingCtrl);
        if (missingCasing > 0) missing.put(bp.casingBlock(), missingCasing);
        return missing;
    }

    public static boolean matchesBlockItem(ItemStack stack, Block block) {
        if (stack == null || stack.isEmpty() || block == null) return false;
        Item target = Item.getItemFromBlock(block);
        return target != net.minecraft.init.Items.AIR && stack.getItem() == target && stack.getMetadata() == 0;
    }

    public static int countAvailableInInventory(@Nullable EntityPlayer player, Block block) {
        if (player == null || player.inventory == null || block == null) return 0;
        int total = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (matchesBlockItem(stack, block)) {
                total += stack.getCount();
            }
        }
        for (ItemStack stack : player.inventory.offHandInventory) {
            if (matchesBlockItem(stack, block)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
