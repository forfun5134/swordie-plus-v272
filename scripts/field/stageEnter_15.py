from net.swordie.ms.constants import OzConstants
from net.swordie.ms.util import Util

ALICIA_SPEAKER = 2540000

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F15_Paused"):
        instance.addProperty("F15_Paused", True)
        instance.pauseTimer()

        if Util.succeedProp(OzConstants.F15_MEDAL_DROP_RATE):
            sm.dropItem(OzConstants.CAMPER_OF_OZ, -34, 141)

sm.lockDirection(True)
sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.setOverrideSpeakerTemplateID(ALICIA_SPEAKER)
sm.setParam(1)
sm.sendNext("You made it to floor 15. Your bull-headed perseverance is something all brainless folks should aspire towards.")
sm.sendSay("Take the medal at the lobby. I insist. Really.")
sm.sendSay("Keep it up and get to the final floor!")
sm.lockDirection(False)
