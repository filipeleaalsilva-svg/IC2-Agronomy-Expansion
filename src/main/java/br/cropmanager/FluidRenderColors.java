package br.cropmanager;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Resolves real fluid sprites and sampled RGB colors dynamically for any fluid in 3D TESRs and GUIs.
 */
@SideOnly(Side.CLIENT)
final class FluidRenderColors {
    private static final Map<String, Integer> SAMPLED_COLOR_CACHE = new HashMap<>();

    private FluidRenderColors() {}

    static void clearCache() {
        SAMPLED_COLOR_CACHE.clear();
    }

    static TextureAtlasSprite stillSprite(@Nullable FluidStack stack) {
        Minecraft mc = Minecraft.getMinecraft();
        TextureMap map = mc.getTextureMapBlocks();
        if (stack == null || stack.getFluid() == null) return map.getMissingSprite();
        ResourceLocation still = stack.getFluid().getStill(stack);
        if (still == null) return map.getMissingSprite();
        TextureAtlasSprite sprite = map.getAtlasSprite(still.toString());
        return sprite != null ? sprite : map.getMissingSprite();
    }

    static int argb(@Nullable FluidStack stack) {
        if (stack == null || stack.getFluid() == null) return 0xFF438CBD;
        Fluid fluid = stack.getFluid();
        int tint = fluid.getColor(stack);
        if ((tint & 0xFFFFFF) != 0xFFFFFF) {
            return 0xFF000000 | (tint & 0xFFFFFF);
        }
        String key = fluid.getName();
        Integer cached = SAMPLED_COLOR_CACHE.get(key);
        if (cached != null) return cached;

        TextureAtlasSprite sprite = stillSprite(stack);
        int sampled = sampleSpriteColor(sprite);
        SAMPLED_COLOR_CACHE.put(key, sampled);
        return sampled;
    }

    static int lighten(int argb, float amount) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        r = Math.min(255, Math.round(r + (255 - r) * amount));
        g = Math.min(255, Math.round(g + (255 - g) * amount));
        b = Math.min(255, Math.round(b + (255 - b) * amount));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int sampleSpriteColor(TextureAtlasSprite sprite) {
        TextureAtlasSprite missing = Minecraft.getMinecraft().getTextureMapBlocks().getMissingSprite();
        if (sprite == null || sprite == missing || sprite.getFrameCount() <= 0) {
            return 0xFF438CBD;
        }
        int[][] frame = sprite.getFrameTextureData(0);
        if (frame == null || frame.length == 0 || frame[0] == null) {
            return 0xFF438CBD;
        }
        long sumR = 0, sumG = 0, sumB = 0, weight = 0;
        for (int pixel : frame[0]) {
            int alpha = (pixel >>> 24) & 0xFF;
            if (alpha < 16) continue;
            sumR += ((pixel >>> 16) & 0xFF) * (long) alpha;
            sumG += ((pixel >>> 8) & 0xFF) * (long) alpha;
            sumB += (pixel & 0xFF) * (long) alpha;
            weight += alpha;
        }
        if (weight <= 0) return 0xFF438CBD;
        int r = (int) (sumR / weight);
        int g = (int) (sumG / weight);
        int b = (int) (sumB / weight);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static void renderTexturedBox(double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ, TextureAtlasSprite sprite, int tintColor, float alpha) {
        float r = ((tintColor >>> 16) & 0xFF) / 255.0F;
        float g = ((tintColor >>> 8) & 0xFF) / 255.0F;
        float b = (tintColor & 0xFF) / 255.0F;
        GlStateManager.color(r, g, b, alpha);
        double u0 = sprite.getMinU();
        double u1 = sprite.getMaxU();
        double v0 = sprite.getMinV();
        double v1 = sprite.getMaxV();
        BufferBuilder buf = Tessellator.getInstance().getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        // North (-Z)
        buf.pos(minX, minY, minZ).tex(u0, v1).endVertex();
        buf.pos(minX, maxY, minZ).tex(u0, v0).endVertex();
        buf.pos(maxX, maxY, minZ).tex(u1, v0).endVertex();
        buf.pos(maxX, minY, minZ).tex(u1, v1).endVertex();
        // South (+Z)
        buf.pos(maxX, minY, maxZ).tex(u0, v1).endVertex();
        buf.pos(maxX, maxY, maxZ).tex(u0, v0).endVertex();
        buf.pos(minX, maxY, maxZ).tex(u1, v0).endVertex();
        buf.pos(minX, minY, maxZ).tex(u1, v1).endVertex();
        // West (-X)
        buf.pos(minX, minY, maxZ).tex(u0, v1).endVertex();
        buf.pos(minX, maxY, maxZ).tex(u0, v0).endVertex();
        buf.pos(minX, maxY, minZ).tex(u1, v0).endVertex();
        buf.pos(minX, minY, minZ).tex(u1, v1).endVertex();
        // East (+X)
        buf.pos(maxX, minY, minZ).tex(u0, v1).endVertex();
        buf.pos(maxX, maxY, minZ).tex(u0, v0).endVertex();
        buf.pos(maxX, maxY, maxZ).tex(u1, v0).endVertex();
        buf.pos(maxX, minY, maxZ).tex(u1, v1).endVertex();
        // Up (+Y)
        buf.pos(minX, maxY, minZ).tex(u0, v0).endVertex();
        buf.pos(minX, maxY, maxZ).tex(u0, v1).endVertex();
        buf.pos(maxX, maxY, maxZ).tex(u1, v1).endVertex();
        buf.pos(maxX, maxY, minZ).tex(u1, v0).endVertex();
        // Down (-Y)
        buf.pos(minX, minY, maxZ).tex(u0, v0).endVertex();
        buf.pos(minX, minY, minZ).tex(u0, v1).endVertex();
        buf.pos(maxX, minY, minZ).tex(u1, v1).endVertex();
        buf.pos(maxX, minY, maxZ).tex(u1, v0).endVertex();
        Tessellator.getInstance().draw();
    }
}
