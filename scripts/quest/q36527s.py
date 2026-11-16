# 36527 Into the Empress's dream: start
BOX = 37
NEINHEART = 1541133
DREAM_SCENE = 993166439

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
if sm.sendAskAccept2("#face0#Are you ready? I'll use Shinsoo's power to send you into the Empress's dream.\r\n\r\n#b(* If you accept, you will enter Cygnus's dream.)#k"):
    sm.warp(DREAM_SCENE)
sm.dispose()
