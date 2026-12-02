from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue(OzConstants.EARLY_FLOOR_TITLE.format(1), True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
sm.teleportInSceneAbovePortal(OzConstants.INTRO_PORTAL_ID, OzConstants.INTRO_SCENE_TELEPORT_RISE)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("You have to defeat the Ancient King Slime OR {} Ancient Slimes!".format(OzConstants.F1_KILL_COUNT), WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)