# Black Road : Heroes' Barracks (993218100)
ARAN_BEGINNER = 2000
RIEN = 140000000
ICE_CAVE = 140090010
COMBAT_STEP = 20001295
RETURN_TO_RIEN = 20001296
NO_SKIP_QR = 21019  # PLAY answered: the Ice Cave does not ask again

if chr.getJob() == ARAN_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    skip = sm.askTutorialSkip(RIEN)
    if skip:
        sm.giveSkill(COMBAT_STEP, 1, 1)
        sm.giveSkill(RETURN_TO_RIEN, 1, 1)
    else:
        sm.createQuestWithQRValue(NO_SKIP_QR, "noskip")
    sm.lockInGameUI(False, True)
    sm.warp(RIEN if skip else ICE_CAVE)
sm.dispose()
