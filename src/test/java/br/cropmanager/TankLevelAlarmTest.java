package br.cropmanager;

import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;

import static org.junit.Assert.*;

/** Archetype B world rule and persistence for the tank controller output. */
public final class TankLevelAlarmTest {
    @Test
    public void lowAlarmUsesInclusiveLimitsAndKeepsItsStateInsideTheBand() {
        TankLevelAlarm alarm = new TankLevelAlarm();
        assertEquals(0, alarm.mode());
        assertFalse(alarm.update(0, 1000));
        assertFalse(alarm.active());
        assertTrue(alarm.control(50));
        assertFalse(alarm.update(201, 1000));
        assertTrue(alarm.update(200, 1000));
        assertTrue(alarm.active());
        assertFalse(alarm.update(399, 1000));
        assertTrue(alarm.active());
        assertTrue(alarm.update(400, 1000));
        assertFalse(alarm.active());
    }

    @Test
    public void highAlarmUsesOppositeLimitsAndDisabledClearsOutput() {
        TankLevelAlarm alarm = new TankLevelAlarm();
        assertTrue(alarm.control(50));
        assertTrue(alarm.control(50));
        assertFalse(alarm.update(399, 1000));
        assertTrue(alarm.update(400, 1000));
        assertTrue(alarm.active());
        assertFalse(alarm.update(201, 1000));
        assertTrue(alarm.active());
        assertTrue(alarm.update(200, 1000));
        assertFalse(alarm.active());
        alarm.update(1000, 1000);
        assertTrue(alarm.control(50));
        alarm.update(1000, 1000);
        assertFalse(alarm.active());
    }

    @Test
    public void settingsAndLatchedStateSurviveReloadInsideTheBand() {
        TankLevelAlarm alarm = new TankLevelAlarm();
        assertTrue(alarm.control(50));
        assertTrue(alarm.control(125));
        assertTrue(alarm.control(261));
        assertTrue(alarm.update(250, 1000));
        NBTTagCompound saved = new NBTTagCompound();
        alarm.write(saved);
        TankLevelAlarm restored = new TankLevelAlarm();
        restored.read(saved);
        assertEquals(alarm.mode(), restored.mode());
        assertEquals(25, restored.low());
        assertEquals(60, restored.high());
        assertTrue(restored.active());
        assertFalse(restored.update(500, 1000));
        assertTrue(restored.active());
    }

    @Test
    public void legacyAndCorruptDataStaySafe() {
        TankLevelAlarm alarm = new TankLevelAlarm();
        alarm.read(new NBTTagCompound());
        assertEquals(0, alarm.mode());
        assertEquals(20, alarm.low());
        assertEquals(40, alarm.high());
        assertFalse(alarm.active());
        assertFalse(alarm.control(140));
        assertFalse(alarm.control(221));
        assertEquals(20, alarm.low());
        assertEquals(40, alarm.high());

        NBTTagCompound corrupt = new NBTTagCompound();
        corrupt.setInteger("LevelAlarmMode", Integer.MAX_VALUE);
        corrupt.setInteger("LevelAlarmLow", Integer.MAX_VALUE);
        corrupt.setInteger("LevelAlarmHigh", Integer.MIN_VALUE);
        corrupt.setBoolean("LevelAlarmActive", true);
        alarm.read(corrupt);
        assertEquals(0, alarm.mode());
        assertTrue(alarm.low() >= 0 && alarm.low() < alarm.high() && alarm.high() <= 100);
        assertFalse(alarm.active());
        assertFalse(alarm.update(0, 0));
    }
}
