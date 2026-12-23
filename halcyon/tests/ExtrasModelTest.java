// SPDX-License-Identifier: Apache-2.0
package org.halcyon.scout.extras;

public final class ExtrasModelTest {
    public static void main(String[] args) {
        assert ScoutModel.validSchedule(22 * 3600, 6 * 3600);
        assert ScoutModel.validSchedule(0, 8 * 3600);
        assert !ScoutModel.validSchedule(23 * 3600, 0);
        assert !ScoutModel.validSchedule(0, 0);
        assert !ScoutModel.validSchedule(-1, 10000);
        assert !ScoutModel.validSchedule(0, 86400);
        int[] all = {1, 2, 3};
        String samples = "";
        assert ScoutModel.add("", -1, 340, 2).isEmpty();
        assert ScoutModel.add("", 90, Integer.MIN_VALUE, 2).isEmpty();
        assert ScoutModel.read("bad,70,2;60,500,7;").isEmpty();
        for (int i = 0; i < 5; i++) {
            assert ScoutModel.predict(samples, 75, 331, 0, all) == 0;
            samples = ScoutModel.add(samples, 75 + i, 330 + i, 2);
        }
        assert ScoutModel.predict(samples, 75, 331, 0, all) == 2;
        assert ScoutModel.predict(samples, 75, 331, 0, new int[]{1, 3}) == 0;
        assert ScoutModel.predict(samples, 75, 331, 2, all) == 0;
        assert ScoutModel.predict(samples, 75, 400, 0, all) == 0;
        assert ScoutModel.predict(samples, 10, 331, 0, all) == 0;
        for (int i = 0; i < 5; i++) samples = ScoutModel.add(samples, 18, 310, 3);
        assert ScoutModel.predict(samples, 18, 310, 0, all) == 3;
        assert ScoutModel.predict(samples, 18, 310, 3, all) == 0;
        assert ScoutModel.predict(samples, 75, 335, 0, all) == 2;
        for (int i = 0; i < 30; i++) samples = ScoutModel.add(samples, 45, 320, 1);
        assert ScoutModel.read(samples).size() == 24;
        assert ScoutModel.predict(samples, 45, 320, 0, all) == 1;
        assert ScoutModel.predict(samples, 90, 330, 0, all) == 0;
        System.out.println("PASS  charging windows, history limits, nearest neighbours and thermal checks");
    }
}
