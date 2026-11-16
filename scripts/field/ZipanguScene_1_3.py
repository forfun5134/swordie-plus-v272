# The Spiritwilds : Spiritwilds Clearing (800020000)
BOX_FLIP = 57
ON_THE_WAY_TO_RACCOON_HILL = 800020001
ONI_FOREST_ENTRANCE = 800021100
ONI_COMMONS = 800021106
THE_SAVAGED_SPIRITWILDS = 58722
DAIDARABOTCHI_S_SECOND_MESSAGE = 58730
FINDING_GYUKI = 58733

if sm.hasQuestCompleted(THE_SAVAGED_SPIRITWILDS):
    destination = None
    if sm.hasQuest(DAIDARABOTCHI_S_SECOND_MESSAGE):
        destination = ONI_FOREST_ENTRANCE
    elif sm.hasQuest(FINDING_GYUKI):
        destination = ONI_COMMONS
    if destination is not None:
        sm.setSpeakerType(3)
        sm.setParam(BOX_FLIP)
        sm.setColor(1)
        sm.sendSayOkay("There's no reason to return to Raccoon Hill now.")
        sm.warp(destination)
    sm.dispose()
sm.completeQuestNoCheck(THE_SAVAGED_SPIRITWILDS)
sm.lockInGameUI(True, False)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("What happened here?")
sm.moveCamera(False, 300, 1225, -30)
sm.sendDelay(999)
sm.sendNext("Something's not right...")
sm.sendSay("I should look over there.")
sm.moveCameraBack(3000)
sm.sendDelay(3500)
sm.lockInGameUI(False, True)
sm.warp(ON_THE_WAY_TO_RACCOON_HILL)
sm.dispose()
