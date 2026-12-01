package br.cropmanager;

import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class TankLevelAlarmGui {
    static final int HEIGHT = 34;
    private static final int BUTTON_Y = 16;
    private static final int BUTTON_HEIGHT = 13;
    private static final String[] MODE_KEYS = {"off", "low", "high"};

    private final TankLevelAlarm alarm;
    private final boolean combined;

    TankLevelAlarmGui(TankLevelAlarm alarm, boolean combined) {
        this.alarm = alarm;
        this.combined = combined;
    }

    void draw(FontRenderer font, int left, int top, int mouseX, int mouseY) {
        FarmGuiStyle.panel(left, top, 176, HEIGHT);
        FarmGuiStyle.title(font, tr(combined ? "combined" : "title"), left + 7, top + 5, 138);
        font.drawString(alarm.active() ? "15" : "0", left + 154, top + 5,
                alarm.active() ? FarmGuiStyle.warningInk() : FarmGuiStyle.mutedInk());
        button(font, tr(MODE_KEYS[alarm.mode()]), left + 7, top + BUTTON_Y, 56,
                true, mouseX, mouseY);
        drawThreshold(font, left + 68, top + BUTTON_Y, alarm.low(), 0, alarm.high() - 1, mouseX, mouseY);
        drawThreshold(font, left + 119, top + BUTTON_Y, alarm.high(), alarm.low() + 1, 100, mouseX, mouseY);
    }

    boolean click(int x, int y, int button, IntConsumer send) {
        if (x < 0 || x >= 176 || y < 0 || y >= HEIGHT) return false;
        if (button != 0 || y < BUTTON_Y || y >= BUTTON_Y + BUTTON_HEIGHT) return true;
        if (x >= 7 && x < 63) send.accept(TankLevelAlarm.CYCLE_MODE);
        else if (x >= 68 && x < 78 && alarm.low() > 0) send.accept(TankLevelAlarm.SET_LOW + alarm.low() - 1);
        else if (x >= 107 && x < 117 && alarm.low() < alarm.high() - 1) send.accept(TankLevelAlarm.SET_LOW + alarm.low() + 1);
        else if (x >= 119 && x < 129 && alarm.high() > alarm.low() + 1) send.accept(TankLevelAlarm.SET_HIGH + alarm.high() - 1);
        else if (x >= 158 && x < 168 && alarm.high() < 100) send.accept(TankLevelAlarm.SET_HIGH + alarm.high() + 1);
        return true;
    }

    void tooltip(List<String> tip, int x, int y) {
        if (x < 0 || x >= 176 || y < 0 || y >= HEIGHT) return;
        if (combined) tip.add(tr("combined_hint"));
        tip.add(tr("front_hint"));
        if (y < BUTTON_Y || x < 63) tip.add(tr("mode_hint"));
        else if (x >= 68 && x < 117) tip.add(tr("lower_hint"));
        else if (x >= 119 && x < 168) tip.add(tr("upper_hint"));
    }

    private static void drawThreshold(FontRenderer font, int x, int y, int value, int min, int max,
            int mouseX, int mouseY) {
        button(font, "-", x, y, 10, value > min, mouseX, mouseY);
        String label = value + "%";
        font.drawString(label, x + (49 - font.getStringWidth(label)) / 2, y + 3, FarmGuiStyle.ink());
        button(font, "+", x + 39, y, 10, value < max, mouseX, mouseY);
    }

    private static void button(FontRenderer font, String label, int x, int y, int width,
            boolean enabled, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + BUTTON_HEIGHT;
        FarmGuiStyle.button(x, y, width, BUTTON_HEIGHT, enabled, false, hover);
        font.drawString(label, x + (width - font.getStringWidth(label)) / 2,
                y + 3, FarmGuiStyle.buttonInk(enabled, hover));
    }

    private static String tr(String key) {
        return ManagerGui.tr("tank_level_alarm_" + key);
    }
}
