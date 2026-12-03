package br.cropmanager;

import ic2.api.energy.tile.IEnergyTile;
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
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.CapabilityItemHandler;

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

    @Override public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity own = world.getTileEntity(pos);
        HybridFiberCableTile cable = own instanceof HybridFiberCableTile ? (HybridFiberCableTile) own : null;
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos neighborPos = pos.offset(side);
            boolean connected = false;
            if (!(world instanceof World) || ((World) world).isBlockLoaded(neighborPos, false)) {
                TileEntity neighbor = world.getTileEntity(neighborPos);
                connected = neighbor instanceof IEnergyTile || neighbor instanceof FarmTile && ((FarmTile) neighbor).energySink() != null
                        || cable != null && neighbor != null && cable.mode() != HybridFiberCableTile.OFF && cable.face() == side
                        && neighbor.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side.getOpposite());
            }
            state = state.withProperty(CONNECTIONS[side.getIndex()], connected);
        }
        return state;
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = getActualState(state, world, pos);
        return new AxisAlignedBB(actual.getValue(CONNECTIONS[4]) ? 0 : MIN, actual.getValue(CONNECTIONS[0]) ? 0 : MIN,
                actual.getValue(CONNECTIONS[2]) ? 0 : MIN, actual.getValue(CONNECTIONS[5]) ? 1 : MAX,
                actual.getValue(CONNECTIONS[1]) ? 1 : MAX, actual.getValue(CONNECTIONS[3]) ? 1 : MAX);
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public void addInformation(ItemStack stack, World world, List<String> tooltip,
            net.minecraft.client.util.ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.hybrid_fiber_cable_help"));
    }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing face, float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof HybridFiberCableTile)) return false;
        HybridFiberCableTile cable = (HybridFiberCableTile) tile;
        ItemStack held = player.getHeldItem(hand);
        boolean wrench = FluidPipeBlock.isWrench(held);
        boolean deliveryFace = cable.mode() == HybridFiberCableTile.DELIVER && face == cable.face();
        if (!wrench && !held.isEmpty() && !deliveryFace) return false;
        if (world.isRemote) return true;
        if (!world.isBlockModifiable(player, pos) || !player.canPlayerEdit(pos, face, held)) return false;
        if (wrench) {
            boolean electric = FluidPipeBlock.isElectricWrench(held);
            if (!player.capabilities.isCreativeMode && electric && !ic2.api.item.ElectricItem.manager.use(held, 25, player)) return true;
            if (cable.configure((cable.mode() + 1) % 3, face) && !electric) held.damageItem(1, player);
        } else if (deliveryFace && (!held.isEmpty() || player.isSneaking())) {
            cable.setFilter(held);
        }
        showSettings(player, cable);
        return true;
    }

    private static void showSettings(EntityPlayer player, HybridFiberCableTile cable) {
        TextComponentTranslation side = new TextComponentTranslation("cropmanager.hybrid_fiber_face_" + cable.face().getName());
        ItemStack filter = cable.filter();
        TextComponentTranslation text;
        if (cable.mode() == HybridFiberCableTile.EXTRACT) {
            text = new TextComponentTranslation("cropmanager.hybrid_fiber_cable_extract", side);
        } else if (cable.mode() == HybridFiberCableTile.DELIVER) {
            text = new TextComponentTranslation("cropmanager.hybrid_fiber_cable_deliver", side, filter.isEmpty()
                    ? new TextComponentTranslation("cropmanager.hybrid_fiber_cable_no_filter")
                    : new TextComponentString(filter.getDisplayName()));
        } else {
            text = new TextComponentTranslation("cropmanager.hybrid_fiber_cable_off");
        }
        player.sendStatusMessage(text, true);
    }
}
