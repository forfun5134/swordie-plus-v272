# 450004100 / 450004400 / 450003800 (Lachelein : Nightmare Clocktower): Lucid's entrance scene, then her Dreaming
# Forest (Normal 450004150, Hard 450004450, Easy 450003840). Each difficulty stays in its own map set.
from net.swordie.ms.constants import BossConstants

# As GMS: dark screen, her spine and sound, and the Skip window, in every difficulty. The server times the scene
# (sceneWait), so the Skip window ends it early.
fieldId = sm.getFieldID()
nextField = fieldId + BossConstants.lucidStep(fieldId)
sm.warpLaterIfStillIn(13000, fieldId, nextField)  # backup if the scene never ends
sm.warpFieldLaterIfStillIn(18000, nextField)  # whoever is still here
sm.lockInGameUI(True, False, False)
sm.blind(1, 255, 0, 0)
sm.spineScreen(True, False, True, 0, "Map/Effect3.img/BossLucid/Lucid/lusi","animation","")
sm.playSound("Sound/SoundEff.img/ArcaneRiver/lucid_spine", 200)
sm.showBossIntroSkip()
sm.sceneWait(9000)
sm.finishBossIntroSkip()
sm.lockInGameUI(False)
sm.warp(nextField)
