# [Hyper Blink] Unlock Your Hidden Potential!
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
sm.sendNext("#face0#You've used the #i2631913:# #b#t2631913:##k to gain Honor EXP!\r\nDon't forget that Honor EXP is used to reset Abilities!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#As the Ability's rank increases, #bmore and more useful bonus perks#k can appear.\r\nI wish you luck!")
sm.dispose()
