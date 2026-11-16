# Yin and Yang (61123)
YIN_AND_YANG = 1142506

if sm.hasItem(YIN_AND_YANG) and not sm.hasQuestCompleted(parentID):
    sm.systemMessage("<Yin and Yang> has been awarded. ")
    sm.chatScript("<Yin and Yang> has been awarded.")
    sm.completeQuestNoRewards(parentID)
sm.dispose()
