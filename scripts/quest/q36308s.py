# 36308 Stolen Treasure - the hawk's note (Henesys); the announcement plays, then the Bowman Instructional School
BOWMAN_SCHOOL = 100000201
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
NARRATOR = 1541066
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033
LAYER_FADE = 1500
LAYER_Z = 12
LAYER_PRIORITY = 4
WANTED_POSTER = "Effect/Direction26.img/adventure/illust/9"
POSTER_MS = 3500

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
if not sm.sendAskAccept2("#face0#(A hawk flew in and dropped a note. Should I read it?)"):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.removeAdditionalEffect()
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NARRATOR)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/1", 100)
sm.sendNext("This is an announcement for all Explorers.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/2", 100)
sm.sendSay("There's a suspect on the loose, charged with stealing treasure from Victoria Island.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/3", 100)
sm.sendSay("Any Explorer who finds the suspect is hereby deputized to arrest them immediately, and turn them over to the Bowman Instructional School.")
sm.onLayer(LAYER_FADE, "00", 0, 0, LAYER_Z, WANTED_POSTER, LAYER_PRIORITY, True, -1, False)
sm.sendDelay(POSTER_MS)
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#Wait, it's #rOlive#k?!")
sm.sendSay("#face0#She said she wanted to 'find the world's most expensive jewel' and shoot diamond arrows. Did she...?")
sm.sendSay("#face0#(I should go to the Bowman Instructional School and find out what happened.)")
sm.lockInGameUI(False, True)
sm.startQuest(parentID)
sm.warp(BOWMAN_SCHOOL)
sm.dispose()
