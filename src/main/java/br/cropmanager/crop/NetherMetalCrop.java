package br.cropmanager.crop;

import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Optional Tinkers' Construct crop with a netherrack bed and native metal nugget yield. */
public final class NetherMetalCrop extends HeatedMetalCrop {
    private final String metal;

    NetherMetalCrop(String id, String metal) {
        super(id, metal, () -> tinkersStack("nugget" + metal));
        this.metal = metal;
    }

    public ItemStack ingot() { return tinkersStack("ingot" + metal); }

    boolean available() { return !ingot().isEmpty() && !previewGain().isEmpty(); }

    private static ItemStack tinkersStack(String ore) {
        for (ItemStack stack : OreDictionary.getOres(ore, false)) {
            if (!stack.isEmpty() && stack.getItem().getRegistryName() != null
                    && "tconstruct".equals(stack.getItem().getRegistryName().getNamespace())) {
                ItemStack result = stack.copy();
                result.setCount(1);
                return result;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasFarmlandBed(World world, BlockPos crop) {
        BlockPos soil = crop.down();
        BlockPos base = soil.down();
        return world != null && base.getY() >= 0 && world.isBlockLoaded(base, false)
                && world.isBlockLoaded(soil, false) && world.getBlockState(soil).getBlock() == Blocks.FARMLAND
                && world.getBlockState(base).getBlock() == Blocks.NETHERRACK;
    }

    @Override protected boolean hasSubstrate(World world, BlockPos crop) {
        return hasFarmlandBed(world, crop);
    }
}
