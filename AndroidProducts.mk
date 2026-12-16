#
# Copyright (C) 2026 The LineageOS Project
#
# SPDX-License-Identifier: Apache-2.0
#

PRODUCT_MAKEFILES := \
    $(LOCAL_DIR)/lineage_scout.mk \
    $(LOCAL_DIR)/lineage_scout_taku.mk

# vendor/lineage/vars/aosp_target_release is cp2a. breakfast inserts it:
# breakfast scout userdebug -> lineage_scout-cp2a-userdebug
# breakfast scout_taku userdebug -> lineage_scout_taku-cp2a-userdebug
COMMON_LUNCH_CHOICES := \
    lineage_scout-cp2a-user \
    lineage_scout-cp2a-userdebug \
    lineage_scout-cp2a-eng \
    lineage_scout_taku-cp2a-user \
    lineage_scout_taku-cp2a-userdebug \
    lineage_scout_taku-cp2a-eng

