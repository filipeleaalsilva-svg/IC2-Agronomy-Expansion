package br.cropmanager;

import br.cropmanager.crop.CropRegistry;
import br.cropmanager.crop.StarmetalCrop;
import ic2.api.crops.Crops;
import ic2.api.crops.ICropTile;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Archetype D optional registration, metadata, and harvest guards for Starmetal. */
public final class StarmetalCropTest {
    @BeforeClass public static void bootstrap() {
        Bootstrap.register();
    }

    @Test public void exposesCompleteMetadataAndOmitsTheCropWithoutAstralSorcery() {
        StarmetalCrop crop = CropRegistry.STARMETAL;
        ICropTile tile = mock(ICropTile.class);
        assertTrue(CropRegistry.ALL.contains(crop));
        assertEquals("cropmanager", crop.getOwner());
        assertEquals("starmetal", crop.getId());
        assertEquals("cropmanager.crop.starmetal", crop.getUnlocalizedName());
        assertEquals(4, crop.getMaxSize());
        assertEquals(crop.getMaxSize(), crop.getTexturesLocation().size());
        assertTrue(crop.getSizeAfterHarvest(tile) >= 1);
        assertTrue(crop.getSizeAfterHarvest(tile) < crop.getMaxSize());
        assertFalse(StarmetalCrop.available());
        assertTrue(StarmetalCrop.ingot().isEmpty());
        assertFalse(CropRegistry.available().contains(crop));

        when(tile.getLightLevel()).thenReturn(15);
        when(tile.getCurrentSize()).thenReturn(3);
        World world = mock(World.class);
        BlockPos pos = new BlockPos(0, 80, 0);
        when(tile.getWorld()).thenReturn(world);
        when(tile.getLocation()).thenReturn(pos);
        when(world.canSeeSky(pos.up())).thenReturn(true);
        assertFalse(StarmetalCrop.hasStarlight(world, pos));
        assertFalse(crop.canGrow(tile));
    }

    @Test public void disablingCustomCropsPreventsRegistration() {
        Crops previous = Crops.instance;
        boolean enabled = ManagerConfig.enableCustomCrops;
        try {
            Crops.instance = mock(Crops.class);
            ManagerConfig.enableCustomCrops = false;
            CropRegistry.registerAll();
            verifyZeroInteractions(Crops.instance);
        } finally {
            Crops.instance = previous;
            ManagerConfig.enableCustomCrops = enabled;
        }
    }

    @Test public void evenAMaturePlantCannotYieldStarmetalWithoutAstralSorcery() {
        StarmetalCrop crop = CropRegistry.STARMETAL;
        ICropTile tile = mock(ICropTile.class);
        when(tile.getCurrentSize()).thenReturn(3);
        assertFalse(crop.canBeHarvested(tile));
        when(tile.getCurrentSize()).thenReturn(4);
        assertFalse(crop.canBeHarvested(tile));
        assertFalse(crop.canGrow(tile));
        assertTrue(crop.getGain(tile).isEmpty());
        assertTrue(crop.previewGain().isEmpty());
    }
}
