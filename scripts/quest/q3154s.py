# Heart of a Lion (3154): Luden's thanks and the medal
LUDEN = 2161002

sm.setSpeakerID(LUDEN)
sm.sendNext("Thanks for all your help so far. Spending all that time in that spooky castle was getting me down... Without you, I was afraid I'd have to scrap the mission.")
if sm.sendAskAccept2("Take this. It's not much, but you earned it."):
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
    sm.sendNext("My heart is heavy even though I believe I chose the right path... But my loyalty has never changed for a moment. ")
    sm.sendPrev("I hope my king regains peace. ")
sm.dispose()
