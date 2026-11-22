# Operation Ultima (Event List 4/1, Participate): its quest, then the Ultima Report on window 1794.
from net.swordie.ms.client.character.ultima import UltimaEvent

if not sm.hasQuestCompleted(102982) and not sm.hasQuest(102982):
    sm.startQuestNoCheck(102982)
UltimaEvent.open(chr, UltimaEvent.REPORT)
