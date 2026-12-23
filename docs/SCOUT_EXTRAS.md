# Scout Extras

[Bring-up and sync](https://github.com/halcyon-scout/android_scout_halcyon_bringup/tree/scout-extras-17.0) · [Standalone build](HALCYON.md) · [Halcyon Liquid](LIQUID.md) · [App source](../extras) · [SystemUI changes](https://github.com/halcyon-scout/frameworks_base/compare/halcyon-17.0...a4f9ba314e3be25b7673a1ca425c4c5f6863639c)

This is a development build target for the Motorola Edge 60 Fusion (`scout`). The host tests cover source and logic. Android compilation, boot and device testing remain open. The app needs the ROM's platform signing key and matching framework. Installing a standalone APK will not provide these features.

## Open the panel

After a successful test build and boot, open **Scout Extras** from the launcher as the primary user. The app also registers a **Settings → System** entry. The panel uses English text and a dark theme. Cutout alerts, wave actions, clock additions and profile learning start off. Charging, clipboard notices and the main always-on display reflect the current system settings.

| Screen | Try this | What to expect |
| --- | --- | --- |
| [Halcyon Liquid](LIQUID.md) | Turn on **Use Halcyon Liquid**. Pick a tint and open Quick Settings. | A light rim and tint on supported surfaces. Tap **Current effects** to check blur availability. |
| Dashboard | Plug in the phone and leave the panel open. | Battery level, charging state, battery temperature, net power, thermal status and active refresh rate. A positive power reading means current into the battery. It can differ from the adapter rating. |
| Cutout alerts | Turn on alerts and receive a normal importance notification in portrait while unlocked. | A short pill shows the app name near the camera. Tap to expand the shade. Do Not Disturb, a locked screen, ongoing items, silent channels and heads-up channels suppress this extra alert. |
| Smart charging | Pick **Hold at** between 70% and 99%, then choose **Fixed limit**, **Next alarm** or **Schedule**. | The system controller manages the limit. Next alarm uses the nine hours before an upcoming alarm. Manual windows can cross midnight and must exceed one hour. Scheduled modes allow a full top-up in the last hour. |
| Game Space | Choose an installed game, a supported Android game profile and **Launch game**. | Android supplies Standard, Performance or Battery when the game supports them. Game focus is a separate priority-only mode. Grant Do Not Disturb access if wanted. **Stop focus manually** here or in system Modes when finished. |
| Gesture hub | Select a double-wave action, uncover the sensor, then pass your hand over it twice while unlocked. | Open notifications, open Quick Settings or show the battery percentage. Each pass should take about 0.1–0.45 seconds with a short gap. A 2.4-second pause prevents rapid repeats. Calls inhibit the action. Existing Motorola gestures remain available. |
| Privacy guard | Open a camera app, return and tap the Camera row. | The panel shows the active or most recent package and time that Android reports for camera, microphone and clipboard reads. The clipboard notice switch controls Android's own notices. Use **Privacy settings** for permission changes. |
| Smart AOD | Enable Always-on display, choose a secondary clock and optionally set another time zone. | A dim moving 24-hour, 12-hour or spaced clock uses the existing doze ticks. It leaves the main lock screen clock in place. Music and weather are optional. |

### Weather and music on the lock screen

Enable the secondary clock and allow lock screen notifications. Select the weather app under **Weather source**. The next ongoing, public notification from that app must contain a whole temperature such as `25°C` or `-8°F` near the beginning of its title or text. Scout Extras does not request location or fetch forecasts.

Turn on **Public track title** only if it is OK for someone nearby to see what is playing. The feature depends on a public media notification and active music playback. Private and secret notifications do not supply the ambient text. Refresh the source notification after changing settings. Unsupported formats or hidden notifications can leave the line empty.

### Local game suggestions

**Learn my profiles** keeps the last 24 confirmed choices per game in the app's private storage. Each record has a battery percentage, battery temperature and profile. After five choices, the app looks at the five closest examples. It needs three nearby votes for a supported profile. It skips Performance at or below 20% battery, at 40°C or above, or under moderate or greater thermal pressure. Severe thermal pressure suppresses all suggestions. You decide whether to apply a suggestion. Turning learning off and confirming erases all examples.

## Integration and privacy

- The [product](../halcyon_scout.mk) installs `ScoutExtras` as `org.halcyon.scout.extras` in `system_ext`. The [manifest](../extras/AndroidManifest.xml) declares one activity, no service and no Internet, camera, microphone or location permission. App backup is disabled.
- `WRITE_SECURE_SETTINGS` supports the display, notices and `scout_extras_` preferences. `GET_APP_OPS_STATS` supplies access metadata. The panel never reads clipboard contents or records audio or video. `MANAGE_GAME_MODE` enables the Android profile selector. `ACCESS_NOTIFICATION_POLICY` is used for the separate focus rule after the user grants access.
- SystemUI handles the camera pill, ambient strip and sensor. It observes the `alerts`, `wave`, `clock`, `zone`, `music` and `weather` keys with the prefix above. The feature is scoped to Scout, user 0 and the default display. Notification text used for the strip stays in SystemUI memory.
- Charging uses Halcyon's integrated `HealthInterface`. If control is unavailable, verify the service and paired HAL on a test device. The app does not write kernel nodes or alter thermal policy.

## Build and verification

Run the public tests from the device checkout with Git, Python 3.10+, a C++17 compiler, Make and JDK 17+.

```bash
python3 -B halcyon/tests/test_port.py
python3 -B halcyon/tests/test_extras.py
python3 -B halcyon/tests/test_liquid.py
```

The extra tests check the manifest and framework wiring. They compile the app's model and the policy extracted from the actual framework patch, then run assertions covering gesture timing, alerts, temperature parsing, charging windows, suggestion thresholds and history limits.

After [preparing the tree](HALCYON.md) and supplying the matching private inputs, run these commands from the Android root on a build host. Keep the same product flags and output directory throughout.

```bash
source build/envsetup.sh
lunch halcyon_scout-cp2a-userdebug
m nothing
m ScoutExtras SystemUI Settings NestQuickStep
mka carthage
```

On a spare test device, verify the launch entry with `adb shell pm path org.halcyon.scout.extras`. Test each table row with the feature on and off. Record the firmware, panel and build ID. Check the following before release.

- [ ] Confirm there is no extra alert on the lock screen, during Do Not Disturb, on a secondary user or for a work profile. Test rotation and notification removal.
- [ ] Confirm ambient content clears when disabled or dismissed. Check music pause, private notification updates, screen-off drain, fingerprint unlock and clock placement on the real panel.
- [ ] Verify charging limit readback, midnight rollover, alarm changes, unplug and restart. Confirm normal charging resumes when disabled.
- [ ] Verify calls, a pocket exit and one wave cannot run a shortcut. Check torch and flip gestures.
- [ ] Check profile availability on two games, focus cancellation with another mode active, history erasure and permission revocation.
- [ ] Confirm clipboard notices and access metadata follow system settings. Retest with large fonts and TalkBack.

## Turn features off or return to baseline

In **Halcyon Liquid**, use **Reset appearance** to clear the visual preferences. Turn off cutout alerts, double wave, the secondary clock, weather, music and learning. Stop Game focus and remove its rule under Modes if desired. Restore your previous game profiles, charging mode, clipboard notices and always-on setting. Clearing the app alone can leave system settings in effect.

For a source rollback use the [baseline bring-up branch](https://github.com/halcyon-scout/android_scout_halcyon_bringup/tree/halcyon-17.0) in a separate root and output directory. Keep its device and framework pins together. This is a source rollback. No device downgrade or flashing procedure has been validated.
