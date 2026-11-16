# Oort / Oort Cloud (867172057)
from net.swordie.ms.connection.packet.field import ScenePacket
SIA_LINE = 45
IN_SEARCH_OF_ANTARES = 67290
STELLAR_MARKING = 180000000
STARRY_WAVE = 180001001
STELLAR_RESET = 180001002
OORT_CLOUD_867172004 = 867172004
ALGOL = 9402197
ANTARES = 9402200
FOMALHAUT = 9402203
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.forcedFlip(True)
sm.zoomCamera(0, 1230, 0, -239, 765)
antares = sm.sendNpcController(ANTARES, -308, 738)
sm.showNpcSpecialActionByObjectId(antares, "summon", 0)
sm.setNpcAlphaByObjectId(antares, 0, 0)
algol = sm.sendNpcController(ALGOL, -566, 738)
sm.showNpcSpecialActionByObjectId(algol, "summon", 0)
sm.setNpcAlphaByObjectId(algol, 255, 0)
fomalhaut = sm.sendNpcController(FOMALHAUT, -812, 587)
sm.showNpcSpecialActionByObjectId(fomalhaut, "summon", 0)
sm.setNpcAlphaByObjectId(algol, 255, 0)
sirius = sm.sendNpcController(SIRIUS, 288, 738)
sm.showNpcSpecialActionByObjectId(sirius, "summon", 0)
sm.setNpcAlphaByObjectId(sirius, 255, 0)
sm.getChr().write(ScenePacket.illustrationShow("28", "Effect/DirectionPL.img/Sia/illust/2", False, 0, 0, 0, 1000, True, -1, 255))
sm.sendDelay(3000)
sm.getChr().write(ScenePacket.illustrationRemove("28", 1000))
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(300)
sm.showEffect("Effect/DirectionPL.img/effect/Sia/effect/sia/6", 0, 0, 0, 0, antares, False, 0)
sm.sendDelay(300)
sm.setNpcAlphaByObjectId(antares, 255, 1000)
sm.sendDelay(2000)
sm.setSpeakerType(3)
sm.setParam(SIA_LINE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/2/10", 100)
sm.sendNext("#face0#Now everything is in its proper place.")
sm.sendDelay(1000)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.completeQuestNoRewards(IN_SEARCH_OF_ANTARES)
for skill_id in (STELLAR_MARKING, STARRY_WAVE, STELLAR_RESET):
    sm.giveSkill(skill_id, 1, 1)
sm.hideNpcByObjectId(antares, True)
sm.hideNpcByObjectId(algol, True)
sm.hideNpcByObjectId(fomalhaut, True)
sm.hideNpcByObjectId(sirius, True)
sm.warp(OORT_CLOUD_867172004)
sm.dispose()
