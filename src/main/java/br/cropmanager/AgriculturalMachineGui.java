package br.cropmanager;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class AgriculturalMachineGui extends GuiContainer {
    private final FarmTile machine;
    private ThemeToggleButton themeButton;

    AgriculturalMachineGui(InventoryPlayer player, FarmTile machine) {
        super(new EuWifiContainer(player, machine));
        this.machine = machine;
        ySize = 176;
    }

    @Override public void initGui() {
        super.initGui();
        themeButton = new ThemeToggleButton(guiLeft + xSize - 16, guiTop + 5);
        buttonList.add(themeButton);
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == ThemeToggleButton.ID) { FarmGuiStyle.toggleTheme(); return; }
        super.actionPerformed(button);
    }

    @Override public void drawScreen(int x, int y, float tick) {
        drawDefaultBackground();
        super.drawScreen(x, y, tick);
        renderHoveredToolTip(x, y);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, x, y);
    }

    @Override protected void drawGuiContainerBackgroundLayer(float tick, int x, int y) {
        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        for (net.minecraft.inventory.Slot slot : inventorySlots.inventorySlots) {
            FarmGuiStyle.slot(guiLeft + slot.xPos, guiTop + slot.yPos);
        }
    }

    @Override protected void drawGuiContainerForegroundLayer(int x, int y) {
        int titleColor = FarmGuiStyle.ink();
        int waterColor = FarmGuiStyle.darkTheme() ? 0x80caff : 0x1d6a96;
        int gasColor = FarmGuiStyle.darkTheme() ? 0x9aea64 : 0x487a22;
        int energyColor = FarmGuiStyle.darkTheme() ? 0xffd65a : 0x9c6500;
        if (machine instanceof BiogasSprayerTile) {
            BiogasSprayerTile sprayer = (BiogasSprayerTile) machine;
            fontRenderer.drawString(I18n.format("tile.cropmanager.biogas_sprayer.name"), 8, 8, titleColor);
            fontRenderer.drawString(I18n.format("cropmanager.biogas_sprayer.gas", sprayer.gas.getFluidAmount()), 8, 30, gasColor);
            fontRenderer.drawString(I18n.format("cropmanager.biogas_sprayer.water", sprayer.water.getFluidAmount()), 8, 50, waterColor);
            return;
        }
        BiogasGeneratorTile generator = (BiogasGeneratorTile) machine;
        fontRenderer.drawString(I18n.format("tile.cropmanager.biogas_generator.name"), 8, 8, titleColor);
        fontRenderer.drawString(I18n.format(generator.isFormed() ? "cropmanager.biogas_generator.ready"
                : "cropmanager.biogas_generator.incomplete"), 8, 28, titleColor);
        fontRenderer.drawString(I18n.format("cropmanager.biogas_generator.gas", generator.gas.getFluidAmount()), 8, 43, gasColor);
        fontRenderer.drawString(I18n.format("cropmanager.biogas_generator.energy",
                generator.displayedEnergy(), BiogasGeneratorTile.BUFFER), 8, 58, energyColor);
    }
}
