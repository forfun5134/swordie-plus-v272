# 23109 The First Mission (Mechanic) - end
# The record 23129 = 1 opens Eliminate the Patrol Robots (23110 Check.img infoNumber/infoex), set just before the
# completion as GMS does and as the Blaster's First Mission (q23171e) already does.
sm.createQuestWithQRValue(23129, "1")
sm.tryCompleteQuest(parentID)
sm.dispose()
