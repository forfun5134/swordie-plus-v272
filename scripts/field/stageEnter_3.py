from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F3_Inited"):
        instance.addProperty("F3_Inited", True)
        instance.addProperty(OzConstants.F3_EGG_PROP, 0)

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue(OzConstants.EARLY_FLOOR_TITLE.format(3), True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
sm.teleportInSceneAbovePortal(OzConstants.INTRO_PORTAL_ID, OzConstants.INTRO_SCENE_TELEPORT_RISE)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Collect {} Ancient Turtle Eggs.".format(OzConstants.F3_EGG), WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)