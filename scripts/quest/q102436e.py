# [Hyper Blink] Ready For the 3rd Job Advancement?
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
sm.sendNext("#face0#Does your #b3rd Job Advancement#k feel different from the 2nd? \r\nEven if you feel stronger, there's always room for improvement.\r\nOf course, the 3rd Job Advancement isn't the end either... Hehehe.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#I have something to tell you about your skills, so come talk to me!")
sm.dispose()
