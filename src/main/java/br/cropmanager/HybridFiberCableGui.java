package br.cropmanager;

import java.io.IOException;
import java.util.Arrays;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * EnderIO-inspired conduit configuration GUI for {@link HybridFiberCableTile}:
 * 2 vertical domain tabs (Item / Fluid), 6-face selector, Left Input (Enabled, Priority,
 * Channel 4x4, Filter Slot) and Right Output (Enabled, Channel 4x4, Round-Robin/Random,
 * Redstone, Logic placeholder, Tick Interval, 2 Upgrade Slots + Limiter +/-).
 */
@SideOnly(Side.CLIENT)
public final class HybridFiberCableGui extends GuiContainer {
    private static final int[] DYE_RGB = {
        0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA,
        0xFFFED83D, 0xFF80C71F, 0xFFF38BAA, 0xFF474F52,
        0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA,
        0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21
    };

    private static final int POPUP_NONE = 0;
    private static final int POPUP_INPUT_CHANNEL = 1;
    private static final int POPUP_OUTPUT_CHANNEL = 2;

    private final HybridFiberCableContainer container;
    private ThemeToggleButton themeButton;
    private int channelPopup = POPUP_NONE;

    public HybridFiberCableGui(InventoryPlayer inv, HybridFiberCableTile cable, EnumFacing initialFace) {
        super(new HybridFiberCableContainer(inv, cable, initialFace));
        this.container = (HybridFiberCableContainer) inventorySlots;
        this.xSize = 176;
        this.ySize = 204;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        themeButton = new ThemeToggleButton(guiLeft + xSize - 16, guiTop + 5);
        addButton(themeButton);

        // Face selector buttons (D, U, N, S, W, E) at y = 18
        for (int i = 0; i < 6; i++) {
            addButton(new FarmButton(10 + i, guiLeft + 8 + i * 26, guiTop + 18, 24, 12,
                    I18n.format("cropmanager.cable_face_short_" + EnumFacing.byIndex(i).getName())));
        }

        // Left side (Input)
        addButton(new FarmButton(20, guiLeft + 10, guiTop + 34, 14, 14, "")); // inputEnabled checkbox
        addButton(new FarmButton(21, guiLeft + 10, guiTop + 51, 16, 16, "")); // inputChannel 4x4
        addButton(new FarmButton(22, guiLeft + 70, guiTop + 51, 12, 12, "+")); // priority +
        addButton(new FarmButton(23, guiLeft + 70, guiTop + 64, 12, 12, "-")); // priority -

        // Right side (Output)
        addButton(new FarmButton(30, guiLeft + 92, guiTop + 34, 14, 14, "")); // outputEnabled checkbox
        addButton(new FarmButton(31, guiLeft + 92, guiTop + 51, 16, 16, "")); // outputChannel 4x4
        addButton(new FarmButton(32, guiLeft + 111, guiTop + 51, 16, 16, "")); // distribution (Normal/RR/Random)
        addButton(new FarmButton(33, guiLeft + 130, guiTop + 51, 16, 16, "")); // redstone
        addButton(new FarmButton(34, guiLeft + 149, guiTop + 51, 16, 16, "L")); // logic placeholder
        addButton(new FarmButton(35, guiLeft + 140, guiTop + 69, 25, 12, "")); // tick interval

        // Limiter +/- (shown when limiter installed)
        addButton(new FarmButton(36, guiLeft + 137, guiTop + 84, 11, 12, "-"));
        addButton(new FarmButton(37, guiLeft + 157, guiTop + 84, 11, 12, "+"));

        // Info button
        addButton(new FarmButton(38, guiLeft + 112, guiTop + 104, 12, 12, "i"));
    }

    private HybridFiberConfig.DomainConfig activeDomain() {
        return container.cable.config.domain(container.activeFace, container.fluidTab);
    }

    private boolean hasLimiter() {
        HybridFiberConfig.DomainConfig dc = activeDomain();
        return !CableUpgradeItem.findLimiter(dc.upgrade0(), dc.upgrade1()).isEmpty();
    }

    private void sendAction(int action, int arg) {
        ManagerNetwork.CHANNEL.sendToServer(
                new ManagerNetwork.CableAction(container.cable.getPos(), container.windowId,
                        container.activeFace.getIndex(), container.fluidTab, action, arg));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ThemeToggleButton.ID) {
            FarmGuiStyle.toggleTheme();
            return;
        }
        if (channelPopup != POPUP_NONE) return;

        if (button.id >= 10 && button.id < 16) {
            container.activeFace = EnumFacing.byIndex(button.id - 10);
            sendAction(ManagerNetwork.CableAction.SET_VIEW, 0);
        } else if (button.id == 20) {
            sendAction(ManagerNetwork.CableAction.TOGGLE_INPUT, 0);
        } else if (button.id == 21) {
            channelPopup = POPUP_INPUT_CHANNEL;
        } else if (button.id == 22) {
            sendAction(ManagerNetwork.CableAction.PRIORITY_DELTA, GuiScreen.isShiftKeyDown() ? 10 : 1);
        } else if (button.id == 23) {
            sendAction(ManagerNetwork.CableAction.PRIORITY_DELTA, GuiScreen.isShiftKeyDown() ? -10 : -1);
        } else if (button.id == 30) {
            sendAction(ManagerNetwork.CableAction.TOGGLE_OUTPUT, 0);
        } else if (button.id == 31) {
            channelPopup = POPUP_OUTPUT_CHANNEL;
        } else if (button.id == 32) {
            sendAction(ManagerNetwork.CableAction.CYCLE_DISTRIBUTION, 0);
        } else if (button.id == 33) {
            sendAction(ManagerNetwork.CableAction.CYCLE_REDSTONE, 0);
        } else if (button.id == 35) {
            sendAction(ManagerNetwork.CableAction.CYCLE_TICK, 0);
        } else if (button.id == 36 && hasLimiter()) {
            int step = GuiScreen.isCtrlKeyDown() ? 100 : (GuiScreen.isShiftKeyDown() ? 10 : 1);
            sendAction(ManagerNetwork.CableAction.LIMITER_DELTA, -step);
        } else if (button.id == 37 && hasLimiter()) {
            int step = GuiScreen.isCtrlKeyDown() ? 100 : (GuiScreen.isShiftKeyDown() ? 10 : 1);
            sendAction(ManagerNetwork.CableAction.LIMITER_DELTA, step);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (channelPopup != POPUP_NONE) {
            int px = guiLeft + 44;
            int py = guiTop + 36;
            for (int c = 0; c < 16; c++) {
                int cx = px + 6 + (c % 4) * 20;
                int cy = py + 6 + (c / 4) * 20;
                if (mouseX >= cx && mouseX < cx + 16 && mouseY >= cy && mouseY < cy + 16) {
                    int action = channelPopup == POPUP_INPUT_CHANNEL
                            ? ManagerNetwork.CableAction.SET_INPUT_CHANNEL
                            : ManagerNetwork.CableAction.SET_OUTPUT_CHANNEL;
                    sendAction(action, c);
                    channelPopup = POPUP_NONE;
                    return;
                }
            }
            channelPopup = POPUP_NONE;
            return;
        }

        // Vertical domain tabs on the right border (Item / Fluid)
        int tabX = guiLeft + xSize;
        if (mouseX >= tabX && mouseX < tabX + 24) {
            if (mouseY >= guiTop + 18 && mouseY < guiTop + 42) {
                container.fluidTab = false;
                sendAction(ManagerNetwork.CableAction.SET_VIEW, 0);
                return;
            }
            if (mouseY >= guiTop + 44 && mouseY < guiTop + 68) {
                container.fluidTab = true;
                sendAction(ManagerNetwork.CableAction.SET_VIEW, 0);
                return;
            }
        }

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        HybridFiberConfig.DomainConfig dc = activeDomain();
        boolean lim = hasLimiter();
        for (GuiButton b : buttonList) {
            if (b.id >= 10 && b.id < 16) {
                boolean selected = (b.id - 10) == container.activeFace.getIndex();
                String label = I18n.format("cropmanager.cable_face_short_" + EnumFacing.byIndex(b.id - 10).getName());
                b.displayString = (selected ? TextFormatting.GREEN : "") + label;
            } else if (b.id == 20) {
                b.displayString = dc.inputEnabled ? TextFormatting.GREEN + "\u2713" : "";
            } else if (b.id == 30) {
                b.displayString = dc.outputEnabled ? TextFormatting.GREEN + "\u2713" : "";
            } else if (b.id == 32) {
                b.displayString = dc.distributionMode == HybridFiberConfig.DIST_ROUND_ROBIN ? "RR"
                        : dc.distributionMode == HybridFiberConfig.DIST_RANDOM ? "RND" : "1st";
            } else if (b.id == 33) {
                b.displayString = dc.redstoneMode == HybridFiberConfig.REDSTONE_NEVER ? "0"
                        : dc.redstoneMode == HybridFiberConfig.REDSTONE_HIGH ? "H"
                        : dc.redstoneMode == HybridFiberConfig.REDSTONE_LOW ? "L" : "A";
            } else if (b.id == 34) {
                b.enabled = false;
                b.displayString = TextFormatting.DARK_GRAY + "X";
            } else if (b.id == 35) {
                b.displayString = String.valueOf(dc.tickInterval);
            } else if (b.id == 36 || b.id == 37) {
                b.visible = lim;
                b.enabled = lim;
            }
        }

        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (channelPopup == POPUP_NONE) {
            renderHoveredToolTip(mouseX, mouseY);
            drawControlTooltips(mouseX, mouseY, dc);
        } else {
            drawChannelPopup(mouseX, mouseY, dc);
        }
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, mouseX, mouseY);
    }

    private void drawControlTooltips(int mouseX, int mouseY, HybridFiberConfig.DomainConfig dc) {
        int tabX = guiLeft + xSize;
        if (mouseX >= tabX && mouseX < tabX + 24) {
            if (mouseY >= guiTop + 18 && mouseY < guiTop + 42) {
                drawHoveringText(I18n.format("cropmanager.cable_tab_item"), mouseX, mouseY);
                return;
            }
            if (mouseY >= guiTop + 44 && mouseY < guiTop + 68) {
                drawHoveringText(I18n.format("cropmanager.cable_tab_fluid"), mouseX, mouseY);
                return;
            }
        }
        for (GuiButton b : buttonList) {
            if (!b.visible || !b.isMouseOver()) continue;
            if (b.id == 21) {
                drawHoveringText(I18n.format("cropmanager.cable_channel_tip", colorName(dc.inputChannel)), mouseX, mouseY);
            } else if (b.id == 31) {
                drawHoveringText(I18n.format("cropmanager.cable_channel_tip", colorName(dc.outputChannel)), mouseX, mouseY);
            } else if (b.id == 32) {
                drawHoveringText(I18n.format("cropmanager.cable_dist_" + dc.distributionMode), mouseX, mouseY);
            } else if (b.id == 33) {
                drawHoveringText(I18n.format("cropmanager.cable_redstone_" + dc.redstoneMode), mouseX, mouseY);
            } else if (b.id == 34) {
                drawHoveringText(I18n.format("cropmanager.cable_logic_disabled"), mouseX, mouseY);
            } else if (b.id == 35) {
                drawHoveringText(I18n.format("cropmanager.cable_tick_tip", dc.tickInterval), mouseX, mouseY);
            } else if (b.id == 38) {
                drawHoveringText(Arrays.asList(
                        I18n.format("cropmanager.cable_info_eu"),
                        I18n.format("cropmanager.cable_info_channels"),
                        I18n.format("cropmanager.cable_info_upgrades")), mouseX, mouseY);
            }
        }
    }

    private static String colorName(byte channel) {
        EnumDyeColor dye = EnumDyeColor.byMetadata(channel & 0xF);
        return I18n.format("item.fireworksCharge." + dye.getTranslationKey());
    }

    private void drawChannelPopup(int mouseX, int mouseY, HybridFiberConfig.DomainConfig dc) {
        int px = guiLeft + 44;
        int py = guiTop + 36;
        byte current = channelPopup == POPUP_INPUT_CHANNEL ? dc.inputChannel : dc.outputChannel;
        GlStateManager.disableDepth();
        FarmGuiStyle.panel(px, py, 88, 88);
        for (int c = 0; c < 16; c++) {
            int cx = px + 6 + (c % 4) * 20;
            int cy = py + 6 + (c / 4) * 20;
            drawRect(cx - 1, cy - 1, cx + 17, cy + 17, c == (current & 0xF) ? 0xFFFFFF00 : 0xFF373737);
            drawRect(cx, cy, cx + 16, cy + 16, DYE_RGB[c]);
        }
        GlStateManager.enableDepth();
        for (int c = 0; c < 16; c++) {
            int cx = px + 6 + (c % 4) * 20;
            int cy = py + 6 + (c / 4) * 20;
            if (mouseX >= cx && mouseX < cx + 16 && mouseY >= cy && mouseY < cy + 16) {
                drawHoveringText(colorName((byte) c), mouseX, mouseY);
                break;
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        // Right-side vertical tabs (Item / Fluid)
        int tabX = guiLeft + xSize - 2;
        FarmGuiStyle.panel(tabX, guiTop + 18, 24, 24);
        FarmGuiStyle.panel(tabX, guiTop + 44, 24, 24);
        if (!container.fluidTab) drawRect(tabX + 2, guiTop + 20, tabX + 22, guiTop + 40, 0x4050FF80);
        else drawRect(tabX + 2, guiTop + 46, tabX + 22, guiTop + 66, 0x40438CBD);

        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.ENDER_PEARL), tabX + 4, guiTop + 22);
        itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.WATER_BUCKET), tabX + 4, guiTop + 48);
        RenderHelper.disableStandardItemLighting();

        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        FarmGuiStyle.panel(guiLeft + 7, guiTop + 32, 78, 84);   // Left Input panel
        FarmGuiStyle.panel(guiLeft + 88, guiTop + 32, 81, 84);  // Right Output panel

        FarmGuiStyle.slot(guiLeft + 19, guiTop + 81);   // Filter slot
        FarmGuiStyle.slot(guiLeft + 95, guiTop + 81);   // Upgrade 0
        FarmGuiStyle.slot(guiLeft + 115, guiTop + 81);  // Upgrade 1

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                FarmGuiStyle.slot(guiLeft + 7 + col * 18, guiTop + 121 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            FarmGuiStyle.slot(guiLeft + 7 + col * 18, guiTop + 179);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        FarmGuiStyle.title(fontRenderer, I18n.format("tile.cropmanager.hybrid_fiber_cable.name"), 8, 6, 146);

        HybridFiberConfig.DomainConfig dc = activeDomain();
        fontRenderer.drawString(I18n.format("cropmanager.cable_insert"), 28, 37, FarmGuiStyle.ink());
        fontRenderer.drawString(I18n.format("cropmanager.cable_extract"), 110, 37, FarmGuiStyle.ink());

        String prio = I18n.format("cropmanager.cable_priority", dc.priority);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(prio, 58), 10, 68, FarmGuiStyle.ink());

        // Channel color swatches over buttons 21 and 31
        GlStateManager.disableDepth();
        drawRect(guiLeft - guiLeft + 12, 53, 24, 65, DYE_RGB[dc.inputChannel & 0xF]);
        drawRect(94, 53, 106, 65, DYE_RGB[dc.outputChannel & 0xF]);
        GlStateManager.enableDepth();

        ItemStack lim = CableUpgradeItem.findLimiter(dc.upgrade0(), dc.upgrade1());
        if (!lim.isEmpty()) {
            int def = container.fluidTab ? CableUpgradeItem.BASE_FLUID_RATE : CableUpgradeItem.BASE_ITEM_RATE;
            String val = String.valueOf(CableUpgradeItem.getExtractLimit(lim, def));
            fontRenderer.drawString(val, 149 - fontRenderer.getStringWidth(val) / 2, 100, FarmGuiStyle.goodInk());
        }
    }
}
