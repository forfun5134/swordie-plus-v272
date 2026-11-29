# Operation Ultima (Event List tab 4, row 4, Participate): its quest, then Shadow Bounties on window 1726.
from net.swordie.ms.client.character.ultima import UltimaEvent

if not sm.hasQuestCompleted(506229) and not sm.hasQuest(506229):
    sm.startQuestNoCheck(506229)
UltimaEvent.open(chr, UltimaEvent.BOUNTIES)
