package br.cropmanager;

import br.cropmanager.crop.CropRegistry;
import ic2.api.crops.CropCard;
import ic2.api.crops.ICropSeed;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandler;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import static org.junit.Assert.*;

public final class GeneTransposerTest {
    private static FakeSeedItem FAKE_SEED;
    private static final Map<String, CropCard> CROPS = new HashMap<>();

    private static final class FakeSeedItem extends Item implements ICropSeed {
        @Override public CropCard getCropFromStack(ItemStack stack) {
            return CROPS.get(tag(stack).getString("crop"));
        }
        @Override public void setCropFromStack(ItemStack stack, CropCard crop) {
            if (crop != null) tag(stack).setString("crop", crop.getId());
        }
        @Override public int getGrowthFromStack(ItemStack stack) { return tag(stack).getInteger("gr"); }
        @Override public void setGrowthFromStack(ItemStack stack, int v) { tag(stack).setInteger("gr", v); }
        @Override public int getGainFromStack(ItemStack stack) { return tag(stack).getInteger("ga"); }
        @Override public void setGainFromStack(ItemStack stack, int v) { tag(stack).setInteger("ga", v); }
        @Override public int getResistanceFromStack(ItemStack stack) { return tag(stack).getInteger("re"); }
        @Override public void setResistanceFromStack(ItemStack stack, int v) { tag(stack).setInteger("re", v); }
        @Override public int getScannedFromStack(ItemStack stack) { return tag(stack).getInteger("scan"); }
        @Override public void setScannedFromStack(ItemStack stack, int v) { tag(stack).setInteger("scan", v); }
        @Override public void incrementScannedFromStack(ItemStack stack) { setScannedFromStack(stack, getScannedFromStack(stack) + 1); }
        private static NBTTagCompound tag(ItemStack s) {
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            return s.getTagCompound();
        }
    }

    @BeforeClass
    public static void boot() {
        Bootstrap.register();
        if (TileEntity.getKey(GeneTransposerTile.class) == null) {
            TileEntity.register("cropmanager:gene_transposer", GeneTransposerTile.class);
        }
        CROPS.put(CropRegistry.IRID_MOSS.getId(), CropRegistry.IRID_MOSS);
        CROPS.put(CropRegistry.GRINBLOOM.getId(), CropRegistry.GRINBLOOM);
        FAKE_SEED = new FakeSeedItem();
    }

    private static ItemStack makeSeed(CropCard card, int scan, int gr, int ga, int re) {
        ItemStack s = new ItemStack(FAKE_SEED);
        FAKE_SEED.setCropFromStack(s, card);
        FAKE_SEED.setScannedFromStack(s, scan);
        FAKE_SEED.setGrowthFromStack(s, gr);
        FAKE_SEED.setGainFromStack(s, ga);
        FAKE_SEED.setResistanceFromStack(s, re);
        return s;
    }

    private static GeneTransposerTile newTile() {
        GeneTransposerTile tile = new GeneTransposerTile();
        tile.setWorld(Mockito.mock(World.class));
        return tile;
    }

    // C1: Full processing cycle in all 3 modes + donor destruction + safeGrowthCap
    @Test
    public void fullCycleStatsModeConsumesDonorAndClampsGrowthWhenSafeCapEnabled() {
        GeneTransposerTile tile = newTile();
        tile.energy.setEnergyStored(10000);
        tile.mode = GeneTransposerTile.MODE_STATS;
        tile.safeGrowthCap = true;
        tile.inventory.setStackInSlot(0, makeSeed(CropRegistry.IRID_MOSS, 4, 28, 31, 10));
        tile.inventory.setStackInSlot(1, makeSeed(CropRegistry.GRINBLOOM, 1, 2, 3, 4));
        tile.inventory.setStackInSlot(2, new ItemStack(CropManager.MUTAGENIC_POWDER, 2));

        double initialEu = tile.energy.getEnergyStored();
        for (int i = 0; i < ManagerConfig.transposerDuration; i++) {
            assertTrue(tile.processTick());
        }

        assertEquals(initialEu - ManagerConfig.transposerDuration * ManagerConfig.transposerEuPerTick,
                tile.energy.getEnergyStored(), 1e-6);
        assertTrue("Donor seed must be destroyed on completion", tile.inventory.getStackInSlot(0).isEmpty());
        assertTrue("Target seed must be consumed", tile.inventory.getStackInSlot(1).isEmpty());
        assertEquals(1, tile.inventory.getStackInSlot(2).getCount());
        assertEquals("transposer_ready", tile.condition);

        ItemStack out = tile.inventory.getStackInSlot(3);
        assertFalse(out.isEmpty());
        assertSame(CropRegistry.GRINBLOOM, FAKE_SEED.getCropFromStack(out));
        assertEquals(CrossBreedingHelper.SAFE_MAX_GROWTH, FAKE_SEED.getGrowthFromStack(out));
        assertEquals(31, FAKE_SEED.getGainFromStack(out));
        assertEquals(10, FAKE_SEED.getResistanceFromStack(out));
        assertEquals(4, FAKE_SEED.getScannedFromStack(out));
    }

    @Test
    public void speciesAndFullCloneModesAndUncappedGrowthWorkCorrectly() {
        ItemStack donor = makeSeed(CropRegistry.IRID_MOSS, 4, 29, 30, 5);
        ItemStack target = makeSeed(CropRegistry.GRINBLOOM, 2, 11, 12, 13);

        ItemStack speciesOut = GeneTransposerTile.buildResult(donor, target, GeneTransposerTile.MODE_SPECIES, true);
        assertSame(CropRegistry.IRID_MOSS, FAKE_SEED.getCropFromStack(speciesOut));
        assertEquals(11, FAKE_SEED.getGrowthFromStack(speciesOut));
        assertEquals(12, FAKE_SEED.getGainFromStack(speciesOut));
        assertEquals(13, FAKE_SEED.getResistanceFromStack(speciesOut));
        assertEquals(4, FAKE_SEED.getScannedFromStack(speciesOut));

        ItemStack fullOut = GeneTransposerTile.buildResult(donor, target, GeneTransposerTile.MODE_FULL, false);
        assertSame(CropRegistry.IRID_MOSS, FAKE_SEED.getCropFromStack(fullOut));
        assertEquals(29, FAKE_SEED.getGrowthFromStack(fullOut));
        assertEquals(30, FAKE_SEED.getGainFromStack(fullOut));
        assertEquals(5, FAKE_SEED.getResistanceFromStack(fullOut));
        assertEquals(4, FAKE_SEED.getScannedFromStack(fullOut));
    }

    // C2: Stall, abort, unscanned donor, missing reagent, low EU, full output
    @Test
    public void stallsOnUnscannedDonorMissingReagentLowEuFullOutputAndResetsMidCycle() {
        GeneTransposerTile tile = newTile();
        tile.energy.setEnergyStored(10000);
        tile.inventory.setStackInSlot(0, makeSeed(CropRegistry.IRID_MOSS, 3, 20, 20, 5));
        tile.inventory.setStackInSlot(1, makeSeed(CropRegistry.GRINBLOOM, 4, 1, 1, 1));
        tile.inventory.setStackInSlot(2, new ItemStack(CropManager.MUTAGENIC_POWDER, 1));

        assertFalse(tile.processTick());
        assertEquals("transposer_unscanned", tile.condition);
        assertEquals(10000, tile.energy.getEnergyStored(), 1e-6);

        // Fix donor scan, remove reagent
        tile.inventory.setStackInSlot(0, makeSeed(CropRegistry.IRID_MOSS, 4, 20, 20, 5));
        tile.inventory.setStackInSlot(2, ItemStack.EMPTY);
        assertFalse(tile.processTick());
        assertEquals("transposer_reagent", tile.condition);
        assertEquals(10000, tile.energy.getEnergyStored(), 1e-6);

        // Add reagent, block output with incompatible stack
        tile.inventory.setStackInSlot(2, new ItemStack(CropManager.MUTAGENIC_POWDER, 1));
        tile.inventory.setStackInSlot(3, new ItemStack(Items.APPLE, 1));
        assertFalse(tile.processTick());
        assertEquals("no_space", tile.condition);
        assertEquals(10000, tile.energy.getEnergyStored(), 1e-6);

        // Clear output, drain EU -> no_energy
        tile.inventory.setStackInSlot(3, ItemStack.EMPTY);
        tile.energy.setEnergyStored(0);
        assertFalse(tile.processTick());
        assertEquals("no_energy", tile.condition);
        assertEquals(0, tile.progress);

        // Supply EU, advance 5 ticks, then remove donor mid-cycle -> resets progress cleanly
        tile.energy.setEnergyStored(5000);
        for (int i = 0; i < 5; i++) assertTrue(tile.processTick());
        assertEquals(5, tile.progress);
        tile.inventory.setStackInSlot(0, ItemStack.EMPTY);
        assertFalse(tile.processTick());
        assertEquals(0, tile.progress);
        assertEquals("transposer_input", tile.condition);
    }

    // C3: IC2 Energy, Upgrades, Controls & NaN Recovery
    @Test
    public void supportsIc2EnergyContractControlsAndRecoversNaN() {
        GeneTransposerTile tile = newTile();
        assertTrue(tile.isSupportMachine());
        assertNotNull(tile.energySink());
        assertFalse(tile.inventory.isItemValid(4, new ItemStack(Items.APPLE)));
        assertFalse(tile.inventory.isItemValid(8, new ItemStack(Items.APPLE)));

        tile.progress = 42;
        tile.control(240, null);
        assertEquals(GeneTransposerTile.MODE_SPECIES, tile.mode);
        assertEquals(0, tile.progress);
        tile.control(240, null);
        assertEquals(GeneTransposerTile.MODE_FULL, tile.mode);
        tile.control(240, null);
        assertEquals(GeneTransposerTile.MODE_STATS, tile.mode);
        tile.control(241, null);
        assertFalse(tile.safeGrowthCap);

        NBTTagCompound bad = tile.writeToNBT(new NBTTagCompound());
        bad.setDouble("EU", Double.NaN);
        bad.setInteger("Mode", 99);
        GeneTransposerTile loaded = newTile();
        loaded.readFromNBT(bad);
        assertEquals(0.0, loaded.energy.getEnergyStored(), 0.0);
        assertEquals(GeneTransposerTile.MODE_STATS, loaded.mode);
    }

    // C4: 6-Face + null Automation
    @Test
    public void automationFiltersInputsAndOnlyExtractsOutputAcrossAllFaces() {
        GeneTransposerTile tile = newTile();
        tile.inventory.setStackInSlot(3, makeSeed(CropRegistry.GRINBLOOM, 4, 20, 20, 5));

        EnumFacing[] faces = {null, EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST};
        for (EnumFacing face : faces) {
            IItemHandler h = tile.itemsForFace(face);
            assertFalse("Slot 0 rejects unscanned seed", h.insertItem(0, makeSeed(CropRegistry.IRID_MOSS, 2, 10, 10, 5), true).isEmpty());
            assertTrue("Slot 0 accepts scanned seed", h.insertItem(0, makeSeed(CropRegistry.IRID_MOSS, 4, 10, 10, 5), true).isEmpty());
            assertTrue("Slot 1 accepts any seed", h.insertItem(1, makeSeed(CropRegistry.GRINBLOOM, 0, 1, 1, 1), true).isEmpty());
            assertTrue("Slot 2 accepts mutagenic powder", h.insertItem(2, new ItemStack(CropManager.MUTAGENIC_POWDER), true).isEmpty());
            assertFalse("Slot 2 rejects non-reagent", h.insertItem(2, new ItemStack(Items.APPLE), true).isEmpty());
            assertFalse("Output slot blocks insertion", h.insertItem(3, makeSeed(CropRegistry.GRINBLOOM, 4, 1, 1, 1), true).isEmpty());
            assertFalse("Upgrade slot blocks insertion", h.insertItem(4, new ItemStack(Items.APPLE), true).isEmpty());
            assertFalse("Battery slot blocks insertion", h.insertItem(8, new ItemStack(Items.APPLE), true).isEmpty());

            assertTrue("Input slots block extraction", h.extractItem(0, 1, true).isEmpty());
            assertTrue("Target slot blocks extraction", h.extractItem(1, 1, true).isEmpty());
            assertTrue("Reagent slot blocks extraction", h.extractItem(2, 1, true).isEmpty());
            assertTrue("Upgrade slot blocks extraction", h.extractItem(4, 1, true).isEmpty());
            assertTrue("Battery slot blocks extraction", h.extractItem(8, 1, true).isEmpty());
            assertFalse("Output slot allows extraction", h.extractItem(3, 1, true).isEmpty());
        }
    }

    // C5: NBT & GUI Sync Round-Trip
    @Test
    public void nbtAndGuiStateRoundTripFaithfully() {
        GeneTransposerTile tile = newTile();
        tile.energy.setEnergyStored(12345);
        tile.progress = 77;
        tile.mode = GeneTransposerTile.MODE_FULL;
        tile.safeGrowthCap = false;
        tile.condition = "transposer_working";

        NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
        GeneTransposerTile fromNbt = newTile();
        fromNbt.readFromNBT(saved);
        assertEquals(12345.0, fromNbt.energy.getEnergyStored(), 1e-6);
        assertEquals(77, fromNbt.progress);
        assertEquals(GeneTransposerTile.MODE_FULL, fromNbt.mode);
        assertFalse(fromNbt.safeGrowthCap);

        GeneTransposerTile client = newTile();
        client.acceptGuiState(tile.guiState());
        assertEquals(12345.0, client.energy.getEnergyStored(), 1e-6);
        assertEquals(77, client.progress);
        assertEquals(GeneTransposerTile.MODE_FULL, client.mode);
        assertFalse(client.safeGrowthCap);
        assertEquals("transposer_working", client.condition);
        assertTrue(client.clientDuration >= 1);
        assertTrue(client.energy.getSinkTier() >= 1);
    }
}
