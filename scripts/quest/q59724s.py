# 59724 [Stellar Detectives] A Star is Born - start: the party follows the fur down the log walkways and Chase names
# the team (scene map 867111026). GMS playthrough (Jaqdaw, "Stellar Detective 4"), 7:06 to 9:46.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111026)
sm.dispose()
