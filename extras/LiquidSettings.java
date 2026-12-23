// SPDX-License-Identifier: Apache-2.0
package org.halcyon.scout.extras;

import static org.halcyon.liquid.LiquidPolicy.*;

import android.os.PowerManager;
import android.provider.Settings;
import android.view.WindowManager;

/** Only the owner panel writes the shared preference. Changes take effect without restarting apps. */
final class LiquidSettings {
    private static final int[] PARTS = {
            QS, NOTIFICATION, VOLUME, CLOCK, POWER, CUTOUT, LAUNCHER, SETTINGS
    };
    private static final String[] NAMES = {
            "Quick Settings", "Notifications", "Volume panel", "Lock screen clock",
            "Power menu", "Cutout alerts", "Nest dock and folders", "Settings and Scout Extras"
    };

    private static int read(ScoutActivity a) {
        return sanitize(Settings.Secure.getInt(a.getContentResolver(), KEY, DEFAULT));
    }

    private static void write(ScoutActivity a, int value) {
        if (!Settings.Secure.putInt(a.getContentResolver(), KEY, sanitize(value))) {
            a.message("Could not save Halcyon Liquid");
        }
        a.refreshLiquid();
    }

    private static void toggle(ScoutActivity a, int bits, int flag, String title) {
        a.row(title, (bits & flag) != 0 ? "On" : "Off", () -> write(a, read(a) ^ flag));
    }

    private static void choice(ScoutActivity a, int bits, int shift, String title, String[] options) {
        int selected = index(bits, shift);
        a.row(title, options[selected], () -> a.choose(title, options, selected,
                next -> write(a, select(read(a), shift, next))));
    }

    static void render(ScoutActivity a) {
        int bits = read(a);
        toggle(a, bits, ENABLED, "Use Halcyon Liquid");
        if ((bits & ENABLED) == 0) {
            a.note("Turn on the glass finish to customise eight areas. Turning it off keeps "
                    + "your choices and restores the standard appearance.");
        } else {
            boolean profile = a.getPackageManager().hasSystemFeature(FEATURE);
            PowerManager power = a.getSystemService(PowerManager.class);
            boolean saving = power.isPowerSaveMode();
            int heat = power.getCurrentThermalStatus();
            boolean rich = full(bits, profile, saving, heat);
            boolean blur = a.getSystemService(WindowManager.class).isCrossWindowBlurEnabled();
            int radius = blurPx(bits, a.getResources().getDisplayMetrics().density, rich, blur);
            String state = !profile ? "Lightweight glass  ·  Display profile unavailable"
                    : saving ? "Lightweight glass  ·  Battery Saver"
                    : heat >= 2 ? "Lightweight glass  ·  Thermal protection"
                    : !rich ? "Lightweight glass" : "Liquid glass  ·  "
                    + (radius == 0 ? "Window blur off" : "Window blur up to " + radius + " px");
            a.row("Current effects", state + "\nTap to refresh", a::refreshLiquid);
            choice(a, bits, PALETTE, "Glass tint",
                    new String[]{"Wallpaper accent", "Ice", "Midnight", "Sea glass"});
            choice(a, bits, OPACITY, "Glass opacity",
                    new String[]{"60%", "70%", "80%", "90%"});
            choice(a, bits, BLUR, "Window blur",
                    new String[]{"Off", "Soft", "Medium", "Strong"});
            toggle(a, bits, STILL, "Disable animated reflections");
            toggle(a, bits, ECO, "Always use lightweight glass");
            a.note("Battery Saver and thermal pressure pause reflections and additional blur. "
                    + "Window blur needs display support. Text and alerts keep a minimum contrast.");
            for (int i = 0; i < PARTS.length; i++) toggle(a, bits, PARTS[i], NAMES[i]);
            a.note("Cutout alerts have a separate switch on the home page. The clock effect "
                    + "stops during doze. These controls change appearance only.");
        }
        a.row("Reset appearance", "Turn off Liquid and restore its defaults",
                () -> a.confirm("Reset Halcyon Liquid?", "This leaves other Scout settings alone.",
                        () -> write(a, DEFAULT)));
    }
}
