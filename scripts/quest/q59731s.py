# 59731 [Stellar Detectives] Too Many Turtles - start: after Pg. 12 the detectives find the Nenne clones, then fight
# through them (scene map 867111033). As on GMS.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111033)
sm.dispose()
