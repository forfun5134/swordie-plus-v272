# [Hyper Blink] Use the New Power!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
MISSION_UI = 1562

sm.setSpeakerType(3)
sm.setColor(1)
sm.closeUI(MISSION_UI)
sm.completeQuest(parentID)
if sm.getQRValue(parentID, "step") != "done":
    sm.setQuestEx(parentID, "step", "done")
sm.hyperBlinkReward(parentID)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#I see that you've learned all of the #bHyper Skills#k currently availalbe for you!\r\nMake sure to learn some #bPassive Skills#k that suit your playstyle as well!")
sm.dispose()
