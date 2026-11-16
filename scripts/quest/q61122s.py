# Master of Bushido (61122)
MEDAL_OF_THE_BUSHIDO = 1142490

if sm.hasItem(MEDAL_OF_THE_BUSHIDO) and not sm.hasQuestCompleted(parentID):
    sm.systemMessage("<Medal of the Bushido> has been awarded. ")
    sm.chatScript("<Medal of the Bushido> has been awarded.")
    sm.completeQuestNoRewards(parentID)
sm.dispose()
