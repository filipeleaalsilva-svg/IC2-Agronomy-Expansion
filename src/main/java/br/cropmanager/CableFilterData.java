package br.cropmanager;

import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Pure NBT-backed data and matching logic for the 5 Universal Fiber Cable ghost filters.
 */
final class CableFilterData {
    static final int MAX_SLOTS = 14;
    static final int MIN_LIMIT = 1;
    static final int MAX_LIMIT = 256;
    static final int DEFAULT_LIMIT = 64;

    enum FilterKind {
        ITEM_BASIC(7, true, false, false, false, false, true),
        ITEM_ADVANCED(14, true, true, true, true, false, true),
        ITEM_LIMIT(14, true, true, true, true, true, false),
        FLUID_BASIC(7, false, false, false, false, false, true),
        FLUID_ADVANCED(14, false, false, false, true, false, true);

        final int slotCount;
        final boolean itemFilter;
        final boolean supportsOreDict;
        final boolean supportsMeta;
        final boolean supportsNbt;
        final boolean supportsLimit;
        final boolean supportsBlacklist;

        FilterKind(int slotCount, boolean itemFilter, boolean supportsOreDict, boolean supportsMeta,
                boolean supportsNbt, boolean supportsLimit, boolean supportsBlacklist) {
            this.slotCount = slotCount;
            this.itemFilter = itemFilter;
            this.supportsOreDict = supportsOreDict;
            this.supportsMeta = supportsMeta;
            this.supportsNbt = supportsNbt;
            this.supportsLimit = supportsLimit;
            this.supportsBlacklist = supportsBlacklist;
        }
    }

    final FilterKind kind;
    boolean blacklist;
    boolean checkOreDict;
    boolean checkMeta;
    boolean checkNbt;
    final ItemStack[] itemSlots = new ItemStack[MAX_SLOTS];
    final FluidStack[] fluidSlots = new FluidStack[MAX_SLOTS];
    final int[] limits = new int[MAX_SLOTS];

    CableFilterData(FilterKind kind) {
        this.kind = kind;
        this.checkMeta = kind.supportsMeta;
        for (int i = 0; i < MAX_SLOTS; i++) {
            itemSlots[i] = ItemStack.EMPTY;
            limits[i] = DEFAULT_LIMIT;
        }
    }

    static CableFilterData read(ItemStack filterStack, FilterKind kind) {
        CableFilterData data = new CableFilterData(kind);
        if (filterStack.isEmpty() || !filterStack.hasTagCompound()) return data;
        NBTTagCompound root = filterStack.getTagCompound();
        if (root == null || !root.hasKey("FilterData", 10)) return data;
        NBTTagCompound tag = root.getCompoundTag("FilterData");
        data.blacklist = kind.supportsBlacklist && tag.getBoolean("Blacklist");
        data.checkOreDict = kind.supportsOreDict && tag.getBoolean("CheckOreDict");
        data.checkMeta = kind.supportsMeta && (!tag.hasKey("CheckMeta") || tag.getBoolean("CheckMeta"));
        data.checkNbt = kind.supportsNbt && tag.getBoolean("CheckNBT");

        NBTTagList list = tag.getTagList("Slots", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getInteger("Slot");
            if (slot < 0 || slot >= kind.slotCount) continue;
            if (kind.itemFilter) {
                if (entry.hasKey("Item", 10)) {
                    ItemStack s = new ItemStack(entry.getCompoundTag("Item"));
                    if (!s.isEmpty()) {
                        s.setCount(1);
                        data.itemSlots[slot] = s;
                    }
                }
                if (kind.supportsLimit) {
                    int lim = entry.hasKey("Limit", 3) ? entry.getInteger("Limit") : DEFAULT_LIMIT;
                    data.limits[slot] = clampLimit(lim);
                }
            } else if (entry.hasKey("FluidName", 8)) {
                String fname = entry.getString("FluidName");
                Fluid fluid = FluidRegistry.getFluid(fname);
                if (fluid != null) {
                    NBTTagCompound ftag = entry.hasKey("Tag", 10) ? entry.getCompoundTag("Tag").copy() : null;
                    data.fluidSlots[slot] = new FluidStack(fluid, 1, ftag);
                }
            }
        }
        return data;
    }

    static void write(ItemStack filterStack, CableFilterData data) {
        if (filterStack.isEmpty()) return;
        NBTTagCompound root = filterStack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            filterStack.setTagCompound(root);
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Blacklist", data.kind.supportsBlacklist && data.blacklist);
        tag.setBoolean("CheckOreDict", data.kind.supportsOreDict && data.checkOreDict);
        tag.setBoolean("CheckMeta", data.kind.supportsMeta && data.checkMeta);
        tag.setBoolean("CheckNBT", data.kind.supportsNbt && data.checkNbt);

        NBTTagList list = new NBTTagList();
        for (int i = 0; i < data.kind.slotCount; i++) {
            if (data.kind.itemFilter) {
                ItemStack s = data.itemSlots[i];
                if (s.isEmpty() && (!data.kind.supportsLimit || data.limits[i] == DEFAULT_LIMIT)) continue;
                NBTTagCompound entry = new NBTTagCompound();
                entry.setInteger("Slot", i);
                if (!s.isEmpty()) {
                    ItemStack copy = s.copy();
                    copy.setCount(1);
                    entry.setTag("Item", copy.writeToNBT(new NBTTagCompound()));
                }
                if (data.kind.supportsLimit) {
                    entry.setInteger("Limit", clampLimit(data.limits[i]));
                }
                list.appendTag(entry);
            } else {
                FluidStack fs = data.fluidSlots[i];
                if (fs == null || fs.getFluid() == null) continue;
                NBTTagCompound entry = new NBTTagCompound();
                entry.setInteger("Slot", i);
                entry.setString("FluidName", fs.getFluid().getName());
                if (fs.tag != null) {
                    entry.setTag("Tag", fs.tag.copy());
                }
                list.appendTag(entry);
            }
        }
        tag.setTag("Slots", list);
        root.setTag("FilterData", tag);
    }

    static int clampLimit(int value) {
        return Math.max(MIN_LIMIT, Math.min(MAX_LIMIT, value));
    }

    @Nullable
    static FilterKind kindOf(ItemStack filterStack) {
        if (filterStack.isEmpty() || !(filterStack.getItem() instanceof CableFilterItem)) return null;
        return ((CableFilterItem) filterStack.getItem()).kind;
    }

    static boolean matchesItem(ItemStack filterStack, ItemStack candidate) {
        if (filterStack.isEmpty()) return true;
        FilterKind kind = kindOf(filterStack);
        if (kind == null || !kind.itemFilter) return true;
        if (candidate.isEmpty()) return false;

        CableFilterData data = read(filterStack, kind);
        boolean anyConfigured = false;
        boolean matched = false;
        for (int i = 0; i < kind.slotCount; i++) {
            ItemStack target = data.itemSlots[i];
            if (target.isEmpty()) continue;
            anyConfigured = true;
            if (itemMatchesSlot(target, candidate, data)) {
                matched = true;
                break;
            }
        }
        if (!anyConfigured) {
            return data.blacklist;
        }
        return data.blacklist ? !matched : matched;
    }

    /** Returns -1 if not a Limit Item Filter, 0 if no slot matches, or 1..256 limit for the matching slot. */
    static int itemLimit(ItemStack filterStack, ItemStack candidate) {
        FilterKind kind = kindOf(filterStack);
        if (kind != FilterKind.ITEM_LIMIT) return -1;
        if (candidate.isEmpty()) return 0;
        CableFilterData data = read(filterStack, kind);
        for (int i = 0; i < kind.slotCount; i++) {
            ItemStack target = data.itemSlots[i];
            if (target.isEmpty()) continue;
            if (itemMatchesSlot(target, candidate, data)) {
                return clampLimit(data.limits[i]);
            }
        }
        return 0;
    }

    static boolean matchesFluid(ItemStack filterStack, @Nullable FluidStack candidate) {
        if (filterStack.isEmpty()) return true;
        FilterKind kind = kindOf(filterStack);
        if (kind == null || kind.itemFilter) return true;
        if (candidate == null || candidate.getFluid() == null) return false;

        CableFilterData data = read(filterStack, kind);
        boolean anyConfigured = false;
        boolean matched = false;
        for (int i = 0; i < kind.slotCount; i++) {
            FluidStack target = data.fluidSlots[i];
            if (target == null || target.getFluid() == null) continue;
            anyConfigured = true;
            if (target.getFluid() == candidate.getFluid()) {
                if (!kind.supportsNbt || !data.checkNbt || FluidStack.areFluidStackTagsEqual(target, candidate)) {
                    matched = true;
                    break;
                }
            }
        }
        if (!anyConfigured) {
            return data.blacklist;
        }
        return data.blacklist ? !matched : matched;
    }

    private static boolean itemMatchesSlot(ItemStack target, ItemStack candidate, CableFilterData data) {
        if (data.kind.supportsOreDict && data.checkOreDict && shareOreDict(target, candidate)) {
            return true;
        }
        if (target.getItem() != candidate.getItem()) return false;
        if (data.kind.supportsMeta && data.checkMeta && target.getMetadata() != candidate.getMetadata()) {
            return false;
        }
        if (data.kind.supportsNbt && data.checkNbt && !ItemStack.areItemStackTagsEqual(target, candidate)) {
            return false;
        }
        return true;
    }

    private static boolean shareOreDict(ItemStack a, ItemStack b) {
        int[] idsA = OreDictionary.getOreIDs(a);
        if (idsA.length == 0) return false;
        int[] idsB = OreDictionary.getOreIDs(b);
        if (idsB.length == 0) return false;
        for (int idA : idsA) {
            for (int idB : idsB) {
                if (idA == idB) return true;
            }
        }
        return false;
    }
}
