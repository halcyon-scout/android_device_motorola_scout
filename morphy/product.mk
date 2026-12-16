# SPDX-License-Identifier: Apache-2.0
# Set before lunch. The pilot uses the separately installed Morphy client.
SCOUT_MORPHY ?= false
ifeq ($(SCOUT_MORPHY),true)
ifeq ($(filter eng userdebug,$(TARGET_BUILD_VARIANT)),)
$(error SCOUT_MORPHY requires an eng or userdebug build during the pilot)
endif
ifneq ($(filter true,$(SCOUT_TAKU)),)
$(error Morphy pilot requires regular Scout)
endif
ifeq ($(wildcard packages/apps/MorphyHost/host/Android.bp),)
$(error Missing packages/apps/MorphyHost/host/Android.bp)
endif
ifeq ($(wildcard packages/apps/MorphyHost/renderer/Android.bp),)
$(error Missing packages/apps/MorphyHost/renderer/Android.bp)
endif
PRODUCT_PACKAGES += MorphyHost
ifneq ($(wildcard packages/apps/MorphyHost/fixture/Android.bp),)
PRODUCT_PACKAGES_DEBUG += MorphyDisplayFixture
endif
else ifneq ($(SCOUT_MORPHY),false)
$(error SCOUT_MORPHY must be true or false)
endif
