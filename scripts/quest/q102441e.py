# [Hyper Blink] Equip Your Way to Victory!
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
sm.sendNext("#face0#Have you used up the remaining #bscroll count#k? Using a #bscroll#k for enhancement\r\ntypically requires #bSpell Traces#k, but there are also cases where you can\r\n#bdirectly use a scroll item#k for enhancement.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Don't feel too bad if you've made a mistake with your enhancement.\r\nIf you use an #bInnocence Scroll#k or an #bArk Innocence Scroll#k,\r\n#byou can always revert the enhancements!#k")
sm.dispose()
