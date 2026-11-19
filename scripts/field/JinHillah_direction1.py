# Verus Hilla's intro (Normal 450010900, Hard 450010400): her appearing spine plays with its sound, then the party moves on
from net.swordie.ms.constants import BossConstants

NORMAL_INTRO = 450010900
HARD_INTRO = 450010400
FIGHT = {NORMAL_INTRO: BossConstants.VERUS_HILLA_FIELD, HARD_INTRO: BossConstants.VERUS_HILLA_HARD_FIELD}

fieldId = sm.getFieldID()
fight = FIGHT.get(fieldId, BossConstants.VERUS_HILLA_FIELD)
sm.warpLaterIfStillIn(20000, fieldId, fight)
sm.lockInGameUI(True, False)
sm.blind(1, 255, 0, 0)
sm.changeBGM("Bgm00/Silence", 0, 0)
sm.sceneWait(100)
sm.spineIntro("intro", "Effect/Direction20.img/effect/BM2_hillahAppear_spine/hillah", "animation")
sm.playSound("Sound/SoundEff.img/BM2/hillahappear", 200)
sm.sceneWait(13000)
sm.onLayer(1000, "BlackOut", 0, 0, 13, "Map/Effect2.img/BlackOut", 4, True, -1, False)
sm.sceneWait(1000)
sm.offSpineScreen("intro", 100, "", 0)
sm.offLayer(100, "BlackOut", False)
sm.lockInGameUI(False)
sm.warp(fight, 0)
