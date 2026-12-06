package br.cropmanager;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Geometry, casing binding and port rules for the 3-wide, 5-deep, 3-high Biogas Generator.
 */
final class BiogasGeneratorStructure {
    static final int WIDTH = 3;
    static final int HEIGHT = 3;
    static final int DEPTH = 5;

    private BiogasGeneratorStructure() { }

    static BlockPos cell(BlockPos controller, EnumFacing front, int widthOffset, int heightOffset, int depthOffset) {
        return controller.offset(front.rotateYCCW(), widthOffset)
                .offset(front.getOpposite(), depthOffset)
                .up(heightOffset);
    }

    static BlockPos center(BlockPos controller, EnumFacing front) {
        return cell(controller, front, 0, 0, 2);
    }

    static StorageMultiblockSupport.Validation validate(World world, BlockPos controller, @Nullable EnumFacing front) {
        if (world == null || controller == null || front == null) return StorageMultiblockSupport.Validation.INVALID;
        if (controller.getY() < 0 || controller.getY() + HEIGHT > world.getHeight()) {
            return StorageMultiblockSupport.Validation.INVALID;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy < HEIGHT; dy++) {
                for (int dz = 0; dz < DEPTH; dz++) {
                    BlockPos p = cell(controller, front, dx, dy, dz);
                    if (!world.isBlockLoaded(p, false)) return StorageMultiblockSupport.Validation.DEFER;
                    IBlockState state = world.getBlockState(p);
                    if (dx == 0 && dy == 0 && dz == 0) {
                        if (state.getBlock() != CropManager.BIOGAS_GENERATOR
                                || state.getValue(AgriculturalMachineBlock.FACING) != front) {
                            return StorageMultiblockSupport.Validation.INVALID;
                        }
                    } else if (state.getBlock() != CropManager.BIOGAS_GENERATOR_CASING) {
                        return StorageMultiblockSupport.Validation.INVALID;
                    }
                }
            }
        }
        return StorageMultiblockSupport.Validation.VALID;
    }

    static List<BlockPos> casingPositions(BlockPos controller, EnumFacing front) {
        List<BlockPos> positions = new ArrayList<>(WIDTH * HEIGHT * DEPTH - 1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy < HEIGHT; dy++) {
                for (int dz = 0; dz < DEPTH; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    positions.add(cell(controller, front, dx, dy, dz));
                }
            }
        }
        return positions;
    }

    static void linkCasings(World world, BlockPos controller, @Nullable EnumFacing front, @Nullable BlockPos masterPos) {
        if (world == null || controller == null || front == null) return;
        for (BlockPos p : casingPositions(controller, front)) {
            if (!world.isBlockLoaded(p, false)) continue;
            if (world.getBlockState(p).getBlock() != CropManager.BIOGAS_GENERATOR_CASING) continue;
            TileEntity tile = world.getTileEntity(p);
            if (tile instanceof StorageCasingTile) {
                ((StorageCasingTile) tile).setController(masterPos);
            }
        }
    }

    static void updateComparators(World world, BlockPos controller, @Nullable EnumFacing front) {
        if (world == null || controller == null || front == null) return;
        for (BlockPos p : casingPositions(controller, front)) {
            if (world.isBlockLoaded(p, false)) {
                world.updateComparatorOutputLevel(p, CropManager.BIOGAS_GENERATOR_CASING);
            }
        }
    }

    static boolean containsCasing(@Nullable BlockPos controller, @Nullable EnumFacing front, @Nullable BlockPos candidate) {
        if (controller == null || front == null || candidate == null || candidate.equals(controller)) return false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy < HEIGHT; dy++) {
                for (int dz = 0; dz < DEPTH; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (cell(controller, front, dx, dy, dz).equals(candidate)) return true;
                }
            }
        }
        return false;
    }

    static boolean isExterior(@Nullable BlockPos controller, @Nullable EnumFacing front,
            BlockPos at, @Nullable EnumFacing side) {
        if (side == null) return true;
        if (controller == null || front == null) return false;
        BlockPos neighbor = at.offset(side);
        return !neighbor.equals(controller) && !containsCasing(controller, front, neighbor);
    }

    static boolean isGasPort(BlockPos controller, EnumFacing front, BlockPos at, @Nullable EnumFacing side) {
        EnumFacing right = front.rotateYCCW();
        return portMatches(controller, front, at, side, 1, 2, right)
                || portMatches(controller, front, at, side, -1, 2, right.getOpposite())
                || portMatches(controller, front, at, side, 0, DEPTH - 1, front.getOpposite());
    }

    private static boolean portMatches(BlockPos controller, EnumFacing front, BlockPos at,
            @Nullable EnumFacing side, int width, int depth, EnumFacing outward) {
        return (side == null || side == outward) && cell(controller, front, width, 1, depth).equals(at);
    }

    static boolean canUseFromShell(BiogasGeneratorTile controller, EntityPlayer player,
            BlockPos controllerPos, @Nullable EnumFacing front) {
        World world = controller.getWorld();
        if (!controller.isFormed() || controller.isInvalid() || world == null || front == null
                || player.world != world || !world.isBlockLoaded(controllerPos, false)
                || world.getTileEntity(controllerPos) != controller) {
            return false;
        }
        for (BlockPos shell : casingPositions(controllerPos, front)) {
            if (world.isBlockLoaded(shell, false)
                    && world.getBlockState(shell).getBlock() == CropManager.BIOGAS_GENERATOR_CASING
                    && player.getDistanceSq(shell.getX() + 0.5, shell.getY() + 0.5, shell.getZ() + 0.5) <= 64.0) {
                return true;
            }
        }
        return false;
    }

    static Block expectedBlockAt(int dx, int dy, int dz) {
        return dx == 0 && dy == 0 && dz == 0 ? CropManager.BIOGAS_GENERATOR : CropManager.BIOGAS_GENERATOR_CASING;
    }
}
