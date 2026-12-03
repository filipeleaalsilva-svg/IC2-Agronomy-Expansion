package br.cropmanager;

import java.io.IOException;
import java.util.Arrays;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class WeedExFactoryGui extends GuiContainer {
    private final WeedExFactoryMachineTile machine;
    private ThemeToggleButton themeButton;

    WeedExFactoryGui(InventoryPlayer player, WeedExFactoryMachineTile machine) {
        super(new EquipmentContainer(player, machine));
        this.machine = machine;
        this.xSize = 176;
        this.ySize = 208;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(new FarmButton(12, guiLeft + xSize - 18, guiTop + 5, 10, 10, "i"));
        themeButton = new ThemeToggleButton(guiLeft + xSize - 30, guiTop + 5);
        buttonList.add(themeButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == ThemeToggleButton.ID) {
            FarmGuiStyle.toggleTheme();
            return;
        }
        super.actionPerformed(button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, mouseX, mouseY);
        for (GuiButton b : buttonList) {
            if (b.id == 12 && b.visible && b.isMouseOver()) {
                drawHoveringText(Arrays.asList(
                        ManagerGui.tr("compatible_upgrades"),
                        ManagerGui.tr("upgrade_overclocker"),
                        ManagerGui.tr("upgrade_storage"),
                        ManagerGui.tr("upgrade_transformer"),
                        ManagerGui.tr("wireless_eu_help")), mouseX, mouseY);
            }
        }
        drawTooltips(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        for (Slot slot : inventorySlots.inventorySlots) {
            FarmGuiStyle.slot(guiLeft + slot.xPos, guiTop + slot.yPos);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.format(titleKey());
        FarmGuiStyle.title(fontRenderer, title, 8, 7, 134);
        double euRatio = machine.energy.getEnergyStored() / Math.max(1.0, machine.energy.getCapacity());
        FarmGuiStyle.bolt(13, 44, euRatio);

        if (machine instanceof WeedExCrusherTile) {
            WeedExCrusherTile t = (WeedExCrusherTile) machine;
            drawTank(28, 28, 20, 50, t.water);
            drawTank(114, 28, 20, 50, t.slurry);
            drawProgressBar(72, 48, 38, t.progress, t.clientDuration);
        } else if (machine instanceof WeedExPrimaryReactorTile) {
            WeedExPrimaryReactorTile t = (WeedExPrimaryReactorTile) machine;
            drawTank(28, 28, 20, 50, t.input);
            drawTank(50, 28, 20, 50, t.water);
            drawTank(114, 28, 20, 50, t.output);
            drawProgressBar(74, 48, 36, t.progress, t.clientDuration);
        } else if (machine instanceof WeedExMaturationReactorTile) {
            WeedExMaturationReactorTile t = (WeedExMaturationReactorTile) machine;
            drawTank(28, 28, 20, 50, t.input);
            drawTank(114, 28, 20, 50, t.output);
            drawProgressBar(72, 48, 38, t.progress, t.clientDuration);
        } else if (machine instanceof WeedExSynthesizerTile) {
            WeedExSynthesizerTile t = (WeedExSynthesizerTile) machine;
            drawTank(28, 28, 20, 50, t.input);
            drawTank(114, 28, 20, 50, t.weed);
            drawProgressBar(72, 48, 38, t.progress, t.clientDuration);
        } else if (machine instanceof WeedExPressurizerTile) {
            WeedExPressurizerTile t = (WeedExPressurizerTile) machine;
            drawTank(66, 28, 24, 50, t.weed);
            drawProgressBar(96, 48, 36, t.progress, t.clientDuration);
        }
        String cond = I18n.format("cropmanager." + machine.condition);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(cond, 160), 8, 106, ManagerGui.ink());
    }

    private void drawTank(int x, int y, int w, int h, FluidTank tank) {
        FluidStack stack = tank.getFluid();
        double ratio = tank.getFluidAmount() / (double) Math.max(1, tank.getCapacity());
        GlStateManager.disableDepth();
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        if (ratio > 0.0 && stack != null) {
            int color = FluidRenderColors.argb(stack);
            drawRect(x + 2, y + h - 2 - (int) ((h - 4) * ratio), x + w - 2, y + h - 2, color);
        }
        GlStateManager.enableDepth();
        FarmGuiStyle.tankScale(x, y, w, h);
    }

    private void drawProgressBar(int x, int y, int width, int progress, int duration) {
        int max = Math.max(1, duration);
        double ratio = Math.max(0.0, Math.min(1.0, progress / (double) max));
        GlStateManager.disableDepth();
        if (ratio > 0.0) {
            drawRect(x + 2, y + 2, x + 2 + (int) ((width - 4) * ratio), y + 3, 0xFF3EF06E);
        }
        GlStateManager.enableDepth();
        String label = progress + " / " + max + " t";
        String trimmed = fontRenderer.trimStringToWidth(label, 52);
        fontRenderer.drawString(trimmed, x + width / 2 - fontRenderer.getStringWidth(trimmed) / 2, y + 10, ManagerGui.ink());
    }

    private void drawTooltips(int mouseX, int mouseY) {
        if (isPointInRegion(11, 42, 12, 17, mouseX, mouseY)) {
            drawHoveringText(UiNumbers.exactResource(
                    machine.energy.getEnergyStored(), machine.energy.getCapacity(), "EU")
                    + " | T" + machine.energy.getSinkTier()
                    + " | " + UiNumbers.exact(machine.euPerTick) + " EU/t", mouseX, mouseY);
        }
        if (machine instanceof WeedExCrusherTile) {
            WeedExCrusherTile t = (WeedExCrusherTile) machine;
            if (isPointInRegion(28, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.water, ManagerGui.tr("water"), mouseX, mouseY);
            }
            if (isPointInRegion(114, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.slurry, I18n.format("fluid.raw_weed_solution"), mouseX, mouseY);
            }
            Slot s = getSlotUnderMouse();
            if (s != null && s.slotNumber < 4 && !s.getHasStack()) {
                String tip = s.slotNumber == 0 ? I18n.format("cropmanager.grin_powder")
                        : s.slotNumber == 1 ? new ItemStack(Items.REDSTONE).getDisplayName()
                        : s.slotNumber == 2 ? ManagerGui.tr("slot_water_container")
                        : ManagerGui.tr("slot_output");
                drawHoveringText(tip, mouseX, mouseY);
            }
        } else if (machine instanceof WeedExPrimaryReactorTile) {
            WeedExPrimaryReactorTile t = (WeedExPrimaryReactorTile) machine;
            if (isPointInRegion(28, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.input, I18n.format("fluid.raw_weed_solution"), mouseX, mouseY);
            }
            if (isPointInRegion(50, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.water, ManagerGui.tr("water"), mouseX, mouseY);
            }
            if (isPointInRegion(114, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.output, I18n.format("fluid.agitated_weed_solution"), mouseX, mouseY);
            }
            Slot s = getSlotUnderMouse();
            if (s != null && s.slotNumber < 3 && !s.getHasStack()) {
                String tip = s.slotNumber == 0 ? I18n.format("fluid.raw_weed_solution")
                        : s.slotNumber == 1 ? ManagerGui.tr("slot_water_container")
                        : ManagerGui.tr("slot_output");
                drawHoveringText(tip, mouseX, mouseY);
            }
        } else if (machine instanceof WeedExMaturationReactorTile) {
            WeedExMaturationReactorTile t = (WeedExMaturationReactorTile) machine;
            if (isPointInRegion(28, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.input, I18n.format("fluid.agitated_weed_solution"), mouseX, mouseY);
            }
            if (isPointInRegion(114, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.output, I18n.format("fluid.stabilized_weed_solution"), mouseX, mouseY);
            }
            Slot s = getSlotUnderMouse();
            if (s != null && s.slotNumber < 3 && !s.getHasStack()) {
                String tip = s.slotNumber == 0 ? I18n.format("fluid.agitated_weed_solution")
                        : s.slotNumber == 1 ? ManagerGui.tr("slot_empty_container")
                        : ManagerGui.tr("slot_output");
                drawHoveringText(tip, mouseX, mouseY);
            }
        } else if (machine instanceof WeedExSynthesizerTile) {
            WeedExSynthesizerTile t = (WeedExSynthesizerTile) machine;
            if (isPointInRegion(28, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.input, I18n.format("fluid.stabilized_weed_solution"), mouseX, mouseY);
            }
            if (isPointInRegion(114, 28, 20, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.weed, "Weed-EX", mouseX, mouseY);
            }
            Slot s = getSlotUnderMouse();
            if (s != null && s.slotNumber < 3 && !s.getHasStack()) {
                String tip = s.slotNumber == 0 ? I18n.format("fluid.stabilized_weed_solution")
                        : s.slotNumber == 1 ? ManagerGui.tr("slot_empty_container")
                        : ManagerGui.tr("slot_output");
                drawHoveringText(tip, mouseX, mouseY);
            }
        } else if (machine instanceof WeedExPressurizerTile) {
            WeedExPressurizerTile t = (WeedExPressurizerTile) machine;
            if (isPointInRegion(66, 28, 24, 50, mouseX, mouseY)) {
                drawFluidTooltip(t.weed, "Weed-EX", mouseX, mouseY);
            }
            Slot s = getSlotUnderMouse();
            if (s != null && s.slotNumber < 3 && !s.getHasStack()) {
                String tip = s.slotNumber == 0 ? "Weed-EX"
                        : s.slotNumber == 1 ? ManagerGui.tr("slot_empty_container")
                        : ManagerGui.tr("slot_output");
                drawHoveringText(tip, mouseX, mouseY);
            }
        }
    }

    private void drawFluidTooltip(FluidTank tank, String fallbackName, int mouseX, int mouseY) {
        FluidStack stack = tank.getFluid();
        String name = (stack != null && stack.getFluid() != null) ? stack.getLocalizedName() : fallbackName;
        drawHoveringText(name + ": " + UiNumbers.exactResource(tank.getFluidAmount(), tank.getCapacity(), "mB"), mouseX, mouseY);
    }

    private String titleKey() {
        if (machine instanceof WeedExCrusherTile) return "tile.cropmanager.weed_ex_crusher.name";
        if (machine instanceof WeedExPrimaryReactorTile) return "tile.cropmanager.weed_ex_primary_reactor.name";
        if (machine instanceof WeedExMaturationReactorTile) return "tile.cropmanager.weed_ex_maturation_reactor.name";
        if (machine instanceof WeedExSynthesizerTile) return "tile.cropmanager.weed_ex_synthesizer.name";
        if (machine instanceof WeedExPressurizerTile) return "tile.cropmanager.weed_ex_pressurizer.name";
        return "tile.cropmanager.weed_ex_crusher.name";
    }
}
