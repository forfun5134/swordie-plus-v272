from net.swordie.ms.ext import ServerHooks
fieldId = sm.getFieldID()
BEYOND_GRACE = 410014200
sm.lockInGameUI(True, False)
sm.blind(1, 255, 0, 0)
sm.invokeAfterDelay(720, "bossEnterAnimation", "Mob/BossPattern/BossEnterAni.img/baldrix/1phase/enter")
sm.invokeAfterDelay(1090, "playSound", "Sound/Etc.img/Baldrix1PhaseEnterEff", 100)
sm.invokeAfterDelay(2680, "playSound", "Sound/Etc.img/Baldrix1PhaseEnter0_1", 100)
sm.invokeAfterDelay(5780, "playSound", "Sound/Etc.img/Baldrix1PhaseEnter1_1", 100)
if ServerHooks.isAutomated(sm.getChr()):
    sm.invokeAfterDelay(10860, "lockInGameUI", False)
    sm.invokeAfterDelay(11040, "warp", BEYOND_GRACE, 0)
else:
    sm.warpLaterIfStillIn(70860, fieldId, BEYOND_GRACE)
    sm.sendDelay(10860)
    for key in ["baldrix_common_1", "baldrix_normal_1"]:
        sm.sendBossGuide(key)
    sm.lockInGameUI(False)
    sm.warp(BEYOND_GRACE, 0)
