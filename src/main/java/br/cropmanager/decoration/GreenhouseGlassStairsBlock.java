package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Cutout sloped greenhouse glass stairs for pitched greenhouse roofs across all four variants. */
public final class GreenhouseGlassStairsBlock extends BlockStairs {
    private final GreenhouseGlassBlock parentGlass;
    private final GreenhouseGlassBlock.Variant variant;

    public GreenhouseGlassStairsBlock(GreenhouseGlassBlock parentGlass) {
        super(parentGlass.getDefaultState());
        this.parentGlass = parentGlass;
        this.variant = parentGlass.variant();
        String name = variant.stairsRegistryName();
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB);
        setHardness(variant.hardness);
        setResistance(variant.resistance);
        setSoundType(SoundType.GLASS);
        setLightOpacity(0);
        this.useNeighborBrightness = true;
        if (variant.lightLevel > 0.0F) {
            setLightLevel(variant.lightLevel);
        }
        setTickRandomly(true);
    }

    public GreenhouseGlassBlock parentGlass() {
        return parentGlass;
    }

    public GreenhouseGlassBlock.Variant variant() {
        return variant;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @Override
    public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) {
        return false;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        if (worldIn instanceof World) {
            World w = (World) worldIn;
            for (EnumFacing horiz : EnumFacing.HORIZONTALS) {
                if (!w.isBlockLoaded(pos.offset(horiz), false)) {
                    return state.withProperty(SHAPE, EnumShape.STRAIGHT);
                }
            }
        }
        return super.getActualState(state, worldIn, pos);
    }

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        GreenhouseGlassBlock.boostCropBelow(world, pos, variant);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return variant == GreenhouseGlassBlock.Variant.STEEL_FRAMED ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.CUTOUT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess access, BlockPos pos, EnumFacing side) {
        BlockPos neighborPos = pos.offset(side);
        if (access instanceof World && !((World) access).isBlockLoaded(neighborPos, false)) {
            return true;
        }
        IBlockState neighbor = access.getBlockState(neighborPos);
        if (neighbor.getBlock() == parentGlass) {
            return false;
        }
        if (neighbor.getBlock() == this && side.getAxis().isHorizontal()) {
            IBlockState selfActual = getActualState(state, access, pos);
            if (selfActual.getValue(SHAPE) == EnumShape.STRAIGHT
                    && side.getAxis() != selfActual.getValue(FACING).getAxis()) {
                IBlockState neighborActual = getActualState(neighbor, access, neighborPos);
                if (selfActual.equals(neighborActual)) {
                    return false;
                }
            }
        }
        return super.shouldSideBeRendered(state, access, pos, side);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + variant.stairsRegistryName() + "_help"));
    }
}
