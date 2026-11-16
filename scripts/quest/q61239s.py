# Cacophonous Kanna (61239)
CACOPHONOUS_KANNA = 1142507

if sm.hasItem(CACOPHONOUS_KANNA) and not sm.hasQuestCompleted(parentID):
    sm.systemMessage("<Cacophonous Kanna> has been awarded. ")
    sm.chatScript("<Cacophonous Kanna> has been awarded.")
    sm.completeQuestNoRewards(parentID)
sm.dispose()
