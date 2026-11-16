# Protecting Surl uses the instance lifecycle for its timer, completion record, and return warp.
# InstanceHelperFactory selects ProtectSurlInstanceHelper for the Park Corner.
PARK_CORNER = 931000441


def protectSurl():
    sm.warpInstanceIn(PARK_CORNER, 0)
