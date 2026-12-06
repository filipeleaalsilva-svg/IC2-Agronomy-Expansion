package br.cropmanager;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ManagerBlock extends Block implements MachineWrench {
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool DOWN = PropertyBool.create("down");

    private final int kind;
    public ManagerBlock(String name, int kind) {
        super(Material.IRON); this.kind = kind;
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        if (kind == 0 || kind == 1 || kind == 3 || kind >= 4) setCreativeTab(CropManager.TAB);
        setHardness(3.0F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 1);
        IBlockState state = blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(ACTIVE, false)
                .withProperty(NORTH, false).withProperty(EAST, false).withProperty(SOUTH, false)
                .withProperty(WEST, false).withProperty(UP, false).withProperty(DOWN, false);
        setDefaultState(state);
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, FACING, ACTIVE, NORTH, EAST, SOUTH, WEST, UP, DOWN); }
    @Override public IBlockState getActualState(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        if (kind == 9) {
            TileEntity tile = world.getTileEntity(pos);
            return state.withProperty(NORTH, tile instanceof WeedExFabricatorTile
                    && ((WeedExFabricatorTile) tile).isFormed());
        }
        if (kind != 12) return state;
        return state
                .withProperty(NORTH, canConnectPipe(world, pos, EnumFacing.NORTH))
                .withProperty(EAST, canConnectPipe(world, pos, EnumFacing.EAST))
                .withProperty(SOUTH, canConnectPipe(world, pos, EnumFacing.SOUTH))
                .withProperty(WEST, canConnectPipe(world, pos, EnumFacing.WEST))
                .withProperty(UP, canConnectPipe(world, pos, EnumFacing.UP))
                .withProperty(DOWN, canConnectPipe(world, pos, EnumFacing.DOWN));
    }
    private static boolean canConnectPipe(net.minecraft.world.IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos neighborPos = pos.offset(side);
        TileEntity neighbor = world.getTileEntity(neighborPos);
        if (neighbor instanceof GreenhouseHeaterTile) {
            IBlockState state = world.getBlockState(neighborPos);
            return state.getBlock() == CropManager.GREENHOUSE_HEATER
                    && state.getValue(AgriculturalMachineBlock.FACING) == side;
        }
        return neighbor instanceof ThermalPipeTile || neighbor instanceof ic2.api.energy.tile.IHeatSource
                || neighbor instanceof HydroponicChamberTile;
    }
    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) { return kind == 1 ? new AdvancedManagerTile() : kind == 3 ? new MonitorTile() : kind == 4 ? new ComposterTile() : kind == 8 ? new WeederTile() : kind == 9 ? new WeedExFabricatorTile() : kind == 10 ? new GrinGrinderTile() : kind == 11 ? new GrinExtractorTile() : kind == 12 ? new ThermalPipeTile() : kind == 13 ? new SeedAnalyzerTile() : kind == 14 ? new HydroponicChamberTile() : kind == 15 ? new GeneTransposerTile() : new ManagerTile(); }
    @Override public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(ACTIVE, (meta & 4) != 0);
    }
    @Override public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(ACTIVE) ? 4 : 0);
    }
    @Override public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side,
            float x, float y, float z, int meta, EntityLivingBase placer, EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }
    @Override public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return withRotation(state, mirror.toRotation(state.getValue(FACING)));
    }
    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (kind != 12 && MachineWrench.isIc2Wrench(player.getHeldItem(hand))) return false;
        if (kind == 12 && isWrench(player.getHeldItem(hand))) {
            if (world.isRemote) return true;
            if (!player.isSneaking()) return true;
            if (!world.isBlockModifiable(player, pos) || !player.canPlayerEdit(pos, side, player.getHeldItem(hand))) return false;
            if (isElectricWrench(player.getHeldItem(hand)) && !ic2.api.item.ElectricItem.manager.use(player.getHeldItem(hand), 100, player)) return true;
            if (world.setBlockToAir(pos)) {
                net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), new net.minecraft.item.ItemStack(this));
                if (!isElectricWrench(player.getHeldItem(hand))) player.getHeldItem(hand).damageItem(1, player);
            }
            return true;
        }
        if (kind == 12) return true;
        if (kind == 14 && player.canPlayerEdit(pos, side, player.getHeldItem(hand)) && world.isBlockModifiable(player, pos)
                && net.minecraftforge.fluids.FluidUtil.interactWithFluidHandler(player, hand, world, pos, side)) {
            return true;
        }
        if (!world.isRemote) player.openGui(CropManager.instance, kind == 3 ? 2 : kind == 4 ? 3 : kind == 8 ? 7 : kind == 9 ? 8 : kind == 10 ? 9 : kind == 11 ? 10 : kind == 13 ? 14 : kind == 14 ? HydroponicChamberTile.GUI : kind == 15 ? GeneTransposerTile.GUI : 0, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }
    @Override public boolean canSetFacing(World world, BlockPos pos, EnumFacing facing, EntityPlayer player) {
        return kind != 12 && (kind != 14 || HydroponicChamberPartBlock.canModifyColumn(world, pos, player))
                && MachineWrench.super.canSetFacing(world, pos, facing, player);
    }

    @Override public boolean setFacing(World world, BlockPos pos, EnumFacing facing, EntityPlayer player) {
        if (!MachineWrench.super.setFacing(world, pos, facing, player)) return false;
        if (kind == 14 && !world.isRemote) {
            BlockPos middle = pos.up();
            IBlockState part = world.getBlockState(middle);
            if (part.getBlock() == CropManager.HYDROPONIC_CHAMBER_PART) {
                world.setBlockState(middle, part.withProperty(HydroponicChamberPartBlock.FACING, facing), 3);
            }
        }
        return true;
    }

    @Override public boolean wrenchCanRemove(World world, BlockPos pos, EntityPlayer player) {
        return kind != 12 && MachineWrench.super.wrenchCanRemove(world, pos, player)
                && (kind != 14 || HydroponicChamberPartBlock.canModifyColumn(world, pos, player));
    }

    private boolean isWrench(net.minecraft.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        net.minecraft.item.ItemStack wrench = ic2.api.item.IC2Items.getItem("wrench");
        if (wrench == null || wrench.isEmpty()) wrench = ic2.api.item.IC2Items.getItem("tool", "wrench");
        return (wrench != null && !wrench.isEmpty() && stack.getItem() == wrench.getItem()) || isElectricWrench(stack);
    }
    private boolean isElectricWrench(net.minecraft.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        net.minecraft.item.ItemStack electric = ic2.api.item.IC2Items.getItem("electric_wrench");
        if (electric == null || electric.isEmpty()) electric = ic2.api.item.IC2Items.getItem("tool", "electric_wrench");
        return electric != null && !electric.isEmpty() && stack.getItem() == electric.getItem();
    }
    @Override public boolean canPlaceBlockAt(World world, BlockPos pos) {
        if (!super.canPlaceBlockAt(world, pos)) return false;
        return kind != 14 || HydroponicChamberPartBlock.canFitColumn(world, pos);
    }
    @Override public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote && kind == 14) {
            HydroponicChamberPartBlock.placeParts(world, pos, state.getValue(FACING));
        }
    }
    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player,
            boolean willHarvest) {
        if (kind == 14 && !world.isRemote && !HydroponicChamberPartBlock.canModifyColumn(world, pos, player)) {
            return false;
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }
    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && kind == 9 && tile instanceof WeedExFabricatorTile) {
            ((WeedExFabricatorTile) tile).unformOnBreak();
        }
        if (!world.isRemote && kind == 14) {
            HydroponicChamberPartBlock.removeParts(world, pos);
        }
        if (!world.isRemote && tile instanceof FarmTile && !(tile instanceof ManagerTile && ((ManagerTile) tile).migrating))
            ((FarmTile) tile).dropContents();
        super.breakBlock(world, pos, state);
    }
    @Override public boolean canProvidePower(IBlockState state) { return kind == 3; }
    @Override public int getWeakPower(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity tile = world.getTileEntity(pos);
        return kind == 3 && tile instanceof MonitorTile && ((MonitorTile)tile).signal > 0 ? ((MonitorTile)tile).signal : 0;
    }
    @Override public boolean isFullCube(IBlockState state) { return kind != 8 && kind != 9 && kind != 12 && kind != 14; }
    @Override public boolean isOpaqueCube(IBlockState state) { return kind != 8 && kind != 9 && kind != 12 && kind != 14; }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return kind == 14 ? net.minecraft.util.BlockRenderLayer.CUTOUT : super.getRenderLayer();
    }
    @Override public int getLightValue(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        if (kind == 14) return state.getValue(ACTIVE) ? 12 : 4;
        return super.getLightValue(state, world, pos);
    }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public boolean shouldSideBeRendered(IBlockState blockState, net.minecraft.world.IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        if (kind == 9) {
            TileEntity tile = blockAccess.getTileEntity(pos);
            if (tile instanceof WeedExFabricatorTile && ((WeedExFabricatorTile) tile).isFormed()) {
                return false;
            }
        }
        return super.shouldSideBeRendered(blockState, blockAccess, pos, side);
    }
    @Override public net.minecraft.util.math.AxisAlignedBB getBoundingBox(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        if (kind != 12) return FULL_BLOCK_AABB;
        IBlockState actual = getActualState(state, world, pos);
        double minX = actual.getValue(WEST) ? 0 : 0.3125, maxX = actual.getValue(EAST) ? 1 : 0.6875;
        double minY = actual.getValue(DOWN) ? 0 : 0.3125, maxY = actual.getValue(UP) ? 1 : 0.6875;
        double minZ = actual.getValue(NORTH) ? 0 : 0.3125, maxZ = actual.getValue(SOUTH) ? 1 : 0.6875;
        return new net.minecraft.util.math.AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }
    @Override public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, net.minecraft.util.math.AxisAlignedBB entityBox, java.util.List<net.minecraft.util.math.AxisAlignedBB> boxes, net.minecraft.entity.Entity entity, boolean actual) {
        if (kind == 12) { addCollisionBoxToList(pos, entityBox, boxes, getBoundingBox(state, world, pos)); return; }
        super.addCollisionBoxToList(state, world, pos, entityBox, boxes, entity, actual);
    }
    @Override public int damageDropped(IBlockState state) { return 0; }
}
