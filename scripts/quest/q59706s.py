# 59706 [Stellar Detectives] Canvassing the Neighborhood - start
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111003)
sm.dispose()
