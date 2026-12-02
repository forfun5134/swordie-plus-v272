from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType
from net.swordie.ms.util import Util

side = "Right" if Util.getRandomBool() else "Left"
other_side = "Left" if side == "Right" else "Right"

instance = chr.getInstance()
if instance is not None:
    instance.addProperty(OzConstants.F4_CUR_SIDE, side)
    instance.addProperty(OzConstants.F4_BALANCE_POINTS, 0)

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue(OzConstants.EARLY_FLOOR_TITLE.format(4), True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
sm.teleportInSceneAbovePortal(OzConstants.INTRO_PORTAL_ID, OzConstants.INTRO_SCENE_TELEPORT_RISE)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Balance out the monster count on both sides.", WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
sm.progressMessageFont("The tower is losing its balance. Eliminate monsters on the {}.".format(other_side.lower()))