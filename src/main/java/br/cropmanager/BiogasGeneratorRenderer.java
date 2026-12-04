package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the 3x2x5 IC2 Biogas Generator OBJ assembly with rotating turbo wheel, coupling shaft, and alternator rotor. */
@SideOnly(Side.CLIENT)
public final class BiogasGeneratorRenderer extends TileEntitySpecialRenderer<BiogasGeneratorTile> {
    private final MultiblockObjModel body = new MultiblockObjModel("models/block/biogas_generator", 0, 0);
    private final MultiblockObjModel turboWheel = new MultiblockObjModel("models/block/biogas_generator_turbo_wheel", 0, 0);
    private final MultiblockObjModel couplingShaft = new MultiblockObjModel("models/block/biogas_generator_coupling_shaft", 0, 0);
    private final MultiblockObjModel alternatorRotor = new MultiblockObjModel("models/block/biogas_generator_alternator_rotor", 0, 0);

    @Override
    public void render(BiogasGeneratorTile tile, double x, double y, double z,
            float partialTicks, int destroyStage, float alpha) {
        if (!tile.isFormed() || tile.getWorld() == null) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() != CropManager.BIOGAS_GENERATOR) return;
        EnumFacing facing = state.getValue(AgriculturalMachineBlock.FACING);
        BlockPos center = tile.center() != null
                ? tile.center()
                : BiogasGeneratorStructure.center(tile.getPos(), facing);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        int light = StorageMultiblockSupport.exteriorLight(tile.getWorld(), tile.getPos(), facing, BiogasGeneratorStructure.HEIGHT);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            GlStateManager.translate(
                    center.getX() - tile.getPos().getX() + 0.5,
                    tile.baseY() - tile.getPos().getY(),
                    center.getZ() - tile.getPos().getZ() + 0.5);
            GlStateManager.rotate(-facing.getHorizontalAngle(), 0, 1, 0);
            GlStateManager.translate(-0.5, 0, -0.5);

            body.render(0, 0);

            double time = tile.spinTime(partialTicks);
            renderSpinningPart(turboWheel, 8.0 / 16.0, 23.0 / 16.0, -29.5 / 16.0, (float) ((time * 24.0) % 360.0));
            renderSpinningPart(couplingShaft, 8.0 / 16.0, 12.0 / 16.0, 17.5 / 16.0, (float) ((time * 12.0) % 360.0));
            renderSpinningPart(alternatorRotor, 8.0 / 16.0, 12.0 / 16.0, 33.0 / 16.0, (float) ((time * 12.0) % 360.0));
        } finally {
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.depthMask(true);
            GlStateManager.popMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
    }

    private static void renderSpinningPart(MultiblockObjModel part, double px, double py, double pz, float angle) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(px, py, pz);
        if (angle != 0.0F) GlStateManager.rotate(angle, 0, 0, 1);
        GlStateManager.translate(-px, -py, -pz);
        part.render(0, 0);
        GlStateManager.popMatrix();
    }
}
