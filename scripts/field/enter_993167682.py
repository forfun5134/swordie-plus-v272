# 993167682 Downtown Black Market: the performance of [Heliseum] A Time to Celebrate (38859); the quest starts after it.
DOWNTOWN_BLACK_MARKET = 401040000
QUEST = 38859

if sm.hasQuestCompleted(38858) and not sm.hasQuest(QUEST) and not sm.hasQuestCompleted(QUEST):
    sm.startQuest(QUEST)
    sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
