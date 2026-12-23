# Base port notes and validation

This page records the original `halcyon-17.0` bring-up and its test counts. The first Scout Extras revision added the app and five SystemUI files. The current `scout-extras-17.0` branch also includes [Halcyon Liquid](LIQUID.md) across the platform, launcher, Settings and device tree. Use the [feature guide](SCOUT_EXTRAS.md) for the extra tests and the [build guide](HALCYON.md) for current pins.

The starting point is [Scout lineage-24.0 at 873b36b](https://github.com/motorola-scout/android_device_motorola_scout/tree/873b36bc1fa7cc474a812c6b5a42e88897c7f506). The host-side import matched the upstream Git tree `dc4f35f01da52e10a4891562a5ec4a39b9c7c51e` before any edits. Hardware layout, init, stock blob lists, extraction fixups, partition sizes, the six SKU manifests and SELinux enforcement were retained from that baseline.

## Product integration

Halcyon discovers the product through AndroidProducts.mk and halcyon_scout.mk. The product inherits the 64-bit telephony configuration, the device makefile and Halcyon's common product. BoardConfig.mk uses Halcyon's reserved space rules. The build keeps the shipping level at 35. The old PixelOS first-API override, Lineage product ID, attribution property, updater URI and compulsory MindTheGapps selection were removed. The stock fingerprint and model are compatibility inputs and do not guarantee certification.

The Settings overlay enables Halcyon's advanced refresh rate page. The default peak remains 90 Hz. The device retains its stock face-service inputs, so a second Halcyon face-unlock provider is disabled pending hardware qualification. ScoutDrop and the CSOT qualification module are opt-in. The same switches select both the image layout and the product packages.

[Halcyon product instructions](https://github.com/halcyonproject/wiki/blob/main/docs/development/building/adapting_device_tree.md) and the [Motorola Lyriq example](https://github.com/halcyonlv/device_motorola_lyriq/blob/17.0/halcyon_lyriq.mk) were used to check the product layout. [Halcyon's Android 17 source](https://github.com/halcyonproject/manifest/tree/bd66d6222ad1c1951e05b763e3d8b0d76bbf69be) defines the project names and remotes. The JSON dependency list describes the three shared hardware dependencies. Use the XML manifest to select the complete public build inputs.

## Platform changes

[scout.xml](../halcyon/scout.xml) adds four public projects and pins eight projects already present in Halcyon. Each [patch](../halcyon/patches) is rebased onto that project's recorded source revision. Its header credits the original inputs from the [Scout patch series](https://github.com/motorola-scout/android_scout_lineage_bringup/tree/8bcceeeb57d20e09dba957163dede9ac1d7223a4/patches/lineage-24.0).

| Android path | Inputs | Adaptation |
| --- | ---: | --- |
| frameworks/base | 18 | Motorola optical UDFPS illumination, legacy sensor pointers, wake gestures, AOD movement, audio service hooks, vibration, camera provider and button lights. LiveDisplay and charging are integrated here in Halcyon. |
| frameworks/av | 11 | Dolby decoding and DAP pose forwarding, spatializer handoff, USB mixer policy and Motorola camera client properties. |
| frameworks/native | 3 | SurfaceFlinger doze sequencing, display mode changes and HDR metadata support. |
| hardware/mediatek | 2 | USB gadget teardown and controller lookup. |
| hardware/motorola | 1 | Rear torch rediscovery after camera service changes. |
| hardware/google/pixel | 1 | Resolve the current USB controller at FunctionFS pull-up. |
| hardware/lineage/interfaces | 1 | Reset and verify Motorola adaptive charge thresholds in a safe order. |
| packages/modules/Bluetooth | 5 | HID discovery retries, optional LHDCv5 mode and speaker-specific hardware offload. |
| packages/apps/Dialer | 1 | Release the call recorder on unbind. |

The Halcyon framework uses `com.android.internal.lineage.hardware` and `com.android.server.lineage` inside frameworks/base. The port moves the anti-flicker guard there and uses Android Settings.System for charging. It avoids waiting on the optional anti-flicker service during boot. Motorola USB and MediaTek telephony overlays use the Halcyon hardware repositories. The Android Bluetooth change is rebased onto Halcyon's encoder configuration and its available header set.

The paired AV experiment and revert have no net effect. Halcyon uses its own torch policy, Nest launcher and updater, so the corresponding Lineage-only patches were omitted. Contact-provider trace instrumentation, integrity overrides, the private emoji payload and replacement ROM forks were left out. The public ScoutDrop app is pinned but only selected when the matching private pieces are available. Original Lineage engineering notes retained in this directory describe historical tests on that ROM. Use [the Halcyon guide](HALCYON.md) for this branch.

## Checks performed

| Check | Result and scope |
| --- | --- |
| Base import | All 269 original device files checked against the source Git objects, including binary and executable modes. |
| Manifest | Added project paths checked for conflicts against the Halcyon manifest and its four XML includes. All extended project names and remote assignments matched. |
| [Published forks](HALCYON.md#sync-the-published-forks) | The root Git tree of each of the three published commits matched the expected tree after applying the patch to its pinned base. The combined changes cover 45 files. The original 17.0 branches were unchanged. |
| Mixed preparation | On reduced Git fixtures, the script accepted the three pre-patched revisions, applied only the six remaining patches and left all commits unchanged on a second run. |
| Patch replay | Nine patch sets from 43 inputs reapplied on clean, reduced Git fixtures containing the affected upstream files. All 67 resulting changed files matched the intended trees. The fixtures use local commit IDs. This is a source check, not a full checkout or compile. |
| Failure handling | Dirty working trees, a corrupt patch, a missing vendor make input, LFS pointers, missing GMS configuration and absent HDR module were rejected. A repeat apply left commit IDs unchanged. |
| Make configuration | All eight GMS, ScoutDrop and CSOT HDR combinations selected the expected packages, WLAN image and display file. GNU Make used actual Halcyon configuration snippets and stand-ins for private files and Android build macros. |
| Build wrapper | Both check and ota routes selected the intended targets for user and userdebug using shell fixtures with simulated build commands. |
| Host tests | Eight tests passed, including a compiled C++17 test of charging thresholds, manifest validation and checks for mismatched patches and unexpected fork commits. XML parsing and Git whitespace checks passed. |
| Pending | Full Repo sync, real vendor and kernel consistency, Android Soong/Kati graph, compilation, VINTF and SELinux validation, OTA packaging and device testing. |

Rerun the standalone tests from the device checkout with `python3 halcyon/tests/test_port.py`. The tests do not need a vendor checkout or a connected phone. The full preparation check on a synced server verifies actual revisions and resulting Git trees. The optional `--ready` step tests for required files and LFS pointers. It cannot establish hardware or binary compatibility.

## Hardware acceptance

Record the device SKU, build revision, firmware, panel vendor and results. No row has a hardware pass for this port yet.

| Area | Acceptance criteria |
| --- | --- |
| Boot and security | Recovery touch and ADB work. Android finishes cold boot twice, encrypted data mounts, SELinux stays enforcing, no repeated system_server restart or critical HAL failures. |
| Display | Check brightness, cutout alignment, 60/90/120 Hz, doze entry and exit, AOD clock position, double-tap wake and anti-flicker across screen cycles. |
| Biometrics | Enrol, unlock and cancel optical fingerprint operations with the display on and off. Check illumination stops after cancellation. Verify any advertised face hardware separately. |
| Radio | Test SIM detection, calls, mobile data, standby reconnection, SMS and carrier IMS on each supported slot. |
| Connectivity | Verify Wi-Fi reconnect, hotspot, Bluetooth call audio, stereo A2DP, HID and NFC only on equipped SKUs. |
| Camera and media | Check main, ultra-wide and front cameras, video, gallery handoff, flashlight gestures, speakers, headset and USB audio. |
| Charging | Compare the selected limit with both sysfs thresholds, verify cancellation, cable removal, resumption and correct recovery after reboot. Observe temperatures. |
| Updates | Validate payload assertions, recovery and both slots on a dedicated test device before testing a consistently signed update. |

Start with read-only evidence from an authorized test device. Review logs locally and remove identifiers before sharing.

```bash
adb shell getprop ro.product.device
adb shell getprop ro.halcyon.version
adb shell getprop sys.boot_completed
adb shell getprop ro.boot.slot_suffix
adb shell getenforce
adb shell dumpsys display
adb shell dumpsys fingerprint
adb shell dumpsys media.camera
adb shell dumpsys battery
adb logcat -b crash -d
```

## Updating the port

Work on a clean public checkout. Record the new base revisions, rebase each affected patch onto the corresponding Halcyon project and preserve its attribution. Revisit both Java and HAL charging code together, and keep Bluetooth routing consistent with AudioService. For a published fork, verify that applying the patch to the official base produces the same Git tree as the new fork commit. Update the matching `base-rev` and `revision` in `scout_forks.xml` along with the upstream pin in `scout.xml`. Rerun the host checks, prepare the Android checkout twice and inspect the actual build output.
