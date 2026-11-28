# 59738 [Stellar Detectives] Walk the Plank - start: the interrogation of the pirates they caught (scene map 867111038).
# As on GMS.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111038)
sm.dispose()
