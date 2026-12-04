package br.cropmanager.crop;

import br.cropmanager.CropManager;
import ic2.api.crops.ICropTile;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

public final class OsmiumCrop extends HeatedMetalCrop {
    OsmiumCrop() {
        super("osmium", "Osmium", () -> new ItemStack(CropManager.OSMIUM_FRAGMENT));
    }

    public static boolean available() {
        return !OreDictionary.getOres("ingotOsmium").isEmpty()
                && !OreDictionary.getOres("blockOsmium").isEmpty();
    }

    public static ItemStack ingot() {
        if (!available()) return ItemStack.EMPTY;
        ItemStack result = OreDictionary.getOres("ingotOsmium").get(0).copy();
        result.setCount(1);
        return result;
    }

    @Override protected boolean hasSubstrate(World world, BlockPos crop) {
        if (world == null) return false;
        BlockPos substrate = crop.down(2);
        if (substrate.getY() < 0 || !world.isBlockLoaded(substrate, false)) return false;
        IBlockState state = world.getBlockState(substrate);
        ItemStack stack = new ItemStack(state.getBlock(), 1, state.getBlock().getMetaFromState(state));
        for (int ore : OreDictionary.getOreIDs(stack)) {
            if ("blockOsmium".equals(OreDictionary.getOreName(ore))) return true;
        }
        return false;
    }

    @Override public boolean canGrow(ICropTile crop) {
        return available() && super.canGrow(crop);
    }
}
