# 36301 The Girl With the Maple Leaf Hairpin - end (Sugar)
STAGE_RECORD = 36300
HAIRPIN = 4036846
SPROUT_POTION = 2000059
SPROUT_POTION_COUNT = 100
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
SUGAR = 1541022
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

if not sm.canHold(SPROUT_POTION, SPROUT_POTION_COUNT):
    sm.chatScript("Make room in your Use inventory first.")
    sm.dispose()
sm.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/7", False, False, 0, 0, 1)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/11", 100)
sm.setQuestEx(STAGE_RECORD, "00", "h1")
sm.sendNext("#face8#You found it! Thank you SO, so much.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/12", 100)
sm.sendNext("#face0#So, um, what's your name?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#It's #h0#.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendSay("#face0##h0#. #h0#...")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/13", 100)
sm.sendSay("#face1#Yeah, that's a pretty cool name.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#I don't know, I always thought it was kind of boring.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/36/1", 100)
sm.sendSay("#face0#Well, I like it. And I promise I won't forget it!")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/14", 100)
sm.sendSay("#face1#You know what? Here. Let me give you some supplies for your adventure.")
sm.giveItem(SPROUT_POTION, SPROUT_POTION_COUNT)
sm.completeQuest(parentID)
sm.consumeItem(HAIRPIN, 1)
sm.avatarOriented("UI/tutorial.img/202504UI/Inventory")
sm.dispose()
