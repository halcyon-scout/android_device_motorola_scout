# SPDX-License-Identifier: Apache-2.0
# Kati reads product and board configuration in separate passes.
# Always pair the same WLAN image with the corresponding apps and policy.
SCOUT_SCOUTDROP ?= false
SCOUT_CSOT_HDR ?= false
ifneq ($(words $(filter true false,$(SCOUT_SCOUTDROP) $(SCOUT_CSOT_HDR))),2)
$(error SCOUT_SCOUTDROP and SCOUT_CSOT_HDR must be true or false)
endif
