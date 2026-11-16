# Unfamiliar Erda 3 (993217493): the voice scene of [6th Job] Goddess Inside Erda (3) (38607)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
if chr.getInstance() is not None and sm.hasQuest(SJ.GODDESS_3):
    unfamiliarErda3()
elif chr.getInstance() is not None:
    sm.warp(SJ.COLLAPSING_3, 0)
sm.dispose()
