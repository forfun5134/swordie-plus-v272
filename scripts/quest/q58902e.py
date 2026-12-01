# 58902 [Princess No] Takeda Shingen's Request (end; 30 of 100 Spells for the Serious Soldier, 4034126).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
# The scrolls are taken once the quest completes.
TAKEDA = 9401180
QUEST = 58902
SCROLL = 4034126


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face1#Not bad, not bad. Thanks.", False)
takeda("#face0#Let me take a look and I'll surely find a way to lift the spell. Come back later.")
if sm.completeQuest(QUEST):
    sm.consumeItem(SCROLL, sm.getQuantityOfItem(SCROLL))
sm.dispose()
