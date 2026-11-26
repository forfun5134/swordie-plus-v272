# 59721 [Stellar Detectives] Tears of a Dragon - start: the detectives meet Zen in Ellin Forest. A chain of four scene
# maps: 867111021 (Jett's plan, Zen spotted), 867111024 (Zen's story), 867111022 (flashback: Zen and Lingling),
# 867111025 (back on the treetop, Zen joins; clears the quest). GMS playthrough (Jaqdaw, "Stellar Detective 4"), 1:04 to 4:41.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111021)
sm.dispose()
