# Moonlight Bamboo Grove (800024010)
DUMMY_DUMMY = 58755
BOX_FLIP = 57
MUSHROOM_SHRINE = 800024011

if sm.hasQuestCompleted(DUMMY_DUMMY):
    sm.dispose()
sm.startQuest(DUMMY_DUMMY)
sm.lockInGameUI(False, True)
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("This is the Wood Element!")
sm.forcedMove(False, 300)
sm.sendDelay(2500)
sm.sendDelay(2500)
sm.avatarOriented("Effect/OnUserEff.img/JP_zipang/getWood")
sm.sendNext("Now that I've got the Wood Element, I should hurry and find Kino Konoko!")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendDelay(1500)
sm.lockInGameUI(False, True)
sm.warp(MUSHROOM_SHRINE)
sm.dispose()
