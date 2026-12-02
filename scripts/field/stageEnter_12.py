from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 12 F", False)
sm.sayMonologue("#fs20#The layout of Floor 12 is kinda tricky.", False)
sm.sayMonologue("There are traps hidden all over, and their locations switch from time to time.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Dodge the traps and navigate the obstacles to reach the exit.", WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
