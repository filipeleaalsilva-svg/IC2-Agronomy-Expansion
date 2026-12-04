package br.cropmanager;

import ic2.api.energy.tile.IEnergyTile;
import ic2.core.block.TileEntityInventory;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.CapabilityItemHandler;

/**
 * Universal Fiber Cable block (IC2 Glass Fibre EU + 16-channel Items & Fluids).
 */
public final class HybridFiberCableBlock extends Block {
    private static final PropertyBool[] CONNECTIONS = {
            PropertyBool.create("down"), PropertyBool.create("up"), PropertyBool.create("north"),
            PropertyBool.create("south"), PropertyBool.create("west"), PropertyBool.create("east")
    };
    private static final double MIN = 6.0 / 16.0;
    private static final double MAX = 10.0 / 16.0;

    HybridFiberCableBlock() {
        super(Material.IRON);
        setRegistryName(CropManager.ID, "hybrid_fiber_cable");
        setTranslationKey("cropmanager.hybrid_fiber_cable");
        setCreativeTab(CropManager.TAB);
        setSoundType(SoundType.METAL);
        setHardness(0.35F);
        IBlockState state = blockState.getBaseState();
        for (PropertyBool property : CONNECTIONS) state = state.withProperty(property, false);
        setDefaultState(state);
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, CONNECTIONS); }
    @Override public int getMetaFromState(IBlockState state) { return 0; }
    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) { return new HybridFiberCableTile(); }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos neighborPos = pos.offset(side);
            boolean connected = false;
            if (!(world instanceof World) || ((World) world).isBlockLoaded(neighborPos, false)) {
                TileEntity neighbor = world.getTileEntity(neighborPos);
                if (neighbor != null && !neighbor.isInvalid()) {
                    EnumFacing opp = side.getOpposite();
                    connected = neighbor instanceof HybridFiberCableTile
                            || neighbor instanceof IEnergyTile
                            || (neighbor instanceof FarmTile && ((FarmTile) neighbor).energySink() != null)
                            || neighbor instanceof TileEntityInventory
                            || neighbor.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, opp)
                            || neighbor.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, opp);
                }
            }
            state = state.withProperty(CONNECTIONS[side.getIndex()], connected);
        }
        return state;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = getActualState(state, world, pos);
        return new AxisAlignedBB(
                actual.getValue(CONNECTIONS[4]) ? 0 : MIN,
                actual.getValue(CONNECTIONS[0]) ? 0 : MIN,
                actual.getValue(CONNECTIONS[2]) ? 0 : MIN,
                actual.getValue(CONNECTIONS[5]) ? 1 : MAX,
                actual.getValue(CONNECTIONS[1]) ? 1 : MAX,
                actual.getValue(CONNECTIONS[3]) ? 1 : MAX);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip,
            net.minecraft.client.util.ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.hybrid_fiber_cable_help"));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof HybridFiberCableTile) ((HybridFiberCableTile) tile).invalidateNetwork();
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof HybridFiberCableTile) {
                ((HybridFiberCableTile) tile).dropContents();
                ((HybridFiberCableTile) tile).invalidateNetwork();
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing face, float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof HybridFiberCableTile)) return false;
        if (world.isRemote) return true;
        if (!world.isBlockModifiable(player, pos) || !player.canPlayerEdit(pos, face, player.getHeldItem(hand))) {
            return false;
        }
        EnumFacing targetFace = hitEndpointFace(face, hitX, hitY, hitZ);
        player.openGui(CropManager.instance, HybridFiberCableTile.GUI_BASE + targetFace.getIndex(),
                world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    static EnumFacing hitEndpointFace(EnumFacing fallback, float hitX, float hitY, float hitZ) {
        if (hitX < (float) MIN) return EnumFacing.WEST;
        if (hitX > (float) MAX) return EnumFacing.EAST;
        if (hitY < (float) MIN) return EnumFacing.DOWN;
        if (hitY > (float) MAX) return EnumFacing.UP;
        if (hitZ < (float) MIN) return EnumFacing.NORTH;
        if (hitZ > (float) MAX) return EnumFacing.SOUTH;
        return fallback != null ? fallback : EnumFacing.NORTH;
    }
}
