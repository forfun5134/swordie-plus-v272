# 38831 [Heliseum] Commence Operation
PARAM_2 = 2
PATH_TO_DOWNTOWN = 401030600

sm.setSpeakerType(3)
sm.setParam(PARAM_2)
sm.sendNext("#b(Specters are being driven into the valley in front of Heliseum, as planned.)#k")
sm.sendSay("#b(First, let's take a breather and continue the operation to enter Heliseum Downtown.)")
sm.completeQuest(parentID)
sm.giveExp(1896633)
sm.warp(PATH_TO_DOWNTOWN)
sm.dispose()
