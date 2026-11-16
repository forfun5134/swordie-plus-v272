# Lily, Barrier Between Worlds: [6th Job] Merged Dimension (38601)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
sm.setSpeakerID(parentID)
if sm.hasQuest(SJ.MERGED_DIMENSION):
    if sm.isComplete(SJ.MERGED_DIMENSION):
        boxSpeaker(LILY, BOX_CLOSEABLE, 1)
        sm.sendNext("#face2#Are you okay, #h0#?")
        if sm.completeQuest(SJ.MERGED_DIMENSION):
            fireNewErda()
elif not sm.hasQuestCompleted(SJ.MERGED_DIMENSION):
    sm.warp(SJ.INTRO_SCENE, 0)
elif sm.hasQuestCompleted(SJ.MERGED_DIMENSION) and not sm.hasQuestCompleted(SJ.NEW_ERDA):
    sm.sendSayOkay("Elwin has been watching these Erdas. Talk to him.")
else:
    sm.sendSayOkay("The two worlds have become one... Be careful out there.")
sm.dispose()
