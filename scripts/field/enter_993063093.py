# id 993063093 (Hidden Street : Somewhere in the Temple of Time), the Memory Keeper's memory, second part: the Temple Keeper and the Guardians of Time (quest 1466)
from net.swordie.ms.connection.packet.field import ScenePacket
from net.swordie.ms.world.field.fieldeffect import FieldEffect
from net.swordie.ms.world.field.fieldeffect import IllustrationLayer
execfile("scripts/field/_5skillstory.py")
MEMORY_KEEPER = 3003147
TEMPLE_KEEPER = 3006911
GUARDIAN_OF_TIME = 3003761
LAST_MEMORY = 993063094
ILLUST = "Effect/Direction43.img/5skill_2024/illust/"
if not memorySeen():
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.hideUser(True)
    sm.setStandAloneMode(True)
    memoryKeeper = sm.sendNpcController(MEMORY_KEEPER, -866, 170)
    sm.showNpcSpecialActionByObjectId(memoryKeeper, "summon", 0)
    sm.setNpcAlphaByObjectId(memoryKeeper, 0, 100)
    templeKeeper = sm.sendNpcController(TEMPLE_KEEPER, -1193, 170, False)
    sm.showNpcSpecialActionByObjectId(templeKeeper, "summon", 0)
    guardian = sm.sendNpcController(GUARDIAN_OF_TIME, -1500, 170, False)
    sm.showNpcSpecialActionByObjectId(guardian, "summon", 0)
    guardian2 = sm.sendNpcController(GUARDIAN_OF_TIME, -1550, 170, False)
    sm.showNpcSpecialActionByObjectId(guardian2, "summon", 0)
    if not sm.isSceneSkipping():
        sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction43.img/5skill_2024/effect/1", False, 0, 0, 0, 100, FieldEffect.npcOrigin(memoryKeeper), False, IllustrationLayer.FRONT, -1, 255))
        sm.getChr().write(ScenePacket.illustrationShow("illu1", ILLUST + "1", False, 0, 0, 0, 1000, False, -1, 255))
    sm.sendDelay(2500)
    if not sm.isSceneSkipping():
        sm.showFadeTransition(1000, 0, 3000)
        sm.zoomCamera(0, 1000, 0, 2147483647, 2147483647)
        sm.resetCamera()
        sm.sendDelay(300)
        sm.removeOverlapScreen(1000)
        sm.getChr().write(ScenePacket.illustrationShow("illu0", ILLUST + "0", False, 0, 0, 0, 1000, False, -1, 255))
        sm.getChr().write(ScenePacket.illustrationRemove("illu1", 1000))
    sm.sendDelay(2000)
    if not sm.isSceneSkipping():
        sm.getChr().write(ScenePacket.illustrationRemove("illu0", 1000))
        sm.zoomCamera(0, 1500, 0, -800, 170)
        sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    if not sm.isSceneSkipping():
        sm.zoomCamera(5000, 1500, 5000, -1200, 170)
        sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, templeKeeper, True, 0)
        sm.moveNpcByObjectId(guardian, False, 200, 150)
        sm.moveNpcByObjectId(guardian2, False, 200, 100)
    sm.sendDelay(3000)
    if not sm.isSceneSkipping():
        sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, guardian, True, 0)
        sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, guardian2, True, 0)
    sm.sendDelay(2000)
    sm.blind(True, 255, 0, 0, 0, 500)
    sm.sendDelay(500)
    sm.sendDelay(2000)
    if not sm.isSceneSkipping():
        sm.getChr().write(ScenePacket.illustrationShow("illu2", ILLUST + "2", False, 0, 0, 0, 1000, False, -1, 255))
    sm.sendDelay(4000)
    if not sm.isSceneSkipping():
        sm.showFadeTransition(1000, 0, 3000)
        sm.zoomCamera(0, 1000, 0, 2147483647, 2147483647)
        sm.resetCamera()
        sm.sendDelay(300)
        sm.removeOverlapScreen(1000)
        sm.getChr().write(ScenePacket.illustrationShow("illu3", ILLUST + "3", False, 0, 0, 0, 1000, False, -1, 255))
    sm.sendDelay(3000)
    for npc in (memoryKeeper, templeKeeper, guardian, guardian2):
        sm.sendNpcController(npc, False)
    if sm.isSceneSkipping():
        finishMemory()
    else:
        sm.changeBGM("Bgm00/Silence", 0, 0)
        sm.setStandAloneMode(False)
        sm.lockInGameUI(False, True)
        sm.warp(LAST_MEMORY)
