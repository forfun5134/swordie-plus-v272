# 36337 Tess's Help - Tess in the Job Instructor's map after the 1st job advancement; the scene plays on Six Path Crossway
SIX_PATH_CROSSWAY = 993166355
BOX_CLOSEABLE = 36
TESS = 1541023

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TESS)
if sm.sendAskAccept2("#face0##h0#, you said you wanted to know about the maple leaf, right? I think I can help you out with that. Could you come see me?\r\n\r\n#r(You will be moved automatically when you accept.)#k"):
    sm.startQuest(parentID)
    sm.warp(SIX_PATH_CROSSWAY)
sm.dispose()
