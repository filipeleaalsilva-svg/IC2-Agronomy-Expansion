package br.cropmanager;

import br.cropmanager.decoration.DecorativeBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Bootstrap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import org.junit.Test;

import static org.junit.Assert.*;

public class IndustrialFactoryBaseTest {
    @Test
    public void platformSupportsMachinesAcrossItsFullTopFace() {
        Bootstrap.register();
        DecorativeBlock base = CropManager.INDUSTRIAL_FACTORY_BASE;
        IBlockState state = base.getDefaultState();
        assertEquals("cropmanager:industrial_factory_base", base.getRegistryName().toString());
        assertSame(Material.IRON, state.getMaterial());
        assertEquals(3.0F, state.getBlockHardness(null, BlockPos.ORIGIN), 0.0F);
        assertEquals(0, state.getLightValue());
        assertTrue(state.isOpaqueCube());
        for (EnumFacing face : EnumFacing.values()) {
            assertSame(BlockFaceShape.SOLID, base.getBlockFaceShape(null, state, BlockPos.ORIGIN, face));
        }
        assertFalse(base.hasTileEntity(state));
        assertFalse(base.canSustainPlant(state, null, BlockPos.ORIGIN, EnumFacing.UP, null));
    }
}
