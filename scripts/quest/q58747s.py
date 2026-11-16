# 58747 [Mushroom Shrine Tales] Deductive Reasoning - start
BOX = 37
TENGU = 9111008
BOX_FLIP = 57
INVESTIGATION_IN_PROGRESS = 800022006

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
sm.sendNext("#face0#I think we've gathered all the information we need.")
sm.setParam(BOX_FLIP)
sm.sendSay("(You should go over the information you've gathered so far.)")
sm.warp(INVESTIGATION_IN_PROGRESS)
sm.dispose()
