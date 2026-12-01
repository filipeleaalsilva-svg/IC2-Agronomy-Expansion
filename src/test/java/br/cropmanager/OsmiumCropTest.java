package br.cropmanager;

import br.cropmanager.crop.CropRegistry;
import br.cropmanager.crop.OsmiumCrop;
import ic2.api.crops.ICropTile;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public final class OsmiumCropTest {
    @BeforeClass public static void bootstrap() {
        Bootstrap.register();
    }

    @Test public void declaresTheFourStageCropWithoutExposingItWithoutAProvider() {
        OsmiumCrop crop = CropRegistry.OSMIUM;
        assertTrue(CropRegistry.ALL.contains(crop));
        assertFalse(CropRegistry.available().contains(crop));
        assertTrue(OsmiumCrop.ingot().isEmpty());
        assertEquals("cropmanager", crop.getOwner());
        assertEquals("cropmanager.crop.osmium", crop.getUnlocalizedName());
        assertEquals(4, crop.getMaxSize());
        assertEquals(4, crop.getTexturesLocation().size());
        ICropTile tile = mock(ICropTile.class);
        when(tile.getLightLevel()).thenReturn(15);
        assertFalse(crop.canGrow(tile));
    }

    @Test public void onlyMatureCropsAreHarvestableAndFragmentStacksAreIndependent() {
        OsmiumCrop crop = CropRegistry.OSMIUM;
        ICropTile tile = mock(ICropTile.class);
        when(tile.getCurrentSize()).thenReturn(3);
        assertFalse(crop.canBeHarvested(tile));
        when(tile.getCurrentSize()).thenReturn(4);
        assertTrue(crop.canBeHarvested(tile));
        assertEquals(2, crop.getSizeAfterHarvest(tile));
        ItemStack harvested = crop.getGain(tile);
        assertSame(CropManager.OSMIUM_FRAGMENT, harvested.getItem());
        harvested.shrink(1);
        assertEquals(1, crop.previewGain().getCount());
        assertEquals(1, crop.getGain(tile).getCount());
    }
}
