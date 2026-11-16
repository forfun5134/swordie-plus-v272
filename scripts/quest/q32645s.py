# 32645 [Grand Athenaeum] Suspicions Rising - start
PARAM_5 = 5
PARAM_17 = 17
ARIN = 2510030
A_NAGGING_DOUBT = 302090405

if sm.hasQuest(parentID):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(PARAM_17)
sm.sendNext("Is she asleep...? How many times do I have to save you, kid?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.sendSay("#b(Arin is breathing, but has a very high fever. Right now all you can do is wait for her get better.)#k")
sm.setParam(PARAM_17)
sm.sendSay("Maybe... No, I need to stay positive.\r\nI'll let her get better first.")
sm.warp(A_NAGGING_DOUBT)
sm.dispose()
