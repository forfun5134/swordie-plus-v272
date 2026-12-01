# 58903 [Princess No] Takeda Shingen's Request 2 (end; the Herb 4034128).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
TAKEDA = 9401180
QUEST = 58903
HERB = 4034128


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face1#Not a bad-looking #i4034128:# #t4034128:#, I have to say. Let's mash it up to make the medicine.", False)
takeda("#face0#Give me a minute to mix this stuff up. Takes me back to my bartending days.")
if sm.completeQuest(QUEST):
    sm.consumeItem(HERB, 1)
sm.dispose()
