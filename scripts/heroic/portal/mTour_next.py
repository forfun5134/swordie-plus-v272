from net.swordie.ms.world.field.instance.instancehelper import MapleTourInstanceHelper
instance = chr.getInstance()
if instance is not None and isinstance(instance.getInstanceHelper(), MapleTourInstanceHelper):
    instance.getInstanceHelper().next(chr)
sm.dispose()
