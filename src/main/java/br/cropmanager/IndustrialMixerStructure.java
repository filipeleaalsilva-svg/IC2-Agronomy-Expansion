package br.cropmanager;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class IndustrialMixerStructure {
    enum Validation {
        VALID,
        INVALID,
        DEFER
    }

    private IndustrialMixerStructure() {}

    static BlockPos cell(BlockPos controller, EnumFacing front, int width, int depth, int height) {
        return controller.offset(front.rotateYCCW(), width).offset(front.getOpposite(), depth).up(height);
    }

    static Validation validate(World world, BlockPos controller, EnumFacing front) {
        if (world == null || controller == null || front == null) return Validation.INVALID;
        if (controller.getY() < 0 || controller.getY() + 2 >= world.getHeight()) return Validation.INVALID;
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 3; z++) {
                for (int y = 0; y < 3; y++) {
                    BlockPos p = cell(controller, front, x, z, y);
                    if (!world.isBlockLoaded(p, false)) return Validation.DEFER;
                    IBlockState state = world.getBlockState(p);
                    if (y > 0) {
                        if (state.getBlock() != Blocks.AIR) return Validation.INVALID;
                    } else if (x == 0 && z == 0) {
                        if (state.getBlock() != CropManager.WEED_EX_FABRICATOR
                                || state.getValue(ManagerBlock.FACING) != front) {
                            return Validation.INVALID;
                        }
                    } else if (state.getBlock() != CropManager.INDUSTRIAL_MIXER_CASING) {
                        return Validation.INVALID;
                    }
                }
            }
        }
        return Validation.VALID;
    }

    static void linkCasings(World world, BlockPos controller, EnumFacing front, @Nullable BlockPos masterPos) {
        if (world == null || controller == null || front == null) return;
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 0 && z == 0) continue;
                BlockPos p = cell(controller, front, x, z, 0);
                if (!world.isBlockLoaded(p, false)
                        || world.getBlockState(p).getBlock() != CropManager.INDUSTRIAL_MIXER_CASING) continue;
                TileEntity tile = world.getTileEntity(p);
                if (tile instanceof StorageCasingTile) {
                    ((StorageCasingTile) tile).setController(masterPos);
                }
            }
        }
    }

    static boolean containsCasing(@Nullable BlockPos controller, @Nullable EnumFacing front, @Nullable BlockPos candidate) {
        if (controller == null || front == null || candidate == null || candidate.equals(controller)) return false;
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 3; z++) {
                if (cell(controller, front, x, z, 0).equals(candidate)) return true;
            }
        }
        return false;
    }
}
