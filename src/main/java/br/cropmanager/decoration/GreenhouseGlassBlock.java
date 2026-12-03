package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import br.cropmanager.ManagerConfig;
import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.core.crop.TileEntityCrop;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Cutout greenhouse pane that gives one directly adjacent IC2 crop a small growth boost. */
public class GreenhouseGlassBlock extends Block {
    public enum Variant {
        STANDARD("greenhouse_glass", 0.5F, 2.0F, 0.0F, true),
        TIMBER("timber_greenhouse_glass", 0.6F, 3.0F, 0.0F, true),
        LUMINOUS("luminous_greenhouse_glass", 0.6F, 3.0F, 1.0F, false),
        REINFORCED("reinforced_greenhouse_glass", 3.0F, 60.0F, 0.0F, true),
        STEEL_FRAMED("steel_framed_greenhouse_glass", 3.0F, 30.0F, 0.0F, true);

        public final String registryName;
        public final float hardness;
        public final float resistance;
        public final float lightLevel;
        public final boolean requiresLightAbove;

        Variant(String registryName, float hardness, float resistance, float lightLevel, boolean requiresLightAbove) {
            this.registryName = registryName;
            this.hardness = hardness;
            this.resistance = resistance;
            this.lightLevel = lightLevel;
            this.requiresLightAbove = requiresLightAbove;
        }

        public String paneRegistryName() {
            return registryName + "_pane";
        }

        public String stairsRegistryName() {
            return registryName + "_stairs";
        }
    }

    private final Variant variant;

    public GreenhouseGlassBlock() {
        this(Variant.STANDARD);
    }

    public GreenhouseGlassBlock(Variant variant) {
        super(Material.GLASS);
        this.variant = variant;
        setRegistryName(CropManager.ID, variant.registryName);
        setTranslationKey("cropmanager." + variant.registryName);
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

    public Variant variant() {
        return variant;
    }

    public static boolean isGreenhouseGlass(@Nullable Block block) {
        return block instanceof GreenhouseGlassBlock || block instanceof GreenhouseGlassStairsBlock;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess access, BlockPos pos, EnumFacing side) {
        if (access.getBlockState(pos.offset(side)).getBlock() == this) return false;
        return super.shouldSideBeRendered(state, access, pos, side);
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        boostCropBelow(world, pos, variant);
    }

    static void boostCropBelow(World world, BlockPos pos, Variant variant) {
        if (world.isRemote || pos.getY() + 1 >= world.getHeight()) return;
        BlockPos cropPos = pos.down();
        if (cropPos.getY() < 0 || !world.isBlockLoaded(cropPos, false)) return;
        if (variant.requiresLightAbove && world.getLightFromNeighbors(pos.up()) < 9) return;

        TileEntity tile = world.getTileEntity(cropPos);
        if (!(tile instanceof TileEntityCrop)) return;
        TileEntityCrop crop = (TileEntityCrop) tile;
        CropCard card = crop.getCrop();
        if (card == null || card == Crops.weed || crop.getCurrentSize() >= card.getMaxSize()) return;

        int bonus = Math.max(0, ManagerConfig.greenhouseGrowthBonus);
        if (bonus == 0) return;
        long next = (long) Math.max(0, crop.getGrowthPoints()) + bonus;
        crop.setGrowthPoints((int) Math.min(Integer.MAX_VALUE, next));
        crop.dirty = true;
        world.markChunkDirty(cropPos, crop);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + variant.registryName + "_help"));
    }
}
