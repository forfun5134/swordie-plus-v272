# 450004200 / 450004500 / 450003880 (Lachelein : Nightmare Clocktower): the dream collapses - on to Lucid's second
# phase in the Crumbling Clocktower (Normal 450004250, Hard 450004550, Easy 450003920), as GMS: the effects play at
# fixed spots (not on the user), Lucid's line is a speech balloon, and the Skip window ends it.
from net.swordie.ms.constants import BossConstants
BALLOON_LINE_SPACE = -1073469824  # 80 26 04 C0 on every GMS visit
nxt = sm.getFieldID() + BossConstants.lucidStep(sm.getFieldID())
sm.warpLaterIfStillIn(15000, sm.getFieldID(), nxt)  # backup if the scene below never finishes
sm.lockInGameUI(True, False, False)
sm.blind(1, 255, 240, 240, 240, 0)
sm.showBossIntroSkip()
sm.sendDelay(500)
if not sm.isSceneSkipping():
    sm.showEffect("Map/Effect3.img/BossLucid/Lucid5", 0, 89, 36, -5, 0, False, 0)
    sm.blind(0, 0, 0, 0, 0, 1500)
    sm.playSound("Sound/SoundEff.img/ArcaneRiver/phase2", 200)
    sm.showEffect("Map/Effect3.img/BossLucid/Lucid2", 0, 89, 36, -4, 0, False, 0)
    sm.showEffect("Map/Effect3.img/BossLucid/Lucid3", 0, -140, 100, -3, 0, False, 0)
    sm.showEffect("Map/Effect3.img/BossLucid/Lucid4", 0, 89, 36, -5, 0, False, 0)
    sm.speechBalloonForUser(True, 0, 0, "Oh no! What should we do? The dream is collapsing!", 4000, 1, 170, -340, 0,
                            BALLOON_LINE_SPACE, 0)
    sm.sendDelay(2000)
if not sm.finishBossIntroSkip():
    sm.blind(1, 255, 240, 240, 240, 1300)
    sm.sendDelay(1600)
sm.lockInGameUI(False)
sm.warp(nxt)
