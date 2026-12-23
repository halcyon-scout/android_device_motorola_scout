// SPDX-License-Identifier: Apache-2.0
package org.halcyon.liquid;

import static org.halcyon.liquid.LiquidPolicy.*;

public final class LiquidPolicyTest {
    public static void main(String[] args) {
        assert sanitize(-1) == DEFAULT;
        assert sanitize(1 << 22) == DEFAULT;
        int on = DEFAULT | ENABLED;
        for (int part = 1; part <= SETTINGS; part <<= 1) {
            assert !shown(DEFAULT, part, true, false);
            assert shown(on, part, true, false);
            assert !shown(on, part, false, false);
            assert !shown(on, part, true, true);
            assert !shown(on ^ part, part, true, false);
            assert shown(on ^ part, part == QS ? CUTOUT : QS, true, false);
        }
        for (int shift : new int[]{PALETTE, OPACITY, BLUR}) {
            for (int i = 0; i < 4; i++) {
                int bits = select(on, shift, i);
                assert index(bits, shift) == i;
                assert (bits & ~(3 << shift)) == (on & ~(3 << shift));
                assert shown(bits, CLOCK, true, false);
            }
        }
        assert !full(DEFAULT, true, false, 0);
        assert full(on, true, false, 1);
        assert full(on | STILL, true, false, 0);
        assert !full(on | ECO, true, false, 0);
        assert !full(on, false, false, 0);
        assert !full(on, true, true, 0);
        for (int level : new int[]{-1, 2, 3, 4, 5, 6}) assert !full(on, true, false, level);
        assert blurPx(on, 2.8125f, true, true) == 45;
        assert blurPx(select(on, BLUR, 3), 4, true, true) == 64;
        assert blurPx(select(on, BLUR, 0), 3, true, true) == 0;
        assert blurPx(on, 3, false, true) == 0;
        assert blurPx(on, 3, true, false) == 0;
        assert opacity(on, true) == 70;
        assert opacity(on, false) >= 85;
        assert opacity(select(on, OPACITY, 3), true) == 90;
        System.out.println("PASS  Liquid surfaces, presets, owner, doze, GPU, thermal and blur limits");
    }
}
