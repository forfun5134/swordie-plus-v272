# 59738 [Stellar Detectives] Walk the Plank - start: the interrogation of the captured pirates (scene map 867111038).
# Video part 7, 1:46 to 3:43.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111038)
sm.dispose()
