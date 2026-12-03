package br.cropmanager;

import br.cropmanager.decoration.GreenhouseGlassBlock;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A naturally built rectangular greenhouse, including its floor, walls and roof. */
final class GreenhouseRoom {
    static final int MIN_WIDTH = 5;
    static final int MAX_WIDTH = 9;
    static final int MIN_HEIGHT = 4;
    static final int MAX_HEIGHT = 5;

    enum Validation { SEALED, BROKEN, UNLOADED }

    final BlockPos min;
    final BlockPos max;

    private GreenhouseRoom(BlockPos first, BlockPos second) {
        min = new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()),
                Math.min(first.getZ(), second.getZ()));
        max = new BlockPos(Math.max(first.getX(), second.getX()), Math.max(first.getY(), second.getY()),
                Math.max(first.getZ(), second.getZ()));
    }

    int volume() {
        return (max.getX() - min.getX() - 1) * (max.getY() - min.getY() - 1) * (max.getZ() - min.getZ() - 1);
    }

    boolean contains(BlockPos pos) {
        return pos.getX() > min.getX() && pos.getX() < max.getX()
                && pos.getY() > min.getY() && pos.getY() < max.getY()
                && pos.getZ() > min.getZ() && pos.getZ() < max.getZ();
    }

    boolean acceptsHeater(BlockPos heater, EnumFacing inward) {
        return inward.getAxis().isHorizontal() && !contains(heater) && contains(heater.offset(inward));
    }

    @Nullable
    static GreenhouseRoom find(World world, BlockPos heater, EnumFacing inward) {
        if (!inward.getAxis().isHorizontal()) return null;
        EnumFacing right = inward.rotateY();
        for (int height = MIN_HEIGHT; height <= MAX_HEIGHT; height++) {
            for (int down = 1; down < height - 1; down++) {
                int roofY = heater.getY() - down + height - 1;
                if (roofY >= world.getHeight() || heater.getY() - down < 0) continue;
                if (!roofAt(world, new BlockPos(heater.getX(), roofY, heater.getZ()))) continue;
                for (int left = 1; left <= MAX_WIDTH - 2; left++) {
                    BlockPos near = heater.offset(right.getOpposite(), left).down(down);
                    for (int width = Math.max(MIN_WIDTH, left + 2); width <= MAX_WIDTH; width++) {
                        for (int depth = MIN_WIDTH; depth <= MAX_WIDTH; depth++) {
                            BlockPos far = near.offset(right, width - 1).offset(inward, depth - 1).up(height - 1);
                            GreenhouseRoom candidate = new GreenhouseRoom(near, far);
                            if (candidate.hasRoofCorners(world) && candidate.validate(world, heater) == Validation.SEALED) {
                                return candidate;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private boolean hasRoofCorners(World world) {
        int y = max.getY();
        return roofAt(world, new BlockPos(min.getX(), y, min.getZ()))
                && roofAt(world, new BlockPos(min.getX(), y, max.getZ()))
                && roofAt(world, new BlockPos(max.getX(), y, min.getZ()))
                && roofAt(world, new BlockPos(max.getX(), y, max.getZ()));
    }

    private static boolean roofAt(World world, BlockPos pos) {
        return world.isBlockLoaded(pos, false) && world.getBlockState(pos).getBlock() instanceof GreenhouseGlassBlock;
    }

    Validation validate(World world, BlockPos heater) {
        if (min.getY() < 0 || max.getY() >= world.getHeight()) return Validation.BROKEN;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = max.getY(); y >= min.getY(); y--) {
            boolean roof = y == max.getY();
            boolean floor = y == min.getY();
            for (int x = min.getX(); x <= max.getX(); x++) {
                boolean wallX = x == min.getX() || x == max.getX();
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    if (!roof && !floor && !wallX && z != min.getZ() && z != max.getZ()) continue;
                    at.setPos(x, y, z);
                    if (!world.isBlockLoaded(at, false)) return Validation.UNLOADED;
                    IBlockState state = world.getBlockState(at);
                    Block block = state.getBlock();
                    if (roof) {
                        if (!(block instanceof GreenhouseGlassBlock)) return Validation.BROKEN;
                    } else if (block == CropManager.GREENHOUSE_HEATER) {
                        if (!at.equals(heater)) return Validation.BROKEN;
                    } else if (block instanceof BlockDoor && !floor) {
                        if (!closedDoor(world, at, state)) return Validation.BROKEN;
                    } else if (!(block instanceof GreenhouseGlassBlock) && !state.isFullCube()
                            && !(floor && block == Blocks.FARMLAND)) {
                        return Validation.BROKEN;
                    }
                }
            }
        }
        return Validation.SEALED;
    }

    private boolean closedDoor(World world, BlockPos pos, IBlockState state) {
        boolean upper = state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.UPPER;
        BlockPos otherPos = upper ? pos.down() : pos.up();
        if (otherPos.getY() <= min.getY() || otherPos.getY() >= max.getY()
                || !world.isBlockLoaded(otherPos, false)) return false;
        IBlockState other = world.getBlockState(otherPos);
        if (other.getBlock() != state.getBlock() || other.getValue(BlockDoor.HALF) == state.getValue(BlockDoor.HALF)) {
            return false;
        }
        return !(upper ? other : state).getValue(BlockDoor.OPEN);
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Min", min.toLong());
        tag.setLong("Max", max.toLong());
        return tag;
    }

    @Nullable
    static GreenhouseRoom read(NBTTagCompound tag) {
        if (!tag.hasKey("Min", 4) || !tag.hasKey("Max", 4)) return null;
        GreenhouseRoom room = new GreenhouseRoom(BlockPos.fromLong(tag.getLong("Min")), BlockPos.fromLong(tag.getLong("Max")));
        int x = room.max.getX() - room.min.getX() + 1;
        int y = room.max.getY() - room.min.getY() + 1;
        int z = room.max.getZ() - room.min.getZ() + 1;
        return x >= MIN_WIDTH && x <= MAX_WIDTH && z >= MIN_WIDTH && z <= MAX_WIDTH
                && y >= MIN_HEIGHT && y <= MAX_HEIGHT ? room : null;
    }
}
