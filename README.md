# Halcyon 17.0 for Motorola Edge 60 Fusion

**Unofficial Scout source port · Android 17 · MT6878 · XT2503-2 RETIN**

The device product is `halcyon_scout`. This repository contains the public device tree, a supplemental Repo manifest and nine patch sets for Halcyon's platform projects. The patches carry 43 selected changes from the Motorola Scout bring-up. The repository does not contain a ROM, a proprietary vendor checkout, kernel images, signing keys or an OTA feed.

**Status** — Host checks and patch replay passed on the affected public source files. A full Android build, boot, radio, camera and fingerprint validation are pending. Do not flash this source archive.

[Build and troubleshooting guide](docs/HALCYON.md) · [Port notes and verification](docs/PORTING.md) · [Public manifest](halcyon/scout.xml)

## Start here

Use a fresh Halcyon 17.0 Android root. If you received the source ZIP, extract it at that root. If using Git, place this branch at `device/motorola/scout`. The device tree is managed separately from Repo so the same manifest works from a ZIP and a Git checkout.

To sync the pre-patched **frameworks/base**, **frameworks/av** and **hardware/mediatek** forks and apply the remaining six patches locally, follow [Sync the published forks](docs/HALCYON.md#sync-the-published-forks). The commands below retain the original workflow that prepares all nine patches locally.

```bash
repo init -u https://github.com/halcyonproject/manifest -b 17.0 --git-lfs
# Place this device tree at device/motorola/scout before continuing.
D=device/motorola/scout
python3 "$D/halcyon/tests/test_port.py"
mkdir -p .repo/local_manifests
cp -n "$D/halcyon/scout.xml" .repo/local_manifests/scout.xml
cmp "$D/halcyon/scout.xml" .repo/local_manifests/scout.xml || exit 1
repo sync -c -j8
python3 "$D/halcyon/prepare.py" --apply
python3 "$D/halcyon/prepare.py"
```

After provisioning the matching private inputs on the build host, run the following from the same Android root.

```bash
bash device/motorola/scout/halcyon/build.sh check
bash device/motorola/scout/halcyon/build.sh ota
```

The default is a vanilla, unofficial `userdebug` build with stock WLAN. For GMS set `WITH_GMS=true` before building. Read the [input checklist](docs/HALCYON.md#private-inputs) before enabling ScoutDrop or the CSOT panel override.

## Device baseline

| Component | Configuration |
| --- | --- |
| Firmware baseline | Motorola A171VCH.41-15, RETIN |
| CPU | MT6878, arm64 only |
| Shipping levels | Product API 35, board and VNDK 34 |
| Kernel | Paired GKI 6.1 boot and DLKM prebuilts, header v4 |
| Storage | Virtual A/B, dynamic EROFS partitions, F2FS data |
| Display | 1220 × 2712, density 450, up to 120 Hz |
| Product | `halcyon_scout-cp2a-userdebug` |
| Package target | `mka carthage` |

## Credits and licensing

The base is the [Motorola Scout device tree at 873b36b](https://github.com/motorola-scout/android_device_motorola_scout/tree/873b36bc1fa7cc474a812c6b5a42e88897c7f506). The platform changes derive from the [Scout bring-up project at 8bcceee](https://github.com/motorola-scout/android_scout_lineage_bringup/tree/8bcceeeb57d20e09dba957163dede9ac1d7223a4). Thanks to Bhupendra Sharma, the Scout contributors, LineageOS, the Halcyon Project and AOSP. Each patch records the source series and authors. Preserve the original file notices. The new integration scripts use Apache-2.0. Motorola, MediaTek and other third-party binaries remain subject to their own licenses.
