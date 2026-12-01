# Fox's Best Friend (38262): "A medal to celebrate your 4th Job Advancement as Shade". Starts by itself after the 4th
# job quest (38193) for a Shade without the medal (Check.img: item 1143364 not held). Its completion waits on a
# placeholder flag (record 901000, dummy = 1) that only its script sets, and Act.img has no reward: the script is what
# hands over the medal, as the other job medal quests here do (q29900s.py).
MEDAL = 1143364
if not sm.hasQuestCompleted(parentID) and not sm.hasItem(MEDAL) and sm.canHold(MEDAL):
    if not sm.hasQuest(parentID):
        sm.startQuest(parentID)
    sm.giveItem(MEDAL)
    sm.completeQuestNoCheck(parentID)
sm.dispose()
