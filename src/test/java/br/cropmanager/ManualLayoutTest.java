package br.cropmanager;

import br.cropmanager.guide.ManualLayout;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Headless regression tests for {@link ManualLayout} stack safety (prevents NPE in
 * {@code ItemStack#getTooltip} when advanced tooltips F3+H hover an unregistered OreDict item).
 */
public final class ManualLayoutTest {
    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    @Test
    public void rejectsNullEmptyAndUnregisteredItemStacks() {
        Item unregisteredItem = new Item();
        ItemStack unregisteredStack = new ItemStack(unregisteredItem);
        ItemStack registeredStack = new ItemStack(Items.STICK);

        assertNull("Unregistered test item must not exist in Item.REGISTRY",
                Item.REGISTRY.getNameForObject(unregisteredItem));
        assertFalse(ManualLayout.isSafeDisplayStack(null));
        assertFalse(ManualLayout.isSafeDisplayStack(ItemStack.EMPTY));
        assertFalse("Unregistered item must be rejected before renderToolTip",
                ManualLayout.isSafeDisplayStack(unregisteredStack));
        assertTrue(ManualLayout.isSafeDisplayStack(registeredStack));
    }

    @Test
    public void pickSafeDisplayStackSkipsUnregisteredCandidatesAndHandlesNegativeVariants() {
        ItemStack unregistered = new ItemStack(new Item());
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack apple = new ItemStack(Items.APPLE);

        ItemStack[] mixed = new ItemStack[]{null, ItemStack.EMPTY, unregistered, stick, apple};
        assertEquals(Items.STICK, ManualLayout.pickSafeDisplayStack(mixed, 0).getItem());
        assertEquals(Items.APPLE, ManualLayout.pickSafeDisplayStack(mixed, 1).getItem());
        assertEquals(Items.STICK, ManualLayout.pickSafeDisplayStack(mixed, 2).getItem());
        assertEquals(Items.APPLE, ManualLayout.pickSafeDisplayStack(mixed, -1).getItem());

        ItemStack[] onlyInvalid = new ItemStack[]{null, ItemStack.EMPTY, unregistered};
        assertTrue(ManualLayout.pickSafeDisplayStack(onlyInvalid, 0).isEmpty());
        assertTrue(ManualLayout.pickSafeDisplayStack(null, 0).isEmpty());
    }
}
