# 58901 [Princess No] Regards, Takeda Shingen (start; autoStart, Quest.wz npc 9130102).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
# On accept the quest starts, record rMap = the field it was taken in, and the warp to Momijigaoka (807000000)
# portal 8.
TAKEDA = 9401180
QUEST = 58901
MOMIJIGAOKA = 807000000


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face0#Good to see you, #h0#! I'll have you know my moustache is doing better than ever!", False)
takeda("#face0#But that's not why I've contacted. Instead, it's to introduce you to a new warrior from #m807000000#.")
if ask("#face0#She almost certainly hails from the same land as us. There is one snag to detangle first... Can I count "
       "on to guide the metaphorical comb?"):
    takeda("#face0#I knew you say yes! Ha ha ha. Meet me in #m811000001#.", False)
    takeda("#face0#I can move you over to #m807000000#. From there, it's a quick hop, skip, and a jump through the "
           "portal to the far left. Don't keep me waiting now!")
    sm.startQuest(QUEST)
    sm.setQRValue(QUEST, "rMap", str(sm.getFieldID()))
    sm.warp(MOMIJIGAOKA, 8)
sm.dispose()
