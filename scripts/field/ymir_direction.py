from net.swordie.ms.ext import ServerHooks
fieldId = sm.getFieldID()
BANQUET_HALLS = {410028300: 410028310}
BANQUET_HALL = BANQUET_HALLS.get(fieldId, 410025100)
sm.lockInGameUI(True, False, False)
sm.blind(1, 255, 0, 0)
sm.bossEnterAnimation("Mob/BossPattern/BossEnterAni.img/ymir/enter")
sm.showBossIntroSkip()
sm.invokeAfterDelay(1660, "playSound", "Sound/Etc.img/ymirEnterEff", 120)
sm.invokeAfterDelay(2725, "playSound", "Sound/Etc.img/ymirEnter", 150)
if ServerHooks.isAutomated(sm.getChr()):
    sm.invokeAfterDelay(11800, "lockInGameUI", False)
    sm.invokeAfterDelay(11830, "warp", BANQUET_HALL, 0)
else:
    sm.warpLaterIfStillIn(71830, fieldId, BANQUET_HALL)
    sm.sendDelay(11800)
    sm.finishBossIntroSkip()
    sm.lockInGameUI(False)
    sm.warp(BANQUET_HALL, 0)
