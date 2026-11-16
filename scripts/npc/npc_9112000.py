# Bunbuku Tanuki (9112000): the sign of life on Raccoon Hilltop that ends Into the Wilds
INTO_THE_WILDS = 58723
CLEAR_EXP = 5377700
RACCOON_HILLTOP = 800020004

if not sm.hasQuestCompleted(INTO_THE_WILDS):
    sm.completeQuestNoCheck(INTO_THE_WILDS)
    sm.showClearStageExpWindow(CLEAR_EXP)
sm.warp(RACCOON_HILLTOP)
sm.dispose()
