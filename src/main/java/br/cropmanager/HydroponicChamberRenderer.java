package br.cropmanager;

import ic2.api.crops.CropCard;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Renders the inserted soil block and live IC2 crop growth inside the glass chamber
 * of the 1x3 {@link HydroponicChamberTile}, aligned to the Blockbench industrial_growth_chamber model.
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

    static String soilTopTexture(@Nullable Block soil) {
        if (soil == Blocks.FARMLAND) return "minecraft:blocks/farmland_wet";
        if (soil == Blocks.GRASS) return "minecraft:blocks/grass_top";
        if (soil == Blocks.SAND) return "minecraft:blocks/sand";
        if (soil == Blocks.SOUL_SAND) return "minecraft:blocks/soul_sand";
        if (soil == Blocks.PACKED_ICE) return "minecraft:blocks/ice_packed";
        if (soil == CropManager.RADIOACTIVE_SOIL) return "cropmanager:blocks/radioactive_soil";
        if (soil == CropManager.RAISED_PLANTER_BED) return "cropmanager:blocks/raised_planter_bed_top";
        return "minecraft:blocks/dirt";
    }

    static String soilSideTexture(@Nullable Block soil) {
        if (soil == Blocks.SAND) return "minecraft:blocks/sand";
        if (soil == Blocks.SOUL_SAND) return "minecraft:blocks/soul_sand";
        if (soil == Blocks.PACKED_ICE) return "minecraft:blocks/ice_packed";
        if (soil == CropManager.RADIOACTIVE_SOIL) return "cropmanager:blocks/radioactive_soil";
        if (soil == CropManager.RAISED_PLANTER_BED) return "cropmanager:blocks/raised_planter_bed_side";
        return "minecraft:blocks/dirt";
    }

    @Override
    public void render(HydroponicChamberTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (tile == null || tile.getWorld() == null) return;
        Block soil = tile.activeSoilBlock();
        CropCard card = tile.activeCrop();
        if (soil == null && card == null) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureMapBlocks() == null) return;

        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        int light = tile.getWorld().getCombinedLight(tile.getPos().up(), tile.progress > 0 ? 12 : 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
        GlStateManager.disableLighting();
        GlStateManager.pushMatrix();
        // Position inside the glass chamber matching the Blockbench soil_bed (Y=13.5..16.8 / 16)
        GlStateManager.translate(x + 0.5, y + (9.0 / 16.0), z + 0.5);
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

            double soilTopY = 0.0;
            if (soil != null) {
                soilTopY = 2.2 / 16.0;
                TextureAtlasSprite topSprite = mc.getTextureMapBlocks().getAtlasSprite(soilTopTexture(soil));
                TextureAtlasSprite sideSprite = mc.getTextureMapBlocks().getAtlasSprite(soilSideTexture(soil));
                if (topSprite != null && sideSprite != null) {
                    drawSoilSlab(buf, 6.5 / 16, soilTopY, topSprite, sideSprite);
                }
            }

            if (card != null) {
                int stage = tile.visualCropStage(card);
                ResourceLocation spriteLoc = stageSpriteLocation(card, stage);
                TextureAtlasSprite sprite = spriteLoc == null ? null
                        : mc.getTextureMapBlocks().getAtlasSprite(spriteLoc.toString());
                if (sprite != null) {
                    float ratio = tile.growthRatio();
                    double scaleXZ = 0.12 + 0.12 * ratio;
                    double height = 0.14 + 0.26 * ratio;
                    double u0 = sprite.getMinU(), u1 = sprite.getMaxU();
                    double v0 = sprite.getMinV(), v1 = sprite.getMaxV();

                    drawTuft(buf, 0.0, 0.0, soilTopY, scaleXZ, height, u0, v0, u1, v1);
                    double off = 0.14;
                    double subXZ = scaleXZ * 0.62;
                    double subH = height * 0.80;
                    drawTuft(buf, -off, -off, soilTopY, subXZ, subH, u0, v0, u1, v1);
                    drawTuft(buf,  off, -off, soilTopY, subXZ, subH, u0, v0, u1, v1);
                    drawTuft(buf, -off,  off, soilTopY, subXZ, subH, u0, v0, u1, v1);
                    drawTuft(buf,  off,  off, soilTopY, subXZ, subH, u0, v0, u1, v1);
                }
            }

            tess.draw();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            if (lit) GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
    }

    private static void drawSoilSlab(BufferBuilder buf, double half, double h,
            TextureAtlasSprite top, TextureAtlasSprite side) {
        double tu0 = top.getMinU(), tu1 = top.getMaxU(), tv0 = top.getMinV(), tv1 = top.getMaxV();
        buf.pos(-half, h, -half).tex(tu0, tv0).normal(0, 1, 0).endVertex();
        buf.pos(-half, h,  half).tex(tu0, tv1).normal(0, 1, 0).endVertex();
        buf.pos( half, h,  half).tex(tu1, tv1).normal(0, 1, 0).endVertex();
        buf.pos( half, h, -half).tex(tu1, tv0).normal(0, 1, 0).endVertex();

        double su0 = side.getMinU(), su1 = side.getMaxU();
        double sv0 = side.getMinV(), sv1 = side.getMinV() + (side.getMaxV() - side.getMinV()) * 0.35;
        // North (-Z)
        buf.pos(-half, 0, -half).tex(su0, sv1).normal(0, 0, -1).endVertex();
        buf.pos(-half, h, -half).tex(su0, sv0).normal(0, 0, -1).endVertex();
        buf.pos( half, h, -half).tex(su1, sv0).normal(0, 0, -1).endVertex();
        buf.pos( half, 0, -half).tex(su1, sv1).normal(0, 0, -1).endVertex();
        // South (+Z)
        buf.pos( half, 0, half).tex(su0, sv1).normal(0, 0, 1).endVertex();
        buf.pos( half, h, half).tex(su0, sv0).normal(0, 0, 1).endVertex();
        buf.pos(-half, h, half).tex(su1, sv0).normal(0, 0, 1).endVertex();
        buf.pos(-half, 0, half).tex(su1, sv1).normal(0, 0, 1).endVertex();
        // West (-X)
        buf.pos(-half, 0,  half).tex(su0, sv1).normal(-1, 0, 0).endVertex();
        buf.pos(-half, h,  half).tex(su0, sv0).normal(-1, 0, 0).endVertex();
        buf.pos(-half, h, -half).tex(su1, sv0).normal(-1, 0, 0).endVertex();
        buf.pos(-half, 0, -half).tex(su1, sv1).normal(-1, 0, 0).endVertex();
        // East (+X)
        buf.pos(half, 0, -half).tex(su0, sv1).normal(1, 0, 0).endVertex();
        buf.pos(half, h, -half).tex(su0, sv0).normal(1, 0, 0).endVertex();
        buf.pos(half, h,  half).tex(su1, sv0).normal(1, 0, 0).endVertex();
        buf.pos(half, 0,  half).tex(su1, sv1).normal(1, 0, 0).endVertex();
    }

    private static void drawTuft(BufferBuilder buf, double cx, double cz, double baseY, double r, double h,
            double u0, double v0, double u1, double v1) {
        drawCrossedQuad(buf, cx - r, baseY, cz - r, cx + r, baseY + h, cz + r, u0, v0, u1, v1);
        drawCrossedQuad(buf, cx - r, baseY, cz + r, cx + r, baseY + h, cz - r, u0, v0, u1, v1);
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
