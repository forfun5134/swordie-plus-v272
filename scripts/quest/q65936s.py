# 65936 Nightmares Made Real - Xiao Xiao. The ruins scene of Scenes Unknown starts it (875003016); this start plays
# the scenes that hand it in, from Mo Xuan waking up (875003017)
XUANSHAN_SCHOOL_RUINS = 875003017

if not sm.hasQuestCompleted(parentID):
    if not sm.hasQuest(parentID):
        sm.startQuest(parentID)
    sm.warp(XUANSHAN_SCHOOL_RUINS)
sm.dispose()
