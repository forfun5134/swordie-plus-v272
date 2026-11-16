# Somewhere in the Collapsing Erda (993217491): the walk of [6th Job] The Faint Voice (38604)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
if chr.getInstance() is not None and sm.hasQuest(SJ.FAINT_VOICE):
    faintVoiceWalk()
elif chr.getInstance() is not None:
    sm.warp(SJ.COLLAPSING_2, 0)
sm.dispose()
