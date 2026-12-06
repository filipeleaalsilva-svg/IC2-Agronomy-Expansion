package br.cropmanager;

import java.io.IOException;
import java.util.Arrays;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.inventory.Slot;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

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
        this.xSize = 216;
        this.ySize = 212;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        themeButton = new ThemeToggleButton(guiLeft + xSize - 16, guiTop + 5);
        addButton(themeButton);

        control(40, 0, 26, 25, "");
        control(41, 0, 48, 25, "");
        for (EnumFacing face : EnumFacing.values()) {
            control(50 + face.getIndex(), 35 + face.getIndex() * 29, 20, 27,
                    label("face_short_" + face.getName()));
        }

        control(20, 36, 46, 75, label("insert"));
        control(30, 121, 46, 83, label("extract"));
        control(21, 38, 70, 17, "");
        control(23, 57, 70, 14, "-");
        control(22, 97, 70, 14, "+");
        control(31, 122, 70, 18, "");
        control(32, 143, 70, 18, "");
        control(33, 164, 70, 18, "");
        control(35, 185, 70, 18, "");
        control(36, 122, 109, 14, "-");
        control(37, 190, 109, 14, "+");
    }

    private void control(int id, int x, int y, int width, String text) {
        addButton(new FarmButton(id, guiLeft + x, guiTop + y, width, 19, text));
    }

    private static String label(String key, Object... args) {
        return I18n.format("cropmanager.cable_" + key, args);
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

        if (button.id == 40 || button.id == 41) {
            container.fluidTab = button.id == 41;
            sendAction(ManagerNetwork.CableAction.SET_VIEW, 0);
        } else if (button.id >= 50 && button.id < 56) {
            container.activeFace = EnumFacing.byIndex(button.id - 50);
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
            int px = guiLeft + (xSize - 88) / 2;
            int py = guiTop + 48;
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

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        HybridFiberConfig.DomainConfig dc = activeDomain();
        boolean lim = hasLimiter();
        for (GuiButton b : buttonList) {
            if (b.id >= 50 && b.id < 56) {
                ((FarmButton) b).selected = b.id - 50 == container.activeFace.getIndex();
            } else if (b.id == 40 || b.id == 41) {
                ((FarmButton) b).selected = (b.id == 41) == container.fluidTab;
            } else if (b.id == 20 || b.id == 30) {
                boolean on = b.id == 20 ? dc.inputEnabled : dc.outputEnabled;
                ((FarmButton) b).selected = on;
            } else if (b.id == 36 || b.id == 37) {
                b.visible = lim;
                b.enabled = lim;
            }
        }

        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (channelPopup == POPUP_NONE) {
            drawControlTooltip(mouseX, mouseY, dc);
            ThemeToggleButton.drawTooltipIfHovered(this, themeButton, mouseX, mouseY);
        } else {
            drawChannelPopup(mouseX, mouseY, dc);
        }
    }

    private void drawControlTooltip(int x, int y, HybridFiberConfig.DomainConfig dc) {
        for (GuiButton button : buttonList) {
            if (!button.visible || !button.isMouseOver() || button == themeButton) continue;
            String title;
            String hint;
            switch (button.id) {
                case 40: case 41:
                    title = label(button.id == 40 ? "tab_item" : "tab_fluid");
                    hint = label("tip_domain");
                    break;
                case 20: case 30:
                    boolean insert = button.id == 20;
                    title = label(insert ? "insert" : "extract") + " · "
                            + label((insert ? dc.inputEnabled : dc.outputEnabled) ? "on" : "off");
                    hint = label(insert ? "tip_insert" : "tip_extract");
                    break;
                case 21: case 31:
                    title = label("channel", colorName(button.id == 21 ? dc.inputChannel : dc.outputChannel));
                    hint = label("tip_channel");
                    break;
                case 22: case 23:
                    title = label("priority", dc.priority);
                    hint = label(button.id == 22 ? "tip_increase" : "tip_decrease");
                    break;
                case 32:
                    title = label("dist_" + dc.distributionMode);
                    hint = label("tip_route");
                    break;
                case 33:
                    title = label("redstone_" + dc.redstoneMode);
                    hint = label("tip_signal");
                    break;
                case 35:
                    title = label("tick_tip", dc.tickInterval);
                    hint = label("tip_interval");
                    break;
                case 36: case 37:
                    title = label("limit") + " · " + limitValue(dc);
                    hint = label(button.id == 37 ? "tip_raise_limit" : "tip_lower_limit");
                    break;
                default:
                    EnumFacing face = EnumFacing.byIndex(button.id - 50);
                    title = I18n.format("cropmanager.hybrid_fiber_face_" + face.getName());
                    hint = label("tip_face");
            }
            drawHoveringText(Arrays.asList(title, hint), x, y);
            return;
        }

        Slot slot = getSlotUnderMouse();
        if (slot != null && slot.slotNumber < 3 && !slot.getHasStack()) {
            drawHoveringText(label(slot.slotNumber == 0 ? "tip_filter" : "tip_upgrade"), x, y);
        } else {
            renderHoveredToolTip(x, y);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (channelPopup == POPUP_NONE) {
            super.keyTyped(typedChar, keyCode);
        } else if (keyCode == 1 || mc.gameSettings.keyBindInventory.isActiveAndMatches(keyCode)) {
            channelPopup = POPUP_NONE;
        }
    }

    private static String colorName(byte channel) {
        EnumDyeColor dye = EnumDyeColor.byMetadata(channel & 0xF);
        return I18n.format("item.fireworksCharge." + dye.getTranslationKey());
    }

    private void drawChannelPopup(int mouseX, int mouseY, HybridFiberConfig.DomainConfig dc) {
        int px = guiLeft + (xSize - 88) / 2;
        int py = guiTop + 48;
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
        FarmGuiStyle.panel(guiLeft + 24, guiTop, xSize - 24, ySize);
        FarmGuiStyle.panel(guiLeft + 31, guiTop + 42, 84, 87);
        FarmGuiStyle.panel(guiLeft + 117, guiTop + 42, 92, 87);
        for (Slot slot : container.inventorySlots) {
            FarmGuiStyle.slot(guiLeft + slot.xPos - 1, guiTop + slot.yPos - 1);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        FarmGuiStyle.title(fontRenderer, I18n.format("tile.cropmanager.hybrid_fiber_cable.name"), 34, 7, 160);
        HybridFiberConfig.DomainConfig dc = activeDomain();
        for (GuiButton b : buttonList) {
            int x = b.x - guiLeft + (b.width - 16) / 2;
            int y = b.y - guiTop + (b.height - 16) / 2;
            switch (b.id) {
                case 21: case 31:
                    drawRect(x + 1, y + 2, x + 15, y + 14, 0xff393939);
                    drawRect(x + 2, y + 3, x + 14, y + 13,
                            DYE_RGB[(b.id == 21 ? dc.inputChannel : dc.outputChannel) & 15]);
                    break;
                case 32: drawItem(ROUTES[dc.distributionMode], x, y); break;
                case 33: drawItem(REDSTONE, x, y); break;
                case 35: drawItem(CLOCK, x, y); break;
                case 40: drawItem(CHEST, x, y); break;
                case 41: drawItem(BUCKET, x, y); break;
                default: break;
            }
        }
        for (int i = 0; i < 3; i++) {
            Slot slot = container.getSlot(i);
            if (!slot.getHasStack()) {
                ItemStack icon = i == 0 ? (container.fluidTab ? FLUID_FILTER : ITEM_FILTER) : UPGRADE;
                drawItem(icon, slot.xPos, slot.yPos);
                drawRect(slot.xPos, slot.yPos, slot.xPos + 16, slot.yPos + 16, 0x99808080);
            }
        }
        centeredValue(String.valueOf(dc.priority), 84, 76);
        if (hasLimiter()) centeredValue(String.valueOf(limitValue(dc)), 163, 115);
    }

    private static final ItemStack CHEST = new ItemStack(Blocks.CHEST);
    private static final ItemStack BUCKET = new ItemStack(Items.WATER_BUCKET);
    private static final ItemStack CLOCK = new ItemStack(Items.CLOCK);
    private static final ItemStack REDSTONE = new ItemStack(Items.REDSTONE);
    private static final ItemStack[] ROUTES = {
            new ItemStack(Blocks.HOPPER), new ItemStack(Items.REPEATER), new ItemStack(Blocks.DROPPER)
    };
    private static final ItemStack ITEM_FILTER = new ItemStack(CropManager.ITEM_FILTER);
    private static final ItemStack FLUID_FILTER = new ItemStack(CropManager.FLUID_FILTER);
    private static final ItemStack UPGRADE = new ItemStack(CropManager.EXTRACT_UPGRADE);

    private void centeredValue(String value, int center, int y) {
        fontRenderer.drawString(value, center - fontRenderer.getStringWidth(value) / 2, y, FarmGuiStyle.ink());
    }

    private int limitValue(HybridFiberConfig.DomainConfig dc) {
        return CableUpgradeItem.getExtractLimit(CableUpgradeItem.findLimiter(dc.upgrade0(), dc.upgrade1()),
                container.fluidTab ? CableUpgradeItem.BASE_FLUID_RATE : CableUpgradeItem.BASE_ITEM_RATE);
    }

    private void drawItem(ItemStack stack, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
    }
}
