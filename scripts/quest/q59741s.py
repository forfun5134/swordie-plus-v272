# 59741 [Stellar Detectives] A Conspiracy, Continued - start. Quest.wz names no start script (selfComplete), but the server
# holds back a Stellar quest without one. The ending: the Space Pirate Commander wipes the detectives' memories (scene
# map 867111039). Video part 7, 7:03 to 8:46.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111039)
sm.dispose()
