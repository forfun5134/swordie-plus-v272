# 59704 [Stellar Detectives] Where's Tutu? - start
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111002)
sm.dispose()
