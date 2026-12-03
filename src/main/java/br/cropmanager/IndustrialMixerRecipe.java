package br.cropmanager;

import ic2.core.ref.FluidName;
import net.minecraftforge.fluids.FluidStack;

/** Defines the initial mixer recipe independently of the machine's processing cycle. */
enum IndustrialMixerRecipe {
    WEED_EX;

    int dilutedAmount() { return 250; }
    int extractAmount() { return ManagerConfig.fabricatorExtractPerRecipe; }
    int duration() { return ManagerConfig.fabricatorDuration; }
    int euPerTick() { return ManagerConfig.fabricatorEuPerTick; }

    FluidStack output() {
        return new FluidStack(FluidName.weed_ex.getInstance(), ManagerConfig.fabricatorWeedPerRecipe);
    }
}
