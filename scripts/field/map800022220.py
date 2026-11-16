# Grieving Grotto : Corridor 2 (800022220)
INFILTRATE_THE_GRIEVING_GROTTO = 58748
UNDER_COVER = "underCover"
STEP = "3"

if not sm.hasQuest(INFILTRATE_THE_GRIEVING_GROTTO):
    sm.dispose()
sm.setQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER, STEP)
sm.dispose()
