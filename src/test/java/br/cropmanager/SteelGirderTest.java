package br.cropmanager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import br.cropmanager.decoration.DecorativeBlock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import org.junit.BeforeClass;
import org.junit.Test;

/** Archetype B (passive decorative block): Steel Girder. */
public class SteelGirderTest {
    private static final Path TEXTURES =
            Paths.get("src/main/resources/assets/cropmanager/textures/blocks");

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    @Test
    public void registrationAndShape() {
        DecorativeBlock girder = new DecorativeBlock(DecorativeBlock.Kind.STEEL_GIRDER);
        assertEquals("cropmanager:steel_girder", girder.getRegistryName().toString());
        assertEquals("tile.cropmanager.steel_girder", girder.getTranslationKey());
        assertFalse(girder.isOpaqueCube(girder.getDefaultState()));
        assertFalse(girder.isFullCube(girder.getDefaultState()));
        AxisAlignedBB box = girder.getBoundingBox(girder.getDefaultState(), null, BlockPos.ORIGIN);
        assertEquals(1.0D, box.maxY - box.minY, 1.0E-9);
        assertTrue(box.minX >= 0.0D && box.maxX <= 1.0D && box.minZ >= 0.0D && box.maxZ <= 1.0D);
        assertEquals(box.minX, 1.0D - box.maxX, 1.0E-9);
        assertEquals(box.minZ, 1.0D - box.maxZ, 1.0E-9);
    }

    @Test
    public void timberSteelGirderRegistrationShapeAndFaces() {
        DecorativeBlock girder = CropManager.TIMBER_STEEL_GIRDER;
        assertNotNull(girder);
        assertEquals("cropmanager:timber_steel_girder", girder.getRegistryName().toString());
        assertEquals("tile.cropmanager.timber_steel_girder", girder.getTranslationKey());

        IBlockState state = girder.getDefaultState();
        assertFalse(girder.isOpaqueCube(state));
        assertFalse(girder.isFullCube(state));
        assertEquals(new AxisAlignedBB(0.25D, 0.0D, 0.25D, 0.75D, 1.0D, 0.75D), girder.getBoundingBox(state, null, BlockPos.ORIGIN));
        for (EnumFacing face : EnumFacing.values()) {
            assertEquals(BlockFaceShape.UNDEFINED, girder.getBlockFaceShape(null, state, BlockPos.ORIGIN, face));
        }

        DecorativeBlock constructed = new DecorativeBlock(DecorativeBlock.Kind.TIMBER_STEEL_GIRDER);
        assertEquals("cropmanager:timber_steel_girder", constructed.getRegistryName().toString());
        assertFalse(constructed.isOpaqueCube(constructed.getDefaultState()));
        assertFalse(constructed.isFullCube(constructed.getDefaultState()));
    }

    @Test
    public void texturesAreRgba8Bit16x16() throws IOException {
        for (String name : new String[] {"steel_girder", "steel_girder_top"}) {
            byte[] png = Files.readAllBytes(TEXTURES.resolve(name + ".png"));
            assertNotNull(png);
            assertEquals("width " + name, 16, readInt(png, 16));
            assertEquals("height " + name, 16, readInt(png, 20));
            assertEquals("bitDepth " + name, 8, png[24]);
            assertEquals("colorType " + name, 6, png[25]);
        }
    }

    private static int readInt(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16) | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
    }
}
