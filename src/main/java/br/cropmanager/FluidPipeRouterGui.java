package br.cropmanager;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Compact 6-side per-fluid filter GUI for the Fluid Pipe Router (GUI ID 28). */
@SideOnly(Side.CLIENT)
public final class FluidPipeRouterGui extends GuiContainer {
    private final FluidPipeTile router;
    private ThemeToggleButton themeButton;

    public FluidPipeRouterGui(InventoryPlayer player, FluidPipeTile router) {
        super(new EuWifiContainer(player, router));
        this.router = router;
        xSize = 176;
        ySize = 176;
    }

    @Override
    public void initGui() {
        super.initGui();
        themeButton = new ThemeToggleButton(guiLeft + xSize - 16, guiTop + 5);
        addButton(themeButton);
        for (int i = 0; i < 6; i++) {
            int col = i & 1;
            int row = i >> 1;
            int bx = guiLeft + 8 + col * 82;
            int by = guiTop + 22 + row * 22;
            addButton(new FarmButton(i, bx, by, 58, 18, ""));
            addButton(new FarmButton(20 + i, bx + 60, by, 20, 18, ""));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ThemeToggleButton.ID) { FarmGuiStyle.toggleTheme(); return; }
        ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.Action(router, inventorySlots.windowId, button.id));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 1) {
            for (GuiButton button : buttonList) {
                if (button.id < 6 && button.mousePressed(mc, mouseX, mouseY)) {
                    ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.Action(router, inventorySlots.windowId, 10 + button.id));
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        for (GuiButton button : buttonList) {
            if (button.id < 6) {
                EnumFacing face = EnumFacing.byIndex(button.id);
                FluidStack filter = router.routerFilter(face);
                String faceLabel = I18n.format("cropmanager.face_" + face.getName());
                if (faceLabel.length() > 3) faceLabel = faceLabel.substring(0, 3);
                String fluidLabel = filter == null ? I18n.format("cropmanager.fluid_pipe_router_any") : filter.getLocalizedName();
                if (fluidLabel.length() > 6) fluidLabel = fluidLabel.substring(0, 6);
                button.displayString = faceLabel + ":" + fluidLabel;
            } else if (button.id >= 20 && button.id < 26) {
                EnumFacing face = EnumFacing.byIndex(button.id - 20);
                button.displayString = router.isRouterDefault(face) ? "D+" : "D-";
            }
        }
    }

    @Override
    public void drawScreen(int x, int y, float tick) {
        drawDefaultBackground();
        super.drawScreen(x, y, tick);
        renderHoveredToolTip(x, y);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, x, y);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float tick, int x, int y) {
        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        for (net.minecraft.inventory.Slot slot : inventorySlots.inventorySlots) {
            FarmGuiStyle.slot(guiLeft + slot.xPos, guiTop + slot.yPos);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        FarmGuiStyle.title(fontRenderer, I18n.format("tile.cropmanager.fluid_pipe_router.name"), 8, 7, 148);
    }
}
