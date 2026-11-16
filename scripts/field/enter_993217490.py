# Unfamiliar Erda 1 (993217490): the voice scene of [6th Job] Goddess Inside Erda (1) (38603)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
if chr.getInstance() is not None and sm.hasQuest(SJ.GODDESS_1):
    unfamiliarErda1()
elif chr.getInstance() is not None:
    sm.warp(SJ.COLLAPSING_1, 0)
sm.dispose()
