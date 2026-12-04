package br.cropmanager;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.api.crafting.MixerRecipe;
import java.util.ArrayList;
import java.util.List;

/** Loaded only after IE finishes registering mixer and potion recipes. */
final class ImmersiveMixerCompat {
    static void load() {
        List<IndustrialMixerRecipe.Recipe> recipes = new ArrayList<>();
        for (MixerRecipe recipe : MixerRecipe.recipeList) {
            List<IndustrialMixerRecipe.ItemRequirement> ingredients = new ArrayList<>();
            for (IngredientStack input : recipe.itemInputs) {
                ingredients.add(new IndustrialMixerRecipe.ItemRequirement(input::matchesItemStackIgnoringSize, input.inputSize));
            }
            int euPerTick = Math.max(1, ManagerConfig.fabricatorEuPerTick);
            int ticks = Math.max(1, (int) Math.ceil(recipe.getTotalProcessEnergy() / (4.0 * euPerTick)));
            recipes.add(new IndustrialMixerRecipe.Recipe("ie_mixer_" + recipes.size(), recipe.fluidInput.copy(),
                    null, ingredients, recipe.fluidOutput.copy(), ticks, euPerTick));
        }
        IndustrialMixerRecipe.setIeRecipes(recipes);
    }

    private ImmersiveMixerCompat() { }
}
