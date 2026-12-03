package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockWall;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Connected masonry-and-steel foundation wall for greenhouse bases and farm perimeters.
 * Avoids vanilla {@link BlockWall}'s hardcoded cobblestone/mossy sub-block metadata.
 */
public final class GreenhouseWallBlock extends Block {
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");

    private static final AxisAlignedBB[] AABB_BY_INDEX = buildBoxes(1.0D);
    private static final AxisAlignedBB[] CLIP_AABB_BY_INDEX = buildBoxes(1.5D);

    public GreenhouseWallBlock(String name) {
        this(name, Material.ROCK, SoundType.STONE, 2.0F, 10.0F, "pickaxe");
    }

    public GreenhouseWallBlock(
            String name, Material material, SoundType sound, float hardness, float resistance, String tool) {
        super(material);
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
        setHarvestLevel(tool, 0);
        this.fullBlock = false;
        this.lightOpacity = 0;
        setDefaultState(blockState.getBaseState()
                .withProperty(UP, Boolean.TRUE)
                .withProperty(NORTH, Boolean.FALSE)
                .withProperty(EAST, Boolean.FALSE)
                .withProperty(SOUTH, Boolean.FALSE)
                .withProperty(WEST, Boolean.FALSE));
    }

    private static AxisAlignedBB[] buildBoxes(double maxY) {
        double pMin = 0.25D;
        double pMax = 0.75D;
        double sMin = 0.3125D;
        double sMax = 0.6875D;
        return new AxisAlignedBB[] {
                new AxisAlignedBB(pMin, 0.0D, pMin, pMax, maxY, pMax),
                new AxisAlignedBB(pMin, 0.0D, pMin, pMax, maxY, 1.0D),
                new AxisAlignedBB(0.0D, 0.0D, pMin, pMax, maxY, pMax),
                new AxisAlignedBB(0.0D, 0.0D, pMin, pMax, maxY, 1.0D),
                new AxisAlignedBB(pMin, 0.0D, 0.0D, pMax, maxY, pMax),
                new AxisAlignedBB(sMin, 0.0D, 0.0D, sMax, maxY, 1.0D),
                new AxisAlignedBB(0.0D, 0.0D, 0.0D, pMax, maxY, pMax),
                new AxisAlignedBB(0.0D, 0.0D, 0.0D, pMax, maxY, 1.0D),
                new AxisAlignedBB(pMin, 0.0D, pMin, 1.0D, maxY, pMax),
                new AxisAlignedBB(pMin, 0.0D, pMin, 1.0D, maxY, 1.0D),
                new AxisAlignedBB(0.0D, 0.0D, sMin, 1.0D, maxY, sMax),
                new AxisAlignedBB(0.0D, 0.0D, pMin, 1.0D, maxY, 1.0D),
                new AxisAlignedBB(pMin, 0.0D, 0.0D, 1.0D, maxY, pMax),
                new AxisAlignedBB(pMin, 0.0D, 0.0D, 1.0D, maxY, 1.0D),
                new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, maxY, pMax),
                new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, maxY, 1.0D)
        };
    }

    private static int boxIndex(IBlockState state) {
        int i = 0;
        if (state.getValue(SOUTH)) i |= 1;
        if (state.getValue(WEST)) i |= 2;
        if (state.getValue(NORTH)) i |= 4;
        if (state.getValue(EAST)) i |= 8;
        return i;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, UP, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState();
    }

    public boolean canConnectTo(IBlockAccess worldIn, BlockPos pos, EnumFacing facing) {
        BlockPos neighbor = pos.offset(facing);
        if (worldIn instanceof World && !((World) worldIn).isBlockLoaded(neighbor, false)) {
            return false;
        }
        IBlockState state = worldIn.getBlockState(neighbor);
        Block block = state.getBlock();
        if (block == Blocks.BARRIER || block == Blocks.MELON_BLOCK
                || block == Blocks.PUMPKIN || block == Blocks.LIT_PUMPKIN) {
            return false;
        }
        if (block instanceof GreenhouseWallBlock || block instanceof BlockWall || block instanceof BlockFenceGate) {
            return true;
        }
        if (state.getMaterial().isOpaque() && state.isFullCube()) {
            return state.getMaterial() != Material.GOURD;
        }
        BlockFaceShape shape = state.getBlockFaceShape(worldIn, neighbor, facing.getOpposite());
        return shape == BlockFaceShape.SOLID || shape == BlockFaceShape.MIDDLE_POLE_THICK;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        boolean n = canConnectTo(worldIn, pos, EnumFacing.NORTH);
        boolean e = canConnectTo(worldIn, pos, EnumFacing.EAST);
        boolean s = canConnectTo(worldIn, pos, EnumFacing.SOUTH);
        boolean w = canConnectTo(worldIn, pos, EnumFacing.WEST);
        boolean straight = (n && s && !e && !w) || (!n && !s && e && w);
        BlockPos above = pos.up();
        boolean hasAbove = !(worldIn instanceof World && !((World) worldIn).isBlockLoaded(above, false))
                && !worldIn.isAirBlock(above);
        return state
                .withProperty(UP, !straight || hasAbove)
                .withProperty(NORTH, n)
                .withProperty(EAST, e)
                .withProperty(SOUTH, s)
                .withProperty(WEST, w);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        IBlockState actual = getActualState(state, source, pos);
        int idx = boxIndex(actual);
        if (actual.getValue(UP) && (idx == 5 || idx == 10)) {
            return idx == 5
                    ? new AxisAlignedBB(0.25D, 0.0D, 0.0D, 0.75D, 1.0D, 1.0D)
                    : new AxisAlignedBB(0.0D, 0.0D, 0.25D, 1.0D, 1.0D, 0.75D);
        }
        return AABB_BY_INDEX[idx];
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        IBlockState actual = getActualState(blockState, worldIn, pos);
        int idx = boxIndex(actual);
        if (actual.getValue(UP) && (idx == 5 || idx == 10)) {
            return idx == 5
                    ? new AxisAlignedBB(0.25D, 0.0D, 0.0D, 0.75D, 1.5D, 1.0D)
                    : new AxisAlignedBB(0.0D, 0.0D, 0.25D, 1.0D, 1.5D, 0.75D);
        }
        return CLIP_AABB_BY_INDEX[idx];
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess worldIn, BlockPos pos) {
        return false;
    }

    @Override
    public boolean canPlaceTorchOnTop(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return face != EnumFacing.UP && face != EnumFacing.DOWN
                ? BlockFaceShape.MIDDLE_POLE_THICK
                : BlockFaceShape.CENTER_BIG;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState blockState, IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        return side == EnumFacing.DOWN ? super.shouldSideBeRendered(blockState, blockAccess, pos, side) : true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + getRegistryName().getPath() + "_help"));
    }
}
