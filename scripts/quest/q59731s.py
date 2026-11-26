# 59731 [Stellar Detectives] Too Many Turtles - start: after Pg. 12 the detectives find the Nenne clones, then fight
# through them (scene map 867111033). GMS playthrough (Jaqdaw, "Stellar Detective 5", 1:40 to 3:08).
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111033)
sm.dispose()
