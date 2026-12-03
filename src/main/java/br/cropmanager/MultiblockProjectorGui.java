package br.cropmanager;

import br.cropmanager.projector.MultiblockProjectorItem;
import br.cropmanager.projector.MultiblockProjectorData;
import br.cropmanager.MultiblockBlueprintStructure.Blueprint;
import br.cropmanager.MultiblockBlueprintStructure.Cell;
import br.cropmanager.MultiblockBlueprintStructure.CellStatus;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Configuration & instant-build GUI for {@link MultiblockProjectorItem}.
 */
@SideOnly(Side.CLIENT)
public final class MultiblockProjectorGui extends GuiScreen {
    private static final int GUI_W = 276;
    private static final int GUI_H = 204;
    private static final int LIST_X = 10;
    private static final int LIST_Y = 26;
    private static final int LIST_W = 114;
    private static final int ROW_H = 24;

    private static final int BTN_ROTATE = 1;
    private static final int BTN_LAYER_PREV = 2;
    private static final int BTN_LAYER_NEXT = 3;
    private static final int BTN_CLEAR = 4;
    private static final int BTN_INSTANT = 5;

    private final EnumHand hand;
    private int guiLeft;
    private int guiTop;

    private FarmButton rotateBtn;
    private FarmButton layerPrevBtn;
    private FarmButton layerNextBtn;
    private FarmButton clearBtn;
    private FarmButton instantBtn;
    private ThemeToggleButton themeBtn;

    public MultiblockProjectorGui(EnumHand hand) {
        this.hand = hand == null ? EnumHand.MAIN_HAND : hand;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private ItemStack heldStack() {
        EntityPlayer player = mc != null ? mc.player : null;
        if (player == null) return ItemStack.EMPTY;
        ItemStack s = player.getHeldItem(hand);
        return s.getItem() == CropManager.MULTIBLOCK_PROJECTOR ? s : ItemStack.EMPTY;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        guiLeft = (width - GUI_W) / 2;
        guiTop = (height - GUI_H) / 2;

        themeBtn = new ThemeToggleButton(guiLeft + GUI_W - 18, guiTop + 7);
        buttonList.add(themeBtn);

        int rightX = guiLeft + 132;
        int rightW = 134;
        rotateBtn = new FarmButton(BTN_ROTATE, rightX, guiTop + 114, rightW, 18, "");
        layerPrevBtn = new FarmButton(BTN_LAYER_PREV, rightX, guiTop + 135, 18, 18, "<");
        layerNextBtn = new FarmButton(BTN_LAYER_NEXT, rightX + rightW - 18, guiTop + 135, 18, 18, ">");
        clearBtn = new FarmButton(BTN_CLEAR, rightX, guiTop + 156, rightW, 18,
                I18n.format("cropmanager.projector.clear_btn"));
        instantBtn = new FarmButton(BTN_INSTANT, rightX, guiTop + 177, rightW, 18,
                I18n.format("cropmanager.projector.instant_build"));

        buttonList.add(rotateBtn);
        buttonList.add(layerPrevBtn);
        buttonList.add(layerNextBtn);
        buttonList.add(clearBtn);
        buttonList.add(instantBtn);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        ItemStack stack = heldStack();
        if (stack.isEmpty()) {
            mc.displayGuiScreen(null);
            return;
        }
        if (button.id == ThemeToggleButton.ID) {
            FarmGuiStyle.toggleTheme();
            return;
        }
        Blueprint bp = MultiblockProjectorData.getBlueprint(stack);
        if (button.id == BTN_ROTATE) {
            MultiblockProjectorData.rotateClockwise(stack);
            ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                    hand, ManagerNetwork.ProjectorAction.ROTATE, 0));
        } else if (button.id == BTN_LAYER_PREV) {
            int cur = MultiblockProjectorData.getViewLayer(stack);
            int next = cur <= -1 ? bp.height - 1 : cur - 1;
            MultiblockProjectorData.setViewLayer(stack, next);
            ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                    hand, ManagerNetwork.ProjectorAction.SET_LAYER, next));
        } else if (button.id == BTN_LAYER_NEXT) {
            int cur = MultiblockProjectorData.getViewLayer(stack);
            int next = cur >= bp.height - 1 ? -1 : cur + 1;
            MultiblockProjectorData.setViewLayer(stack, next);
            ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                    hand, ManagerNetwork.ProjectorAction.SET_LAYER, next));
        } else if (button.id == BTN_CLEAR) {
            MultiblockProjectorData.clearAnchor(stack);
            ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                    hand, ManagerNetwork.ProjectorAction.CLEAR_ANCHOR, 0));
        } else if (button.id == BTN_INSTANT) {
            ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                    hand, ManagerNetwork.ProjectorAction.INSTANT_BUILD, 0));
            mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        ItemStack stack = heldStack();
        if (stack.isEmpty()) return;

        Blueprint[] all = Blueprint.values();
        int lx = guiLeft + LIST_X;
        int ly = guiTop + LIST_Y;
        if (mouseX >= lx && mouseX < lx + LIST_W && mouseY >= ly && mouseY < ly + all.length * ROW_H) {
            int index = (mouseY - ly) / ROW_H;
            if (index >= 0 && index < all.length) {
                Blueprint chosen = all[index];
                MultiblockProjectorData.setBlueprint(stack, chosen);
                MultiblockProjectorData.setViewLayer(stack, -1);
                ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                        hand, ManagerNetwork.ProjectorAction.SELECT_BLUEPRINT, chosen.ordinal()));
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        ItemStack stack = heldStack();
        if (stack.isEmpty()) {
            mc.displayGuiScreen(null);
            return;
        }

        EntityPlayer player = mc.player;
        Blueprint selected = MultiblockProjectorData.getBlueprint(stack);
        EnumFacing facing = MultiblockProjectorData.effectiveFacing(stack, player);
        int viewLayer = MultiblockProjectorData.getViewLayer(stack);
        boolean anchoredHere = MultiblockProjectorData.isAnchored(stack)
                && MultiblockProjectorData.getAnchorDim(stack) == mc.world.provider.getDimension();
        BlockPos anchorPos = anchoredHere ? MultiblockProjectorData.getAnchorPos(stack) : null;
        double maxRange = Math.max(8, ManagerConfig.projectorMaxRange);
        boolean inRange = anchoredHere && anchorPos != null && player.getDistanceSqToCenter(anchorPos) <= maxRange * maxRange;

        int conflicts = 0;
        if (inRange) {
            for (Cell cell : MultiblockBlueprintStructure.cells(selected, anchorPos, facing)) {
                if (MultiblockBlueprintStructure.evaluateCell(mc.world, cell, facing) == CellStatus.CONFLICT) {
                    conflicts++;
                }
            }
        }

        Map<Block, Integer> required = inRange
                ? MultiblockBlueprintStructure.missingBlocksAt(mc.world, selected, anchorPos, facing)
                : MultiblockBlueprintStructure.totalRequiredBlocks(selected);

        boolean creative = player.capabilities != null && player.capabilities.isCreativeMode;
        boolean hasAllItems = creative;
        if (!creative) {
            hasAllItems = true;
            for (Map.Entry<Block, Integer> entry : required.entrySet()) {
                if (MultiblockBlueprintStructure.countAvailableInInventory(player, entry.getKey()) < entry.getValue()) {
                    hasAllItems = false;
                    break;
                }
            }
        }

        rotateBtn.displayString = I18n.format("cropmanager.projector.rotate_btn",
                I18n.format("cropmanager.dir." + facing.getName()));
        clearBtn.enabled = MultiblockProjectorData.isAnchored(stack);
        instantBtn.enabled = ManagerConfig.projectorAllowInstantBuild && inRange && conflicts == 0 && hasAllItems;

        FarmGuiStyle.panel(guiLeft, guiTop, GUI_W, GUI_H);
        FarmGuiStyle.title(fontRenderer, I18n.format("item.cropmanager.multiblock_projector.name"),
                guiLeft + 10, guiTop + 8, GUI_W - 36);

        // Left column: blueprint list
        Blueprint[] all = Blueprint.values();
        int lx = guiLeft + LIST_X;
        int ly = guiTop + LIST_Y;
        for (int i = 0; i < all.length; i++) {
            Blueprint bp = all[i];
            int ry = ly + i * ROW_H;
            boolean isSel = bp == selected;
            boolean hovered = mouseX >= lx && mouseX < lx + LIST_W && mouseY >= ry && mouseY < ry + ROW_H - 2;
            int bg = isSel ? 0x5542B8D6 : (hovered ? 0x3342B8D6 : 0x22000000);
            Gui.drawRect(lx, ry, lx + LIST_W, ry + ROW_H - 2, bg);
            if (isSel) {
                Gui.drawRect(lx, ry, lx + 2, ry + ROW_H - 2, 0xFF42D6F0);
            }

            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(bp.controllerBlock()), lx + 4, ry + 3);
            RenderHelper.disableStandardItemLighting();

            String title = fontRenderer.trimStringToWidth(I18n.format(bp.translationKey()), LIST_W - 26);
            fontRenderer.drawString(title, lx + 23, ry + 3, FarmGuiStyle.ink());
            fontRenderer.drawString(bp.dimensionLabel(), lx + 23, ry + 13, FarmGuiStyle.mutedInk());
        }

        // Right column: details & materials
        int rx = guiLeft + 132;
        int ry = guiTop + 26;
        String selTitle = fontRenderer.trimStringToWidth(I18n.format(selected.translationKey()), 134);
        fontRenderer.drawString("\u00a7l" + selTitle + "\u00a7r", rx, ry, FarmGuiStyle.ink());
        String subStatus = inRange
                ? I18n.format("cropmanager.projector.gui_anchored",
                        Integer.valueOf(anchorPos.getX()), Integer.valueOf(anchorPos.getY()), Integer.valueOf(anchorPos.getZ()))
                : I18n.format("cropmanager.projector.gui_preview");
        fontRenderer.drawString(fontRenderer.trimStringToWidth(subStatus, 134), rx, ry + 11, FarmGuiStyle.mutedInk());

        int matY = ry + 26;
        if (required.isEmpty() && inRange) {
            fontRenderer.drawString(I18n.format("cropmanager.projector.ready_complete"), rx, matY + 4, FarmGuiStyle.goodInk());
        } else {
            for (Map.Entry<Block, Integer> entry : required.entrySet()) {
                Block block = entry.getKey();
                int req = entry.getValue();
                int avail = creative ? req : MultiblockBlueprintStructure.countAvailableInInventory(player, block);
                RenderHelper.enableGUIStandardItemLighting();
                mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(block), rx, matY);
                RenderHelper.disableStandardItemLighting();
                String bName = fontRenderer.trimStringToWidth(I18n.format(block.getTranslationKey() + ".name"), 114);
                fontRenderer.drawString(bName, rx + 20, matY + 1, FarmGuiStyle.ink());
                String qty = creative ? (req + "x") : (avail + " / " + req);
                int color = avail >= req ? FarmGuiStyle.goodInk() : FarmGuiStyle.warningInk();
                fontRenderer.drawString(qty, rx + 20, matY + 10, color);
                matY += 22;
            }
        }

        if (inRange && conflicts > 0) {
            fontRenderer.drawString(I18n.format("cropmanager.projector.obstructed_short", Integer.valueOf(conflicts)),
                    rx, guiTop + 100, FarmGuiStyle.warningInk());
        }

        super.drawScreen(mouseX, mouseY, partialTicks);

        // Layer label centered between < and >
        String layerLabel = viewLayer < 0
                ? I18n.format("cropmanager.projector.layer_all")
                : I18n.format("cropmanager.projector.layer_num", Integer.valueOf(viewLayer + 1), Integer.valueOf(selected.height));
        String fittedLayer = fontRenderer.trimStringToWidth(layerLabel, 92);
        int lw = fontRenderer.getStringWidth(fittedLayer);
        fontRenderer.drawString(fittedLayer, rx + (134 - lw) / 2, guiTop + 140, FarmGuiStyle.ink());

        ThemeToggleButton.drawTooltipIfHovered(this, themeBtn, mouseX, mouseY);
        if (instantBtn.isMouseOver() && !instantBtn.enabled) {
            List<String> tips = new ArrayList<>();
            if (!ManagerConfig.projectorAllowInstantBuild) {
                tips.add(I18n.format("cropmanager.projector.disabled"));
            } else if (!inRange) {
                tips.add(I18n.format("cropmanager.projector.tip_anchor_first"));
            } else if (conflicts > 0) {
                tips.add(I18n.format("cropmanager.projector.obstructed", Integer.valueOf(conflicts)));
            } else if (!hasAllItems) {
                tips.add(I18n.format("cropmanager.projector.tip_missing_items"));
            }
            if (!tips.isEmpty()) {
                drawHoveringText(tips, mouseX, mouseY);
            }
        }
    }
}
