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

        // Glass-cloche terrarium growth scaling inside the internal substrate bed (y=5.56..10.0 px)
        float ratio = tile.growthRatio();
        double scaleXZ = 0.14 + 0.12 * ratio; // 0.14..0.26 half-width inside the 1.6..14.4 px chamber
        double height = 0.16 + 0.13 * ratio;  // 0.16..0.29 tall above the substrate bed

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + (5.56 / 16.0), z + 0.5);
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_NORMAL);

            // Render crop-appropriate substrate bed surface on top of the internal tray
            TextureAtlasSprite soilSprite = resolveSubstrateSprite(card);
            if (soilSprite != null) {
                double sU0 = soilSprite.getMinU(), sU1 = soilSprite.getMaxU();
                double sV0 = soilSprite.getMinV(), sV1 = soilSprite.getMaxV();
                double bed = 0.39;
                buf.pos(-bed, 0.002, -bed).tex(sU0, sV0).normal(0, 1, 0).endVertex();
                buf.pos(-bed, 0.002,  bed).tex(sU0, sV1).normal(0, 1, 0).endVertex();
                buf.pos( bed, 0.002,  bed).tex(sU1, sV1).normal(0, 1, 0).endVertex();
                buf.pos( bed, 0.002, -bed).tex(sU1, sV0).normal(0, 1, 0).endVertex();
            }

            double u0 = sprite.getMinU();
            double u1 = sprite.getMaxU();
            double v0 = sprite.getMinV();
            double v1 = sprite.getMaxV();

            // Central tuft + four corner tufts for lush terrarium cluster matching the cloche art
            drawCrossedQuad(buf, -scaleXZ, 0.0, -scaleXZ, scaleXZ, height, scaleXZ, u0, v0, u1, v1);
            drawCrossedQuad(buf, -scaleXZ, 0.0, scaleXZ, scaleXZ, height, -scaleXZ, u0, v0, u1, v1);

            double off = 0.18;
            double subXZ = scaleXZ * 0.58;
            double subH = height * 0.78;
            drawTuft(buf, -off, -off, subXZ, subH, u0, v0, u1, v1);
            drawTuft(buf,  off, -off, subXZ, subH, u0, v0, u1, v1);
            drawTuft(buf, -off,  off, subXZ, subH, u0, v0, u1, v1);
            drawTuft(buf,  off,  off, subXZ, subH, u0, v0, u1, v1);

            tess.draw();
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
    }

    private static void drawTuft(BufferBuilder buf, double cx, double cz, double r, double h,
                                 double u0, double v0, double u1, double v1) {
        drawCrossedQuad(buf, cx - r, 0.0, cz - r, cx + r, h, cz + r, u0, v0, u1, v1);
        drawCrossedQuad(buf, cx - r, 0.0, cz + r, cx + r, h, cz - r, u0, v0, u1, v1);
    }

    private static TextureAtlasSprite resolveSubstrateSprite(CropCard crop) {
        String id = crop.getId() != null ? crop.getId().toLowerCase(java.util.Locale.ROOT) : "";
        String loc = "minecraft:blocks/farmland_wet";
        if ("cryolotus".equals(id)) loc = "minecraft:blocks/ice_packed";
        else if ("quartzreed".equals(id)) loc = "minecraft:blocks/sand";
        else if ("radbloom".equals(id)) loc = "minecraft:blocks/dirt";
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(loc);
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
