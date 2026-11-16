# Ancient Maple World : Illustration (992000070): the Tower under the Sea story, scene 7; it ends the quest and returns to the lobby
from net.swordie.ms.world.field.fieldeffect import GreyFieldType
TOWER_OF_OZ_TOWER_UNDER_THE_SEA = 42009
LOBBY = 992000000

if not sm.hasQuest(TOWER_OF_OZ_TOWER_UNDER_THE_SEA):
    sm.dispose()

sm.lockInGameUI(True, False)
sm.sendDelay(5000)
sm.reservedEffectRepeat("Effect/Direction16.img/effect/ozFamily/0", True, False, 0, 0, 1)
sm.setFieldGrey(GreyFieldType.Field, True)
sm.blind(True, 150, 0, 0, 0, 1300)
sm.sendDelay(1600)
sm.sayMonologue("When I built this place, I created guardians, all based on one of my favorite stories. They were supposed to keep the creatures safe... Safe, and secure, and blissfully dumb.", 0)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene7/0", 100)
sm.sayMonologue("But the guardians have grown too strong. And too smart. They've gained control of the tower and turned it against me.", 0)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene7/1", 100)
sm.sayMonologue("I need someone to storm the tower and take it back from them. And by 'someone,' I of course mean you.", 1)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene7/2", 100)
sm.setFieldGrey(GreyFieldType.Field, False)
sm.blind(True, 1, 255, 255, 255, 200)
sm.blind(False, 0, 0, 0, 0, 1300)
sm.sendDelay(1600)
sm.completeQuest(TOWER_OF_OZ_TOWER_UNDER_THE_SEA)
sm.lockInGameUI(False, True)
sm.warp(LOBBY)
sm.dispose()
