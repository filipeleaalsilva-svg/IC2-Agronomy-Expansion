package br.cropmanager;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import org.junit.BeforeClass;
import org.junit.Test;

import static br.cropmanager.FluidPipeTest.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PressurizedFluidPipeTest {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    @BeforeClass
    public static void boot() {
        FluidPipeTest.boot();
    }

    @Test
    public void acceptsAllSixConnectionsAndHonorsFaceLocks() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        IBlockState state = CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState();
        FluidPipeTile pipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PRESSURIZED), world, POS, state);
        tiles.put(POS, pipe);
        for (EnumFacing face : EnumFacing.VALUES) {
            tiles.put(POS.offset(face), new FluidPipeTile());
        }
        for (EnumFacing face : EnumFacing.VALUES) {
            assertNotEquals(FluidPipeBlock.Join.NONE, FluidPipeBlock.join(state.getActualState(world, POS), face));
            pipe.toggleDisconnected(face);
            assertEquals(FluidPipeBlock.Join.NONE, FluidPipeBlock.join(state.getActualState(world, POS), face));
        }
    }

    @Test
    public void tracksCommittedFlowAndSyncsOnlyOnChangeOrDecay() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        IBlockState state = CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState();
        FluidPipeTile pipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PRESSURIZED), world, POS, state);
        tiles.put(POS, pipe);
        FluidTank source = new FluidTank(2000);
        source.setCanFill(false);
        source.setFluid(new FluidStack(FluidRegistry.WATER, 1000));
        FluidTank sink = new FluidTank(2000);
        sink.setCanDrain(false);
        tiles.put(POS.west(), tankTile(source));
        tiles.put(POS.east(), tankTile(sink));

        for (int tick = 0; tick < 4; tick++) pipe.update();
        assertEquals(0, sink.getFluidAmount());
        assertEquals("", pipe.renderedFluidName());
        pipe.update();
        assertEquals(500, sink.getFluidAmount());
        assertEquals(FluidRegistry.WATER.getName(), pipe.renderedFluidName());
        verify(world, times(1)).notifyBlockUpdate(POS, state, state, 3);

        FluidPipeTile restored = new FluidPipeTile();
        NBTTagCompound tag = pipe.getUpdateTag();
        restored.handleUpdateTag(tag);
        assertEquals(FluidPipeBlock.Kind.PRESSURIZED, restored.kind);
        assertEquals(pipe.renderedFluidName(), restored.renderedFluidName());
        tag.setString("RenderedFluid", "missing_factory_fluid");
        restored.readFromNBT(tag);
        assertEquals("", restored.renderedFluidName());

        for (int tick = 0; tick < 5; tick++) pipe.update();
        assertEquals(1000, sink.getFluidAmount());
        verify(world, times(1)).notifyBlockUpdate(POS, state, state, 3);
        for (int tick = 0; tick < 20; tick++) pipe.update();
        assertEquals("", pipe.renderedFluidName());
        verify(world, times(2)).notifyBlockUpdate(POS, state, state, 3);
    }

    @Test
    public void clientCannotPushOrRunTheTransferTick() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, true);
        IBlockState state = CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState();
        FluidPipeTile pipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PRESSURIZED), world, POS, state);
        tiles.put(POS, pipe);
        FluidTank sink = new FluidTank(2000);
        tiles.put(POS.east(), tankTile(sink));
        FluidStack water = new FluidStack(FluidRegistry.WATER, 500);
        assertEquals(0, pipe.distributeToNetwork(POS.west(), water, true, false, null));
        for (int tick = 0; tick < 10; tick++) pipe.update();
        assertEquals(0, sink.getFluidAmount());
        assertEquals("", pipe.renderedFluidName());
    }

    @Test
    public void directWrenchClickOnMachineFaceTogglesExtractAndInOut() throws Exception {
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mockWorld(tiles, false);
        IBlockState state = CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState();
        FluidPipeTile pipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PRESSURIZED), world, POS, state);
        tiles.put(POS, pipe);

        FluidTank machineTank = new FluidTank(2000);
        tiles.put(POS.east(), tankTile(machineTank));
        FluidPipeTile neighborPipe = attach(new FluidPipeTile(FluidPipeBlock.Kind.PRESSURIZED), world, POS.west(), state);
        tiles.put(POS.west(), neighborPipe);

        net.minecraft.item.Item wrenchItem = new net.minecraft.item.Item().setRegistryName("test", "wrench_tool");
        net.minecraft.item.ItemStack wrench = new net.minecraft.item.ItemStack(wrenchItem);
        net.minecraft.entity.player.EntityPlayer player = mock(net.minecraft.entity.player.EntityPlayer.class);
        when(player.getHeldItem(net.minecraft.util.EnumHand.MAIN_HAND)).thenReturn(wrench);
        when(player.canPlayerEdit(any(BlockPos.class), any(EnumFacing.class), eq(wrench))).thenReturn(true);
        when(player.isSneaking()).thenReturn(false);

        assertFalse(pipe.isExtractFace(EnumFacing.EAST));
        assertTrue(CropManager.PRESSURIZED_FLUID_PIPE.onBlockActivated(
                world, POS, state, player, net.minecraft.util.EnumHand.MAIN_HAND, EnumFacing.EAST, 0.9F, 0.5F, 0.5F));
        assertTrue(pipe.isExtractFace(EnumFacing.EAST));
        assertFalse(pipe.isDisconnected(EnumFacing.EAST));
        assertEquals(0, pipe.distributeToNetwork(POS.west(), new FluidStack(FluidRegistry.WATER, 500), true, false, null));

        assertTrue(CropManager.PRESSURIZED_FLUID_PIPE.onBlockActivated(
                world, POS, state, player, net.minecraft.util.EnumHand.MAIN_HAND, EnumFacing.EAST, 0.9F, 0.5F, 0.5F));
        assertFalse(pipe.isExtractFace(EnumFacing.EAST));
        assertEquals(500, pipe.distributeToNetwork(POS.west(), new FluidStack(FluidRegistry.WATER, 500), true, false, null));

        // Clicking a pipe-to-pipe face still toggles disconnection symmetrically
        assertTrue(CropManager.PRESSURIZED_FLUID_PIPE.onBlockActivated(
                world, POS, state, player, net.minecraft.util.EnumHand.MAIN_HAND, EnumFacing.WEST, 0.1F, 0.5F, 0.5F));
        assertTrue(pipe.isDisconnected(EnumFacing.WEST));
        assertTrue(neighborPipe.isDisconnected(EnumFacing.EAST));
    }
}
