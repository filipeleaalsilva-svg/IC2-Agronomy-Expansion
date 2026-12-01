package br.cropmanager.jei;

import br.cropmanager.CropManager;
import br.cropmanager.CropCatalog;
import ic2.api.crops.CropCard;
import java.util.List;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IIngredientType;
import mezz.jei.plugins.vanilla.ingredients.item.ItemStackRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;

/** HEI indexes mod searches by ingredient owner. The displayed and given stack is still the IC2 bag. */
final class CatalogSeed {
    static final IIngredientType<CatalogSeed> TYPE = () -> CatalogSeed.class;
    final ItemStack bag;
    final CropCard card;

    CatalogSeed(ItemStack bag) {
        this.bag = bag;
        this.card = CropCatalog.species(bag);
    }

    static final class Helper implements IIngredientHelper<CatalogSeed> {
        @Override public CatalogSeed getMatch(Iterable<CatalogSeed> entries, CatalogSeed seed) {
            for (CatalogSeed entry : entries) if (entry.card == seed.card) return entry;
            return null;
        }
        @Override public String getDisplayName(CatalogSeed seed) { return seed.bag.getDisplayName(); }
        @Override public String getUniqueId(CatalogSeed seed) { return CropManager.ID + ":seed/" + seed.card.getId(); }
        @Override public String getWildcardId(CatalogSeed seed) { return getUniqueId(seed); }
        @Override public String getModId(CatalogSeed seed) { return CropManager.ID; }
        @Override public String getDisplayModId(CatalogSeed seed) { return "ic2"; }
        @Override public String getResourceId(CatalogSeed seed) { return seed.bag.getItem().getRegistryName().toString(); }
        @Override public ItemStack getCheatItemStack(CatalogSeed seed) { return seed.bag.copy(); }
        @Override public CatalogSeed copyIngredient(CatalogSeed seed) { return new CatalogSeed(seed.bag.copy()); }
        @Override public String getErrorInfo(CatalogSeed seed) { return seed == null ? "null seed" : seed.bag.toString(); }
        @Override public IFocus<?> translateFocus(IFocus<CatalogSeed> focus, IFocusFactory factory) {
            return factory.createFocus(focus.getMode(), focus.getValue().bag);
        }
    }

    static final class Renderer implements IIngredientRenderer<CatalogSeed> {
        private final ItemStackRenderer items = new ItemStackRenderer();
        @Override public void render(Minecraft mc, int x, int y, CatalogSeed seed) {
            items.render(mc, x, y, seed.bag);
        }
        @Override public List<String> getTooltip(Minecraft mc, CatalogSeed seed, ITooltipFlag flag) {
            return items.getTooltip(mc, seed.bag, flag);
        }
    }
}
