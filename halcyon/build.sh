#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
# Run from an initialized Halcyon Android tree. This script never fetches private files.
case "${1:-check}" in
    check|ota) action=${1:-check} ;;
    *) echo "Usage: bash device/motorola/scout/halcyon/build.sh [check|ota]" >&2; exit 2 ;;
esac
variant=${SCOUT_BUILD_VARIANT:-userdebug}
case "$variant" in
    userdebug|user) ;;
    *) echo "Use SCOUT_BUILD_VARIANT=userdebug or user" >&2; exit 2 ;;
esac
if [[ ! -f build/envsetup.sh || ! -f device/motorola/scout/halcyon/prepare.py ]]; then
    echo "Run from the Halcyon Android source root" >&2
    exit 2
fi
export WITH_GMS=${WITH_GMS:-false}
export SCOUT_SCOUTDROP=${SCOUT_SCOUTDROP:-false}
export SCOUT_CSOT_HDR=${SCOUT_CSOT_HDR:-false}
unset WITH_ADB_INSECURE
python3 device/motorola/scout/halcyon/prepare.py --ready || exit 1
# Android's shell setup probes optional commands and variables.
source build/envsetup.sh || exit 1
lunch "halcyon_scout-cp2a-$variant" || exit 1
if [[ "$TARGET_PRODUCT" != halcyon_scout || "$TARGET_BUILD_VARIANT" != "$variant" ||
      "$TARGET_RELEASE" != cp2a || "$HALCYON_BUILD" != scout ]]; then
    echo "Unexpected lunch environment, refusing to build" >&2
    exit 1
fi
m nothing || exit 1
if [[ "$action" == ota ]]; then
    mka carthage || exit 1
    echo "Check the OTA and its .sha256sum in $ANDROID_PRODUCT_OUT"
fi
