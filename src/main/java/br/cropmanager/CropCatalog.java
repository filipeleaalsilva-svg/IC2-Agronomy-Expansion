package br.cropmanager;

import br.cropmanager.decoration.GreenhouseWallBlock;
import br.cropmanager.decoration.GreenhouseGlassStairsBlock;
import br.cropmanager.decoration.GreenhouseGlassPaneBlock;
import br.cropmanager.decoration.GreenhouseGlassBlock;
import br.cropmanager.decoration.GreenhouseCatwalkBlock;
import br.cropmanager.decoration.FarmLanternBlock;
import br.cropmanager.decoration.DecorativeBlock;
import br.cropmanager.decoration.AgronomyFenceGateBlock;
import br.cropmanager.decoration.AgronomyFenceBlock;
import br.cropmanager.crop.BaseCropCard;
import br.cropmanager.crop.CropRegistry;
import ic2.api.crops.CropCard;
import ic2.api.crops.ICropSeed;
import ic2.core.item.ItemCropSeed;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class CropCatalog {
    public enum Group { MACHINES, PIPES, STRUCTURES, UPGRADES, TOOLS, SUPPLIES, SEEDS }

    private CropCatalog() {}

    public static CropCard species(ItemStack stack) {
        if (!ManagerConfig.enableCustomCrops || !(stack.getItem() instanceof ICropSeed)) return null;
        CropCard card = ((ICropSeed) stack.getItem()).getCropFromStack(stack);
        return card instanceof BaseCropCard && CropRegistry.available().contains(card) ? card : null;
    }

    public static List<ItemStack> seedBags() {
        List<ItemStack> bags = new ArrayList<>();
        if (ManagerConfig.enableCustomCrops) {
            CropRegistry.available().stream().sorted(Comparator
                    .comparingInt((BaseCropCard card) -> card.getProperties().getTier())
                    .thenComparing(card -> I18n.format(card.getUnlocalizedName())))
                    .forEach(card -> bags.add(ItemCropSeed.generateItemStackFromValues(card, 1, 1, 1, 4)));
        }
        return bags;
    }

    public static Group group(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ICropSeed) return Group.SEEDS;
        if (item instanceof ItemBlock) {
            Block block = ((ItemBlock) item).getBlock();
            if (block instanceof FluidPipeBlock || block == CropManager.THERMAL_PIPE
                    || block == CropManager.SURFACE_REDSTONE_WIRE || block == CropManager.HYBRID_FIBER_CABLE) return Group.PIPES;
            if (block instanceof GreenhouseGlassBlock || block instanceof GreenhouseGlassPaneBlock
                    || block instanceof GreenhouseGlassStairsBlock || block instanceof DecorativeBlock
                    || block instanceof GreenhouseWallBlock || block instanceof AgronomyFenceBlock
                    || block instanceof AgronomyFenceGateBlock || block instanceof GreenhouseCatwalkBlock
                    || block instanceof FarmLanternBlock) return Group.STRUCTURES;
            return Group.MACHINES;
        }
        if (item instanceof MonitorUpgradeItem || item == CropManager.WIRELESS_EU
                || item == CropManager.RESERVOIR_CAPACITY || item == CropManager.RESERVOIR_RESERVE
                || item == CropManager.RESERVOIR_PUMP) return Group.UPGRADES;
        if (item == CropManager.PROBE || item == CropManager.AGRICULTURAL_MANUAL
                || item == CropManager.CROSSING_TOOL || item == CropManager.UPGRADE_LINKER
                || item == CropManager.PORTABLE_DATABASE) return Group.TOOLS;
        return item == CropManager.WEED_SEED ? Group.SEEDS : Group.SUPPLIES;
    }
}
