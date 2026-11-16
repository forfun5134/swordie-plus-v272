# 32160 [Riena Strait] Get it Strait - start
LILIN = 1201000
RIEN = 140000000

sm.setSpeakerID(LILIN)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(LILIN)
sm.sendNext("...Do you have some time to spare? We have a problem in the Riena Strait that's getting out of control, and we're looking for anyone who could help.")
sm.sendSay("#b(* The #rRiena Strait#b is a special theme dungeon. It has a max level of #rLv. 59#b, and enemies near your level will be provided accordingly.)#k")
if sm.getFieldID() == RIEN:
    if not sm.sendAskYesNo("Since you're already nearby, do you think you could come help me with something?"):
        sm.dispose()
    sm.sendNext("Thanks! Give me a bit to gather my thoughts.")
    sm.startQuest(parentID)
    sm.dispose()
if not sm.sendAskYesNo("If you think you can help, please head to Rien immediately!\r\n\r\n#b#e(Press Accept to move to Rien.)#n#k"):
    sm.dispose()
sm.sendNext("I'll be waiting at Rien.")
sm.startQuest(parentID)
sm.warp(RIEN)
