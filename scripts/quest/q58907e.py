# 58907 [Princess No] Takeda Shingen's Request 3 (end; NPC 9130008 in Momijigaoka, speaking as 9401182).
# From a GMS 272.3 packet capture (Princess-No-01, 2026-11-28, Sena): box chat with param 0x24; the quest completes
# and the medicine is taken after the first line.
SPEAKER = 9401182
QUEST = 58907
MEDICINE = 4034129


def say(text, nxt=False):
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(SPEAKER)
    return sm.sendNext(text) if nxt else sm.sendSay(text)


say("#face0#Hmm? ", True)
if sm.completeQuest(QUEST):
    sm.consumeItem(MEDICINE, 1)
    say("#face3#Shingen pawned this task off on you? How disappointing...")
    say("#face0#Regardless, I shall pass on this #i4034129:# #t4034129:# to treat the warrior.")
    say("#face1#I'm sure she will awaken soon. Go to the Master Room to meet her.")
    say("#face1#The Master Room is to the left.")
sm.dispose()
