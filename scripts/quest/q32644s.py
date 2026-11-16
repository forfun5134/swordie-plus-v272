# 32644 [Grand Athenaeum] Arin About - start
PARAM_5 = 5
PARAM_17 = 17
ARIN = 2510003
MASTER_OMEN_S_CALL = 302090404
ARIN_NOTE = (
    "He said things like Omens aren't so important. Aurora is focused on a 'grander, more important truth'.",
    "Whatever. The only 'truth' I know's that the Omens have got to go.",
    "Because, you know, I still see my parents every time I close my eyes.",
    "That's important. At least to me.",
    "So I'm gonna handle this myself.",
    "More and more Omens keep showing up.",
    "Don't worry about me. I'll be fine.",
    "And just in case I can't come back...",
    "Thank you for everything.\r\n\r\n-Arin",
)
FIRST_NOTE_VOICE = 4

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.playExclSoundWithDownBGM("Voice.img/Library/Arin/3", 100)
sm.sendNext("[Arin's Note]\r\nTo My Mercenary Buddy,\r\n\r\nI heard from Mars earlier.")
for number, line in enumerate(ARIN_NOTE, FIRST_NOTE_VOICE):
    sm.playExclSoundWithDownBGM("Voice.img/Library/Arin/%d" % number, 100)
    sm.sendSay(line)
sm.setParam(PARAM_17)
sm.sendSay("Stupid kid...!")
sm.warp(MASTER_OMEN_S_CALL)
sm.dispose()
