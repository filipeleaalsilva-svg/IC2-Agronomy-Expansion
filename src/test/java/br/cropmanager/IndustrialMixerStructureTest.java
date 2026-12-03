package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Headless Archetype B/C structure tests for {@link IndustrialMixerStructure} (2x3x3 multiblock).
 */
public final class IndustrialMixerStructureTest {
    private static final BlockPos ORIGIN = new BlockPos(30, 64, 30);

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    private static World buildValidWorld(BlockPos controller, EnumFacing front,
                                         Map<BlockPos, IBlockState> blocks,
                                         Map<BlockPos, TileEntity> tiles,
                                         BlockPos unloadedPos) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 3; z++) {
                for (int y = 0; y < 3; y++) {
                    BlockPos p = IndustrialMixerStructure.cell(controller, front, x, z, y);
                    if (x == 0 && z == 0 && y == 0) {
                        blocks.put(p, CropManager.WEED_EX_FABRICATOR.getDefaultState()
                                .withProperty(ManagerBlock.FACING, front));
                    } else if (y == 0) {
                        blocks.put(p, CropManager.INDUSTRIAL_MIXER_CASING.getDefaultState());
                        StorageCasingTile casing = new StorageCasingTile();
                        casing.setPos(p);
                        tiles.put(p, casing);
                    }
                }
            }
        }
        World world = mock(World.class);
        when(world.getHeight()).thenReturn(256);
        when(world.isBlockLoaded(any(BlockPos.class), anyBoolean())).thenAnswer(inv -> {
            BlockPos p = inv.getArgument(0);
            return unloadedPos == null || !unloadedPos.equals(p);
        });
        when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv -> {
            BlockPos p = inv.getArgument(0);
            return blocks.getOrDefault(p, Blocks.AIR.getDefaultState());
        });
        when(world.getTileEntity(any(BlockPos.class))).thenAnswer(inv -> tiles.get(inv.getArgument(0)));
        return world;
    }

    @Test
    public void validates2x3x3StructureInAllFourHorizontalFacings() {
        for (EnumFacing front : EnumFacing.HORIZONTALS) {
            Map<BlockPos, IBlockState> blocks = new HashMap<>();
            Map<BlockPos, TileEntity> tiles = new HashMap<>();
            World world = buildValidWorld(ORIGIN, front, blocks, tiles, null);

            assertEquals("Expected VALID for facing " + front,
                    IndustrialMixerStructure.Validation.VALID,
                    IndustrialMixerStructure.validate(world, ORIGIN, front));
            assertEquals("2x3 base minus controller should have five casings", 5, tiles.size());
        }
    }

    @Test
    public void returnsDeferWhenAnyMultiblockChunkIsUnloaded() {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        BlockPos farCorner = IndustrialMixerStructure.cell(ORIGIN, EnumFacing.NORTH, 1, 2, 2);
        World world = buildValidWorld(ORIGIN, EnumFacing.NORTH, blocks, tiles, farCorner);

        assertEquals(IndustrialMixerStructure.Validation.DEFER,
                IndustrialMixerStructure.validate(world, ORIGIN, EnumFacing.NORTH));
    }

    @Test
    public void rejectsMissingCasingWrongFacingAndHeightBounds() {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = buildValidWorld(ORIGIN, EnumFacing.EAST, blocks, tiles, null);

        // Wrong controller facing
        assertEquals(IndustrialMixerStructure.Validation.INVALID,
                IndustrialMixerStructure.validate(world, ORIGIN, EnumFacing.WEST));

        // Missing casing inside 2x3x3
        BlockPos removed = IndustrialMixerStructure.cell(ORIGIN, EnumFacing.EAST, 1, 1, 0);
        blocks.put(removed, Blocks.AIR.getDefaultState());
        assertEquals(IndustrialMixerStructure.Validation.INVALID,
                IndustrialMixerStructure.validate(world, ORIGIN, EnumFacing.EAST));
        blocks.put(removed, CropManager.INDUSTRIAL_MIXER_CASING.getDefaultState());
        blocks.put(removed.up(), Blocks.STONE.getDefaultState());
        assertEquals(IndustrialMixerStructure.Validation.INVALID,
                IndustrialMixerStructure.validate(world, ORIGIN, EnumFacing.EAST));

        // Out-of-bounds Y and null guards
        assertEquals(IndustrialMixerStructure.Validation.INVALID,
                IndustrialMixerStructure.validate(world, new BlockPos(0, 254, 0), EnumFacing.NORTH));
        assertEquals(IndustrialMixerStructure.Validation.INVALID,
                IndustrialMixerStructure.validate(world, new BlockPos(0, -1, 0), EnumFacing.NORTH));
        assertEquals(IndustrialMixerStructure.Validation.INVALID,
                IndustrialMixerStructure.validate(null, ORIGIN, EnumFacing.NORTH));
    }

    @Test
    public void linksAndUnlinksAllCasingsAndChecksMembership() {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = buildValidWorld(ORIGIN, EnumFacing.SOUTH, blocks, tiles, null);

        IndustrialMixerStructure.linkCasings(world, ORIGIN, EnumFacing.SOUTH, ORIGIN);
        for (Map.Entry<BlockPos, TileEntity> entry : tiles.entrySet()) {
            StorageCasingTile casing = (StorageCasingTile) entry.getValue();
            net.minecraft.nbt.NBTTagCompound tag = casing.getUpdateTag();
            assertTrue("Casing should be linked", tag.getBoolean("StorageLinked"));
            BlockPos resolved = entry.getKey().add(
                    tag.getInteger("ControllerDx"),
                    tag.getInteger("ControllerDy"),
                    tag.getInteger("ControllerDz"));
            assertEquals(ORIGIN, resolved);
            assertTrue(IndustrialMixerStructure.containsCasing(ORIGIN, EnumFacing.SOUTH, entry.getKey()));
        }
        assertFalse("Controller itself is not a casing",
                IndustrialMixerStructure.containsCasing(ORIGIN, EnumFacing.SOUTH, ORIGIN));
        assertFalse("Outside block is not a casing",
                IndustrialMixerStructure.containsCasing(ORIGIN, EnumFacing.SOUTH, ORIGIN.up(3)));

        IndustrialMixerStructure.linkCasings(world, ORIGIN, EnumFacing.SOUTH, null);
        for (TileEntity tile : tiles.values()) {
            assertFalse("Casing should be unlinked", ((StorageCasingTile) tile).getUpdateTag().getBoolean("StorageLinked"));
        }
    }
}
