package br.cropmanager;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Renders the real fluid sprite & tint inside the Y+1 glass chamber of the Primary and Maturation reactors.
 */
@SideOnly(Side.CLIENT)
public final class WeedExReactorRenderer extends TileEntitySpecialRenderer<WeedExFactoryMachineTile> {
    private static final double MIN_XZ = 2.6 / 16.0;
    private static final double MAX_XZ = 13.4 / 16.0;
    private static final double MIN_Y = 1.0 + 2.1 / 16.0;
    private static final double MAX_Y = 1.0 + 12.9 / 16.0;

    private final boolean agitated;

    public WeedExReactorRenderer(boolean agitated) {
        this.agitated = agitated;
    }

    @Override
    public void render(WeedExFactoryMachineTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (tile.getWorld() == null) return;
        FluidStack vis = tile.visibleFluid();
        int cap = tile.visibleCapacity();
        if (vis == null || vis.getFluid() == null || vis.amount <= 0 || cap <= 0) return;

        double fill = Math.max(0.06, Math.min(1.0, vis.amount / (double) cap));
        boolean active = tile.isVisualActive();
        double time = tile.getWorld().getTotalWorldTime() + partialTicks;
        double wave = (agitated && active) ? Math.sin(time * 0.25) * 0.025 : 0.0;
        double topY = Math.min(MAX_Y, Math.max(MIN_Y + 0.04, MIN_Y + (MAX_Y - MIN_Y) * fill + wave));

        TextureAtlasSprite sprite = FluidRenderColors.stillSprite(vis);
        int tint = vis.getFluid().getColor(vis);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        try {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            FluidRenderColors.renderTexturedBox(
                    x + MIN_XZ, y + MIN_Y, z + MIN_XZ,
                    x + MAX_XZ, y + topY, z + MAX_XZ,
                    sprite, tint, 0.90F);

            if (agitated && active) {
                int bubbleArgb = FluidRenderColors.lighten(FluidRenderColors.argb(vis), 0.35F);
                float br = ((bubbleArgb >>> 16) & 0xFF) / 255.0F;
                float bg = ((bubbleArgb >>> 8) & 0xFF) / 255.0F;
                float bb = (bubbleArgb & 0xFF) / 255.0F;
                GlStateManager.disableTexture2D();
                double span = Math.max(0.08, topY - MIN_Y - 0.05);
                for (int i = 0; i < 4; i++) {
                    double frac = ((time * 0.045 + i * 0.25) % 1.0);
                    double by = MIN_Y + 0.02 + frac * span;
                    double bx = 0.36 + ((i % 2 == 0) ? 0.08 : -0.08) + Math.sin(time * 0.15 + i) * 0.04;
                    double bz = 0.50 + ((i < 2) ? 0.10 : -0.10);
                    RenderGlobal.renderFilledBox(
                            x + bx - 0.025, y + by - 0.025, z + bz - 0.025,
                            x + bx + 0.025, y + by + 0.025, z + bz + 0.025,
                            br, bg, bb, 0.92F);
                }
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1, 1, 1, 1);
        }
    }
}
