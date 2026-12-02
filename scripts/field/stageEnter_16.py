from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 16 F", False)
sm.sayMonologue("#fs20#Ahh, Floor 16, filled with Ligators and Crocos. ", False)
sm.sayMonologue("I made this place way too humid. Let's run through this one.", False)
sm.sayMonologue("While I'm getting the door open, beat up {} of the critters here. They're getting too smart for their own good.".format(OzConstants.F16_KILL_COUNT), True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Eliminate {0} Crocos and Ligators. {0} total, so don't go too nuts.".format(OzConstants.F16_KILL_COUNT), WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
