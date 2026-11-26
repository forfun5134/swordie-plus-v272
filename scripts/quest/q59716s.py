# 59716 [Stellar Detectives] Rousing Revelations - start: after Pg. 6, the diary scene in Perion (867111015) where the
# detectives meet Jett (GMS playthrough, "Stellar Detective 3", 1:07 to 3:07)
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111015)
sm.dispose()
