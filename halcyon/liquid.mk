# SPDX-License-Identifier: Apache-2.0
# Absence of either optional private profile selects the lightweight UI.
scout_liquid_kernel_root := $(if $(wildcard device/motorola/scout-kernel/kernel),device/motorola/scout-kernel,device/motorola/scout/prebuilts)
scout_liquid_module_order := $(strip $(shell cat device/motorola/scout/modules.load.vendor_ramdisk))
scout_liquid_kernel_profile :=
scout_liquid_vendor_profile :=
-include $(scout_liquid_kernel_root)/scout-liquid-kernel.mk
-include vendor/motorola/scout/scout-liquid-vendor.mk

ifeq ($(scout_liquid_kernel_profile)/$(scout_liquid_vendor_profile),mt6878-nt37706-vtdr6126a/mt6878-mali)
PRODUCT_COPY_FILES += \
    device/motorola/scout/halcyon/scout-liquid.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/permissions/scout-liquid.xml
endif
