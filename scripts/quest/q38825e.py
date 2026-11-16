# 38825 [Heliseum] Trust Matters
EDEA = 3001000
PARAM_2 = 2

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("Did you get the amplifier from the Shadowdealers?")
sm.setParam(PARAM_2)
sm.sendSay("#b(Tell Edea what Tonero of the Shadowdealers said.)#k")
sm.setParam(0)
sm.sendSay("...Hmm, I see.")
sm.sendSay("The reason I didn't want to do business with the Shadowdealers was because they did business with the High Flora... And like you said, #rI thought they'd take advantage of the Nova war#k.")
sm.sendSay("I thought that if I wasn't careful, I might end up playing to their tricks and continuing the never-ending war.")
sm.sendSay("But if they're looking forward to the end of the war rather than taking advantage of it... Then #bthere's no reason to refuse trading#k. Doing business with them will help us anyway.")
sm.sendSay("I'll talk to the Nova council and decide how to handle the Shadowdealers. Thank you for your hard work.")
sm.completeQuest(parentID)
sm.giveExp(901678)
sm.dispose()
