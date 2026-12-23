# Building Halcyon with Scout Extras

This standalone procedure uses the `scout-extras-17.0` device tree. The [combined bring-up guide](https://github.com/halcyon-scout/android_scout_halcyon_bringup/tree/scout-extras-17.0) handles the device checkout automatically. Pick one procedure per workspace. See the [feature guide](SCOUT_EXTRAS.md) for setup and runtime checks.

Use these instructions for the Edge 60 Fusion **scout** based on RETIN A171VCH.41-15. Confirm the codename and stock package before using any firmware. This is a developer build guide. It does not authorize a release or provide a flashing procedure.

## Host

Use an x86-64 Linux Android build server. Plan for at least 400 GB of free disk and 64 GB RAM, plus room for private blobs, Git LFS and a second output directory if needed. Follow the [AOSP host setup](https://source.android.com/docs/setup/start/requirements) for dependencies. Install Git, Git LFS, Repo, Bash, Python 3.10 or later, a C++17 compiler, Make, a JDK 17 or newer, coreutils and unzip. Set your Git author identity for local commits. Do not store credentials in a project URL.

```bash
git --version
git lfs install
repo version
python3 --version
c++ --version
mkdir -p "$HOME/android/halcyon-extras"
cd "$HOME/android/halcyon-extras"
repo init -u https://github.com/halcyonproject/manifest -b 17.0 --git-lfs
```

This port was checked against [manifest bd66d62](https://github.com/halcyonproject/manifest/tree/bd66d6222ad1c1951e05b763e3d8b0d76bbf69be). The supplemental manifest pins 14 inputs. Other projects follow Halcyon's branch. Record the actual revisions of a successful build for reproducibility.

## Install the public source

Clone the [feature branch](https://github.com/halcyon-scout/android_device_motorola_scout/tree/scout-extras-17.0).

```bash
git clone --single-branch --branch scout-extras-17.0 \
    https://github.com/halcyon-scout/android_device_motorola_scout.git device/motorola/scout
git -C device/motorola/scout rev-parse HEAD
```

If you use a GitHub source archive, select `scout-extras-17.0` first. Place the contents of its top-level folder in `device/motorola/scout`. Verify that `AndroidProducts.mk` and `extras/Android.bp` are both present. A baseline device archive lacks the Scout Extras app.

## Sync the published forks

Use the two files below with the same names in a fresh Halcyon 17.0 root. Repo reads `scout.xml` first. The optional [scout_forks.xml](../halcyon/scout_forks.xml) then selects six public projects at reviewed commits. Do not mix these files with the LineageOS release manifest, which replaces Halcyon projects and includes private inputs.

| Android project | Published revision | Files changed |
| --- | --- | ---: |
| frameworks/base | [a4f9ba3](https://github.com/halcyon-scout/frameworks_base/commit/a4f9ba314e3be25b7673a1ca425c4c5f6863639c) | 40 |
| frameworks/av | [1290d87](https://github.com/halcyon-scout/frameworks_av/commit/1290d8779c9ba77ef8404dd1961ef1a7e1d0c190) | 15 |
| hardware/mediatek | [1bd5c61](https://github.com/halcyon-scout/hardware_mediatek/commit/1bd5c6142ffed2b195f2733b9a2e6461eddbbef0) | 2 |
| packages/apps/Nest | [8915c67](https://github.com/halcyon-scout/packages_apps_Nest/commit/8915c670d18141c44da15c0ea6fff8a63151d053) | 3 |
| packages/apps/Settings | [f24be77](https://github.com/halcyon-scout/packages_apps_Settings/commit/f24be77ed329a4920d69566217b59dfe213ceb19) | 2 |
| vendor/halcyon | [b96439c](https://github.com/halcyon-scout/vendor_halcyon/commit/b96439cb218016cb0c3b61bb9d214e2cc181640e) | 3 |

```bash
D=device/motorola/scout
python3 "$D/halcyon/tests/test_port.py"
python3 "$D/halcyon/tests/test_extras.py"
python3 "$D/halcyon/tests/test_liquid.py"
mkdir -p .repo/local_manifests
for file in scout.xml scout_forks.xml; do
  cp -n "$D/halcyon/$file" ".repo/local_manifests/$file" || exit 1
  cmp "$D/halcyon/$file" ".repo/local_manifests/$file" || exit 1
done
repo sync -c -j8 || exit 1
python3 "$D/halcyon/prepare.py" --apply || exit 1
python3 "$D/halcyon/prepare.py"
```

Expect six `Verified published` messages. The helper checks the exact commits, the clean checkouts and whether each patch can be reversed without performing the reversal. It applies the six remaining patches locally to frameworks/native, hardware/motorola, hardware/google/pixel, hardware/lineage/interfaces, Dialer and Bluetooth. Do not apply a patch manually on top of a published commit.

To apply all twelve patches from this branch locally, use only `scout.xml` in a fresh root. In the loop above, change `in scout.xml scout_forks.xml` to `in scout.xml`. Keep the manifests and helper from the same device revision.

The script checks every pinned project before switching any checkout. Local patches use detached commits and leave named branches in place. A second run rechecks the trees and skips completed work. If interrupted, fix the reported cause and rerun. The helper never contacts a Git remote. Save any work before syncing again, since sync can restore unpatched projects.

## Private inputs

Supply these separately on your build host. The port never clones or pushes either repository. The historical base revisions below identify the pair specified by the public [Scout release manifest](https://github.com/motorola-scout/android_scout_lineage_bringup/blob/8bcceeeb57d20e09dba957163dede9ac1d7223a4/manifest/scout.xml).

| Local path | Reference revision | Expected contents |
| --- | --- | --- |
| `device/motorola/scout-kernel` | `fee592725783e51d87832aefdd4dc6028b62cf01` | Matching kernel, boot.img, dtbo.img, dtb/*.dtb, system_dlkm.img, vendor_dlkm.img, modules/vendor_ramdisk and modules/vendor_dlkm |
| `vendor/motorola/scout` | `bdd7b791621086b6548269ab722e94974b23e337` | Android.bp, BoardConfigVendor.mk, scout-vendor.mk, proprietary libraries, Motorola camera and audio components, firmware |

For [Halcyon Liquid](LIQUID.md), provision both private `scout-extras-17.0` checkouts derived from those bases. They add `scout-liquid-kernel.mk` and `scout-liquid-vendor.mk` at their respective roots. A tree without these optional checks uses the lightweight finish. The paired kernel and vendor inputs themselves are required for any full build.

Materialize Git LFS objects inside the authorized private checkouts. Record both current `git rev-parse HEAD` values privately. On mirrors that preserve history, verify each base with `git merge-base --is-ancestor <base> HEAD`. Keep both images and their modules from the same build. The optional `device/motorola/scout/prebuilts` fallback must have the same layout. Extracting a stock boot image alone leaves out the paired kernel changes and recovery touch modules.

The existing `extract-files.py` and `setup-makefiles.py` rely on the Lineage extract-utils provided by Halcyon. Use extraction only for maintenance on a disposable copy of a matching stock dump. It can rearrange files and regenerate the vendor makefiles. The pinned private package contains additions beyond a stock dump. Keep any generated binaries private.

## Build variants

| Environment variable | Default | How it changes the build |
| --- | --- | --- |
| `WITH_GMS` | `false` | Set `true` for Halcyon's `vendor/gms/config.mk`. Do not add MindTheGapps alongside it. |
| `SCOUT_SCOUTDROP` | `false` | Set `true` only with the matching private ScoutDrop daemons, checksums and alternate vendor_dlkm.img. This switches the app, init, AIDs, policy and driver together. |
| `SCOUT_CSOT_HDR` | `false` | Set `true` only for the qualified CSOT panel and corresponding module in modules/csot_hdr. |
| `SCOUT_BUILD_VARIANT` | `userdebug` | The wrapper also accepts `user`. This does not configure release signing. |

Choose options before lunch and use the same environment on repeat runs. Keep vanilla and GMS outputs separate. The commands below show a vanilla developer build.

```bash
export WITH_GMS=false SCOUT_SCOUTDROP=false SCOUT_CSOT_HDR=false
export SCOUT_BUILD_VARIANT=userdebug
export OUT_DIR=out/scout-extras-vanilla
D=device/motorola/scout
python3 "$D/halcyon/prepare.py" --ready
bash "$D/halcyon/build.sh" check
bash "$D/halcyon/build.sh" ota
```

For a Google apps build, use `export WITH_GMS=true OUT_DIR=out/scout-extras-gms` and repeat the checks and build. To compile the app, SystemUI, Settings and Nest before the full OTA, run the equivalent Android commands below. The middle module build is an extra diagnostic step.

```bash
unset WITH_ADB_INSECURE
source build/envsetup.sh
lunch halcyon_scout-cp2a-userdebug
m nothing
m ScoutExtras SystemUI Settings NestQuickStep
mka carthage
```

The `check` action stops after `m nothing`. That checks the build graph and does not compile an image. Use `ota` for the full target. The release token comes from [vars/aosp_target_release](https://github.com/halcyonproject/vendor_halcyon/blob/244e6e0b984172069feb6cab225d58b0d383198d/vars/aosp_target_release). The output name and checksum come from [carthage.mk](https://github.com/halcyonproject/vendor_halcyon/blob/244e6e0b984172069feb6cab225d58b0d383198d/build/tasks/carthage.mk).

## Inspect the output

After a successful build, inspect the new archive in `$OUT_DIR/target/product/scout` or `out/target/product/scout` when OUT_DIR is unset. Run the checks inside that directory. Keep the chosen output directory dedicated to this device and variant.

```bash
(
  cd "${OUT_DIR:-out}/target/product/scout" || exit 1
  sha256sum -c halcyon_scout-*.zip.sha256sum
  for archive in halcyon_scout-*.zip; do
    unzip -tq "$archive" || exit 1
    unzip -p "$archive" META-INF/com/android/metadata
  done
)
repo manifest -r -o "${OUT_DIR:-out}/scout-resolved.xml"
```

Verify device assertions, build fingerprint, partition sizes, VINTF compatibility, firmware inputs, boot chain and the correct WLAN image. Save the device commit or source ZIP checksum separately. Repo does not track the manual device checkout. Its resolved manifest can reference local patch commits that are absent from public remotes.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Project already exists or cannot be extended | Start from the Halcyon 17.0 manifest. Inspect other local manifests for duplicate hardware paths or Lineage framework replacements. |
| Revision mismatch, local edits or failed patch | Save edits, compare `git status` and `git rev-parse HEAD` with the manifest in the reported project, then resync that project and rerun preparation. Avoid force-syncing work you have not saved. |
| Anti-flicker guard stops product parsing | Check the `frameworks/base` patch and the integrated `LineageHardwareManager.java`. Installing a separate Lineage SDK does not fix the Halcyon path. |
| Product unknown or invalid release | Confirm the device checkout location, source envsetup again and use the explicit lunch string above. |
| Missing vendor module or tiny image | Check the private revision, Git LFS objects and generated Soong modules. Never suppress missing dependencies or VINTF errors. |
| ScoutDrop or HDR input missing | Restore the matching variant files or return the relevant flag to false and use a fresh output directory. |
| Unexpected SetupWizard or duplicate GMS modules | Remove any separate MindTheGapps manifest and check the GMS flag and output directory. |
| OTA missing after a successful graph check | Run the `ota` action and inspect the first failing command in the build log. |

## Before any release

The inherited board configuration uses development AVB keys and a hashtree migration flag. Replace test keys, qualify verified boot with hashtree protection enabled, keep production keys outside source control and validate update signing before distributing builds. See [AOSP release signing](https://source.android.com/docs/core/ota/sign_builds) and [Android Verified Boot](https://source.android.com/docs/security/features/verifiedboot/avb). Never repurpose the Lineage OTA channel or assume an in-place update between signing identities. No published OTA or supported flash procedure is included.

Use a spare matching device, a tested recovery route and a current backup for validation. Keep the bootloader unlocked while testing unsigned or development builds. Do not relock onto this unverified port. Follow the [hardware acceptance checklist](PORTING.md#hardware-acceptance) before treating the port as usable.
