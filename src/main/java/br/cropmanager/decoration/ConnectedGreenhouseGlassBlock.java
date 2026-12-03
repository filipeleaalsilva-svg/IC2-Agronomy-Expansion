package br.cropmanager.decoration;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Steel-framed greenhouse glass: translucent glass whose thin steel frame is drawn only on edges that
 * do not touch another block of the same type, so adjacent panes merge into one continuous window.
 */
public final class ConnectedGreenhouseGlassBlock extends GreenhouseGlassBlock {
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool DOWN = PropertyBool.create("down");

    public ConnectedGreenhouseGlassBlock() {
        super(Variant.STEEL_FRAMED);
        setDefaultState(blockState.getBaseState()
                .withProperty(NORTH, false).withProperty(EAST, false).withProperty(SOUTH, false)
                .withProperty(WEST, false).withProperty(UP, false).withProperty(DOWN, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[] {NORTH, EAST, SOUTH, WEST, UP, DOWN});
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state
                .withProperty(NORTH, connects(world, pos, EnumFacing.NORTH))
                .withProperty(EAST, connects(world, pos, EnumFacing.EAST))
                .withProperty(SOUTH, connects(world, pos, EnumFacing.SOUTH))
                .withProperty(WEST, connects(world, pos, EnumFacing.WEST))
                .withProperty(UP, connects(world, pos, EnumFacing.UP))
                .withProperty(DOWN, connects(world, pos, EnumFacing.DOWN));
    }

    private boolean connects(IBlockAccess world, BlockPos pos, EnumFacing side) {
        return world.getBlockState(pos.offset(side)).getBlock() == this;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }
}
