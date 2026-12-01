package br.cropmanager;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

@Mod(modid = "cropmanager_tank_level_tests", name = "Tank Level Alarm World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class TankLevelAlarmWorldChecks {
    private int checks;

    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        boolean monitorDiagnostic = Boolean.getBoolean("cropmanager.testMonitorTankDiagnosticOnly");
        if (!monitorDiagnostic && !Boolean.getBoolean("cropmanager.testTankLevelAlarmOnly")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Tank level checks require the disposable test world");
        try {
            tankLevelAlarm(server.getWorld(0), monitorDiagnostic);
            String result = monitorDiagnostic ? "MONITOR_TANK_DIAGNOSTIC_RUNTIME_PASSED" : "TANK_LEVEL_ALARM_RUNTIME_PASSED";
            CropManager.log.info("{}: {} checks", result, checks);
        } finally {
            server.initiateShutdown();
        }
    }

    private void check(boolean result, String description) {
        if (!result) throw new AssertionError(description);
        checks++;
        CropManager.log.info("Tank level check passed: {}", description);
    }

    private void tankLevelAlarm(WorldServer world, boolean monitorDiagnostic) {
        BlockPos center = new BlockPos(100040, 120, 100040);
        AgriculturalReservoirTile reservoir = buildReservoir(world, center, 5, EnumFacing.NORTH);
        BlockPos control = reservoir.getPos();
        BlockPos lamp = control.north();
        BlockPos casing = control.south(2);
        world.setBlockState(lamp, Blocks.REDSTONE_LAMP.getDefaultState(), 3);
        net.minecraftforge.common.util.FakePlayer player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world);
        player.setPosition(control.getX() + .5, control.getY(), control.getZ() - 1);
        check(reservoir.formed && reservoir.control(50, player), "Enable low-level alarm on the formed reservoir");
        reservoir.update();
        check(world.getRedstonePower(control, EnumFacing.SOUTH) == 15
                        && world.getBlockState(lamp).getBlock() == Blocks.LIT_REDSTONE_LAMP,
                "Tank controller alert powers an adjacent lamp on the front");
        check(world.getRedstonePower(casing, EnumFacing.NORTH) == 0,
                "Reservoir casing never emits the binary level alarm");

        BlockPos monitorPos = control.east(5);
        BlockPos monitorLamp = monitorPos.east();
        MonitorTile monitor = null;
        if (monitorDiagnostic) {
            world.setBlockState(monitorPos, CropManager.MONITOR.getDefaultState(), 3);
            world.setBlockState(monitorLamp, Blocks.REDSTONE_LAMP.getDefaultState(), 3);
            monitor = (MonitorTile) world.getTileEntity(monitorPos);
            monitor.link(control, world.provider.getDimension());
            check(world.isBlockPowered(monitorLamp) && world.getBlockState(monitorLamp).getBlock() == Blocks.LIT_REDSTONE_LAMP,
                    "Low-level tank alert powers the remote lamp through the Monitor");
            check("monitor_tank_low".equals(monitor.snapshot.getString("State")),
                    "Monitor diagnosis reports the actual low-level condition");
        }

        int capacity = reservoir.water.getCapacity() + reservoir.weed.getCapacity();
        check(reservoir.fluidAccess(EnumFacing.NORTH).fill(new FluidStack(FluidRegistry.WATER, capacity * 3 / 10), true)
                        == capacity * 3 / 10,
                "Reservoir fluid capability fills to within the alarm band");
        reservoir.update();
        check(world.getRedstonePower(control, EnumFacing.SOUTH) == 15
                        && world.getBlockState(casing).getComparatorInputOverride(world, casing) > 0,
                "Within the band the front stays powered while shell comparator reports liquid");
        NBTTagCompound saved = reservoir.writeToNBT(new NBTTagCompound());
        AgriculturalReservoirTile restored = new AgriculturalReservoirTile();
        restored.readFromNBT(saved);
        check(restored.levelAlarm().active() && restored.water.getFluidAmount() == capacity * 3 / 10,
                "Reservoir save preserves fluid and the latched level alarm");

        check(reservoir.fluidAccess(EnumFacing.NORTH).fill(new FluidStack(FluidRegistry.WATER, capacity / 10), true)
                        == capacity / 10,
                "Reservoir capability reaches upper threshold");
        reservoir.update();
        check(world.getRedstonePower(control, EnumFacing.SOUTH) == 0,
                "Tank controller withdraws redstone at the inclusive upper limit");
        if (monitor != null) {
            monitor.refresh();
            check(!world.isBlockPowered(monitorLamp) && "monitor_tank_normal".equals(monitor.snapshot.getString("State")),
                    "Refilling to the upper threshold releases the remote output");
            reservoir.water.drain(capacity / 5, true);
            monitor.refresh();
            check(world.isBlockPowered(monitorLamp), "Draining to the lower threshold activates the remote output");

            world.setBlockToAir(control);
            monitor.refresh();
            check(world.isBlockPowered(monitorLamp)
                            && "monitor_tank_unavailable".equals(monitor.snapshot.getString("State")),
                    "Removing the target reports unavailable and keeps the signal during tolerance");
            long time = world.getTotalWorldTime();
            try {
                world.getWorldInfo().setWorldTotalTime(time + 19);
                monitor.update();
                check(world.isBlockPowered(monitorLamp), "Monitor keeps the request for 19 ticks");
                world.getWorldInfo().setWorldTotalTime(time + 20);
                monitor.update();
                check(!world.isBlockPowered(monitorLamp), "Monitor releases the request at the 20-tick deadline");
            } finally {
                world.getWorldInfo().setWorldTotalTime(time);
            }
            world.setBlockToAir(monitorLamp);
            world.setBlockToAir(monitorPos);
        }
        world.setBlockToAir(lamp);
        clearReservoir(world, center, 5);
    }

    private AgriculturalReservoirTile buildReservoir(WorldServer world, BlockPos center, int height, EnumFacing front) {
        clearReservoir(world, center, height);
        for (int y = 0; y < height; y++) {
            boolean cap = y == 0 || y == height - 1;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (cap || x != 0 || z != 0)
                    world.setBlockState(center.add(x, y, z), CropManager.RESERVOIR_CASING.getDefaultState(), 18);
            }
        }
        BlockPos at = center.offset(front).up();
        world.setBlockState(at, CropManager.AGRICULTURAL_RESERVOIR.getDefaultState()
                .withProperty(AgriculturalReservoirBlock.FACING, front), 18);
        AgriculturalReservoirTile reservoir = (AgriculturalReservoirTile) world.getTileEntity(at);
        reservoir.tryForm();
        return reservoir;
    }

    private static void clearReservoir(WorldServer world, BlockPos center, int height) {
        for (int y = 0; y < height; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            world.setBlockToAir(center.add(x, y, z));
    }
}
