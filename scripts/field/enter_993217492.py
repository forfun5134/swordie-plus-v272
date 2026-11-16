# Unfamiliar Erda 2 (993217492): the voice scene of [6th Job] Goddess Inside Erda (2) (38605)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
if chr.getInstance() is not None and sm.hasQuest(SJ.GODDESS_2):
    unfamiliarErda2()
elif chr.getInstance() is not None:
    sm.warp(SJ.COLLAPSING_2, 0)
sm.dispose()
