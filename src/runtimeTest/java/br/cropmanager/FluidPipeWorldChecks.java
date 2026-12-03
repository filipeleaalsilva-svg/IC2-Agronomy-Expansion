package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

@Mod(modid = "cropmanager_pipe_tests", name = "Fluid Pipe World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class FluidPipeWorldChecks {
    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        boolean onlyPipes = Boolean.getBoolean("cropmanager.testPipesOnly");
        if (!onlyPipes && !Boolean.getBoolean("cropmanager.testWorld")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Fluid pipe checks require the disposable test world");
        try {
            fluidPipeConnections(server.getWorld(0));
            WeedExFactoryWorldChecks.verifyPressurizedPipe(server.getWorld(0));
            CropManager.log.info("FLUID_PIPE_WORLD_TESTS_PASSED");
        } finally {
            if (onlyPipes) server.initiateShutdown();
        }
    }

    private void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("Fluid pipe check passed: {}", message);
    }

    private FluidPipeBlock.Join pipeJoin(WorldServer world, BlockPos pos, EnumFacing side) {
        IBlockState state = world.getBlockState(pos);
        return FluidPipeBlock.join(state.getActualState(world, pos), side);
    }

    private void fluidPipeConnections(WorldServer world) {
        BlockPos middle = new BlockPos(15, 110, 0);
        BlockPos end = middle.east();
        BlockPos tank = end.east();
        BlockPos branch = middle.north();
        try {
            world.setBlockState(middle.west(), CropManager.FLUID_PIPE.getDefaultState());
            world.setBlockState(middle, CropManager.ADVANCED_FLUID_PIPE.getDefaultState());
            world.setBlockState(end, CropManager.FLUID_PIPE.getDefaultState());
            world.setBlockState(tank, CropManager.SPRINKLER_MK1.getDefaultState());
            check(pipeJoin(world, middle, EnumFacing.EAST) == FluidPipeBlock.Join.PLAIN
                    && pipeJoin(world, end, EnumFacing.EAST) == FluidPipeBlock.Join.COLLAR,
                    "Mixed straight pipes join smoothly up to the sprinkler tank");
            world.setBlockState(branch, CropManager.FLUID_PIPE.getDefaultState());
            check(pipeJoin(world, middle, EnumFacing.EAST) == FluidPipeBlock.Join.COLLAR,
                    "Adding a branch exposes its fitting");
            world.setBlockToAir(branch);
            check(pipeJoin(world, middle, EnumFacing.EAST) == FluidPipeBlock.Join.PLAIN,
                    "Removing the branch restores the straight run");

            FluidPipeTile pipe = (FluidPipeTile) world.getTileEntity(middle);
            pipe.toggleDisconnected(EnumFacing.EAST);
            NBTTagCompound saved = pipe.writeToNBT(new NBTTagCompound());
            world.removeTileEntity(middle);
            pipe = new FluidPipeTile();
            pipe.readFromNBT(saved);
            world.setTileEntity(middle, pipe);
            check(pipeJoin(world, end, EnumFacing.WEST) == FluidPipeBlock.Join.NONE
                    && pipeJoin(world, middle, EnumFacing.EAST) == FluidPipeBlock.Join.NONE,
                    "Both ends respect a face lock after tile reload");
            pipe.toggleDisconnected(EnumFacing.EAST);
            IFluidHandler input = pipe.getCapability(
                    CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.WEST);
            check(input != null && input.fill(new FluidStack(FluidRegistry.WATER, 100), true) == 100
                    && ((SprinklerTile) world.getTileEntity(tank)).water.getFluidAmount() == 100,
                    "Reconnecting the run delivers exactly 100 mB to the machine");
        } finally {
            for (BlockPos pos : new BlockPos[]{middle.west(), middle, end, tank, branch}) world.setBlockToAir(pos);
        }
    }

}
