// SPDX-License-Identifier: Apache-2.0
package com.android.systemui.statusbar;

public final class ExtrasPolicyTest {
    public static void main(String[] args) {
        assert "25°C".equals(ScoutPolicy.temperature("Now 25 °C in town"));
        assert "-8°F".equals(ScoutPolicy.temperature("-8°f"));
        assert ScoutPolicy.temperature("password 123456") == null;
        assert ScoutPolicy.temperature("999°C") == null;
        assert ScoutPolicy.temperature("99.1°C") == null;
        assert ScoutPolicy.temperature(null) == null;
        assert ScoutPolicy.canShow(true, true, false, false, false, 3);
        assert !ScoutPolicy.canShow(false, true, false, false, false, 3);
        assert !ScoutPolicy.canShow(true, false, false, false, false, 3);
        assert !ScoutPolicy.canShow(true, true, true, false, false, 3);
        assert !ScoutPolicy.canShow(true, true, false, true, false, 3);
        assert !ScoutPolicy.canShow(true, true, false, false, true, 3);
        for (int i : new int[]{0, 1, 2, 4, 5}) {
            assert !ScoutPolicy.canShow(true, true, false, false, false, i);
        }
        ScoutPolicy.Wave w = new ScoutPolicy.Wave();
        // Initial covered reading followed by uncovering a pocket.
        assert !w.sample(0, true);
        assert !w.sample(5000, false);
        assert !w.sample(5150, true);
        assert !w.sample(5370, false);
        assert !w.sample(5610, true);
        assert w.sample(5740, false);
        for (int t = 5800; t < 8000; t += 120) assert !w.sample(t, (t / 120) % 2 == 0);
        w.reset();
        assert !w.sample(10000, false);
        assert !w.sample(10200, true);
        assert !w.sample(11600, false);
        assert !w.sample(11700, true);
        assert !w.sample(11800, false);
        assert !w.sample(14000, true);
        assert !w.sample(14100, false);
        w.reset();
        assert !w.sample(14250, true);
        assert !w.sample(14400, false);
        System.out.println("PASS  notification filters, temperature parsing and wave timing");
    }
}
