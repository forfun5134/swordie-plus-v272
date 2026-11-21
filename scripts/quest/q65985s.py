# 65985 [Mo Xuan] Servant of the Devil Clan (Yun Wu, Temple of the Devil Clan): Yun Wu won't get away this time. The
# script was missing; accepting starts the fight (see _mo_xuan_bosses.py).
YUN_WU = 9401351
if sm.questStartDialogue(parentID, YUN_WU):
    BOSS_QUEST = parentID
    execfile("scripts/quest/_mo_xuan_bosses.py")
sm.dispose()
