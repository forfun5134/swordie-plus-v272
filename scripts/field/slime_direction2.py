# Ramuramu Temple (160030000): Guardian Angel Slime (Normal) intro, then the fight map. As GMS: input locked, the screen
# blinded, the slime's spine with its sound, then a 5 s direction delay (so Esc and the Skip window end it), then the fight.
from net.swordie.ms.ext import ServerHooks

fieldId = sm.getFieldID()
sm.warpLaterIfStillIn(11000, fieldId, 160040000)  # backup if the scene never ends
sm.lockInGameUI(True, False, False)
sm.blind(1, 255, 0, 0)
sm.showBossIntroSkip()
sm.sceneWait(1200)
if not sm.isSceneSkipping():
    sm.spineIntro("intro", "Effect/Direction20.img/bossSlime/1pahse_spine/skeleton", "animation")
    sm.playSound("Sound/SoundEff.img/bossSlime/1phase", 200)
if ServerHooks.isAutomated(sm.getChr()):
    sm.sceneWait(5000)  # nothing answers a direction delay
else:
    sm.sendDelay(5000)
if not sm.finishBossIntroSkip():
    sm.offSpineScreen("intro", 100, "", 0)
sm.lockInGameUI(False)
sm.warp(160040000, 0)
