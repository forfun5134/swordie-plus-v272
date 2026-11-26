# 59723 [Stellar Detectives] Tiger Trackers - end: with 5 Strange Animal Fur the party reads the trail (scene map
# 867111021, which finishes the quest). GMS playthrough (Jaqdaw, "Stellar Detective 4"), 6:41 to 6:52. The lines the
# earlier version had here (Zen, "I found fur belonging to Lingling...", and Hayato, "Shall we go then?") belong to
# Tears of a Dragon (59721, 4:27 to 4:38) and now play in its last scene.
execfile("scripts/quest/_stellar.py")

STRANGE_ANIMAL_FUR = 4034893

if sm.hasQuest(parentID) and sm.hasItem(STRANGE_ANIMAL_FUR, 5):
    rememberReturnMap()
    sm.warp(867111021)
sm.dispose()
