#
# Copyright (C) 2026 The LineageOS Project
#
# SPDX-License-Identifier: Apache-2.0
#

PRODUCT_MAKEFILES := \
    $(LOCAL_DIR)/lineage_scout.mk \
    $(LOCAL_DIR)/lineage_scout_taku.mk

# breakfast scout user -> lineage_scout-user. The Taku lunch target is
# lineage_scout_taku-userdebug (release-qualified form, when the tree requires
# one, uses the same release token as lineage_scout).
COMMON_LUNCH_CHOICES := \
    lineage_scout-user \
    lineage_scout-userdebug \
    lineage_scout-eng \
    lineage_scout_taku-user \
    lineage_scout_taku-userdebug \
    lineage_scout_taku-eng

