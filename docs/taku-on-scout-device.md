# lineage_scout_taku device checklist

Isolated product on the Scout tree. `lineage_scout` does not inherit this makefile,
does not install these overlays, and does not compile `sepolicy/taku`.

Hub `docs/taku-on-scout.md` on `android_scout_lineage_bringup` branch
`taku-on-scout` was not published when this branch was cut. Names follow the
swarm contract: product `lineage_scout_taku`, flag `SCOUT_TAKU`, lunch
`lineage_scout_taku-userdebug`.

## What a host build must prove

This tree cannot run `m` here. A real build has to show all of the following.

1. `breakfast scout user` or `lunch lineage_scout-user` still configures
   `lineage_scout`. `SCOUT_TAKU` is unset. `product.prop` is the product
   partition prop file. `sepolicy/taku` is not in `SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS`.
2. `lunch lineage_scout_taku-userdebug` configures `lineage_scout_taku`.
   If this tree's lunch requires a release token, use the same token as
   `lineage_scout` (`lineage_scout_taku-<release>-userdebug`).
3. Product config for the Taku lunch has `TAKU_INCLUDE_GOOGLE_APPS=false`,
   `TAKU_RELEASE_HARDENED=true`, `SCOUT_TAKU=true`, `TAKU_NATIVE_ABI=arm64`.
4. `vendor/taku/image/devices/tokay/product.mk` is not inherited.
   `lineage.updater.uri` is `http://127.0.0.1:9/scout-taku-no-ota` once, on the
   product partition. It is not `worker.taku.ai` and not `scout.json`. An empty
   property would make Updater use `R.string.updater_server_url`.
5. `ro.build.display.id` appears once, from Taku Core (`TakuOS1.4.4-$(BUILD_NUMBER)`).
   `ro.lineage.version` and `ro.lineage.display.version` contain `-taku` and
   appear once. `ro.build.fingerprint` is
   `motorola/scout_g_sys/scout:17/A171VCH.41-15-taku/ef707c-3e9297:user/release-keys`.
   `ro.product.device` stays `scout`. System_ext has one each of
   `ro.scout.taku=true`, `ro.taku.home.package=org.agentos.agent`,
   `ro.taku.product.version=1.4.4-scout`, and `ro.taku.image.target=scout`.
   `lineage_scout` has none of those four. `PRODUCT_PACKAGE_OVERLAYS` for the
   Taku lunch includes `packages/apps/Launcher3/scout-taku/overlay` and
   `packages/apps/Settings/scout-taku/overlay`. The Scout lunch does not.
6. Sepolicy compiles with `sepolicy/taku/private` and without
   `vendor/taku/image/sepolicy` or `vendor/taku/image/home/sepolicy`.
   `sepolicy/vendor` is unchanged. No `mtk_hal_composer_ext_service` or
   `mtk_hal_pq_service` allow is introduced. The Pixel camera effect domain
   is not installed.
7. `FrameworksResScoutTaku` and `SystemUIResScoutTaku` are on the product
   partition of the Taku image only. `SCOUT_CSOT_HDR` is still off unless the
   build environment sets it. `vendor.prop` still has
   `ro.surface_flinger.force_hwc_copy_for_virtual_displays=true`.

`lineage_scout` and `lineage_scout_taku` are different images. Compare the
Scout image against a build from `873b36b` before calling it unchanged:
`ro.build.fingerprint`, `ro.lineage.version`, `lineage.updater.uri`, and the
absence of `ro.scout.taku` and `org.agentos` packages.

## Boot qualification

Flash only a build that completed the list above. Keep the bootloader unlocked.
Use the matching firmware `A171VCH.41-15` on both slots, the same as Scout.

1. First boot reaches the home screen. `getenforce` is `Enforcing`.
   `getprop ro.scout.taku` is `true`. `getprop ro.build.fingerprint` matches
   the taku fingerprint above. `getprop ro.boot.hardware.sku` is unchanged.
2. `logcat -b all -d | grep -E 'avc: denied'` has no denials for `taku_broker`,
   `taku_display`, `taku_resolver`, `taku_netguard`, `taku_magpie`,
   `taku_agent_worker`, `taku_system_app`, `taku_vault_app`, `taku_ui_inspect`,
   or `taku_web_input` during boot. A denial naming `vendor_file` or
   `mtk_hal_composer_ext_service` is a failure to record, not a vendor-policy edit.
3. Init started `taku_netguard`, then `taku_resolver`, `taku_display`, and
   `taku_broker` after `sys.taku.netguard_done=1`. `taku_data_owner` ran oneshot.
   None of them are `u:r:su:s0`.
4. Updater does not fetch `scout.json` or `worker.taku.ai`. The configured URI
   is the loopback address above.
5. MindTheGapps sign-in still works. Taku's own Google apps package is not
   installed (`pm path` has no Taku GMS module). Lineage Dialer and Messaging
   are still present. ScoutDrop is present when `SCOUT_SCOUTDROP` was left on.

## On-device tests

| Area | Pass |
| --- | --- |
| Display rate | Settings offers 60/90/120. A fresh user lands on 90 Hz. `dumpsys display` peak preferred refresh is 90. |
| HDR | Default image uses `display_port_0.xml`. A build with `SCOUT_CSOT_HDR=true` uses `csot_hdr.xml` and the matching panel module. HDR is not forced on by this product. |
| Virtual display | `phone-display start` creates a display with its own `displayGroupId` (`dumpsys display`). Main-panel power-off does not set that display to `STATE_OFF`. `phone-display capture` returns a non-black frame. `phone-display stop` removes it. Repeat with a second named slot. |
| Power key | Long-press opens the global actions menu, not the assistant. Sleep still turns the main panel off. |
| Torch | Chop-chop still toggles the torch through MotoActions. The power key does not have to be the torch. |
| Dolby | Speaker and wired or USB playback still open DAX. `persist.audio.dolby.enabled` toggles from the Dolby UI. Media volume boost stays music-only. A2DP spatializer handoff and head tracking still match a current Scout build. |
| Fingerprint | Enroll, unlock with the screen on, unlock with the screen off. The optical icon uses the Moto panel high-bright mode. The unlock animation still plays. |
| AOD | With AOD enabled, the small clock sits inside the top lit window and the burn-in sweep stays within y 101–1410. AOD off still suspends. |
| IMS | VoLTE call places and hangs up. Mobile data works. |
| Camera | Moto Camera still opens, including HDR stills. The Pixel `taku_camera_effect` process is not running. |
| Lock screen | Taku flashlight and camera shortcuts appear. Fingerprint and AOD are not covered by those buttons. |
| SELinux | After the tests above, repeat the avc grep. New denials get a system_ext rule or a code change, not a vendor allow. |

## Known build risks

- `vendor/taku` must be present. Core's sepolicy directories are filtered by
  exact path. If `taku-core.mk` renames them, both copies compile and the type
  declarations collide.
- Replacing `PRODUCT_BUILD_PROP_OVERRIDES` drops any key `lineage_scout.mk`
  gains later. Today that file only sets the four keys restated here.
- The distinct fingerprint will not match Play's stock Motorola certificate.
  Device name and product stay `scout` / `scout_g_sys`.
- Taku's Updater `TakuBrand` only accepts a numeric `ro.taku.product.version`
  (`1.4.4` or `1.4`). `1.4.4-scout` is what this product sets. The Updater card
  then falls back to its built-in `1.4.4`. Launcher and Settings still see the
  property.
- `userfaultfd_use` expands to a small neverallow per domain. That comes from
  the platform macro. This policy does not add neverallows of its own beyond
  the Taku secret, vault, and worker boundaries copied from 1e7d2b26.
- SystemUI resources `config_udfpsMotoPanelMode`, `config_aodSmallClock`, and
  `aod_burn_in_sweep_*` exist on the Scout SystemUI fork. If the Taku SystemUI
  merge removes them, this overlay fails at resource link.
