# 58902 [Princess No] Takeda Shingen's Request (start; Takeda 9130102).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
TAKEDA = 9401180
QUEST = 58902


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face0#Hm... Must've left it in my other loincloth. It had the instructions on how to lift the spell, but I "
       "doubt it was THAT important.", False)
takeda("#face1#Ha ha ha, a real man never sweats over losing such unimportant things!")
takeda("#face0#As I recall, the Oda army is teaching wicked spells to its soldiers. Maybe one of them knocked our new "
       "friend out of commission.")
if ask("#face1#There are a couple things that must be done to lift the spell... Ah, is that the twinkle of excitement "
       "to volunteer yourself I see?"):
    takeda("#face1#Ha, I knew I could count on you.", False)
    takeda("#face0#First we need to know more about the spells. Eliminate some #o9450024:# enemies to find clues.")
    takeda("#face1#I don't need that many, just 30 of them. That should be enough to get an idea what this magic is all "
           "about. Now, snap to it!")
    sm.startQuest(QUEST)
sm.dispose()
