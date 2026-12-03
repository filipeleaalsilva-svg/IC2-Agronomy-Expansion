package br.cropmanager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import br.cropmanager.decoration.ConnectedGreenhouseGlassBlock;
import br.cropmanager.decoration.GreenhouseGlassBlock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;

/** Archetype B: Steel-Framed Greenhouse Glass (connected frame). */
public class SteelFramedGreenhouseGlassTest {
    private static final Path ASSETS = Paths.get("src/main/resources/assets/cropmanager");
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    @Test
    public void isGreenhouseGlassAndNotOpaque() {
        ConnectedGreenhouseGlassBlock glass = new ConnectedGreenhouseGlassBlock();
        assertTrue(GreenhouseGlassBlock.isGreenhouseGlass(glass));
        assertEquals("cropmanager:steel_framed_greenhouse_glass", glass.getRegistryName().toString());
        assertFalse(glass.isOpaqueCube(glass.getDefaultState()));
        assertEquals(GreenhouseGlassBlock.Variant.STEEL_FRAMED, glass.variant());
    }

    @Test
    public void connectsOnlyToSameBlock() {
        ConnectedGreenhouseGlassBlock glass = new ConnectedGreenhouseGlassBlock();
        IBlockAccess world = Mockito.mock(IBlockAccess.class);
        IBlockState self = glass.getDefaultState();
        IBlockState stone = net.minecraft.init.Blocks.STONE.getDefaultState();
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(stone);
        Mockito.when(world.getBlockState(POS.east())).thenReturn(self);
        Mockito.when(world.getBlockState(POS.up())).thenReturn(self);
        IBlockState actual = glass.getActualState(self, world, POS);
        assertTrue(actual.getValue(ConnectedGreenhouseGlassBlock.EAST));
        assertTrue(actual.getValue(ConnectedGreenhouseGlassBlock.UP));
        assertFalse(actual.getValue(ConnectedGreenhouseGlassBlock.WEST));
        assertFalse(actual.getValue(ConnectedGreenhouseGlassBlock.NORTH));
        assertFalse(actual.getValue(ConnectedGreenhouseGlassBlock.SOUTH));
        assertFalse(actual.getValue(ConnectedGreenhouseGlassBlock.DOWN));
        assertEquals(0, glass.getMetaFromState(actual));
    }

    @Test
    public void paneAndStairsShareVariantAndRecipesExist() {
        assertEquals(GreenhouseGlassBlock.Variant.STEEL_FRAMED, CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_PANE.variant());
        assertEquals(GreenhouseGlassBlock.Variant.STEEL_FRAMED, CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS.variant());
        assertEquals(CropManager.STEEL_FRAMED_GREENHOUSE_GLASS,
                CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS.parentGlass());
        assertTrue(GreenhouseGlassBlock.isGreenhouseGlass(CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS));
        assertEquals("cropmanager:steel_framed_greenhouse_glass_pane",
                CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_PANE.getRegistryName().toString());
        assertEquals("cropmanager:steel_framed_greenhouse_glass_stairs",
                CropManager.STEEL_FRAMED_GREENHOUSE_GLASS_STAIRS.getRegistryName().toString());
    }

    @Test
    public void allConnectionTexturesAndModelsExist() throws IOException {
        for (int m = 0; m < 16; m++) {
            String name = "steel_framed_greenhouse_glass_" + m;
            byte[] png = Files.readAllBytes(ASSETS.resolve("textures/blocks/" + name + ".png"));
            assertEquals(16, ((png[18] & 0xFF) << 8) | (png[19] & 0xFF));
            assertEquals(16, ((png[22] & 0xFF) << 8) | (png[23] & 0xFF));
            assertEquals(8, png[24]);
            assertEquals(6, png[25]);
            assertTrue(Files.isRegularFile(ASSETS.resolve("models/block/steel_framed_greenhouse_glass_side_" + m + ".json")));
            assertTrue(Files.isRegularFile(ASSETS.resolve("models/block/steel_framed_greenhouse_glass_top_" + m + ".json")));
        }
        assertTrue(Files.isRegularFile(ASSETS.resolve("models/block/steel_framed_greenhouse_glass_bottom.json")));
    }
}
