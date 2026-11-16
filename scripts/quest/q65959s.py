# 65959 A Fresh Wind Blows - start
BOX_CLOSEABLE = 36
XIAO_XIAO = 9401277
MO_XUAN = 9401275
BOX = 37
DRILL_HALL = 875003038

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(XIAO_XIAO)
sm.sendNext("#face2#Brother? When did you get here? If I'd known you were coming, I'd have had a hot meal ready for you.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(MO_XUAN)
sm.sendSay("#face1#It's no big deal. I'm just glad to see you well.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(XIAO_XIAO)
sm.sendSay("#face1#Wait a sec... Did you, like, do a new thing with your hair or something? I can't put my finger on it, but it seems like you've changed a little.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(MO_XUAN)
sm.sendSay("#face0#(Did she really notice my progression immediately...?)")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(XIAO_XIAO)
sm.sendSay("#face1#Uh, hello? You're staring... Do I have something in my teeth again?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(MO_XUAN)
if sm.sendAskAccept2("#face0#(Should I tell Xiao Xiao about Wu Shen's power?)"):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MO_XUAN)
    sm.sendNext("#face0#Hey, Xiao Xiao...")
    sm.warp(DRILL_HALL)
sm.dispose()
