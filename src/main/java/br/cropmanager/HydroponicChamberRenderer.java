package br.cropmanager;

import ic2.api.crops.CropCard;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Renders the planted IC2 crop growing on top of the {@link HydroponicChamberTile}
 * inside its Greenhouse Glass dome, inspired by Immersive Engineering's Garden Cloche.
 */
public final class HydroponicChamberRenderer extends TileEntitySpecialRenderer<HydroponicChamberTile> {
    @Nullable
    public static ResourceLocation stageSpriteLocation(@Nullable CropCard card, int stage) {
        if (card == null) return null;
        List<ResourceLocation> locs = card.getTexturesLocation();
        if (locs == null || locs.isEmpty()) return null;
        int index = Math.max(0, Math.min(locs.size() - 1, stage - 1));
        return locs.get(index);
    }

    @Override
    public void render(HydroponicChamberTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (tile == null || tile.getWorld() == null) return;
        CropCard card = tile.activeCrop();
        if (card == null) return;
        int stage = tile.visualCropStage(card);
        ResourceLocation spriteLoc = stageSpriteLocation(card, stage);
        if (spriteLoc == null) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureMapBlocks() == null) return;
        TextureAtlasSprite sprite = mc.getTextureMapBlocks().getAtlasSprite(spriteLoc.toString());
        if (sprite == null) return;

        // Garden Cloche-style smooth growth scaling inside the upper glass dome
        float ratio = tile.growthRatio();
        double scaleXZ = 0.24 + 0.14 * ratio; // 0.24..0.38 half-width inside the 1x1 glass enclosure
        double height = 0.42 + 0.43 * ratio;  // 0.42..0.85 tall above the chamber top

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + 1.002, z + 0.5);
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            double u0 = sprite.getMinU();
            double u1 = sprite.getMaxU();
            double v0 = sprite.getMinV();
            double v1 = sprite.getMaxV();

            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_NORMAL);

            // Crossed diagonal botanical quads (X-pattern) + inner hashtag offset for lush volume
            drawCrossedQuad(buf, -scaleXZ, 0.0, -scaleXZ, scaleXZ, height, scaleXZ, u0, v0, u1, v1);
            drawCrossedQuad(buf, -scaleXZ, 0.0, scaleXZ, scaleXZ, height, -scaleXZ, u0, v0, u1, v1);

            tess.draw();
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
    }

    private static void drawCrossedQuad(BufferBuilder buf,
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            double u0, double v0, double u1, double v1) {
        buf.pos(x0, y0, z0).tex(u0, v1).normal(0.0F, 1.0F, 0.0F).endVertex();
        buf.pos(x0, y1, z0).tex(u0, v0).normal(0.0F, 1.0F, 0.0F).endVertex();
        buf.pos(x1, y1, z1).tex(u1, v0).normal(0.0F, 1.0F, 0.0F).endVertex();
        buf.pos(x1, y0, z1).tex(u1, v1).normal(0.0F, 1.0F, 0.0F).endVertex();

        buf.pos(x1, y0, z1).tex(u0, v1).normal(0.0F, 1.0F, 0.0F).endVertex();
        buf.pos(x1, y1, z1).tex(u0, v0).normal(0.0F, 1.0F, 0.0F).endVertex();
        buf.pos(x0, y1, z0).tex(u1, v0).normal(0.0F, 1.0F, 0.0F).endVertex();
        buf.pos(x0, y0, z0).tex(u1, v1).normal(0.0F, 1.0F, 0.0F).endVertex();
    }
}
