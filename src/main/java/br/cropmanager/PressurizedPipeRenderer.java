package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class PressurizedPipeRenderer extends TileEntitySpecialRenderer<FluidPipeTile> {
    private static final double MIN = 5.5 / 16.0;
    private static final double MAX = 10.5 / 16.0;

    @Override
    public void render(FluidPipeTile tile, double x, double y, double z, float partialTicks,
            int destroyStage, float alpha) {
        if (tile.kind != FluidPipeBlock.Kind.PRESSURIZED || tile.getWorld() == null) return;
        Fluid fluid = FluidRegistry.getFluid(tile.renderedFluidName());
        if (fluid == null) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() != CropManager.PRESSURIZED_FLUID_PIPE) return;
        state = state.getActualState(tile.getWorld(), tile.getPos());

        FluidStack stack = new FluidStack(fluid, 1000);
        TextureAtlasSprite sprite = FluidRenderColors.stillSprite(stack);
        int tint = fluid.getColor(stack);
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
            FluidRenderColors.renderTexturedBox(x + MIN, y + MIN, z + MIN, x + MAX, y + MAX, z + MAX,
                    sprite, tint, 0.90F);
            for (EnumFacing face : EnumFacing.VALUES) {
                if (FluidPipeBlock.join(state, face) == FluidPipeBlock.Join.NONE) continue;
                FluidRenderColors.renderTexturedBox(
                        x + (face == EnumFacing.WEST ? 0 : face == EnumFacing.EAST ? MAX : MIN),
                        y + (face == EnumFacing.DOWN ? 0 : face == EnumFacing.UP ? MAX : MIN),
                        z + (face == EnumFacing.NORTH ? 0 : face == EnumFacing.SOUTH ? MAX : MIN),
                        x + (face == EnumFacing.EAST ? 1 : face == EnumFacing.WEST ? MIN : MAX),
                        y + (face == EnumFacing.UP ? 1 : face == EnumFacing.DOWN ? MIN : MAX),
                        z + (face == EnumFacing.SOUTH ? 1 : face == EnumFacing.NORTH ? MIN : MAX),
                        sprite, tint, 0.90F);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.color(1, 1, 1, 1);
        }
    }
}
