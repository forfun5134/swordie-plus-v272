from net.swordie.ms.world.field.instance.instancehelper import MapleTourInstanceHelper
if chr.getInstance() is not None and isinstance(chr.getInstance().getInstanceHelper(), MapleTourInstanceHelper):
    sm.chat("Defeat every monster, then use the next-stage portal.")
sm.dispose()
