# 32647 [Grand Athenaeum] The Whole Truth - start
PARAM_5 = 5
MARS = 2510010
DISPUTE = 302090406

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(MARS)
sm.sendNext("Sorry, but I can't let you disturb the Master.\r\nHe is at a critical point in our research. What is so urgent? Do you need to touch something?")
sm.sendSay("...! What? What did you just say?")
sm.warp(DISPUTE)
sm.dispose()
