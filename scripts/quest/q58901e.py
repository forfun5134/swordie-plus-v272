# 58901 [Princess No] Regards, Takeda Shingen (end; Takeda 9130102 in 811000001).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
TAKEDA = 9401180
QUEST = 58901


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face1#Good, you're here! I was just about to pick another fight.", False)
takeda("#face0#We've got a problem, and it's not a lack of conditioner, I can say that much.")
takeda("#face2#That warrior we found is in a coma.")
takeda("#face2#Lost their fight with consciousness, I guess. I had a letter somewhere here from #m807000000:#...\r\n"
       "(He thrashes around, checking each unventilated crevice of his armor for the letter.")
sm.completeQuest(QUEST)
sm.dispose()
