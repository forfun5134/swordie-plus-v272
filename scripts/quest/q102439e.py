# [Hyper Blink] Behold the 4th Job Advancement!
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
sm.sendNext("#face0#With your #b4th Job Advancement#k, you look like quite the hero!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Now let's try to grow through other means besides Job Advancements.")
sm.dispose()
