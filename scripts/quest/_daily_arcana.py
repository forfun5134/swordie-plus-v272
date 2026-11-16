# An Arcana daily quest handed in: completed and taken off for tomorrow, one of the daily entries used.

from net.swordie.ms.enums import DailyEntry
from net.swordie.ms.constants import QuestConstants
sm.completeQuestNoCheck(parentID)
chr.getQuestManager().removeQuest(parentID)
remainingTasks = sm.getRemainingDailyEntries(DailyEntry.Arcana)
sm.reduceDailyEntry(DailyEntry.Arcana)
remainingTasks = sm.getRemainingDailyEntries(DailyEntry.Arcana)
if remainingTasks <= 0:
    sm.createQuestWithQRValue(QuestConstants.ARCANA_COUNT_QUEST, "count=3")

sm.setSpeakerID(3003309) # Tree Spirits
sm.setParam(2)
sm.sendNext("#b(You gave the Tree Spirits the information you obtained from defeating the monsters.)#k")
sm.setParam(0)
sm.sendSay("You have " + str(QuestConstants.ARCANA_WEEKLY_AMOUNT -remainingTasks) + " tasks completed this week. Thanks to you, we're one step closer to understanding this place.")
