package br.cropmanager;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BasicCropManagerTest {

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
        if (net.minecraft.tileentity.TileEntity.getKey(ManagerTile.class) == null) {
            net.minecraft.tileentity.TileEntity.register("cropmanager:crop_manager", ManagerTile.class);
        }
        if (net.minecraft.tileentity.TileEntity.getKey(AdvancedManagerTile.class) == null) {
            net.minecraft.tileentity.TileEntity.register("cropmanager:advanced_crop_manager", AdvancedManagerTile.class);
        }
        if (!ForgeRegistries.ITEMS.containsKey(CropManager.WIRELESS_EU.getRegistryName())) {
            ForgeRegistries.ITEMS.register(CropManager.WIRELESS_EU);
        }
        if (!ForgeRegistries.ITEMS.containsKey(CropManager.WEED_KILLER.getRegistryName())) {
            ForgeRegistries.ITEMS.register(CropManager.WEED_KILLER);
        }
    }

    @Test
    public void basicManagerEnforcesFixed9x9AreaAnd10kTanksAndNoMonitorLink() {
        ManagerTile basic = new ManagerTile();
        assertFalse(basic.advanced);
        assertEquals(4, basic.radius);
        assertEquals(9, basic.radius * 2 + 1);
        assertEquals(0, basic.offsetX);
        assertEquals(0, basic.offsetY);
        assertEquals(0, basic.offsetZ);
        assertEquals(10000, basic.tankCapacity());
        assertEquals(10000, basic.water.getCapacity());
        assertEquals(10000, basic.weed.getCapacity());

        // Area and offset controls must be rejected on the basic tier
        assertFalse(basic.control(210, null));
        assertFalse(basic.control(240, null));
        basic.settings(10, 1, 15, 3, 2, -3);
        assertEquals(4, basic.radius);
        assertEquals(0, basic.offsetX);
        assertEquals(0, basic.offsetY);
        assertEquals(0, basic.offsetZ);

        // Basic manager cannot be linked to Agricultural Monitor; Advanced can
        assertFalse(MonitorTile.supported(basic));
        assertTrue(MonitorTile.supported(new AdvancedManagerTile()));
    }

    @Test
    public void basicManagerHasExactlyTwoUpgradeSlotsInTileAndContainer() {
        ManagerTile basic = new ManagerTile();
        ManagerTile advanced = new AdvancedManagerTile();
        assertEquals(2, basic.upgradeSlotCount());
        assertEquals(4, advanced.upgradeSlotCount());

        ItemStack wirelessEu = new ItemStack(CropManager.WIRELESS_EU);
        assertTrue(basic.inventory.isItemValid(18, wirelessEu));
        assertTrue(basic.inventory.isItemValid(19, wirelessEu));
        assertFalse(basic.inventory.isItemValid(20, wirelessEu));
        assertFalse(basic.inventory.isItemValid(21, wirelessEu));
        assertEquals(1, basic.inventory.insertItem(20, wirelessEu.copy(), false).getCount());
        assertTrue(basic.inventory.getStackInSlot(20).isEmpty());

        // Advanced still accepts all 4 upgrade slots
        assertTrue(advanced.inventory.isItemValid(20, wirelessEu));
        assertTrue(advanced.inventory.isItemValid(21, wirelessEu));

        // Container exposes 24 machine slots + 36 player slots = 60 for basic, 62 for advanced
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        InventoryPlayer inv = new InventoryPlayer(player);
        ManagerContainer basicContainer = new ManagerContainer(inv, basic);
        ManagerContainer advContainer = new ManagerContainer(inv, advanced);
        assertEquals(60, basicContainer.inventorySlots.size());
        assertEquals(62, advContainer.inventorySlots.size());

        // Shift-clicking an upgrade from player inventory into basic container lands in slot 18, not 20
        inv.setInventorySlotContents(0, wirelessEu.copy());
        int hotbarIndex = 24 + 27;
        basicContainer.transferStackInSlot(player, hotbarIndex);
        assertFalse(basic.inventory.getStackInSlot(18).isEmpty());
        assertTrue(basic.inventory.getStackInSlot(20).isEmpty());
    }

    @Test
    public void legacyUpgradesReachOutputsAndSurviveAFullInventoryExactlyOnce() {
        ManagerTile legacy = new ManagerTile();
        ItemStack upgrade = new ItemStack(CropManager.WIRELESS_EU);
        upgrade.setStackDisplayName("Legacy");
        for (int i = ManagerTile.OUTPUT_START + 1; i < ManagerTile.OUTPUT_END; i++) {
            legacy.inventory.setStackInSlot(i, new ItemStack(Items.APPLE, 64));
        }
        legacy.inventory.setStackInSlot(20, upgrade.copy());
        ItemStack second = upgrade.copy();
        second.setStackDisplayName("Overflow");
        legacy.inventory.setStackInSlot(21, second);
        ManagerTile restored = new ManagerTile();
        restored.readFromNBT(legacy.writeToNBT(new NBTTagCompound()));
        assertTrue(restored.inventory.getStackInSlot(20).isEmpty());
        assertTrue(restored.inventory.getStackInSlot(21).isEmpty());
        assertEquals("Legacy", restored.inventory.getStackInSlot(ManagerTile.OUTPUT_START).getDisplayName());
        NBTTagCompound saved = restored.writeToNBT(new NBTTagCompound());
        restored.readFromNBT(saved);
        net.minecraft.nbt.NBTTagList pending = restored.writeToNBT(new NBTTagCompound()).getTagList("Pending", 10);
        assertEquals(1, pending.tagCount());
        assertEquals("Overflow", new ItemStack(pending.getCompoundTagAt(0)).getDisplayName());
        assertEquals(1, pending.getCompoundTagAt(0).getInteger("PendingCount"));
    }

    @Test
    public void basicManagerNbtRoundTripPreservesFixedBoundsAndRecoversNaN() {
        ManagerTile basic = new ManagerTile();
        NBTTagCompound tag = basic.writeToNBT(new NBTTagCompound());
        tag.setInteger("Radius", 12);
        tag.setInteger("OffsetX", 5);
        tag.getCompoundTag("IC2BasicSink").setDouble("energy", Double.NaN);

        ManagerTile restored = new ManagerTile();
        restored.readFromNBT(tag);
        assertEquals(4, restored.radius);
        assertEquals(0, restored.offsetX);
        assertEquals(0.0, restored.getEnergy(), 0.0);
        assertEquals(10000, restored.water.getCapacity());
        assertEquals(10000, restored.weed.getCapacity());
    }
}
