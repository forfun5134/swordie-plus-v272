# 59739 [Stellar Detectives] The Bounty of Friendship - start: Jett splits the bounty (scene map 867111038). As on GMS.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111038)
sm.dispose()
