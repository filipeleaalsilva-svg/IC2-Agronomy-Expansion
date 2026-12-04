package br.cropmanager.crop;

import br.cropmanager.CropManager;
import br.cropmanager.ManagerConfig;
import ic2.api.crops.CropCard;
import ic2.api.crops.CropProperties;
import ic2.api.crops.Crops;
import ic2.api.item.IC2Items;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** Registers Crop Manager's custom IC2 crops (Agricultural Support + Catalyzed species). */
public final class CropRegistry {
    public static final BaseCropCard GRINBLOOM = new BaseCropCard(
            "grinbloom",
            new CropProperties(4, 2, 0, 3, 1, 2),
            new String[] {"Toxic", "Green", "Weed"},
            () -> safeIc2("crop_res", "grin_powder", new ItemStack(Items.SPIDER_EYE)),
            false
    );

    public static final BaseCropCard BIOREED = new BaseCropCard(
            "bioreed",
            new CropProperties(3, 1, 2, 0, 1, 1),
            new String[] {"Reed", "Green", "Leaves"},
            () -> new ItemStack(CropManager.BIO_FIBER, 2),
            false
    );

    public static final BaseCropCard NITROBULB = new BaseCropCard(
            "nitrobulb",
            new CropProperties(4, 3, 2, 0, 1, 0),
            new String[] {"Root", "Food", "Nutrient"},
            () -> new ItemStack(CropManager.NITRO_ESSENCE, 1),
            false
    );

    public static final BaseCropCard LAZULI_BLOOM = new BaseCropCard(
            "lazuli_bloom",
            new CropProperties(5, 3, 0, 2, 3, 0),
            new String[] {"Blue", "Crystal", "Catalyzed"},
            () -> safeIc2("dust", "small_lapis", new ItemStack(Items.DYE, 1, 4)),
            true
    );

    public static final BaseCropCard IRID_MOSS = new BaseCropCard(
            "irid_moss",
            new CropProperties(8, 3, 0, 3, 2, 0),
            new String[] {"Metal", "Rare", "Catalyzed"},
            () -> safeIc2("misc_resource", "iridium_shard", new ItemStack(Items.DIAMOND)),
            true
    );

    public static final RadbloomCropCard RADBLOOM = new RadbloomCropCard(
            () -> safeIc2("nuclear", "small_uranium_238", new ItemStack(Items.SLIME_BALL))
    );

    public static final BaseCropCard GLOWBLOOM = new BaseCropCard(
            "glowbloom",
            new CropProperties(4, 2, 0, 1, 4, 0),
            new String[] {"Light", "Yellow", "Glowing"},
            () -> new ItemStack(Items.GLOWSTONE_DUST, 1),
            false,
            12
    );

    public static final BaseCropCard QUARTZREED = new BaseCropCard(
            "quartzreed",
            new CropProperties(5, 2, 0, 2, 2, 0),
            new String[] {"Crystal", "White", "Catalyzed"},
            () -> new ItemStack(Items.QUARTZ, 1),
            true
    );

    public static final BaseCropCard LITHIVINE = new BaseCropCard(
            "lithivine",
            new CropProperties(6, 3, 0, 2, 2, 0),
            new String[] {"Metal", "Lithium", "Catalyzed"},
            () -> safeIc2("dust", "small_lithium", new ItemStack(Items.REDSTONE)),
            true
    );

    public static final BaseCropCard SULFURBUD = new BaseCropCard(
            "sulfurbud",
            new CropProperties(4, 3, 0, 2, 2, 1),
            new String[] {"Sulfur", "Yellow", "Chemical"},
            () -> safeIc2("dust", "small_sulfur", new ItemStack(Items.GUNPOWDER)),
            false
    );

    public static final BaseCropCard RESINCANE = new BaseCropCard(
            "resincane",
            new CropProperties(4, 2, 0, 2, 1, 1),
            new String[] {"Resin", "Reed", "Sticky"},
            () -> safeIc2("misc_resource", "resin", new ItemStack(Items.SLIME_BALL)),
            false
    );

    public static final BaseCropCard CRYOLOTUS = new BaseCropCard(
            "cryolotus",
            new CropProperties(3, 1, 1, 0, 2, 1),
            new String[] {"Ice", "White", "Flower"},
            () -> new ItemStack(Items.SNOWBALL, 1),
            false
    );

    public static final BaseCropCard CUPRIC_MOSS = new BaseCropCard(
            "cupric_moss",
            new CropProperties(5, 2, 0, 2, 2, 0),
            new String[] {"Metal", "Copper", "Catalyzed"},
            () -> safeIc2("dust", "small_copper", new ItemStack(Items.GOLD_NUGGET)),
            true,
            crop -> crop.isBlockBelow("blockCopper")
    );

    public static final BaseCropCard STANNUM_HERB = new BaseCropCard(
            "stannum_herb",
            new CropProperties(5, 2, 0, 2, 2, 0),
            new String[] {"Metal", "Tin", "Catalyzed"},
            () -> safeIc2("dust", "small_tin", new ItemStack(Items.IRON_NUGGET)),
            true,
            crop -> crop.isBlockBelow("blockTin")
    );

    public static final BaseCropCard VOLTREED = new BaseCropCard(
            "voltreed",
            new CropProperties(6, 3, 0, 2, 3, 0),
            new String[] {"Redstone", "Signal", "Catalyzed"},
            () -> new ItemStack(Items.REDSTONE, 1),
            true,
            crop -> crop.isBlockBelow(Blocks.REDSTONE_BLOCK) || crop.isBlockBelow("blockRedstone")
    );

    public static final BaseCropCard WEED_CROP = new BaseCropCard(
            "weed_crop",
            new CropProperties(1, 0, 1, 1, 1, 2),
            new String[] {"Weed", "Green", "Compost"},
            () -> {
                ItemStack stack = safeIc2("crop_res", "weed", new ItemStack(CropManager.WEED_SEED)).copy();
                stack.setCount(2);
                return stack;
            },
            false
    );

    public static final OsmiumCrop OSMIUM = new OsmiumCrop();
    public static final StarmetalCrop STARMETAL = new StarmetalCrop();

    public static final NetherMetalCrop ARDITE = new NetherMetalCrop("ardite", "Ardite");
    public static final NetherMetalCrop COBALT = new NetherMetalCrop("cobalt", "Cobalt");

    public static final List<BaseCropCard> ALL = Collections.unmodifiableList(
            Arrays.asList(GRINBLOOM, BIOREED, NITROBULB, LAZULI_BLOOM, IRID_MOSS, RADBLOOM,
                    GLOWBLOOM, QUARTZREED, LITHIVINE, SULFURBUD,
                    RESINCANE, CRYOLOTUS, CUPRIC_MOSS, STANNUM_HERB, VOLTREED, WEED_CROP, OSMIUM, STARMETAL, ARDITE, COBALT)
    );

    private CropRegistry() {}

    public static List<BaseCropCard> available() {
        List<BaseCropCard> crops = new java.util.ArrayList<>(ALL);
        if (!OsmiumCrop.available()) crops.remove(OSMIUM);
        if (!StarmetalCrop.available()) crops.remove(STARMETAL);
        if (!ARDITE.available()) crops.remove(ARDITE);
        if (!COBALT.available()) crops.remove(COBALT);
        return Collections.unmodifiableList(crops);
    }

    public static void registerAll() {
        if (!ManagerConfig.enableCustomCrops || Crops.instance == null) return;
        for (CropCard card : available()) {
            Crops.instance.registerCrop(card);
        }
        if (OsmiumCrop.available()) {
            for (ItemStack stack : net.minecraftforge.oredict.OreDictionary.getOres("ingotOsmium")) {
                Crops.instance.registerBaseSeed(stack, OSMIUM, 1, 1, 1, 1);
            }
        }
        for (NetherMetalCrop card : Arrays.asList(ARDITE, COBALT)) {
            if (card.available()) Crops.instance.registerBaseSeed(card.ingot(), card, 1, 1, 1, 1);
        }
        ItemStack starmetal = StarmetalCrop.ingot();
        if (!starmetal.isEmpty()) Crops.instance.registerBaseSeed(starmetal, STARMETAL, 1, 1, 1, 1);
        // Allow planting Bioreed directly from Bio-Fiber and Domesticated Weed from Weed Seed.
        Crops.instance.registerBaseSeed(new ItemStack(CropManager.BIO_FIBER), BIOREED, 1, 1, 1, 1);
        Crops.instance.registerBaseSeed(new ItemStack(CropManager.WEED_SEED), WEED_CROP, 1, 1, 1, 1);
    }

    private static ItemStack safeIc2(String name, String variant, ItemStack fallback) {
        ItemStack stack = IC2Items.getItem(name, variant);
        return stack == null || stack.isEmpty() ? fallback : stack;
    }
}
