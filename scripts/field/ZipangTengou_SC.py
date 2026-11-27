# Moonlight Bamboo Grove : The Crow's Test (800024500)
THE_FINAL_TEST = 58779
MUSHROOM_SHRINE_TALES_THE_FINAL_TEST = 58779
TENGU = 9111017
BOX_FLIP = 57
BOX = 37
TENGU_BOSS = 9400080
TENGU_CLEAR_EXP = 1056000
MOONLIGHT_BAMBOO_GROVE = 800024009

if sm.getChr() is None or sm.hasQuestCompleted(THE_FINAL_TEST):
    sm.dispose()  # nobody in the map, or the test is already passed; the else branch is the scene
else:
    sm.startQuest(MUSHROOM_SHRINE_TALES_THE_FINAL_TEST)
    sm.setQuestEx(MUSHROOM_SHRINE_TALES_THE_FINAL_TEST, "firstEnter", "0")
    sm.lockInGameUI(True, False)
    tengu = sm.sendNpcController(TENGU, 675, -35)
    sm.showNpcSpecialActionByObjectId(tengu, "summon", 0)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.sendDelay(1500)
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("#p9111008#!")
    sm.sendDelay(1500)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(TENGU)
    sm.sendNext("#face0#...Good work. But one test remains.")
    sm.setParam(BOX_FLIP)
    sm.sendSay("Tengu! Enough of this! Takeno is running out of time.")
    sm.sendDelay(1500)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(TENGU)
    sm.sendNext("#face0#I am aware.")
    sm.setParam(BOX_FLIP)
    sm.sendSay("Then give me the Element! I've passed all your tests. I am clearly worthy.")
    sm.sendDelay(1500)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(TENGU)
    sm.sendNext("#face0#The Five Elements are incredibly powerful. They cannot be allowed to end up in the wrong hands. As their power overwhelms even the strongest Yokai, the notion of entrusting them to a mere Human is... unsettling.")
    sm.sendDelay(1500)
    sm.sendNext("#face0#This is the final test.")
    sm.sendDelay(1500)
    sm.sendNext("#face0#If you think you are capable of protecting the Five Elements from those who seek them... then prove it!")
    sm.sendDelay(1000)
    sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
    sm.showNpcSpecialActionByObjectId(tengu, "morph", 0)
    sm.sendDelay(3720)
    sm.sendNpcController(tengu, False)
    sm.sendDelay(3000)
    sm.lockInGameUI(False, True)
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(TENGU_BOSS, pos.getX(), pos.getY())
    sm.waitForMobDeath(TENGU_BOSS)
    sm.playSound("Party1/Clear", 100)
    sm.setQuestEx(THE_FINAL_TEST, "ClearCount", "1")
    sm.giveExp(TENGU_CLEAR_EXP)
    sm.warpInstanceOut(MOONLIGHT_BAMBOO_GROVE, 0)
    sm.dispose()
