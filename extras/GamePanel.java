// SPDX-License-Identifier: Apache-2.0
package org.halcyon.scout.extras;

import android.app.AutomaticZenRule;
import android.app.GameManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.Condition;
import java.util.ArrayList;
import java.util.List;

/** User-selected profiles only. Never changes game mode in the background. */
final class GamePanel {
    private static String name(int mode) {
        switch (mode) {
            case GameManager.GAME_MODE_STANDARD: return "Standard";
            case GameManager.GAME_MODE_PERFORMANCE: return "Performance";
            case GameManager.GAME_MODE_BATTERY: return "Battery";
            case GameManager.GAME_MODE_CUSTOM: return "Custom";
            default: return "Unavailable";
        }
    }

    static void render(ScoutActivity a) {
        SharedPreferences prefs = a.getSharedPreferences("games", Context.MODE_PRIVATE);
        String pkg = prefs.getString("selected", "");
        boolean learn = prefs.getBoolean("learn", false);
        ApplicationInfo chosen = null;
        for (ApplicationInfo app : a.apps(true)) {
            if (app.packageName.equals(pkg)) chosen = app;
        }
        a.row("Choose a game", chosen == null ? "Select an installed game"
                : chosen.loadLabel(a.getPackageManager()).toString(),
                () -> a.pickApp(true, selected -> {
                    prefs.edit().putString("selected", selected).apply();
                    a.show(ScoutActivity.GAMES);
                }));
        if (chosen != null) {
            a.row("Launch game", pkg, () -> {
                Intent launch = a.getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) a.startActivity(launch);
                else a.message("This game is no longer available");
            });
            a.runSafely(() -> profiles(a, prefs, pkg, learn));
        }
        a.runSafely(() -> focus(a, prefs));
        a.row("Learn my profiles", learn ? "On  ·  Tap to turn off and erase history"
                : "Off  ·  Suggestions stay on this phone", () -> {
            if (learn) {
                a.confirm("Erase all examples?", "This also disables suggestions.", () -> {
                    SharedPreferences.Editor edit = prefs.edit().putBoolean("learn", false);
                    for (String key : prefs.getAll().keySet()) {
                        if (key.startsWith("model.")) edit.remove(key);
                    }
                    edit.apply();
                    a.show(ScoutActivity.GAMES);
                });
            } else {
                a.confirm("Enable offline learning?", "Keep the last 24 confirmed choices per game "
                        + "with battery percentage and temperature. Suggestions never apply automatically.",
                        () -> {
                            prefs.edit().putBoolean("learn", true).apply();
                            a.show(ScoutActivity.GAMES);
                        });
            }
        });
        a.note("Android decides which profiles the game supports. Focus stays active until you turn "
                + "it off here or in system Modes. System thermal limits always apply.");
    }

    private static void profiles(ScoutActivity a, SharedPreferences prefs, String pkg, boolean learn) {
        GameManager gm = a.getSystemService(GameManager.class);
        int[] modes = gm == null ? null : gm.getAvailableGameModes(pkg);
        List<Integer> available = new ArrayList<>();
        if (modes != null) for (int mode : modes) {
            if (mode >= 1 && mode <= 3 && !available.contains(mode)) available.add(mode);
        }
        if (available.isEmpty()) {
            a.note("No supported Android game profiles for this game.");
            return;
        }
        int current = gm.getGameMode(pkg);
        String key = "model." + pkg;
        String history = prefs.getString(key, "");
        int heat = a.getSystemService(PowerManager.class).getCurrentThermalStatus();
        int recommendation = learn ? ScoutModel.predict(history, a.level, a.deciC, heat, modes) : 0;
        String[] labels = new String[available.size()];
        for (int i = 0; i < labels.length; ++i) {
            int mode = available.get(i);
            labels[i] = name(mode) + (mode == recommendation ? "  ·  Suggested" : "");
        }
        a.row("Android game profile", name(current), () -> a.choose("Game profile", labels,
                available.indexOf(current), i -> {
                    int next = available.get(i);
                    gm.setGameMode(pkg, next);
                    if (gm.getGameMode(pkg) != next) {
                        a.message("Android did not confirm the selected mode");
                    } else if (prefs.getBoolean("learn", false)) {
                        prefs.edit().putString(key, ScoutModel.add(history, a.level, a.deciC, next)).apply();
                    }
                    a.show(ScoutActivity.GAMES);
                }));
        if (learn) {
            int count = ScoutModel.read(history).size();
            a.note(recommendation != 0 ? "Suggested from similar battery and temperature readings  ·  "
                    + name(recommendation) : count < ScoutModel.MIN_SAMPLES
                    ? "Learning  ·  " + count + " of 5 choices saved for this game"
                    : "No clear suggestion for these conditions.");
        }
    }

    private static void focus(ScoutActivity a, SharedPreferences prefs) {
        NotificationManager nm = a.getSystemService(NotificationManager.class);
        if (!nm.isNotificationPolicyAccessGranted()) {
            a.row("Game focus", "Allow Do Not Disturb access to use a separate priority-only mode",
                    () -> a.open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        Uri uri = new Uri.Builder().scheme("condition").authority(a.getPackageName()).appendPath("game").build();
        String saved = prefs.getString("focus", null);
        if (saved == null || nm.getAutomaticZenRule(saved) == null) {
            saved = null;
            for (java.util.Map.Entry<String, AutomaticZenRule> entry : nm.getAutomaticZenRules().entrySet()) {
                if (uri.equals(entry.getValue().getConditionId())) {
                    saved = entry.getKey();
                    break;
                }
            }
        }
        String id = saved;
        AutomaticZenRule existing = id == null ? null : nm.getAutomaticZenRule(id);
        if (existing != null && (!existing.isEnabled() || !uri.equals(existing.getConditionId()))) {
            a.row("Game focus", "Review the disabled or modified mode in system settings",
                    () -> a.open(Settings.ACTION_ZEN_MODE_SETTINGS));
            return;
        }
        boolean active = id != null && nm.getAutomaticZenRuleState(id) == Condition.STATE_TRUE;
        a.row("Game focus", active ? "On  ·  Tap to stop" : "Off  ·  Tap for priority notifications only",
                () -> {
                    String rule = id;
                    String title = a.getString(R.string.quiet_title);
                    if (rule == null) {
                        rule = nm.addAutomaticZenRule(new AutomaticZenRule.Builder(title, uri)
                                .setConfigurationActivity(new ComponentName(a, ScoutActivity.class))
                                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                                .setEnabled(true).build());
                        if (rule == null) {
                            a.message("System could not create Game focus");
                            return;
                        }
                        prefs.edit().putString("focus", rule).apply();
                    }
                    nm.setAutomaticZenRuleState(rule, new Condition(uri, title,
                            active ? Condition.STATE_FALSE : Condition.STATE_TRUE));
                    a.show(ScoutActivity.GAMES);
                });
    }
}
