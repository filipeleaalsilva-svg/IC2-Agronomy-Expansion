package br.cropmanager;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Slim brushed-steel overhead water rail (Y = 11..14 px) that connects to neighboring
 * overhead rails, standard {@link FluidPipeBlock}s, and {@link HangingSprinklerBlock} units.
 */
public class OverheadIrrigationPipeBlock extends Block {
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool DOWN = PropertyBool.create("down");

    private static final AxisAlignedBB CORE_AABB = new AxisAlignedBB(
            6.0 / 16.0, 10.5 / 16.0, 6.0 / 16.0,
            10.0 / 16.0, 14.5 / 16.0, 10.0 / 16.0);

    public OverheadIrrigationPipeBlock() {
        super(Material.IRON);
        setSoundType(SoundType.METAL);
        setHardness(1.8F);
        setResistance(6.0F);
        setCreativeTab(CropManager.TAB);
        setTranslationKey(CropManager.ID + ".overhead_irrigation_pipe");
        setRegistryName(CropManager.ID, "overhead_irrigation_pipe");
        setDefaultState(blockState.getBaseState()
                .withProperty(NORTH, false).withProperty(EAST, false)
                .withProperty(SOUTH, false).withProperty(WEST, false)
                .withProperty(UP, false).withProperty(DOWN, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new OverheadIrrigationPipeTile();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state
                .withProperty(NORTH, canConnectTo(world, pos, EnumFacing.NORTH))
                .withProperty(EAST, canConnectTo(world, pos, EnumFacing.EAST))
                .withProperty(SOUTH, canConnectTo(world, pos, EnumFacing.SOUTH))
                .withProperty(WEST, canConnectTo(world, pos, EnumFacing.WEST))
                .withProperty(UP, canConnectTo(world, pos, EnumFacing.UP))
                .withProperty(DOWN, canConnectTo(world, pos, EnumFacing.DOWN));
    }

    public static boolean canConnectTo(IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos neighborPos = pos.offset(side);
        IBlockState neighborState = world.getBlockState(neighborPos);
        Block block = neighborState.getBlock();
        if (block instanceof OverheadIrrigationPipeBlock
                || block instanceof HangingSprinklerBlock
                || block instanceof FluidPipeBlock) {
            return true;
        }
        TileEntity tile = world.getTileEntity(neighborPos);
        return tile != null && tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = getActualState(state, world, pos);
        double minX = actual.getValue(WEST) ? 0.0 : CORE_AABB.minX;
        double maxX = actual.getValue(EAST) ? 1.0 : CORE_AABB.maxX;
        double minY = actual.getValue(DOWN) ? 0.0 : CORE_AABB.minY;
        double maxY = actual.getValue(UP) ? 1.0 : CORE_AABB.maxY;
        double minZ = actual.getValue(NORTH) ? 0.0 : CORE_AABB.minZ;
        double maxZ = actual.getValue(SOUTH) ? 1.0 : CORE_AABB.maxZ;
        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity, boolean actual) {
        addCollisionBoxToList(pos, entityBox, boxes, getBoundingBox(state, world, pos));
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof OverheadIrrigationPipeTile)) return false;
        OverheadIrrigationPipeTile pipe = (OverheadIrrigationPipeTile) tile;
        if (FluidUtil.interactWithFluidHandler(player, hand, world, pos, facing)) {
            pipe.markDirty();
            return true;
        }
        player.sendStatusMessage(new TextComponentTranslation(
                "cropmanager.overhead_irrigation_pipe.status",
                pipe.getWaterAmount(), OverheadIrrigationPipeTile.CAPACITY_MB), true);
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.overhead_irrigation_pipe_help"));
    }
}
