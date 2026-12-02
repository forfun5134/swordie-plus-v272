from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F10_Inited"):
        instance.addProperty("F10_Inited", True)
        sm.spawnMob(OzConstants.GIANT_SPIDER_TEMPLATE_ID, 1075, 155, False, OzConstants.GIANT_SPIDER_HP)  # Giant Spider

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 10 F", False)
sm.sayMonologue("#fs20#Floor 10 is guarded by a colossal spider. Sorry about that one.", False)
sm.sayMonologue("#fs20#The spider lays eggs everywhere, full of little spiderlings. You'll probably want to get rid of them if you want to, y'know, survive.", False)
sm.sayMonologue("#fs20#Also back off when the spider wraps itself with spiderweb. It can counter your attacks then.", False)
sm.sayMonologue("#fs20#Watch for those poisons too, they'll slow you down.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showWeatherNoticeToChr("Defeat the Giant Spider.", WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
