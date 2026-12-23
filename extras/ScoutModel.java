// SPDX-License-Identifier: Apache-2.0
package org.halcyon.scout.extras;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Local k-nearest-neighbour model. The caller keeps separate examples for each game. */
final class ScoutModel {
    static final int MAX_SAMPLES = 24;
    static final int MIN_SAMPLES = 5;

    static final class Sample {
        final int percent;
        final int deciC;
        final int mode;

        Sample(int percent, int deciC, int mode) {
            this.percent = percent;
            this.deciC = deciC;
            this.mode = mode;
        }

        boolean valid() {
            return percent >= 0 && percent <= 100 && deciC >= -300 && deciC <= 750
                    && mode >= 1 && mode <= 3;
        }

        double distance(int p, int t) {
            double battery = (p - percent) / 20.0;
            double heat = (t - deciC) / 50.0;
            return battery * battery + heat * heat;
        }
    }

    static List<Sample> read(String stored) {
        List<Sample> list = new ArrayList<>();
        for (String row : stored.split(";")) {
            String[] f = row.split(",");
            if (f.length != 3) continue;
            try {
                Sample s = new Sample(Integer.parseInt(f[0]), Integer.parseInt(f[1]),
                        Integer.parseInt(f[2]));
                if (s.valid()) list.add(s);
            } catch (NumberFormatException ignored) {
                // A malformed entry cannot invalidate the remaining history.
            }
            if (list.size() == MAX_SAMPLES) break;
        }
        return list;
    }

    static String add(String stored, int p, int t, int mode) {
        Sample sample = new Sample(p, t, mode);
        if (!sample.valid()) return stored;
        List<Sample> history = read(stored);
        history.add(0, sample);
        StringBuilder out = new StringBuilder();
        for (Sample s : history.subList(0, Math.min(MAX_SAMPLES, history.size()))) {
            out.append(s.percent).append(',').append(s.deciC).append(',').append(s.mode).append(';');
        }
        return out.toString();
    }

    static int predict(String stored, int p, int t, int thermal, int[] modes) {
        if (!new Sample(p, t, 1).valid() || thermal < 0 || thermal >= 3) return 0;
        List<Sample> history = read(stored);
        if (history.size() < MIN_SAMPLES) return 0;
        history.sort(Comparator.comparingDouble(s -> s.distance(p, t)));
        int[] votes = new int[4];
        for (int i = 0; i < 5; ++i) {
            Sample s = history.get(i);
            if (s.distance(p, t) <= 2.25) votes[s.mode]++;
        }
        for (int mode : modes) {
            if (mode == 2 && (t >= 400 || p <= 20 || thermal >= 2)) continue;
            if (mode >= 1 && mode <= 3 && votes[mode] >= 3) return mode;
        }
        return 0;
    }

    static boolean validSchedule(int start, int target) {
        return start >= 0 && start < 86400 && target >= 0 && target < 86400
                && (target - start + 86400) % 86400 > 3600;
    }
}
