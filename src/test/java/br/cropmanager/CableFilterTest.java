package br.cropmanager;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;

/** Archetype A tests for the 5 Universal Fiber Cable ghost filter items. */
public final class CableFilterTest {

    @BeforeClass
    public static void setup() {
        Bootstrap.register();
    }

    @Test
    public void basicItemFilterWhitelistAndBlacklist() {
        ItemStack filter = new ItemStack(CropManager.ITEM_FILTER);
        CableFilterData data = new CableFilterData(CableFilterData.FilterKind.ITEM_BASIC);
        data.itemSlots[0] = new ItemStack(Items.COAL, 1, 0);
        CableFilterData.write(filter, data);

        // Basic item filter ignores metadata (Meta=No)
        assertTrue(CableFilterData.matchesItem(filter, new ItemStack(Items.COAL, 5, 0)));
        assertTrue(CableFilterData.matchesItem(filter, new ItemStack(Items.COAL, 1, 1)));
        assertFalse(CableFilterData.matchesItem(filter, new ItemStack(Items.STICK)));

        data.blacklist = true;
        CableFilterData.write(filter, data);
        assertFalse(CableFilterData.matchesItem(filter, new ItemStack(Items.COAL, 1, 0)));
        assertTrue(CableFilterData.matchesItem(filter, new ItemStack(Items.STICK)));
    }

    @Test
    public void advancedItemFilterChecksMetaNbtAndOreDict() {
        ItemStack filter = new ItemStack(CropManager.ADVANCED_ITEM_FILTER);
        CableFilterData data = new CableFilterData(CableFilterData.FilterKind.ITEM_ADVANCED);
        ItemStack charcoal = new ItemStack(Items.COAL, 1, 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Tag", "A");
        charcoal.setTagCompound(tag);
        data.itemSlots[0] = charcoal;
        data.checkMeta = true;
        data.checkNbt = true;
        CableFilterData.write(filter, data);

        ItemStack exact = new ItemStack(Items.COAL, 2, 1);
        exact.setTagCompound(tag.copy());
        assertTrue(CableFilterData.matchesItem(filter, exact));
        assertFalse(CableFilterData.matchesItem(filter, new ItemStack(Items.COAL, 1, 0)));
        assertFalse(CableFilterData.matchesItem(filter, new ItemStack(Items.COAL, 1, 1)));

        // OreDict matching
        OreDictionary.registerOre("testCableOre", new ItemStack(Items.GOLD_INGOT));
        OreDictionary.registerOre("testCableOre", new ItemStack(Items.IRON_INGOT));
        CableFilterData oreData = new CableFilterData(CableFilterData.FilterKind.ITEM_ADVANCED);
        oreData.checkOreDict = true;
        oreData.itemSlots[0] = new ItemStack(Items.GOLD_INGOT);
        CableFilterData.write(filter, oreData);
        assertTrue(CableFilterData.matchesItem(filter, new ItemStack(Items.IRON_INGOT)));
    }

    @Test
    public void limitItemFilterClampsBetween1And256() {
        ItemStack filter = new ItemStack(CropManager.LIMIT_ITEM_FILTER);
        CableFilterData data = new CableFilterData(CableFilterData.FilterKind.ITEM_LIMIT);
        data.itemSlots[0] = new ItemStack(Items.APPLE);
        data.limits[0] = 999;
        data.itemSlots[1] = new ItemStack(Items.BREAD);
        data.limits[1] = -5;
        CableFilterData.write(filter, data);

        assertEquals(256, CableFilterData.itemLimit(filter, new ItemStack(Items.APPLE)));
        assertEquals(1, CableFilterData.itemLimit(filter, new ItemStack(Items.BREAD)));
        assertEquals(0, CableFilterData.itemLimit(filter, new ItemStack(Items.STICK)));
    }

    @Test
    public void fluidFiltersMatchBasicAndAdvancedNbt() {
        ItemStack basic = new ItemStack(CropManager.FLUID_FILTER);
        CableFilterData basicData = new CableFilterData(CableFilterData.FilterKind.FLUID_BASIC);
        basicData.fluidSlots[0] = new FluidStack(FluidRegistry.WATER, 1);
        CableFilterData.write(basic, basicData);

        assertTrue(CableFilterData.matchesFluid(basic, new FluidStack(FluidRegistry.WATER, 500)));
        assertFalse(CableFilterData.matchesFluid(basic, new FluidStack(FluidRegistry.LAVA, 500)));

        ItemStack adv = new ItemStack(CropManager.ADVANCED_FLUID_FILTER);
        CableFilterData advData = new CableFilterData(CableFilterData.FilterKind.FLUID_ADVANCED);
        NBTTagCompound ftag = new NBTTagCompound();
        ftag.setInteger("Temp", 400);
        advData.checkNbt = true;
        advData.fluidSlots[0] = new FluidStack(FluidRegistry.WATER, 1, ftag);
        CableFilterData.write(adv, advData);

        assertTrue(CableFilterData.matchesFluid(adv, new FluidStack(FluidRegistry.WATER, 100, ftag.copy())));
        assertFalse(CableFilterData.matchesFluid(adv, new FluidStack(FluidRegistry.WATER, 100)));
    }
}
