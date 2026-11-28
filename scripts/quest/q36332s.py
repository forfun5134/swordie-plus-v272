# 36332 Tess's Past - Tess starts his story; it plays over six cutscene maps from the Rocky Mountain Area
# (field/enter_993166028.py) and the last one completes the quest (field/enter_993166040.py)
BOX_CLOSEABLE = 36
TESS = 1541023
ROCKY_MOUNTAIN_AREA = 993166028

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TESS)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/1", 100)
sm.sendNext("#face9#Where should I start...?")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/2", 100)
sm.sendSay("#face9#Okay. I should tell you about my mother first. She died... a little after the birth of my sister. Kyrin.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/3", 100)
sm.sendSay("#face9#I lost my father right after that. So the only person Kyrin had was me.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/4", 100)
sm.sendSay("#face9#But I had to leave, because...")
sm.warp(ROCKY_MOUNTAIN_AREA)
sm.dispose()
