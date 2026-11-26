# 59740 [Stellar Detectives] The Galaxy's Finest - start: the party decides to go on, and Chase's theme song (scene map
# 867111039). Video part 7, 4:34 to 5:26 (the video's frames resume at 6:51).
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111039)
sm.dispose()
