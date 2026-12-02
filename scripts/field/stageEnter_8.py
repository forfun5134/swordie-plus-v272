from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 08 F", False)
sm.sayMonologue("#fs20#These are the Volcano Bugs of Floor 8. Perion used to be volcanic, you know.", False)
sm.sayMonologue("When the volcanoes dried up, I brought the poor bugs here where they could spew magma to their heart's content. They've gotten a little hot-headed lately, though. Could you go cool them down? I'll go open the door to Floor 9.", False)
sm.sayMonologue("Speaking of which, you might want to watch out for the magma they spew. You're probably smart enough to know... Oh, right.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("I'd like you to eliminate {} Volcano Bugs.".format(OzConstants.F8_KILL_COUNT), WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
