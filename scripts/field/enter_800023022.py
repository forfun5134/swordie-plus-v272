# Zipangu : Mushroom Shrine (800023022)
FREE_AS_A_FOX = 58769
CHAPTER_EXP = 53777000
KINO_KONOKO = 9111000
BOX_FLIP = 57
BOX = 37
MUSHROOM_SHRINE = 800023023
ZIPANGU_MUSHROOM_SHRINE = 800000000

if sm.hasQuestCompleted(FREE_AS_A_FOX):
    sm.warp(ZIPANGU_MUSHROOM_SHRINE)
    sm.dispose()
sm.completeQuestNoCheck(FREE_AS_A_FOX)
sm.showClearStageExpWindow(CHAPTER_EXP)
sm.lockInGameUI(True, False)
kino_konoko = sm.sendNpcController(KINO_KONOKO, 2055, -275)
sm.showNpcSpecialActionByObjectId(kino_konoko, "summon", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Here's the Earth element.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face1#You continue to impress me. Thanks!")
sm.showEffect("Effect/OnUserEff.img/JP_zipang/getLand", 0, 0, 0, 0, kino_konoko, True, 0)
sm.setParam(BOX_FLIP)
sm.sendSay("There's just one left now, right?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#...Yes, the last Element.")
sm.sendSay("#face0#Thank you... From the bottom of my heart. If it wasn't for you... I could never have made it this far.")
sm.sendSay("#face1#You've shown me far more kindness than I have earned.")
sm.sendSay("#face1#I will find a way to repay you someday.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(kino_konoko, False)
sm.lockInGameUI(False, True)
sm.warp(MUSHROOM_SHRINE)
sm.dispose()
