# 36301 The Girl With the Maple Leaf Hairpin - Sugar, Maple Road : Maple Tree Hill
KEY_SIGN_X = -710
KEY_SIGN_Y = 600
BOX = 37
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
SUGAR = 1541022
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/1", 100)
sm.sendNext("#face8#Excuse me...")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/2", 100)
sm.sendSay("#face8#Excuse me, um...")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/3", 100)
sm.sendSay("#face8#Hi!")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Huh?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/5", 100)
sm.sendSay("#face8#Yeah, umm, my name's Sugar...")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/6", 100)
sm.sendSay("#face8#And I... lost my hairpin around here somewhere...")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/7", 100)
if sm.sendAskAccept2("#face8#If you're not too busy, could you help me find it? I... Well, it's really important to me."):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SUGAR)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/9", 100)
    sm.sendNext("#face8#Oh, really? Thanks so much! It's about this big, and it #blooks like a maple leaf#k. I lost it around here, so it's probably #bhiding under a bush someplace#k.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay("#face0##fc0xFFbfbfbf#(Let's search through the leaves and bushes.)")
    sm.startQuest(parentID)
    sm.setQuestEx(parentID, "tuto", "1")
    sm.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/8", True, False, KEY_SIGN_X, KEY_SIGN_Y, 1)
sm.dispose()
