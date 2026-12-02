# Somewhere in the Temple exit.
from net.swordie.ms.world.field import StrangeOrnateChest

if sm.getFieldID() == StrangeOrnateChest.SHOP_FIELD:
    sm.warp(StrangeOrnateChest.exitField(chr))
sm.dispose()
