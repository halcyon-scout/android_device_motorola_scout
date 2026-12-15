#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# Lean Google apps from MindTheGapps (vendor/gapps, branch cinnamonbun = Android 17).
# Only what Google sign-in, Play services/Store, contacts/calendar sync and restore need.
# Dropped on purpose (install from Play if wanted): Velvet (Google app), SpeechServicesByGoogle,
# talkback, Wellbeing, MarkupGoogle_v2, AndroidAutoStub, GoogleFeedback, PrebuiltExchange3Google.

# Stop during product configuration if the required manifest project is incomplete.
$(foreach bp,vendor/gapps/arm64/Android.bp vendor/gapps/common/Android.bp vendor/gapps/overlay/GmsOverlay/Android.bp,\
    $(if $(wildcard $(bp)),,$(error Scout requires $(bp). Sync vendor/gapps from the Scout manifest)))

PRODUCT_SOONG_NAMESPACES += \
    vendor/gapps/arm64 \
    vendor/gapps/common \
    vendor/gapps/overlay

PRODUCT_PACKAGES += \
    com.google.android.gmssystem.prodvic \
    Phonesky \
    SetupWizard \
    GoogleServicesFramework \
    GooglePartnerSetup \
    GoogleRestore \
    GoogleCalendarSyncAdapter \
    GoogleContactsSyncAdapter \
    libjni_latinimegoogle \
    com.google.android.dialer.support

# Permissions, sysconfig, init and overlays the above need.
# gms_fsverity_cert.der is installed under /product, but FontManager trusts only
# config_fontManagerServiceCerts. ScoutGmsFontCertOverlay adds that one certificate.
PRODUCT_PACKAGES += \
    allowed_apex_com.google.android.gmssystem.xml \
    com.google.android.dialer.support.xml \
    d2d_cable_migration_feature.xml \
    default-permissions-google.xml \
    default-permissions-mtg.xml \
    gapps.rc \
    gms_fsverity_cert.der \
    ScoutGmsFontCertOverlay \
    google-hiddenapi-package-allowlist.xml \
    google.xml \
    privapp-permissions-google-product.xml \
    privapp-permissions-google-system_ext.xml \
    privapp-permissions-mtg.xml \
    sysconfig-mtg.xml \
    GmsOverlay \
    GmsSettingsOverlay \
    GmsSettingsProviderOverlay \
    GmsSetupWizardOverlay \
    ScoutGoogleSetupWizardOverlay
