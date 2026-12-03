package br.cropmanager;

import br.cropmanager.decoration.AgronomyFenceBlock;
import br.cropmanager.decoration.AgronomyFenceGateBlock;
import br.cropmanager.decoration.DecorativeBlock;
import br.cropmanager.decoration.GreenhouseCatwalkBlock;
import br.cropmanager.decoration.GreenhouseWallBlock;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Archetype B unit tests for greenhouse & garden architectural blocks
 * (Foundation Wall, Fences, Gate, Catwalk, Louvered Vent, Raised Planter Bed).
 */
public final class GreenhouseDecorBlocksTest {
    private static final BlockPos POS = new BlockPos(16, 64, 16);

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    private static World mockWorld(Map<BlockPos, IBlockState> blocks) throws Exception {
        World world = mock(World.class);
        Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(world, false);
        when(world.getHeight()).thenReturn(256);
        when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
        when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv -> {
            BlockPos p = inv.getArgument(0);
            return blocks.getOrDefault(p, Blocks.AIR.getDefaultState());
        });
        when(world.isAirBlock(any(BlockPos.class))).thenAnswer(inv -> {
            BlockPos p = inv.getArgument(0);
            IBlockState s = blocks.getOrDefault(p, Blocks.AIR.getDefaultState());
            return s.getBlock() == Blocks.AIR;
        });
        return world;
    }

    @Test
    public void greenhouseWallConnectsCorrectlyDropsCenterPostOnStraightRunAndBlocksJumping() throws Exception {
        GreenhouseWallBlock wall = CropManager.GREENHOUSE_WALL;
        IBlockState def = wall.getDefaultState();
        assertFalse(wall.hasTileEntity(def));
        assertFalse(wall.isOpaqueCube(def));
        assertFalse(wall.isFullCube(def));
        assertEquals(0, wall.getMetaFromState(def));
        assertEquals(def, wall.getStateFromMeta(0));

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, def);
        World world = mockWorld(blocks);
        assertTrue(wall.canPlaceTorchOnTop(def, world, POS));
        assertEquals("pickaxe", wall.getHarvestTool(def));
        assertEquals(0, wall.getHarvestLevel(def));

        // Directional BlockFaceShape check: stairs solid back facing POS connects, stepped front does not
        blocks.put(POS.north(), Blocks.OAK_STAIRS.getDefaultState()
                .withProperty(net.minecraft.block.BlockStairs.FACING, EnumFacing.SOUTH));
        assertTrue("Wall must connect to solid back face of stairs", wall.canConnectTo(world, POS, EnumFacing.NORTH));
        blocks.put(POS.north(), Blocks.OAK_STAIRS.getDefaultState()
                .withProperty(net.minecraft.block.BlockStairs.FACING, EnumFacing.NORTH));
        assertFalse("Wall must not connect to stepped front face of stairs", wall.canConnectTo(world, POS, EnumFacing.NORTH));
        blocks.remove(POS.north());

        // Standalone post: UP=true, all horizontal arms false
        IBlockState solo = wall.getActualState(def, world, POS);
        assertTrue(solo.getValue(GreenhouseWallBlock.UP));
        assertFalse(solo.getValue(GreenhouseWallBlock.NORTH));
        assertFalse(solo.getValue(GreenhouseWallBlock.SOUTH));

        // Straight N-S wall with air above drops center post (UP=false), collision height 1.5
        blocks.put(POS.north(), def);
        blocks.put(POS.south(), Blocks.STONE.getDefaultState());
        IBlockState straight = wall.getActualState(def, world, POS);
        assertTrue(straight.getValue(GreenhouseWallBlock.NORTH));
        assertTrue(straight.getValue(GreenhouseWallBlock.SOUTH));
        assertFalse("Straight wall with air above should hide center post",
                straight.getValue(GreenhouseWallBlock.UP));
        AxisAlignedBB clip = wall.getCollisionBoundingBox(def, world, POS);
        assertNotNull(clip);
        assertEquals(1.5D, clip.maxY, 1.0E-6);

        // Placing Greenhouse Glass on top restores the center support post (UP=true)
        blocks.put(POS.up(), CropManager.TIMBER_GREENHOUSE_GLASS.getDefaultState());
        IBlockState topped = wall.getActualState(def, world, POS);
        assertTrue("Block above straight wall must raise center post",
                topped.getValue(GreenhouseWallBlock.UP));

        // Connects to fence gates, ignores pumpkins/barriers and unloaded chunks
        blocks.remove(POS.up());
        blocks.put(POS.east(), Blocks.OAK_FENCE_GATE.getDefaultState());
        blocks.put(POS.west(), Blocks.PUMPKIN.getDefaultState());
        IBlockState corner = wall.getActualState(def, world, POS);
        assertTrue(corner.getValue(GreenhouseWallBlock.EAST));
        assertFalse(corner.getValue(GreenhouseWallBlock.WEST));
        assertTrue(corner.getValue(GreenhouseWallBlock.UP));

        when(world.isBlockLoaded(POS.north(), false)).thenReturn(false);
        assertFalse("Must ignore unloaded chunks safely", wall.canConnectTo(world, POS, EnumFacing.NORTH));

        // Farm lanterns can mount atop Greenhouse Foundation Wall
        blocks.put(POS.up(), Blocks.AIR.getDefaultState());
        assertTrue(CropManager.FARM_LANTERN.canPlaceBlockOnSide(world, POS.up(), EnumFacing.UP));
    }

    @Test
    public void fencesAndGateEnforceMaterialIsolationWallAlignmentCollisionAndUnloadedGuards() throws Exception {
        AgronomyFenceBlock steelFence = CropManager.INDUSTRIAL_STEEL_FENCE;
        AgronomyFenceBlock woodFence = CropManager.TREATED_GARDEN_FENCE;
        AgronomyFenceGateBlock gate = CropManager.TREATED_GARDEN_GATE;

        assertFalse(steelFence.hasTileEntity(steelFence.getDefaultState()));
        assertFalse(woodFence.hasTileEntity(woodFence.getDefaultState()));
        assertFalse(gate.hasTileEntity(gate.getDefaultState()));
        assertEquals("pickaxe", steelFence.getHarvestTool(steelFence.getDefaultState()));
        assertEquals("axe", woodFence.getHarvestTool(woodFence.getDefaultState()));
        assertEquals("axe", gate.getHarvestTool(gate.getDefaultState()));

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, steelFence.getDefaultState());
        blocks.put(POS.north(), steelFence.getDefaultState());
        blocks.put(POS.south(), woodFence.getDefaultState());
        blocks.put(POS.east(), gate.getDefaultState());
        blocks.put(POS.west(), Blocks.STONE.getDefaultState());
        World world = mockWorld(blocks);

        // Steel fence connects to steel fence, gate, and solid stone, NOT wooden fence
        IBlockState actualSteel = steelFence.getActualState(steelFence.getDefaultState(), world, POS);
        assertTrue(actualSteel.getValue(AgronomyFenceBlock.NORTH));
        assertFalse("Iron fence must not fuse with wood fence", actualSteel.getValue(AgronomyFenceBlock.SOUTH));
        assertTrue(actualSteel.getValue(AgronomyFenceBlock.EAST));
        assertTrue(actualSteel.getValue(AgronomyFenceBlock.WEST));
        java.util.List<AxisAlignedBB> fenceBoxes = new java.util.ArrayList<>();
        steelFence.addCollisionBoxToList(
                steelFence.getDefaultState(),
                world,
                POS,
                new AxisAlignedBB(POS.getX(), POS.getY(), POS.getZ(), POS.getX() + 1.0D, POS.getY() + 2.0D, POS.getZ() + 1.0D),
                fenceBoxes,
                null,
                false);
        assertFalse(fenceBoxes.isEmpty());
        for (AxisAlignedBB box : fenceBoxes) {
            assertEquals(POS.getY() + 1.5D, box.maxY, 1.0E-6);
        }

        // Treated wood fence connects to vanilla oak fence and Treated Garden Gate
        blocks.put(POS, woodFence.getDefaultState());
        blocks.put(POS.north(), Blocks.OAK_FENCE.getDefaultState());
        IBlockState actualWood = woodFence.getActualState(woodFence.getDefaultState(), world, POS);
        assertTrue(actualWood.getValue(AgronomyFenceBlock.NORTH));
        assertTrue(actualWood.getValue(AgronomyFenceBlock.SOUTH));
        assertTrue(actualWood.getValue(AgronomyFenceBlock.EAST));

        // Unloaded chunk guard on fence
        when(world.isBlockLoaded(POS.north(), false)).thenReturn(false);
        assertFalse(woodFence.canConnectTo(world, POS.north(), EnumFacing.SOUTH));
        when(world.isBlockLoaded(POS.north(), false)).thenReturn(true);

        // Farm lanterns mount atop both fences
        blocks.put(POS.up(), Blocks.AIR.getDefaultState());
        assertTrue(CropManager.INDUSTRIAL_LANTERN.canPlaceBlockOnSide(world, POS.up(), EnumFacing.UP));

        // Gate IN_WALL alignment when flanked by Greenhouse Foundation Wall along perpendicular axis
        IBlockState gateSouth = gate.getDefaultState().withProperty(AgronomyFenceGateBlock.FACING, EnumFacing.SOUTH);
        blocks.clear();
        blocks.put(POS, gateSouth);
        assertFalse(gate.getActualState(gateSouth, world, POS).getValue(AgronomyFenceGateBlock.IN_WALL));
        blocks.put(POS.west(), CropManager.GREENHOUSE_WALL.getDefaultState());
        assertTrue("Gate must lower into IN_WALL alignment beside Greenhouse Foundation Wall",
                gate.getActualState(gateSouth, world, POS).getValue(AgronomyFenceGateBlock.IN_WALL));

        // Closed gate blocks collision (1.5D), open gate is passable (null collision box)
        AxisAlignedBB closedClip = gate.getCollisionBoundingBox(gateSouth, world, POS);
        assertNotNull(closedClip);
        assertEquals(1.5D, closedClip.maxY, 1.0E-6);
        assertFalse(gate.isPassable(world, POS));

        IBlockState openGate = gateSouth.withProperty(AgronomyFenceGateBlock.OPEN, Boolean.TRUE);
        blocks.put(POS, openGate);
        assertNull(gate.getCollisionBoundingBox(openGate, world, POS));
        assertTrue(gate.isPassable(world, POS));
    }

    @Test
    public void catwalkTransmitsLightHasTopFlushDeckAndSupportsFloorLanterns() throws Exception {
        GreenhouseCatwalkBlock catwalk = CropManager.GREENHOUSE_CATWALK;
        IBlockState state = catwalk.getDefaultState();
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, state);
        blocks.put(POS.up(), Blocks.AIR.getDefaultState());
        World world = mockWorld(blocks);

        assertFalse(catwalk.hasTileEntity(state));
        assertFalse(catwalk.isOpaqueCube(state));
        assertFalse(catwalk.isFullCube(state));
        assertEquals("pickaxe", catwalk.getHarvestTool(state));
        assertEquals(0, catwalk.getLightOpacity(state, world, POS));
        assertEquals(net.minecraft.util.BlockRenderLayer.CUTOUT, catwalk.getRenderLayer());

        AxisAlignedBB box = catwalk.getBoundingBox(state, world, POS);
        assertEquals(0.8125D, box.minY, 1.0E-6);
        assertEquals(1.0D, box.maxY, 1.0E-6);
        assertTrue(catwalk.isTopSolid(state));
        assertTrue(catwalk.isSideSolid(state, world, POS, EnumFacing.UP));
        assertFalse(catwalk.isSideSolid(state, world, POS, EnumFacing.DOWN));
        assertFalse(catwalk.isSideSolid(state, world, POS, EnumFacing.NORTH));
        assertTrue(catwalk.canPlaceTorchOnTop(state, world, POS));

        // Floor Farm Lantern mounts on top of catwalk, NOT hanging underneath it
        assertTrue(CropManager.FARM_LANTERN.canPlaceBlockOnSide(world, POS.up(), EnumFacing.UP));
        blocks.put(POS.down(), Blocks.AIR.getDefaultState());
        assertFalse(CropManager.FARM_LANTERN.canPlaceBlockOnSide(world, POS.down(), EnumFacing.DOWN));
    }

    @Test
    public void greenhouseFramesAndRaisedPlanterBedEnforceCutoutPaneConnectionLanternMountAndHydroponicSubsoilRules() throws Exception {
        DecorativeBlock stdFrame = CropManager.GREENHOUSE_FRAME;
        DecorativeBlock timberFrame = CropManager.TIMBER_GREENHOUSE_FRAME;
        DecorativeBlock reinfFrame = CropManager.REINFORCED_GREENHOUSE_FRAME;
        DecorativeBlock planter = CropManager.RAISED_PLANTER_BED;

        for (DecorativeBlock frame : CropManager.GREENHOUSE_FRAMES) {
            IBlockState fState = frame.getDefaultState();
            assertFalse(frame.hasTileEntity(fState));
            assertFalse(frame.isOpaqueCube(fState));
            assertFalse(frame.isFullCube(fState));
            assertEquals(net.minecraft.util.BlockRenderLayer.CUTOUT, frame.getRenderLayer());
            assertTrue(DecorativeBlock.isGreenhouseFrame(frame));
        }
        assertFalse(DecorativeBlock.isGreenhouseFrame(planter));
        assertFalse(DecorativeBlock.isGreenhouseFrame(Blocks.STONE));
        assertFalse(DecorativeBlock.isGreenhouseFrame(null));

        assertEquals("pickaxe", stdFrame.getHarvestTool(stdFrame.getDefaultState()));
        assertEquals("axe", timberFrame.getHarvestTool(timberFrame.getDefaultState()));
        assertEquals("pickaxe", reinfFrame.getHarvestTool(reinfFrame.getDefaultState()));
        assertTrue("Reinforced Greenhouse Frame must have high blast resistance",
                reinfFrame.getExplosionResistance(null) >= 12.0F);

        assertFalse(planter.hasTileEntity(planter.getDefaultState()));
        assertTrue(planter.isOpaqueCube(planter.getDefaultState()));
        assertEquals("shovel", planter.getHarvestTool(planter.getDefaultState()));

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, planter.getDefaultState());
        blocks.put(POS.up(), Blocks.AIR.getDefaultState());
        World world = mockWorld(blocks);

        assertTrue(planter.isFertile(world, POS));
        assertFalse(stdFrame.isFertile(world, POS));
        assertFalse(timberFrame.isFertile(world, POS));
        assertFalse(reinfFrame.isFertile(world, POS));

        // Raised Planter Bed sustains Plains (flowers/saplings) and Crop plants on UP face only, rejects Nether/Water
        net.minecraftforge.common.IPlantable plainsPlant = mock(net.minecraftforge.common.IPlantable.class);
        when(plainsPlant.getPlantType(world, POS.up())).thenReturn(net.minecraftforge.common.EnumPlantType.Plains);
        net.minecraftforge.common.IPlantable cropPlant = mock(net.minecraftforge.common.IPlantable.class);
        when(cropPlant.getPlantType(world, POS.up())).thenReturn(net.minecraftforge.common.EnumPlantType.Crop);
        net.minecraftforge.common.IPlantable netherPlant = mock(net.minecraftforge.common.IPlantable.class);
        when(netherPlant.getPlantType(world, POS.up())).thenReturn(net.minecraftforge.common.EnumPlantType.Nether);

        assertTrue(planter.canSustainPlant(planter.getDefaultState(), world, POS, EnumFacing.UP, plainsPlant));
        assertTrue(planter.canSustainPlant(planter.getDefaultState(), world, POS, EnumFacing.UP, cropPlant));
        assertFalse(planter.canSustainPlant(planter.getDefaultState(), world, POS, EnumFacing.NORTH, plainsPlant));
        assertFalse(planter.canSustainPlant(planter.getDefaultState(), world, POS, EnumFacing.UP, netherPlant));
        assertFalse(planter.canSustainPlant(planter.getDefaultState(), world, POS, EnumFacing.UP, null));
        for (DecorativeBlock frame : CropManager.GREENHOUSE_FRAMES) {
            assertFalse(frame.canSustainPlant(frame.getDefaultState(), world, POS, EnumFacing.UP, plainsPlant));
        }

        // Hydroponic Chamber accepts Raised Planter Bed for standard crops, but STILL requires Radioactive Soil for Radbloom
        ic2.api.crops.CropCard standardCard = mock(ic2.api.crops.CropCard.class);
        assertTrue(HydroponicChamberTile.isValidSubsoil(planter, standardCard));
        for (DecorativeBlock frame : CropManager.GREENHOUSE_FRAMES) {
            assertFalse(HydroponicChamberTile.isValidSubsoil(frame, standardCard));
        }
        assertFalse("Radbloom must still strictly require Radioactive Soil",
                HydroponicChamberTile.isValidSubsoil(
                        planter, new br.cropmanager.crop.RadbloomCropCard(() -> net.minecraft.item.ItemStack.EMPTY)));

        // Wall lanterns mount onto all 3 Greenhouse Frame variants and Glass Panes connect to all 3
        for (DecorativeBlock frame : CropManager.GREENHOUSE_FRAMES) {
            blocks.put(POS, frame.getDefaultState());
            blocks.put(POS.south(), Blocks.AIR.getDefaultState());
            assertTrue("Lantern must mount on " + frame.getRegistryName(),
                    CropManager.INDUSTRIAL_LANTERN.canPlaceBlockOnSide(world, POS.south(), EnumFacing.SOUTH));
            assertTrue("Glass pane must connect to " + frame.getRegistryName(),
                    CropManager.GREENHOUSE_GLASS_PANE.canPaneConnectTo(world, POS.south(), EnumFacing.NORTH));
        }
    }

    @Test
    public void timberAndReinforcedGreenhouseWallsHaveExpectedTraitsAndConnectToWalls() throws Exception {
        GreenhouseWallBlock timber = CropManager.TIMBER_GREENHOUSE_WALL;
        GreenhouseWallBlock reinforced = CropManager.REINFORCED_GREENHOUSE_WALL;

        IBlockState timberDef = timber.getDefaultState();
        assertEquals(Material.WOOD, timber.getMaterial(timberDef));
        assertEquals("axe", timber.getHarvestTool(timberDef));
        assertFalse(timber.isOpaqueCube(timberDef));
        assertFalse(timber.isFullCube(timberDef));

        IBlockState reinforcedDef = reinforced.getDefaultState();
        assertEquals(Material.IRON, reinforced.getMaterial(reinforcedDef));
        assertEquals("pickaxe", reinforced.getHarvestTool(reinforcedDef));
        assertTrue("Reinforced Greenhouse Wall must have blast resistance >= 60.0F (36.0F explosion resistance)",
                reinforced.getExplosionResistance(null) >= 36.0F
                        && (reinforced.getExplosionResistance(null) * 5.0F / 3.0F) >= 60.0F);
        assertFalse(reinforced.isOpaqueCube(reinforcedDef));
        assertFalse(reinforced.isFullCube(reinforcedDef));

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(POS, timberDef);
        blocks.put(POS.north(), CropManager.GREENHOUSE_WALL.getDefaultState());
        blocks.put(POS.south(), reinforcedDef);
        World world = mockWorld(blocks);

        IBlockState timberActual = timber.getActualState(timberDef, world, POS);
        assertTrue("Timber wall must connect to base GreenhouseWallBlock",
                timberActual.getValue(GreenhouseWallBlock.NORTH));
        assertTrue("Timber wall must connect to Reinforced GreenhouseWallBlock",
                timberActual.getValue(GreenhouseWallBlock.SOUTH));

        blocks.put(POS, reinforcedDef);
        blocks.put(POS.south(), timberDef);
        IBlockState reinforcedActual = reinforced.getActualState(reinforcedDef, world, POS);
        assertTrue("Reinforced wall must connect to base GreenhouseWallBlock",
                reinforcedActual.getValue(GreenhouseWallBlock.NORTH));
        assertTrue("Reinforced wall must connect to Timber GreenhouseWallBlock",
                reinforcedActual.getValue(GreenhouseWallBlock.SOUTH));
    }
}
