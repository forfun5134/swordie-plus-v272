# Limbo, Specters A and B (phase 1): the area below the platforms (USER_PORTAL_AREA_REQUEST). A fall puts the player
# back on a platform and adds Erosion (LimboInstanceHelper.onAreaPitFall).
from net.swordie.ms.world.field.instance.instancehelper.boss import LimboInstanceHelper

inst = chr.getInstance()
helper = inst.getInstanceHelper() if inst is not None else None
if isinstance(helper, LimboInstanceHelper):
    helper.onAreaPitFall(chr)
else:
    sm.debugChat("(Portal) Not coded. ID: {}, Field: {}".format(parentID, sm.getFieldID()))
sm.dispose()
