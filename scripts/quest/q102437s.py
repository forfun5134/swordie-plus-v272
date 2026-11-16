# [Hyper Blink] Transfer the Skills You've Honed!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
LINK_SKILL_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-link-skill-igv"

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#This time, I'll teach you about Link Skills!\r\nIf you want to see the guide, press #b#eYes#k#n. If you're already familiar with them, press #b#eNo#k#n!")
if answer:
    sm.playWebVideoAndWait(LINK_SKILL_VIDEO)
sm.setQuestEx(parentID, "step", "done")
sm.completeQuestNoCheck(parentID)
sm.hyperBlinkNotice(parentID)
sm.dispose()
