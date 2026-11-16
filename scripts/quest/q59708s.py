# 59708 [Stellar Detectives] Garbage in the Wind - start
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111005)
sm.dispose()
