# A medal quest: a class's job medal comes from JobMedalModule; the others start and finish when medal fits.
from net.swordie.ms.client.character import JobMedalModule

JobMedalModule.check(chr)
if not sm.hasQuestCompleted(parentID) and not JobMedalModule.isJobMedalQuest(parentID) and sm.canHold(medal):
    sm.chatScript("You have earned a new medal.")
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
