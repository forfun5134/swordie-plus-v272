# Somewhere in the Dwindling Torrent (993217494): the goddesses gather, ending [6th Job] Goddess Inside Erda (3) (38607)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

execfile("scripts/quest/_sixthjob.py")
if chr.getInstance() is not None and sm.hasQuest(SJ.GODDESS_3):
    dwindlingScene()
elif chr.getInstance() is not None:
    sm.warp(SJ.DWINDLING, 0)
sm.dispose()
