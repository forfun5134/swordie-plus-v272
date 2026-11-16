# 32635 [Grand Athenaeum] Evidence in Ellin Forest - end
PARAM_5 = 5
PARAM_17 = 17
ARIN = 2510003
CONVERSATION_WITH_ARIN_1 = 302090220

gender = "F" if chr.getAvatarData().getAvatarLook().getGender() else "M"
sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.sendNext("(The kid doesn't look well.)")
sm.setParam(PARAM_17)
sm.playExclSoundWithDownBGM("Voice.img/Library/MnA/%s/13" % gender, 100)
sm.sendSay("Hey, are you okay?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.playExclSoundWithDownBGM("Voice.img/Library/MnA/%s/14" % gender, 100)
sm.sendSay("I... I couldn't pull the trigger. My mom, my dad... I... I need revenge, but... I was so scared.")
sm.setParam(PARAM_17)
sm.sendSay("...")
sm.warp(CONVERSATION_WITH_ARIN_1)
sm.dispose()
