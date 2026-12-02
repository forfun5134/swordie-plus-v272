from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
import random

from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import WeatherEffNoticeType

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F9_Inited"):
        instance.addProperty("F9_Inited", True)

        puzzle_order = [0, 0, 0, 0, 0, 0, 0, 0]
        i = 0
        while i < len(puzzle_order):
            x = random.randint(1, 3)
            puzzle_order[i] = x
            i += 1

        instance.addProperty(OzConstants.F9_ORDER, puzzle_order)
        instance.addProperty(OzConstants.F9_CORRECT_PORTALS, 0)

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 9 F", False)
sm.sayMonologue("#fs20#Oh, shoot. The path is all broken up!", False)
sm.sayMonologue("I can put them together again, but they keep getting all jumbled!", False)
sm.sayMonologue("Just go through the right portals and you'll reach the door to the next floor.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Find the portal to the next floor.", WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
sm.teleportInSceneAbovePortal(OzConstants.INTRO_PORTAL_ID, OzConstants.INTRO_SCENE_TELEPORT_RISE)
