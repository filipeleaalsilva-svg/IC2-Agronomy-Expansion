package br.cropmanager;

import ic2.core.crop.TileEntityCrop;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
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

/**
 * CleanroomMC 1.12.2 in-world integration checks for the overhead irrigation rail
 * ({@link OverheadIrrigationPipeBlock}) and directional {@link HangingSprinklerBlock}.
 */
@Mod(modid = "cropmanager_overhead_irrigation_tests", name = "Overhead Irrigation World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class OverheadIrrigationWorldChecks {
    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        boolean onlyOverhead = Boolean.getBoolean("cropmanager.testOverheadOnly");
        if (!onlyOverhead && !Boolean.getBoolean("cropmanager.testWorld")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Overhead irrigation checks require the disposable test world");
        try {
            overheadPipeAndHangingSprinklerFlow(server.getWorld(0));
            CropManager.log.info("OVERHEAD_IRRIGATION_WORLD_TESTS_PASSED");
        } finally {
            if (onlyOverhead) server.initiateShutdown();
        }
    }

    private void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("RUNTIME PASS: {}", message);
    }

    private void overheadPipeAndHangingSprinklerFlow(WorldServer world) {
        BlockPos pipeA = new BlockPos(40, 112, 0);
        BlockPos pipeB = pipeA.east();
        BlockPos sprinklerPos = pipeB.down();
        BlockPos dryFarmland = sprinklerPos.east(3).down(2);
        BlockPos cropPos = dryFarmland.up();
        BlockPos outsideFarmland = sprinklerPos.east(8).down(2);

        try {
            world.setBlockState(pipeA, CropManager.OVERHEAD_IRRIGATION_PIPE.getDefaultState(), 2);
            world.setBlockState(pipeB, CropManager.OVERHEAD_IRRIGATION_PIPE.getDefaultState(), 2);
            world.setBlockState(sprinklerPos, CropManager.HANGING_SPRINKLER.getDefaultState()
                    .withProperty(HangingSprinklerBlock.FACING, EnumFacing.EAST), 2);
            world.setBlockState(dryFarmland, Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0), 2);
            world.setBlockState(outsideFarmland, Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0), 2);

            IBlockState pipeBActual = world.getBlockState(pipeB).getActualState(world, pipeB);
            IBlockState sprinklerActual = world.getBlockState(sprinklerPos).getActualState(world, sprinklerPos);
            check(pipeBActual.getValue(OverheadIrrigationPipeBlock.WEST)
                            && pipeBActual.getValue(OverheadIrrigationPipeBlock.DOWN)
                            && sprinklerActual.getValue(HangingSprinklerBlock.PIPE_UP),
                    "Overhead rail connects horizontally to neighbor rail and vertically to hanging sprinkler");

            OverheadIrrigationPipeTile teA = (OverheadIrrigationPipeTile) world.getTileEntity(pipeA);
            OverheadIrrigationPipeTile teB = (OverheadIrrigationPipeTile) world.getTileEntity(pipeB);
            HangingSprinklerTile sprinkler = (HangingSprinklerTile) world.getTileEntity(sprinklerPos);
            check(teA != null && teB != null && sprinkler != null, "Overhead irrigation TileEntities instantiated");

            IFluidHandler capA = teA.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.WEST);
            check(capA != null && capA.fill(new FluidStack(FluidRegistry.WATER, 800), true) == 800,
                    "Overhead rail accepts 800 mB water via IFluidHandler capability");

            for (int i = 0; i < 30; i++) {
                teA.update();
                teB.update();
            }
            check(sprinkler.getWaterAmount() > 0, "Overhead rails equalize and push water into hanging sprinkler");

            TileEntityCrop crop = new TileEntityCrop();
            world.setBlockState(cropPos, ic2.api.item.IC2Items.getItemAPI().getBlockState("te", "crop"), 2);
            world.setTileEntity(cropPos, crop);
            crop.setStorageWater(0);

            int spent = sprinkler.irrigateArea(world, sprinklerPos, EnumFacing.EAST);
            check(spent >= HangingSprinklerTile.COST_FARMLAND_MB + HangingSprinklerTile.COST_CROP_MB
                            && world.getBlockState(dryFarmland).getValue(BlockFarmland.MOISTURE) == 7
                            && world.getBlockState(outsideFarmland).getValue(BlockFarmland.MOISTURE) == 0
                            && crop.getStorageWater() > 0,
                    "Hanging sprinkler hydrates farmland and IC2 crop inside directional 9x9 zone only");

            int waterBefore = sprinkler.getWaterAmount();
            sprinkler.cycleRedstoneMode();
            int modeBefore = sprinkler.getRedstoneMode();
            NBTTagCompound saved = sprinkler.writeToNBT(new NBTTagCompound());
            world.removeTileEntity(sprinklerPos);
            HangingSprinklerTile reloaded = new HangingSprinklerTile();
            reloaded.readFromNBT(saved);
            world.setTileEntity(sprinklerPos, reloaded);
            check(reloaded.getWaterAmount() == waterBefore && reloaded.getRedstoneMode() == modeBefore,
                    "Hanging sprinkler preserves water buffer and redstone mode across NBT reload");
        } finally {
            for (BlockPos p : new BlockPos[]{pipeA, pipeB, sprinklerPos, cropPos, dryFarmland, outsideFarmland}) {
                world.setBlockToAir(p);
            }
        }
    }
}
