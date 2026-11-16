# 38832 [Heliseum] Edea's Magical Surprise
PARAM_2 = 2
PATH_TO_CITY_CENTER = 993167610

sm.setSpeakerType(3)
sm.setParam(PARAM_2)
if not sm.sendAskYesNo("#b(Let's continue to drive the Specters into the valley in front of Heliseum Downtown. The next stage of the plan will soon be underway.)"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(PATH_TO_CITY_CENTER)
sm.dispose()
