# 65517 [The Asura Crisis] Oda's Fortress - start (Yamanaka Yukimori, auto start once 65510 is done)
execfile("scripts/quest/_asura.py")

if not ask(YUKIMORI, "Will you travel to #bMomijigaoka#k now to hear the details?"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(SAKUNOS_CAMP)
sm.dispose()
