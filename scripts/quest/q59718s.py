# 59718 [Stellar Detectives] A Space-Gun for Hire - start: after Pg. 7, the diary scene in Perion (867111016) where the
# detectives ask Jett to join them. The quest stays in progress (collect 20 Valuable Loot); q59718e completes it.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111016)
sm.dispose()
