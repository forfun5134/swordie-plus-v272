# The Horizon Portals of the three goddesses (quest 1461): GMS v272 opens each straight onto its Horizon map
BLESSINGS_OF_THE_GODDESS = 1461
HORIZONS = {100000201: 450000000, 400000001: 450000010, 105300000: 450000020}

horizon = HORIZONS.get(sm.getFieldID())
if horizon is None:
    sm.dispose()
if sm.hasQuest(BLESSINGS_OF_THE_GODDESS) or sm.hasQuestCompleted(BLESSINGS_OF_THE_GODDESS):
    sm.warp(horizon)
else:
    sm.chat("This path opens for the 5th job quest (level 200).")
sm.dispose()
