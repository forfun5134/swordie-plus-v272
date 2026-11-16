# 41052 Snap Out of It!
JASMIN = 2420016
PARAM_5 = 5
BETA = 2400006
ALPHA = 2400005
QUEST_ALERT = 1099

sm.setSpeakerType(4)
sm.setSpeakerID(JASMIN)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BETA)
sm.sendNext("Alpha, do you really think it's right to deliver these to the queen?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("Hey, YOU'RE the one who wanted to help Jasmin out, remember?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BETA)
sm.sendSay("Well, yeah, but this doesn't feel right.")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("What do you want to do, then?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BETA)
sm.sendSay("Let's give the goods to #bAldin#k.")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("To #bAldin#k? What's he going to do with them?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BETA)
sm.sendSay("I don't know. That's why we're going to talk to him!")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("Fine, fine, whatever. Not like you ever listen to me anyway.")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.dispose()
