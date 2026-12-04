package br.cropmanager;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Pure per-face configuration (6 faces x Item/Fluid domains) for {@link HybridFiberCableTile}.
 * Matches the NBT schema in plan.md and migrates legacy Mode/Face/Filter saves seamlessly.
 */
final class HybridFiberConfig {
    static final int REDSTONE_NEVER = 0;
    static final int REDSTONE_HIGH = 1;
    static final int REDSTONE_LOW = 2;
    static final int REDSTONE_ALWAYS = 3;

    static final int DIST_NORMAL = 0;
    static final int DIST_ROUND_ROBIN = 1;
    static final int DIST_RANDOM = 2;

    static final int[] TICK_INTERVALS = {10, 20, 50, 100};
    static final int MIN_PRIORITY = -999;
    static final int MAX_PRIORITY = 999;
    static final int CHANNEL_COUNT = 16;

    static final class DomainConfig {
        final boolean fluidDomain;
        boolean inputEnabled;
        int priority;
        byte inputChannel;

        boolean outputEnabled;
        byte outputChannel;
        int redstoneMode = REDSTONE_ALWAYS;
        int logicMode;
        int tickInterval = 20;
        int distributionMode = DIST_NORMAL;
        int roundRobinIndex;

        /** Slot 0 = filter, Slot 1..2 = upgrades (exposed via a 3-slot ItemStackHandler). */
        final ItemStackHandler slots;

        DomainConfig(boolean fluidDomain) {
            this.fluidDomain = fluidDomain;
            this.slots = new ItemStackHandler(3) {
                @Override
                public int getSlotLimit(int slot) {
                    return slot == 0 ? 1 : 64;
                }

                @Override
                public boolean isItemValid(int slot, ItemStack stack) {
                    if (stack.isEmpty()) return false;
                    if (slot == 0) {
                        if (!(stack.getItem() instanceof CableFilterItem)) return false;
                        return ((CableFilterItem) stack.getItem()).kind.itemFilter != fluidDomain;
                    }
                    if (stack.getItem() == CropManager.EXTRACT_LIMITER_UPGRADE) {
                        int other = slot == 1 ? 2 : 1;
                        return getStackInSlot(other).getItem() != CropManager.EXTRACT_LIMITER_UPGRADE;
                    }
                    return stack.getItem() == CropManager.EXTRACT_UPGRADE;
                }

                @Override
                public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                    if (stack.isEmpty() || !isItemValid(slot, stack)) return stack;
                    if (stack.getItem() == CropManager.EXTRACT_UPGRADE && (slot == 1 || slot == 2)) {
                        int other = slot == 1 ? 2 : 1;
                        ItemStack otherStack = getStackInSlot(other);
                        int otherCount = otherStack.getItem() == CropManager.EXTRACT_UPGRADE ? otherStack.getCount() : 0;
                        int existing = getStackInSlot(slot).getItem() == CropManager.EXTRACT_UPGRADE ? getStackInSlot(slot).getCount() : 0;
                        int allowed = Math.max(0, CableUpgradeItem.MAX_EXTRACT_UPGRADES - otherCount - existing);
                        if (allowed <= 0) return stack;
                        if (stack.getCount() > allowed) {
                            ItemStack toInsert = stack.copy();
                            toInsert.setCount(allowed);
                            ItemStack rem = super.insertItem(slot, toInsert, simulate);
                            ItemStack totalRem = stack.copy();
                            totalRem.setCount(stack.getCount() - allowed + rem.getCount());
                            return totalRem;
                        }
                    }
                    return super.insertItem(slot, stack, simulate);
                }
            };
        }

        ItemStack filterSlot() { return slots.getStackInSlot(0); }
        ItemStack upgrade0() { return slots.getStackInSlot(1); }
        ItemStack upgrade1() { return slots.getStackInSlot(2); }

        void setInputChannel(int ch) { inputChannel = clampChannel(ch); }
        void setOutputChannel(int ch) { outputChannel = clampChannel(ch); }
        void setPriority(int p) { priority = Math.max(MIN_PRIORITY, Math.min(MAX_PRIORITY, p)); }

        void cycleTickInterval() {
            for (int i = 0; i < TICK_INTERVALS.length; i++) {
                if (TICK_INTERVALS[i] == tickInterval) {
                    tickInterval = TICK_INTERVALS[(i + 1) % TICK_INTERVALS.length];
                    return;
                }
            }
            tickInterval = 20;
        }

        void cycleRedstoneMode() {
            redstoneMode = (redstoneMode + 1) % 4;
        }

        void cycleDistributionMode() {
            distributionMode = (distributionMode + 1) % 3;
        }

        NBTTagCompound writeToNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            NBTTagCompound in = new NBTTagCompound();
            in.setBoolean("Enabled", inputEnabled);
            in.setInteger("Priority", priority);
            in.setByte("Channel", inputChannel);
            in.setTag("FilterSlot", filterSlot().isEmpty() ? new NBTTagCompound() : filterSlot().writeToNBT(new NBTTagCompound()));
            tag.setTag("Input", in);

            NBTTagCompound out = new NBTTagCompound();
            out.setBoolean("Enabled", outputEnabled);
            out.setByte("Channel", outputChannel);
            out.setInteger("RedstoneMode", redstoneMode);
            out.setInteger("LogicMode", logicMode);
            out.setInteger("TickInterval", tickInterval);
            out.setBoolean("RoundRobin", distributionMode == DIST_ROUND_ROBIN);
            out.setInteger("DistributionMode", distributionMode);
            out.setInteger("RoundRobinIndex", roundRobinIndex);
            NBTTagList ups = new NBTTagList();
            ups.appendTag(upgrade0().isEmpty() ? new NBTTagCompound() : upgrade0().writeToNBT(new NBTTagCompound()));
            ups.appendTag(upgrade1().isEmpty() ? new NBTTagCompound() : upgrade1().writeToNBT(new NBTTagCompound()));
            out.setTag("Upgrades", ups);
            tag.setTag("Output", out);
            return tag;
        }

        void readFromNBT(NBTTagCompound tag) {
            NBTTagCompound in = tag.getCompoundTag("Input");
            inputEnabled = in.getBoolean("Enabled");
            setPriority(in.getInteger("Priority"));
            inputChannel = clampChannel(in.getByte("Channel"));
            ItemStack f = in.hasKey("FilterSlot", 10) ? new ItemStack(in.getCompoundTag("FilterSlot")) : ItemStack.EMPTY;
            slots.setStackInSlot(0, f.isEmpty() ? ItemStack.EMPTY : f);

            NBTTagCompound out = tag.getCompoundTag("Output");
            outputEnabled = out.getBoolean("Enabled");
            outputChannel = clampChannel(out.getByte("Channel"));
            int rm = out.hasKey("RedstoneMode", 3) ? out.getInteger("RedstoneMode") : REDSTONE_ALWAYS;
            redstoneMode = (rm >= REDSTONE_NEVER && rm <= REDSTONE_ALWAYS) ? rm : REDSTONE_ALWAYS;
            logicMode = 0;
            int ti = out.getInteger("TickInterval");
            tickInterval = isValidTickInterval(ti) ? ti : 20;
            if (out.hasKey("DistributionMode", 3)) {
                int dm = out.getInteger("DistributionMode");
                distributionMode = (dm >= DIST_NORMAL && dm <= DIST_RANDOM) ? dm : DIST_NORMAL;
            } else {
                distributionMode = out.getBoolean("RoundRobin") ? DIST_ROUND_ROBIN : DIST_NORMAL;
            }
            roundRobinIndex = Math.max(0, out.getInteger("RoundRobinIndex"));
            NBTTagList ups = out.getTagList("Upgrades", 10);
            slots.setStackInSlot(1, ups.tagCount() > 0 ? new ItemStack(ups.getCompoundTagAt(0)) : ItemStack.EMPTY);
            slots.setStackInSlot(2, ups.tagCount() > 1 ? new ItemStack(ups.getCompoundTagAt(1)) : ItemStack.EMPTY);
        }
    }

    static final class FaceConfig {
        final DomainConfig itemConfig = new DomainConfig(false);
        final DomainConfig fluidConfig = new DomainConfig(true);

        DomainConfig domain(boolean fluid) {
            return fluid ? fluidConfig : itemConfig;
        }
    }

    final FaceConfig[] faces = new FaceConfig[6];

    HybridFiberConfig() {
        for (int i = 0; i < 6; i++) faces[i] = new FaceConfig();
    }

    FaceConfig face(EnumFacing side) {
        return faces[(side != null ? side : EnumFacing.NORTH).getIndex()];
    }

    DomainConfig domain(EnumFacing side, boolean fluid) {
        return face(side).domain(fluid);
    }

    static byte clampChannel(int ch) {
        return (byte) Math.max(0, Math.min(CHANNEL_COUNT - 1, ch));
    }

    static boolean isValidTickInterval(int ti) {
        for (int valid : TICK_INTERVALS) if (valid == ti) return true;
        return false;
    }

    void writeToNBT(NBTTagCompound root) {
        NBTTagCompound facesTag = new NBTTagCompound();
        for (EnumFacing side : EnumFacing.VALUES) {
            FaceConfig fc = faces[side.getIndex()];
            NBTTagCompound sideTag = new NBTTagCompound();
            sideTag.setTag("ItemConfig", fc.itemConfig.writeToNBT());
            sideTag.setTag("FluidConfig", fc.fluidConfig.writeToNBT());
            facesTag.setTag(side.getName(), sideTag);
        }
        root.setTag("Faces", facesTag);
    }

    void readFromNBT(NBTTagCompound root) {
        for (int i = 0; i < 6; i++) faces[i] = new FaceConfig();
        if (root.hasKey("Faces", 10)) {
            NBTTagCompound facesTag = root.getCompoundTag("Faces");
            for (EnumFacing side : EnumFacing.VALUES) {
                if (!facesTag.hasKey(side.getName(), 10)) continue;
                NBTTagCompound sideTag = facesTag.getCompoundTag(side.getName());
                FaceConfig fc = faces[side.getIndex()];
                if (sideTag.hasKey("ItemConfig", 10)) fc.itemConfig.readFromNBT(sideTag.getCompoundTag("ItemConfig"));
                if (sideTag.hasKey("FluidConfig", 10)) fc.fluidConfig.readFromNBT(sideTag.getCompoundTag("FluidConfig"));
            }
            return;
        }
        // Migrate legacy Mode/Face/Filter saves
        if (root.hasKey("Mode", 3) && root.hasKey("Face", 3)) {
            int savedMode = root.getInteger("Mode");
            int savedFace = root.getInteger("Face");
            if (savedFace >= 0 && savedFace < 6) {
                DomainConfig item = faces[savedFace].itemConfig;
                if (savedMode == 1) {
                    item.outputEnabled = true;
                    item.tickInterval = 10;
                } else if (savedMode == 2) {
                    item.inputEnabled = true;
                    if (root.hasKey("Filter", 10)) {
                        ItemStack legacyFilter = new ItemStack(root.getCompoundTag("Filter"));
                        if (!legacyFilter.isEmpty()) {
                            ItemStack filterItem = new ItemStack(CropManager.ADVANCED_ITEM_FILTER);
                            CableFilterData data = new CableFilterData(CableFilterData.FilterKind.ITEM_ADVANCED);
                            data.checkNbt = true;
                            legacyFilter.setCount(1);
                            data.itemSlots[0] = legacyFilter;
                            CableFilterData.write(filterItem, data);
                            item.slots.setStackInSlot(0, filterItem);
                        }
                    }
                }
            }
        }
    }
}
