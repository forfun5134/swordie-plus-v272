# 38819 [Heliseum] Petulant Eurenth the Sage 
EURENTH = 3001002

sm.setSpeakerType(4)
sm.setSpeakerID(EURENTH)
sm.sendNext("Hmph! Who are you? You don't look like a Nova. But you aided Operation Free Heliseum?")
sm.sendSay("I've always said it's essential to join forces with other races. I guess they're finally following my advice. That's the only way to reclaim anything. ")
sm.sendSay("So, what can I do for you? Sure I know #bhow to restore the Blue Dragon Cannon#k. But I can't reveal that information to just anyone. ")
sm.sendSay("If you really want to know, you're gonna have to pass my #btest#k first. ")
sm.startQuest(parentID)
sm.completeQuest(parentID)
sm.giveExp(808401)
sm.dispose()
