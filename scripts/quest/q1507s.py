# 1507 [Alliance] The Birth of an Alliance - start
CYGNUS = 1101000
FORMING_OF_THE_ALLIANCE = 913050000

sm.setSpeakerType(4)
sm.setSpeakerID(CYGNUS)
sm.sendNext("Welcome to the Birth of the Alliance!")
sm.startQuest(parentID)
sm.warp(FORMING_OF_THE_ALLIANCE)
sm.dispose()
