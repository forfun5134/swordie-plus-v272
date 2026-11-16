# Pantheon : Somewhere in Pantheon (993167300)
ANGELIC_BUSTER_BEGINNER = 6001
PANTHEON = 400000000
OPENING = 940011000
SOUL_BUSTER = 60011216
GRAPPLING_HEART = 60011218
DRESS_UP = 60011222
ON_STAGE = 60011301

if chr.getJob() == ANGELIC_BUSTER_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    skip = sm.askTutorialSkip(PANTHEON)
    if skip:
        for skill in (SOUL_BUSTER, GRAPPLING_HEART, DRESS_UP, ON_STAGE):
            sm.giveSkill(skill, 1, 1)
    sm.lockInGameUI(False, True)
    sm.warp(PANTHEON if skip else OPENING)
sm.dispose()
