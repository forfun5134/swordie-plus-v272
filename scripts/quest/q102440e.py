# [Hyper Blink] Look Good, Feel Good!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
MISSION_UI = 1562
GUIDE_UI = 1561

sm.setSpeakerType(3)
sm.setColor(1)
sm.closeUI(MISSION_UI)
sm.completeQuest(parentID)
if sm.getQRValue(parentID, "step") != "done":
    sm.setQuestEx(parentID, "step", "done")
sm.hyperBlinkReward(parentID)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Beautiful! You've saved a look to your Beauty Salon!\r\nThere are all sorts of fashions to try out beyond what we've discussed here, so get creative and find the style that's right for you!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Next up are some missions to make you more powerful! Let's dive right in.")
sm.openUI(GUIDE_UI)
sm.dispose()
