# Grieving Grotto : Nue's Room (800022250)
BOX_FLIP = 57
BOX = 37
TENGU = 9111008
THE_SPECTRAL_TRIAL = 58752
AUDIENCE_CHAMBER = 800022240
ASK_IT_MIGHT_BE_A = "#face0#It might be a good idea to look through some of these things. \r\n#L0# Examine Portrait.#l\r\n#L1# Examine Book Pile#l"
ASK_IT_MIGHT_BE_A_RIGHT = 0
INFILTRATE_THE_GRIEVING_GROTTO = 58748

if not sm.hasQuest(INFILTRATE_THE_GRIEVING_GROTTO) or sm.getQuestEx(THE_SPECTRAL_TRIAL, "aKey") == "2":
    sm.dispose()
sm.setQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, "underCover", "6")
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Is this Nue's room?")
sm.sendSay("It's a total pigsty...")
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.forcedMove(False, 800)
sm.sendDelay(4000)
sm.sendNext("There's a portrait of some bratty looking kid.")
sm.forcedFlip(True)
sm.sendDelay(3000)
sm.forcedFlip(False)
sm.sendDelay(500)
sm.forcedFlip(True)
sm.sendDelay(500)
sm.forcedFlip(False)
sm.sendDelay(500)
sm.forcedFlip(True)
sm.sendDelay(500)
sm.sendNext("And there's more rolled up here. These... can't all be portraits, right?")
sm.forcedFlip(False)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1500)
sm.sendNext("Most of these books piled on the floor are copies of the 'Gospel of Nue.' Is this where they make them?")
sm.showEffect("Effect/OnUserEff.img/emotion/shade", 0, 0, 0, 0, 0, True, 0)
sm.sendSay("Yuck! This place is filthy.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
while sm.sendNext(ASK_IT_MIGHT_BE_A) != ASK_IT_MIGHT_BE_A_RIGHT:
    pass
sm.setQuestEx(THE_SPECTRAL_TRIAL, "aKey", "2")
sm.setParam(BOX_FLIP)
sm.sendNext("Next to the drawing of the boy are the words 'Happy birthday.' Was this a birthday gift? Maybe we should take it.")
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(3500)
sm.lockInGameUI(False, True)
sm.warp(AUDIENCE_CHAMBER)
sm.dispose()
