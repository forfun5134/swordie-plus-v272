# 36461 Intruder Search - Cygnus (Cygnus Garden): the Empress lets you join the search; the quest completes in the briefing on the forest road and you are Lv. 7
TARGET_LEVEL = 7
NEXT_MAP = 993166410
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
CYGNUS = 1541130
NEINHEART = 1541133

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/GL2", 100)
sm.sendNext("#face3#Hmm...")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/24", 100)
sm.sendSay("#face3#Are you sure this is what you want?")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/25", 100)
sm.sendSay("#face3#The dangers may be greater than you know, and we cannot promise you a rescue.")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/26", 100)
sm.sendSay("#face3#Are you willing to take that risk?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Yes, of course, if the mission calls for it.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/28", 100)
sm.sendSay("#face1#Very well. Neinheart, please provide the details.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/29", 100)
sm.sendSay("#face2#Yes, Empress. Sir Kiku will keep you safe.")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/3/30", 100)
sm.sendSay("#face0##h0#, follow me. Time is short, so I'll explain on the way.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Yes, sir!")
sm.addLevel(TARGET_LEVEL - sm.getChr().getLevel())
sm.warp(NEXT_MAP)
sm.dispose()
