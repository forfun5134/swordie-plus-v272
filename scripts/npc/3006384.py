# Goddess of Maple World, Deep Within Sol Erda: [6th Job] A New Age (38609), handed in to the Maple Administrator
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

AFTER_THE_FLOOD = 993217497

execfile("scripts/quest/_sixthjob.py")
sm.setSpeakerID(parentID)
if sm.hasQuestCompleted(SJ.INTO_SOL_ERDA) and not sm.hasQuest(SJ.NEW_AGE) and not sm.hasQuestCompleted(SJ.NEW_AGE):
    newAgeScene()
    sm.startQuest(SJ.NEW_AGE)
    sm.completeQuestNoCheck(SJ.NEW_AGE)
    sm.completeQuestNoCheck(SJ.ADVANCEMENT_DONE)
    sm.warp(AFTER_THE_FLOOD, 0)
elif sm.hasQuest(SJ.NEW_AGE):
    sm.completeQuestNoCheck(SJ.NEW_AGE)
    sm.completeQuestNoCheck(SJ.ADVANCEMENT_DONE)
    sm.warp(AFTER_THE_FLOOD, 0)
else:
    sm.sendSayOkay("Recover the Symbols through the gates of this place.")
sm.dispose()
