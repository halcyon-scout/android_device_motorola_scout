// SPDX-License-Identifier: Apache-2.0
package org.halcyon.scout.extras;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class ScoutActivity extends Activity {
    static final int HOME = 0, ALERTS = 1, CHARGE = 2, GAMES = 3, WAVE = 4, PRIVACY = 5, AOD = 6, LIQUID = 7;
    static final int INK = 0xff101619, CARD = 0xff1d272c, TEXT = 0xfff3f6f7, SUB = 0xffb8c6cc;
    static final int MINT = 0xff81e6cf, GOLD = 0xffffd296;
    static final String PREFIX = "scout_extras_";
    private static final String[] TITLES = {"Scout Extras", "Cutout alerts", "Smart charging",
            "Game Space", "Gesture hub", "Privacy guard", "Smart AOD", "Halcyon Liquid"};
    private static final String[] DESCRIPTIONS = {"", "A brief alert around the camera",
            "Charge limits and overnight schedules", "Profiles, focus and offline suggestions",
            "Wave twice for a shortcut", "Recent sensor and clipboard access",
            "Second clock, temperature and music", "Glass, colour, blur and motion"};
    private static final String[] CLOCKS = {"Off", "24-hour", "12-hour", "Spaced digits"};
    private static final String[] WAVES = {"Off", "Open notifications", "Open Quick Settings",
            "Show battery percentage"};
    private final OnBackInvokedCallback back = () -> show(HOME);
    private ScrollView scroll;
    private LinearLayout list;
    private TextView battery;
    private TextView metrics;
    private int page;
    private boolean backEnabled;
    int level = -1;
    int deciC = Integer.MIN_VALUE;
    private int mv;
    private int status;
    private boolean plugged;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent i) { updateBattery(i); }
    };
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (page == HOME) {
                renderBattery();
                scroll.postDelayed(this, 3000);
            }
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(INK);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets edge = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
            view.setPadding(edge.left, edge.top, edge.right, edge.bottom);
            return insets;
        });
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(18), dp(16), dp(18), dp(28));
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
        page = state == null ? (NotificationManager.ACTION_AUTOMATIC_ZEN_RULE.equals(
                getIntent().getAction()) ? GAMES : HOME) : state.getInt("page");
        if (page < 0 || page >= TITLES.length) page = HOME;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("page", page);
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        Intent value = registerReceiver(receiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                Context.RECEIVER_NOT_EXPORTED);
        if (value != null) updateBattery(value);
        show(page);
    }

    @Override protected void onPause() {
        scroll.removeCallbacks(refresh);
        unregisterReceiver(receiver);
        super.onPause();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }

    void runSafely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException unavailable) {
            message("This action is unavailable on this build. Check the system settings.");
        }
    }

    void open(String action) {
        Intent intent = new Intent(action);
        if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
        else message("Settings page unavailable");
    }

    private TextView line(LinearLayout parent, String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        v.setPadding(0, dp(2), 0, dp(2));
        v.setTextIsSelectable(false);
        parent.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return v;
    }

    private LinearLayout surface(int color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(18), dp(13), dp(18), dp(13));
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(21));
        background.setColor(color);
        card.setBackground(background);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(9);
        list.addView(card, lp);
        org.halcyon.liquid.Liquid.outline(card, org.halcyon.liquid.LiquidPolicy.SETTINGS, 21);
        return card;
    }

    void row(String title, String detail, Runnable action) {
        LinearLayout card = surface(CARD);
        line(card, title, 18, action == null ? TEXT : MINT, true);
        if (detail != null && !detail.isEmpty()) line(card, detail, 14, SUB, false);
        if (action == null) return;
        card.setMinimumHeight(dp(55));
        card.setFocusable(true);
        card.setOnClickListener(v -> runSafely(action));
        android.util.TypedValue ripple = new android.util.TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            card.setForeground(getDrawable(ripple.resourceId));
        }
    }

    void note(String value) {
        TextView v = line(list, value, 14, SUB, false);
        v.setPadding(dp(4), dp(6), dp(4), dp(18));
    }

    void choose(String title, String[] choices, int selected, IntConsumer callback) {
        new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(choices, selected,
                (dialog, which) -> {
                    dialog.dismiss();
                    runSafely(() -> callback.accept(which));
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    void confirm(String title, String detail, Runnable positive) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(detail)
                .setPositiveButton(android.R.string.ok, (d, w) -> runSafely(positive))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    void show(int target) {
        scroll.removeCallbacks(refresh);
        page = target;
        list.removeAllViews();
        scroll.scrollTo(0, 0);
        battery = metrics = null;
        if (backEnabled && target == HOME) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(back);
            backEnabled = false;
        } else if (!backEnabled && target != HOME) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, back);
            backEnabled = true;
        }
        if (target != HOME) {
            TextView home = line(list, "‹   Scout Extras", 16, MINT, true);
            home.setGravity(Gravity.CENTER_VERTICAL);
            home.setMinHeight(dp(48));
            home.setOnClickListener(v -> show(HOME));
        } else {
            line(list, "MOTOROLA    /    EDGE 60 FUSION", 12, GOLD, true).setLetterSpacing(.08f);
        }
        TextView title = line(list, TITLES[target], 33, TEXT, true);
        title.setAccessibilityHeading(true);
        title.setPadding(0, dp(8), 0, dp(19));
        setTitle(TITLES[target]);
        if (UserHandle.myUserId() != UserHandle.USER_SYSTEM) {
            note("Only the device owner can use Scout Extras.");
            return;
        }
        try {
            switch (target) {
                case HOME:
                    LinearLayout header = surface(0xff173b37);
                    battery = line(header, "", 28, MINT, true);
                    metrics = line(header, "", 15, TEXT, false);
                    refresh.run();
                    row(TITLES[LIQUID], DESCRIPTIONS[LIQUID], () -> show(LIQUID));
                    for (int i = 1; i < LIQUID; ++i) {
                        final int next = i;
                        row(TITLES[i], DESCRIPTIONS[i], () -> show(next));
                    }
                    break;
                case CHARGE: ChargingPanel.render(this); break;
                case GAMES: GamePanel.render(this); break;
                case PRIVACY: privacy(); break;
                case ALERTS:
                    option("alerts", "Cutout alerts", new String[]{"Off", "On"});
                    note("Shows the app name for normal-priority notifications while unlocked in "
                            + "portrait. Tap the pill to open the shade. Silent, ongoing and heads-up "
                            + "alerts stay with Android. Do Not Disturb takes priority.");
                    break;
                case WAVE:
                    if (getSystemService(SensorManager.class).getDefaultSensor(
                            Sensor.TYPE_PROXIMITY) == null) {
                        note("No proximity sensor was reported.");
                    } else {
                        option("wave", "Double wave", WAVES);
                        note("While unlocked, pass a hand over the proximity sensor twice in quick "
                                + "succession. Phone calls and a covered pocket cannot start a shortcut.");
                    }
                    row("Motorola gestures", "Find chop for torch and flip to mute under System → Gestures.",
                            () -> startActivity(new Intent().setClassName("com.android.settings",
                                    "com.android.settings.Settings$SystemDashboardActivity")));
                    break;
                case AOD: ambient(); break;
                case LIQUID: LiquidSettings.render(this); break;
            }
        } catch (RuntimeException unavailable) {
            note("This build could not load all controls. Check the matching Scout framework revision.");
        }
    }

    void refreshLiquid() {
        int y = scroll.getScrollY();
        show(LIQUID);
        scroll.post(() -> {
            if (page == LIQUID) scroll.scrollTo(0, y);
        });
    }

    private void updateBattery(Intent i) {
        int raw = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 0);
        level = raw >= 0 && scale > 0 ? Math.round(100f * raw / scale) : -1;
        deciC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        mv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        status = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
        plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        renderBattery();
    }

    private void renderBattery() {
        if (battery == null) return;
        String label = status == BatteryManager.BATTERY_STATUS_FULL ? "Full"
                : status == BatteryManager.BATTERY_STATUS_CHARGING ? "Charging"
                : plugged ? "Plugged in" : "On battery";
        battery.setText((level >= 0 ? level + "%" : "—") + "  ·  " + label);
        int micro = getSystemService(BatteryManager.class).getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        String watts = micro == Integer.MIN_VALUE || mv <= 0 ? "Unavailable"
                : String.format(Locale.getDefault(), "%+.1f W", micro * (double) mv / 1e9);
        String temp = deciC == Integer.MIN_VALUE ? "—"
                : String.format(Locale.getDefault(), "%.1f °C", deciC / 10f);
        int heat = getSystemService(PowerManager.class).getCurrentThermalStatus();
        String[] states = {"Normal", "Light", "Moderate", "Severe", "Critical", "Emergency", "Shutdown"};
        String thermal = heat >= 0 && heat < states.length ? states[heat] : "Unknown";
        metrics.setText("Battery   " + temp + "    ·    " + watts + " net\n"
                + "Thermal   " + thermal + "    ·    " + Math.round(getDisplay().getRefreshRate()) + " Hz");
    }

    private void option(String key, String title, String[] choices) {
        int value = Settings.Secure.getInt(getContentResolver(), PREFIX + key, 0);
        int index = value >= 0 && value < choices.length ? value : 0;
        row(title, choices[index], () -> choose(title, choices, index, next -> {
            if (!Settings.Secure.putInt(getContentResolver(), PREFIX + key, next)) {
                message("Could not save this setting");
            }
            show(page);
        }));
    }

    private void pickText(String key, String value) {
        if (!Settings.Secure.putString(getContentResolver(), PREFIX + key, value)) {
            message("Could not save this setting");
        }
        show(page);
    }

    private void ambient() {
        boolean on = Settings.Secure.getInt(getContentResolver(), Settings.Secure.DOZE_ALWAYS_ON, 0) == 1;
        row("Always-on display", on ? "On" : "Off", () -> {
            if (!Settings.Secure.putInt(getContentResolver(), Settings.Secure.DOZE_ALWAYS_ON, on ? 0 : 1)) {
                message("Could not change always-on display");
            }
            show(AOD);
        });
        option("clock", "Secondary clock", CLOCKS);
        String zone = Settings.Secure.getString(getContentResolver(), PREFIX + "zone");
        row("Time zone", zone == null || zone.isEmpty() ? "Device time" : zone, () -> {
            List<String> zones = new ArrayList<>(ZoneId.getAvailableZoneIds());
            java.util.Collections.sort(zones);
            zones.add(0, "Device time");
            choose("Clock time zone", zones.toArray(new String[0]),
                    Math.max(0, zones.indexOf(zone)), i -> pickText("zone", i == 0 ? "" : zones.get(i)));
        });
        option("music", "Public track title on the lock screen", new String[]{"Off", "On"});
        String pkg = Settings.Secure.getString(getContentResolver(), PREFIX + "weather");
        row("Weather source", pkg == null || pkg.isEmpty() ? "Off" : pkg,
                () -> pickApp(false, name -> pickText("weather", name)));
        note("The second clock appears during system doze. With it enabled, the next public music "
                + "notification can show a track title while music plays. Select your weather app to "
                + "show a temperature such as 25°C from its ongoing public notification. No location lookup.");
    }

    List<ApplicationInfo> apps(boolean games) {
        List<ApplicationInfo> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : getPackageManager().queryIntentActivities(intent, 0)) {
            ApplicationInfo app = info.activityInfo.applicationInfo;
            if (seen.add(app.packageName) && (!games || app.category == ApplicationInfo.CATEGORY_GAME
                    || (app.flags & ApplicationInfo.FLAG_IS_GAME) != 0)) result.add(app);
        }
        result.sort(Comparator.comparing(a -> a.loadLabel(getPackageManager()).toString(),
                String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    void pickApp(boolean games, Consumer<String> callback) {
        List<ApplicationInfo> list = apps(games);
        if (games && list.isEmpty()) {
            message("No launchable games detected");
            return;
        }
        List<String> labels = new ArrayList<>();
        if (!games) labels.add("Off");
        for (ApplicationInfo app : list) {
            labels.add(app.loadLabel(getPackageManager()) + "  ·  " + app.packageName);
        }
        choose(games ? "Choose a game" : "Weather source", labels.toArray(new String[0]), -1,
                i -> callback.accept(!games && i == 0 ? "" : list.get(games ? i : i - 1).packageName));
    }

    private void privacy() {
        boolean alerts = Settings.Secure.getInt(getContentResolver(),
                Settings.Secure.CLIPBOARD_SHOW_ACCESS_NOTIFICATIONS, 1) == 1;
        row("Clipboard access notices", alerts ? "On" : "Off", () -> {
            if (!Settings.Secure.putInt(getContentResolver(),
                    Settings.Secure.CLIPBOARD_SHOW_ACCESS_NOTIFICATIONS, alerts ? 0 : 1)) {
                message("Could not change clipboard notices");
            }
            show(PRIVACY);
        });
        row("Privacy settings", "Manage camera, microphone and app permissions",
                () -> open(Settings.ACTION_PRIVACY_SETTINGS));
        note("Latest access reported by Android for the owner. Tap to refresh. "
                + "No clipboard contents, camera frames or recordings are read.");
        int[] codes = {AppOpsManager.OP_CAMERA, AppOpsManager.OP_RECORD_AUDIO, AppOpsManager.OP_READ_CLIPBOARD};
        String[] labels = {"Camera", "Microphone", "Clipboard"};
        String[] names = new String[codes.length];
        long[] times = new long[codes.length];
        boolean[] running = new boolean[codes.length];
        List<AppOpsManager.PackageOps> packages = getSystemService(AppOpsManager.class).getPackagesForOps(codes);
        if (packages != null) for (AppOpsManager.PackageOps p : packages) {
            if (UserHandle.getUserId(p.getUid()) != UserHandle.myUserId()) continue;
            for (AppOpsManager.OpEntry op : p.getOps()) {
                for (int i = 0; i < codes.length; ++i) {
                    if (op.getOp() != codes[i]) continue;
                    long stamp = op.getLastAccessTime(AppOpsManager.OP_FLAGS_ALL);
                    if ((!running[i] && op.isRunning()) || (running[i] == op.isRunning() && stamp > times[i])) {
                        names[i] = p.getPackageName();
                        times[i] = stamp;
                        running[i] = op.isRunning();
                    }
                }
            }
        }
        for (int i = 0; i < codes.length; ++i) {
            String when = running[i] ? "Active" : times[i] > 0
                    ? DateUtils.getRelativeTimeSpanString(times[i]).toString() : "No recent record";
            row(labels[i], names[i] == null ? when : names[i] + "\n" + when, () -> show(PRIVACY));
        }
    }
}
