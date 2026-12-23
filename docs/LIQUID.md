# Halcyon Liquid on the Motorola Edge 60 Fusion

[Scout Extras](SCOUT_EXTRAS.md) · [Build instructions](HALCYON.md) · [Combined bring-up](https://github.com/halcyon-scout/android_scout_halcyon_bringup/tree/scout-extras-17.0)

Halcyon Liquid is an optional glass finish for `scout-extras-17.0`. It starts **off**. This is a source implementation. Android compilation, actual rendering, readability and battery use still need testing on Scout.

## Try it

1. After booting a matching test build, open **Scout Extras → Halcyon Liquid** as the primary user.
2. Enable **Use Halcyon Liquid**. Pull down Quick Settings and check an active and inactive tile.
3. Change **Glass tint** to **Sea glass** and open the volume panel. Tap **Current effects** to refresh the graphics and blur status.
4. Turn individual areas off to keep their usual appearance. To keep your choices and disable every effect, switch off **Use Halcyon Liquid**. **Reset appearance** clears only Liquid preferences and leaves the master switch off.

| Control | Choices and behavior |
| --- | --- |
| Glass tint | Wallpaper accent (default), Ice, Midnight or Sea glass. The accent comes from the system theme. |
| Glass opacity | 60%, 70% (default), 80% or 90%. A surface can keep a higher minimum for contrast. The percentage controls the treatment, not the opacity of text and icons. |
| Window blur | Off, Soft, Medium (default) or Strong. The matching radii are 0, 8, 16 and 24 dp, capped at 64 pixels. Android and the host window must support blur. |
| Disable animated reflections | Suppresses the short highlight that can play when the volume, power or cutout surface becomes active. The animation also respects Android's animator setting. |
| Always use lightweight glass | Keeps a static tint and rim, increases the opacity floor and skips the lens shader and extra blur. |

## Where it appears

All eight area switches start selected behind the master switch.

| Area | Effect and limits |
| --- | --- |
| Quick Settings | Compose grid tiles keep their state colors and shape, with a tinted finish and edge highlight. |
| Notifications | The finish follows row bounds and corners. The existing lock screen blur path can use the selected radius. |
| Volume panel | A tinted backing and a local blur region on the supported rounded panel. |
| Lock screen clock | A backing on eligible clock views without existing backgrounds. It skips views taller than half the display and turns off during doze. |
| Power menu | A subtle highlight around the controls. |
| Cutout alerts | A tinted pill with local blur where available. Enable **Cutout alerts** separately in Scout Extras. Existing notification filters still apply. |
| Nest dock and folders | A backing behind eligible dock icons and a finish inside the open folder reveal. |
| Settings and Scout Extras | A fine outline on titled Settings homepage rows and Scout Extras cards. Other Settings pages retain their regular styling. |

## How the effect works

The [shared renderer](https://github.com/halcyon-scout/vendor_halcyon/tree/b96439cb218016cb0c3b61bb9d214e2cc181640e/liquid) bends a locally generated color gradient near rounded edges. Its Android Graphics Shading Language shader never samples another app's pixels. Android's compositor supplies background blur only on supported surfaces. The renderer uses a gradient when shader creation fails or hardware drawing is unavailable. **Current effects** reports policy and the maximum eligible radius. It cannot confirm whether a particular window rendered blur.

The [controls](../extras/LiquidSettings.java) write the owner's `Settings.Secure` value `scout_liquid_v1`. SystemUI, Nest, Settings and Scout Extras share the source via `halcyon-scout-liquid-src`. They observe changes while the associated views are attached. Liquid adds no screen capture, wallpaper file access, network permission or background service.

Battery Saver, moderate or higher thermal status, a missing graphics profile or the lightweight switch disable the heavier effects. No clock, refresh rate, module loading or thermal policy is changed.

## Build and check the profile

Use the [paired inputs](HALCYON.md#private-inputs) on an authorized host. The public `vendor/halcyon` fork contains the renderer. Keep the separate proprietary vendor and kernel inputs outside the public manifest.

- The private `scout-extras-17.0` kernel package adds `scout-liquid-kernel.mk`. It checks the GKI images, device tree and display modules against the ramdisk list. The kernel is prebuilt.
- The private `scout-extras-17.0` device vendor package adds `scout-liquid-vendor.mk`. It checks for the Mali libraries, firmware, composer service, HAL and manifest.
- [Product configuration](../halcyon/liquid.mk) installs [the feature declaration](../halcyon/scout-liquid.xml) only when both profiles match. File presence does not certify the binaries, compositor or panel. Older complete inputs without these makefiles select the lightweight path. Missing required boot or vendor files still block a full build.

From the device checkout, run `python3 -B halcyon/tests/test_liquid.py` with Python 3.10+, Make, Git and JDK 17+. The test runs the archived Java policy, checks source wiring and exercises the product rule with synthetic profiles. Follow the [build guide](HALCYON.md#build-variants) for the Android modules and full package.

On a booted test build, run the following read-only checks.

```bash
adb shell pm path org.halcyon.scout.extras
adb shell pm has-feature org.halcyon.scout.liquid.graphics
adb shell settings --user 0 get secure scout_liquid_v1
```

Expect a package path. A `false` feature result explains a missing profile. Check the two private revisions, LFS files and the generated `system_ext/etc/permissions/scout-liquid.xml` before investigating the renderer. A `null` setting is normal before the first change. If the profile is present but blur stays off, check **Window blur**, Battery Saver, thermal status and the platform blur setting.

## Device acceptance

- [ ] Compare all eight areas with the master off, on and reset. Check each individual switch, process restart, rotation and reboot.
- [ ] Test light and dark themes, bright and dark wallpapers, large text, TalkBack and reduced motion. Check toggle labels, notification actions, volume sliders and emergency controls.
- [ ] Verify lock, doze, fingerprint unlock, user switching, Do Not Disturb and private notifications. Confirm no new cutout alerts appear when only Liquid is enabled.
- [ ] Test blur disabled by Android, both graphics profiles, Battery Saver and recovery to normal operation. Leave thermal protection enabled.
- [ ] Compare identical shade, launcher and volume interactions with the master off, lightweight mode and full effects. Record frame times, power, temperature, refresh rate, panel and build ID. Check logs for SystemUI restarts, shader failures and missing resources.

For a source rollback, use the [baseline manifest](https://github.com/halcyon-scout/android_scout_halcyon_bringup/tree/halcyon-17.0) in a separate workspace with its matching inputs.
