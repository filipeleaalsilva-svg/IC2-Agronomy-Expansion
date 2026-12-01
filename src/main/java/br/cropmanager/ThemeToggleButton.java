package br.cropmanager;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Compact 10x10 header button to toggle between light and dark GUI themes. */
@SideOnly(Side.CLIENT)
public final class ThemeToggleButton extends GuiButton {
    public static final int ID = 991;

    public ThemeToggleButton(int x, int y) {
        super(ID, x, y, 10, 10, "");
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        if (!visible) return;
        hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        FarmGuiStyle.button(x, y, width, height, enabled, false, hovered);
        if (FarmGuiStyle.darkTheme()) {
            // Crescent moon in dark mode
            int moon = 0xffffe8a0;
            Gui.drawRect(x + 4, y + 2, x + 7, y + 3, moon);
            Gui.drawRect(x + 3, y + 3, x + 5, y + 4, moon);
            Gui.drawRect(x + 2, y + 4, x + 4, y + 6, moon);
            Gui.drawRect(x + 3, y + 6, x + 5, y + 7, moon);
            Gui.drawRect(x + 4, y + 7, x + 7, y + 8, moon);
        } else {
            // Sun with cardinal rays in light mode
            int sun = 0xffe0a820;
            int core = 0xffffe055;
            Gui.drawRect(x + 3, y + 3, x + 7, y + 7, sun);
            Gui.drawRect(x + 4, y + 4, x + 6, y + 6, core);
            Gui.drawRect(x + 4, y + 2, x + 6, y + 3, sun);
            Gui.drawRect(x + 4, y + 7, x + 6, y + 8, sun);
            Gui.drawRect(x + 2, y + 4, x + 3, y + 6, sun);
            Gui.drawRect(x + 7, y + 4, x + 8, y + 6, sun);
        }
        GlStateManager.color(1, 1, 1, 1);
    }

    public static void drawTooltipIfHovered(GuiScreen screen, GuiButton button, int mouseX, int mouseY) {
        if (button == null || !button.visible) return;
        if (mouseX < button.x || mouseY < button.y || mouseX >= button.x + button.width || mouseY >= button.y + button.height) {
            return;
        }
        List<String> lines = new ArrayList<String>(2);
        lines.add(I18n.format("cropmanager.toggle_gui_theme"));
        lines.add(I18n.format(FarmGuiStyle.darkTheme() ? "cropmanager.gui_theme_dark" : "cropmanager.gui_theme_light"));
        GuiUtils.drawHoveringText(lines, mouseX, mouseY, screen.width, screen.height, -1, Minecraft.getMinecraft().fontRenderer);
    }
}
