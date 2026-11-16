# [Hyper Blink] Equip Your Way to Victory!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
ORDINARY_NECKLACE = 1122444
MISSION_UI = 1562

sm.setSpeakerType(3)
sm.setColor(1)
sm.giveItem(ORDINARY_NECKLACE, 1)
sm.setQuestEx(parentID, "ruc", "0")
sm.startQuest(parentID)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Now, let me teach you about #bStar Force enhancement#k!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#I just gave you #b#i1122444:# #t1122444:##k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Click the #rEnhancement button#k at the bottom right of your inventory, then in the #rStar Force tab#k, reach #b8 stars#k.")
sm.setQuestEx(parentID, "step", "skip")
sm.openUI(MISSION_UI)
sm.moveUI(MISSION_UI, 30, 150)
sm.dispose()
