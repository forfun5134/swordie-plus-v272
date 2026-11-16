# id 993063092 (Hidden Street : Somewhere in the Temple of Time), the Memory Keeper's memory of the birth of Arcane River (quest 1466)
from net.swordie.ms.connection.packet.field import ScenePacket
from net.swordie.ms.world.field.fieldeffect import IllustrationLayer
execfile("scripts/field/_5skillstory.py")
MEMORY_KEEPER_ROOM_NPC = 3003147
NEXT_MEMORY = 993063093
if not memorySeen():
    sm.lockInGameUI(True, False)
    sm.hideUser(True)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.setStandAloneMode(True)
    npc = sm.spawnNpcGetObjectId(MEMORY_KEEPER_ROOM_NPC, -431, -875, True)
    sm.showNpcSpecialActionByObjectId(npc, "summon", 0)
    sm.zoomCameraNoResponse(0, 1500, 0, -80, -900)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.sendDelay(1500)
    sm.createFieldTextEffect("#fnArial##fs18#Moments ago, at the Memory Keeper's Room", 100, 1000, 6, -50, -50, 1, 4, 0, 0, 0)
    if not sm.isSceneSkipping():
        sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction43.img/5skill_2024/effect/0/long", False, 100, 0, 0, 100, "cc", False, IllustrationLayer.FRONT, 1, 255))
    sm.sendDelay(800)
    sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, -25, 0, npc, True, 0)
    sm.sendDelay(2000)
    if sm.isSceneSkipping():
        sm.sendDelay(500)
        finishMemory()
    else:
        sm.blind(True, 255, 0, 0, 0, 500)
        sm.sendDelay(500)
        sm.setStandAloneMode(False)
        sm.lockInGameUI(False, True)
        sm.warp(NEXT_MEMORY)
