# 59740 [Stellar Detectives] The Galaxy's Finest - start: the party decides to go on, and Chase's theme song (scene map
# 867111039). As on GMS; the end of the song is not known yet.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111039)
sm.dispose()
