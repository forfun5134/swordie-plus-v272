# 32636 [Grand Athenaeum] Lost in the Forest of Peace - start
PARAM_5 = 5
PARAM_17 = 17
ARIN = 2510003

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.sendNext("What now? There's no way to find the White Mage now.")
sm.setParam(PARAM_17)
sm.sendSay("Just wait here. I'll find a way.")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.sendSay("What, I'm just supposed to WAIT while you do some insane heroing thing? You're such a jerk!")
sm.sendSay("Don't try to run. If you do, I'm gonna chase you to the ends of the world. I'll be resting right here.\r\n\r\n(Go to the rightmost end of the forest and find a way.)")
sm.startQuest(parentID)
sm.dispose()
