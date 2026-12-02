# Operation Ultima (Event List tab 4, row 1, Participate): its quest, then the Ultima Report on window 1794.
from net.swordie.ms.client.character.ultima import UltimaEvent
from net.swordie.ms.connection.packet import EventListPacket

if not sm.hasQuestCompleted(102982) and not sm.hasQuest(102982):
    sm.startQuestNoCheck(102982)
if not sm.hasQuestCompleted(102982):
    # 102982 gates the Training Report's Event List row; opening the report is its completion
    sm.completeQuestNoCheck(102982)
    chr.write(EventListPacket.invalidate())
UltimaEvent.openReport(chr)
