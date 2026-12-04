package br.cropmanager;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.IStringSerializable;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Non-EU fluid pipe family:
 * - PIPE: standard fluid pipe
 * - RESTRICTOR (fluid_pipe_valve): redstone valve (normal/inverted)
 * - ROUTER (fluid_pipe_router): 6-side per-fluid router with GUI
 * - ADVANCED (advanced_fluid_pipe): 4-channel high-throughput pipe
 * - OVERFLOW (fluid_pipe_overflow): voids excess fluid only when network tanks are full
 * - CHECK (fluid_pipe_check): 6-way one-way check valve (anti-backflow)
 * All variants support Wrench right-click on a face to disconnect/reconnect that side.
 */
public abstract class FluidPipeBlock extends Block {
    public enum Kind { PIPE, RESTRICTOR, ROUTER, ADVANCED, OVERFLOW, CHECK, PRESSURIZED }

    public enum Join implements IStringSerializable {
        NONE, PLAIN, COLLAR;

        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final PropertyEnum<Join> DOWN = PropertyEnum.create("down", Join.class);
    public static final PropertyEnum<Join> UP = PropertyEnum.create("up", Join.class);
    public static final PropertyEnum<Join> NORTH = PropertyEnum.create("north", Join.class);
    public static final PropertyEnum<Join> SOUTH = PropertyEnum.create("south", Join.class);
    public static final PropertyEnum<Join> WEST = PropertyEnum.create("west", Join.class);
    public static final PropertyEnum<Join> EAST = PropertyEnum.create("east", Join.class);
    private static final List<PropertyEnum<Join>> SIDES = Arrays.asList(DOWN, UP, NORTH, SOUTH, WEST, EAST);
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public final Kind kind;
    private final String tipKey;

    private FluidPipeBlock(String name, Kind kind, String tipKey) {
        super(Material.IRON);
        this.kind = kind;
        this.tipKey = tipKey;
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB);
        setHardness(2.5F);
        setResistance(8.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
    }

    public static FluidPipeBlock pipe() {
        return simplePipe("fluid_pipe", Kind.PIPE, "cropmanager.fluid_pipe_help");
    }

    public static FluidPipeBlock pressurized() {
        return simplePipe("pressurized_fluid_pipe", Kind.PRESSURIZED, "cropmanager.pressurized_fluid_pipe_help");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return kind == Kind.PRESSURIZED ? net.minecraft.util.BlockRenderLayer.CUTOUT_MIPPED : super.getRenderLayer();
    }

    public static FluidPipeBlock advanced() {
        return simplePipe("advanced_fluid_pipe", Kind.ADVANCED, "cropmanager.advanced_fluid_pipe_help");
    }

    public static FluidPipeBlock overflow() {
        return simplePipe("fluid_pipe_overflow", Kind.OVERFLOW, "cropmanager.fluid_pipe_overflow_help");
    }

    public static FluidPipeBlock router() {
        return simplePipe("fluid_pipe_router", Kind.ROUTER, "cropmanager.fluid_pipe_router_help");
    }

    private static FluidPipeBlock simplePipe(String name, Kind kind, String tipKey) {
        return new FluidPipeBlock(name, kind, tipKey) {
            { setDefaultState(baseConnections(blockState.getBaseState())); }
            @Override protected BlockStateContainer createBlockState() {
                return new BlockStateContainer(this, NORTH, EAST, SOUTH, WEST, UP, DOWN);
            }
            @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState(); }
            @Override public int getMetaFromState(IBlockState state) { return 0; }
        };
    }

    public static FluidPipeBlock restrictor() {
        return new FluidPipeBlock("fluid_pipe_valve", Kind.RESTRICTOR, "cropmanager.fluid_pipe_valve_help") {
            { setDefaultState(baseConnections(blockState.getBaseState()).withProperty(POWERED, false)); }
            @Override protected BlockStateContainer createBlockState() {
                return new BlockStateContainer(this, POWERED, NORTH, EAST, SOUTH, WEST, UP, DOWN);
            }
            @Override public IBlockState getStateFromMeta(int meta) {
                return getDefaultState().withProperty(POWERED, (meta & 1) != 0);
            }
            @Override public int getMetaFromState(IBlockState state) {
                return state.getValue(POWERED) ? 1 : 0;
            }
        };
    }

    public static FluidPipeBlock check() {
        return new FluidPipeBlock("fluid_pipe_check", Kind.CHECK, "cropmanager.fluid_pipe_check_help") {
            { setDefaultState(baseConnections(blockState.getBaseState()).withProperty(FACING, EnumFacing.NORTH)); }
            @Override protected BlockStateContainer createBlockState() {
                return new BlockStateContainer(this, FACING, NORTH, EAST, SOUTH, WEST, UP, DOWN);
            }
            @Override public IBlockState getStateFromMeta(int meta) {
                return getDefaultState().withProperty(FACING, EnumFacing.byIndex(Math.max(0, meta) % 6));
            }
            @Override public int getMetaFromState(IBlockState state) {
                return state.getValue(FACING).getIndex();
            }
            @Override public IBlockState withRotation(IBlockState state, Rotation rot) {
                return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
            }
            @Override public IBlockState withMirror(IBlockState state, Mirror mirror) {
                return withRotation(state, mirror.toRotation(state.getValue(FACING)));
            }
        };
    }

    protected static IBlockState baseConnections(IBlockState base) {
        for (PropertyEnum<Join> side : SIDES) base = base.withProperty(side, Join.NONE);
        return base;
    }

    @Override public boolean hasTileEntity(IBlockState state) { return true; }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        FluidPipeTile tile = new FluidPipeTile(kind);
        if (kind == Kind.RESTRICTOR) tile.powered = state.getValue(POWERED);
        if (kind == Kind.CHECK) tile.outputSide = state.getValue(FACING);
        return tile;
    }

    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState out = state;
        if (kind == Kind.RESTRICTOR) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof FluidPipeTile) {
                out = out.withProperty(POWERED, ((FluidPipeTile) te).isOpen());
            }
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            Join link = canConnectFluid(world, pos, side) ? Join.PLAIN : Join.NONE;
            out = out.withProperty(SIDES.get(side.getIndex()), link);
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            if (join(out, side) == Join.NONE) continue;
            BlockPos neighbor = pos.offset(side);
            boolean collar = !(world.getTileEntity(neighbor) instanceof FluidPipeTile);
            for (EnumFacing cross : EnumFacing.VALUES) {
                if (cross.getAxis() == side.getAxis() || join(out, cross) == Join.NONE) continue;
                // At two adjacent fittings only the positive-facing end owns the shared sleeve.
                collar = collar || side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                        || !hasCrossConnection(world, neighbor, side.getAxis());
                break;
            }
            if (collar) out = out.withProperty(SIDES.get(side.getIndex()), Join.COLLAR);
        }
        return out;
    }

    private static boolean hasCrossConnection(IBlockAccess world, BlockPos pos, EnumFacing.Axis axis) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis() != axis && canConnectFluid(world, pos, side)) return true;
        }
        return false;
    }

    static Join join(IBlockState actual, EnumFacing side) {
        return actual.getValue(SIDES.get(side.getIndex()));
    }

    public static boolean canConnectFluid(IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity self = world.getTileEntity(pos);
        if (self instanceof FluidPipeTile && ((FluidPipeTile) self).isDisconnected(side)) return false;
        TileEntity neighbor = world.getTileEntity(pos.offset(side));
        if (neighbor == null || neighbor.isInvalid()) return false;
        if (neighbor instanceof FluidPipeTile) {
            return !((FluidPipeTile) neighbor).isDisconnected(side.getOpposite());
        }
        return neighbor.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = getActualState(state, world, pos);
        AxisAlignedBB bounds = new AxisAlignedBB(.25, .25, .25, .75, .75, .75);
        for (EnumFacing side : EnumFacing.VALUES) {
            Join join = join(actual, side);
            if (join == Join.NONE) continue;
            double radius = join == Join.COLLAR ? .375 : .25;
            double x = .5 + .5 * side.getXOffset();
            double y = .5 + .5 * side.getYOffset();
            double z = .5 + .5 * side.getZOffset();
            double rx = side.getXOffset() == 0 ? radius : 0;
            double ry = side.getYOffset() == 0 ? radius : 0;
            double rz = side.getZOffset() == 0 ? radius : 0;
            bounds = bounds.union(new AxisAlignedBB(x - rx, y - ry, z - rz, x + rx, y + ry, z + rz));
        }
        return bounds;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
            List<AxisAlignedBB> collidingBoxes, @Nullable Entity entityIn, boolean isActualState) {
        addCollisionBoxToList(pos, entityBox, collidingBoxes, getBoundingBox(state, world, pos));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
            float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        if (kind == Kind.RESTRICTOR) {
            return getDefaultState().withProperty(POWERED, world.isBlockPowered(pos));
        }
        if (kind == Kind.CHECK) {
            EnumFacing out = placer.isSneaking()
                    ? facing
                    : EnumFacing.getDirectionFromEntityLiving(pos, placer).getOpposite();
            return getDefaultState().withProperty(FACING, out);
        }
        return getDefaultState();
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (world.isRemote || kind != Kind.RESTRICTOR) return;
        boolean nowPowered = world.isBlockPowered(pos);
        TileEntity te = world.getTileEntity(pos);
        boolean open = nowPowered;
        if (te instanceof FluidPipeTile) {
            FluidPipeTile pipe = (FluidPipeTile) te;
            pipe.powered = nowPowered;
            open = pipe.isOpen();
            pipe.syncClient();
        }
        if (state.getValue(POWERED) != open) {
            world.setBlockState(pos, state.withProperty(POWERED, open), 3);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        TileEntity te = world.getTileEntity(pos);
        if (isWrench(held)) {
            if (world.isRemote) return true;
            if (!player.canPlayerEdit(pos, facing, held)) return false;
            if (player.isSneaking()) {
                if (isElectricWrench(held) && !ic2.api.item.ElectricItem.manager.use(held, 100, player)) return true;
                world.setBlockToAir(pos);
                InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(this));
                if (!isElectricWrench(held)) held.damageItem(1, player);
                return true;
            }
            // Direct Wrench right-click on a machine-connected face toggles Extract <-> In/Out;
            // otherwise toggles face connection lock symmetrically.
            if (te instanceof FluidPipeTile) {
                if (isElectricWrench(held) && !ic2.api.item.ElectricItem.manager.use(held, 25, player)) return true;
                EnumFacing targetSide = targetFaceForWrench(facing, hitX, hitY, hitZ);
                FluidPipeTile pipe = (FluidPipeTile) te;
                TileEntity adj = world.getTileEntity(pos.offset(targetSide));
                boolean machineFace = !pipe.isDisconnected(targetSide)
                        && adj != null && !adj.isInvalid() && !(adj instanceof FluidPipeTile)
                        && adj.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, targetSide.getOpposite());
                if (machineFace) {
                    boolean extractOnly = pipe.toggleExtractFace(targetSide);
                    if (!isElectricWrench(held) && held.isItemStackDamageable()) held.damageItem(1, player);
                    world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.5F, extractOnly ? 1.35F : 1.0F);
                    player.sendStatusMessage(new TextComponentTranslation(
                            extractOnly ? "cropmanager.fluid_pipe_mode_extract" : "cropmanager.fluid_pipe_mode_inout",
                            new TextComponentTranslation("cropmanager.face_" + targetSide.getName())), true);
                } else {
                    boolean disconnected = pipe.toggleDisconnected(targetSide);
                    if (adj instanceof FluidPipeTile) {
                        ((FluidPipeTile) adj).setDisconnected(targetSide.getOpposite(), disconnected);
                    }
                    if (!isElectricWrench(held) && held.isItemStackDamageable()) held.damageItem(1, player);
                    world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.5F, disconnected ? 0.8F : 1.2F);
                    player.sendStatusMessage(new TextComponentTranslation(
                            disconnected ? "cropmanager.fluid_pipe_disconnected" : "cropmanager.fluid_pipe_connected",
                            new TextComponentTranslation("cropmanager.face_" + targetSide.getName())), true);
                }
            }
            return true;
        }

        if (kind == Kind.ROUTER) {
            if (!world.isRemote && te instanceof FluidPipeTile) {
                player.openGui(CropManager.instance, FluidPipeTile.ROUTER_GUI, world, pos.getX(), pos.getY(), pos.getZ());
            }
            return true;
        }

        if (kind == Kind.RESTRICTOR) {
            if (world.isRemote) return true;
            if (!player.canPlayerEdit(pos, facing, held) || !(te instanceof FluidPipeTile)) return false;
            FluidPipeTile valve = (FluidPipeTile) te;
            valve.valveInverted = !valve.valveInverted;
            boolean open = valve.isOpen();
            valve.syncClient();
            world.setBlockState(pos, state.withProperty(POWERED, open), 3);
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.5F, valve.valveInverted ? 0.9F : 1.1F);
            player.sendStatusMessage(new TextComponentTranslation(
                    valve.valveInverted ? "cropmanager.fluid_pipe_valve_inverted" : "cropmanager.fluid_pipe_valve_normal"), true);
            return true;
        }

        if (kind == Kind.CHECK) {
            if (world.isRemote) return true;
            if (!player.canPlayerEdit(pos, facing, held)) return false;
            EnumFacing current = state.getValue(FACING);
            EnumFacing next = player.isSneaking()
                    ? facing
                    : EnumFacing.byIndex((current.getIndex() + 1) % 6);
            if (next == current) next = EnumFacing.byIndex((current.getIndex() + 1) % 6);
            world.setBlockState(pos, state.withProperty(FACING, next), 3);
            if (te instanceof FluidPipeTile) {
                ((FluidPipeTile) te).outputSide = next;
                ((FluidPipeTile) te).syncClient();
            }
            world.playSound(null, pos, SoundEvents.BLOCK_DISPENSER_DISPENSE, SoundCategory.BLOCKS, 0.5F, 1.2F);
            player.sendStatusMessage(new TextComponentTranslation("cropmanager.fluid_pipe_check_facing",
                    new TextComponentTranslation("cropmanager.face_" + next.getName())), true);
            return true;
        }
        return false;
    }

    static EnumFacing targetFaceForWrench(EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hitY < 0.25F) return EnumFacing.DOWN;
        if (hitY > 0.75F) return EnumFacing.UP;
        if (hitZ < 0.25F) return EnumFacing.NORTH;
        if (hitZ > 0.75F) return EnumFacing.SOUTH;
        if (hitX < 0.25F) return EnumFacing.WEST;
        if (hitX > 0.75F) return EnumFacing.EAST;
        return facing;
    }

    static boolean isWrench(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ItemStack wrench = ic2.api.item.IC2Items.getItem("wrench");
        if (wrench == null || wrench.isEmpty()) wrench = ic2.api.item.IC2Items.getItem("tool", "wrench");
        if ((wrench != null && !wrench.isEmpty() && stack.getItem() == wrench.getItem()) || isElectricWrench(stack)) {
            return true;
        }
        if (stack.getItem().getToolClasses(stack).contains("wrench")) return true;
        net.minecraft.util.ResourceLocation reg = stack.getItem().getRegistryName();
        if (reg != null) {
            String path = reg.getPath().toLowerCase(Locale.ROOT);
            return path.contains("wrench") || path.contains("omniwand");
        }
        return false;
    }

    static boolean isElectricWrench(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ItemStack electric = ic2.api.item.IC2Items.getItem("electric_wrench");
        if (electric == null || electric.isEmpty()) electric = ic2.api.item.IC2Items.getItem("tool", "electric_wrench");
        return electric != null && !electric.isEmpty() && stack.getItem() == electric.getItem();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format(tipKey));
    }
}
