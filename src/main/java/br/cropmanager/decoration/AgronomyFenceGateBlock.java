package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockWall;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Treated wood-and-copper garden fence gate that also lowers into {@code IN_WALL} alignment
 * when placed beside {@link GreenhouseWallBlock} or vanilla walls.
 */
public final class AgronomyFenceGateBlock extends BlockFenceGate {
    public AgronomyFenceGateBlock(String name, SoundType sound, float hardness, float resistance) {
        super(BlockPlanks.EnumType.DARK_OAK);
        setRegistryName(CropManager.ID, name);
        setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
        setHarvestLevel("axe", 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        EnumFacing.Axis axis = state.getValue(FACING).getAxis();
        boolean inWall = (axis == EnumFacing.Axis.Z
                        && (isWall(worldIn, pos.west()) || isWall(worldIn, pos.east())))
                || (axis == EnumFacing.Axis.X
                        && (isWall(worldIn, pos.north()) || isWall(worldIn, pos.south())));
        return state.withProperty(IN_WALL, inWall);
    }

    private static boolean isWall(IBlockAccess worldIn, BlockPos neighbor) {
        if (worldIn instanceof World && !((World) worldIn).isBlockLoaded(neighbor, false)) {
            return false;
        }
        Block block = worldIn.getBlockState(neighbor).getBlock();
        return block instanceof GreenhouseWallBlock || block instanceof BlockWall;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + getRegistryName().getPath() + "_help"));
    }
}
