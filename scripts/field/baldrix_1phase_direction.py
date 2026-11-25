from net.swordie.ms.constants import BossConstants
from net.swordie.ms.ext import ServerHooks
fieldId = sm.getFieldID()
# GMS v272 End Bosses 18:48:09.317: the intro ends in Hallowed Sanctuary
HALLOWED_SANCTUARY = BossConstants.BALDRIX_FIELDS[0][0]
sm.lockInGameUI(True, False, False)
sm.blind(1, 255, 0, 0)
sm.showBossIntroSkip()
sm.invokeAfterDelay(720, "bossEnterAnimation", "Mob/BossPattern/BossEnterAni.img/baldrix/1phase/enter")
sm.invokeAfterDelay(1090, "playSound", "Sound/Etc.img/Baldrix1PhaseEnterEff", 100)
sm.invokeAfterDelay(2680, "playSound", "Sound/Etc.img/Baldrix1PhaseEnter0_1", 100)
sm.invokeAfterDelay(5780, "playSound", "Sound/Etc.img/Baldrix1PhaseEnter1_1", 100)
if ServerHooks.isAutomated(sm.getChr()):
    sm.invokeAfterDelay(10860, "lockInGameUI", False)
    sm.invokeAfterDelay(11040, "warp", HALLOWED_SANCTUARY, 0)
else:
    sm.warpLaterIfStillIn(70860, fieldId, HALLOWED_SANCTUARY)
    sm.sendDelay(10860)
    sm.finishBossIntroSkip()
    for key in ["baldrix_common_1", "baldrix_normal_1"]:
        sm.sendBossGuide(key)
    sm.lockInGameUI(False)
    sm.warp(HALLOWED_SANCTUARY, 0)
