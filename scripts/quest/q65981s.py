# 65981 [Mo Xuan] Knowledge is Power (Feng, Candlewick Mountainside): defeat Yun Wu at the Small Temple. The script was
# missing; accepting takes you up to the temple with Yun Wu waiting (see _mo_xuan_bosses.py).
FENG = 9401348
if sm.questStartDialogue(parentID, FENG):
    BOSS_QUEST = parentID
    execfile("scripts/quest/_mo_xuan_bosses.py")
sm.dispose()
