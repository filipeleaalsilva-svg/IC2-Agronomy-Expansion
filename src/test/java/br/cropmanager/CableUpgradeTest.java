package br.cropmanager;

import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;

/** Archetype A tests for Extract Upgrade (4*2^n / 250*2^n) and Extract Limiter Upgrade. */
public final class CableUpgradeTest {

    @BeforeClass
    public static void setup() {
        Bootstrap.register();
    }

    @Test
    public void extractUpgradeScalesPowerOfTwoUpToEight() {
        assertEquals(4, CableUpgradeItem.itemExtractCount(ItemStack.EMPTY, ItemStack.EMPTY));
        assertEquals(250, CableUpgradeItem.fluidExtractAmount(ItemStack.EMPTY, ItemStack.EMPTY));

        for (int count = 1; count <= 8; count++) {
            ItemStack upgrades = new ItemStack(CropManager.EXTRACT_UPGRADE, count);
            assertEquals(4 << count, CableUpgradeItem.itemExtractCount(upgrades, ItemStack.EMPTY));
            assertEquals(250 << count, CableUpgradeItem.fluidExtractAmount(upgrades, ItemStack.EMPTY));
        }

        // Combined across 2 slots, capped at n=8 (1024 items, 64000 mB)
        assertEquals(1024, CableUpgradeItem.itemExtractCount(
                new ItemStack(CropManager.EXTRACT_UPGRADE, 5),
                new ItemStack(CropManager.EXTRACT_UPGRADE, 10)));
        assertEquals(64000, CableUpgradeItem.fluidExtractAmount(
                new ItemStack(CropManager.EXTRACT_UPGRADE, 5),
                new ItemStack(CropManager.EXTRACT_UPGRADE, 10)));
    }

    @Test
    public void extractLimiterOverridesRateAndClampsNbt() {
        ItemStack limiter = new ItemStack(CropManager.EXTRACT_LIMITER_UPGRADE);
        CableUpgradeItem.setExtractLimit(limiter, 0);
        assertEquals(1, CableUpgradeItem.getExtractLimit(limiter, 4));

        CableUpgradeItem.setExtractLimit(limiter, 12);
        assertEquals(12, CableUpgradeItem.itemExtractCount(new ItemStack(CropManager.EXTRACT_UPGRADE, 8), limiter));
        assertEquals(12, CableUpgradeItem.fluidExtractAmount(limiter, ItemStack.EMPTY));

        CableUpgradeItem.setExtractLimit(limiter, 999999);
        assertEquals(4096, CableUpgradeItem.getExtractLimit(limiter, 250));
        assertEquals(4096, CableUpgradeItem.itemExtractCount(limiter, ItemStack.EMPTY));
        assertEquals(4096, CableUpgradeItem.fluidExtractAmount(limiter, ItemStack.EMPTY));
    }
}
