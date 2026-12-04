package br.cropmanager;

import java.awt.Rectangle;
import java.io.IOException;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Compact 4-slot cardinal fluid filter GUI (N, S, E/L, W/O) for the Fluid Pipe Router (GUI ID 28).
 * Accepts fluid containers on left-click, HEI/JEI ghost drag-and-drop, and right-click to clear.
 */
@SideOnly(Side.CLIENT)
public final class FluidPipeRouterGui extends GuiContainer {
    public static final EnumFacing[] CARDINAL_FACES = {
        EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST
    };
    private static final int SLOT_START_X = 25;
    private static final int SLOT_STEP_X = 36;
    private static final int SLOT_Y = 42;
    private static final int SLOT_SIZE = 16;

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
    }

    public Rectangle getSlotBounds(int index) {
        int slotX = guiLeft + SLOT_START_X + index * SLOT_STEP_X;
        int slotY = guiTop + SLOT_Y;
        return new Rectangle(slotX - 1, slotY - 1, 18, 18);
    }

    public void applyGhostFluidFilter(int index, @Nullable FluidStack fluid) {
        if (index < 0 || index >= CARDINAL_FACES.length) return;
        EnumFacing face = CARDINAL_FACES[index];
        ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.RouterFilter(router, inventorySlots.windowId, face, fluid));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ThemeToggleButton.ID) {
            FarmGuiStyle.toggleTheme();
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        for (int i = 0; i < CARDINAL_FACES.length; i++) {
            int relX = SLOT_START_X + i * SLOT_STEP_X;
            if (isPointInRegion(relX - 1, SLOT_Y - 1, 18, 18, mouseX, mouseY)) {
                EnumFacing face = CARDINAL_FACES[i];
                if (mouseButton == 1) {
                    ManagerNetwork.CHANNEL.sendToServer(
                            new ManagerNetwork.Action(router, inventorySlots.windowId, 10 + face.getIndex()));
                    return;
                }
                if (mouseButton == 0) {
                    FluidStack sample = FluidUtil.getFluidContained(mc.player.inventory.getItemStack());
                    if (sample == null) sample = FluidUtil.getFluidContained(mc.player.getHeldItemMainhand());
                    if (sample == null) sample = FluidUtil.getFluidContained(mc.player.getHeldItemOffhand());
                    if (sample != null) {
                        ManagerNetwork.CHANNEL.sendToServer(
                                new ManagerNetwork.Action(router, inventorySlots.windowId, face.getIndex()));
                    }
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        ThemeToggleButton.drawTooltipIfHovered(this, themeButton, mouseX, mouseY);
        for (int i = 0; i < CARDINAL_FACES.length; i++) {
            int relX = SLOT_START_X + i * SLOT_STEP_X;
            if (isPointInRegion(relX - 1, SLOT_Y - 1, 18, 18, mouseX, mouseY)) {
                EnumFacing face = CARDINAL_FACES[i];
                FluidStack filter = router.routerFilter(face);
                String shortDir = I18n.format("cropmanager.router_dir_short_" + face.getName());
                String fullDir = I18n.format("cropmanager.router_dir_" + face.getName());
                String fluidName = (filter == null || filter.getFluid() == null)
                        ? I18n.format("cropmanager.fluid_pipe_router_any")
                        : filter.getLocalizedName();
                drawHoveringText(Arrays.asList(
                        fullDir + " (" + shortDir + ")",
                        fluidName,
                        "\u00a77" + I18n.format("cropmanager.fluid_pipe_router_tip_set"),
                        "\u00a77" + I18n.format("cropmanager.fluid_pipe_router_tip_clear")), mouseX, mouseY);
                break;
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        FarmGuiStyle.panel(guiLeft, guiTop, xSize, ySize);
        for (int i = 0; i < CARDINAL_FACES.length; i++) {
            int slotX = guiLeft + SLOT_START_X + i * SLOT_STEP_X;
            int slotY = guiTop + SLOT_Y;
            FarmGuiStyle.slot(slotX, slotY);
            FluidStack filter = router.routerFilter(CARDINAL_FACES[i]);
            if (filter != null && filter.getFluid() != null) {
                drawFluidIcon(slotX, slotY, filter);
            }
        }
        for (Slot slot : inventorySlots.inventorySlots) {
            FarmGuiStyle.slot(guiLeft + slot.xPos, guiTop + slot.yPos);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        FarmGuiStyle.title(fontRenderer, I18n.format("tile.cropmanager.fluid_pipe_router.name"), 8, 7, 148);
        for (int i = 0; i < CARDINAL_FACES.length; i++) {
            EnumFacing face = CARDINAL_FACES[i];
            int relX = SLOT_START_X + i * SLOT_STEP_X;
            String shortDir = I18n.format("cropmanager.router_dir_short_" + face.getName());
            int labelWidth = fontRenderer.getStringWidth(shortDir);
            fontRenderer.drawString(shortDir, relX + (SLOT_SIZE - labelWidth) / 2, SLOT_Y - 12, FarmGuiStyle.ink());
            if (isPointInRegion(relX - 1, SLOT_Y - 1, 18, 18, mouseX, mouseY)) {
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                GlStateManager.colorMask(true, true, true, false);
                drawRect(relX, SLOT_Y, relX + SLOT_SIZE, SLOT_Y + SLOT_SIZE, 0x80FFFFFF);
                GlStateManager.colorMask(true, true, true, true);
                GlStateManager.enableDepth();
            }
        }
        String hint = I18n.format("cropmanager.fluid_pipe_router_hint");
        String trimmedHint = fontRenderer.trimStringToWidth(hint, 160);
        int hintWidth = fontRenderer.getStringWidth(trimmedHint);
        fontRenderer.drawString(trimmedHint, (xSize - hintWidth) / 2, 70, FarmGuiStyle.mutedInk());
    }

    private void drawFluidIcon(int x, int y, FluidStack stack) {
        TextureAtlasSprite sprite = FluidRenderColors.stillSprite(stack);
        int color = stack.getFluid().getColor(stack);
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.color(r, g, b, 1.0F);
        drawTexturedModalRect(x, y, sprite, SLOT_SIZE, SLOT_SIZE);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
    }
}
