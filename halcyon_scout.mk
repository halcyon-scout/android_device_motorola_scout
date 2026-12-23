#
# Copyright (C) 2026 The LineageOS Project
#
# SPDX-License-Identifier: Apache-2.0
#

$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit_only.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)

# Halcyon owns the Google package set and SetupWizard. Use a vanilla build by default.
WITH_GMS ?= false
ifeq ($(WITH_GMS),true)
ifeq ($(wildcard vendor/gms/config.mk),)
$(error WITH_GMS=true needs Halcyon vendor/gms/config.mk)
endif
endif

HALCYON_BUILD_TYPE ?= Unofficial
PRODUCT_GMS_CLIENTID_BASE := android-motorola
TARGET_BOOT_ANIMATION_RES := 1080
# The stock vendor set already supplies the Motorola face service.
TARGET_FACE_UNLOCK_SUPPORTED := false

$(call inherit-product, device/motorola/scout/device.mk)
$(call inherit-product, vendor/halcyon/config/common.mk)

# Feature branch only. All active surfaces are opt-in.
PRODUCT_PACKAGES += ScoutExtras
include device/motorola/scout/halcyon/liquid.mk

PRODUCT_NAME := halcyon_scout
PRODUCT_DEVICE := scout
PRODUCT_MANUFACTURER := motorola
PRODUCT_BRAND := motorola
PRODUCT_MODEL := motorola edge 60 fusion

# Keep the product identity associated with the matching Motorola firmware.
PRODUCT_BUILD_PROP_OVERRIDES += \
    BuildDesc="scout_g_sys-user 17 A171VCH.41-15 ef707c-3e9297 release-keys" \
    BuildFingerprint=motorola/scout_g_sys/scout:17/A171VCH.41-15/ef707c-3e9297:user/release-keys \
    DeviceName=scout \
    DeviceProduct=scout_g_sys
