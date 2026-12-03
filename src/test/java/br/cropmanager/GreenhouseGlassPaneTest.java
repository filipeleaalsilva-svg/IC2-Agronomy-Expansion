package br.cropmanager;

import br.cropmanager.decoration.GreenhouseGlassPaneBlock;
import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.core.crop.TileEntityCrop;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.*;

/** Archetype B unit tests for Greenhouse Glass Panes across all four variants. */
public final class GreenhouseGlassPaneTest {
    private static final BlockPos POS = new BlockPos(16, 64, 16);
    private CropCard previousWeed;
    private CropCard weed;
    private int previousGrowthBonus;

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    @Before
    public void setUp() {
        previousWeed = Crops.weed;
        previousGrowthBonus = ManagerConfig.greenhouseGrowthBonus;
        ManagerConfig.greenhouseGrowthBonus = 20;
        weed = Mockito.mock(CropCard.class);
        Crops.weed = weed;
    }

    @After
    public void tearDown() {
        Crops.weed = previousWeed;
        ManagerConfig.greenhouseGrowthBonus = previousGrowthBonus;
    }

    @Test
    public void propertiesRenderLayerDropsAndVariantTraitsMatchContract() throws Exception {
        assertEquals(4, CropManager.GREENHOUSE_GLASS_PANES.length);
        World world = mockCropWorld(false, 12);
        for (GreenhouseGlassPaneBlock pane : CropManager.GREENHOUSE_GLASS_PANES) {
            IBlockState state = pane.getDefaultState();
            assertFalse(pane.hasTileEntity(state));
            assertFalse(pane.isOpaqueCube(state));
            assertFalse(pane.isFullCube(state));
            assertEquals(BlockRenderLayer.CUTOUT, pane.getRenderLayer());
            assertEquals(0, pane.getLightOpacity(state, world, POS));
            assertEquals(1, pane.quantityDropped(new Random(7L)));

            IBlockAccess access = Mockito.mock(IBlockAccess.class);
            Mockito.when(access.getBlockState(POS.east())).thenReturn(state);
            assertFalse(pane.shouldSideBeRendered(state, access, POS, EnumFacing.EAST));
        }

        assertEquals(15, CropManager.LUMINOUS_GREENHOUSE_GLASS_PANE.getLightValue(
                CropManager.LUMINOUS_GREENHOUSE_GLASS_PANE.getDefaultState()));
        assertEquals(0, CropManager.GREENHOUSE_GLASS_PANE.getLightValue(
                CropManager.GREENHOUSE_GLASS_PANE.getDefaultState()));
        assertEquals(0, CropManager.TIMBER_GREENHOUSE_GLASS_PANE.getLightValue(
                CropManager.TIMBER_GREENHOUSE_GLASS_PANE.getDefaultState()));
        assertTrue("Reinforced Greenhouse Glass Pane must exceed stone blast resistance",
                CropManager.REINFORCED_GREENHOUSE_GLASS_PANE.getExplosionResistance(null) >= 12.0F);
    }

    @Test
    public void connectsToPanesGreenhouseGlassWallsAndGirdersWhileGuardingUnloadedChunks() throws Exception {
        GreenhouseGlassPaneBlock pane = CropManager.GREENHOUSE_GLASS_PANE;
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, pane.getDefaultState());
        blocks.put(POS.north(), CropManager.TIMBER_GREENHOUSE_GLASS_PANE.getDefaultState());
        blocks.put(POS.east(), CropManager.GREENHOUSE_WALL.getDefaultState());
        blocks.put(POS.south(), CropManager.STEEL_GIRDER.getDefaultState());
        blocks.put(POS.west(), Blocks.AIR.getDefaultState());
        World world = mockBlockWorld(blocks);

        IBlockState actual = pane.getActualState(pane.getDefaultState(), world, POS);
        assertTrue("Pane must connect to adjacent greenhouse pane", actual.getValue(GreenhouseGlassPaneBlock.NORTH));
        assertTrue("Pane must connect to Greenhouse Foundation Wall", actual.getValue(GreenhouseGlassPaneBlock.EAST));
        assertTrue("Pane must connect to Steel Girder", actual.getValue(GreenhouseGlassPaneBlock.SOUTH));
        assertFalse("Pane must not connect to air", actual.getValue(GreenhouseGlassPaneBlock.WEST));

        blocks.put(POS.west(), CropManager.GREENHOUSE_GLASS.getDefaultState());
        assertTrue("Pane must connect to full Greenhouse Glass",
                pane.getActualState(pane.getDefaultState(), world, POS).getValue(GreenhouseGlassPaneBlock.WEST));

        blocks.put(POS.west(), CropManager.TIMBER_STEEL_GIRDER.getDefaultState());
        assertTrue("Pane must connect to Timber Steel Girder",
                pane.getActualState(pane.getDefaultState(), world, POS).getValue(GreenhouseGlassPaneBlock.WEST));

        blocks.put(POS.west(), CropManager.TIMBER_GREENHOUSE_WALL.getDefaultState());
        assertTrue("Pane must connect to Timber Greenhouse Wall",
                pane.getActualState(pane.getDefaultState(), world, POS).getValue(GreenhouseGlassPaneBlock.WEST));

        blocks.put(POS.west(), CropManager.REINFORCED_GREENHOUSE_WALL.getDefaultState());
        assertTrue("Pane must connect to Reinforced Greenhouse Wall",
                pane.getActualState(pane.getDefaultState(), world, POS).getValue(GreenhouseGlassPaneBlock.WEST));

        blocks.put(POS.west(), Blocks.PUMPKIN.getDefaultState());
        assertFalse("Pane must not connect to pumpkins",
                pane.getActualState(pane.getDefaultState(), world, POS).getValue(GreenhouseGlassPaneBlock.WEST));

        Mockito.when(world.isBlockLoaded(POS.north(), false)).thenReturn(false);
        assertFalse("Pane must ignore unloaded neighbor chunks safely",
                pane.canPaneConnectTo(world, POS, EnumFacing.NORTH));
    }

    @Test
    public void boostsImmatureCropsBelowRespectsLightLuminousSideAndBoundsGuards() throws Exception {
        World bright = mockCropWorld(false, 12);
        TileEntityCrop crop = mockCrop(1, 40, mockCard(4));
        Mockito.when(bright.getTileEntity(POS.down())).thenReturn(crop);

        CropManager.GREENHOUSE_GLASS_PANE.randomTick(bright, POS,
                CropManager.GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(1L));
        Mockito.verify(crop).setGrowthPoints(60);
        Mockito.verify(bright).markChunkDirty(POS.down(), crop);

        // Client side is a strict no-op
        World client = mockCropWorld(true, 12);
        CropManager.GREENHOUSE_GLASS_PANE.randomTick(client, POS,
                CropManager.GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(2L));
        Mockito.verify(client, Mockito.never()).getTileEntity(Mockito.any(BlockPos.class));

        // Dark world: standard/timber/reinforced panes do nothing, luminous pane still boosts
        World dark = mockCropWorld(false, 0);
        TileEntityCrop undergroundCrop = mockCrop(1, 25, mockCard(4));
        Mockito.when(dark.getTileEntity(POS.down())).thenReturn(undergroundCrop);
        CropManager.TIMBER_GREENHOUSE_GLASS_PANE.randomTick(dark, POS,
                CropManager.TIMBER_GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(3L));
        CropManager.REINFORCED_GREENHOUSE_GLASS_PANE.randomTick(dark, POS,
                CropManager.REINFORCED_GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(4L));
        Mockito.verify(undergroundCrop, Mockito.never()).setGrowthPoints(Mockito.anyInt());

        CropManager.LUMINOUS_GREENHOUSE_GLASS_PANE.randomTick(dark, POS,
                CropManager.LUMINOUS_GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(5L));
        Mockito.verify(undergroundCrop).setGrowthPoints(45);

        // Unloaded target & height boundary guards
        Mockito.when(bright.isBlockLoaded(POS.down(), false)).thenReturn(false);
        CropManager.GREENHOUSE_GLASS_PANE.randomTick(bright, POS,
                CropManager.GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(6L));
        Mockito.verify(bright, Mockito.times(1)).getTileEntity(POS.down());

        BlockPos bottomPos = new BlockPos(16, 0, 16);
        CropManager.LUMINOUS_GREENHOUSE_GLASS_PANE.randomTick(dark, bottomPos,
                CropManager.LUMINOUS_GREENHOUSE_GLASS_PANE.getDefaultState(), new Random(7L));
        Mockito.verify(dark, Mockito.never()).getTileEntity(bottomPos.down());
    }

    private static CropCard mockCard(int maxSize) {
        CropCard card = Mockito.mock(CropCard.class);
        Mockito.when(card.getMaxSize()).thenReturn(maxSize);
        return card;
    }

    private static TileEntityCrop mockCrop(int size, int growth, CropCard card) {
        TileEntityCrop crop = Mockito.mock(TileEntityCrop.class);
        Mockito.when(crop.getCurrentSize()).thenReturn(size);
        Mockito.when(crop.getGrowthPoints()).thenReturn(growth);
        Mockito.when(crop.getCrop()).thenReturn(card);
        return crop;
    }

    private static World mockCropWorld(boolean remote, int light) throws Exception {
        World world = Mockito.mock(World.class);
        Field remoteField = World.class.getDeclaredField("isRemote");
        remoteField.setAccessible(true);
        remoteField.set(world, remote);
        Mockito.when(world.getHeight()).thenReturn(256);
        Mockito.when(world.getLightFromNeighbors(POS.up())).thenReturn(light);
        Mockito.when(world.isBlockLoaded(POS.down(), false)).thenReturn(true);
        return world;
    }

    private static World mockBlockWorld(Map<BlockPos, IBlockState> blocks) throws Exception {
        World world = Mockito.mock(World.class);
        Field remoteField = World.class.getDeclaredField("isRemote");
        remoteField.setAccessible(true);
        remoteField.set(world, false);
        Mockito.when(world.getHeight()).thenReturn(256);
        Mockito.when(world.isBlockLoaded(Mockito.any(BlockPos.class), Mockito.eq(false))).thenReturn(true);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenAnswer(inv -> {
            BlockPos p = inv.getArgument(0);
            return blocks.getOrDefault(p, Blocks.AIR.getDefaultState());
        });
        return world;
    }
}
