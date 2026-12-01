package br.cropmanager;

import ic2.api.crops.CropCard;
import ic2.api.crops.ICropSeed;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Máquina de suporte Tier 2 que transpõe genes entre dois sacos de sementes do IC2.
 *
 * <p>Consome a semente doadora (matriz analisada nível 4), a semente receptora e Pó Mutagênico
 * para produzir uma semente resultante analisada (nível 4) em um dos três modos:
 * <ul>
 *   <li>{@link #MODE_STATS}: copia {@code GR/GA/RE} da doadora mantendo a espécie da receptora.</li>
 *   <li>{@link #MODE_SPECIES}: aplica a espécie da doadora mantendo {@code GR/GA/RE} da receptora.</li>
 *   <li>{@link #MODE_FULL}: clona espécie e {@code GR/GA/RE} da doadora sobre a receptora.</li>
 * </ul>
 */
public final class GeneTransposerTile extends PoweredMachineTile {
    static final int GUI = 26;
    public static final int MODE_STATS = 0;
    public static final int MODE_SPECIES = 1;
    public static final int MODE_FULL = 2;

    static final int SLOT_DONOR = 0;
    static final int SLOT_TARGET = 1;
    static final int SLOT_REAGENT = 2;
    static final int SLOT_OUTPUT = 3;
    static final int SLOT_UPGRADE_START = 4;
    static final int SLOT_UPGRADE_END = 8;
    static final int SLOT_BATTERY = 8;

    public int clientDuration = ManagerConfig.transposerDuration;
    public int mode = MODE_STATS;
    public boolean safeGrowthCap = true;

    public GeneTransposerTile() {
        super(ManagerConfig.transposerEnergyCapacity, ManagerConfig.transposerSinkTier,
                ManagerConfig.transposerDuration, ManagerConfig.transposerEuPerTick, "transposer_input");
    }

    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return SLOT_UPGRADE_START; }
    @Override protected int upgradeEndSlot() { return SLOT_UPGRADE_END; }
    @Override protected int batterySlot() { return SLOT_BATTERY; }
    @Override protected int baseDuration() { return ManagerConfig.transposerDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.transposerEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.transposerEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.transposerSinkTier; }
    @Override protected boolean processMachineTick() { return processTick(); }

    public static boolean isSeedBag(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ICropSeed;
    }

    public static boolean isAnalyzedSeed(ItemStack stack) {
        return isSeedBag(stack) && ((ICropSeed) stack.getItem()).getScannedFromStack(stack) >= 4;
    }

    public static boolean isReagent(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == CropManager.MUTAGENIC_POWDER;
    }

    public final ItemStackHandler inventory = new ItemStackHandler(9) {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == SLOT_OUTPUT || isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == SLOT_DONOR || slot == SLOT_TARGET) return isSeedBag(stack);
            if (slot == SLOT_REAGENT) return isReagent(stack);
            if (slot == SLOT_BATTERY) return isBattery(stack);
            return slot >= SLOT_UPGRADE_START && slot < SLOT_UPGRADE_END && ManagerTile.isIc2Upgrade(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot >= SLOT_UPGRADE_START && slot < SLOT_UPGRADE_END) upgradesDirty = true;
            markDirty();
        }
    };

    /**
     * Constrói o {@link ItemStack} resultante da transposição genética sem alterar os inputs.
     * Retorna {@link ItemStack#EMPTY} se alguma semente for inválida ou sem espécie registrada.
     */
    public static ItemStack buildResult(ItemStack donor, ItemStack target, int mode, boolean safeGrowthCap) {
        if (!isSeedBag(donor) || !isSeedBag(target)) return ItemStack.EMPTY;
        ICropSeed donorSeed = (ICropSeed) donor.getItem();
        ICropSeed targetSeed = (ICropSeed) target.getItem();
        CropCard donorCrop = donorSeed.getCropFromStack(donor);
        CropCard targetCrop = targetSeed.getCropFromStack(target);
        if (donorCrop == null || targetCrop == null) return ItemStack.EMPTY;

        int clampedMode = clampMode(mode);
        CropCard outCrop = clampedMode == MODE_STATS ? targetCrop : donorCrop;

        int rawGr = clampedMode == MODE_SPECIES ? targetSeed.getGrowthFromStack(target) : donorSeed.getGrowthFromStack(donor);
        int rawGa = clampedMode == MODE_SPECIES ? targetSeed.getGainFromStack(target) : donorSeed.getGainFromStack(donor);
        int rawRe = clampedMode == MODE_SPECIES ? targetSeed.getResistanceFromStack(target) : donorSeed.getResistanceFromStack(donor);

        int maxGr = (safeGrowthCap && clampedMode != MODE_SPECIES)
                ? CrossBreedingHelper.SAFE_MAX_GROWTH : CrossBreedingHelper.MAX_STAT;
        int outGr = clampStat(rawGr, maxGr);
        int outGa = clampStat(rawGa, CrossBreedingHelper.MAX_STAT);
        int outRe = clampStat(rawRe, CrossBreedingHelper.MAX_STAT);

        ItemStack result = (clampedMode == MODE_STATS ? target : donor).copy();
        result.setCount(1);
        ICropSeed outSeed = (ICropSeed) result.getItem();
        outSeed.setCropFromStack(result, outCrop);
        outSeed.setGrowthFromStack(result, outGr);
        outSeed.setGainFromStack(result, outGa);
        outSeed.setResistanceFromStack(result, outRe);
        outSeed.setScannedFromStack(result, 4);
        return result;
    }

    private static int clampMode(int m) {
        return m < MODE_STATS || m > MODE_FULL ? MODE_STATS : m;
    }

    private static int clampStat(int value, int max) {
        return Math.max(0, Math.min(max, value));
    }

    boolean processTick() {
        if (upgradesDirty) recalculateUpgrades();
        ItemStack donor = inventory.getStackInSlot(SLOT_DONOR);
        ItemStack target = inventory.getStackInSlot(SLOT_TARGET);
        if (!isSeedBag(donor) || !isSeedBag(target)) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "transposer_input";
            return false;
        }
        if (!isAnalyzedSeed(donor)) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "transposer_unscanned";
            return false;
        }
        int reagentCost = Math.max(0, ManagerConfig.transposerReagentCost);
        ItemStack reagent = inventory.getStackInSlot(SLOT_REAGENT);
        if (reagentCost > 0 && (!isReagent(reagent) || reagent.getCount() < reagentCost)) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "transposer_reagent";
            return false;
        }

        ItemStack result = buildResult(donor, target, mode, safeGrowthCap);
        if (result.isEmpty()) {
            if (progress != 0) { progress = 0; markDirty(); }
            condition = "transposer_input";
            return false;
        }
        if (!inventory.insertItem(SLOT_OUTPUT, result, true).isEmpty()) {
            condition = "no_space";
            return false;
        }
        if (!energy.useEnergy(euPerTick)) {
            condition = "no_energy";
            return false;
        }

        condition = "transposer_working";
        progress++;
        markDirty();
        if (progress >= workTicks) {
            inventory.extractItem(SLOT_DONOR, 1, false);
            inventory.extractItem(SLOT_TARGET, 1, false);
            if (reagentCost > 0) inventory.extractItem(SLOT_REAGENT, reagentCost, false);
            inventory.insertItem(SLOT_OUTPUT, result, false);
            progress = 0;
            condition = "transposer_ready";
            markDirty();
        }
        return true;
    }

    @Override
    public boolean control(int action, EntityPlayer player) {
        if (action == 240) {
            mode = (mode + 1) % 3;
            progress = 0;
            markDirty();
            return true;
        } else if (action == 241) {
            safeGrowthCap = !safeGrowthCap;
            markDirty();
            return true;
        }
        return false;
    }

    public IItemHandler itemsForFace(@Nullable EnumFacing face) {
        return new IItemHandler() {
            @Override public int getSlots() { return inventory.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot == SLOT_DONOR && isAnalyzedSeed(stack)) return inventory.insertItem(slot, stack, simulate);
                if (slot == SLOT_TARGET && isSeedBag(stack)) return inventory.insertItem(slot, stack, simulate);
                if (slot == SLOT_REAGENT && isReagent(stack)) return inventory.insertItem(slot, stack, simulate);
                return stack;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == SLOT_OUTPUT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        };
    }

    @Override public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing face) {
        return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(cap, face);
    }

    @Override public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing face) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(itemsForFace(face));
        return super.getCapability(cap, face);
    }

    @Override
    public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("EU", energy.getEnergyStored());
        tag.setDouble("Capacity", energy.getCapacity());
        tag.setInteger("Tier", energy.getSinkTier());
        tag.setInteger("Work", progress);
        tag.setInteger("Duration", workTicks);
        tag.setDouble("Demand", euPerTick);
        tag.setString("Condition", condition);
        tag.setInteger("Mode", mode);
        tag.setBoolean("SafeCap", safeGrowthCap);
        return tag;
    }

    @Override
    public void acceptGuiState(NBTTagCompound tag) {
        energy.setCapacity(tag.getDouble("Capacity"));
        energy.setSinkTier(Math.max(1, tag.getInteger("Tier")));
        energy.setEnergyStored(tag.getDouble("EU"));
        clientDuration = Math.max(1, tag.getInteger("Duration"));
        workTicks = clientDuration;
        progress = tag.getInteger("Work");
        euPerTick = tag.getDouble("Demand");
        condition = tag.getString("Condition");
        mode = clampMode(tag.getInteger("Mode"));
        safeGrowthCap = !tag.hasKey("SafeCap") || tag.getBoolean("SafeCap");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        writePoweredNBT(tag);
        tag.setInteger("Mode", mode);
        tag.setBoolean("SafeCap", safeGrowthCap);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        mode = clampMode(tag.getInteger("Mode"));
        safeGrowthCap = !tag.hasKey("SafeCap") || tag.getBoolean("SafeCap");
        readPoweredNBT(tag);
    }

    @Override
    EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{34, 34, 72, 110, 148, 148, 148, 148, 8},
                new int[]{24, 52, 52, 38, 22, 40, 58, 76, 62},
                SLOT_OUTPUT, false,
                s -> isBattery(s) ? new int[]{SLOT_BATTERY, SLOT_BATTERY + 1}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{SLOT_UPGRADE_START, SLOT_UPGRADE_END}
                        : isReagent(s) ? new int[]{SLOT_REAGENT, SLOT_REAGENT + 1}
                        : new int[]{SLOT_DONOR, SLOT_TARGET + 1});
    }
}
