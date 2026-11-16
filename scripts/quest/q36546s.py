# 36546 [Dark Sea] False Reality
BOX_CLOSEABLE = 36
GRENDEL_THE_REALLY_OLD = 2580062
GRENDEL_THE_REALLY_OLD_3007164 = 3007164
SILENT_VALLEY = 993218067

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
sm.sendNext("#face0#I believe this marker has been imbued with #bmagic#k, though of what kind I cannot yet say. I am certain that it is the work of our host, however.")
sm.sendSay("#face0#The spell currently slumbers, but I believe that I can awaken it with a little magic of my own.")
sm.sendSay("#face0#If we can learn what kind of magic our so-called spirit wields, it may help us uncover her true identity.")
sm.setSpeakerType(4)
sm.setSpeakerID(GRENDEL_THE_REALLY_OLD_3007164)
if not sm.sendAskYesNo("#face0#Unless there's another course of action you would like to propose, I think we should take the risk.\r\n\r\n#b(*Accept to activate the artifact's magic.)"):
    sm.dispose()
sm.warp(SILENT_VALLEY)
sm.dispose()
