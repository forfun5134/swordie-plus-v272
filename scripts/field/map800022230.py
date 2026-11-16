# Grieving Grotto : Corridor 3 (800022230)
INFILTRATE_THE_GRIEVING_GROTTO = 58748
UNDER_COVER = "underCover"
STEP = "4"

if not sm.hasQuest(INFILTRATE_THE_GRIEVING_GROTTO):
    sm.dispose()
sm.setQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER, STEP)
sm.dispose()
