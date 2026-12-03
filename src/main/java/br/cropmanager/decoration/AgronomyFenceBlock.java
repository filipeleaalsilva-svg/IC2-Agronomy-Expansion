package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.BlockFence;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Connected agricultural and industrial fence with chunk-safe neighbor checks. */
public final class AgronomyFenceBlock extends BlockFence {
    public AgronomyFenceBlock(
            String name, Material material, MapColor mapColor, SoundType sound, float hardness, float resistance) {
        super(material, mapColor);
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
        if (material == Material.IRON) {
            setHarvestLevel("pickaxe", 0);
        } else if (material == Material.WOOD) {
            setHarvestLevel("axe", 0);
        }
    }

    @Override
    public boolean canConnectTo(IBlockAccess worldIn, BlockPos pos, EnumFacing facing) {
        if (worldIn instanceof World && !((World) worldIn).isBlockLoaded(pos, false)) {
            return false;
        }
        return super.canConnectTo(worldIn, pos, facing);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + getRegistryName().getPath() + "_help"));
    }
}
