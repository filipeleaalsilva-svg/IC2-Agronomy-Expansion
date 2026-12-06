package br.cropmanager;

import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Base block (Y+0) for all 1x2 modular Weed-EX factory machines.
 */
public final class WeedExFactoryBlock extends BlockHorizontal implements MachineWrench {
    public static final PropertyBool ACTIVE = PropertyBool.create("active");

    public final WeedExFactoryTopBlock.Kind kind;
    private final String id;
    private final Supplier<TileEntity> tileFactory;

    public WeedExFactoryBlock(String id, WeedExFactoryTopBlock.Kind kind, Supplier<TileEntity> tileFactory) {
        super(Material.IRON);
        this.id = id;
        this.kind = kind;
        this.tileFactory = tileFactory;
        setRegistryName(CropManager.ID, id);
        setTranslationKey("cropmanager." + id);
        setCreativeTab(CropManager.TAB);
        setHardness(3.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(ACTIVE, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, ACTIVE);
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
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) { return tileFactory.get(); }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!state.getValue(ACTIVE)) return 0;
        if (kind == WeedExFactoryTopBlock.Kind.SYNTHESIZER) return 6;
        if (kind == WeedExFactoryTopBlock.Kind.PRESSURIZER) return 0;
        return 9;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos)
                && pos.getY() + 1 < world.getHeight()
                && world.getBlockState(pos.up()).getBlock().isReplaceable(world, pos.up());
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side,
            float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        return getDefaultState()
                .withProperty(FACING, placer.getHorizontalFacing().getOpposite())
                .withProperty(ACTIVE, false);
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote && pos.getY() + 1 < world.getHeight()) {
            placeTop(world, pos, state.getValue(FACING), false);
        }
    }

    static void placeTop(World world, BlockPos basePos, EnumFacing facing, boolean active) {
        EnumFacing f = (facing != null && facing.getAxis().isHorizontal()) ? facing : EnumFacing.NORTH;
        world.setBlockState(basePos.up(), CropManager.WEED_EX_FACTORY_TOP.getDefaultState()
                .withProperty(WeedExFactoryTopBlock.FACING, f)
                .withProperty(WeedExFactoryTopBlock.ACTIVE, active), 3);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (MachineWrench.isIc2Wrench(player.getHeldItem(hand))) return false;
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof WeedExFactoryMachineTile && ((WeedExFactoryMachineTile) tile).usable(player)) {
                player.openGui(CropManager.instance, WeedExFactoryMachineTile.GUI, world,
                        pos.getX(), pos.getY(), pos.getZ());
            }
        }
        return true;
    }

    @Override public boolean canEditForWrench(World world, BlockPos pos, EntityPlayer player) {
        return MachineWrench.super.canEditForWrench(world, pos, player)
                && HydroponicChamberPartBlock.canModifyColumn(world, pos, player);
    }

    @Override public boolean setFacing(World world, BlockPos pos, EnumFacing facing, EntityPlayer player) {
        if (!MachineWrench.super.setFacing(world, pos, facing, player)) return false;
        if (!world.isRemote) {
            BlockPos topPos = pos.up();
            IBlockState top = world.getBlockState(topPos);
            if (top.getBlock() == CropManager.WEED_EX_FACTORY_TOP) {
                world.setBlockState(topPos, top.withProperty(WeedExFactoryTopBlock.FACING, facing), 3);
            }
        }
        return true;
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if (!world.isRemote && !HydroponicChamberPartBlock.canModifyColumn(world, pos, player)) return false;
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof FarmTile) {
            ((FarmTile) tile).dropContents();
        }
        if (!world.isRemote && !Boolean.TRUE.equals(WeedExFactoryTopBlock.BREAKING.get())
                && pos.getY() + 1 < world.getHeight()) {
            BlockPos topPos = pos.up();
            if (world.isBlockLoaded(topPos, false)
                    && world.getBlockState(topPos).getBlock() == CropManager.WEED_EX_FACTORY_TOP) {
                WeedExFactoryTopBlock.BREAKING.set(Boolean.TRUE);
                try {
                    world.setBlockToAir(topPos);
                } finally {
                    WeedExFactoryTopBlock.BREAKING.remove();
                }
            }
        }
        super.breakBlock(world, pos, state);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        super.addInformation(stack, world, tooltip, flag);
        tooltip.add(I18n.format("cropmanager." + id + "_help"));
    }
}
