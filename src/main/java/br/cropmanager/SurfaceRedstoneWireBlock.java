package br.cropmanager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Surface-mounted, single-channel redstone wire. */
public final class SurfaceRedstoneWireBlock extends Block {
    public static final PropertyDirection SUPPORT = PropertyDirection.create("support");
    private static final PropertyBool[] ARMS = {
            PropertyBool.create("north"), PropertyBool.create("east"), PropertyBool.create("south"), PropertyBool.create("west")
    };
    private static final ThreadLocal<Boolean> READING_INPUT = new ThreadLocal<>();
    private static final int MAX_POWER = 15;
    private static final double THICKNESS = 2.0 / 16.0;

    SurfaceRedstoneWireBlock() {
        super(Material.CIRCUITS);
        setRegistryName(CropManager.ID, "surface_redstone_wire");
        setTranslationKey("cropmanager.surface_redstone_wire");
        setCreativeTab(CropManager.TAB);
        setHardness(0.15F);
        setSoundType(SoundType.METAL);
        IBlockState state = blockState.getBaseState().withProperty(SUPPORT, EnumFacing.DOWN);
        for (PropertyBool arm : ARMS) state = state.withProperty(arm, false);
        setDefaultState(state);
    }

    @Override protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SUPPORT, ARMS[0], ARMS[1], ARMS[2], ARMS[3]);
    }
    @Override public int getMetaFromState(IBlockState state) { return state.getValue(SUPPORT).getIndex(); }
    @Override public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(SUPPORT, meta >= 0 && meta < 6 ? EnumFacing.byIndex(meta) : EnumFacing.DOWN);
    }
    @Override public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(SUPPORT, rotation.rotate(state.getValue(SUPPORT)));
    }
    @Override public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(SUPPORT, mirror.mirror(state.getValue(SUPPORT)));
    }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }
    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing support = state.getValue(SUPPORT);
        double[] min = { 0.375, 0.375, 0.375 };
        double[] max = { 0.625, 0.625, 0.625 };
        int normal = axisIndex(support.getAxis());
        min[normal] = support.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE ? 0 : 1 - THICKNESS;
        max[normal] = min[normal] + THICKNESS;
        IBlockState actual = getActualState(state, world, pos);
        for (int arm = 0; arm < ARMS.length; arm++) {
            if (!actual.getValue(ARMS[arm])) continue;
            EnumFacing direction = armDirection(support, arm);
            int axis = axisIndex(direction.getAxis());
            if (direction.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE) min[axis] = 0;
            else max[axis] = 1;
        }
        return new AxisAlignedBB(min[0], min[1], min[2], max[0], max[1], max[2]);
    }
    private static int axisIndex(EnumFacing.Axis axis) {
        return axis == EnumFacing.Axis.X ? 0 : axis == EnumFacing.Axis.Y ? 1 : 2;
    }
    @Override public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing support = state.getValue(SUPPORT);
        for (int arm = 0; arm < ARMS.length; arm++) {
            EnumFacing direction = armDirection(support, arm);
            BlockPos neighbor = pos.offset(direction);
            boolean connects = wireConnection(world, pos, support, direction) != null;
            if (!connects && loaded(world, neighbor)) {
                IBlockState other = world.getBlockState(neighbor);
                connects = other.getBlock() != this && other.getBlock().canConnectRedstone(other, world, neighbor,
                        direction.getAxis().isHorizontal() ? direction : null);
            }
            state = state.withProperty(ARMS[arm], connects);
        }
        return state;
    }
    private static EnumFacing armDirection(EnumFacing support, int arm) {
        EnumFacing direction = EnumFacing.NORTH;
        for (int i = 0; i < arm; i++) direction = direction.rotateY();
        if (support == EnumFacing.DOWN) return direction;
        int turnsX = support == EnumFacing.UP ? 2 : support == EnumFacing.SOUTH ? 1 : 3;
        for (int i = 0; i < turnsX; i++) direction = direction.rotateAround(EnumFacing.Axis.X);
        if (direction.getAxis().isHorizontal()) {
            if (support == EnumFacing.EAST) direction = direction.rotateY();
            if (support == EnumFacing.WEST) direction = direction.rotateYCCW();
        }
        return direction;
    }
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return NULL_AABB; }
    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) { return new SurfaceRedstoneWireTile(); }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public void addInformation(net.minecraft.item.ItemStack stack, World world, List<String> tooltip,
            net.minecraft.client.util.ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.surface_redstone_wire_help"));
    }
    @Override public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockAt(world, pos) && supported(world, pos, side.getOpposite());
    }
    @Override public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float hitX, float hitY,
            float hitZ, int meta, EntityLivingBase placer) {
        return getDefaultState().withProperty(SUPPORT, side.getOpposite());
    }

    private static boolean supported(IBlockAccess world, BlockPos pos, EnumFacing support) {
        BlockPos behind = pos.offset(support);
        return loaded(world, behind) && world.isSideSolid(behind, support.getOpposite(), false);
    }

    private static boolean loaded(World world, BlockPos pos) {
        return pos.getY() >= 0 && pos.getY() < world.getHeight() && world.isBlockLoaded(pos, false);
    }
    private static boolean loaded(IBlockAccess world, BlockPos pos) {
        return world instanceof World ? loaded((World) world, pos) : pos.getY() >= 0 && pos.getY() < 256;
    }

    @Override public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        world.scheduleUpdate(pos, this, 1);
        scheduleConnections(world, pos, state.getValue(SUPPORT));
    }

    @Override public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!world.isRemote) world.scheduleUpdate(pos, this, 1);
    }

    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (world.isRemote) return;
        scheduleConnections(world, pos, state.getValue(SUPPORT));
        notifyPowerNeighbors(world, pos);
    }

    @Override public boolean canProvidePower(IBlockState state) { return true; }
    @Override public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side != null;
    }
    @Override public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (Boolean.TRUE.equals(READING_INPUT.get())) return 0;
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof SurfaceRedstoneWireTile ? ((SurfaceRedstoneWireTile) tile).level() : 0;
    }

    @Override public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote || !loaded(world, pos) || world.getBlockState(pos).getBlock() != this) return;
        EnumFacing support = state.getValue(SUPPORT);
        BlockPos supportPos = pos.offset(support);
        if (supportPos.getY() >= 0 && supportPos.getY() < world.getHeight() && !world.isBlockLoaded(supportPos, false)) {
            setLevel(world, pos, support, 0);
            return;
        }
        if (!supported(world, pos, support)) {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
            return;
        }
        setLevel(world, pos, support, resolvePower(world, pos));
    }

    private void setLevel(World world, BlockPos pos, EnumFacing support, int level) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof SurfaceRedstoneWireTile && ((SurfaceRedstoneWireTile) tile).setLevel(level)) {
            scheduleConnections(world, pos, support);
            notifyPowerNeighbors(world, pos);
        }
    }

    private void scheduleConnections(World world, BlockPos pos, EnumFacing support) {
        for (BlockPos neighbor : connections(world, pos, support)) world.scheduleUpdate(neighbor, this, 1);
    }

    private void notifyPowerNeighbors(World world, BlockPos pos) {
        for (EnumFacing direction : EnumFacing.values()) {
            BlockPos neighbor = pos.offset(direction);
            if (loaded(world, neighbor) && world.getBlockState(neighbor).getBlock() != this) {
                world.neighborChanged(neighbor, this, pos);
            }
        }
    }

    List<BlockPos> connections(World world, BlockPos pos, EnumFacing support) {
        List<BlockPos> result = new ArrayList<>(4);
        for (EnumFacing tangent : EnumFacing.values()) {
            if (tangent.getAxis() == support.getAxis()) continue;
            BlockPos next = wireConnection(world, pos, support, tangent);
            if (next != null) result.add(next);
        }
        return result;
    }

    private BlockPos wireConnection(IBlockAccess world, BlockPos pos, EnumFacing support, EnumFacing tangent) {
        BlockPos next = pos.offset(tangent);
        if (!loaded(world, next)) return null;
        IBlockState straight = world.getBlockState(next);
        if (straight.getBlock() == this) {
            EnumFacing nextSupport = straight.getValue(SUPPORT);
            if ((nextSupport == support || nextSupport == tangent) && supported(world, next, nextSupport)) {
                return next;
            }
        }
        // Inside corner (wall <-> floor / ceiling / adjacent wall): wire on the opposite side of our support
        BlockPos inside = pos.offset(support.getOpposite());
        if (loaded(world, inside)) {
            IBlockState insideState = world.getBlockState(inside);
            if (insideState.getBlock() == this && insideState.getValue(SUPPORT) == tangent
                    && supported(world, inside, tangent)) {
                return inside;
            }
        }
        if (!straight.getMaterial().isReplaceable()) return null;
        BlockPos corner = next.offset(support);
        EnumFacing cornerSupport = tangent.getOpposite();
        if (!loaded(world, corner)) return null;
        IBlockState turned = world.getBlockState(corner);
        return turned.getBlock() == this && turned.getValue(SUPPORT) == cornerSupport
                && supported(world, corner, cornerSupport) ? corner : null;
    }

    int resolvePower(World world, BlockPos start) {
        int best = 0;
        Queue<BlockPos> pending = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        pending.add(start);
        visited.add(start);
        READING_INPUT.set(Boolean.TRUE);
        try {
            for (int distance = 0; !pending.isEmpty() && distance < MAX_POWER - best; distance++) {
                int count = pending.size();
                for (int i = 0; i < count; i++) {
                    BlockPos pos = pending.remove();
                    best = Math.max(best, inputPower(world, pos) - distance);
                    for (BlockPos neighbor : connections(world, pos, world.getBlockState(pos).getValue(SUPPORT))) {
                        if (visited.add(neighbor)) pending.add(neighbor);
                    }
                }
            }
            return best;
        } finally {
            READING_INPUT.remove();
        }
    }

    private int inputPower(World world, BlockPos pos) {
        int best = 0;
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos neighbor = pos.offset(side);
            if (!loaded(world, neighbor)) continue;
            IBlockState state = world.getBlockState(neighbor);
            if (state.getBlock() == this) continue;
            if (state.getBlock().shouldCheckWeakPower(state, world, neighbor, side)) {
                for (EnumFacing through : EnumFacing.values()) {
                    BlockPos source = neighbor.offset(through);
                    if (!loaded(world, source)) continue;
                    IBlockState sourceState = world.getBlockState(source);
                    int power = sourceState.getStrongPower(world, source, through);
                    best = Math.max(best, sourceState.getBlock() == Blocks.REDSTONE_WIRE ? power - 1 : power);
                }
            } else {
                int power = state.getWeakPower(world, neighbor, side);
                best = Math.max(best, state.getBlock() == Blocks.REDSTONE_WIRE ? power - 1 : power);
            }
            if (best >= MAX_POWER) return MAX_POWER;
        }
        return best;
    }
}
