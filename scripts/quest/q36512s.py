# 36512 [Cygnus Knights] Urgent Mission (Neinheart)
BOX_CLOSEABLE = 36
NEINHEART = 1541133
QUEST_ALERT = 1099
HELIOS_TOWER_2ND_FLOOR = 222020100

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0##h0#, it's been some time. You've grown stronger. Excellent.")
sm.sendSay("#face0#I called you in haste because I have a mission for you. An urgent mission, requiring both #bspeed and discretion#k.")
sm.sendSay("#face0#Normally, I'd assign this to the Chief Knights, but all of them are already deployed elsewhere.")
sm.sendSay("#face0#Therefore, on #bEckhart#k's recommendation, I leave it to you.")
sm.sendSay("#face0#The objective, at least, is simple. Go #bHelios Tower Library#k and retrieve a certain #bbook#k from Wiz the Librarian.")
sm.sendSay("#face0#Why is that urgent, you may ask? Because it's #bno ordinary book#k.")
sm.sendSay("#face0#I'm afraid there's no time to elaborate. Please, set out with all haste.")
if sm.sendAskAccept2("#face0#If you're ready, I can send you to the library at once.\r\n\r\n#b(* If you accept, you will move to the entrance of the library.)"):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.warp(HELIOS_TOWER_2ND_FLOOR)
sm.dispose()
