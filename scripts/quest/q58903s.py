# 58903 [Princess No] Takeda Shingen's Request 2 (start; Takeda 9130102). The herb is grown in 811000006 (herbcheck).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): Takeda (9401180) as the inner speaker, box
# chat with param 0x24; the accept prompt is an AskYesNo.
TAKEDA = 9401180
QUEST = 58903


def takeda(text, say=True):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendSay(text) if say else sm.sendNext(text)


def ask(text):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(TAKEDA)
    return sm.sendAskYesNo(text)


takeda("#face0#Looking at those spell scrolls, I was able to jog my memory on what that letter said about how to lift "
       "the spell. Just needed to jump-start the ol' noggin!", False)
if ask("#face0#I need something more to break this spell. But I'll skip the convincing you to help part--I already "
       "know you will! Ha ha ha!"):
    takeda("#face0#This #i4034128:# #t4034128:# is just what we need.", False)
    takeda("#face0#Head to #m811000004:#, #m811000005:#, and #m811000006:#, and hunt the #o9450026:# and #o9450027:# "
           "there to get #i4009286:# #t4009286:#. Those are nutrients you'll need to sprout the #i4034128:# "
           "#t4034128:#.")
    takeda("#face0#If you run around #m811000004:#, #m811000005:#, and #m811000006:#, you'll see herb sprouts. Just "
           "drop the #t4009286:# right on top of them.")
    takeda("#face1#Give 3 of the #i4009286:# #t4009286:# as nutrient to #i4034128:# #t4034128:# for it to completely "
           "grow.")
    sm.startQuest(QUEST)
sm.dispose()
