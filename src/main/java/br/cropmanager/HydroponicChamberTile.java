package br.cropmanager;

import br.cropmanager.crop.BaseCropCard;
import br.cropmanager.crop.NetherMetalCrop;
import br.cropmanager.crop.RadbloomCropCard;
import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.crops.ICropSeed;
import ic2.api.energy.tile.IHeatSource;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Tier-2 EU Hydroponic Chamber that cultivates IC2 Seed Bags inside a controlled structural enclosure.
 *
 * <p>Uses an integrated glass column and an internal soil slot. Fertile soil and an
 * adjacent IC2 heat source can accelerate cycles.
 */
public final class HydroponicChamberTile extends PoweredMachineTile {
    static final int GUI = 25;
    static final int SLOT_SEED = 0;
    static final int SLOT_CATALYST = 1;
    static final int SLOT_OUT_START = 2;
    static final int SLOT_OUT_END = 6;
    static final int SLOT_UPG_START = 6;
    static final int SLOT_UPG_END = 10;
    static final int SLOT_BATTERY = 10;
    static final int SLOT_SOIL = 11;
    static final int SLOT_COUNT = 12;
    static final int PROGRESS_SCALE = 4;

    public int clientDuration = ManagerConfig.hydroponicDuration;
    public boolean hasGlass;
    public boolean hasSubsoil;
    public boolean domeBonus;
    public boolean heatBonus;
    public int catalystCharges;
    private int structureTicks;
    private Block cachedSubsoil;

    public final FluidTank water = new FluidTank(ManagerConfig.hydroponicTankCapacity) {
        { setCanDrain(false); }
        @Override public boolean canFillFluidType(FluidStack fluid) {
            return fluid != null && fluid.getFluid() == FluidRegistry.WATER;
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };

    public final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override public int getSlotLimit(int slot) {
            return (slot == SLOT_SEED || slot == SLOT_SOIL) ? 1 : super.getSlotLimit(slot);
        }

        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return (slot >= SLOT_OUT_START && slot < SLOT_OUT_END) || isItemValid(slot, stack)
                    ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == SLOT_SEED) return isValidSeedBag(stack);
            if (slot == SLOT_SOIL) return isValidSoilItem(stack);
            if (slot == SLOT_CATALYST) return stack.getItem() == CropManager.CATALYTIC_FERTILIZER;
            if (slot == SLOT_BATTERY) return isBattery(stack);
            return slot >= SLOT_UPG_START && slot < SLOT_UPG_END && ManagerTile.isIc2Upgrade(stack);
        }

        @Override protected void onContentsChanged(int slot) {
            if (slot == SLOT_SEED || slot == SLOT_SOIL) {
                progress = 0;
                if (slot == SLOT_SEED) catalystCharges = 0;
                structureTicks = 0;
                syncVisuals();
            } else if (slot >= SLOT_UPG_START && slot < SLOT_UPG_END) {
                upgradesDirty = true;
            }
            markDirty();
        }
    };

    private final IItemHandler automationItems = new IItemHandler() {
        @Override public int getSlots() { return inventory.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != SLOT_CATALYST || !inventory.isItemValid(slot, stack)) return stack;
            return inventory.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return (slot >= SLOT_OUT_START && slot < SLOT_OUT_END)
                    ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
    };

    public HydroponicChamberTile() {
        super(ManagerConfig.hydroponicEnergyCapacity, ManagerConfig.hydroponicSinkTier,
                ManagerConfig.hydroponicDuration, ManagerConfig.hydroponicEuPerTick, "hydroponic_no_seed");
    }

    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return SLOT_UPG_START; }
    @Override protected int upgradeEndSlot() { return SLOT_UPG_END; }
    @Override protected int batterySlot() { return SLOT_BATTERY; }
    @Override protected int baseDuration() { return ManagerConfig.hydroponicDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.hydroponicEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.hydroponicEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.hydroponicSinkTier; }
    @Override protected boolean processMachineTick() { return processTick(); }

    public static boolean isValidSeedBag(ItemStack stack) {
        return resolveSeedCrop(stack) != null;
    }

    @Nullable
    public static Block resolveSoilBlock(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block == Blocks.AIR) return null;
        return isSupportedSoilBlock(block) ? block : null;
    }

    public static boolean isValidSoilItem(ItemStack stack) {
        return resolveSoilBlock(stack) != null;
    }

    static boolean isSupportedSoilBlock(@Nullable Block block) {
        return block == Blocks.DIRT || block == Blocks.FARMLAND || block == Blocks.GRASS
                || block == Blocks.SAND || block == Blocks.SOUL_SAND || block == Blocks.PACKED_ICE
                || block == CropManager.RAISED_PLANTER_BED || block == CropManager.RADIOACTIVE_SOIL;
    }

    @Nullable
    public Block activeSoilBlock() {
        return resolveSoilBlock(inventory.getStackInSlot(SLOT_SOIL));
    }

    @Nullable
    public static CropCard resolveSeedCrop(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof ICropSeed) {
            CropCard card = ((ICropSeed) stack.getItem()).getCropFromStack(stack);
            return card != null && card != Crops.weed ? card : null;
        }
        if (stack.getItem() == CropManager.WEED_SEED) return br.cropmanager.crop.CropRegistry.WEED_CROP;
        if (stack.getItem() == CropManager.BIO_FIBER) return br.cropmanager.crop.CropRegistry.BIOREED;
        return null;
    }

    @Nullable
    public CropCard activeCrop() {
        return resolveSeedCrop(inventory.getStackInSlot(SLOT_SEED));
    }

    public float growthRatio() {
        int maxP = Math.max(1, workTicks) * PROGRESS_SCALE;
        return Math.max(0.0F, Math.min(1.0F, progress / (float) maxP));
    }

    public int visualCropStage(CropCard card) {
        if (card == null) return 0;
        int maxSize = Math.max(1, card.getMaxSize());
        int stage = 1 + (int) Math.floor(growthRatio() * maxSize);
        return Math.max(1, Math.min(maxSize, stage));
    }

    private void syncVisuals() {
        if (world != null && !world.isRemote && pos != null && world.isBlockLoaded(pos, false)) {
            net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    protected void recalculateUpgrades() {
        double[] multipliers = applyIc2Upgrades(this, machineInventory(), upgradeStartSlot(), upgradeEndSlot(),
                energy, 1, baseEnergyCapacity(), baseSinkTier());
        int prevScaled = Math.max(1, workTicks * PROGRESS_SCALE);
        int next = Math.max(1, (int) Math.ceil(baseDuration() * multipliers[0]));
        int nextScaled = next * PROGRESS_SCALE;
        progress = Math.min(nextScaled - 1, (int) ((long) progress * nextScaled / prevScaled));
        workTicks = next;
        euPerTick = Math.ceil(baseEuPerTick() * multipliers[1]);
        upgradesDirty = false;
    }

    void refreshStructure(CropCard card) {
        if (world == null || pos == null) {
            hasGlass = false;
            hasSubsoil = false;
            domeBonus = false;
            heatBonus = false;
            cachedSubsoil = null;
            return;
        }
        BlockPos mid = pos.up();
        hasGlass = HydroponicChamberPartBlock.isPartAt(world, mid, 1);
        if (!world.isRemote && HydroponicChamberPartBlock.isPartAt(world, pos.up(2), 2)) {
            world.setBlockToAir(pos.up(2));
        }

        cachedSubsoil = activeSoilBlock();
        hasSubsoil = isValidSubsoil(cachedSubsoil, card);
        domeBonus = hasSubsoil && (cachedSubsoil == CropManager.RAISED_PLANTER_BED || cachedSubsoil == Blocks.FARMLAND);
        heatBonus = findHeatSource(ManagerConfig.hydroponicHeatPerTick) != null;
    }

    static boolean isValidSubsoil(@Nullable Block block, @Nullable CropCard card) {
        if (block == null) return false;
        if (card instanceof RadbloomCropCard) return block == CropManager.RADIOACTIVE_SOIL;
        return isSupportedSoilBlock(block);
    }

    @Nullable
    private EnumFacing findHeatSource(int heatNeeded) {
        if (world == null || pos == null || heatNeeded <= 0) return null;
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos neighborPos = pos.offset(side);
            if (!world.isBlockLoaded(neighborPos, false)) continue;
            TileEntity te = world.getTileEntity(neighborPos);
            if (!(te instanceof IHeatSource)) continue;
            int available = ((IHeatSource) te).drawHeat(side.getOpposite(), heatNeeded, true);
            if (available >= heatNeeded) return side;
        }
        return null;
    }

    private boolean consumeHeat(int heatNeeded) {
        EnumFacing side = findHeatSource(heatNeeded);
        if (side == null) return false;
        TileEntity te = world.getTileEntity(pos.offset(side));
        if (!(te instanceof IHeatSource)) return false;
        return ((IHeatSource) te).drawHeat(side.getOpposite(), heatNeeded, false) >= heatNeeded;
    }

    boolean processTick() {
        if (upgradesDirty) recalculateUpgrades();
        ItemStack seedStack = inventory.getStackInSlot(SLOT_SEED);
        if (!isValidSeedBag(seedStack)) {
            if (progress != 0) { progress = 0; markDirty(); }
            if (structureTicks <= 0) {
                refreshStructure(null);
                structureTicks = 20;
            } else {
                structureTicks--;
            }
            condition = "hydroponic_no_seed";
            return false;
        }

        CropCard card = resolveSeedCrop(seedStack);
        if (structureTicks <= 0) {
            refreshStructure(card);
            structureTicks = 20;
        } else {
            structureTicks--;
        }

        if (!hasGlass) {
            condition = "hydroponic_no_glass";
            return false;
        }
        if (!hasSubsoil) {
            condition = "hydroponic_no_soil";
            return false;
        }

        if (card instanceof NetherMetalCrop) {
            if (!NetherMetalCrop.hasFarmlandBed(world, pos)) {
                condition = "hydroponic_no_soil";
                return false;
            }
            if (visualCropStage(card) >= 2 && GreenhouseHeaterTile.warmthAt(world, pos) < NetherMetalCrop.MIN_WARMTH) {
                condition = "greenhouse_no_heat";
                return false;
            }
        }

        int waterCost = ManagerConfig.hydroponicWaterPerCycle;
        if (water.getFluidAmount() < waterCost) {
            condition = "hydroponic_no_water";
            return false;
        }

        boolean needsCatalyst = card instanceof BaseCropCard && ((BaseCropCard) card).requiresCatalyst();
        if (needsCatalyst && catalystCharges <= 0 && inventory.getStackInSlot(SLOT_CATALYST).isEmpty()) {
            condition = "hydroponic_no_catalyst";
            return false;
        }

        if (!hasOutputRoomForTick(card)) {
            condition = "no_space";
            return false;
        }

        int target = Math.max(1, workTicks) * PROGRESS_SCALE;
        if (progress < target) {
            if (!energy.useEnergy(euPerTick)) {
                condition = "no_energy";
                return false;
            }
            boolean heatActive = consumeHeat(ManagerConfig.hydroponicHeatPerTick);
            heatBonus = heatActive;
            int step = PROGRESS_SCALE + (heatActive ? 2 : 0) + (domeBonus ? 1 : 0);
            int prevStage = visualCropStage(card);
            progress = Math.min(target, progress + step);
            condition = "hydroponic_working";
            if (visualCropStage(card) != prevStage || progress % 20 == 0 || progress >= target) {
                markDirty();
                syncVisuals();
            }
        }

        if (progress >= target) {
            ItemStack drop = computeDrop(card, seedStack);
            if (!drop.isEmpty() && !canFitOutput(drop)) {
                condition = "no_space";
                return false;
            }
            water.drainInternal(waterCost, true);
            if (needsCatalyst) {
                if (catalystCharges <= 0) {
                    inventory.extractItem(SLOT_CATALYST, 1, false);
                    catalystCharges = ManagerConfig.catalyticCharges;
                }
                catalystCharges = Math.max(0, catalystCharges - 1);
            }
            if (!drop.isEmpty()) insertOutput(drop);
            progress = 0;
            markDirty();
            syncVisuals();
        }
        return true;
    }

    private boolean hasOutputRoomForTick(CropCard card) {
        if (card instanceof BaseCropCard) {
            ItemStack preview = ((BaseCropCard) card).previewGain();
            if (!preview.isEmpty()) return canFitOutput(preview);
        }
        for (int slot = SLOT_OUT_START; slot < SLOT_OUT_END; slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) return true;
        }
        return false;
    }

    private ItemStack computeDrop(CropCard card, ItemStack seedStack) {
        if (card instanceof BaseCropCard) {
            ItemStack preview = ((BaseCropCard) card).previewGain();
            if (!preview.isEmpty()) return preview;
        }
        int gr = 1, ga = 1, re = 1;
        if (seedStack.getItem() instanceof ICropSeed) {
            ICropSeed seed = (ICropSeed) seedStack.getItem();
            gr = seed.getGrowthFromStack(seedStack);
            ga = seed.getGainFromStack(seedStack);
            re = seed.getResistanceFromStack(seedStack);
        }
        VirtualCropTile virtual = new VirtualCropTile(
                world, pos, card, gr, ga, re, cachedSubsoil);
        ItemStack drop = card.getGain(virtual);
        return drop == null || drop.isEmpty() ? ItemStack.EMPTY : drop.copy();
    }

    private boolean canFitOutput(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int slot = SLOT_OUT_START; slot < SLOT_OUT_END && !remaining.isEmpty(); slot++) {
            remaining = inventory.insertItem(slot, remaining, true);
        }
        return remaining.isEmpty();
    }

    private void insertOutput(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int slot = SLOT_OUT_START; slot < SLOT_OUT_END && !remaining.isEmpty(); slot++) {
            remaining = inventory.insertItem(slot, remaining, false);
        }
    }

    public IItemHandler itemsForFace(@Nullable EnumFacing face) {
        return automationItems;
    }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing face) {
        return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || super.hasCapability(cap, face);
    }

    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing face) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(automationItems);
        if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(water);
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
        tag.setInteger("Water", water.getFluidAmount());
        tag.setInteger("WaterCap", water.getCapacity());
        tag.setBoolean("HasGlass", hasGlass);
        tag.setBoolean("HasSubsoil", hasSubsoil);
        tag.setBoolean("DomeBonus", domeBonus);
        tag.setBoolean("HeatBonus", heatBonus);
        tag.setInteger("CatalystCharges", catalystCharges);
        return tag;
    }

    @Override
    public void acceptGuiState(NBTTagCompound tag) {
        energy.setCapacity(tag.getDouble("Capacity"));
        energy.setSinkTier(Math.max(1, tag.getInteger("Tier")));
        energy.setEnergyStored(tag.getDouble("EU"));
        clientDuration = Math.max(1, tag.getInteger("Duration"));
        workTicks = clientDuration;
        progress = Math.max(0, tag.getInteger("Work"));
        euPerTick = tag.getDouble("Demand");
        condition = tag.getString("Condition");
        water.setCapacity(Math.max(1, tag.getInteger("WaterCap")));
        int amt = Math.max(0, Math.min(water.getCapacity(), tag.getInteger("Water")));
        water.setFluid(amt > 0 ? new FluidStack(FluidRegistry.WATER, amt) : null);
        hasGlass = tag.getBoolean("HasGlass");
        hasSubsoil = tag.getBoolean("HasSubsoil");
        domeBonus = tag.getBoolean("DomeBonus");
        heatBonus = tag.getBoolean("HeatBonus");
        catalystCharges = Math.max(0, tag.getInteger("CatalystCharges"));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        writePoweredNBT(tag);
        tag.setTag("WaterTank", water.writeToNBT(new NBTTagCompound()));
        tag.setInteger("CatalystCharges", catalystCharges);
        return tag;
    }

    @Override
    protected void setActive(boolean active) {
        super.setActive(active);
        HydroponicChamberPartBlock.syncActive(world, pos, active);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        water.setCapacity(ManagerConfig.hydroponicTankCapacity);
        water.readFromNBT(tag.getCompoundTag("WaterTank"));
        FluidStack w = water.getFluid();
        if (!water.canFillFluidType(w)) water.setFluid(null);
        else w.amount = Math.min(water.getCapacity(), w.amount);
        readPoweredNBT(tag);
        catalystCharges = Math.max(0, tag.getInteger("CatalystCharges"));
        int maxProgress = Math.max(1, workTicks) * PROGRESS_SCALE;
        progress = Math.max(0, Math.min(maxProgress, tag.getInteger("Work")));
        structureTicks = 0;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        NBTTagCompound tag = pkt.getNbtCompound();
        readFromNBT(tag);
        applyClientProgressTag(tag);
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
        applyClientProgressTag(tag);
    }

    private void applyClientProgressTag(NBTTagCompound tag) {
        if (tag.hasKey("Duration")) {
            workTicks = Math.max(1, tag.getInteger("Duration"));
        }
        int maxProgress = Math.max(1, workTicks) * PROGRESS_SCALE;
        progress = Math.max(0, Math.min(maxProgress, tag.getInteger("Work")));
    }

    public AxisAlignedBB renderBounds() {
        if (pos == null) return new AxisAlignedBB(0, 0, 0, 1, 29.8 / 16, 1);
        return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 29.8 / 16, pos.getZ() + 1.0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return renderBounds();
    }

    @Override
    EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{54, 54, 104, 122, 104, 122, 148, 148, 148, 148, 8, 54},
                new int[]{22, 62, 24, 24, 42, 42, 22, 40, 58, 76, 62, 42},
                slot -> slot < SLOT_OUT_START || slot >= SLOT_OUT_END,
                s -> isBattery(s) ? new int[]{SLOT_BATTERY, SLOT_BATTERY + 1}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{SLOT_UPG_START, SLOT_UPG_END}
                        : isValidSoilItem(s) ? new int[]{SLOT_SOIL, SLOT_SOIL + 1}
                        : s.getItem() == CropManager.CATALYTIC_FERTILIZER ? new int[]{SLOT_CATALYST, SLOT_CATALYST + 1}
                        : new int[]{SLOT_SEED, SLOT_SEED + 1});
    }
}
