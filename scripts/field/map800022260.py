# Grieving Grotto : Kubinashi's Room (800022260)
BOX_FLIP = 57
BOX = 37
TENGU = 9111008
THE_SPECTRAL_TRIAL = 58752
INVESTIGATION_IN_PROGRESS = 800022007
AUDIENCE_CHAMBER = 800022240
INFILTRATE_THE_GRIEVING_GROTTO = 58748
UNDER_COVER = "underCover"
KUBINASHI_S_ROOM_STEP = "6"
ASK_SOMEONES_COMING_ARE_YOU = "#face0#Someone's coming. Are you going to take the recipe?\r\n#L0# Take the recipe.#l\r\n#L1# Take the ledger.#l"
ASK_SOMEONES_COMING_ARE_YOU_RIGHT = 0

if sm.getQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER) != KUBINASHI_S_ROOM_STEP:
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("Let's try another room.")
    sm.warp(AUDIENCE_CHAMBER)
    sm.dispose()
sm.setQuestEx(INFILTRATE_THE_GRIEVING_GROTTO, UNDER_COVER, "7")
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("This must be Kubinashi's room...")
sm.forcedMove(False, 700)
sm.sendDelay(3500)
sm.sendNext("For a terrifying skeleton, she sure likes cute things...")
sm.forcedMove(True, 200)
sm.sendDelay(3000)
sm.showEffect("Effect/OnUserEff.img/emotion/flower", 0, 0, 0, 0, 0, True, 0)
sm.sendNext("Ooh... Something smells nice in here...")
sm.forcedMove(False, 400)
sm.sendDelay(4000)
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
sm.sendNext("There's a ledger next to the bed!")
sm.sendDelay(2000)
sm.sendNext("Specter Captain Food Expenses, 50,000 Mesos... General Expenses... 120,000 Mesos... Birthday Party and Related Expenses, 200 million Mesos...")
sm.sendSay("It doesn't look important but... It can't hurt to take it.")
sm.sendSay("Is there anything interesting on the bookshelf?")
sm.forcedMove(False, 300)
sm.sendDelay(3000)
sm.sendNext("This is... the recipe for that 'Unholy Water!'")
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
sm.sendDelay(3000)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
while sm.sendNext(ASK_SOMEONES_COMING_ARE_YOU) != ASK_SOMEONES_COMING_ARE_YOU_RIGHT:
    pass
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
sm.setQuestEx(THE_SPECTRAL_TRIAL, "aKey", "2")
sm.setQuestEx(THE_SPECTRAL_TRIAL, "bKey", "2")
sm.forcedMove(True, 300)
sm.sendDelay(3000)
sm.forcedInput(4)
sm.setParam(BOX_FLIP)
sm.sendNext("I think I'll only need the recipe.")
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(3500)
sm.lockInGameUI(False, True)
sm.warp(INVESTIGATION_IN_PROGRESS)
sm.dispose()
