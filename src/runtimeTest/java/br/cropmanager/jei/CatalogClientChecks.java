package br.cropmanager.jei;

import br.cropmanager.CropCatalog;
import br.cropmanager.CropManager;
import br.cropmanager.ManagerConfig;
import java.io.File;
import ic2.api.crops.CropCard;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mezz.jei.Internal;
import mezz.jei.api.IRecipeRegistry;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = "cropmanager_crossing_checks", value = Side.CLIENT)
public final class CatalogClientChecks {
    private static int stage;
    private static volatile boolean placed;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("cropmanager.catalogQa") || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (stage == 0 && mc.currentScreen instanceof GuiMainMenu) {
            stage++;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.gameSettings.renderDistanceChunks = 3;
            mc.launchIntegratedServer("catalog-test", "Catalog Test",
                    new WorldSettings(1, GameType.CREATIVE, false, false, WorldType.FLAT));
            return;
        }
        if (mc.player == null || mc.world == null) return;
        if (stage == 1 && Internal.getRuntime() != null) {
            stage++;
            verifyCatalog();
            mc.displayGuiScreen(null);
            mc.gameSettings.hideGUI = true;
            mc.getIntegratedServer().addScheduledTask(() -> {
                net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(0);
                for (int i = 0; i < 6; i++) {
                    world.setBlockState(new BlockPos(i, 4, 0), CropManager.MANUAL_COMPOSTER.getStateFromMeta(i));
                }
                world.setWorldTime(6000);
                EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayers().get(0);
                player.capabilities.isFlying = true;
                player.sendPlayerAbilities();
                player.connection.setPlayerLocation(3, 5.6, 5.5, 180, 27);
                placed = true;
            });
        }
        if (!placed) return;
        if (++stage == 90) {
            screenshot(mc, "composters.png");
            mc.gameSettings.hideGUI = false;
            InventoryBasic display = new InventoryBasic("Crop Manager", true, 27);
            int slot = 0;
            for (Item item : new Item[]{CropManager.ORGANIC_COMPOST, CropManager.MUTAGENIC_POWDER,
                    CropManager.CATALYTIC_FERTILIZER, CropManager.BIO_FIBER, CropManager.NITRO_ESSENCE,
                    CropManager.PROBE, CropManager.WEED_SEED, CropManager.UPGRADE_LINKER,
                    CropManager.AGRICULTURAL_MANUAL, Item.getItemFromBlock(CropManager.MANUAL_COMPOSTER)}) {
                display.setInventorySlotContents(slot++, new ItemStack(item));
            }
            mc.displayGuiScreen(new GuiChest(mc.player.inventory, display));
        } else if (stage == 110) {
            screenshot(mc, "inventory.png");
            mc.shutdown();
        }
    }

    private static void screenshot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(new File("."), name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }

    private static void verifyCatalog() {
        NonNullList<ItemStack> creative = NonNullList.create();
        CropManager.TAB.displayAllRelevantItems(creative);
        Set<CropCard> cards = new HashSet<>();
        int lastGroup = -1, lastTier = -1;
        String lastName = "";
        for (ItemStack stack : creative) {
            int group = CropCatalog.group(stack).ordinal();
            check(group >= lastGroup, "Creative group order");
            lastGroup = group;
            CropCard card = CropCatalog.species(stack);
            if (card == null) continue;
            int tier = card.getProperties().getTier();
            String name = net.minecraft.client.resources.I18n.format(card.getUnlocalizedName());
            check(cards.add(card) && (tier > lastTier || tier == lastTier && name.compareTo(lastName) >= 0),
                    "Creative seed order");
            lastName = name;
            check(stack.getTooltip(null, ITooltipFlag.TooltipFlags.NORMAL).contains(
                    net.minecraft.client.resources.I18n.format("cropmanager.seed_tier", tier)), "Seed tooltip " + card.getId());
            lastTier = tier;
        }
        check(cards.size() == (ManagerConfig.enableCustomCrops ? 16 : 0), "Creative species count");
        IRecipeRegistry recipes = Internal.getRuntime().getRecipeRegistry();
        IRecipeCategory<CropRecipeWrapper> category = recipes.getRecipeCategory(CropRecipeCategory.UID);
        check((category != null) == ManagerConfig.enableCustomCrops, "Crop category configuration");
        Set<CropCard> found = new HashSet<>();
        for (Object result : Internal.getIngredientFilter().getFilteredIngredients("@cropmanager")) {
            if (result instanceof ItemStack) check(CropCatalog.species((ItemStack) result) == null, "Duplicate vanilla bag");
            if (!(result instanceof CatalogSeed)) continue;
            CatalogSeed seed = (CatalogSeed) result;
            check(found.add(seed.card), "Duplicate seed " + seed.card.getId());
            for (IFocus.Mode mode : new IFocus.Mode[]{IFocus.Mode.INPUT, IFocus.Mode.OUTPUT}) {
                IFocus<CatalogSeed> focus = recipes.createFocus(mode, seed);
                IFocus<?> bagFocus = new CatalogSeed.Helper().translateFocus(focus, recipes::createFocus);
                List<CropRecipeWrapper> pages = recipes.getRecipeWrappers(category, bagFocus);
                check(pages.size() == 1 && pages.get(0).card == seed.card, "Recipe lookup " + seed.card.getId());
                Minecraft.getMinecraft().displayGuiScreen(null);
                Internal.getRuntime().getRecipesGui().show(focus);
                check(Minecraft.getMinecraft().currentScreen == Internal.getRuntime().getRecipesGui(),
                        "Open recipe GUI " + seed.card.getId());
            }
        }
        check(cards.equals(found), "@cropmanager species count " + found.size());
        CropManager.log.info("CATALOG_CLIENT_PASSED count={}", found.size());
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
