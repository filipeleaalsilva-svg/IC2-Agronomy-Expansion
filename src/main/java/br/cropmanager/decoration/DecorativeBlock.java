package br.cropmanager.decoration;

import br.cropmanager.CropManager;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.util.math.AxisAlignedBB;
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
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Decorative agricultural and greenhouse building blocks. */
public final class DecorativeBlock extends Block {
    public enum Kind {
        GREENHOUSE_FRAME("greenhouse_frame", Material.IRON, SoundType.METAL, 2.0F, 0.0F, true, false),
        TIMBER_GREENHOUSE_FRAME("timber_greenhouse_frame", Material.WOOD, SoundType.WOOD, 1.5F, 0.0F, true, false),
        REINFORCED_GREENHOUSE_FRAME("reinforced_greenhouse_frame", Material.IRON, SoundType.METAL, 3.0F, 0.0F, true, false),
        GARDEN_TRELLIS("garden_trellis", Material.WOOD, SoundType.WOOD, 0.6F, 0.0F, true, false),
        RAISED_PLANTER_BED("raised_planter_bed", Material.GROUND, SoundType.WOOD, 1.2F, 0.0F, false, true),
        STEEL_GIRDER("steel_girder", Material.IRON, SoundType.METAL, 3.0F, 0.0F, true, false),
        INDUSTRIAL_FACTORY_BASE("industrial_factory_base", Material.IRON, SoundType.METAL, 3.0F, 0.0F, false, false),
        TIMBER_STEEL_GIRDER("timber_steel_girder", Material.IRON, SoundType.METAL, 3.0F, 0.0F, true, false);

        final String registryName;
        final Material material;
        final SoundType sound;
        final float hardness;
        final float lightLevel;
        final boolean cutout;
        final boolean sustainsPlants;

        Kind(
                String registryName,
                Material material,
                SoundType sound,
                float hardness,
                float lightLevel,
                boolean cutout,
                boolean sustainsPlants) {
            this.registryName = registryName;
            this.material = material;
            this.sound = sound;
            this.hardness = hardness;
            this.lightLevel = lightLevel;
            this.cutout = cutout;
            this.sustainsPlants = sustainsPlants;
        }
    }

    private final Kind kind;

    public DecorativeBlock(Kind kind) {
        super(kind.material);
        this.kind = kind;
        setRegistryName(CropManager.ID, kind.registryName);
        setTranslationKey("cropmanager." + kind.registryName);
        setCreativeTab(CropManager.TAB);
        setHardness(kind.hardness);
        setResistance(kind == Kind.REINFORCED_GREENHOUSE_FRAME ? 60.0F : 5.0F);
        setSoundType(kind.sound);
        if (kind.material == Material.IRON) {
            setHarvestLevel("pickaxe", 0);
        } else if (kind.material == Material.WOOD) {
            setHarvestLevel("axe", 0);
        } else if (kind.material == Material.GROUND) {
            setHarvestLevel("shovel", 0);
        }
        if (kind.lightLevel > 0.0F) setLightLevel(kind.lightLevel);
        this.fullBlock = !kind.cutout;
        this.lightOpacity = kind.cutout ? 0 : 255;
    }

    /** Vertical lattice column footprint: 8x16x8 pixels centred in the block (matches the block model). */
    private static final AxisAlignedBB GIRDER_BOUNDS = new AxisAlignedBB(0.25D, 0.0D, 0.25D, 0.75D, 1.0D, 0.75D);

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return (kind == Kind.STEEL_GIRDER || kind == Kind.TIMBER_STEEL_GIRDER) ? GIRDER_BOUNDS : FULL_BLOCK_AABB;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return (kind == Kind.STEEL_GIRDER || kind == Kind.TIMBER_STEEL_GIRDER)
                ? BlockFaceShape.UNDEFINED
                : super.getBlockFaceShape(world, state, pos, face);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return kind == null || !kind.cutout;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return kind == null || !kind.cutout;
    }

    @Override
    public boolean canSustainPlant(
            IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction, IPlantable plantable) {
        if (kind == null || !kind.sustainsPlants || direction != EnumFacing.UP || plantable == null) {
            return false;
        }
        EnumPlantType type = plantable.getPlantType(world, pos.up());
        return type == EnumPlantType.Plains || type == EnumPlantType.Crop || type == EnumPlantType.Cave;
    }

    @Override
    public boolean isFertile(World world, BlockPos pos) {
        return (kind != null && kind.sustainsPlants) || super.isFertile(world, pos);
    }

    public static boolean isGreenhouseFrame(@Nullable Block block) {
        if (!(block instanceof DecorativeBlock)) return false;
        Kind k = ((DecorativeBlock) block).kind;
        return k == Kind.GREENHOUSE_FRAME || k == Kind.TIMBER_GREENHOUSE_FRAME || k == Kind.REINFORCED_GREENHOUSE_FRAME;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess access, BlockPos pos, EnumFacing side) {
        if (isGreenhouseFrame(this) && access.getBlockState(pos.offset(side)).getBlock() == this) {
            return false;
        }
        return super.shouldSideBeRendered(state, access, pos, side);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return kind.cutout ? BlockRenderLayer.CUTOUT : BlockRenderLayer.SOLID;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.format("cropmanager." + kind.registryName + "_help"));
    }
}
