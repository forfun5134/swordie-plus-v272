# 36309 Olive, A Criminal? - Athena Pierce; accepting sends the player to the Ereve Small Bridge scene (993166004),
# which leads into the timed fight against Olive (993166050) and ends the quest (993166005)
SMALL_BRIDGE_SCENE = 993166004
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
ATHENA = 1541027
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#I read the note about the suspect. What's going on?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/8", 100)
sm.sendSay("#face0#Someone stole a treasure in transit from Rien to Henesys.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/9", 100)
sm.sendSay("#face0#It was a very precious jewel, so its owners charged the Bowman Instructional School with its safe delivery.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/10", 100)
sm.sendSay("#face1#So far, all fingers point to one of my own disciples. Olive.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/11", 100)
sm.sendSay("#face1#If it's true... Well, it's hard to believe. Let's put it that way.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Is there anything I can do to help?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/13", 100)
if not sm.sendAskAccept2("#face0#Well, we do have some Explorers helping with the search. You're welcome to join them."):
    sm.dispose()
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/14", 100)
sm.sendNext("#face0#Please start right away. I'll send you to Ereve. The search party there is short handed.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/36/6", 100)
sm.sendSay("#face0#Here's some information on Ereve. I hope it helps with your search")
if not sm.hasQuest(parentID):
    sm.startQuest(parentID)
sm.warp(SMALL_BRIDGE_SCENE)
sm.dispose()
