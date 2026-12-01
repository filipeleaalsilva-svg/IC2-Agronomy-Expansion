package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the 3x3x5 horizontal Industrial IBC Fuel Tank OBJ mesh. */
@SideOnly(Side.CLIENT)
public final class FuelTankRenderer extends TileEntitySpecialRenderer<FuelTankTile> {
    private final MultiblockObjModel model = new MultiblockObjModel("models/block/fuel_tank", 0.35, 2.75);

    @Override
    public void render(FuelTankTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (!tile.formed || tile.getWorld() == null || tile.center == null) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() != CropManager.FUEL_TANK) return;
        EnumFacing facing = state.getValue(FuelTankBlock.FACING);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        try {
            GlStateManager.translate(
                    tile.center.getX() - tile.getPos().getX() + 0.5,
                    tile.baseY - tile.getPos().getY(),
                    tile.center.getZ() - tile.getPos().getZ() + 0.5);
            GlStateManager.rotate(-facing.getHorizontalAngle(), 0, 1, 0);
            GlStateManager.translate(-0.5, 0, -0.5);
            model.render(0.0, 0x438cbd);
        } finally {
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.depthMask(true);
            GlStateManager.popMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
    }
}
