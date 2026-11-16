# Pearl Oyster (2430025), Mirror World Henesys
PEARL = 4033821

sm.setSpeakerID(2430025)
if sm.sendAskYesNo("#b(A beautiful #p2430025# contains a #t4033821# that glows softly. Should you take it or not?)"):
    sm.giveItem(PEARL)
sm.dispose()
