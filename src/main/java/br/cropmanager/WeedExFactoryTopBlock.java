package br.cropmanager;

import java.util.Locale;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Auxiliary upper block (Y+1) for the 1x2 modular Weed-EX factory machines.
 * Serializes FACING and ACTIVE into metadata (0..7) and resolves KIND dynamically from Y+0.
 */
public final class WeedExFactoryTopBlock extends Block {
    public enum Kind implements IStringSerializable {
        CRUSHER, PRIMARY, MATURATION, SYNTHESIZER, PRESSURIZER;

        @Override
        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    public static final PropertyEnum<Kind> KIND = PropertyEnum.create("kind", Kind.class);

    static final ThreadLocal<Boolean> BREAKING = new ThreadLocal<>();

    public WeedExFactoryTopBlock() {
        super(Material.IRON);
        setRegistryName(CropManager.ID, "weed_ex_factory_top");
        setTranslationKey("cropmanager.weed_ex_factory_top");
        setHardness(3.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(ACTIVE, false)
                .withProperty(KIND, Kind.CRUSHER));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, ACTIVE, KIND);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(ACTIVE) ? 4 : 0);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState()
                .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
                .withProperty(ACTIVE, (meta & 4) != 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (world != null && pos != null && pos.getY() > 0) {
            IBlockState base = world.getBlockState(pos.down());
            Block below = base.getBlock();
            if (below instanceof WeedExFactoryBlock) {
                return state.withProperty(KIND, ((WeedExFactoryBlock) below).kind)
                        .withProperty(FACING, base.getValue(WeedExFactoryBlock.FACING))
                        .withProperty(ACTIVE, base.getValue(WeedExFactoryBlock.ACTIVE));
            }
        }
        return state.withProperty(KIND, Kind.CRUSHER);
    }

    @Override public boolean hasTileEntity(IBlockState state) { return true; }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new WeedExFactoryTopTile();
    }

    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!state.getValue(ACTIVE) || world == null || pos == null || pos.getY() <= 0) return 0;
        Block below = world.getBlockState(pos.down()).getBlock();
        if (below instanceof WeedExFactoryBlock) {
            Kind k = ((WeedExFactoryBlock) below).kind;
            if (k == Kind.PRIMARY || k == Kind.MATURATION) return 10;
        }
        return 0;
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
        if (world != null && pos != null && pos.getY() > 0) {
            Block below = world.getBlockState(pos.down()).getBlock();
            if (below instanceof WeedExFactoryBlock) {
                return new ItemStack(below);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (pos.getY() <= 0) return false;
        BlockPos basePos = pos.down();
        IBlockState baseState = world.getBlockState(basePos);
        if (baseState.getBlock() instanceof WeedExFactoryBlock) {
            return baseState.getBlock().onBlockActivated(world, basePos, baseState, player, hand, side, hitX, hitY, hitZ);
        }
        return false;
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean harvest) {
        if (world.isRemote) return true;
        BlockPos base = pos.down();
        IBlockState baseState = world.getBlockState(base);
        if (!(baseState.getBlock() instanceof WeedExFactoryBlock)) {
            return super.removedByPlayer(state, world, pos, player, harvest);
        }
        if (!HydroponicChamberPartBlock.canModifyColumn(world, base, player)
                || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, base, baseState, player))) {
            return false;
        }
        // Removing the base also removes its top and drops the inventory exactly once.
        return world.destroyBlock(base, harvest && !player.capabilities.isCreativeMode);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (world.isRemote || Boolean.TRUE.equals(BREAKING.get()) || pos.getY() <= 0) return;
        BlockPos basePos = pos.down();
        if (world.isBlockLoaded(basePos, false) && world.getBlockState(basePos).getBlock() instanceof WeedExFactoryBlock) {
            BREAKING.set(Boolean.TRUE);
            try {
                world.setBlockToAir(basePos);
            } finally {
                BREAKING.remove();
            }
        }
    }
}
