# Root Abyss : Colossal Root (993216239)
from net.swordie.ms.connection.packet.field import ScenePacket
BOX = 37
ALICIA = 1541346
BOX_FLIP = 57
ROOT_ABYSS_THE_WORLD_GIRL = 30005
COLOSSAL_ROOT = 910700200

if not sm.hasQuest(ROOT_ABYSS_THE_WORLD_GIRL):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1000, 0, -26, 201)
sm.blind(True, 255, 0, 0, 0, 0, 2)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALICIA)
sm.sendNext("#face0#Before I laid down to rest, I set up a barrier to keep me safe here, but some creeps broke in. One of them even tried to kidnap me!")
sm.sendSay("#face0#I don't even know who they were. Just creepy creeps wearing creepy hoods.")
sm.sendSay("#face0#One of them was a demon boy with an eyepatch and a sword. He was extra creepy.")
sm.getChr().write(ScenePacket.illustrationShow("00", "Map/Effect.img/rootabyss/demian", False, 0, 0, 0, 1000, False, -1, 255))
sm.sendDelay(3000)
sm.setParam(BOX_FLIP)
sm.sendNext("A demon with an eyepatch...? Who could it be?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALICIA)
sm.sendSay("#face0#Whoever he was, he seemed to be the leader. He locked me up here and said he'd be back when I was back to fully recovered.")
sm.sendSay("#face0#I don't have much time. There's no telling when Eyepatch will come for me.")
sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
sm.sendSay("#face0#Please help me get out. Quickly.")
sm.blind(True, 255, 0, 0, 0, 500, 2)
sm.sendDelay(500)
sm.completeQuestNoCheck(ROOT_ABYSS_THE_WORLD_GIRL)
sm.lockInGameUI(False, True)
sm.warp(COLOSSAL_ROOT)
sm.dispose()
