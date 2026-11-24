# [Hotel Arcus] 'Til We Meet Again (38120) done: the 'Slow and Steady' title medal (1143244). Its title quest (38121)
# is what Karote's A New Mission (38201) and Odium's Contact from Edelstein (38301) ask for; it only completes while
# the medal is held, and nothing else gives the medal. The Arcus Sacred Symbol comes with it, once.
MEDAL = 1143244
SYMBOL = 1713001  # Sacred Symbol: Arcus; Quest.wz Act is empty, so the script gives it

if not sm.hasQuestCompleted(38121):
    if not sm.hasItem(MEDAL) and sm.canHold(MEDAL):
        sm.giveItem(MEDAL)
    if not sm.hasItem(SYMBOL) and sm.canHold(SYMBOL):
        sm.giveItem(SYMBOL)
    sm.completeQuestNoRewards(38121)
sm.dispose()
