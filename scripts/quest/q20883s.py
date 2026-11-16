# Knight's Qualification (20883): Cygnus asks if the Knight is ready for the new power
BOX_CLOSEABLE = 36
BOX_FLIP_CLOSEABLE = 56
CYGNUS = 1541130
QUEST_ALERT = 1099
VOICE_VOLUME = 100

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/17/1", VOICE_VOLUME)
sm.sendNext("#face0#Welcome, #h0#. It's been quite some time, hasn't it?")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Your Majesty.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/17/3", VOICE_VOLUME)
sm.sendSay("#face1#Look how strong you've become. I've heard so many stories about you.")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/17/4", VOICE_VOLUME)
sm.sendSay("#face1#You have more than earned the right to call yourself an #bAdvanced Knight#k.")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/17/5", VOICE_VOLUME)
sm.sendSay("#face1#In fact, I have a question about your Trials. What did you find when you faced your own darkness? ")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("I learned that my will has to be unshakeable. And that I have to work every day to keep getting stronger.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/17/7", VOICE_VOLUME)
sm.sendSay("#face0#Indeed, and I have no doubt that you will. Are you ready to accept your #bnew power#k?")
if sm.sendAskAccept2("#face0#Speak to me if so."):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
sm.dispose()
