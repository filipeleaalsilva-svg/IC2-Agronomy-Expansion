package br.cropmanager;

import ic2.api.item.IC2Items;
import ic2.core.ref.FluidName;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Recipe registry for the Industrial Mixer: Crop Manager recipes (Weed-Ex, Hops -> Biogas,
 * Oil Berry -> Crude Oil) plus dynamic Immersive Engineering MixerRecipe integration.
 */
final class IndustrialMixerRecipe {
    static final class ItemRequirement {
        final Predicate<ItemStack> matcher;
        final int count;

        ItemRequirement(Predicate<ItemStack> matcher, int count) {
            this.matcher = matcher;
            this.count = Math.max(1, count);
        }
    }

    static final class Recipe {
        final String id;
        @Nullable final FluidStack primaryFluid;
        @Nullable final FluidStack secondaryFluid;
        final List<ItemRequirement> itemInputs;
        final FluidStack output;
        final int duration;
        final double euPerTick;

        Recipe(String id, @Nullable FluidStack primaryFluid, @Nullable FluidStack secondaryFluid,
                List<ItemRequirement> itemInputs, FluidStack output, int duration, double euPerTick) {
            this.id = id;
            this.primaryFluid = primaryFluid;
            this.secondaryFluid = secondaryFluid;
            this.itemInputs = itemInputs;
            this.output = output;
            this.duration = Math.max(1, duration);
            this.euPerTick = Math.max(0.1, euPerTick);
        }

        boolean matches(FluidTank primary, FluidTank secondary, ItemStackHandler inv, int itemStart, int itemEnd) {
            if (primaryFluid != null) {
                FluidStack in1 = primary.getFluid();
                if (in1 == null || !in1.isFluidEqual(primaryFluid) || in1.amount < primaryFluid.amount) {
                    return false;
                }
            }
            if (secondaryFluid != null) {
                FluidStack in2 = secondary.getFluid();
                if (in2 == null || !in2.isFluidEqual(secondaryFluid) || in2.amount < secondaryFluid.amount) {
                    return false;
                }
            }
            if (itemInputs.isEmpty()) return true;
            int[] remaining = new int[itemEnd - itemStart];
            for (int i = 0; i < remaining.length; i++) {
                ItemStack s = inv.getStackInSlot(itemStart + i);
                remaining[i] = s.isEmpty() ? 0 : s.getCount();
            }
            for (ItemRequirement req : itemInputs) {
                int needed = req.count;
                for (int i = 0; i < remaining.length && needed > 0; i++) {
                    if (remaining[i] <= 0) continue;
                    ItemStack s = inv.getStackInSlot(itemStart + i);
                    if (req.matcher.test(s)) {
                        int take = Math.min(needed, remaining[i]);
                        remaining[i] -= take;
                        needed -= take;
                    }
                }
                if (needed > 0) return false;
            }
            return true;
        }

        void consume(FluidTank primary, FluidTank secondary, ItemStackHandler inv, int itemStart, int itemEnd) {
            if (primaryFluid != null) primary.drain(primaryFluid.amount, true);
            if (secondaryFluid != null) secondary.drain(secondaryFluid.amount, true);
            for (ItemRequirement req : itemInputs) {
                int needed = req.count;
                for (int slot = itemStart; slot < itemEnd && needed > 0; slot++) {
                    ItemStack s = inv.getStackInSlot(slot);
                    if (!s.isEmpty() && req.matcher.test(s)) {
                        ItemStack extracted = inv.extractItem(slot, needed, false);
                        needed -= extracted.getCount();
                    }
                }
            }
        }
    }

    private static List<Recipe> ieRecipesCache = Collections.emptyList();

    private IndustrialMixerRecipe() {}

    static Recipe weedExRecipe() {
        Fluid weedEx = FluidName.weed_ex.hasInstance() ? FluidName.weed_ex.getInstance() : null;
        return new Recipe(
                "weed_ex",
                new FluidStack(CropManager.DILUTED_REDSTONE, 250),
                new FluidStack(CropManager.GRIN_EXTRACT, ManagerConfig.fabricatorExtractPerRecipe),
                Collections.emptyList(),
                weedEx != null ? new FluidStack(weedEx, ManagerConfig.fabricatorWeedPerRecipe) : null,
                ManagerConfig.fabricatorDuration,
                ManagerConfig.fabricatorEuPerTick);
    }

    @Nullable
    static Fluid resolveCrudeOilFluid() {
        Fluid crude = FluidRegistry.getFluid("crude_oil");
        return crude != null ? crude : FluidRegistry.getFluid("oil");
    }

    static List<Recipe> allRecipes() {
        List<Recipe> list = new ArrayList<>();
        Recipe weedEx = weedExRecipe();
        if (weedEx.output != null) list.add(weedEx);

        ItemStack hops = IC2Items.getItem("crop_res", "hops");
        Fluid biogas = FluidName.biogas.hasInstance() ? FluidName.biogas.getInstance() : null;
        if (hops != null && !hops.isEmpty() && biogas != null) {
            list.add(new Recipe(
                    "hops_biogas",
                    new FluidStack(FluidRegistry.WATER, 1000),
                    null,
                    Collections.singletonList(new ItemRequirement(exactItem(hops), 4)),
                    new FluidStack(biogas, 1000),
                    100,
                    ManagerConfig.fabricatorEuPerTick));
        }

        ItemStack oilBerry = IC2Items.getItem("crop_res", "oil_berry");
        Fluid crudeOil = resolveCrudeOilFluid();
        if (oilBerry != null && !oilBerry.isEmpty() && crudeOil != null) {
            list.add(new Recipe(
                    "oil_berry_crude_oil",
                    null,
                    null,
                    Collections.singletonList(new ItemRequirement(exactItem(oilBerry), 4)),
                    new FluidStack(crudeOil, 500),
                    100,
                    ManagerConfig.fabricatorEuPerTick));
        }

        list.addAll(ieRecipesCache);
        return list;
    }

    private static Predicate<ItemStack> exactItem(ItemStack target) {
        return stack -> !stack.isEmpty()
                && stack.getItem() == target.getItem()
                && stack.getMetadata() == target.getMetadata();
    }

    static void setIeRecipes(List<Recipe> recipes) {
        ieRecipesCache = recipes;
    }

    static boolean isAcceptedPrimaryFluid(@Nullable FluidStack stack) {
        if (stack == null || stack.getFluid() == null) return false;
        for (Recipe r : allRecipes()) {
            if (r.primaryFluid != null && r.primaryFluid.getFluid() == stack.getFluid()) return true;
        }
        return false;
    }

    static boolean isAcceptedSecondaryFluid(@Nullable FluidStack stack) {
        if (stack == null || stack.getFluid() == null) return false;
        for (Recipe r : allRecipes()) {
            if (r.secondaryFluid != null && r.secondaryFluid.getFluid() == stack.getFluid()) return true;
        }
        return false;
    }

    static boolean isAcceptedOutputFluid(@Nullable FluidStack stack) {
        if (stack == null || stack.getFluid() == null) return false;
        for (Recipe r : allRecipes()) {
            if (r.output.getFluid() == stack.getFluid()) return true;
        }
        return false;
    }

    static boolean isAcceptedItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (Recipe r : allRecipes()) {
            for (ItemRequirement req : r.itemInputs) {
                if (req.matcher.test(stack)) return true;
            }
        }
        return false;
    }

    @Nullable
    static Recipe findMatch(FluidTank primary, FluidTank secondary, ItemStackHandler inv, int itemStart, int itemEnd) {
        for (Recipe r : allRecipes()) {
            if (r.matches(primary, secondary, inv, itemStart, itemEnd)) {
                return r;
            }
        }
        return null;
    }

    static void clearCacheForTests() {
        ieRecipesCache = Collections.emptyList();
    }
}
