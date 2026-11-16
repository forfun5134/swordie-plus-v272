# [Hyper Blink] (Lv. 100) Once More into the Hunt!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
HUNT_GOAL = 100

sm.setSpeakerType(3)
sm.setColor(1)
if chr.getLevel() >= HUNT_GOAL:
    sm.completeQuestNoCheck(parentID)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendNext("#face0#You've already reached level 100!\r\nLet's move on to the next step!")
else:
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendNext("#face0#You're going to go on a hunt with the skills you learned via your 3rd Job Advancement!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0##rIf you haven't learned a skill yet#k, I recommend you do so BEFORE you start hunting.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Link Skills are interesting, but I hope you haven't forgotten about all your new skills!\r\nLevel yourself #bup to Lv. 100#k!")
    sm.setParam(BOX_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if sm.sendAskYesNo("#face0#What say we start right away?\r\n\r\n#r* Upon accepting, multiple monsters will spawn."):
        sm.startQuest(parentID)
        sm.setQuestEx(parentID, "step", "1")
        sm.hyperBlinkMission(parentID)
sm.dispose()
