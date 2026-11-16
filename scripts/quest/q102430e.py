# [Hyper Blink] What Skills Do You Have?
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
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#You will gain Skill Points every time you level up.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Since you've learned about #bSkill Points#k and how to #blevel up Skills#k, make sure to remember what you've learned, and work toward mastery!")
sm.dispose()
