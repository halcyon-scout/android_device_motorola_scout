#
# Copyright (C) 2026 The LineageOS Project
#
# SPDX-License-Identifier: Apache-2.0
#

# Isolated Taku product. lineage_scout.mk is inherited and then only the
# identity, updater feed, and Taku Core selection change.
#
# Set before lineage_scout.mk so version.mk folds the suffix into the single
# ro.lineage.version assignment. Unofficial builds read TARGET_UNOFFICIAL_BUILD_ID.
# Release build types keep LINEAGE_EXTRAVERSION because version.mk only clears it
# when it forces UNOFFICIAL.
LINEAGE_EXTRAVERSION := -taku
TARGET_UNOFFICIAL_BUILD_ID := taku

# Product-makefile flag. BoardConfig keys off TARGET_PRODUCT because this
# variable is not a product-config export.
SCOUT_TAKU := true

# Before Taku Core. Core defaults Google apps on; Scout already ships MindTheGapps.
TAKU_INCLUDE_GOOGLE_APPS := false
TAKU_RELEASE_HARDENED := true
TAKU_NATIVE_ABI := arm64

# Do not inherit vendor/taku/image/devices/tokay/product.mk. That pack turns on
# the Pixel canary OTA feed and, when hardening is off, the Pixel camera runtime.

$(call inherit-product, device/motorola/scout/lineage_scout.mk)

# Same Motorola device identity as lineage_scout (DeviceName / DeviceProduct).
# The build id gains -taku so ro.build.fingerprint is not the stock Scout string.
# lineage_scout.mk is the only contributor of these four keys today.
PRODUCT_BUILD_PROP_OVERRIDES := \
    BuildDesc="scout_g_sys-user 17 A171VCH.41-15-taku ef707c-3e9297 release-keys" \
    BuildFingerprint=motorola/scout_g_sys/scout:17/A171VCH.41-15-taku/ef707c-3e9297:user/release-keys \
    DeviceName=scout \
    DeviceProduct=scout_g_sys

$(call inherit-product, vendor/taku/image/core/taku-core.mk)

# Core appends vendor/taku/image/{home/sepolicy,sepolicy}. Those dirs target the
# Pixel system image. Compile the Scout copy under sepolicy/taku/private instead
# (system_ext, no vendor types). Strings must match image/core/taku-core.mk at
# Taku-OS 1e7d2b26.
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS := $(filter-out \
    vendor/taku/image/home/sepolicy \
    vendor/taku/image/sepolicy,$(SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS))
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += device/motorola/scout/sepolicy/taku/private

PRODUCT_NAME := lineage_scout_taku

# Higher priority than TakuGestureOverlay (1339) and the Taku lock-screen
# SystemUI overlay (1340). Resources that are not listed here still come from
# those overlays or from the Scout overlays.
PRODUCT_PACKAGES += \
    FrameworksResScoutTaku \
    SystemUIResScoutTaku

# Lane 3 (Launcher3 and Settings) reads these. Core sets the home package and
# ro.taku.product.version=1.4.4. Hub docs/taku-on-scout.md was not on
# taku-on-scout, so the Scout version is 1.4.4-scout. Filter first so the
# product partition is not given two values.
PRODUCT_SYSTEM_EXT_PROPERTIES := $(filter-out \
    ro.taku.product.version=% \
    ro.taku.home.package=% \
    ro.scout.taku=% \
    ro.taku.image.target=%,$(PRODUCT_SYSTEM_EXT_PROPERTIES))
PRODUCT_SYSTEM_EXT_PROPERTIES += \
    ro.scout.taku=true \
    ro.taku.home.package=org.agentos.agent \
    ro.taku.product.version=1.4.4-scout \
    ro.taku.image.target=scout

# Compile-time overlays. lineage_scout does not inherit this makefile, so it
# does not apply them. Paths are relative to the Android tree.
PRODUCT_PACKAGE_OVERLAYS += \
    packages/apps/Launcher3/scout-taku/overlay \
    packages/apps/Settings/scout-taku/overlay

# HDR stays opt-in. Do not set SCOUT_CSOT_HDR here. Export it in the build
# environment, the same way lineage_scout does. The 90 Hz default is pinned in
# FrameworksResScoutTaku and is already the Scout framework default.
