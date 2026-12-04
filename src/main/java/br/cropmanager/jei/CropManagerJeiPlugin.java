package br.cropmanager.jei;

import br.cropmanager.CropManager;
import br.cropmanager.CropCatalog;
import br.cropmanager.FluidPipeRouterGui;
import br.cropmanager.ManagerConfig;
import br.cropmanager.crop.BaseCropCard;
import br.cropmanager.crop.CropRegistry;
import ic2.api.crops.CropCard;
import ic2.api.crops.ICropSeed;
import ic2.api.item.IC2Items;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.ISubtypeRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IGhostIngredientHandler;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

/** Optional HEI/JEI plugin: separates IC2 Seed Bags by species and displays Crop Manager crop drops/requirements. */
@JEIPlugin
public final class CropManagerJeiPlugin implements IModPlugin {
    @Override
    public void registerItemSubtypes(ISubtypeRegistry registry) {
        ItemStack seedBag = IC2Items.getItem("crop_seed_bag");
        if (seedBag == null || seedBag.isEmpty()) return;
        if (!registry.hasSubtypeInterpreter(seedBag)) {
            registry.registerSubtypeInterpreter(seedBag.getItem(), stack -> {
                if (!(stack.getItem() instanceof ICropSeed)) return ISubtypeRegistry.ISubtypeInterpreter.NONE;
                CropCard card = ((ICropSeed) stack.getItem()).getCropFromStack(stack);
                if (card == null) return ISubtypeRegistry.ISubtypeInterpreter.NONE;
                return card.getOwner() + ":" + card.getId();
            });
        }
    }

    @Override
    public void registerIngredients(mezz.jei.api.ingredients.IModIngredientRegistration registry) {
        if (!ManagerConfig.enableCustomCrops) return;
        List<CatalogSeed> seeds = new ArrayList<>();
        for (ItemStack bag : CropCatalog.seedBags()) seeds.add(new CatalogSeed(bag));
        registry.register(CatalogSeed.TYPE, seeds, new CatalogSeed.Helper(), new CatalogSeed.Renderer());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        if (!ManagerConfig.enableCustomCrops) return;
        registry.addRecipeCategories(new CropRecipeCategory(registry.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerCollapsibleGroups(mezz.jei.api.ICollapsibleGroupRegistry registry) {
        for (CropCatalog.Group group : CropCatalog.Group.values()) {
            String key = "cropmanager.catalog." + group.name().toLowerCase(java.util.Locale.ROOT);
            mezz.jei.api.ICollapsibleGroupRegistry.Builder builder = registry.newGroup(key, net.minecraft.client.resources.I18n.format(key))
                    .addAny(mezz.jei.api.ingredients.VanillaTypes.ITEM, stack ->
                            (CropManager.ID.equals(stack.getItem().getRegistryName().getNamespace())
                                    || CropCatalog.species(stack) != null) && CropCatalog.group(stack) == group);
            if (group == CropCatalog.Group.SEEDS && ManagerConfig.enableCustomCrops) builder.addAllOf(CatalogSeed.TYPE);
            builder.build();
        }
    }

    @Override
    public void register(IModRegistry registry) {
        registry.addGhostIngredientHandler(FluidPipeRouterGui.class, new RouterGhostHandler());
        if (!ManagerConfig.enableCustomCrops) return;
        mezz.jei.api.ingredients.IIngredientRegistry ingredients = registry.getIngredientRegistry();
        for (ItemStack bag : ingredients.getAllIngredients(mezz.jei.api.ingredients.VanillaTypes.ITEM)) {
            if (CropCatalog.species(bag) != null) registry.getJeiHelpers().getIngredientBlacklist().addIngredientToBlacklist(bag);
        }
        List<CropRecipeWrapper> recipes = new ArrayList<>();
        for (BaseCropCard card : CropRegistry.available()) {
            recipes.add(new CropRecipeWrapper(card));
        }
        registry.addRecipes(recipes, CropRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(CropManager.SEED_ANALYZER), CropRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(CropManager.BASIC), CropRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(CropManager.ADVANCED), CropRecipeCategory.UID);
        ItemStack sticks = IC2Items.getItem("crop_stick");
        if (sticks != null && !sticks.isEmpty()) {
            registry.addRecipeCatalyst(sticks, CropRecipeCategory.UID);
        }
    }

    private static final class RouterGhostHandler implements IGhostIngredientHandler<FluidPipeRouterGui> {
        @Override
        public <I> List<Target<I>> getTargets(FluidPipeRouterGui gui, I ingredient, boolean doStart) {
            FluidStack fluid = extractFluid(ingredient);
            if (fluid == null || fluid.getFluid() == null) return Collections.emptyList();
            List<Target<I>> targets = new ArrayList<>(FluidPipeRouterGui.CARDINAL_FACES.length);
            for (int i = 0; i < FluidPipeRouterGui.CARDINAL_FACES.length; i++) {
                final int slotIndex = i;
                targets.add(new Target<I>() {
                    @Override
                    public Rectangle getArea() {
                        return gui.getSlotBounds(slotIndex);
                    }

                    @Override
                    public void accept(I dropped) {
                        gui.applyGhostFluidFilter(slotIndex, extractFluid(dropped));
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {}

        @Nullable
        private static FluidStack extractFluid(@Nullable Object ingredient) {
            if (ingredient instanceof FluidStack) {
                return (FluidStack) ingredient;
            }
            if (ingredient instanceof ItemStack) {
                return FluidUtil.getFluidContained((ItemStack) ingredient);
            }
            return null;
        }
    }
}
