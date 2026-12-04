package br.cropmanager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

/**
 * Ghost-slot configuration GUI for the 5 Universal Fiber Cable filters.
 * Supports 7 or 14 slots, Whitelist/Blacklist, OreDict, Meta, NBT, and scroll-wheel Limit (1..256).
 */
@SideOnly(Side.CLIENT)
public final class CableFilterGui extends GuiContainer {
    private static final int COLS = 7;
    private static final int SLOT_X0 = 25;
    private static final int SLOT_Y0 = 42;
    private static final int STEP = 18;

    private final CableFilterContainer container;
    private ThemeToggleButton themeButton;
    private GuiButton btnBlacklist;
    private GuiButton btnOre;
    private GuiButton btnMeta;
    private GuiButton btnNbt;

    public CableFilterGui(InventoryPlayer inv, int heldSlot) {
        super(new CableFilterContainer(inv, heldSlot));
        this.container = (CableFilterContainer) inventorySlots;
        this.xSize = 176;
        this.ySize = 190;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        themeButton = new ThemeToggleButton(guiLeft + xSize - 16, guiTop + 5);
        addButton(themeButton);

        int bx = guiLeft + 8;
        int by = guiTop + 20;
        if (container.kind.supportsBlacklist) {
            btnBlacklist = new FarmButton(0, bx, by, 54, 14, "");
            addButton(btnBlacklist);
            bx += 58;
        }
        if (container.kind.supportsOreDict) {
            btnOre = new FarmButton(1, bx, by, 32, 14, "Ore");
            addButton(btnOre);
            bx += 35;
        }
        if (container.kind.supportsMeta) {
            btnMeta = new FarmButton(2, bx, by, 34, 14, "Meta");
            addButton(btnMeta);
            bx += 37;
        }
        if (container.kind.supportsNbt) {
            btnNbt = new FarmButton(3, bx, by, 30, 14, "NBT");
            addButton(btnNbt);
        }
        refreshLabels();
    }

    private void refreshLabels() {
        CableFilterData data = CableFilterData.read(container.heldStack(), container.kind);
        if (btnBlacklist != null) {
            btnBlacklist.displayString = I18n.format(data.blacklist ? "cropmanager.filter_blacklist" : "cropmanager.filter_whitelist");
        }
        if (btnOre != null) btnOre.displayString = (data.checkOreDict ? TextFormatting.GREEN : TextFormatting.GRAY) + "Ore";
        if (btnMeta != null) btnMeta.displayString = (data.checkMeta ? TextFormatting.GREEN : TextFormatting.GRAY) + "Meta";
        if (btnNbt != null) btnNbt.displayString = (data.checkNbt ? TextFormatting.GREEN : TextFormatting.GRAY) + "NBT";
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ThemeToggleButton.ID) {
            FarmGuiStyle.toggleTheme();
            return;
        }
        if (button.id >= 0 && button.id <= 3) {
            ManagerNetwork.CHANNEL.sendToServer(
                    ManagerNetwork.CableFilterUpdate.toggleFlag(container.windowId, button.id));
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && container.kind.supportsLimit) {
            int mouseX = Mouse.getEventX() * width / mc.displayWidth;
            int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            int idx = slotAt(mouseX, mouseY);
            if (idx >= 0) {
                int step = GuiScreen.isShiftKeyDown() ? 10 : 1;
                int delta = wheel > 0 ? step : -step;
                ManagerNetwork.CHANNEL.sendToServer(
                        ManagerNetwork.CableFilterUpdate.limitDelta(container.windowId, idx, delta));
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int idx = slotAt(mouseX, mouseY);
        if (idx >= 0) {
            if (mouseButton == 1) {
                ManagerNetwork.CHANNEL.sendToServer(
                        ManagerNetwork.CableFilterUpdate.setSlot(container.windowId, idx, ItemStack.EMPTY, null));
                return;
            }
            if (mouseButton == 0) {
                ItemStack held = mc.player.inventory.getItemStack();
                if (container.kind.itemFilter) {
                    if (!held.isEmpty()) {
                        ManagerNetwork.CHANNEL.sendToServer(
                                ManagerNetwork.CableFilterUpdate.setSlot(container.windowId, idx, held, null));
                    }
                } else {
                    FluidStack fs = FluidUtil.getFluidContained(held);
                    if (fs != null) {
                        ManagerNetwork.CHANNEL.sendToServer(
                                ManagerNetwork.CableFilterUpdate.setSlot(container.windowId, idx, ItemStack.EMPTY, fs));
                    }
                }
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private int slotAt(int mouseX, int mouseY) {
        for (int i = 0; i < container.kind.slotCount; i++) {
            int rx = SLOT_X0 + (i % COLS) * STEP;
            int ry = SLOT_Y0 + (i / COLS) * STEP;
            if (isPointInRegion(rx - 1, ry - 1, 18, 18, mouseX, mouseY)) return i;
        }
        return -1;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        refreshLabels();
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, mouseX, mouseY);

        int idx = slotAt(mouseX, mouseY);
        if (idx >= 0) {
            CableFilterData data = CableFilterData.read(container.heldStack(), container.kind);
            List<String> tips = new ArrayList<>();
            if (container.kind.itemFilter) {
                ItemStack s = data.itemSlots[idx];
                tips.add(s.isEmpty() ? I18n.format("cropmanager.filter_slot_empty") : s.getDisplayName());
                if (container.kind.supportsLimit) {
                    tips.add(TextFormatting.AQUA + I18n.format("cropmanager.filter_limit_value", data.limits[idx]));
                    tips.add(TextFormatting.GRAY + I18n.format("cropmanager.filter_limit_scroll_tip"));
                }
            } else {
                FluidStack fs = data.fluidSlots[idx];
                tips.add(fs == null ? I18n.format("cropmanager.filter_slot_empty") : fs.getLocalizedName());
            }
            tips.add(TextFormatting.GRAY + I18n.format("cropmanager.filter_slot_tip"));
            drawHoveringText(tips, mouseX, mouseY);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        FarmGuiStyle.panel(guiLeft + 7, guiTop + 37, 162, 54);
        for (int i = 0; i < container.kind.slotCount; i++) {
            int x = guiLeft + SLOT_X0 + (i % COLS) * STEP;
            int y = guiTop + SLOT_Y0 + (i / COLS) * STEP;
            FarmGuiStyle.slot(x - 1, y - 1);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                FarmGuiStyle.slot(guiLeft + 7 + col * 18, guiTop + 107 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            FarmGuiStyle.slot(guiLeft + 7 + col * 18, guiTop + 165);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        ItemStack stack = container.heldStack();
        String title = stack.isEmpty() ? I18n.format("cropmanager.filter_title") : stack.getDisplayName();
        FarmGuiStyle.title(fontRenderer, title, 8, 7, 146);

        CableFilterData data = CableFilterData.read(stack, container.kind);
        for (int i = 0; i < container.kind.slotCount; i++) {
            int x = SLOT_X0 + (i % COLS) * STEP;
            int y = SLOT_Y0 + (i / COLS) * STEP;
            if (container.kind.itemFilter) {
                ItemStack s = data.itemSlots[i];
                if (!s.isEmpty()) {
                    RenderHelper.enableGUIStandardItemLighting();
                    itemRender.renderItemAndEffectIntoGUI(s, x, y);
                    RenderHelper.disableStandardItemLighting();
                }
                if (container.kind.supportsLimit && (!s.isEmpty() || data.limits[i] != CableFilterData.DEFAULT_LIMIT)) {
                    String num = String.valueOf(data.limits[i]);
                    GlStateManager.disableDepth();
                    fontRenderer.drawStringWithShadow(num, x + 16 - fontRenderer.getStringWidth(num), y + 9, 0xFFE8A0);
                    GlStateManager.enableDepth();
                }
            } else {
                FluidStack fs = data.fluidSlots[i];
                if (fs != null && fs.getFluid() != null) {
                    TextureAtlasSprite sprite = FluidRenderColors.stillSprite(fs);
                    if (sprite != null) {
                        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
                        int color = fs.getFluid().getColor(fs);
                        float r = ((color >> 16) & 255) / 255.0F;
                        float g = ((color >> 8) & 255) / 255.0F;
                        float b = (color & 255) / 255.0F;
                        GlStateManager.color(r, g, b, 1.0F);
                        drawTexturedModalRect(x, y, sprite, 16, 16);
                        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    }
                }
            }
        }
    }
}
