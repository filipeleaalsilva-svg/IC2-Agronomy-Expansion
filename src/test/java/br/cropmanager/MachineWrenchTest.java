package br.cropmanager;

import ic2.api.tile.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MachineWrenchTest {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    @BeforeClass public static void bootstrap() {
        Bootstrap.register();
        Block tank = CropManager.FLUID_TANK;
        if (!ForgeRegistries.ITEMS.containsKey(tank.getRegistryName())) {
            ForgeRegistries.ITEMS.register(new ItemBlock(tank).setRegistryName(tank.getRegistryName()));
        }
        if (net.minecraft.tileentity.TileEntity.getKey(IndustrialTankTile.class) == null) {
            net.minecraft.tileentity.TileEntity.register("cropmanager:fluid_tank", IndustrialTankTile.class);
        }
    }

    @Test public void horizontalControllersAllowIc2FacingAndRespectEditPermissions() {
        for (Block machine : new Block[]{CropManager.BASIC, CropManager.GRIN_GRINDER, CropManager.BIOGAS_GENERATOR,
                CropManager.AGRICULTURAL_RESERVOIR, CropManager.FLUID_TANK, CropManager.FUEL_TANK,
                CropManager.AGRICULTURAL_SILO}) {
            World world = mock(World.class);
            EntityPlayer player = mock(EntityPlayer.class);
            IBlockState state = machine.getDefaultState();
            when(world.isBlockLoaded(POS, false)).thenReturn(true);
            when(world.getBlockState(POS)).thenReturn(state);
            when(player.getHeldItemMainhand()).thenReturn(ItemStack.EMPTY);
            when(player.canPlayerEdit(POS, EnumFacing.NORTH, ItemStack.EMPTY)).thenReturn(true);
            IWrenchable wrenchable = (IWrenchable) machine;
            assertFalse(wrenchable.setFacing(world, POS, EnumFacing.WEST, player));
            assertFalse(wrenchable.wrenchCanRemove(world, POS, player));
            when(world.isBlockModifiable(player, POS)).thenReturn(true);
            assertFalse(wrenchable.setFacing(world, POS, EnumFacing.UP, player));
            assertFalse(wrenchable.setFacing(world, POS, EnumFacing.NORTH, player));
            IBlockState rotated = state.withProperty(net.minecraft.block.BlockHorizontal.FACING, EnumFacing.WEST);
            when(world.setBlockState(POS, rotated, 3)).thenReturn(true);
            assertTrue(wrenchable.setFacing(world, POS, EnumFacing.WEST, player));
            verify(world).setBlockState(POS, rotated, 3);
        }
    }

    @Test public void agriculturalReservoirGuardsFormedRotation() {
        AgriculturalReservoirBlock block = CropManager.AGRICULTURAL_RESERVOIR;
        World world = mock(World.class);
        EntityPlayer player = mock(EntityPlayer.class);
        AgriculturalReservoirTile reservoir = new AgriculturalReservoirTile();
        when(world.getTileEntity(POS)).thenReturn(reservoir);
        when(world.getBlockState(POS)).thenReturn(block.getDefaultState());
        when(world.isBlockLoaded(POS, false)).thenReturn(true);
        when(world.isBlockModifiable(player, POS)).thenReturn(true);
        when(player.getHeldItemMainhand()).thenReturn(ItemStack.EMPTY);
        when(player.canPlayerEdit(POS, EnumFacing.NORTH, ItemStack.EMPTY)).thenReturn(true);
        assertTrue(block.canSetFacing(world, POS, EnumFacing.WEST, player));
        reservoir.formed = true;
        assertFalse(block.setFacing(world, POS, EnumFacing.WEST, player));
        assertTrue(block.wrenchCanRemove(world, POS, player));
    }

    @Test public void formedTankKeepsFacingAndLegacyWrenchDropRetainsFluid() {
        IndustrialTankBlock block = CropManager.FLUID_TANK;
        World world = mock(World.class);
        EntityPlayer player = mock(EntityPlayer.class);
        IndustrialTankTile tank = new IndustrialTankTile();
        tank.setPos(POS);
        tank.formed = true;
        tank.tank.fill(new FluidStack(FluidRegistry.WATER, 24000), true);
        IBlockState state = block.getDefaultState();
        when(world.getBlockState(POS)).thenReturn(state);
        when(world.getTileEntity(POS)).thenReturn(tank);
        when(world.isBlockLoaded(POS, false)).thenReturn(true);
        when(world.isBlockModifiable(player, POS)).thenReturn(true);
        when(player.getHeldItemMainhand()).thenReturn(ItemStack.EMPTY);
        when(player.canPlayerEdit(POS, EnumFacing.NORTH, ItemStack.EMPTY)).thenReturn(true);
        assertFalse(block.setFacing(world, POS, EnumFacing.WEST, player));
        assertTrue(block.wrenchCanRemove(world, POS, player));

        when(world.getTileEntity(POS)).thenReturn(null);
        java.util.List<ItemStack> drops = block.getWrenchDrops(world, POS, state, tank, player, 0);
        assertEquals(1, drops.size());
        assertEquals(1, drops.get(0).getCount());
        IndustrialTankTile restored = new IndustrialTankTile();
        restored.readFromNBT(drops.get(0).getSubCompound("BlockEntityTag"));
        assertEquals(24000, restored.tank.getFluidAmount());
        assertSame(FluidRegistry.WATER, restored.tank.getFluid().getFluid());
        assertFalse(restored.formed);
        verify(world, never()).setBlockToAir(POS);
    }

    @Test public void factoryWrenchRotatesBothPartsOnlyWhenThePlayerCanEditTheTop() {
        WeedExFactoryBlock block = CropManager.WEED_EX_CRUSHER;
        IBlockState base = block.getDefaultState();
        IBlockState top = CropManager.WEED_EX_FACTORY_TOP.getDefaultState();
        BlockPos upper = POS.up();
        World world = mock(World.class);
        EntityPlayer player = mock(EntityPlayer.class);
        when(world.getBlockState(POS)).thenReturn(base);
        when(world.getBlockState(upper)).thenReturn(top);
        when(world.isBlockLoaded(POS, false)).thenReturn(true);
        when(world.isBlockModifiable(player, POS)).thenReturn(true);
        when(player.getHeldItemMainhand()).thenReturn(ItemStack.EMPTY);
        when(player.canPlayerEdit(POS, EnumFacing.NORTH, ItemStack.EMPTY)).thenReturn(true);
        when(player.canPlayerEdit(POS, EnumFacing.UP, ItemStack.EMPTY)).thenReturn(true);
        when(player.canPlayerEdit(upper, EnumFacing.UP, ItemStack.EMPTY)).thenReturn(true);
        assertFalse(block.setFacing(world, POS, EnumFacing.WEST, player));
        assertFalse(block.wrenchCanRemove(world, POS, player));

        when(world.isBlockModifiable(player, upper)).thenReturn(true);
        IBlockState rotatedBase = base.withProperty(net.minecraft.block.BlockHorizontal.FACING, EnumFacing.WEST);
        when(world.setBlockState(POS, rotatedBase, 3)).thenReturn(true);
        assertTrue(block.setFacing(world, POS, EnumFacing.WEST, player));
        verify(world).setBlockState(upper, top.withProperty(WeedExFactoryTopBlock.FACING, EnumFacing.WEST), 3);
    }
}
