# 36310 About the Master of Disguise - Neinheart (Ereve); his letter goes to Athena Pierce
NEINHEART_LETTER = 4033888
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
NEINHEART = 1541065
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

if not sm.hasItem(NEINHEART_LETTER) and not sm.canHold(NEINHEART_LETTER):
    sm.chatScript("Make room in your Etc inventory first.")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/1", 100)
sm.sendNext("#face0#Hello. What brings you here?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Hi, my name's #h0#. I'm investigating a theft.")
sm.sendSay("#face0#I was told you might have some information on someone called the 'Master of Disguise.'")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/3", 100)
sm.sendSay("#face0#Hmm. We're certainly familiar with that name, here in Ereve. And not by choice, if you take my meaning.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/4", 100)
sm.sendSay("#face0#But why exactly do you need to know?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0##fc0xFFbfbfbf#(I explain about how Olive might have been framed.) ")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/5", 100)
sm.sendSay("#face0#Hmm, I see.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/6", 100)
sm.sendSay("#face0#I have seen this 'Master' with my own eyes, and he certainly lives up to his title, to say the least.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/7", 100)
sm.sendSay("#face0#He has a penchant for precious jewels, it seems.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/8", 100)
sm.sendSay("#face0#The Cygnus Knights and I have been compiling notes on him for some time. You seem a good sort. I'll make you a copy.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/8/9", 100)
sm.sendSay("#face0#I hope it helps your friend.")
if not sm.hasItem(NEINHEART_LETTER):
    sm.giveItem(NEINHEART_LETTER)
sm.startQuest(parentID)
sm.dispose()
