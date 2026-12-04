package br.cropmanager;

import ic2.core.ref.FluidName;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.block.state.IBlockState;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Tier 3 Industrial Mixer, retaining the Weed-Ex fabricator's save ID.
 *
 * <p>Aceita upgrades IC2, bateria auxiliar, recipientes de fluido nos slots de entrada/saída e
 * preserva itens de layouts legados de 5 slots em {@code legacyDrops} para nunca descartar itens do jogador.
 */
public final class WeedExFabricatorTile extends PoweredMachineTile implements StorageMultiblock {
    public static final int EXTRACT_CAPACITY = 16000, WEED_CAPACITY = 16000, EXTRACT_PER_RECIPE = 1000;
    public static final int WEED_PER_RECIPE = 500, DURATION = 100, EU_PER_TICK = 5;
    public int clientDuration = ManagerConfig.fabricatorDuration;
    private boolean formed;
    @Nullable
    private EnumFacing formedFront;
    private int animationTicks, lidTicks, previousLidTicks;
    private boolean clientMixing;

    float mixingTime(float partialTicks) {
        return animationTicks + (clientMixing ? partialTicks : 0);
    }

    float lidAngle(float partialTicks) {
        return 14F * (previousLidTicks + (lidTicks - previousLidTicks) * partialTicks) / 5F;
    }

    private void tickAnimation() {
        boolean mixing = formed && world.getBlockState(pos).getValue(ManagerBlock.ACTIVE);
        if (clientMixing) animationTicks = (animationTicks + 1) % 40;
        clientMixing = mixing;
        previousLidTicks = lidTicks;
        lidTicks = mixing ? Math.max(0, lidTicks - 1) : Math.min(5, lidTicks + 1);
    }

    @Override
    public boolean isFormed() { return formed; }

    @Nullable
    private EnumFacing front() {
        if (world == null || pos == null || !world.isBlockLoaded(pos, false)) return null;
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == CropManager.WEED_EX_FABRICATOR ? state.getValue(ManagerBlock.FACING) : null;
    }

    void unformOnBreak() {
        EnumFacing f = formedFront != null ? formedFront : front();
        formed = false;
        formedFront = null;
        if (world != null && f != null) {
            IndustrialMixerStructure.linkCasings(world, pos, f, null);
        }
    }

    @Override
    public boolean containsCasing(BlockPos casingPos) {
        EnumFacing f = formedFront != null ? formedFront : front();
        return f != null && IndustrialMixerStructure.containsCasing(pos, f, casingPos);
    }

    @Override
    public boolean isExterior(BlockPos at, @Nullable EnumFacing side) {
        if (side == null) return true;
        BlockPos neighbor = at.offset(side);
        return !neighbor.equals(pos) && !containsCasing(neighbor);
    }

    @Override
    public void casingBroken(BlockPos casingPos) {
        if (!formed || !containsCasing(casingPos)) return;
        unformOnBreak();
        markDirty();
        if (world != null && pos != null && world.isBlockLoaded(pos, false)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public int comparatorSignal() {
        return formed ? StorageMultiblockSupport.comparatorSignal(weed.getFluidAmount(), weed.getCapacity()) : 0;
    }

    @Override
    public boolean openFromCasing(EntityPlayer player) {
        if (!formed || !usable(player)) return false;
        player.openGui(CropManager.instance, 8, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    @Override
    public boolean hasPortCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
    }

    @Nullable
    @Override
    public <T> T getPortCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluids);
        }
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(itemsForFace(side));
        }
        return null;
    }

    @Override
    public boolean usable(EntityPlayer player) {
        if (super.usable(player)) return true;
        if (!formed || isInvalid() || world == null || player.world != world
                || !world.isBlockLoaded(pos, false) || world.getTileEntity(pos) != this) {
            return false;
        }
        EnumFacing f = formedFront != null ? formedFront : front();
        if (f == null) return false;
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 3; z++) {
                for (int y = 0; y < 3; y++) {
                    BlockPos p = IndustrialMixerStructure.cell(pos, f, x, z, y);
                    if (player.getDistanceSq(p) <= 64 && world.isBlockLoaded(p, false)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override public void update() {
        if (world == null) return;
        if (world.isRemote) {
            tickAnimation();
            return;
        }
        validateStructureNow();
        super.update();
    }

    void validateStructureNow() {
        if (world == null || world.isRemote || pos == null) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != CropManager.WEED_EX_FABRICATOR) return;
        EnumFacing front = state.getValue(ManagerBlock.FACING);
        IndustrialMixerStructure.Validation validation = IndustrialMixerStructure.validate(world, pos, front);
        if (validation != IndustrialMixerStructure.Validation.DEFER) {
            boolean valid = validation == IndustrialMixerStructure.Validation.VALID;
            if (formed != valid) {
                formed = valid;
                formedFront = valid ? front : null;
                IndustrialMixerStructure.linkCasings(world, pos, front, valid ? pos : null);
                markDirty();
                world.notifyBlockUpdate(pos, state, state, 3);
            }
        }
    }

    @Override public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        tag.setBoolean("Formed", formed);
        return tag;
    }

    @Override public void handleUpdateTag(NBTTagCompound tag) {
        super.handleUpdateTag(tag);
        formed = tag.getBoolean("Formed");
    }

    @Override public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Formed", formed);
        return new SPacketUpdateTileEntity(pos, 0, tag);
    }

    @Override public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        formed = packet.getNbtCompound().getBoolean("Formed");
        world.markBlockRangeForRenderUpdate(pos.add(-2, 0, -2), pos.add(2, 2, 2));
    }

    @Override public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos.add(-2, 0, -2), pos.add(3, 3, 3));
    }

    public WeedExFabricatorTile() {
        super(ManagerConfig.fabricatorEnergyCapacity, ManagerConfig.fabricatorSinkTier,
                ManagerConfig.fabricatorDuration, ManagerConfig.fabricatorEuPerTick, "weedex_ready");
    }
    @Override protected ItemStackHandler machineInventory() { return inventory; }
    @Override protected int upgradeStartSlot() { return 4; }
    @Override protected int upgradeEndSlot() { return 8; }
    @Override protected int batterySlot() { return 8; }
    @Override protected int baseDuration() { return recipeDuration > 0 ? recipeDuration : ManagerConfig.fabricatorDuration; }
    @Override protected double baseEuPerTick() { return ManagerConfig.fabricatorEuPerTick; }
    @Override protected int baseEnergyCapacity() { return ManagerConfig.fabricatorEnergyCapacity; }
    @Override protected int baseSinkTier() { return ManagerConfig.fabricatorSinkTier; }
    public final FluidTank diluted = new FluidTank(16000) {
        @Override public boolean canFillFluidType(FluidStack fluid) {
            return IndustrialMixerRecipe.isAcceptedPrimaryFluid(fluid);
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };
    public final FluidTank extract = new FluidTank(ManagerConfig.fabricatorExtractCapacity) {
        @Override public boolean canFillFluidType(FluidStack fluid) {
            return IndustrialMixerRecipe.isAcceptedSecondaryFluid(fluid);
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };
    public final FluidTank weed = new FluidTank(ManagerConfig.fabricatorWeedCapacity) {
        @Override public boolean canFillFluidType(FluidStack fluid) {
            return IndustrialMixerRecipe.isAcceptedOutputFluid(fluid);
        }
        @Override protected void onContentsChanged() { markDirty(); }
    };
    /** Slots: primary fluid container, secondary fluid container, empty output container, processed containers, 4 IC2 upgrades, battery, 8 solid item inputs. */
    public static final int REDSTONE = 0, EXTRACT_IN = 1, BOTTLE_IN = 2, CONTAINER_OUT = 3;
    public static final int ITEM_IN_START = 9, ITEM_IN_END = 17;
    private final java.util.List<ItemStack> legacyDrops = new java.util.ArrayList<>();
    public final ItemStackHandler inventory = new ItemStackHandler(ITEM_IN_END) {
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!stack.isEmpty() && slot != CONTAINER_OUT && !isItemValid(slot, stack)) return stack;
            return super.insertItem(slot, stack, simulate);
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (slot == REDSTONE) {
                FluidStack fluid = fluidInSingleItem(stack);
                return fluid != null && IndustrialMixerRecipe.isAcceptedPrimaryFluid(fluid);
            }
            if (slot == EXTRACT_IN) return isExtractContainer(stack);
            if (slot == BOTTLE_IN) return isOutputContainer(stack);
            if (slot == 8) return isBattery(stack);
            if (slot >= ITEM_IN_START && slot < ITEM_IN_END) return IndustrialMixerRecipe.isAcceptedItem(stack);
            return slot >= 4 && slot < 8 && ManagerTile.isIc2Upgrade(stack);
        }
        @Override protected void onContentsChanged(int slot) { if (slot >= 4 && slot < 8) upgradesDirty = true; markDirty(); }
    };
    private final IFluidHandler fluids = new IFluidHandler() {
        @Override public IFluidTankProperties[] getTankProperties() {
            return new IFluidTankProperties[] {tankProperty(diluted, true, false), tankProperty(extract, true, false), tankProperty(weed, false, true)};
        }
        @Override public int fill(FluidStack resource, boolean execute) {
            if (resource == null) return 0;
            if (IndustrialMixerRecipe.isAcceptedPrimaryFluid(resource)) return diluted.fill(resource, execute);
            return IndustrialMixerRecipe.isAcceptedSecondaryFluid(resource) ? extract.fill(resource, execute) : 0;
        }
        @Override public FluidStack drain(FluidStack resource, boolean execute) {
            FluidStack current = weed.getFluid();
            return resource != null && current != null && resource.getFluid() == current.getFluid()
                    ? weed.drain(resource, execute) : null;
        }
        @Override public FluidStack drain(int amount, boolean execute) { return weed.drain(amount, execute); }
    };

    private boolean isOutputContainer(ItemStack stack) {
        if (stack.isEmpty()) return false;
        FluidStack current = weed.getFluid();
        Fluid sampleFluid = current != null && current.getFluid() != null ? current.getFluid() : FluidName.weed_ex.getInstance();
        FluidTank sample = new FluidTank(1000);
        sample.setFluid(new FluidStack(sampleFluid, 1000));
        return FluidUtil.tryFillContainer(stack, sample, 1000, null, false).isSuccess();
    }
    /** A container that holds a secondary fluid and can be emptied into the secondary tank. */
    private static boolean isExtractContainer(ItemStack stack) {
        if (stack.isEmpty()) return false;
        FluidStack fluid = fluidInSingleItem(stack);
        return fluid != null && IndustrialMixerRecipe.isAcceptedSecondaryFluid(fluid);
    }

    @Override protected boolean processMachineTick() {
        if (!legacyDrops.isEmpty()) {
            for (ItemStack stack : legacyDrops) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
            legacyDrops.clear(); markDirty();
        }
        if (!formed) { condition = "weedex_structure"; return false; }
        emptyFluidContainer(inventory, REDSTONE, CONTAINER_OUT, diluted);
        emptyFluidContainer(inventory, EXTRACT_IN, CONTAINER_OUT, extract);
        fillFluidContainer(inventory, BOTTLE_IN, CONTAINER_OUT, weed);
        return processRecipe();
    }

    private int recipeDuration;
    private String activeRecipe = "weed_ex";

    private boolean processRecipe() {
        IndustrialMixerRecipe.Recipe match = IndustrialMixerRecipe.findMatch(
                diluted, extract, inventory, ITEM_IN_START, ITEM_IN_END);
        if (match == null) {
            if (extract.getFluidAmount() > 0 && diluted.getFluidAmount() < 250) {
                resetRecipe("weedex_ingredients");
            } else if (diluted.getFluid() != null
                    && diluted.getFluid().getFluid() == CropManager.DILUTED_REDSTONE
                    && diluted.getFluidAmount() >= 250
                    && extract.getFluidAmount() < ManagerConfig.fabricatorExtractPerRecipe) {
                resetRecipe("weedex_extract");
            } else {
                resetRecipe("weedex_ready");
            }
            return false;
        }
        if (progress > 0 && !activeRecipe.equals(match.id)) progress = 0;
        activeRecipe = match.id;
        if (recipeDuration != match.duration) {
            recipeDuration = match.duration;
            recalculateUpgrades();
        }
        FluidStack output = match.output.copy();
        if (weed.fill(output, false) < output.amount) { condition = "weedex_output"; return false; }
        double stepEu = match.euPerTick * (euPerTick / Math.max(0.1, baseEuPerTick()));
        if (!energy.useEnergy(stepEu)) { condition = "weedex_energy"; return false; }
        condition = "weedex_working"; progress++; markDirty();
        if (progress >= workTicks) {
            match.consume(diluted, extract, inventory, ITEM_IN_START, ITEM_IN_END);
            weed.fill(output, true);
            progress = 0; condition = "weedex_ready"; markDirty();
        }
        return true;
    }

    private void resetRecipe(String reason) {
        condition = reason;
        if (progress != 0) {
            progress = 0;
            markDirty();
        }
    }

    private IItemHandler itemsForFace(@Nullable EnumFacing face) {
        return new IItemHandler() {
            @Override public int getSlots() { return inventory.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                boolean inputSlot = (slot >= 0 && slot < 3) || (slot >= ITEM_IN_START && slot < ITEM_IN_END);
                if (!inputSlot || !inventory.isItemValid(slot, stack)) return stack;
                return inventory.insertItem(slot, stack, simulate);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == CONTAINER_OUT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        };
    }
    @Override EquipmentLayout equipmentLayout() {
        return new EquipmentLayout(inventory, 126,
                new int[]{72, 28, 84, 116, 148, 148, 148, 148, 8, 92, 48, 66, 8, 182, 200, 182, 200},
                new int[]{32, 84, 84, 84, 22, 40, 58, 76, 62, 32, 84, 84, 84, 28, 28, 46, 46},
                CONTAINER_OUT, false,
                s -> isBattery(s) ? new int[]{8, 9}
                        : ManagerTile.isIc2Upgrade(s) ? new int[]{4, 8}
                        : fluidInSingleItem(s) != null || isOutputContainer(s) ? new int[]{0, 3}
                        : new int[]{ITEM_IN_START, ITEM_IN_END});
    }

    @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing face) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, face);
    }
    @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing face) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluids);
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(itemsForFace(face));
        return super.getCapability(capability, face);
    }
    @Override public NBTTagCompound guiState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Extract", extract.getFluidAmount());
        tag.setInteger("Weed", weed.getFluidAmount());
        tag.setInteger("Diluted", diluted.getFluidAmount());
        if (diluted.getFluid() != null && diluted.getFluid().getFluid() != null) {
            tag.setString("DilutedFluid", diluted.getFluid().getFluid().getName());
        }
        if (extract.getFluid() != null && extract.getFluid().getFluid() != null) {
            tag.setString("ExtractFluid", extract.getFluid().getFluid().getName());
        }
        if (weed.getFluid() != null && weed.getFluid().getFluid() != null) {
            tag.setString("WeedFluid", weed.getFluid().getFluid().getName());
        }
        if (diluted.getFluid() != null) tag.setTag("PrimaryStack", diluted.getFluid().writeToNBT(new NBTTagCompound()));
        if (weed.getFluid() != null) tag.setTag("OutputStack", weed.getFluid().writeToNBT(new NBTTagCompound()));
        tag.setInteger("DilutedCapacity", diluted.getCapacity());
        tag.setInteger("ExtractCapacity", extract.getCapacity());
        tag.setInteger("WeedCapacity", weed.getCapacity());
        tag.setDouble("EU", energy.getEnergyStored());
        tag.setDouble("Capacity", energy.getCapacity());
        tag.setInteger("Tier", energy.getSinkTier());
        tag.setInteger("Work", progress);
        tag.setInteger("Duration", workTicks);
        tag.setString("Condition", condition);
        return tag;
    }
    @Override public void acceptGuiState(NBTTagCompound tag) {
        if (tag.getInteger("DilutedCapacity") > 0) diluted.setCapacity(tag.getInteger("DilutedCapacity"));
        setTankFluid(diluted, tag.getString("DilutedFluid"), CropManager.DILUTED_REDSTONE, tag.getInteger("Diluted"));
        if (tag.getInteger("ExtractCapacity") > 0) extract.setCapacity(tag.getInteger("ExtractCapacity"));
        setTankFluid(extract, tag.getString("ExtractFluid"), CropManager.GRIN_EXTRACT, tag.getInteger("Extract"));
        if (tag.getInteger("WeedCapacity") > 0) weed.setCapacity(tag.getInteger("WeedCapacity"));
        Fluid weedFallback = FluidName.weed_ex.hasInstance() ? FluidName.weed_ex.getInstance() : null;
        setTankFluid(weed, tag.getString("WeedFluid"), weedFallback, tag.getInteger("Weed"));
        if (tag.hasKey("PrimaryStack")) diluted.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("PrimaryStack")));
        if (tag.hasKey("OutputStack")) weed.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("OutputStack")));
        energy.setCapacity(tag.getDouble("Capacity")); energy.setEnergyStored(tag.getDouble("EU")); energy.setSinkTier(Math.max(1, tag.getInteger("Tier")));
        progress = tag.getInteger("Work"); if (tag.getInteger("Duration") > 0) { clientDuration = tag.getInteger("Duration"); workTicks = clientDuration; } condition = tag.getString("Condition");
    }
    private static void setTankFluid(FluidTank tank, String fluidName, Fluid fallback, int amount) {
        if (amount <= 0) { tank.setFluid(null); return; }
        Fluid resolved = !fluidName.isEmpty() ? FluidRegistry.getFluid(fluidName) : null;
        if (resolved == null) resolved = fallback;
        tank.setFluid(resolved != null ? new FluidStack(resolved, Math.min(tank.getCapacity(), amount)) : null);
    }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag); energy.writeToNBT(tag); tag.setTag("Inventory", inventory.serializeNBT());
        tag.setTag("DilutedTank", diluted.writeToNBT(new NBTTagCompound()));
        tag.setTag("Extract", extract.writeToNBT(new NBTTagCompound())); tag.setTag("Weed", weed.writeToNBT(new NBTTagCompound())); tag.setInteger("Work", progress); tag.setInteger("Duration", workTicks);
        tag.setInteger("RecipeDuration", baseDuration());
        tag.setString("ActiveRecipe", activeRecipe);
        NBTTagList drops = new NBTTagList();
        for (ItemStack stack : legacyDrops) drops.appendTag(stack.writeToNBT(new NBTTagCompound()));
        if (drops.tagCount() > 0) tag.setTag("LegacyDrops", drops);
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        recipeDuration = Math.max(0, tag.getInteger("RecipeDuration"));
        activeRecipe = tag.hasKey("ActiveRecipe") ? tag.getString("ActiveRecipe") : "weed_ex";
        super.readFromNBT(tag); energy.readFromNBT(tag); double eu = energy.getEnergyStored();
        NBTTagCompound items = tag.getCompoundTag("Inventory").copy();
        legacyDrops.clear();
        NBTTagList savedDrops = tag.getTagList("LegacyDrops", 10);
        for (int i = 0; i < savedDrops.tagCount(); i++) { ItemStack stack = new ItemStack(savedDrops.getCompoundTagAt(i)); if (!stack.isEmpty()) legacyDrops.add(stack); }
        if (items.getInteger("Size") == 5) migrateFiveSlotInventory(items);
        else {
            items.setInteger("Size", ITEM_IN_END);
            inventory.deserializeNBT(items);
        }
        for (int slot = 0; slot <= 2; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && !inventory.isItemValid(slot, stack)) {
                legacyDrops.add(stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        extract.readFromNBT(tag.getCompoundTag("Extract")); weed.readFromNBT(tag.getCompoundTag("Weed"));
        FluidStack savedDiluted = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("DilutedTank"));
        diluted.setFluid(savedDiluted != null && IndustrialMixerRecipe.isAcceptedPrimaryFluid(savedDiluted)
                ? new FluidStack(savedDiluted, Math.min(diluted.getCapacity(), savedDiluted.amount)) : null);
        resizeTank(extract, ManagerConfig.fabricatorExtractCapacity); resizeTank(weed, ManagerConfig.fabricatorWeedCapacity);
        workTicks = Math.max(1, tag.hasKey("Duration") ? tag.getInteger("Duration") : ManagerConfig.fabricatorDuration);
        progress = tag.hasKey("DilutedTank") ? Math.max(0, Math.min(workTicks - 1, tag.getInteger("Work"))) : 0;
        upgradesDirty = true; recalculateUpgrades();
        energy.setEnergyStored(Double.isFinite(eu) ? Math.max(0, Math.min(energy.getCapacity(), eu)) : 0);
        if (extract.getFluid() != null && !IndustrialMixerRecipe.isAcceptedSecondaryFluid(extract.getFluid())) extract.setFluid(null);
    }
    /** Alpha3-6 layout: 0 unused, 1 redstone, 2 extract container, 3 Weed-Ex container, 4 output. */
    private void migrateFiveSlotInventory(NBTTagCompound items) {
        ItemStackHandler old = new ItemStackHandler(5); old.deserializeNBT(items);
        for (int slot = 0; slot < 4; slot++) inventory.setStackInSlot(slot, ItemStack.EMPTY);
        int[] target = {-1, REDSTONE, -1, BOTTLE_IN, CONTAINER_OUT};
        for (int slot = 0; slot < 5; slot++) {
            ItemStack stack = old.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            if (target[slot] >= 0) inventory.setStackInSlot(target[slot], stack.copy());
            else legacyDrops.add(stack.copy()); // never delete items whose old slot no longer exists
        }
    }
    @Override public void dropContents() {
        for (ItemStack stack : legacyDrops) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
        legacyDrops.clear();
        dropHandler(inventory);
    }
}
