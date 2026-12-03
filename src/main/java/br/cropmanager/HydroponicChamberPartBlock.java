package br.cropmanager;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Auxiliary upper blocks (Y+1 glass chamber and Y+2 stepped glass dome) for the 1x3 Hydroponic Chamber.
 * Delegates right-click interaction and breaking back to the base block at Y+0.
 */
public final class HydroponicChamberPartBlock extends Block {
    public static final PropertyInteger PART = PropertyInteger.create("part", 1, 2);
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    private static final AxisAlignedBB MIDDLE_AABB = new AxisAlignedBB(0, 0, 0, 1, 13.8 / 16.0, 1);
    private static final AxisAlignedBB TOP_AABB = new AxisAlignedBB(2.0 / 16.0, 0.0, 2.0 / 16.0, 14.0 / 16.0, 15.0 / 16.0, 14.0 / 16.0);
    private static final ThreadLocal<Boolean> BREAKING = new ThreadLocal<>();

    public HydroponicChamberPartBlock() {
        super(Material.GLASS);
        setRegistryName(CropManager.ID, "hydroponic_chamber_part");
        setTranslationKey("cropmanager.hydroponic_chamber");
        setHardness(3.0F);
        setResistance(10.0F);
        setSoundType(SoundType.GLASS);
        setHarvestLevel("pickaxe", 1);
        setDefaultState(blockState.getBaseState().withProperty(PART, 1).withProperty(ACTIVE, false).withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, PART, ACTIVE, FACING);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | ((state.getValue(PART) - 1) << 2)
                | (state.getValue(ACTIVE) ? 8 : 0);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        int part = ((meta >> 2) & 1) + 1;
        boolean active = (meta & 8) != 0;
        return getDefaultState().withProperty(FACING, facing).withProperty(PART, part).withProperty(ACTIVE, active);
    }

    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(PART) == 2 ? TOP_AABB : MIDDLE_AABB;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(PART) == 1 && state.getValue(ACTIVE) ? 12 : 0;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(CropManager.HYDROPONIC_CHAMBER);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        BlockPos basePos = pos.down(state.getValue(PART));
        IBlockState baseState = world.getBlockState(basePos);
        if (baseState.getBlock() == CropManager.HYDROPONIC_CHAMBER) {
            return baseState.getBlock().onBlockActivated(world, basePos, baseState, player, hand, side, hitX, hitY, hitZ);
        }
        return false;
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean harvest) {
        if (state.getValue(PART) == 2) return super.removedByPlayer(state, world, pos, player, harvest);
        if (world.isRemote) return true;
        BlockPos base = pos.down();
        if (world.getBlockState(base).getBlock() != CropManager.HYDROPONIC_CHAMBER)
            return super.removedByPlayer(state, world, pos, player, harvest);
        return canModifyColumn(world, base, player) && world.destroyBlock(base, !player.capabilities.isCreativeMode);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (world.isRemote || world.restoringBlockSnapshots || Boolean.TRUE.equals(BREAKING.get()) || state.getValue(PART) == 2) return;
        BlockPos base = pos.down();
        if (world.getBlockState(base).getBlock() == CropManager.HYDROPONIC_CHAMBER) world.destroyBlock(base, true);
    }

    static boolean canModifyColumn(World world, BlockPos basePos, EntityPlayer player) {
        if (world == null || basePos == null) return false;
        if (player == null) return true;
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos p = basePos.up(dy);
            if (!world.isBlockModifiable(player, p) || !player.canPlayerEdit(p, EnumFacing.UP, ItemStack.EMPTY)) {
                return false;
            }
        }
        return true;
    }

    static boolean isPartAt(World world, BlockPos pos, int expectedPart) {
        if (world == null || pos == null || pos.getY() < 0 || pos.getY() >= world.getHeight()) return false;
        if (!world.isBlockLoaded(pos, false)) return false;
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == CropManager.HYDROPONIC_CHAMBER_PART && state.getValue(PART) == expectedPart;
    }

    static boolean canFitColumn(World world, BlockPos basePos) {
        if (basePos.getY() < 0 || basePos.getY() + 1 >= world.getHeight()) return false;
        return world.getBlockState(basePos.up()).getBlock().isReplaceable(world, basePos.up());
    }

    static void placeParts(World world, BlockPos basePos, EnumFacing facing) {
        if (world.isRemote) return;
        if (basePos.getY() + 1 >= world.getHeight()) return;
        EnumFacing f = facing != null && facing.getAxis().isHorizontal() ? facing : EnumFacing.NORTH;
        world.setBlockState(basePos.up(), CropManager.HYDROPONIC_CHAMBER_PART.getDefaultState().withProperty(PART, 1).withProperty(FACING, f), 3);
    }

    static void removeParts(World world, BlockPos basePos) {
        if (world.isRemote) return;
        boolean nested = Boolean.TRUE.equals(BREAKING.get());
        if (!nested) BREAKING.set(Boolean.TRUE);
        try {
            for (int dy = 1; dy <= 2; dy++) {
                BlockPos p = basePos.up(dy);
                if (isPartAt(world, p, dy)) {
                    world.setBlockToAir(p);
                }
            }
        } finally {
            if (!nested) BREAKING.remove();
        }
    }

    static void syncActive(World world, BlockPos basePos, boolean active) {
        if (world == null || world.isRemote || basePos == null) return;
        BlockPos mid = basePos.up();
        if (!world.isBlockLoaded(mid, false)) return;
        IBlockState state = world.getBlockState(mid);
        if (state.getBlock() == CropManager.HYDROPONIC_CHAMBER_PART
                && state.getValue(PART) == 1 && state.getValue(ACTIVE) != active) {
            world.setBlockState(mid, state.withProperty(ACTIVE, active), 3);
        }
    }
}
