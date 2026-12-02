from net.swordie.ms.constants import OzConstants
from net.swordie.ms.util import Util


instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F5_Paused"):
        instance.addProperty("F5_Paused", True)
        instance.pauseTimer()

        if Util.succeedProp(OzConstants.F5_MEDAL_DROP_RATE):
            sm.dropItem(OzConstants.TOURIST_OF_OZ, -34, 141)

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue(OzConstants.EARLY_FLOOR_TITLE.format(5), True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)