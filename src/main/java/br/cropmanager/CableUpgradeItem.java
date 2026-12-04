package br.cropmanager;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Extraction upgrades for the Universal Fiber Cable:
 * {@code extract_upgrade} (scales rate by 2^n, up to n=8) and
 * {@code extract_limiter_upgrade} (caps maximum amount per operation via ExtractLimit NBT).
 */
public final class CableUpgradeItem extends Item {
    static final int MAX_EXTRACT_UPGRADES = 8;
    static final int BASE_ITEM_RATE = 4;
    static final int BASE_FLUID_RATE = 250;
    static final int MIN_LIMIT = 1;
    static final int MAX_LIMIT = 4096;

    final boolean limiter;

    CableUpgradeItem(String id, boolean limiter) {
        this.limiter = limiter;
        setRegistryName(CropManager.ID, id);
        setTranslationKey("cropmanager." + id);
        setCreativeTab(CropManager.TAB);
        setMaxStackSize(limiter ? 1 : 64);
    }

    static int countExtractUpgrades(ItemStack slot0, ItemStack slot1) {
        int count = 0;
        if (!slot0.isEmpty() && slot0.getItem() == CropManager.EXTRACT_UPGRADE) count += slot0.getCount();
        if (!slot1.isEmpty() && slot1.getItem() == CropManager.EXTRACT_UPGRADE) count += slot1.getCount();
        return Math.max(0, Math.min(MAX_EXTRACT_UPGRADES, count));
    }

    static ItemStack findLimiter(ItemStack slot0, ItemStack slot1) {
        if (!slot0.isEmpty() && slot0.getItem() == CropManager.EXTRACT_LIMITER_UPGRADE) return slot0;
        if (!slot1.isEmpty() && slot1.getItem() == CropManager.EXTRACT_LIMITER_UPGRADE) return slot1;
        return ItemStack.EMPTY;
    }

    static int getExtractLimit(ItemStack stack, int defaultVal) {
        if (stack.isEmpty() || !stack.hasTagCompound()) return clampLimit(defaultVal);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("ExtractLimit", 3)) return clampLimit(defaultVal);
        return clampLimit(tag.getInteger("ExtractLimit"));
    }

    static void setExtractLimit(ItemStack stack, int value) {
        if (stack.isEmpty()) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger("ExtractLimit", clampLimit(value));
    }

    static int clampLimit(int value) {
        return Math.max(MIN_LIMIT, Math.min(MAX_LIMIT, value));
    }

    static int itemExtractCount(ItemStack slot0, ItemStack slot1) {
        ItemStack lim = findLimiter(slot0, slot1);
        if (!lim.isEmpty()) {
            return getExtractLimit(lim, BASE_ITEM_RATE);
        }
        int n = countExtractUpgrades(slot0, slot1);
        return BASE_ITEM_RATE << n;
    }

    static int fluidExtractAmount(ItemStack slot0, ItemStack slot1) {
        ItemStack lim = findLimiter(slot0, slot1);
        if (!lim.isEmpty()) {
            return getExtractLimit(lim, BASE_FLUID_RATE);
        }
        int n = countExtractUpgrades(slot0, slot1);
        return BASE_FLUID_RATE << n;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
            net.minecraft.client.util.ITooltipFlag flag) {
        String key = limiter ? "cropmanager.extract_limiter_upgrade_help" : "cropmanager.extract_upgrade_help";
        tooltip.add(net.minecraft.client.resources.I18n.format(key));
        if (limiter) {
            int limit = getExtractLimit(stack, BASE_ITEM_RATE);
            tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.extract_limiter_value", limit));
        }
    }
}
