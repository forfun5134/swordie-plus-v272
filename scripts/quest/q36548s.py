# 36548 [Dark Sea] My Darling Star
BOX_CLOSEABLE = 36
GRENDEL_THE_REALLY_OLD = 2580062
BOX_FLIP = 57
GRENDEL_THE_REALLY_OLD_3007165 = 3007165
TEMPLE_OF_THE_RADIANT_STAR = 993218071

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
sm.sendNext("#face0#I regret that you must face this ancient god alone.")
sm.sendSay("#face0#But I fear that her illusions would overpower my mind. You wouldn't be able to fight freely if I were her hostage...or even her unwitting ally. I will be of more use here, looking after our companions.")
sm.setParam(BOX_FLIP)
sm.sendSay("I understand. Please do everything you can for them.")
sm.setSpeakerType(4)
sm.setSpeakerID(GRENDEL_THE_REALLY_OLD_3007165)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
if not sm.sendAskYesNo("#face0#Very well, Adversary. Good luck."):
    sm.dispose()
sm.warp(TEMPLE_OF_THE_RADIANT_STAR)
sm.dispose()
