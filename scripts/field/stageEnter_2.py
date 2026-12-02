from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F2_Inited"):
        instance.addProperty("F2_Inited", True)
        instance.addProperty(OzConstants.F2_CURRENT_CARD_COLOUR, "")
        instance.addProperty(OzConstants.F2_CURRENT_CARD_NUMBER, 0)
        instance.addProperty(OzConstants.F2_SEALS_CLEARED, 0)
        OzTowerModule.randomiseSeals(chr)

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue(OzConstants.EARLY_FLOOR_TITLE.format(2), True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
sm.teleportInSceneAbovePortal(OzConstants.INTRO_PORTAL_ID, OzConstants.INTRO_SCENE_TELEPORT_RISE)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Eliminate monsters to get cards with higher numbers and trick the barrier.", WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)