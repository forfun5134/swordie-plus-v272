# [Silent Crusade] Maha's Request - end
execfile("scripts/quest/_silent_crusade.py")

say(MAHA, "Did you get the #t4033080#?", NOT_CANCELLABLE)
say(MAHA, "#bHere you go. Is that enough?", PLAYER_SPEAKS)
say(MAHA, "Yeah, now if I can regain my strength here...", NOT_CANCELLABLE)
if sm.completeQuest(parentID):
    sm.systemMessage("The Polearm has been restored and Maha's power flows again!")
    say(MAHA, "I'm not yet fully recovered, but I'm feeling a lot stronger already. I'm going to go with my master to Rien Island for now. I was hoping to see #p2144006# one more time, but I'll have to settle for sending my greetings along with you.", NOT_CANCELLABLE)
    say(MAHA, "#bWho is #p2144006#?", 3)
    say(MAHA, "He's the King of Onyx Dragons. He should be behind that portal to the right. Don't worry about his size, he's a real softy. Tell him I said hello, okay? We've got to go!", NOT_CANCELLABLE)
    say(MAHA, "Don't forget to say hello to #p2144006#!")
    sm.createQuestWithQRValue(POLEARM_RESTORED, "1")
sm.dispose()
