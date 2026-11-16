# 36302 Sugar the Mighty - starts by itself after 36301; the scene that follows plays on Maple Tree Hill 2
SUGAR_SCENE = 993166001
SELF_CLOSEABLE = 548
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
if sm.sendAskAccept2("#face0#(She must think I'm a beginner Explorer. I should be honest and clear that up.)"):
    sm.startQuest(parentID)
    sm.warp(SUGAR_SCENE)
sm.dispose()
