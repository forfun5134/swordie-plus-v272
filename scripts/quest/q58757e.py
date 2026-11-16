# 58757 [Mushroom Shrine Tales] The Guardian of Earth - end
IZUNA = 9112037
PARAM_4 = 4
IZUNA_9111007 = 9111007

sm.setSpeakerType(4)
sm.setSpeakerID(IZUNA)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(IZUNA_9111007)
sm.sendNext("Fox Mountain is where we Fox Yokai come from. It's in The Spiritwilds. Just let me know when you're good to head out, I can teleport you there with my magic!")
if not sm.sendAskYesNo("Are you ready to head to The Spiritwilds? That's where Fox Mountain is."):
    sm.dispose()
sm.completeQuest(parentID)
sm.dispose()
