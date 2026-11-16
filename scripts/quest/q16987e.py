# 16987 [Lv. 275 Achievement] Symbol of Brilliant Honor - end
CYGNUS = 1101000
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(CYGNUS)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.sendNext("#h0#, do you remember the last time we met?\r\nBack then, you showed so much courage and potential.")
sm.sendSay("You've proven yourself by winning countless battles and completing endless training.")
sm.sendSay("Now, #h0#, I have a reward for all the hard work and training you've done.")
sm.completeQuest(parentID)
sm.dispose()
