# Elwin, Barrier Between Worlds: [6th Job] An Erda That Didn't Exist Before (38602), the Erdas fight
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
sm.setSpeakerID(parentID)
if sm.hasQuest(SJ.NEW_ERDA):
    sm.warp(ERDA_SCENE, 0)
elif sm.hasQuestCompleted(SJ.MERGED_DIMENSION) and not sm.hasQuestCompleted(SJ.NEW_ERDA):
    fireNewErda()
else:
    sm.sendSayOkay("Lily's the one in charge here.")
sm.dispose()
