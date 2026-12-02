from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 06 F", False)
sm.sayMonologue("#fs20#These are Slimes. Ahh, they used to be so cute...", False)
sm.sayMonologue("But they became just as corrupted as the rest. Sometimes I wonder if this tower was ever a good idea.", False)
sm.sayMonologue("It's a real shame, but I'm sick of having my tower messed with. Take out {} of them so I can open the door to the next floor.".format(OzConstants.F6_KILL_COUNT), False)
sm.sayMonologue("Oh, and don't freak out if you see a King Slime. It's just like an extra big Slime.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
sm.teleportInSceneAbovePortal(OzConstants.INTRO_PORTAL_ID, OzConstants.INTRO_SCENE_TELEPORT_RISE)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Go defeat {} Slimes.".format(OzConstants.F6_KILL_COUNT), WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
