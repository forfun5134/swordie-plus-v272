# [Hyper Blink] The Next Big Step, 2nd Job Advancement!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
HAT_MENU = 1147

sm.setSpeakerType(3)
sm.setColor(1)
sm.startQuest(parentID)
sm.setQuestEx(parentID, "step", "1")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Does it seem like the skills you used while reaching #bLv. 30#k are starting to fall behind?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Would you like to try using #ba wider range of powerful skills#k through your\r\n#b2nd Job Advancement#k? The #b2nd Job Advancement#k is just the beginning, but it's a huge step forward!")
sm.highlightUI(HAT_MENU, 0, 0, 122, 38)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#How do you get a Job Advancement? Simple! Leave the hat by clicking the #bExit#k button\r\nat the top right, then open the #bMaple Guide (F1)#k to proceed to the\r\n#bJob Advancement quest#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#After you finish your #b2nd Job Advancement#k, you can head to the\r\n#fEffect/BasicEff.img/MainNotice/Event/Default/0# #bEvent List#k and press\r\n#bHyper Blink#k to #bfast travel#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#After completing the Job Advancement, #btalk to me#k via the Event List to return here!")
sm.clearUIHighlights()
sm.dispose()
