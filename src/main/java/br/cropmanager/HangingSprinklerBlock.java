package br.cropmanager;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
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
import java.util.Random;

/**
 * Directional hanging sprinkler that mounts onto {@link OverheadIrrigationPipeBlock} rails,
 * ceilings, or greenhouse walls and sprays a 9x9 crop zone shifted 3 blocks forward.
 */
public class HangingSprinklerBlock extends Block {
    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    public static final PropertyBool PIPE_UP = PropertyBool.create("pipe_up");
    public static final PropertyBool PIPE_NORTH = PropertyBool.create("pipe_north");
    public static final PropertyBool PIPE_EAST = PropertyBool.create("pipe_east");
    public static final PropertyBool PIPE_SOUTH = PropertyBool.create("pipe_south");
    public static final PropertyBool PIPE_WEST = PropertyBool.create("pipe_west");

    private static final AxisAlignedBB SPRINKLER_AABB = new AxisAlignedBB(
            4.0 / 16.0, 4.0 / 16.0, 4.0 / 16.0,
            12.0 / 16.0, 16.0 / 16.0, 12.0 / 16.0);

    public HangingSprinklerBlock() {
        super(Material.IRON);
        setSoundType(SoundType.METAL);
        setHardness(2.0F);
        setResistance(6.0F);
        setCreativeTab(CropManager.TAB);
        setTranslationKey(CropManager.ID + ".hanging_sprinkler");
        setRegistryName(CropManager.ID, "hanging_sprinkler");
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(ACTIVE, false)
                .withProperty(PIPE_UP, false)
                .withProperty(PIPE_NORTH, false)
                .withProperty(PIPE_EAST, false)
                .withProperty(PIPE_SOUTH, false)
                .withProperty(PIPE_WEST, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, ACTIVE, PIPE_UP, PIPE_NORTH, PIPE_EAST, PIPE_SOUTH, PIPE_WEST);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        boolean active = (meta & 4) != 0;
        return getDefaultState().withProperty(FACING, facing).withProperty(ACTIVE, active);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int meta = state.getValue(FACING).getHorizontalIndex();
        if (state.getValue(ACTIVE)) meta |= 4;
        return meta;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing clickedFace,
                                            float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        EnumFacing facing = clickedFace.getAxis().isHorizontal()
                ? clickedFace
                : placer.getHorizontalFacing();
        return getDefaultState().withProperty(FACING, facing).withProperty(ACTIVE, false);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new HangingSprinklerTile();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING);
        return state
                .withProperty(PIPE_UP, hasPipeOrCap(world, pos, EnumFacing.UP) || world.isSideSolid(pos.up(), EnumFacing.DOWN, false))
                .withProperty(PIPE_NORTH, shouldConnectSide(world, pos, EnumFacing.NORTH, facing))
                .withProperty(PIPE_EAST, shouldConnectSide(world, pos, EnumFacing.EAST, facing))
                .withProperty(PIPE_SOUTH, shouldConnectSide(world, pos, EnumFacing.SOUTH, facing))
                .withProperty(PIPE_WEST, shouldConnectSide(world, pos, EnumFacing.WEST, facing));
    }

    private static boolean shouldConnectSide(IBlockAccess world, BlockPos pos, EnumFacing side, EnumFacing facing) {
        if (hasPipeOrCap(world, pos, side)) return true;
        return side == facing.getOpposite() && world.isSideSolid(pos.offset(side), side.getOpposite(), false);
    }

    private static boolean hasPipeOrCap(IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos neighborPos = pos.offset(side);
        Block block = world.getBlockState(neighborPos).getBlock();
        if (block instanceof OverheadIrrigationPipeBlock
                || block instanceof HangingSprinklerBlock
                || block instanceof FluidPipeBlock) {
            return true;
        }
        TileEntity te = world.getTileEntity(neighborPos);
        return te != null && te.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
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
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(ACTIVE) ? 6 : 0;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SPRINKLER_AABB;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity, boolean actual) {
        addCollisionBoxToList(pos, entityBox, boxes, SPRINKLER_AABB);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof HangingSprinklerTile)) return false;
        HangingSprinklerTile sprinkler = (HangingSprinklerTile) tile;

        if (player.isSneaking()) {
            int mode = sprinkler.cycleRedstoneMode();
            player.sendStatusMessage(new TextComponentTranslation("cropmanager.redstone_" + mode), true);
            return true;
        }

        if (FluidUtil.interactWithFluidHandler(player, hand, world, pos, facing)) {
            sprinkler.markDirty();
            return true;
        }

        player.sendStatusMessage(new TextComponentTranslation(
                "cropmanager.hanging_sprinkler.status",
                state.getValue(FACING).getName(),
                sprinkler.getWaterAmount(), HangingSprinklerTile.CAPACITY_MB), true);
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (!state.getValue(ACTIVE)) return;
        EnumFacing facing = state.getValue(FACING);
        double fx = facing.getXOffset();
        double fz = facing.getZOffset();
        double startX = pos.getX() + 0.5 + fx * 0.25;
        double startY = pos.getY() + 0.42;
        double startZ = pos.getZ() + 0.5 + fz * 0.25;

        for (int i = 0; i < 6; i++) {
            double spreadX = (rand.nextDouble() - 0.5) * 0.16;
            double spreadZ = (rand.nextDouble() - 0.5) * 0.16;
            double vx = fx * (0.20 + rand.nextDouble() * 0.14) + spreadX;
            double vy = -0.10 - rand.nextDouble() * 0.08;
            double vz = fz * (0.20 + rand.nextDouble() * 0.14) + spreadZ;
            world.spawnParticle(EnumParticleTypes.WATER_SPLASH, startX, startY, startZ, vx, vy, vz);
            if ((i & 1) == 0) {
                world.spawnParticle(EnumParticleTypes.WATER_DROP,
                        startX + fx * 0.35 + spreadX * 2.0,
                        startY - 0.18,
                        startZ + fz * 0.35 + spreadZ * 2.0,
                        vx * 0.8, vy, vz * 0.8);
            }
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.hanging_sprinkler_help"));
    }
}
