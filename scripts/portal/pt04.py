# Limbo, Specters A and B (phase 1): the pit below the platforms. A fall adds Erosion (LimboInstanceHelper.onPitFall).
from net.swordie.ms.world.field.instance.instancehelper.boss import LimboInstanceHelper

inst = chr.getInstance()
helper = inst.getInstanceHelper() if inst is not None else None
if isinstance(helper, LimboInstanceHelper):
    helper.onPitFall(chr)
else:
    sm.debugChat("(Portal) Not coded. ID: {}, Field: {}".format(parentID, sm.getFieldID()))
sm.dispose()
