# Grieving Grotto : Entryway (800022200)
BOX_FLIP = 57
INFILTRATE_THE_GRIEVING_GROTTO = 58748
UNDER_COVER = "underCover"
STEP = "1"

if not sm.hasQuest(INFILTRATE_THE_GRIEVING_GROTTO):
    sm.dispose()
sm.setQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER, STEP)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendSayOkay("(We need to sneak our way past all of the patrols.)")
sm.dispose()
