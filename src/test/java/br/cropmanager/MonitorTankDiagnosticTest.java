package br.cropmanager;

import java.lang.reflect.Field;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Archetype B diagnostic output and persistence of the Monitor's tank link. */
public final class MonitorTankDiagnosticTest {
    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
        if (TileEntity.getKey(MonitorTile.class) == null) {
            TileEntity.register("cropmanager:agricultural_monitor", MonitorTile.class);
        }
    }

    private static final class Setup {
        final World world = mock(World.class);
        final MonitorTile monitor = new MonitorTile();
        final BlockPos position = new BlockPos(0, 64, 0);
        final BlockPos tankPos = position.east(10);
        final EntityPlayer player = mock(EntityPlayer.class);
        long time = 100;

        Setup() throws ReflectiveOperationException {
            monitor.recalculateWirelessEu();
            Field provider = World.class.getDeclaredField("provider");
            provider.setAccessible(true);
            provider.set(world, new WorldProviderSurface());
            Field added = ic2.api.energy.prefab.BasicSink.class.getSuperclass().getDeclaredField("addedToEnet");
            added.setAccessible(true);
            added.setBoolean(monitor.energy, true);
            when(world.getBlockState(any(BlockPos.class))).thenReturn(Blocks.AIR.getDefaultState());
            when(world.isBlockLoaded(position, false)).thenReturn(true);
            when(world.isBlockLoaded(tankPos, false)).thenReturn(true);
            when(world.getTotalWorldTime()).thenAnswer(call -> time);
            when(world.getTileEntity(position)).thenReturn(monitor);
            monitor.setWorld(world);
            monitor.setPos(position);
            player.world = world;
            when(player.getDistanceSq(position)).thenReturn(4.0);
        }
    }

    @Test
    public void readsAllThreeControllersAndMirrorsTheirAlarmStateWithoutConsumingEu() throws Exception {
        Setup s = new Setup();
        AgriculturalReservoirTile reservoir = new AgriculturalReservoirTile();
        IndustrialTankTile industrial = new IndustrialTankTile();
        FuelTankTile fuel = new FuelTankTile();
        reservoir.formed = industrial.formed = fuel.formed = true;
        TileEntity[] tanks = { reservoir, industrial, fuel };
        TankLevelAlarm[] alarms = { reservoir.levelAlarm(), industrial.levelAlarm(), fuel.levelAlarm() };
        for (int i = 0; i < tanks.length; i++) {
            when(s.world.getTileEntity(s.tankPos)).thenReturn(tanks[i]);
            TankLevelAlarm alarm = alarms[i];
            alarm.control(TankLevelAlarm.CYCLE_MODE);
            alarm.update(0, 100);
            s.monitor.link(s.tankPos, 0);
            assertEquals("connected", s.monitor.connection);
            assertEquals("tank", s.monitor.snapshot.getString("Target"));
            assertEquals("monitor_tank_low", s.monitor.snapshot.getString("State"));
            assertEquals(15, s.monitor.signal);
            assertEquals(0, s.monitor.snapshot.getInteger("LevelPercent"));
            assertEquals(20, s.monitor.snapshot.getInteger("LevelAlarmLow"));
            assertEquals(40, s.monitor.snapshot.getInteger("LevelAlarmHigh"));
        }
        int amount = fuel.tank.getCapacity() * 2 / 5;
        fuel.tank.fill(new FluidStack(FluidRegistry.WATER, amount), true);
        fuel.levelAlarm().update(amount, fuel.tank.getCapacity());
        s.monitor.refresh();
        assertEquals("monitor_tank_normal", s.monitor.snapshot.getString("State"));
        assertEquals(40, s.monitor.snapshot.getInteger("LevelPercent"));
        assertEquals(0, s.monitor.signal);
        assertTrue(s.monitor.control(146, s.player));
        assertEquals(2, s.monitor.outputMode);
        assertEquals(15, s.monitor.signal);
        fuel.levelAlarm().control(TankLevelAlarm.CYCLE_MODE);
        fuel.levelAlarm().update(amount, fuel.tank.getCapacity());
        s.monitor.refresh();
        assertEquals("monitor_tank_high", s.monitor.snapshot.getString("State"));
        assertEquals(0, s.monitor.signal);
        fuel.levelAlarm().control(TankLevelAlarm.CYCLE_MODE);
        s.monitor.refresh();
        assertEquals("monitor_tank_off", s.monitor.snapshot.getString("State"));
        assertEquals(0.0, s.monitor.energy.getEnergyStored(), 0.0);
        NBTTagCompound copy = s.monitor.guiState();
        MonitorTile client = new MonitorTile();
        client.acceptGuiState(copy);
        assertEquals(s.monitor.snapshot, client.snapshot);
        assertEquals(s.monitor.connection, client.connection);
    }

    @Test
    public void unavailableTargetRetainsActiveSignalForExactlyTwentyTicksWithoutReadingChunk() throws Exception {
        Setup s = new Setup();
        FuelTankTile tank = new FuelTankTile();
        tank.formed = true;
        tank.levelAlarm().control(TankLevelAlarm.CYCLE_MODE);
        tank.levelAlarm().update(0, tank.tank.getCapacity());
        when(s.world.getTileEntity(s.tankPos)).thenReturn(tank);
        s.monitor.link(s.tankPos, 0);
        assertEquals(15, s.monitor.signal);
        when(s.world.isBlockLoaded(s.tankPos, false)).thenReturn(false);
        clearInvocations(s.world);
        s.monitor.refresh();
        assertEquals("unloaded", s.monitor.connection);
        assertEquals("monitor_tank_unavailable", s.monitor.snapshot.getString("State"));
        s.time += 19;
        s.monitor.update();
        assertEquals(15, s.monitor.signal);
        s.time++;
        s.monitor.update();
        assertEquals(0, s.monitor.signal);
        verify(s.world, never()).getTileEntity(s.tankPos);
        when(s.world.isBlockLoaded(s.tankPos, false)).thenReturn(true);
        s.monitor.refresh();
        assertEquals(15, s.monitor.signal);
    }

    @Test
    public void persistsTankLinkTypeAndNeverReadsOutOfRangeTargets() throws Exception {
        Setup s = new Setup();
        BlockPos far = s.position.east(s.monitor.connectionRange() + 1);
        s.monitor.link(far, 0, true);
        assertEquals("distance", s.monitor.connection);
        assertEquals("tank", s.monitor.snapshot.getString("Target"));
        assertEquals(0, s.monitor.signal);
        verify(s.world, never()).getTileEntity(far);

        NBTTagCompound saved = s.monitor.writeToNBT(new NBTTagCompound());
        assertTrue(saved.getBoolean("LinkedTank"));
        MonitorTile restored = new MonitorTile();
        restored.setWorld(s.world);
        restored.setPos(s.position);
        restored.readFromNBT(saved);
        restored.refresh();
        assertEquals("distance", restored.connection);
        assertEquals("monitor_tank_unavailable", restored.snapshot.getString("State"));
        assertEquals(s.monitor.targetCoordinates(), restored.targetCoordinates());
        assertEquals(0, restored.signal);
    }

    @Test
    public void manualTestPulseStillOverridesDisabledOutputUntilItsDeadline() throws Exception {
        Setup s = new Setup();
        assertTrue(s.monitor.control(146, s.player));
        assertTrue(s.monitor.control(146, s.player));
        assertEquals(0, s.monitor.outputMode);
        assertTrue(s.monitor.control(147, s.player));
        assertEquals(15, s.monitor.signal);
        s.time += ManagerConfig.monitorTestSignalTicks - 1;
        s.monitor.update();
        assertEquals(15, s.monitor.signal);
        s.time++;
        s.monitor.update();
        assertEquals(0, s.monitor.signal);
    }
}
