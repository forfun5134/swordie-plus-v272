# 33565 [Ursus] Rumors of The Mighty - start
execfile("scripts/quest/_dialogue.py")

URSUS_ENTRY_MAP = 970072200
URSUS_RECORD = 33553
MASARAYU = 9070100

def masarayu(text, first=False):
    setSpeaker(SPEAKER_NPC, MASARAYU, BOX_CLOSEABLE, 1)
    sm.setInnerOverrideSpeakerTemplateID(MASARAYU)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

masarayu("Hello, hero. I hear many tales of your strength.", True)
masarayu("I am Masarayu. I have come from a faraway land in search of The Mighty.")
masarayu("Come to me if you, too, are curious of The Mighty, the beast that all men fear.")
masarayu("I will show you what true wealth is if you have the power to stand up to Ursus.")
boxSpeaker(MASARAYU, BOX_CLOSEABLE, 1)
if sm.sendAskYesNo("I'll send a private jet for you that will bring you here if you're interested. What say you?"):
    masarayu("Yes, I'll send my private jet. If something comes up, you can come to me later through the Dimensional Mirror.", True)
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
    sm.createQuestWithQRValue(URSUS_RECORD, str(sm.getFieldID()), False)
    sm.warp(URSUS_ENTRY_MAP)
sm.dispose()
