package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPane;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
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

/** Connected cutout greenhouse glass pane for walls and partitions across all four Greenhouse Glass variants. */
public final class GreenhouseGlassPaneBlock extends BlockPane {
    private final GreenhouseGlassBlock.Variant variant;

    public GreenhouseGlassPaneBlock(GreenhouseGlassBlock.Variant variant) {
        super(Material.GLASS, true);
        this.variant = variant;
        String name = variant.paneRegistryName();
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB);
        setHardness(variant.hardness);
        setResistance(variant.resistance);
        setSoundType(SoundType.GLASS);
        setLightOpacity(0);
        if (variant.lightLevel > 0.0F) {
            setLightLevel(variant.lightLevel);
        }
        setTickRandomly(true);
    }

    public GreenhouseGlassBlock.Variant variant() {
        return variant;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @Override
    public boolean canPaneConnectTo(IBlockAccess world, BlockPos pos, EnumFacing dir) {
        BlockPos other = pos.offset(dir);
        if (world instanceof World && !((World) world).isBlockLoaded(other, false)) {
            return false;
        }
        IBlockState neighbor = world.getBlockState(other);
        Block block = neighbor.getBlock();
        if (GreenhouseGlassBlock.isGreenhouseGlass(block)
                || block instanceof GreenhouseGlassPaneBlock
                || block instanceof GreenhouseWallBlock
                || block == CropManager.STEEL_GIRDER
                || block == CropManager.TIMBER_STEEL_GIRDER
                || DecorativeBlock.isGreenhouseFrame(block)) {
            return true;
        }
        return super.canPaneConnectTo(world, pos, dir);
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
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + variant.paneRegistryName() + "_help"));
    }
}
