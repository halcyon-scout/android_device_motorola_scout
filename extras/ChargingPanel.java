// SPDX-License-Identifier: Apache-2.0
package org.halcyon.scout.extras;

import android.app.TimePickerDialog;
import com.android.internal.lineage.health.HealthInterface;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Use the ROM controller so Settings, the charging HAL and the schedule have one owner. */
final class ChargingPanel {
    private static final String[] MODES = {"Off", "Next alarm", "Schedule", "Fixed limit"};

    static void render(ScoutActivity a) {
        HealthInterface health = HealthInterface.getInstance(a);
        if (!health.isChargingControlSupported()) {
            a.note("The Scout charging controller is unavailable. No charge setting was changed.");
            a.row("Check again", "", () -> a.show(ScoutActivity.CHARGE));
            return;
        }
        int oldMode = health.getMode();
        int mode = health.getEnabled() && oldMode > 0 && oldMode < MODES.length ? oldMode : 0;
        int current = health.getLimit();
        int limit = current >= 70 && current < 100 ? current : 80;
        int start = health.getStartTime();
        int finish = health.getTargetTime();
        a.row("Charging mode", MODES[mode], () -> a.choose("Charging mode", MODES, mode, pick -> {
            if (pick == HealthInterface.MODE_MANUAL) {
                schedule(a, health, limit, start, finish);
            } else {
                apply(a, health, pick, limit, start, finish);
            }
        }));
        a.row("Hold at", limit + "%" + (mode == 0 ? "  ·  stored preference" : ""),
                () -> {
                    String[] levels = new String[30];
                    for (int i = 0; i < levels.length; i++) levels[i] = (70 + i) + "%";
                    a.choose("Charge limit", levels, limit - 70, i -> {
                        if (!health.setLimit(70 + i) || health.getLimit() != 70 + i) {
                            a.message("The controller could not save this limit");
                        }
                        a.show(ScoutActivity.CHARGE);
                    });
                });
        a.row("Set a daily schedule", clock(start) + "  →  " + clock(finish),
                () -> schedule(a, health, limit, start, finish));
        a.note("Fixed limit holds at the selected level. A schedule allows a full top-up in the "
                + "last hour. Next alarm uses a nine-hour window before your alarm and needs an "
                + "upcoming alarm. The system controls charging at all times.");
    }

    private static String clock(int seconds) {
        if (seconds < 0 || seconds >= 86400) return "—";
        return String.format(Locale.getDefault(), "%02d:%02d", seconds / 3600, seconds / 60 % 60);
    }

    private static void pick(ScoutActivity a, String title, int time, IntConsumer action) {
        TimePickerDialog picker = new TimePickerDialog(a,
                (v, h, m) -> a.runSafely(() -> action.accept(h * 3600 + m * 60)),
                time / 3600, time / 60 % 60, true);
        picker.setTitle(title);
        picker.show();
    }

    private static void schedule(ScoutActivity a, HealthInterface health, int limit, int start, int end) {
        int first = start >= 0 && start < 86400 ? start : 22 * 3600;
        int last = end >= 0 && end < 86400 ? end : 7 * 3600;
        pick(a, "Start holding", first, from -> pick(a, "Finish charging", last, to -> {
            if (!ScoutModel.validSchedule(from, to)) {
                a.message("Select a window longer than one hour");
                return;
            }
            a.confirm("Enable daily charging?", "Hold at " + limit + "% from " + clock(from)
                    + " until the final hour before " + clock(to) + ".",
                    () -> apply(a, health, HealthInterface.MODE_MANUAL, limit, from, to));
        }));
    }

    private static void apply(ScoutActivity a, HealthInterface h, int mode, int limit, int from, int to) {
        boolean enabled = h.getEnabled();
        int previous = h.getMode(), oldLimit = h.getLimit();
        int start = h.getStartTime(), target = h.getTargetTime();
        boolean ok = false;
        try {
            if (mode == 0) {
                ok = h.setEnabled(false) && !h.getEnabled();
            } else {
                boolean manual = mode == HealthInterface.MODE_MANUAL;
                ok = (!enabled || h.setEnabled(false))
                        && h.setLimit(limit)
                        && (!manual || (h.setStartTime(from) && h.setTargetTime(to)))
                        && h.setMode(mode) && h.setEnabled(true)
                        && h.getEnabled() && h.getMode() == mode && h.getLimit() == limit
                        && (!manual || (h.getStartTime() == from && h.getTargetTime() == to));
            }
        } finally {
            if (!ok && mode != 0) {
                // Attempt to restore every old value even after a partial failure.
                h.setEnabled(false);
                h.setLimit(oldLimit);
                h.setStartTime(start);
                h.setTargetTime(target);
                if (previous > 0) h.setMode(previous);
                h.setEnabled(enabled);
            }
        }
        if (!ok) a.message("The controller rejected the change. Review the system charging settings.");
        a.show(ScoutActivity.CHARGE);
    }
}
