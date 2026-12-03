package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Renders the rotating side gears on the 1x2 Thermal Crusher (weed_ex_crusher) when active.
 */
@SideOnly(Side.CLIENT)
public final class WeedExCrusherRenderer extends TileEntitySpecialRenderer<WeedExCrusherTile> {
    private static final ResourceLocation GEAR_TEX = new ResourceLocation(CropManager.ID, "textures/blocks/weed_ex_crusher_gear.png");

    @Override
    public void render(WeedExCrusherTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (tile.getWorld() == null) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() != CropManager.WEED_EX_CRUSHER) return;

        EnumFacing facing = state.getValue(WeedExFactoryBlock.FACING);
        boolean active = state.getValue(WeedExFactoryBlock.ACTIVE);
        float angle = active ? (float) (((tile.getWorld().getTotalWorldTime() + partialTicks) * 8.0) % 360.0) : 0.0F;

        GlStateManager.pushMatrix();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        bindTexture(GEAR_TEX);
        try {
            GlStateManager.translate(x + 0.5, y, z + 0.5);
            GlStateManager.rotate(-facing.getHorizontalAngle() + 180.0F, 0, 1, 0);

            // Left gear on upper crusher housing (X = -0.47, Y = 1.18)
            drawGear(-0.47, 1.18, 0.0, 0.22, angle);
            // Right drive gear on lower shaft (X = +0.47, Y = 0.65)
            drawGear(0.47, 0.65, 0.0, 0.20, -angle);
        } finally {
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
    }

    private static void drawGear(double cx, double cy, double cz, double radius, float angle) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, cz);
        GlStateManager.rotate(angle, 1, 0, 0);
        // Core hub + 2 crossed tooth bars
        drawBox(-0.04, -radius * 0.72, -radius * 0.72, 0.04, radius * 0.72, radius * 0.72);
        drawBox(-0.03, -radius, -radius * 0.26, 0.03, radius, radius * 0.26);
        drawBox(-0.03, -radius * 0.26, -radius, 0.03, radius * 0.26, radius);
        GlStateManager.popMatrix();
    }

    private static void drawBox(double x0, double y0, double z0, double x1, double y1, double z1) {
        BufferBuilder buf = Tessellator.getInstance().getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        // -X
        buf.pos(x0, y0, z1).tex(0, 1).endVertex(); buf.pos(x0, y1, z1).tex(0, 0).endVertex();
        buf.pos(x0, y1, z0).tex(1, 0).endVertex(); buf.pos(x0, y0, z0).tex(1, 1).endVertex();
        // +X
        buf.pos(x1, y0, z0).tex(0, 1).endVertex(); buf.pos(x1, y1, z0).tex(0, 0).endVertex();
        buf.pos(x1, y1, z1).tex(1, 0).endVertex(); buf.pos(x1, y0, z1).tex(1, 1).endVertex();
        // -Z
        buf.pos(x0, y0, z0).tex(0, 1).endVertex(); buf.pos(x0, y1, z0).tex(0, 0).endVertex();
        buf.pos(x1, y1, z0).tex(1, 0).endVertex(); buf.pos(x1, y0, z0).tex(1, 1).endVertex();
        // +Z
        buf.pos(x1, y0, z1).tex(0, 1).endVertex(); buf.pos(x1, y1, z1).tex(0, 0).endVertex();
        buf.pos(x0, y1, z1).tex(1, 0).endVertex(); buf.pos(x0, y0, z1).tex(1, 1).endVertex();
        // +Y
        buf.pos(x0, y1, z0).tex(0, 0).endVertex(); buf.pos(x0, y1, z1).tex(0, 1).endVertex();
        buf.pos(x1, y1, z1).tex(1, 1).endVertex(); buf.pos(x1, y1, z0).tex(1, 0).endVertex();
        // -Y
        buf.pos(x0, y0, z1).tex(0, 0).endVertex(); buf.pos(x0, y0, z0).tex(0, 1).endVertex();
        buf.pos(x1, y0, z0).tex(1, 1).endVertex(); buf.pos(x1, y0, z1).tex(1, 0).endVertex();
        Tessellator.getInstance().draw();
    }
}
