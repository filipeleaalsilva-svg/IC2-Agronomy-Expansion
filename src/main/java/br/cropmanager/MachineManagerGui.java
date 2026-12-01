package br.cropmanager;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class MachineManagerGui extends GuiContainer {
    private static final int FIRST_ROW = 32;
    private static final int ROW_HEIGHT = 30;
    private static final int BUTTON_BASE = 100;
    private final MachineManagerTile machine;
    private ThemeToggleButton themeButton;

    MachineManagerGui(InventoryPlayer player, MachineManagerTile tile) {
        super(new EquipmentContainer(player, tile));
        machine = tile;
        ySize = 208;
    }

    @Override public void initGui() {
        super.initGui();
        themeButton = new ThemeToggleButton(guiLeft + xSize - 16, guiTop + 5);
        buttonList.add(themeButton);
        for (int slot = 0; slot < MachineManagerTile.SLOT_COUNT; slot++) {
            int y = guiTop + FIRST_ROW + slot * ROW_HEIGHT + 11;
            buttonList.add(new FarmButton(BUTTON_BASE + slot, guiLeft + 8, y, 83, 14, ""));
            buttonList.add(new FarmButton(BUTTON_BASE + MachineManagerTile.UNLINK_ACTION + slot,
                    guiLeft + 106, y, 62, 14, tr("unlink")));
        }
    }

    @Override protected void actionPerformed(GuiButton button) {
        if (button.id == ThemeToggleButton.ID) { FarmGuiStyle.toggleTheme(); return; }
        ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.Action(machine, inventorySlots.windowId, button.id - BUTTON_BASE));
    }

    @Override public void drawScreen(int x, int y, float ticks) {
        drawDefaultBackground();
        NBTTagList rows = machine.clientState().getTagList("MachineSlots", 10);
        for (GuiButton button : buttonList) {
            if (button.id == ThemeToggleButton.ID) continue;
            int action = button.id - BUTTON_BASE;
            boolean modeButton = action < MachineManagerTile.UNLINK_ACTION;
            NBTTagCompound row = rows.getCompoundTagAt(modeButton ? action : action - MachineManagerTile.UNLINK_ACTION);
            button.enabled = row.hasKey("Target", 4);
            if (modeButton) button.displayString = tr("mode_" + row.getInteger("Mode"));
        }
        super.drawScreen(x, y, ticks);
        renderHoveredToolTip(x, y);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, x, y);
        for (int slot = 0; slot < MachineManagerTile.SLOT_COUNT; slot++) {
            NBTTagCompound row = rows.getCompoundTagAt(slot);
            if (row.hasKey("Target", 4) && isPointInRegion(8, FIRST_ROW + slot * ROW_HEIGHT, 160, 10, x, y)) {
                BlockPos target = BlockPos.fromLong(row.getLong("Target"));
                drawHoveringText(tr("coordinates", target.getX(), target.getY(), target.getZ()), x, y);
            }
        }
    }

    @Override protected void drawGuiContainerBackgroundLayer(float ticks, int x, int y) {
        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        for (Slot slot : inventorySlots.inventorySlots) FarmGuiStyle.slot(guiLeft + slot.xPos, guiTop + slot.yPos);
    }

    @Override protected void drawGuiContainerForegroundLayer(int x, int y) {
        FarmGuiStyle.title(fontRenderer, I18n.format("tile.cropmanager.machine_manager.name"), 8, 7, 148);
        NBTTagCompound state = machine.clientState();
        boolean powered = state.getBoolean("InputPowered");
        fontRenderer.drawString(tr(powered ? "signal_on" : "signal_off"), 8, 19,
                powered ? FarmGuiStyle.goodInk() : FarmGuiStyle.mutedInk());
        NBTTagList rows = state.getTagList("MachineSlots", 10);
        for (int slot = 0; slot < MachineManagerTile.SLOT_COUNT; slot++) {
            NBTTagCompound row = rows.getCompoundTagAt(slot);
            int yRow = FIRST_ROW + slot * ROW_HEIGHT;
            if (!row.hasKey("Target", 4)) {
                fontRenderer.drawString(tr("empty", slot + 1), 8, yRow, FarmGuiStyle.mutedInk());
                continue;
            }
            String status = row.getString("Status");
            String statusLabel = tr(status);
            int statusX = 168 - fontRenderer.getStringWidth(statusLabel);
            String name = row.hasKey("Name", 8) ? I18n.format(row.getString("Name")) : tr("target", slot + 1);
            fontRenderer.drawString(fontRenderer.trimStringToWidth(name, statusX - 13), 8, yRow, FarmGuiStyle.ink());
            fontRenderer.drawString(statusLabel, statusX, yRow, "running".equals(status) ? FarmGuiStyle.goodInk()
                    : "ready".equals(status) ? FarmGuiStyle.mutedInk() : FarmGuiStyle.warningInk());
        }
    }

    private static String tr(String key, Object... args) {
        return I18n.format("cropmanager.machine_manager_" + key, args);
    }
}
