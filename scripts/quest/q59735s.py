# 59735 [Stellar Detectives] An Undying Bond - start: normally entered straight from the fight of 59734; this reads the
# next page and plays the scene (enter_867111037) for a player who left in between (video part 6, 5:04 to 7:02)
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111037)
sm.dispose()
