# 59714 [Stellar Detectives] Traces of Mana - start: the detectives plan their next step in Henesys (867111013)
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111013)
sm.dispose()
