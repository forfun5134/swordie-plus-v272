# [Elodin] Ask the Fairies 1 (37153): Rowen the Fairy
ROWEN = 1032101
NPC_BOX = 4

sm.setSpeakerID(ROWEN)
sm.setParam(NPC_BOX)
sm.setInnerOverrideSpeakerTemplateID(ROWEN)
sm.sendNext("And you are?")
sm.sendSay("What business do you have in the South Forest?")
sm.dispose()
