package br.cropmanager;

import br.cropmanager.crop.CropRegistry;
import br.cropmanager.crop.NetherMetalCrop;
import ic2.api.crops.ICropTile;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public final class TinkersMetalCropTest {
    @BeforeClass public static void bootstrap() { Bootstrap.register(); }

    @Test public void bothMetalsRequireNetherrackImmediatelyBelowFarmland() {
        World world = mock(World.class);
        BlockPos pos = new BlockPos(2, 80, 2);
        ICropTile tile = mock(ICropTile.class);
        when(tile.getLocation()).thenReturn(pos);
        when(tile.getWorld()).thenReturn(world);
        when(tile.getLightLevel()).thenReturn(9);
        when(tile.getCurrentSize()).thenReturn(1);
        when(world.isBlockLoaded(pos.down(), false)).thenReturn(true);
        when(world.getBlockState(pos.down())).thenReturn(Blocks.FARMLAND.getDefaultState());
        for (NetherMetalCrop card : new NetherMetalCrop[]{CropRegistry.ARDITE, CropRegistry.COBALT}) {
            assertTrue(CropRegistry.ALL.contains(card));
            assertFalse(CropRegistry.available().contains(card));
            when(world.isBlockLoaded(pos.down(2), false)).thenReturn(false);
            assertFalse(card.canGrow(tile));
            when(world.isBlockLoaded(pos.down(2), false)).thenReturn(true);
            when(world.getBlockState(pos.down(2))).thenReturn(Blocks.STONE.getDefaultState());
            assertFalse(card.canGrow(tile));
            when(world.getBlockState(pos.down(2))).thenReturn(Blocks.NETHERRACK.getDefaultState());
            assertTrue(card.canGrow(tile));
            when(world.getBlockState(pos.down())).thenReturn(Blocks.DIRT.getDefaultState());
            assertFalse(card.canGrow(tile));
            when(world.getBlockState(pos.down())).thenReturn(Blocks.FARMLAND.getDefaultState());
            when(tile.getLightLevel()).thenReturn(8);
            assertFalse(card.canGrow(tile));
            when(tile.getLightLevel()).thenReturn(9);
            when(tile.getCurrentSize()).thenReturn(2);
            assertFalse(card.canGrow(tile));
            assertFalse(card.canBeHarvested(tile));
            when(tile.getCurrentSize()).thenReturn(4);
            assertTrue(card.canBeHarvested(tile));
            assertFalse(card.canGrow(tile));
            when(tile.getCurrentSize()).thenReturn(1);
        }
    }
}
