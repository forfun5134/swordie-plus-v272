# 65986 [Mo Xuan] Fiendish Matron (Temple of the Devil Clan): she is the one behind all of this. The script was missing;
# accepting starts the fight (see _mo_xuan_bosses.py).
FIENDISH_MATRON = 9401352
if sm.questStartDialogue(parentID, FIENDISH_MATRON):
    BOSS_QUEST = parentID
    execfile("scripts/quest/_mo_xuan_bosses.py")
sm.dispose()
