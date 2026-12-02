from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 11 F", False)
sm.sayMonologue("#fs20#Now these are Flower Golems. I was sad to hear they went extinct outside the tower.", False)
sm.sayMonologue("I don't think I kept enough to repopulate Maple World, either.", False)
sm.sayMonologue("Well, nature has spoken. We'd better wipe them out. I'll work on opening the door to the next floor.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Defeat {} Golems.".format(OzConstants.F11_KILL_COUNT), WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
