# Portal script muk_0107_0108: Candlewick Mountainside (875000107, goUp) up to the Small Temple (875000108, goDown).
# The script was missing, so the Mo Xuan story could not reach the temple. While [Mo Xuan] Knowledge is Power (65981)
# is in progress you get your own temple with Yun Wu to defeat (see _mo_xuan_bosses.py).
SMALL_TEMPLE = 875000108
KNOWLEDGE_IS_POWER = 65981

if sm.hasQuest(KNOWLEDGE_IS_POWER):
    BOSS_QUEST = KNOWLEDGE_IS_POWER
    execfile("scripts/quest/_mo_xuan_bosses.py")
else:
    sm.warp(SMALL_TEMPLE, 1)
sm.dispose()
