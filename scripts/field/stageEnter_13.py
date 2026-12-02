from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants
from net.swordie.ms.enums import ObstacleAtomEnum
from net.swordie.ms.enums import WeatherEffNoticeType

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F13_Inited"):
        instance.addProperty("F13_Inited", True)
        instance.addProperty(OzConstants.F13_ROCK_HITS, 0)


        sm.invokeAtFixedRate(2000, OzConstants.METEOR_GREEN_ATOM_EXECUTION_DELAY, 0,
                             "createObstacleAtom", ObstacleAtomEnum.GreenMeteor, 1, OzConstants.METEOR_GREEN_ATOM_DAMAGE,
                             OzConstants.METEOR_GREEN_ATOM_VELOCITY, OzConstants.METEOR_GREEN_ATOM_AMOUNT,
                             OzConstants.METEOR_GREEN_ATOM_PROP)

        sm.invokeAtFixedRate(2000, OzConstants.METEOR_BLUE_ATOM_EXECUTION_DELAY, 0,
                             "createObstacleAtom", ObstacleAtomEnum.BlueMeteor, 1, OzConstants.METEOR_BLUE_ATOM_DAMAGE,
                             OzConstants.METEOR_BLUE_ATOM_VELOCITY, OzConstants.METEOR_BLUE_ATOM_AMOUNT,
                             OzConstants.METEOR_BLUE_ATOM_PROP)

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 13 F", False)
sm.sayMonologue("#fs20#This isn't good. The unstable magic on this floor is shaking off bits of the tower.", False)
sm.sayMonologue("And that's freaking the stupid monsters out, who are stupidly running TOWARDS the magic stone instead of away.", False)
sm.sayMonologue("The floor will collapse faster as you deal more damage, so defeat all monsters to stop them from going berserk!", False)
sm.sayMonologue("The stone of magic can take damage from five monsters.", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)
OzTowerModule.startFloor(chr)
sm.showFieldEffectToChr("event/start")
sm.showWeatherNoticeToChr("Dodge the falling debris and eliminate all the monsters before they get to the stone. You shouldn't get too far from it, either.", WeatherEffNoticeType.Oz_Alicia, OzConstants.FLOOR_NOTICE_MS)
sm.teleportByPortal(OzConstants.INTRO_PORTAL_ID)
if instance is not None and not instance.hasProperty("F13_Waves"):
    instance.addProperty("F13_Waves", True)
    instance.getInstanceHelper().startFloor13Waves(chr.getField())
