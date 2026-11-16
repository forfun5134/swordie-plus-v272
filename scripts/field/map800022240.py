# Grieving Grotto : Audience Chamber (800022240)
BOX_FLIP = 57
INFILTRATE_THE_GRIEVING_GROTTO = 58748
UNDER_COVER = "underCover"
STEP = "5"

if not sm.hasQuest(INFILTRATE_THE_GRIEVING_GROTTO):
    sm.dispose()
if sm.getQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER) == STEP:
    sm.dispose()
sm.setQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER, STEP)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(Looks like the Audience Chamber is deserted for now...)")
sm.sendPrev("(But you should hurry. Someone could come in at any moment!)")
sm.dispose()
