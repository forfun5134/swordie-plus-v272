# 58907 [Princess No] Takeda Shingen's Request 3 (start; Takeda 9130102): the medicine (4034129) is given on accept.
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
TAKEDA = 9401180
QUEST = 58907
MEDICINE = 4034129


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face0#Up to do me one more favor?", False)
takeda("#face2#I'd deliver the medicine myself, but it stinks something fierce.")
takeda("#face2#Besides, I can't go right now anyway, so just drop it off for me. Also ask her how and why she traveled "
       "all the way here.")
if ask("#face1#Please take this #i4034129:# #t4034129:# to #p9130008:# in #m807000000:#."):
    sm.giveItem(MEDICINE)
    sm.startQuest(QUEST)
sm.dispose()
