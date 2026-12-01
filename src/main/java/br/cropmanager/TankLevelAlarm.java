package br.cropmanager;

import net.minecraft.nbt.NBTTagCompound;

/** The persistent binary level alarm, independent of proportional comparator and valve settings. */
final class TankLevelAlarm {
    static final int OFF = 0;
    static final int LOW = 1;
    static final int HIGH = 2;
    static final int CYCLE_MODE = 50;
    static final int SET_LOW = 100;
    static final int SET_HIGH = 201;

    private static final int DEFAULT_LOW = 20;
    private static final int DEFAULT_HIGH = 40;
    private int mode;
    private int low = DEFAULT_LOW;
    private int high = DEFAULT_HIGH;
    private boolean active;

    int mode() { return mode; }
    int low() { return low; }
    int high() { return high; }
    boolean active() { return active; }

    boolean update(long amount, long capacity) {
        boolean previous = active;
        if (mode == OFF || capacity <= 0) {
            active = false;
        } else {
            long scaledAmount = Math.max(0, Math.min(amount, capacity)) * 100L;
            if (scaledAmount <= capacity * low) active = mode == LOW;
            else if (scaledAmount >= capacity * high) active = mode == HIGH;
        }
        return active != previous;
    }

    boolean control(int action) {
        if (action == CYCLE_MODE) {
            mode = (mode + 1) % 3;
            active = false;
            return true;
        }
        if (action >= SET_LOW && action < SET_LOW + high) {
            low = action - SET_LOW;
            return true;
        }
        if (action > SET_HIGH + low && action <= SET_HIGH + 100) {
            high = action - SET_HIGH;
            return true;
        }
        return false;
    }

    void write(NBTTagCompound tag) {
        tag.setInteger("LevelAlarmMode", mode);
        tag.setInteger("LevelAlarmLow", low);
        tag.setInteger("LevelAlarmHigh", high);
        tag.setBoolean("LevelAlarmActive", active);
    }

    void read(NBTTagCompound tag) {
        int savedMode = tag.getInteger("LevelAlarmMode");
        mode = savedMode >= LOW && savedMode <= HIGH ? savedMode : OFF;
        int savedLow = tag.getInteger("LevelAlarmLow");
        int savedHigh = tag.getInteger("LevelAlarmHigh");
        boolean valid = tag.hasKey("LevelAlarmLow", 3) && tag.hasKey("LevelAlarmHigh", 3)
                && savedLow >= 0 && savedHigh <= 100 && savedLow < savedHigh;
        low = valid ? savedLow : DEFAULT_LOW;
        high = valid ? savedHigh : DEFAULT_HIGH;
        active = valid && mode != OFF && tag.getBoolean("LevelAlarmActive");
    }
}
