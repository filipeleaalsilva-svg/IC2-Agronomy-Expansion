package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the 2x3x3 Industrial Mixer OBJ assembly with animated bowl, head housing, lid guard, and spiral hook. */
@SideOnly(Side.CLIENT)
public final class IndustrialMixerRenderer extends TileEntitySpecialRenderer<WeedExFabricatorTile> {
    private final MultiblockObjModel body = new MultiblockObjModel("models/block/industrial_mixer_body", 0, 0);
    private final MultiblockObjModel bowl = new MultiblockObjModel("models/block/industrial_mixer_bowl", 0, 0);
    private final MultiblockObjModel headHousing = new MultiblockObjModel("models/block/industrial_mixer_head_housing", 0, 0);
    private final MultiblockObjModel lidGuard = new MultiblockObjModel("models/block/industrial_mixer_lid_guard", 0, 0);
    private final MultiblockObjModel spiralHook = new MultiblockObjModel("models/block/industrial_mixer_spiral_hook", 0, 0);

    @Override
    public void render(WeedExFabricatorTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (!tile.isFormed() || tile.getWorld() == null) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() != CropManager.WEED_EX_FABRICATOR) return;

        EnumFacing front = state.getValue(ManagerBlock.FACING);
        BlockPos p00 = IndustrialMixerStructure.cell(tile.getPos(), front, 0, 0, 0);
        BlockPos p12 = IndustrialMixerStructure.cell(tile.getPos(), front, 1, 2, 0);
        double cx = (p00.getX() + p12.getX()) * 0.5 + 0.5;
        double cz = (p00.getZ() + p12.getZ()) * 0.5 + 0.5;

        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        int light = StorageMultiblockSupport.exteriorLight(tile.getWorld(), tile.getPos(), front, 3);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
        GlStateManager.pushMatrix();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            GlStateManager.translate(x + (cx - tile.getPos().getX()), y, z + (cz - tile.getPos().getZ()));
            GlStateManager.rotate(-front.getHorizontalAngle(), 0, 1, 0);

            body.render(0, 0);

            double time = tile.mixingTime(partialTicks);

            float bowlAngle = (float) (time * 9.0);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0, 11.0 / 16.0, -8.0 / 16.0);
            if (bowlAngle != 0F) GlStateManager.rotate(bowlAngle, 0, 1, 0);
            GlStateManager.translate(0.0, -11.0 / 16.0, 8.0 / 16.0);
            bowl.render(0, 0);
            GlStateManager.popMatrix();

            double headOffsetY = (0.15 / 16.0) * (0.5 - 0.5 * Math.cos(time * Math.PI / 5.0));
            GlStateManager.pushMatrix();
            if (headOffsetY != 0.0) GlStateManager.translate(0.0, headOffsetY, 0.0);
            headHousing.render(0, 0);

            float lidAngle = tile.lidAngle(partialTicks);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0, 31.0 / 16.0, 4.0 / 16.0);
            if (lidAngle != 0F) GlStateManager.rotate(lidAngle, 1, 0, 0);
            GlStateManager.translate(0.0, -31.0 / 16.0, -4.0 / 16.0);
            lidGuard.render(0, 0);
            GlStateManager.popMatrix();

            float hookAngle = (float) (time * -18.0);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0, 33.0 / 16.0, -8.0 / 16.0);
            if (hookAngle != 0F) GlStateManager.rotate(hookAngle, 0, 1, 0);
            GlStateManager.translate(0.0, -33.0 / 16.0, 8.0 / 16.0);
            spiralHook.render(0, 0);
            GlStateManager.popMatrix();

            GlStateManager.popMatrix();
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
