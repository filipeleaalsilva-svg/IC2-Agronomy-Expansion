package br.cropmanager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

/** Clean single-tab GUI for the EU-free 3x8x3 Agricultural Grain Silo. */
public final class AgriculturalSiloGui extends GuiContainer {
    // EnumFacing order: DOWN(0), UP(1), NORTH(2=back), SOUTH(3=front), WEST(4=left), EAST(5=right)
    private static final int[] PORT_X = {131, 131, 148, 131, 114, 148};
    private static final int[] PORT_Y = {57, 23, 57, 40, 40, 40};
    private static final String[] FACES = {"bottom", "top", "back", "front", "left", "right"};
    private static final String[] MODES = {"closed", "input", "output"};
    private static final String[] SIGNALS = {"ignore", "high", "low"};

    private final AgriculturalSiloTile machine;
    private final AgriculturalSiloContainer container;
    private ThemeToggleButton themeButton;

    private static ResourceLocation atlas() { return FarmGuiStyle.guiTexture("agricultural_silo.png"); }

    public AgriculturalSiloGui(InventoryPlayer player, AgriculturalSiloTile tile) {
        this(new AgriculturalSiloContainer(player, tile), tile);
    }

    private AgriculturalSiloGui(AgriculturalSiloContainer container, AgriculturalSiloTile tile) {
        super(container);
        this.container = container;
        this.machine = tile;
        xSize = 176;
        ySize = 204;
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

    private static String tr(String key, Object... args) {
        return ManagerGui.tr("reservoir_" + key, args);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        if (isPointInRegion(55, 84, 18, 18, x, y) && button <= 1) {
            send(button == 0 ? 2 : 3);
            return;
        }
        if (button == 0) {
            if (isPointInRegion(113, 57, 18, 18, x, y)) {
                send(4);
                return;
            }
            if (isPointInRegion(132, 84, 18, 18, x, y)) {
                send(0);
                return;
            }
            if (isPointInRegion(151, 84, 18, 18, x, y)) {
                send(1);
                return;
            }
            for (EnumFacing face : EnumFacing.values()) {
                int i = face.getIndex();
                if (isPointInRegion(PORT_X[i], PORT_Y[i], 16, 16, x, y)) {
                    send(10 + i);
                    return;
                }
            }
        }
        super.mouseClicked(x, y, button);
    }

    private void send(int action) {
        ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.Action(machine, container.windowId, action));
    }

    @Override
    public void drawScreen(int x, int y, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(x, y, partialTicks);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, x, y);
        List<String> tip = new ArrayList<>();
        ItemStack template = machine.getStoredTemplate();
        int count = machine.getStoredCount();
        int cap = machine.getCapacity();

        if (isPointInRegion(11, 23, 90, 55, x, y)) {
            tip.add(template.isEmpty() ? tr("empty") : template.getDisplayName());
            tip.add(UiNumbers.exact(count) + " / " + UiNumbers.exact(cap));
            if (!template.isEmpty() && template.getMaxStackSize() > 1) {
                int stackSize = template.getMaxStackSize();
                tip.add(ManagerGui.tr("silo_stacks_tip",
                        Integer.valueOf(count / stackSize), Integer.valueOf(count % stackSize)));
            }
        } else if (isPointInRegion(55, 84, 18, 18, x, y)) {
            tip.add(ManagerGui.tr(machine.isLocked() ? "silo_locked" : "silo_unlocked"));
            if (!template.isEmpty()) tip.add(tr("sample", template.getDisplayName()));
            tip.add(ManagerGui.tr("silo_lock_hint"));
        } else if (isPointInRegion(11, 84, 18, 18, x, y) && !container.getSlot(0).getHasStack()) {
            tip.add(ManagerGui.tr("silo_deposit_tip"));
        } else if (isPointInRegion(33, 84, 18, 18, x, y) && !container.getSlot(1).getHasStack()) {
            tip.add(ManagerGui.tr("silo_withdraw_tip"));
        } else if (isPointInRegion(113, 84, 18, 18, x, y) && !container.getSlot(2).getHasStack()) {
            tip.add(ManagerGui.tr("silo_capacity_tip"));
        } else if (isPointInRegion(77, 84, 24, 18, x, y)) {
            tip.add(ManagerGui.tr("fluid_tank_comparator_tip", Integer.valueOf(machine.comparatorSignal())));
            tip.add(ManagerGui.tr("silo_comparator_desc"));
        } else if (isPointInRegion(113, 57, 18, 18, x, y)) {
            tip.add(ManagerGui.tr(machine.autoInput ? "fuel_tank_auto_pull_on" : "fuel_tank_auto_pull_off"));
            tip.add(ManagerGui.tr("silo_auto_pull_desc", Integer.valueOf(ManagerConfig.siloAutoEjectRate)));
        } else if (isPointInRegion(132, 84, 18, 18, x, y)) {
            tip.add(tr(machine.autoOutput ? "auto_on" : "auto_off"));
            tip.add(ManagerGui.tr("silo_auto_desc", Integer.valueOf(ManagerConfig.siloAutoEjectRate)));
        } else if (isPointInRegion(151, 84, 18, 18, x, y)) {
            tip.add(tr("rs_" + SIGNALS[machine.redstoneMode()]));
            tip.add(ManagerGui.tr("silo_rs_desc"));
        } else {
            for (int i = 0; i < PORT_X.length; i++) {
                if (isPointInRegion(PORT_X[i], PORT_Y[i], 16, 16, x, y)) {
                    tip.add(tr("face_" + FACES[i]) + " · " + tr("port_" + MODES[machine.portMode(i)]));
                    tip.add(ManagerGui.tr("fluid_tank_port_hint"));
                    break;
                }
            }
        }
        if (tip.isEmpty()) renderHoveredToolTip(x, y);
        else drawHoveringText(tip, x, y);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int x, int y) {
        blit(atlas(), 0, 0, 0, 0, 176, 204);
        drawStorageOverview();
        for (int i = 0; i < PORT_X.length; i++) {
            blit(atlas(), PORT_X[i], PORT_Y[i], 194 + 16 * machine.portMode(i), 0, 16, 16);
            if (isPointInRegion(PORT_X[i], PORT_Y[i], 16, 16, x, y)) {
                blit(atlas(), PORT_X[i], PORT_Y[i], 242, 0, 14, 16);
            }
        }
        blit(atlas(), 113, 57, machine.autoInput ? 212 : 194, 130, 18, 18);
        blit(atlas(), 132, 84, machine.autoOutput ? 212 : 194, 36, 18, 18);
        blit(atlas(), 151, 84, 194 + 18 * machine.redstoneMode(), 56, 18, 18);

        // Lock button icon
        mc.getTextureManager().bindTexture(atlas());
        if (machine.isLocked()) {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            GlStateManager.enableBlend();
            GlStateManager.color(0.75F, 0.75F, 0.75F, 0.45F);
        }
        drawModalRectWithCustomSizedTexture(guiLeft + 59, guiTop + 88, 194, 96, 10, 10, 256, 256);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
    }

    private void drawStorageOverview() {
        int count = machine.getStoredCount();
        int cap = machine.getCapacity();
        // Horizontal grain bar (inner well: 12..100, 65..77 -> 88x12)
        if (count > 0 && cap > 0) {
            int filled = MathHelper.clamp((int) Math.ceil(88.0 * count / cap), 2, 88);
            drawRect(guiLeft + 12, guiTop + 65, guiLeft + 12 + filled, guiTop + 77, 0xffd4a942);
            drawRect(guiLeft + 12, guiTop + 65, guiLeft + 12 + filled, guiTop + 67, 0xffe8c460);
        }
        // Subtle quarter tick marks on horizontal bar
        for (int q = 1; q <= 3; q++) {
            int tx = guiLeft + 12 + (88 * q) / 4;
            drawRect(tx, guiTop + 65, tx + 1, guiTop + 77, 0x44ffffff);
        }

        // Large 2x stored item showcase in well (11..47, 23..59 -> center 29, 41)
        ItemStack template = machine.getStoredTemplate();
        if (!template.isEmpty()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(guiLeft + 13, guiTop + 25, 0);
            GlStateManager.scale(2.0F, 2.0F, 1.0F);
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemIntoGUI(template, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
            GlStateManager.popMatrix();
        }
        if (machine.isLocked()) {
            GlStateManager.disableDepth();
            blit(atlas(), 36, 24, 194, 96, 10, 10);
            GlStateManager.enableDepth();
        }
    }

    private void blit(ResourceLocation texture, int x, int y, int u, int v, int w, int h) {
        mc.getTextureManager().bindTexture(texture);
        GlStateManager.color(1, 1, 1, 1);
        drawModalRectWithCustomSizedTexture(guiLeft + x, guiTop + y, u, v, w, h, 256, 256);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        FarmGuiStyle.title(fontRenderer, ManagerGui.tr("silo_title"), 8, 7, 160);

        int count = machine.getStoredCount();
        int cap = machine.getCapacity();
        String qty = count > 0 ? UiNumbers.compact(count) : tr("empty");
        fontRenderer.drawString(qty, 54, 27, FarmGuiStyle.ink());

        double pct = cap > 0 ? (100.0 * count / cap) : 0.0;
        String pctStr = count == 0 ? "0%" : pct < 0.1 ? "<0.1%" : String.format(Locale.ROOT, "%.1f%%", pct);
        fontRenderer.drawString(pctStr, 54, 38, FarmGuiStyle.goodInk());

        String capStr = "/ " + UiNumbers.compact(cap);
        fontRenderer.drawString(capStr, 54, 49, FarmGuiStyle.mutedInk());

        String sig = Integer.toString(machine.comparatorSignal());
        fontRenderer.drawString(sig, 89 - fontRenderer.getStringWidth(sig) / 2, 90, FarmGuiStyle.ink());

        String upg = machine.upgradeCount() + "/" + AgriculturalSiloTile.MAX_CAPACITY_UPGRADES;
        fontRenderer.drawString(upg, 122 - fontRenderer.getStringWidth(upg) / 2, 75, FarmGuiStyle.ink());
    }
}
