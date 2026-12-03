package br.cropmanager.projector.client;

import br.cropmanager.CropManager;
import br.cropmanager.ManagerConfig;
import br.cropmanager.ManagerNetwork;
import br.cropmanager.MultiblockBlueprintStructure;
import br.cropmanager.MultiblockBlueprintStructure.Blueprint;
import br.cropmanager.MultiblockBlueprintStructure.Cell;
import br.cropmanager.MultiblockBlueprintStructure.CellStatus;
import br.cropmanager.projector.MultiblockProjectorData;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client-only holographic projection renderer, HUD progress overlay, and sneak-scroll rotator.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = CropManager.ID, value = Side.CLIENT)
public final class MultiblockProjectorRenderer {

    private static final class ActiveProjection {
        final ItemStack stack;
        final Blueprint blueprint;
        final BlockPos anchorPos;
        final EnumFacing facing;
        final int viewLayer;
        final boolean anchored;

        ActiveProjection(ItemStack stack, Blueprint blueprint, BlockPos anchorPos,
                EnumFacing facing, int viewLayer, boolean anchored) {
            this.stack = stack;
            this.blueprint = blueprint;
            this.anchorPos = anchorPos;
            this.facing = facing;
            this.viewLayer = viewLayer;
            this.anchored = anchored;
        }
    }

    private MultiblockProjectorRenderer() {}

    @Nullable
    private static ActiveProjection resolveProjection(Minecraft mc, float partialTicks) {
        EntityPlayer player = mc.player;
        if (player == null || mc.world == null) return null;

        double maxDist = Math.max(8, ManagerConfig.projectorMaxRange) * 1.5;
        double maxDistSq = maxDist * maxDist;
        int dim = mc.world.provider.getDimension();

        ItemStack held = findHeldProjector(player);
        if (!held.isEmpty()) {
            Blueprint bp = MultiblockProjectorData.getBlueprint(held);
            int viewLayer = MultiblockProjectorData.getViewLayer(held);
            if (MultiblockProjectorData.isAnchored(held) && MultiblockProjectorData.getAnchorDim(held) == dim) {
                BlockPos anchor = MultiblockProjectorData.getAnchorPos(held);
                if (anchor != null && player.getDistanceSqToCenter(anchor) <= maxDistSq) {
                    return new ActiveProjection(held, bp, anchor, MultiblockProjectorData.getLockedFacing(held), viewLayer, true);
                }
            }
            RayTraceResult hit = player.rayTrace(6.5D, partialTicks);
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
                BlockPos base = mc.world.getBlockState(hit.getBlockPos()).getBlock().isReplaceable(mc.world, hit.getBlockPos())
                        ? hit.getBlockPos() : hit.getBlockPos().offset(hit.sideHit);
                EnumFacing front = MultiblockProjectorData.effectiveFacing(held, player);
                return new ActiveProjection(held, bp, base, front, viewLayer, false);
            }
        }

        // Immersive Engineering behavior: keep anchored projection visible while building from hotbar/inventory
        for (int i = 0; i < player.inventory.mainInventory.size(); i++) {
            ItemStack candidate = player.inventory.mainInventory.get(i);
            if (candidate.isEmpty() || candidate.getItem() != CropManager.MULTIBLOCK_PROJECTOR) continue;
            if (!MultiblockProjectorData.isAnchored(candidate) || MultiblockProjectorData.getAnchorDim(candidate) != dim) continue;
            BlockPos anchor = MultiblockProjectorData.getAnchorPos(candidate);
            if (anchor != null && player.getDistanceSqToCenter(anchor) <= maxDistSq) {
                return new ActiveProjection(candidate, MultiblockProjectorData.getBlueprint(candidate),
                        anchor, MultiblockProjectorData.getLockedFacing(candidate),
                        MultiblockProjectorData.getViewLayer(candidate), true);
            }
        }
        return null;
    }

    private static ItemStack findHeldProjector(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (!main.isEmpty() && main.getItem() == CropManager.MULTIBLOCK_PROJECTOR) return main;
        ItemStack off = player.getHeldItemOffhand();
        if (!off.isEmpty() && off.getItem() == CropManager.MULTIBLOCK_PROJECTOR) return off;
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onMouseScroll(MouseEvent event) {
        if (event.getDwheel() == 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null || mc.player == null || !mc.player.isSneaking()) return;
        ItemStack main = mc.player.getHeldItemMainhand();
        if (main.isEmpty() || main.getItem() != CropManager.MULTIBLOCK_PROJECTOR) return;

        MultiblockProjectorData.rotateClockwise(main);
        ManagerNetwork.CHANNEL.sendToServer(new ManagerNetwork.ProjectorAction(
                EnumHand.MAIN_HAND, ManagerNetwork.ProjectorAction.ROTATE, 0));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        ActiveProjection proj = resolveProjection(mc, event.getPartialTicks());
        if (proj == null || mc.world == null) return;
        Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;

        double camX = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * event.getPartialTicks();
        double camY = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * event.getPartialTicks();
        double camZ = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * event.getPartialTicks();

        List<Cell> cells = MultiblockBlueprintStructure.cells(proj.blueprint, proj.anchorPos, proj.facing);
        if (cells.isEmpty()) return;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Cell c : cells) {
            if (proj.viewLayer >= 0 && c.layer != proj.viewLayer) continue;
            minX = Math.min(minX, c.pos.getX());
            minY = Math.min(minY, c.pos.getY());
            minZ = Math.min(minZ, c.pos.getZ());
            maxX = Math.max(maxX, c.pos.getX());
            maxY = Math.max(maxY, c.pos.getY());
            maxZ = Math.max(maxZ, c.pos.getZ());
        }
        if (minX == Integer.MAX_VALUE) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(-camX, -camY, -camZ);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);

        try {
            // 1. Render holographic ghost blocks
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            BlockRendererDispatcher dispatcher = mc.getBlockRendererDispatcher();
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);

            for (Cell cell : cells) {
                if (proj.viewLayer >= 0 && cell.layer != proj.viewLayer) continue;
                if (cell.isInteriorAir) continue;
                CellStatus status = MultiblockBlueprintStructure.evaluateCell(mc.world, cell, proj.facing);
                if (status != CellStatus.MISSING) continue;

                float r = cell.isController ? 0.35F : 0.45F;
                float g = cell.isController ? 1.00F : 0.85F;
                float b = cell.isController ? 0.55F : 1.00F;
                int a = cell.isController ? 170 : 140;
                drawGhostBlock(buf, dispatcher, cell.expected, cell.pos,
                        (int) (r * 255), (int) (g * 255), (int) (b * 255), a);
            }
            tess.draw();

            // 2. Render outer bounding box & conflict boxes
            GlStateManager.disableTexture2D();
            AxisAlignedBB bounds = new AxisAlignedBB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1).grow(0.004D);
            RenderGlobal.drawSelectionBoundingBox(bounds, 0.25F, 0.85F, 1.0F, proj.anchored ? 0.75F : 0.45F);

            GlStateManager.disableDepth();
            for (Cell cell : cells) {
                if (proj.viewLayer >= 0 && cell.layer != proj.viewLayer) continue;
                if (MultiblockBlueprintStructure.evaluateCell(mc.world, cell, proj.facing) == CellStatus.CONFLICT) {
                    AxisAlignedBB box = new AxisAlignedBB(cell.pos).shrink(0.02D);
                    RenderGlobal.renderFilledBox(box, 1.0F, 0.18F, 0.18F, 0.35F);
                    RenderGlobal.drawSelectionBoundingBox(box, 1.0F, 0.25F, 0.25F, 0.90F);
                }
            }
        } finally {
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    private static void drawGhostBlock(BufferBuilder buf, BlockRendererDispatcher dispatcher,
            IBlockState state, BlockPos pos, int r, int g, int b, int a) {
        IBakedModel model = dispatcher.getModelForState(state);
        if (model == null) return;
        final double scale = 0.86D;
        final double offset = (1.0D - scale) * 0.5D;
        emitQuads(buf, model.getQuads(state, null, 0L), pos, scale, offset, r, g, b, a);
        for (EnumFacing face : EnumFacing.values()) {
            emitQuads(buf, model.getQuads(state, face, 0L), pos, scale, offset, r, g, b, a);
        }
    }

    private static void emitQuads(BufferBuilder buf, List<BakedQuad> quads, BlockPos pos,
            double scale, double offset, int r, int g, int b, int a) {
        for (int i = 0; i < quads.size(); i++) {
            int[] data = quads.get(i).getVertexData();
            int stride = data.length / 4;
            if (stride < 6) continue;
            for (int v = 0; v < 4; v++) {
                int base = v * stride;
                float vx = Float.intBitsToFloat(data[base]);
                float vy = Float.intBitsToFloat(data[base + 1]);
                float vz = Float.intBitsToFloat(data[base + 2]);
                float u = Float.intBitsToFloat(data[base + 4]);
                float vCoord = Float.intBitsToFloat(data[base + 5]);
                buf.pos(pos.getX() + offset + vx * scale,
                        pos.getY() + offset + vy * scale,
                        pos.getZ() + offset + vz * scale)
                        .tex(u, vCoord)
                        .color(r, g, b, a)
                        .endVertex();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) return;
        ActiveProjection proj = resolveProjection(mc, event.getPartialTicks());
        if (proj == null || !proj.anchored || mc.world == null) return;

        int totalSolid = 0;
        int matchedSolid = 0;
        int conflicts = 0;
        for (Cell cell : MultiblockBlueprintStructure.cells(proj.blueprint, proj.anchorPos, proj.facing)) {
            CellStatus status = MultiblockBlueprintStructure.evaluateCell(mc.world, cell, proj.facing);
            if (!cell.isInteriorAir) {
                totalSolid++;
                if (status == CellStatus.MATCHED) matchedSolid++;
            }
            if (status == CellStatus.CONFLICT) conflicts++;
        }

        String line1 = I18n.format(proj.blueprint.translationKey()) + " (" + matchedSolid + "/" + totalSolid + ")";
        String line2 = conflicts > 0
                ? I18n.format("cropmanager.projector.obstructed_short", Integer.valueOf(conflicts))
                : (matchedSolid == totalSolid
                        ? I18n.format("cropmanager.projector.ready_complete")
                        : I18n.format("cropmanager.projector.hud_hint"));
        int color2 = conflicts > 0 ? 0xFFFF6666 : (matchedSolid == totalSolid ? 0xFF77FF99 : 0xFF88E0FF);

        int w = Math.max(mc.fontRenderer.getStringWidth(line1), mc.fontRenderer.getStringWidth(line2)) + 12;
        int x = 8;
        int y = 8;
        Gui.drawRect(x, y, x + w, y + 26, 0x9912161B);
        mc.fontRenderer.drawStringWithShadow(line1, x + 6, y + 4, 0xFFFFFFFF);
        mc.fontRenderer.drawStringWithShadow(line2, x + 6, y + 14, color2);
    }
}
