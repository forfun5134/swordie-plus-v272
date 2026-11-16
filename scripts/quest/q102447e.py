# [Hyper Blink] The Might of the Elite Boss!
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
sm.sendNext("#face0#That was a bit of a challenge, wasn't it? But I knew you had it under control.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Full discolure, that #rElite Boss#k you just fought was weaker than normal. When you face one in the wild, it's gonna be a slobberknocker!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you defeat an #rElite Boss#k outside the hat, you'll earn EXP Orbs and #b#i2433834:# #t2433834:##k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#The #b#i2433834:# #t2433834:# from an #bElite Boss#k can only be used in the #b24 hours#k after receiving it, so seize the moment!")
sm.dispose()
