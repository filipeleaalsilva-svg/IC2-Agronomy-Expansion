package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

@Mod(modid = "cropmanager_surface_wire_tests", name = "Surface Redstone Wire World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class SurfaceRedstoneWireWorldChecks {
    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        if (!Boolean.getBoolean("cropmanager.testSurfaceWireOnly")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Surface wire checks require the disposable test world");
        try {
            checkCircuit(server.getWorld(0));
            CropManager.log.info("SURFACE_REDSTONE_WIRE_RUNTIME_PASSED");
        } finally {
            server.initiateShutdown();
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("Surface wire check passed: {}", message);
    }

    private static void advance(WorldServer world, int ticks) {
        for (int i = 0; i < ticks; i++) {
            world.getWorldInfo().setWorldTotalTime(world.getTotalWorldTime() + 1);
            world.tickUpdates(false);
        }
    }

    private static void place(WorldServer world, BlockPos position, EnumFacing support) {
        SurfaceRedstoneWireBlock wire = CropManager.SURFACE_REDSTONE_WIRE;
        EnumFacing clickedFace = support.getOpposite();
        check(wire.canPlaceBlockOnSide(world, position, clickedFace), "Wire accepts support at " + position);
        IBlockState state = wire.getStateForPlacement(world, position, clickedFace, 0.5F, 0.5F, 0.5F,
                0, null);
        check(state.getValue(SurfaceRedstoneWireBlock.SUPPORT) == support, "Placed wire retains its support direction");
        world.setBlockState(position, state, 3);
    }

    private static int level(WorldServer world, BlockPos position) {
        return ((SurfaceRedstoneWireTile) world.getTileEntity(position)).level();
    }

    private static void checkCircuit(WorldServer world) {
        BlockPos origin = new BlockPos(100040, 120, 100040);
        BlockPos floor = origin.up(3);
        BlockPos wallTop = origin.east().up(2);
        BlockPos wallMiddle = origin.east().up();
        BlockPos wallBottom = origin.east();
        BlockPos ceiling = origin.down();
        BlockPos source = floor.west();
        BlockPos lamp = ceiling.west();
        BlockPos[] path = {floor, wallTop, wallMiddle, wallBottom, ceiling};
        EnumFacing[] supports = {EnumFacing.DOWN, EnumFacing.WEST, EnumFacing.WEST, EnumFacing.WEST, EnumFacing.UP};
        long time = world.getTotalWorldTime();
        try {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                world.getChunk(origin.add(x * 16, 0, z * 16));
            for (int y = 0; y < 3; y++) world.setBlockState(origin.up(y), Blocks.STONE.getDefaultState(), 3);
            for (int i = 0; i < path.length; i++) place(world, path[i], supports[i]);
            world.setBlockState(lamp, Blocks.REDSTONE_LAMP.getDefaultState(), 3);
            world.setBlockState(source, Blocks.REDSTONE_BLOCK.getDefaultState(), 3);
            advance(world, 20);
            for (int i = 0; i < path.length; i++) {
                int expected = 15 - i;
                int actual = level(world, path[i]);
                check(expected == actual, "Signal at " + path[i] + " is " + actual + ", expected " + expected);
            }
            check(world.getBlockState(lamp).getBlock() == Blocks.LIT_REDSTONE_LAMP,
                    "Floor source powers a vanilla lamp after wall and ceiling bends");

            world.setBlockToAir(wallMiddle);
            advance(world, 20);
            check(level(world, wallTop) == 14 && level(world, wallBottom) == 0 && level(world, ceiling) == 0,
                    "Cutting the wall wire isolates the powered and unpowered halves");
            check(world.getBlockState(lamp).getBlock() == Blocks.REDSTONE_LAMP,
                    "Lamp switches off after the middle wire is cut");

            place(world, wallMiddle, EnumFacing.WEST);
            advance(world, 20);
            check(level(world, ceiling) == 11, "Repair restores the circuit and original attenuation");
            world.setBlockToAir(origin.up());
            advance(world, 20);
            check(world.isAirBlock(wallMiddle) && level(world, ceiling) == 0,
                    "Removing wall support drops the attached wire and cuts current");
        } finally {
            for (BlockPos wire : path) world.setBlockToAir(wire);
            for (int y = 0; y < 3; y++) world.setBlockToAir(origin.up(y));
            world.setBlockToAir(source);
            world.setBlockToAir(lamp);
            world.getWorldInfo().setWorldTotalTime(time);
        }
    }
}
