package br.cropmanager;

import br.cropmanager.decoration.GreenhouseGlassBlock;
import br.cropmanager.decoration.GreenhouseGlassStairsBlock;
import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.core.crop.TileEntityCrop;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.*;

/** Archetype B unit tests for Greenhouse Glass Stairs across all four variants. */
public final class GreenhouseGlassStairsTest {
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
    public void propertiesCutoutNoSideBlockingMetaRoundTripAndSideCulling() throws Exception {
        assertEquals(4, CropManager.GREENHOUSE_GLASS_STAIRS_ALL.length);
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        World world = mockBlockWorld(blocks);

        for (GreenhouseGlassStairsBlock stairs : CropManager.GREENHOUSE_GLASS_STAIRS_ALL) {
            assertTrue("Greenhouse Glass Stairs must count as Greenhouse Glass",
                    GreenhouseGlassBlock.isGreenhouseGlass(stairs));
            IBlockState state = stairs.getDefaultState()
                    .withProperty(BlockStairs.FACING, EnumFacing.EAST)
                    .withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.BOTTOM);
            blocks.put(POS, state);

            assertFalse(stairs.hasTileEntity(state));
            assertFalse(stairs.isOpaqueCube(state));
            assertFalse(stairs.isFullCube(state));
            assertEquals(BlockRenderLayer.CUTOUT, stairs.getRenderLayer());
            assertEquals(0, stairs.getLightOpacity(state, world, POS));
            assertEquals(1, stairs.quantityDropped(new Random(9L)));

            // Transparent glass stairs must NEVER cull solid neighbor block faces (prevents X-ray ground holes)
            for (EnumFacing face : EnumFacing.values()) {
                assertFalse("Glass stairs must not block neighbor face rendering on " + face,
                        stairs.doesSideBlockRendering(state, world, POS, face));
            }

            // Meta round-trip for all horizontal facings and TOP/BOTTOM halves
            for (EnumFacing horiz : EnumFacing.HORIZONTALS) {
                for (BlockStairs.EnumHalf half : BlockStairs.EnumHalf.values()) {
                    IBlockState s = stairs.getDefaultState()
                            .withProperty(BlockStairs.FACING, horiz)
                            .withProperty(BlockStairs.HALF, half);
                    int meta = stairs.getMetaFromState(s);
                    assertEquals(s, stairs.getStateFromMeta(meta));
                }
            }

            // Internal seam culling against matching straight neighbor stair along roof run & against parent glass
            blocks.put(POS.south(), state);
            assertFalse("Adjacent identical roof stairs must cull internal seam",
                    stairs.shouldSideBeRendered(state, world, POS, EnumFacing.SOUTH));
            blocks.put(POS.east(), stairs.parentGlass().getDefaultState());
            assertFalse("Stair touching its parent Greenhouse Glass must cull shared face",
                    stairs.shouldSideBeRendered(state, world, POS, EnumFacing.EAST));
            blocks.clear();
        }

        assertEquals(15, CropManager.LUMINOUS_GREENHOUSE_GLASS_STAIRS.getLightValue(
                CropManager.LUMINOUS_GREENHOUSE_GLASS_STAIRS.getDefaultState()));
        assertEquals(0, CropManager.GREENHOUSE_GLASS_STAIRS.getLightValue(
                CropManager.GREENHOUSE_GLASS_STAIRS.getDefaultState()));
        assertTrue("Reinforced Greenhouse Glass Stairs must exceed stone blast resistance",
                CropManager.REINFORCED_GREENHOUSE_GLASS_STAIRS.getExplosionResistance(null) >= 12.0F);
    }

    @Test
    public void cornerShapeResolutionUnloadedChunkGuardsHydroponicIsolationAndLanternSupport() throws Exception {
        GreenhouseGlassStairsBlock stairs = CropManager.GREENHOUSE_GLASS_STAIRS;
        IBlockState eastBottom = stairs.getDefaultState()
                .withProperty(BlockStairs.FACING, EnumFacing.EAST)
                .withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.BOTTOM);
        IBlockState southBottom = stairs.getDefaultState()
                .withProperty(BlockStairs.FACING, EnumFacing.SOUTH)
                .withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.BOTTOM);

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, eastBottom);
        blocks.put(POS.east(), southBottom);
        World world = mockBlockWorld(blocks);

        assertEquals(BlockStairs.EnumShape.OUTER_RIGHT,
                stairs.getActualState(eastBottom, world, POS).getValue(BlockStairs.SHAPE));

        Mockito.when(world.isBlockLoaded(POS.east(), false)).thenReturn(false);
        assertEquals("Unloaded neighbor chunk must fall back cleanly to STRAIGHT",
                BlockStairs.EnumShape.STRAIGHT,
                stairs.getActualState(eastBottom, world, POS).getValue(BlockStairs.SHAPE));
        Mockito.when(world.isBlockLoaded(POS.east(), false)).thenReturn(true);

        // A sloped greenhouse roof remains separate from the integrated Hydroponic Chamber.
        BlockPos chamberPos = new BlockPos(32, 64, 32);
        blocks.clear();
        blocks.put(chamberPos.down(), Blocks.FARMLAND.getDefaultState());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int idx = Math.abs(dx + dz) % CropManager.GREENHOUSE_GLASS_STAIRS_ALL.length;
                blocks.put(chamberPos.up().add(dx, 0, dz),
                        CropManager.GREENHOUSE_GLASS_STAIRS_ALL[idx].getDefaultState());
            }
        }
        HydroponicChamberTile chamber = new HydroponicChamberTile();
        chamber.setWorld(world);
        chamber.setPos(chamberPos);
        chamber.refreshStructure(mockCard(4));
        assertFalse("External stairs cannot replace the integrated chamber parts", chamber.hasGlass);
        assertFalse("Farmland below the machine cannot grant the internal soil bonus", chamber.domeBonus);

        for (GreenhouseGlassStairsBlock variant : CropManager.GREENHOUSE_GLASS_STAIRS_ALL) {
            blocks.put(POS, variant.getDefaultState());
            blocks.put(POS.down(), Blocks.AIR.getDefaultState());
            assertTrue("Glass Lamp must mount under " + variant.getRegistryName(),
                    CropManager.GLASS_LAMP.canPlaceBlockOnSide(world, POS.down(), EnumFacing.DOWN));
        }
    }

    @Test
    public void boostsCropsBelowWithLightLuminousClientAndBoundsGuards() throws Exception {
        World bright = mockCropWorld(false, 12);
        TileEntityCrop crop = mockCrop(1, 30, mockCard(4));
        Mockito.when(bright.getTileEntity(POS.down())).thenReturn(crop);

        CropManager.GREENHOUSE_GLASS_STAIRS.randomTick(bright, POS,
                CropManager.GREENHOUSE_GLASS_STAIRS.getDefaultState(), new Random(1L));
        Mockito.verify(crop).setGrowthPoints(50);
        Mockito.verify(bright).markChunkDirty(POS.down(), crop);

        World client = mockCropWorld(true, 12);
        CropManager.GREENHOUSE_GLASS_STAIRS.randomTick(client, POS,
                CropManager.GREENHOUSE_GLASS_STAIRS.getDefaultState(), new Random(2L));
        Mockito.verify(client, Mockito.never()).getTileEntity(Mockito.any(BlockPos.class));

        World dark = mockCropWorld(false, 0);
        TileEntityCrop undergroundCrop = mockCrop(1, 15, mockCard(4));
        Mockito.when(dark.getTileEntity(POS.down())).thenReturn(undergroundCrop);
        CropManager.TIMBER_GREENHOUSE_GLASS_STAIRS.randomTick(dark, POS,
                CropManager.TIMBER_GREENHOUSE_GLASS_STAIRS.getDefaultState(), new Random(3L));
        CropManager.REINFORCED_GREENHOUSE_GLASS_STAIRS.randomTick(dark, POS,
                CropManager.REINFORCED_GREENHOUSE_GLASS_STAIRS.getDefaultState(), new Random(4L));
        Mockito.verify(undergroundCrop, Mockito.never()).setGrowthPoints(Mockito.anyInt());

        CropManager.LUMINOUS_GREENHOUSE_GLASS_STAIRS.randomTick(dark, POS,
                CropManager.LUMINOUS_GREENHOUSE_GLASS_STAIRS.getDefaultState(), new Random(5L));
        Mockito.verify(undergroundCrop).setGrowthPoints(35);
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
